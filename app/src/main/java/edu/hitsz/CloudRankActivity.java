package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.List;
import java.util.Objects;

import edu.hitsz.cloud.CloudRankAdapter;
import edu.hitsz.cloud.CloudRecord;
import edu.hitsz.network.CloudRankClient;
import edu.hitsz.network.NetworkConfig;

/**
 * 云排行榜页面，支持按难度筛选。
 *
 * <p>每次切换 Spinner 都向服务端重新请求：</p>
 * <pre>
 * 全部   → /api/ranks
 * 简单   → /api/ranks?difficulty=EASY
 * 中等   → /api/ranks?difficulty=NORMAL
 * 困难   → /api/ranks?difficulty=HARD
 * </pre>
 */
public class CloudRankActivity extends AppCompatActivity {

    private CloudRankAdapter adapter;
    private CloudRankClient client;
    private ProgressBar progress;
    private TextView status;
    private TextView refreshButton;
    private Spinner spinnerDifficulty;

    private String currentDifficulty;
    private int requestSequence;
    private boolean loading;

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

        setContentView(R.layout.activity_cloud_rank);

        TextView server = findViewById(R.id.tvCloudServer);
        server.setText(getString(R.string.cloud_subtitle, NetworkConfig.loadHost(this)));

        ListView listView = findViewById(R.id.lvCloudRank);
        View emptyView = findViewById(R.id.cloudEmpty);
        listView.setEmptyView(emptyView);

        progress = findViewById(R.id.cloudProgress);
        status = findViewById(R.id.tvCloudStatus);
        refreshButton = findViewById(R.id.btnCloudRefresh);
        spinnerDifficulty = findViewById(R.id.spinnerCloudDifficulty);

        adapter = new CloudRankAdapter(this);
        listView.setAdapter(adapter);

        client = new CloudRankClient(this);
        refreshButton.setOnClickListener(v -> fetch(selectedDifficulty()));
        findViewById(R.id.btnCloudBack).setOnClickListener(v -> finish());

        spinnerDifficulty.setSelection(0, false);
        spinnerDifficulty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view,
                                       int position, long id) {
                fetch(difficultyForPosition(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // 不需要处理
            }
        });

        fetch(null);
    }

    private String selectedDifficulty() {
        return difficultyForPosition(spinnerDifficulty.getSelectedItemPosition());
    }

    private static String difficultyForPosition(int position) {
        switch (position) {
            case 1:
                return "EASY";
            case 2:
                return "NORMAL";
            case 3:
                return "HARD";
            default:
                return null;
        }
    }

    /**
     * 拉取当前筛选条件的云榜单。
     * requestSequence 用于处理快速切换：只接受最后一次请求的回调，
     * 防止较慢的旧请求覆盖新筛选结果。
     */
    private void fetch(String difficulty) {
        if (loading && Objects.equals(difficulty, currentDifficulty)) {
            return;
        }

        final int sequence = ++requestSequence;
        currentDifficulty = difficulty;
        loading = true;

        progress.setVisibility(View.VISIBLE);
        status.setText(R.string.cloud_loading);
        refreshButton.setEnabled(false);

        client.fetch(difficulty, new CloudRankClient.FetchCallback() {
            @Override
            public void onSuccess(List<CloudRecord> records) {
                if (sequence != requestSequence || isFinishing() || isDestroyed()) {
                    return;
                }
                loading = false;
                adapter.setData(records);
                progress.setVisibility(View.GONE);
                refreshButton.setEnabled(true);
                status.setText(getString(R.string.cloud_load_success, records.size()));
            }

            @Override
            public void onFailure(String message) {
                if (sequence != requestSequence || isFinishing() || isDestroyed()) {
                    return;
                }
                loading = false;
                progress.setVisibility(View.GONE);
                refreshButton.setEnabled(true);
                status.setText(getString(R.string.cloud_load_failure, message));
                Toast.makeText(CloudRankActivity.this,
                        getString(R.string.cloud_load_failure, message),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }
}
