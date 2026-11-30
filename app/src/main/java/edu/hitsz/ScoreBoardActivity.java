package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.ArrayList;

import edu.hitsz.record.Record;
import edu.hitsz.scoreboard.RankAdapter;

/**
 * 排行榜页面。
 *
 * <p>当前完成页面骨架、ListView、单行布局和 RankAdapter。
 * 数据源、删除持久化与 SQLite 将在后续步骤接入。</p>
 */
public class ScoreBoardActivity extends AppCompatActivity {

    private RankAdapter adapter;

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

        setContentView(R.layout.activity_score_board);

        ListView lvRank = findViewById(R.id.lvRank);
        View emptyView = findViewById(R.id.emptyView);
        lvRank.setEmptyView(emptyView);

        adapter = new RankAdapter(this, new ArrayList<>(), this::onDeleteRecord);
        lvRank.setAdapter(adapter);

        findViewById(R.id.btnAddRecord).setOnClickListener(
                v -> Toast.makeText(this, R.string.scoreboard_add_pending,
                        Toast.LENGTH_SHORT).show());
    }

    private void onDeleteRecord(Record record, int position) {
        // 当前仅从内存列表删除；后续接入 DAO 后同步删除持久化数据
        adapter.removeRecord(record);
    }
}
