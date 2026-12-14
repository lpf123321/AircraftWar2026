package edu.hitsz;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;
import edu.hitsz.network.CloudRankClient;
import edu.hitsz.network.GameClient;
import edu.hitsz.network.NetworkConfig;

/**
 * 联机对战页面，负责“连接服务端 → 匹配 → 游戏 → 结算 → 云上传”的全过程。
 *
 * <p>数据流：</p>
 * <pre>
 * GameClient（子线程网络）
 *    → 主线程回调 onStart/onScore/onDead/onResult
 *    → PvpActivity 更新 HUD 和页面状态
 *
 * BaseGame（游戏线程）
 *    → 主线程 Handler 发送 MSG_GAME_OVER
 *    → PvpActivity 发送 DEAD
 * </pre>
 *
 * <p>网络 I/O 和游戏循环都不在主线程；本页面只处理 UI 和状态切换。</p>
 */
public class PvpActivity extends AppCompatActivity implements GameClient.Listener {

    /** 分数轮询间隔：200ms 足够实时，也不会产生过多网络消息。 */
    private static final long SCORE_SYNC_INTERVAL_MS = 200L;

    // 连接页面控件
    private EditText etHost;
    private EditText etPort;
    private EditText etName;
    private Spinner spinnerDifficulty;
    private TextView tvStatus;
    private ProgressBar progress;
    private Button btnConnect;

    // 游戏页面 HUD
    private FrameLayout gameContainer;
    private TextView tvMyScore;
    private TextView tvOpponentScore;
    private TextView tvGameStatus;

    /** Socket 客户端；连接成功后持续持有，直到页面销毁或重连。 */
    private GameClient client;

    /** 主线程 Handler：分数轮询、弹窗等 UI 操作都回到主线程。 */
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** 当前游戏实例；收到 START 后才创建。 */
    private BaseGame game;

    /** 是否已经进入游戏，用于区分连接页和游戏页的回调。 */
    private boolean inGame;
    /** 防止本地死亡消息重复上报。 */
    private boolean deadSent;
    /** 防止 RESULT/断线弹窗重复弹出。 */
    private boolean finishDialogShown;

    /** 服务端分配的玩家编号：1 或 2。 */
    private int myPlayer;
    private int myScore;
    private int opponentScore;
    /** 上次已发送的分数，避免每 200ms 重复发送相同值。 */
    private int lastSentScore = -1;
    private String opponentName = "";
    private String currentDifficulty = NetworkConfig.DEFAULT_DIFFICULTY;

