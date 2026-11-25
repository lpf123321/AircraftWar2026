package edu.hitsz.application;

/**
 * 游戏逻辑分辨率配置。
 *
 * <p>原 Windows 版 {@code Main} 中的窗口尺寸常量迁移到这里。
 * 实体类、碰撞判定和生成位置统一使用这套逻辑坐标；
 * {@link BaseGame} 在绘制时通过 Canvas 缩放适配手机真实屏幕。</p>
 */
public final class GameConfig {

    public static final int WINDOW_WIDTH = 512;
    public static final int WINDOW_HEIGHT = 768;

    private GameConfig() {
    }
}
