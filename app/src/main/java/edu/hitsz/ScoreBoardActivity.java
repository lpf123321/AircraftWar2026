package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import edu.hitsz.application.BaseGame;
import edu.hitsz.record.Record;
import edu.hitsz.record.RecordDao;
import edu.hitsz.record.RecordDaoImpl;
import edu.hitsz.scoreboard.RankAdapter;

/**
 * 排行榜页面。
 *
 * <p>接收游戏结束传入的分数和难度；第一次创建时写入对应难度的文件存储，
 * 然后读取该难度的已有记录并展示。</p>
 */
public class ScoreBoardActivity extends AppCompatActivity {

    public static final String EXTRA_SCORE = "extra_score";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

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

        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (difficulty == null) {
            difficulty = BaseGame.DIFFICULTY_NORMAL;
        }
        int score = getIntent().getIntExtra(EXTRA_SCORE, -1);

        recordDao = new RecordDaoImpl(getApplicationContext(), difficulty);
        if (savedInstanceState == null && score >= 0) {
            saveGameResult(difficulty, score);
        }

        ListView lvRank = findViewById(R.id.lvRank);
        View emptyView = findViewById(R.id.emptyView);
        lvRank.setEmptyView(emptyView);

        adapter = new RankAdapter(this, recordDao.getAllRecords(), this::onDeleteRecord);
        lvRank.setAdapter(adapter);

        TextView subtitle = findViewById(R.id.scoreboardSubtitle);
        subtitle.setText(getString(R.string.scoreboard_subtitle_with_difficulty,
                difficultyLabel(difficulty)));

        findViewById(R.id.btnAddRecord).setOnClickListener(
                v -> Toast.makeText(this, R.string.scoreboard_add_pending,
                        Toast.LENGTH_SHORT).show());
    }

    private void saveGameResult(String difficulty, int score) {
        String name = getString(R.string.default_player_name);
        String time = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                .format(new Date());
        recordDao.doAdd(new Record(name, score, time));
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

    private void onDeleteRecord(Record record, int position) {
        recordDao.doDelete(record.getTime());
        // setData 内部会调用 notifyDataSetChanged() 刷新列表
        adapter.setData(recordDao.getAllRecords());
    }
}
