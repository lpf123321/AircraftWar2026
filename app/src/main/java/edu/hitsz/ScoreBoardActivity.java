package edu.hitsz;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * 排行榜页面。
 *
 * <p>当前完成页面骨架：表头、ListView、单行布局和“添加记录”按钮。
 * 数据源、Adapter、删除逻辑与持久化将在后续步骤接入。</p>
 */
public class ScoreBoardActivity extends AppCompatActivity {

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

        findViewById(R.id.btnAddRecord).setOnClickListener(
                v -> Toast.makeText(this, R.string.scoreboard_add_pending,
                        Toast.LENGTH_SHORT).show());
    }
}
