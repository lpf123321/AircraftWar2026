package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import androidx.annotation.NonNull;

import edu.hitsz.R;

/**
 * 游戏画面基类：SurfaceView + 子线程绘制循环。
 *
 * <p>对应实验二“将 BaseGame 重构为 SurfaceView 的子类”：</p>
 * <ul>
 *     <li>实现 {@link SurfaceHolder.Callback} 与 {@link Runnable}；</li>
 *     <li>surfaceCreated：加载图片、置绘制标志位为 true、启动绘制线程；</li>
 *     <li>surfaceChanged：获取真实屏幕宽高；</li>
 *     <li>surfaceDestroyed：置绘制标志位为 false，等待绘制线程退出；</li>
 *     <li>run()：lockCanvas → 绘制 → unlockCanvasAndPost。</li>
 * </ul>
 *
 * <p>当前版本完成“背景 + 英雄机”画面与触屏拖动控制，同时预留
 * {@link #updateGame()} 与 {@link #drawGame(Canvas)} 两个钩子，
 * 供后续接入敌机、子弹、碰撞与计分逻辑。</p>
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";

    /** 目标帧间隔，约 60 FPS。 */
    private static final long FRAME_INTERVAL_MS = 16L;

    /** 英雄机宽度占屏幕宽度的比例。 */
    private static final float HERO_WIDTH_RATIO = 0.16f;

    /** 英雄机初始中心位置占屏幕高度的比例。 */
    private static final float HERO_CENTER_Y_RATIO = 0.87f;

    private final SurfaceHolder surfaceHolder;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();

    /** 绘制线程。 */
    private Thread drawThread;

    /** 绘制循环标志位，surfaceDestroyed 时置为 false。 */
    private volatile boolean running;

    private volatile int screenWidth;
    private volatile int screenHeight;

    private Bitmap backgroundBitmap;
    private Bitmap heroBitmap;

    /** 背景滚动偏移量。 */
    private float backgroundOffset;

    /** 英雄机中心坐标，由触屏事件更新，绘制线程读取。 */
    private volatile float heroX;
    private volatile float heroY;
    private boolean heroPositionInitialized;

    public BaseGame(Context context) {
        super(context);
        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);
        setFocusable(true);
        setClickable(true);
        setKeepScreenOn(true);

        // 用 View.OnTouchListener 替换 Windows 版的 HeroController 鼠标监听
        setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_MOVE:
                        moveHeroTo(event.getX(), event.getY());
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    /**
     * Surface 首次创建：加载图片资源、启动绘制线程。
     */
    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        loadImages();

        if (drawThread != null && drawThread.isAlive()) {
            running = true;
            return;
        }

        running = true;
        drawThread = new Thread(this, "BaseGame-DrawThread");
        drawThread.start();
    }

    /**
     * Surface 尺寸变化：记录真实屏幕宽高，后续按比例绘制，避免写死像素。
     */
    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        screenWidth = width;
        screenHeight = height;
        backgroundOffset = 0f;

        if (!heroPositionInitialized) {
            heroX = width / 2f;
            heroY = height * HERO_CENTER_Y_RATIO;
            heroPositionInitialized = true;
        } else {
            // 屏幕尺寸变化后重新限制英雄机位置，避免跑出边界
            moveHeroTo(heroX, heroY);
        }
    }

    /**
     * Surface 销毁：停止绘制线程，避免退出界面后线程仍在跑。
     */
    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        running = false;

        Thread thread = drawThread;
        drawThread = null;
        if (thread != null) {
            try {
                thread.join(1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (thread.isAlive()) {
                Log.w(TAG, "绘制线程未在 1 秒内退出");
            }
        }

        // 线程确认结束后再回收图片，避免绘制线程访问已回收的 Bitmap
        if (thread == null || !thread.isAlive()) {
            recycleBitmaps();
        }
    }

    /**
     * 绘制循环：判断标志位 → 锁定画布 → 绘制 → 解锁并提交。
     */
    @Override
    public void run() {
        while (running) {
            long frameStart = SystemClock.uptimeMillis();
            Canvas canvas = null;
            try {
                canvas = surfaceHolder.lockCanvas();
                if (canvas != null) {
                    synchronized (surfaceHolder) {
                        updateFrame();
                        drawFrame(canvas);
                    }
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "绘制帧失败", e);
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas);
                    } catch (RuntimeException e) {
                        Log.e(TAG, "提交画布失败", e);
                    }
                }
            }

            long elapsed = SystemClock.uptimeMillis() - frameStart;
            long sleepTime = FRAME_INTERVAL_MS - elapsed;
            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    running = false;
                }
            }
        }
    }

    /**
     * 每帧更新。子类可覆盖以接入对象移动、碰撞、计分等逻辑。
     */
    protected void updateFrame() {
        if (screenHeight > 0) {
            backgroundOffset += 1f;
            if (backgroundOffset >= screenHeight) {
                backgroundOffset -= screenHeight;
            }
        }
        updateGame();
    }

    /**
     * 游戏逻辑钩子，供子类接入飞机、子弹、道具的更新与碰撞检测。
     */
    protected void updateGame() {
    }

    /**
     * 绘制一帧：背景 → 游戏对象 → 英雄机。
     */
    protected void drawFrame(Canvas canvas) {
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }
        drawBackground(canvas);
        drawGame(canvas);
        drawHero(canvas);
    }

    /**
     * 游戏对象绘制钩子，供子类绘制敌机、子弹、道具等。
     * 英雄机由基类最后绘制，保证其显示在最上层。
     */
    protected void drawGame(Canvas canvas) {
    }

    /**
     * 背景上下拼接并滚动：两个屏幕高度的背景循环移动。
     */
    private void drawBackground(Canvas canvas) {
        Bitmap background = backgroundBitmap;
        if (background == null) {
            return;
        }

        srcRect.set(0, 0, background.getWidth(), background.getHeight());

        dstRect.set(0f, backgroundOffset - screenHeight, screenWidth, backgroundOffset);
        canvas.drawBitmap(background, srcRect, dstRect, paint);

        dstRect.set(0f, backgroundOffset, screenWidth, backgroundOffset + screenHeight);
        canvas.drawBitmap(background, srcRect, dstRect, paint);
    }

    /**
     * 按屏幕比例绘制英雄机，位置由触屏坐标决定。
     */
    private void drawHero(Canvas canvas) {
        Bitmap hero = heroBitmap;
        if (hero == null) {
            return;
        }

        float heroWidth = getHeroWidth();
        float heroHeight = getHeroHeight();
        float left = heroX - heroWidth / 2f;
        float top = heroY - heroHeight / 2f;

        dstRect.set(left, top, left + heroWidth, top + heroHeight);
        canvas.drawBitmap(hero, null, dstRect, paint);
    }

    /**
     * 把英雄机中心移动到触屏坐标，并限制在屏幕范围内。
     */
    private void moveHeroTo(float x, float y) {
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        float halfWidth = getHeroWidth() / 2f;
        float halfHeight = getHeroHeight() / 2f;
        heroX = Math.max(halfWidth, Math.min(x, screenWidth - halfWidth));
        heroY = Math.max(halfHeight, Math.min(y, screenHeight - halfHeight));
    }

    private float getHeroWidth() {
        return screenWidth * HERO_WIDTH_RATIO;
    }

    private float getHeroHeight() {
        Bitmap hero = heroBitmap;
        if (hero == null || hero.getWidth() == 0) {
            return 0f;
        }
        return getHeroWidth() * hero.getHeight() / hero.getWidth();
    }

    /**
     * 在 surfaceCreated 中一次性加载并缓存图片，循环中不再重复 decode。
     */
    private void loadImages() {
        if (backgroundBitmap == null) {
            backgroundBitmap = decodeResource(R.drawable.bg);
        }
        if (heroBitmap == null) {
            heroBitmap = decodeResource(R.drawable.hero);
        }
        if (backgroundBitmap == null || heroBitmap == null) {
            Log.e(TAG, "背景或英雄机图片加载失败");
        }
    }

    /**
     * 游戏图片按原始像素加载，不随设备密度缩放；绘制时再按屏幕比例缩放。
     */
    private Bitmap decodeResource(int resId) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        return BitmapFactory.decodeResource(getResources(), resId, options);
    }

    private void recycleBitmaps() {
        if (backgroundBitmap != null) {
            backgroundBitmap.recycle();
            backgroundBitmap = null;
        }
        if (heroBitmap != null) {
            heroBitmap.recycle();
            heroBitmap = null;
        }
    }

    protected int getScreenWidth() {
        return screenWidth;
    }

    protected int getScreenHeight() {
        return screenHeight;
    }
}
