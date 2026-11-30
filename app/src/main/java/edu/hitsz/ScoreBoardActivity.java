package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.record.Record;
import edu.hitsz.record.RecordDao;
import edu.hitsz.record.RecordDaoImpl;
import edu.hitsz.scoreboard.RankAdapter;

/**
 * 排行榜页面。
 *
 * <p>使用 Android 文件存储 DAO 读取已有记录并展示；
 * 删除记录后重新读取数据并刷新 ListView。</p>
 */
public class ScoreBoardActivity extends AppCompatActivity {

    private RecordDao recordDao;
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

        recordDao = new RecordDaoImpl(getApplicationContext());
        adapter = new RankAdapter(this, recordDao.getAllRecords(), this::onDeleteRecord);
        lvRank.setAdapter(adapter);

        findViewById(R.id.btnAddRecord).setOnClickListener(
                v -> Toast.makeText(this, R.string.scoreboard_add_pending,
                        Toast.LENGTH_SHORT).show());
    }

    private void onDeleteRecord(Record record, int position) {
        recordDao.doDelete(record.getTime());
        // setData 内部会调用 notifyDataSetChanged() 刷新列表
        adapter.setData(recordDao.getAllRecords());
    }
}
