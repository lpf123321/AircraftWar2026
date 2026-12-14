package edu.hitsz;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import edu.hitsz.application.BaseGame;
import edu.hitsz.record.Record;
import edu.hitsz.record.RecordDbDao;
import edu.hitsz.scoreboard.RankAdapter;

/**
 * 排行榜页面。
 *
 * <p>接收游戏结束传入的分数和难度；使用 SQLite 按难度保存和读取记录，
 * 然后交给 RankAdapter 展示。</p>
 */
public class ScoreBoardActivity extends AppCompatActivity {

    public static final String EXTRA_SCORE = "extra_score";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    private RecordDbDao recordDao;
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

        setContentView(R.layout.activity_score_board); // 加载布局文件

        View root = findViewById(R.id.scoreBoardRoot);
        final int baseBottomPadding = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    baseBottomPadding + navBottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);

        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        if (difficulty == null) {
            difficulty = BaseGame.DIFFICULTY_NORMAL;
        }
        int score = getIntent().getIntExtra(EXTRA_SCORE, -1);

        // 游戏结束自动保存成绩
        recordDao = new RecordDbDao(getApplicationContext(), difficulty);
        if (savedInstanceState == null && score >= 0) {
            saveGameResult(score);
        }

        ListView lvRank = findViewById(R.id.lvRank);
        View emptyView = findViewById(R.id.emptyView);
        lvRank.setEmptyView(emptyView);

        // 页面展示：查询数据库，得到List<Record>，最后交给 Adapter
        adapter = new RankAdapter(this, recordDao.getAllRecords(), this::onDeleteRecord);
        lvRank.setAdapter(adapter);

        // 绑定到ListView
        TextView subtitle = findViewById(R.id.scoreboardSubtitle);
        subtitle.setText(getString(R.string.scoreboard_subtitle_with_difficulty,
                difficultyLabel(difficulty)));

        findViewById(R.id.btnAddRecord).setOnClickListener(
                v -> showAddRecordDialog()); // 绑定添加按钮
    }

    /**
     * 仿照 Windows 版填写玩家名并新增一条记录。
     * 分数由用户输入，时间自动生成。
     */
    private void showAddRecordDialog() {
        View content = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_record, null);
        EditText etName = content.findViewById(R.id.etName);
        EditText etScore = content.findViewById(R.id.etScore);
        etName.setText(R.string.default_player_name);
        etName.setSelection(etName.getText().length());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.scoreboard_add_title)
                .setView(content)
                .setNegativeButton(R.string.scoreboard_cancel, null)
                .setPositiveButton(R.string.scoreboard_add_confirm, null)
                .create();
        // 输入法弹出后对话框会上移；避免用户点到原“添加”位置时误触外部而关闭
        dialog.setCanceledOnTouchOutside(false);

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = getString(R.string.default_player_name);
                    }

                    int score;
                    try {
                        score = Integer.parseInt(etScore.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        etScore.setError(getString(R.string.scoreboard_add_invalid_score));
                        return;
                    }
                    if (score < 0) {
                        etScore.setError(getString(R.string.scoreboard_add_invalid_score));
                        return;
                    }

                    recordDao.doAdd(new Record(name, score, currentTime()));
                    adapter.setData(recordDao.getAllRecords());
                    dialog.dismiss();
                    Toast.makeText(this, R.string.scoreboard_add_success,
                            Toast.LENGTH_SHORT).show();
                }));

        dialog.show();
    }

    private void saveGameResult(int score) {
        String name = getString(R.string.default_player_name);
        recordDao.doAdd(new Record(name, score, currentTime()));
    }

    private String currentTime() {
        return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                .format(new Date());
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
        recordDao.doDelete(record);
        // setData 内部会调用 notifyDataSetChanged() 刷新列表
        adapter.setData(recordDao.getAllRecords());
        Toast.makeText(this, R.string.scoreboard_delete_success,
                Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (recordDao != null) {
            recordDao.close();
        }
        super.onDestroy();
    }
}
