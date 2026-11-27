package edu.hitsz.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import edu.hitsz.R;

/**
 * 使用 SoundPool 播放游戏短音效。
 *
 * <p>按实验三 PPT 的要求封装：</p>
 * <ul>
 *     <li>{@code bullet_hit.wav}：子弹击中；</li>
 *     <li>{@code bomb_explosion.wav}：炸弹道具爆炸；</li>
 *     <li>{@code get_supply.wav}：拾取非炸弹道具；</li>
 *     <li>{@code game_over.wav}：游戏结束。</li>
 * </ul>
 */
public final class MySoundPool {

    private static final String TAG = "MySoundPool";

    private static volatile SoundPool soundPool;
    private static int bulletHitId;
    private static int bombExplosionId;
    private static int getSupplyId;
    private static int gameOverId;

    private static volatile boolean enabled = true;

    private MySoundPool() {
    }

    /**
     * 预加载全部音效，避免游戏过程中重复加载。
     */
    public static synchronized void init(Context context) {
        if (soundPool != null) {
            return;
        }

        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        SoundPool pool = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(5)
                .build();

        Context appContext = context.getApplicationContext();
        bulletHitId = pool.load(appContext, R.raw.bullet_hit, 1);
        bombExplosionId = pool.load(appContext, R.raw.bomb_explosion, 1);
        getSupplyId = pool.load(appContext, R.raw.get_supply, 1);
        gameOverId = pool.load(appContext, R.raw.game_over, 1);
        soundPool = pool;
    }

    public static void setEnabled(boolean enabled) {
        MySoundPool.enabled = enabled;
        SoundPool pool = soundPool;
        if (!enabled && pool != null) {
            pool.autoPause();
        }
    }

    public static void playBulletHit() {
        play(bulletHitId);
    }

    public static void playBombExplosion() {
        play(bombExplosionId);
    }

    public static void playGetSupply() {
        play(getSupplyId);
    }

    public static void playGameOver() {
        play(gameOverId);
    }

    private static synchronized void play(int soundId) {
        SoundPool pool = soundPool;
        if (!enabled || pool == null || soundId == 0) {
            return;
        }
        try {
            pool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f);
        } catch (RuntimeException e) {
            Log.e(TAG, "播放音效失败, soundId=" + soundId, e);
        }
    }

    /**
     * 游戏页面销毁时释放 SoundPool。
     */
    public static synchronized void release() {
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        bulletHitId = 0;
        bombExplosionId = 0;
        getSupplyId = 0;
        gameOverId = 0;
    }
}
