package edu.hitsz;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        // 深色菜单背景，状态栏/导航栏使用浅色图标
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }

        setContentView(R.layout.activity_main);

        findViewById(R.id.btnEasy).setOnClickListener(
                v -> showDifficultySelected(getString(R.string.menu_easy)));
        findViewById(R.id.btnNormal).setOnClickListener(
                v -> showDifficultySelected(getString(R.string.menu_normal)));
        findViewById(R.id.btnHard).setOnClickListener(
                v -> showDifficultySelected(getString(R.string.menu_hard)));
    }

    private void showDifficultySelected(String difficulty) {
        // 页面跳转和难度参数传递将在下一步接入 GameActivity
        Toast.makeText(this, "已选择「" + difficulty + "」难度，游戏场景跳转待实现",
                Toast.LENGTH_SHORT).show();
    }
}
