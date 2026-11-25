package edu.hitsz.application;

/**
 * 统一控制音效播放
 */
public class AudioManager {

    private static MusicThread bgmThread;
    private static MusicThread bossBgmThread;

    public static void playBgm() {
        if (bgmThread == null || !bgmThread.isAlive()) {
            bgmThread = new MusicThread("src/videos/bgm.wav");
            bgmThread.setLoop(true);
            bgmThread.start();
        }
    }

    public static void stopBgm() {
        if (bgmThread != null) {
            bgmThread.stopMusic();
            bgmThread = null;
        }
    }

    public static void playBossBgm() {
        if (bossBgmThread == null || !bossBgmThread.isAlive()) {
            bossBgmThread = new MusicThread("src/videos/bgm_boss.wav");
            bossBgmThread.setLoop(true);
            bossBgmThread.start();
        }
    }

    public static void stopBossBgm() {
        if (bossBgmThread != null) {
            bossBgmThread.stopMusic();
            bossBgmThread = null;
        }
    }

    public static void playBulletHit() {
        MusicThread thread = new MusicThread("src/videos/bullet_hit.wav");
        thread.start();
    }

    public static void playBombExplosion() {
        MusicThread thread = new MusicThread("src/videos/bomb_explosion.wav");
        thread.start();
    }

    public static void playGetSupply() {
        MusicThread thread = new MusicThread("src/videos/get_supply.wav");
        thread.start();
    }

    public static void playGameOver() {
        MusicThread thread = new MusicThread("src/videos/game_over.wav");
        thread.start();
    }

    public static void stopAll() {
        stopBgm();
        stopBossBgm();
    }
}

