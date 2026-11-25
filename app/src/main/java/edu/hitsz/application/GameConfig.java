package edu.hitsz.application;

/**
 * 游戏全局配置。
 *
 * <p>原 Windows 版 {@code Main} 类中的窗口尺寸常量迁移到这里，
 * 使实体类不再依赖 Swing 入口类。Android 下由 {@link BaseGame}
 * 在 {@code surfaceChanged} 中写入真实屏幕宽高。</p>
 */
public final class GameConfig {

    /** Surface 尚未创建时使用的默认逻辑尺寸（与 Windows 版一致）。 */
    public static final int DEFAULT_WIDTH = 512;
    public static final int DEFAULT_HEIGHT = 768;

    /** 当前游戏画面宽高，单位像素。 */
    public static volatile int WINDOW_WIDTH = DEFAULT_WIDTH;
    public static volatile int WINDOW_HEIGHT = DEFAULT_HEIGHT;

    private GameConfig() {
    }

    /**
     * 由 SurfaceView 在屏幕尺寸变化时调用。
     */
    public static void updateScreenSize(int width, int height) {
        if (width > 0) {
            WINDOW_WIDTH = width;
        }
        if (height > 0) {
            WINDOW_HEIGHT = height;
        }
    }
}
