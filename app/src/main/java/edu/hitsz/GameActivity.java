package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;

/**
 * 游戏页面：根据难度选择页传入的 Intent 参数创建对应的游戏场景。
 *
 * <p>BaseGame 运行在子线程；游戏结束时通过主线程 Handler 通知本 Activity，
 * 由本 Activity 跳转到排行榜页面。</p>
 */
public class GameActivity extends AppCompatActivity {

    /** Intent 中传递难度参数的 key。 */
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    /** Intent 中传递音乐开关状态的 key。 */
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    /**
     * 主线程 Handler：系统会为 UI 线程自动初始化 Looper。
     * BaseGame 子线程通过 sendMessage() 把分数、难度发送到主线程。
     */
    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Bundle data = msg.getData();
                int score = data.getInt(BaseGame.KEY_SCORE, 0);
                String difficulty = data.getString(BaseGame.KEY_DIFFICULTY);

                // GameActivity 在主线程收到消息，用 Intent 启动 ScoreBoardActivity，把分数和难度作为 extra 传过去
                Intent intent = new Intent(GameActivity.this, ScoreBoardActivity.class);
                intent.putExtra(ScoreBoardActivity.EXTRA_SCORE, score);
                intent.putExtra(ScoreBoardActivity.EXTRA_DIFFICULTY, difficulty);
                startActivity(intent);
                // 等 game_over 音效播放完再结束游戏页，避免立即释放 SoundPool 截断音效
                mHandler.postDelayed(GameActivity.this::finish, 1000);
            }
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

        // 接收 MainActivity 传来的参数
        boolean musicEnabled = getIntent().getBooleanExtra(EXTRA_MUSIC_ENABLED, true);
        MyMediaPlayer.setEnabled(musicEnabled);
        MySoundPool.setEnabled(musicEnabled);
        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);

        // 根据难度创建不同的游戏对象
        BaseGame game;
        if (BaseGame.DIFFICULTY_HARD.equals(difficulty)) {
            game = new HardGame(this);
        } else if (BaseGame.DIFFICULTY_NORMAL.equals(difficulty)) {
            game = new NormalGame(this);
        } else {
            game = new EasyGame(this);
        }
        // 把游戏画面设置为 Activity 内容
        game.setGameOverHandler(mHandler);
        setContentView(game);
    }

    @Override
    protected void onDestroy() {
        mHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
        // 不在这里 release 音频资源：MediaPlayer/SoundPool.release() 可能等待
        // AudioTrack 释放，在排行榜显示期间阻塞主线程，造成点击无响应/ANR。
        // 游戏结束时 BaseGame 已 stopAll/pauseAll，资源留给下一次游戏复用。
    }
}
