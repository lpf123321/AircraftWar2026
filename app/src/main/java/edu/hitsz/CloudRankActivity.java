package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.List;

import edu.hitsz.cloud.CloudRankAdapter;
import edu.hitsz.cloud.CloudRecord;
import edu.hitsz.network.CloudRankClient;
import edu.hitsz.network.NetworkConfig;

/**
 * 云排行榜页面。
 *
 * <p>通过 HTTP 从服务端拉取榜单，展示玩家名、难度、分数和上传时间。</p>
 */
public class CloudRankActivity extends AppCompatActivity {

    private CloudRankAdapter adapter;
    private CloudRankClient client;
    private ProgressBar progress;
    private TextView status;
    private TextView refreshButton;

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

        adapter = new CloudRankAdapter(this);
        listView.setAdapter(adapter);

        client = new CloudRankClient(this);
        refreshButton.setOnClickListener(v -> fetch());
        findViewById(R.id.btnCloudBack).setOnClickListener(v -> finish());

        fetch();
    }

    private void fetch() {
        progress.setVisibility(View.VISIBLE);
        status.setText(R.string.cloud_loading);
        refreshButton.setEnabled(false);

        client.fetch(null, new CloudRankClient.FetchCallback() {
            @Override
            public void onSuccess(List<CloudRecord> records) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                adapter.setData(records);
                progress.setVisibility(View.GONE);
                refreshButton.setEnabled(true);
                status.setText(getString(R.string.cloud_load_success, records.size()));
            }

            @Override
            public void onFailure(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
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
