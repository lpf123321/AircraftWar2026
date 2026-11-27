package edu.hitsz.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

import edu.hitsz.R;

/**
 * 使用 MediaPlayer 播放游戏背景音乐。
 *
 * <p>按实验三 PPT 的要求封装：</p>
 * <ul>
 *     <li>{@code bgm.wav}：游戏背景音乐；</li>
 *     <li>{@code bgm_boss.wav}：Boss 背景音乐；</li>
 *     <li>Boss 背景音乐播放时暂停普通背景音乐，Boss 结束后恢复。</li>
 * </ul>
 */
public final class MyMediaPlayer {

    private static final String TAG = "MyMediaPlayer";

    private static MediaPlayer bgmPlayer;
    private static MediaPlayer bossBgmPlayer;
    private static Context appContext;

    private static boolean enabled = true;
    private static boolean bossPlaying;

    private MyMediaPlayer() {
    }

    /**
     * 使用 ApplicationContext 初始化，避免持有 Activity。
     */
    public static synchronized void init(Context context) {
        if (appContext == null) {
            appContext = context.getApplicationContext();
        }
    }

    public static synchronized void setEnabled(boolean enabled) {
        if (MyMediaPlayer.enabled == enabled) {
            return;
        }
        MyMediaPlayer.enabled = enabled;
        if (!enabled) {
            pauseBgm();
            pauseBossBgm();
        } else if (bossPlaying) {
            startBossBgm();
        } else {
            startBgm();
        }
    }

    /**
     * 播放普通游戏背景音乐。
     */
    public static synchronized void playBgm() {
        if (!enabled || bossPlaying) {
            return;
        }
        startBgm();
    }

    /**
     * 播放 Boss 背景音乐；播放前暂停普通背景音乐。
     */
    public static synchronized void playBossBgm() {
        if (!enabled) {
            return;
        }
        bossPlaying = true;
        pauseBgm();
        startBossBgm();
    }

    /**
     * Boss 结束：停止 Boss 音乐并恢复普通背景音乐。
     */
    public static synchronized void stopBossBgm() {
        bossPlaying = false;
        pauseBossBgm();
        if (enabled) {
            startBgm();
        }
    }

    /**
     * Surface 销毁时暂停音乐，Surface 重建后可重新播放。
     */
    public static synchronized void pauseAll() {
        pauseBgm();
        pauseBossBgm();
    }

    /**
     * 游戏结束时停止全部背景音乐。
     */
    public static synchronized void stopAll() {
        bossPlaying = false;
        pauseBgm();
        pauseBossBgm();
    }

    /**
     * 游戏页面销毁时释放 MediaPlayer 资源。
     */
    public static synchronized void release() {
        releaseBgm();
        releaseBossBgm();
        bossPlaying = false;
        appContext = null;
    }

    private static void startBgm() {
        if (appContext == null) {
            return;
        }
        if (bgmPlayer == null) {
            bgmPlayer = createPlayer(R.raw.bgm);
        }
        if (bgmPlayer == null) {
            return;
        }
        try {
            if (!bgmPlayer.isPlaying()) {
                bgmPlayer.start();
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "播放背景音乐失败", e);
        }
    }

    private static void startBossBgm() {
        if (appContext == null) {
            return;
        }
        if (bossBgmPlayer == null) {
            bossBgmPlayer = createPlayer(R.raw.bgm_boss);
        }
        if (bossBgmPlayer == null) {
            return;
        }
        try {
            if (!bossBgmPlayer.isPlaying()) {
                bossBgmPlayer.start();
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "播放 Boss 背景音乐失败", e);
        }
    }

    private static void pauseBgm() {
        try {
            if (bgmPlayer != null && bgmPlayer.isPlaying()) {
                bgmPlayer.pause();
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "暂停背景音乐失败", e);
        }
    }

    private static void pauseBossBgm() {
        try {
            if (bossBgmPlayer != null && bossBgmPlayer.isPlaying()) {
                bossBgmPlayer.pause();
            }
        } catch (IllegalStateException e) {
            Log.e(TAG, "暂停 Boss 背景音乐失败", e);
        }
    }

    private static MediaPlayer createPlayer(int resId) {
        try {
            MediaPlayer player = MediaPlayer.create(appContext, resId);
            if (player != null) {
                player.setLooping(true);
            }
            return player;
        } catch (RuntimeException e) {
            Log.e(TAG, "创建 MediaPlayer 失败, resId=" + resId, e);
            return null;
        }
    }

    private static void releaseBgm() {
        if (bgmPlayer != null) {
            try {
                bgmPlayer.release();
            } catch (RuntimeException e) {
                Log.e(TAG, "释放背景音乐失败", e);
            }
            bgmPlayer = null;
        }
    }

    private static void releaseBossBgm() {
        if (bossBgmPlayer != null) {
            try {
                bossBgmPlayer.release();
            } catch (RuntimeException e) {
                Log.e(TAG, "释放 Boss 背景音乐失败", e);
            }
            bossBgmPlayer = null;
        }
    }
}
