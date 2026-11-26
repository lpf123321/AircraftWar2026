package edu.hitsz;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;

/**
 * 游戏页面：根据难度选择页传入的 Intent 参数创建对应的游戏场景。
 */
public class GameActivity extends AppCompatActivity {

    /** Intent 中传递难度参数的 key。 */
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";

    /** Intent 中传递音乐开关状态的 key。 */
    public static final String EXTRA_MUSIC_ENABLED = "extra_music_enabled";

    /** 音乐开关状态，供后续音频模块读取。 */
    private boolean musicEnabled = true;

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

        musicEnabled = getIntent().getBooleanExtra(EXTRA_MUSIC_ENABLED, true);

        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        BaseGame game;
        if (BaseGame.DIFFICULTY_HARD.equals(difficulty)) {
            game = new HardGame(this);
        } else if (BaseGame.DIFFICULTY_NORMAL.equals(difficulty)) {
            game = new NormalGame(this);
        } else {
            game = new EasyGame(this);
        }
        setContentView(game);
    }

    public boolean isMusicEnabled() {
        return musicEnabled;
    }
}
