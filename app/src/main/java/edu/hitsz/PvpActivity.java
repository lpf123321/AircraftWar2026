package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.network.GameClient;
import edu.hitsz.network.NetworkConfig;

/**
 * 联机对战连接页面。
 *
 * <p>第 3 步只完成连接、等待和匹配成功展示；
 * 真正的游戏画面和分数同步在第 4 步接入。</p>
 */
public class PvpActivity extends AppCompatActivity implements GameClient.Listener {

    private EditText etHost;
    private EditText etPort;
    private EditText etName;
    private TextView tvStatus;
    private ProgressBar progress;
    private Button btnConnect;

    private GameClient client;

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
        tvStatus = findViewById(R.id.tvPvpStatus);
        progress = findViewById(R.id.pvpProgress);
        btnConnect = findViewById(R.id.btnConnect);

        etHost.setText(NetworkConfig.loadHost(this));
        etPort.setText(String.valueOf(NetworkConfig.loadPort(this)));
        etName.setText(NetworkConfig.loadName(this));

        btnConnect.setOnClickListener(v -> connect());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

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
        NetworkConfig.save(this, host, port, name);

        closeClient();
        client = new GameClient();
        setConnectingUi();
        client.connect(host, port, name, this);
    }

    private void setConnectingUi() {
        etHost.setEnabled(false);
        etPort.setEnabled(false);
        etName.setEnabled(false);
        btnConnect.setEnabled(false);
        btnConnect.setText(R.string.pvp_connecting);
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.pvp_connecting);
    }

    private void resetToIdle(int statusRes) {
        resetToIdle(getString(statusRes));
    }

    private void resetToIdle(String status) {
        closeClient();
        etHost.setEnabled(true);
        etPort.setEnabled(true);
        etName.setEnabled(true);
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

    @Override
    public void onConnected() {
        if (!isActive()) {
            return;
        }
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.pvp_connected);
    }

    @Override
    public void onWaiting() {
        if (!isActive()) {
            return;
        }
        progress.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.pvp_waiting);
    }

    @Override
    public void onStart(int player, String opponent) {
        if (!isActive()) {
            return;
        }
        progress.setVisibility(View.GONE);
        btnConnect.setEnabled(false);
        btnConnect.setText(R.string.pvp_matched_short);
        tvStatus.setText(getString(R.string.pvp_matched, opponent));
        Toast.makeText(this, R.string.pvp_matched_hint, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onScore(int player, int score) {
        // 第 4 步接入游戏画面后更新对手分数。
    }

    @Override
    public void onOpponentDead(int score) {
        if (isActive()) {
            tvStatus.setText(getString(R.string.pvp_opponent_dead, score));
        }
    }

    @Override
    public void onResult(int winner, int myScore, int opponentScore) {
        if (isActive()) {
            tvStatus.setText(getString(R.string.pvp_result, myScore, opponentScore));
        }
    }

    @Override
    public void onOpponentLeft() {
        if (isActive()) {
            resetToIdle(getString(R.string.pvp_opponent_left));
        }
    }

    @Override
    public void onError(String message) {
        if (isActive()) {
            resetToIdle(getString(R.string.pvp_error, message));
        }
    }

    @Override
    public void onDisconnected() {
        if (isActive()) {
            resetToIdle(getString(R.string.pvp_disconnected));
        }
    }

    @Override
    protected void onDestroy() {
        closeClient();
        super.onDestroy();
    }
}
