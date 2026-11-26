package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.application.BaseGame;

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
                v -> startGame(BaseGame.DIFFICULTY_EASY));
        findViewById(R.id.btnNormal).setOnClickListener(
                v -> startGame(BaseGame.DIFFICULTY_NORMAL));
        findViewById(R.id.btnHard).setOnClickListener(
                v -> startGame(BaseGame.DIFFICULTY_HARD));
    }

    /**
     * 把选中的难度通过 Intent 传给 GameActivity，由 GameActivity 创建对应游戏场景。
     */
    private void startGame(String difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
    }
}
