package edu.hitsz;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.application.BaseGame;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "game_settings";
    private static final String KEY_MUSIC_ENABLED = "music_enabled";

    private SwitchCompat switchMusic;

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
        setupMusicSwitch();

        // 创建三个难度按钮，基于监听的事件处理方法
        findViewById(R.id.btnEasy).setOnClickListener(
                v -> startGame(BaseGame.DIFFICULTY_EASY));
        findViewById(R.id.btnNormal).setOnClickListener(
                v -> startGame(BaseGame.DIFFICULTY_NORMAL));
        findViewById(R.id.btnHard).setOnClickListener(
                v -> startGame(BaseGame.DIFFICULTY_HARD));

        // 双人对战入口
        findViewById(R.id.cardPvp).setOnClickListener(
                v -> startActivity(new Intent(this, PvpActivity.class)));

        // 云排行榜入口
        findViewById(R.id.btnCloudRank).setOnClickListener(
                v -> startActivity(new Intent(this, CloudRankActivity.class)));
    }

    private void setupMusicSwitch() {
        switchMusic = findViewById(R.id.switchMusic);
        SharedPreferences preferences =
                getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        switchMusic.setChecked(preferences.getBoolean(KEY_MUSIC_ENABLED, true));
        switchMusic.setOnCheckedChangeListener((buttonView, isChecked) ->
                preferences.edit().putBoolean(KEY_MUSIC_ENABLED, isChecked).apply());
    }

    /**
     * 把选中的难度和音乐开关状态通过 Intent 传给 GameActivity。
     * {@link startGame}->StartActivity->GameActivity.onCreate()->BaseGame 构造函数->surfaceCreated()
     */
    private void startGame(String difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
        intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, switchMusic.isChecked());
        startActivity(intent);
    }
}