    /**
     * BaseGame 运行在游戏线程，不能直接操作 UI/网络。
     * 它通过主线程 Handler 把“本地死亡 + 最终分数”送到这里。
     */
    private final Handler gameOverHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER && inGame) {
                int score = msg.getData().getInt(BaseGame.KEY_SCORE, 0);
                handleLocalDeath(score);
            }
        }
    };

    /**
     * 每 200ms 读取一次游戏分数。
     * 只有分数变化时才发送 SCORE，避免网络和服务器做无意义的重复更新。
     */
    private final Runnable scorePoller = new Runnable() {
        @Override
        public void run() {
            if (!inGame || game == null || deadSent) {
                return;
            }

            int current = game.getScore();
            if (current != lastSentScore) {
                lastSentScore = current;
                if (client != null) {
                    client.sendScore(current);
                }
            }
            if (tvMyScore != null) {
                tvMyScore.setText(getString(R.string.pvp_my_score, current));
            }
            mainHandler.postDelayed(this, SCORE_SYNC_INTERVAL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }

        setContentView(R.layout.activity_pvp);

        etHost = findViewById(R.id.etHost);
        etPort = findViewById(R.id.etPort);
        etName = findViewById(R.id.etName);
        spinnerDifficulty = findViewById(R.id.spinnerPvpDifficulty);
        tvStatus = findViewById(R.id.tvPvpStatus);
        progress = findViewById(R.id.pvpProgress);
        btnConnect = findViewById(R.id.btnConnect);

        etHost.setText(NetworkConfig.loadHost(this));
        etPort.setText(String.valueOf(NetworkConfig.loadPort(this)));
        etName.setText(NetworkConfig.loadName(this));
        spinnerDifficulty.setSelection(
                positionForDifficulty(NetworkConfig.loadDifficulty(this)), false);

        btnConnect.setOnClickListener(v -> connect());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    /**
     * 读取并校验服务器地址/端口/玩家名/难度，然后发起 Socket 连接。
     * 连接本身在 GameClient 子线程中执行，这里只切 UI 到“连接中”。
     */
    private void connect() {
        String host = etHost.getText().toString().trim();
        if (host.isEmpty()) {
            etHost.setError(getString(R.string.pvp_invalid_host));
            return;
        }

        int port;
        try {
            port = Integer.parseInt(etPort.getText().toString().trim());
        } catch (NumberFormatException e) {
            etPort.setError(getString(R.string.pvp_invalid_port));
            return;
        }
        if (port < 1 || port > 65535) {
            etPort.setError(getString(R.string.pvp_invalid_port));
            return;
        }

        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            name = NetworkConfig.DEFAULT_NAME;
            etName.setText(name);
        }
        String difficulty = difficultyForPosition(
                spinnerDifficulty.getSelectedItemPosition());
        NetworkConfig.save(this, host, port, name, difficulty);

        closeClient();
        client = new GameClient();
        setConnectingUi();
        client.connect(host, port, name, difficulty, this);
    }

    private void setConnectingUi() {
        etHost.setEnabled(false);
        etPort.setEnabled(false);
        etName.setEnabled(false);
        spinnerDifficulty.setEnabled(false);
        btnConnect.setEnabled(false);
        btnConnect.setText(R.string.pvp_connecting);
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.pvp_connecting);
    }

    private void resetToIdle(int statusRes) {
        resetToIdle(getString(statusRes));
    }

    private void resetToIdle(String status) {
        if (inGame) {
            return;
        }
        closeClient();
        etHost.setEnabled(true);
        etPort.setEnabled(true);
        etName.setEnabled(true);
        spinnerDifficulty.setEnabled(true);
        btnConnect.setEnabled(true);
        btnConnect.setText(R.string.pvp_connect);
        progress.setVisibility(View.GONE);
        tvStatus.setText(status);
    }

    private void closeClient() {
        if (client != null) {
            client.close();
            client = null;
        }
    }

    private boolean isActive() {
        return !isFinishing() && !isDestroyed();
    }

    private static int positionForDifficulty(String difficulty) {
        if (BaseGame.DIFFICULTY_EASY.equals(difficulty)) {
            return 0;
        }
        if (BaseGame.DIFFICULTY_HARD.equals(difficulty)) {
            return 2;
        }
        return 1;
    }

    private static String difficultyForPosition(int position) {
        if (position == 0) {
            return BaseGame.DIFFICULTY_EASY;
        }
        if (position == 2) {
            return BaseGame.DIFFICULTY_HARD;
        }
        return BaseGame.DIFFICULTY_NORMAL;
    }

    @Override
    public void onConnected() {
        if (!isActive() || inGame) {
            return;
        }
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.pvp_connected);
    }

    @Override
    public void onWaiting(String difficulty) {
        if (!isActive() || inGame) {
            return;
        }
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(getString(R.string.pvp_waiting_difficulty,
                difficultyLabel(difficulty)));
    }

    private String difficultyLabel(String difficulty) {
        if (BaseGame.DIFFICULTY_EASY.equals(difficulty)) {
            return getString(R.string.menu_easy);
        }
        if (BaseGame.DIFFICULTY_HARD.equals(difficulty)) {
            return getString(R.string.menu_hard);
        }
        return getString(R.string.menu_normal);
    }

    /**
     * 收到服务端 START：记录对手/难度，创建对应难度的游戏。
     * 服务端已经完成配对，因此这里只做 UI 和游戏实例初始化。
     */
    @Override
    public void onStart(int player, String opponent, String difficulty) {
        if (!isActive() || inGame) {
            return;
        }
        myPlayer = player;
        opponentName = opponent == null ? "" : opponent;
        currentDifficulty = difficulty == null
                ? NetworkConfig.DEFAULT_DIFFICULTY : difficulty;
        inGame = true;
        startPvpGame();
    }

    /**
     * 把连接页面替换成游戏页面，按难度创建 Easy/Normal/HardGame。
     * 创建后启动 200ms 分数轮询。
     */
    private void startPvpGame() {
        setContentView(R.layout.activity_pvp_game);

        gameContainer = findViewById(R.id.pvpGameContainer);
        tvMyScore = findViewById(R.id.tvPvpMyScore);
        tvOpponentScore = findViewById(R.id.tvPvpOpponentScore);
        tvGameStatus = findViewById(R.id.tvPvpGameStatus);

        tvMyScore.setText(getString(R.string.pvp_my_score, 0));
        tvOpponentScore.setText(getString(R.string.pvp_opponent_score, 0));
        tvGameStatus.setText(getString(R.string.pvp_game_status_opponent, opponentName));

        if (BaseGame.DIFFICULTY_EASY.equals(currentDifficulty)) {
            game = new EasyGame(this);
        } else if (BaseGame.DIFFICULTY_HARD.equals(currentDifficulty)) {
            game = new HardGame(this);
        } else {
            game = new NormalGame(this);
        }
        game.setGameOverHandler(gameOverHandler);
        gameContainer.addView(game, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        Toast.makeText(this, getString(R.string.pvp_matched, opponentName),
                Toast.LENGTH_SHORT).show();
        mainHandler.postDelayed(scorePoller, SCORE_SYNC_INTERVAL_MS);
    }

    /**
     * 本地玩家死亡：停止轮询，向服务端发送 DEAD 和最终分数。
     * 之后继续等待对手死亡，由服务端下发 RESULT。
     */
    private void handleLocalDeath(int score) {
        if (deadSent) {
            return;
        }
        deadSent = true;
        myScore = Math.max(0, score);
        lastSentScore = myScore;
        mainHandler.removeCallbacks(scorePoller);

        if (client != null) {
            client.sendDead(myScore);
        }
        if (tvMyScore != null) {
            tvMyScore.setText(getString(R.string.pvp_my_score, myScore));
        }
        if (tvGameStatus != null) {
            tvGameStatus.setText(R.string.pvp_waiting_result);
        }
    }

    @Override
    public void onScore(int player, int score) {
        if (!isActive() || !inGame) {
            return;
        }
        opponentScore = Math.max(0, score);
        if (tvOpponentScore != null) {
            tvOpponentScore.setText(getString(R.string.pvp_opponent_score, opponentScore));
        }
    }

    @Override
    public void onOpponentDead(int score) {
        if (!isActive() || !inGame) {
            return;
        }
        opponentScore = Math.max(0, score);
        if (tvOpponentScore != null) {
            tvOpponentScore.setText(getString(R.string.pvp_opponent_score, opponentScore));
        }
        if (tvGameStatus != null) {
            tvGameStatus.setText(getString(R.string.pvp_opponent_dead, opponentScore));
        }
        Toast.makeText(this, getString(R.string.pvp_opponent_dead, opponentScore),
                Toast.LENGTH_SHORT).show();
    }

    /**
     * 服务端裁判结果：根据 winner 和自己的编号显示胜利/失败/平局。
     * 同时把本局成绩上传到云排行榜。
     */
    @Override
    public void onResult(int winner, int myFinalScore, int opponentFinalScore) {
        if (!isActive()) {
            return;
        }
        mainHandler.removeCallbacks(scorePoller);
        myScore = Math.max(0, myFinalScore);
        opponentScore = Math.max(0, opponentFinalScore);

        String title;
        if (winner == 0) {
            title = getString(R.string.pvp_draw);
        } else if (winner == myPlayer) {
            title = getString(R.string.pvp_win);
        } else {
            title = getString(R.string.pvp_lose);
        }
        String message = getString(R.string.pvp_result_message, myScore, opponentScore);
        uploadCloudResult(myScore);
        showFinishDialog(title, message);
    }

    /**
     * 异步上传本局成绩；上传失败只提示，不影响已经显示的结果弹窗。
     */
    private void uploadCloudResult(int score) {
        CloudRankClient cloudClient = new CloudRankClient(this);
        cloudClient.upload(NetworkConfig.loadName(this), score, currentDifficulty,
                new CloudRankClient.UploadCallback() {
                    @Override
                    public void onSuccess() {
                        if (isActive()) {
                            Toast.makeText(PvpActivity.this,
                                    R.string.pvp_upload_success,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        if (isActive()) {
                            Toast.makeText(PvpActivity.this,
                                    getString(R.string.pvp_upload_failure, message),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    @Override
    public void onOpponentLeft() {
        if (!isActive()) {
            return;
        }
        if (inGame) {
            showFinishDialog(getString(R.string.pvp_result_title),
                    getString(R.string.pvp_opponent_left_message));
        } else {
            resetToIdle(getString(R.string.pvp_opponent_left));
        }
    }

    @Override
    public void onError(String message) {
        if (!isActive()) {
            return;
        }
        if (inGame) {
            showFinishDialog(getString(R.string.pvp_network_error_title),
                    getString(R.string.pvp_error, message));
        } else {
            resetToIdle(getString(R.string.pvp_error, message));
        }
    }

    @Override
    public void onDisconnected() {
        if (!isActive()) {
            return;
        }
        if (inGame) {
            showFinishDialog(getString(R.string.pvp_network_error_title),
                    getString(R.string.pvp_disconnected));
        } else {
            resetToIdle(getString(R.string.pvp_disconnected));
        }
    }

    private void showFinishDialog(String title, String message) {
        if (isFinishing() || finishDialogShown) {
            return;
        }
        finishDialogShown = true;
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(R.string.pvp_back_to_menu,
                        (dialog, which) -> finish())
                .show();
    }

    @Override
    public void onBackPressed() {
        if (inGame && client != null) {
            client.sendLeave();
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(scorePoller);
        gameOverHandler.removeCallbacksAndMessages(null);
        closeClient();
        if (gameContainer != null) {
            gameContainer.removeAllViews();
        }
        game = null;
        super.onDestroy();
    }
}
