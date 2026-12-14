package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AceFactory;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.BossFactory;
import edu.hitsz.aircraft.EliteFactory;
import edu.hitsz.aircraft.ElitePlusFactory;
import edu.hitsz.aircraft.EnemyFactory;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobFactory;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.basic.Observer;
import edu.hitsz.basic.Publisher;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.item.BaseItem;
import edu.hitsz.item.BombItem;
import edu.hitsz.music.MyMediaPlayer;
import edu.hitsz.music.MySoundPool;
import edu.hitsz.strategy.StraightShootStrategy;

/**
 * 游戏画面基类：SurfaceView + 子线程绘制循环。
 *
 * <p>对应实验二“将 BaseGame 重构为 SurfaceView 的子类”：</p>
 * <ul>
 *     <li>实现 {@link SurfaceHolder.Callback} 与 {@link Runnable}；</li>
 *     <li>surfaceCreated：加载图片、置绘制标志位为 true、启动绘制线程；</li>
 *     <li>surfaceChanged：获取真实屏幕宽高并计算缩放比例；</li>
 *     <li>surfaceDestroyed：置绘制标志位为 false，等待绘制线程退出；</li>
 *     <li>run()：lockCanvas → 更新/绘制 → unlockCanvasAndPost。</li>
 * </ul>
 *
 * <p>游戏内部统一使用 {@link GameConfig} 的 512×768 逻辑坐标，
 * 绘制时通过 Canvas 缩放适配真实屏幕；触摸坐标反向换算到逻辑坐标。
 * 敌机、子弹、道具都在这里生成、移动、碰撞、计分并绘制。</p>
 * <p>
 *     {@link SurfaceView} 有独立的绘制表面，可以在子线程，游戏循环不会阻塞主线程
 * </p>
 */
public class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";

    /** 目标帧间隔，约 60 FPS。 */
    private static final long FRAME_INTERVAL_MS = 16L;

    /** 逻辑刷新间隔，保持 Windows 版的 25 帧/秒。 */
    private static final long LOGIC_INTERVAL_MS = 40L;

    public static final String DIFFICULTY_EASY = "EASY";
    public static final String DIFFICULTY_NORMAL = "NORMAL";
    public static final String DIFFICULTY_HARD = "HARD";

    /** 游戏结束消息，由子线程发送给主线程 Handler。 */
    public static final int MSG_GAME_OVER = 1;

    /** 游戏结束消息中携带的分数、难度 key。 */
    public static final String KEY_SCORE = "game_score";
    public static final String KEY_DIFFICULTY = "game_difficulty";

    private static final int ENEMY_MAX_NUMBER = 5;

    private final SurfaceHolder surfaceHolder;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();

    /** 绘制线程。 */
    private Thread drawThread;

    /** 绘制循环标志位，surfaceDestroyed 时置为 false。 */
    private volatile boolean running;

    private volatile int screenWidth;
    private volatile int screenHeight;

    /** 逻辑坐标到屏幕坐标的缩放比例。 */
    private float scaleX = 1f;
    private float scaleY = 1f;

    private Bitmap backgroundBitmap;
    private HeroAircraft heroAircraft;

    private final List<AbstractAircraft> enemyAircrafts = new CopyOnWriteArrayList<>();
    private final List<BaseBullet> heroBullets = new CopyOnWriteArrayList<>();
    private final List<BaseBullet> enemyBullets = new CopyOnWriteArrayList<>();
    private final List<BaseItem> items = new CopyOnWriteArrayList<>();

    /** 背景滚动偏移量，单位屏幕像素。 */
    private float backgroundOffset;

    private volatile int score;
    private int enemySpawnCounter;
    private int heroShootCounter;
    private int enemyShootCounter;
    private long lastLogicTime;
    private volatile boolean gameOver;

    /** 当前难度。 */
    private final String difficulty;

    /** 难度参数，随难度和游戏时间变化。 */
    private double enemySpawnCycle;
    private double heroShootCycle;
    private double enemyShootCycle;
    private int mobHp;
    private int mobSpeedY;

    /** 当前游戏已进行的逻辑时间（毫秒）。 */
    private int time;

    /** Boss 状态与阈值。 */
    private boolean hasBoss;
    private int bossThreshold;
    private final int bossHp = 400;

    /** 主线程 Handler，用于接收游戏结束消息。 */
    private volatile Handler gameOverHandler;

    /** 是否为当前 BaseGame 实例首次创建英雄机，用于新开一局时重置状态。 */
    private boolean heroResetDone;

    public BaseGame(Context context) {
        this(context, DIFFICULTY_EASY);
    }

    protected BaseGame(Context context, String difficulty) {
        super(context);
        this.difficulty = difficulty;
        configureDifficulty();

        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);
        setFocusable(true);
        setClickable(true);
        setKeepScreenOn(true);

        textPaint.setColor(Color.RED);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextAlign(Paint.Align.LEFT);

        // 用 View.OnTouchListener 替换 Windows 版的 HeroController 鼠标监听
        setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                    moveHeroTo(event.getX(), event.getY());
                }
                return true;
            }
        });
    }

    /**
     * 根据难度初始化敌机生成周期、射击周期和敌机属性。
     */
    private void configureDifficulty() {
        if (DIFFICULTY_NORMAL.equals(difficulty)) {
            enemySpawnCycle = 20;
            heroShootCycle = 10;
            enemyShootCycle = 18;
            mobHp = 30;
            mobSpeedY = 10;
            bossThreshold = 300;
        } else if (DIFFICULTY_HARD.equals(difficulty)) {
            enemySpawnCycle = 15;
            heroShootCycle = 8;
            enemyShootCycle = 15;
            mobHp = 40;
            mobSpeedY = 12;
            bossThreshold = 300;
        } else {
            enemySpawnCycle = 30;
            heroShootCycle = 10;
            enemyShootCycle = 20;
            mobHp = 30;
            mobSpeedY = 10;
            bossThreshold = Integer.MAX_VALUE;
        }
    }

    public String getDifficulty() {
        return difficulty;
    }

    /**
     * 当前分数。联机页面会在主线程定时读取并同步给服务端。
     */
    public int getScore() {
        return score;
    }

    /**
     * 设置主线程 Handler，游戏结束时由子线程发送 {@link #MSG_GAME_OVER}。
     */
    public void setGameOverHandler(Handler handler) {
        this.gameOverHandler = handler;
    }

    /**
     * Surface 首次创建：加载图片资源、初始化音频、启动绘制线程。
     */
    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        loadImages();
        ensureHero();

        MyMediaPlayer.init(getContext());
        MySoundPool.init(getContext());
        if (!gameOver) {
            if (hasBoss) {
                MyMediaPlayer.playBossBgm();
            } else {
                MyMediaPlayer.playBgm();
            }
        }

        if (drawThread != null && drawThread.isAlive()) {
            running = true;
            return;
        }

        running = true;
        drawThread = new Thread(this, "BaseGame-DrawThread");
        drawThread.start();
    }

    /**
     * Surface 尺寸变化：记录真实屏幕宽高，计算逻辑坐标缩放比例。
     */
    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        screenWidth = width;
        screenHeight = height;
        if (width > 0 && height > 0) {
            scaleX = width / (float) GameConfig.WINDOW_WIDTH;
            scaleY = height / (float) GameConfig.WINDOW_HEIGHT;
        }
        backgroundOffset = 0f;
        ensureHero();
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
        // 图片由 ImageManager 统一缓存，Surface 销毁时只停止线程，不回收共享 Bitmap

        // 离开游戏画面时暂停音乐，Surface 重建后可恢复
        MyMediaPlayer.pauseAll();
    }

    /**
     * 绘制循环：判断标志位 → 锁定画布 → 更新/绘制 → 解锁并提交。
     */
    @Override
    public void run() {
        lastLogicTime = SystemClock.uptimeMillis();
        while (running) {
            long frameStart = SystemClock.uptimeMillis();
            Canvas canvas = null;
            try {
                canvas = surfaceHolder.lockCanvas(); // 拿到Surface的画布
                if (canvas != null) {
                    synchronized (surfaceHolder) {
                        updateFrame();     // 更新游戏状态
                        drawFrame(canvas); // 绘制背景、敌机、子弹、英雄机等
                    }
                }
            } catch (RuntimeException e) {
                Log.e(TAG, "绘制帧失败", e);
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas); // 提交这一帧
                    } catch (RuntimeException e) {
                        Log.e(TAG, "提交画布失败", e);
                    }
                }
            }

            long elapsed = SystemClock.uptimeMillis() - frameStart;
            long sleepTime = FRAME_INTERVAL_MS - elapsed; // 目标 16ms 一帧，约 60fps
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
     * 每帧更新：背景每个绘制帧移动一次，游戏逻辑按 40ms 固定步长推进。
     */
    private void updateFrame() {
        if (screenHeight > 0) {
            backgroundOffset += 1f;
            if (backgroundOffset >= screenHeight) {
                backgroundOffset -= screenHeight;
            }
        }

        long now = SystemClock.uptimeMillis();
        if (lastLogicTime == 0) {
            lastLogicTime = now;
        }
        int ticks = 0;
        while (now - lastLogicTime >= LOGIC_INTERVAL_MS && ticks < 3) {
            lastLogicTime += LOGIC_INTERVAL_MS;
            if (!gameOver) {
                updateGame();
            }
            ticks++;
        }
    }

    /**
     * 一次逻辑更新：生成敌机、射击、移动、碰撞、清理。
     */
    private void updateGame() {
        if (heroAircraft == null) {
            return;
        }
        time += (int) LOGIC_INTERVAL_MS;
        updateDifficultyAction();

        if (!hasBoss && score >= bossThreshold) {
            hasBoss = true;
            bossThreshold += 300;
            enemyAircrafts.add(new BossFactory(bossHp).createEnemy());
            MyMediaPlayer.playBossBgm();
        }

        spawnEnemyIfNeeded();
        shootAction();
        moveAction();
        crashCheckAction();
        postProcessAction();

        if (heroAircraft.getHp() <= 0 && !gameOver) {
            gameOver = true;
            MyMediaPlayer.stopAll();
            MySoundPool.playGameOver();

            // 子线程不能直接更新 UI：通过主线程 Handler 通知 GameActivity
            // 检测到英雄机死亡后，把分数和难度放进 Message 的 Bundle，通过主线程 Handler 发回 GameActivity。
            Handler handler = gameOverHandler;
            if (handler != null) {
                Message message = Message.obtain(handler, MSG_GAME_OVER);
                Bundle data = new Bundle();
                data.putInt(KEY_SCORE, score);
                data.putString(KEY_DIFFICULTY, difficulty);
                message.setData(data);
                handler.sendMessage(message);
            }

            // 关键：游戏结束后立即停止绘制线程。
            // 否则 BaseGame 仍以约 60fps 绘制背景，占满 CPU，
            // 导致排行榜页面的主线程收不到/来不及处理触摸事件，最终 ANR。
            running = false;
        }
    }

    /**
     * 普通/困难模式随时间提高难度；简单模式保持不变。
     */
    private void updateDifficultyAction() {
        if (DIFFICULTY_NORMAL.equals(difficulty)) {
            if (time % 10000 == 0) {
                if (enemySpawnCycle > 10) {
                    enemySpawnCycle -= 0.5;
                }
                mobHp += 2;
                mobSpeedY += 1;
            }
        } else if (DIFFICULTY_HARD.equals(difficulty)) {
            if (time % 8000 == 0) {
                if (enemySpawnCycle > 8) {
                    enemySpawnCycle -= 0.5;
                }
                if (heroShootCycle > 5) {
                    heroShootCycle -= 0.5;
                }
                if (enemyShootCycle > 10) {
                    enemyShootCycle -= 0.5;
                }
                mobHp += 5;
                mobSpeedY += 1;
            }
        }
    }

    private void spawnEnemyIfNeeded() {
        enemySpawnCounter++;
        if (enemySpawnCounter < enemySpawnCycle) {
            return;
        }
        enemySpawnCounter = 0;
        if (enemyAircrafts.size() >= ENEMY_MAX_NUMBER) {
            return;
        }

        EnemyFactory factory;
        double random = Math.random();
        if (random < 0.10) {
            factory = new AceFactory(mobHp * 5, Math.max(mobSpeedY - 3, 2));
        } else if (random < 0.25) {
            factory = new ElitePlusFactory(mobHp * 3, Math.max(mobSpeedY - 1, 2));
        } else if (random < 0.45) {
            factory = new EliteFactory(mobHp * 2, mobSpeedY);
        } else {
            factory = new MobFactory(mobHp, mobSpeedY);
        }
        enemyAircrafts.add(factory.createEnemy());
    }

    private void shootAction() {
        heroShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }

        enemyShootCounter++;
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            for (AbstractAircraft enemy : enemyAircrafts) {
                enemyBullets.addAll(enemy.shoot());
            }
        }
    }

    private void moveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
        for (AbstractAircraft enemy : enemyAircrafts) {
            enemy.forward();
        }
        for (BaseItem item : items) {
            item.forward();
        }
    }

    /**
     * 碰撞检测：敌机子弹、英雄子弹、英雄机、道具。
     */
    private void crashCheckAction() {
        // 敌机子弹攻击英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
                MySoundPool.playBulletHit();
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemy : enemyAircrafts) {
                if (enemy.notValid()) {
                    continue;
                }
                if (enemy.crash(bullet)) {
                    enemy.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    MySoundPool.playBulletHit();
                    if (enemy.notValid()) {
                        score += 10;
                        items.addAll(enemy.dropItems());
                    }
                }
            }
        }

        // 英雄机与敌机相撞，双方损毁
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (enemy.notValid()) {
                continue;
            }
            if (heroAircraft.crash(enemy) || enemy.crash(heroAircraft)) {
                enemy.vanish();
                heroAircraft.decreaseHp(Integer.MAX_VALUE);
            }
        }

        // 英雄机获得道具
        for (BaseItem item : items) {
            if (item.notValid()) {
                continue;
            }
            if (heroAircraft.crash(item)) {
                if (item instanceof BombItem) {
                    MySoundPool.playBombExplosion();
                } else {
                    MySoundPool.playGetSupply();
                }
                activateItem(item);
                item.vanish();
            }
        }
    }

    private void activateItem(BaseItem item) {
        if (item instanceof Publisher) {
            Publisher publisher = (Publisher) item;
            for (AbstractAircraft enemy : enemyAircrafts) {
                if (!enemy.notValid() && enemy instanceof Observer) {
                    publisher.addObserver((Observer) enemy);
                }
            }
            for (BaseBullet bullet : enemyBullets) {
                if (!bullet.notValid() && bullet instanceof Observer) {
                    publisher.addObserver((Observer) bullet);
                }
            }
        }

        List<AbstractAircraft> enemiesBefore = new ArrayList<>();
        if (item instanceof BombItem) {
            for (AbstractAircraft enemy : enemyAircrafts) {
                if (!enemy.notValid()) {
                    enemiesBefore.add(enemy);
                }
            }
        }

        item.active(heroAircraft);

        if (item instanceof BombItem) {
            for (AbstractAircraft enemy : enemiesBefore) {
                if (enemy.notValid()) {
                    score += 10;
                }
            }
        }
    }

    private void postProcessAction() {
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (enemy instanceof BossEnemy && enemy.notValid()) {
                hasBoss = false;
                MyMediaPlayer.stopBossBgm();
            }
        }

        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        items.removeIf(AbstractFlyingObject::notValid);
    }

    /**
     * 绘制一帧：背景 → 敌机/子弹/道具 → 英雄机 → HUD。
     */
    private void drawFrame(Canvas canvas) {
        if (screenWidth <= 0 || screenHeight <= 0 || scaleX <= 0 || scaleY <= 0) {
            return;
        }

        drawBackground(canvas);

        canvas.save();
        canvas.scale(scaleX, scaleY);
        drawObjects(canvas, enemyBullets);
        drawObjects(canvas, heroBullets);
        drawObjects(canvas, enemyAircrafts);
        drawObjects(canvas, items);
        drawHero(canvas);
        canvas.restore();

        drawHud(canvas);
        if (gameOver) {
            drawGameOver(canvas);
        }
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
     * 在缩放后的逻辑坐标系中绘制一组游戏对象。
     */
    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) {
            Bitmap image = object.getImage();
            if (image == null) {
                continue;
            }
            float left = object.getLocationX() - image.getWidth() / 2f;
            float top = object.getLocationY() - image.getHeight() / 2f;
            dstRect.set(left, top, left + image.getWidth(), top + image.getHeight());
            canvas.drawBitmap(image, null, dstRect, paint);
        }
    }

    private void drawHero(Canvas canvas) {
        if (heroAircraft == null) {
            return;
        }
        Bitmap hero = ImageManager.HERO_IMAGE;
        if (hero == null) {
            return;
        }
        float left = heroAircraft.getLocationX() - hero.getWidth() / 2f;
        float top = heroAircraft.getLocationY() - hero.getHeight() / 2f;
        dstRect.set(left, top, left + hero.getWidth(), top + hero.getHeight());
        canvas.drawBitmap(hero, null, dstRect, paint);
    }

    private void drawHud(Canvas canvas) {
        float textSize = Math.max(36f, screenWidth * 0.045f);
        textPaint.setTextSize(textSize);
        textPaint.setColor(Color.RED);
        textPaint.setTextAlign(Paint.Align.LEFT);

        float x = screenWidth * 0.03f;
        float y = screenHeight * 0.06f;
        int hp = heroAircraft == null ? 0 : heroAircraft.getHp();
        canvas.drawText("SCORE: " + score, x, y, textPaint);
        canvas.drawText("LIFE: " + hp, x, y + textSize * 1.2f, textPaint);
    }

    private void drawGameOver(Canvas canvas) {
        canvas.drawColor(Color.argb(160, 0, 0, 0));

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        float bigSize = Math.max(60f, screenWidth * 0.12f);
        textPaint.setTextSize(bigSize);
        canvas.drawText("GAME OVER", screenWidth / 2f, screenHeight * 0.45f, textPaint);

        float smallSize = Math.max(36f, screenWidth * 0.055f);
        textPaint.setTextSize(smallSize);
        canvas.drawText("SCORE: " + score, screenWidth / 2f, screenHeight * 0.52f, textPaint);
    }

    /**
     * 初始化 ImageManager，并取得背景图片。
     * 图片只在首次进入 Surface 时解码，之后复用 ImageManager 中的缓存。
     */
    private void loadImages() {
        ImageManager.init(getContext());
        if (DIFFICULTY_NORMAL.equals(difficulty)) {
            backgroundBitmap = ImageManager.BACKGROUND_IMAGE_NORMAL;
        } else if (DIFFICULTY_HARD.equals(difficulty)) {
            backgroundBitmap = ImageManager.BACKGROUND_IMAGE_HARD;
        } else {
            backgroundBitmap = ImageManager.BACKGROUND_IMAGE;
        }
        if (backgroundBitmap == null) {
            Log.e(TAG, "背景图片加载失败");
        }
    }

    /**
     * 创建或校正英雄机位置。英雄机使用单例，位置按逻辑坐标保存。
     * 新开一局时恢复满血和默认射击状态。
     */
    private void ensureHero() {
        int heroHeight = getHeroHeight();
        if (heroAircraft == null) {
            heroAircraft = HeroAircraft.getInstance(
                    GameConfig.WINDOW_WIDTH / 2,
                    GameConfig.WINDOW_HEIGHT - heroHeight,
                    0, 0, 200);
        }

        if (!heroResetDone) {
            heroAircraft.increaseHp(Integer.MAX_VALUE);
            heroAircraft.setShootNum(1);
            heroAircraft.setShootStrategy(new StraightShootStrategy());
            heroAircraft.setLocation(
                    GameConfig.WINDOW_WIDTH / 2,
                    GameConfig.WINDOW_HEIGHT - heroHeight);
            heroResetDone = true;
        }

        clampHero();
    }

    /**
     * 把英雄机中心移动到触屏坐标，并限制在逻辑屏幕范围内。
     */
    private void moveHeroTo(float screenX, float screenY) {
        if (heroAircraft == null || scaleX <= 0 || scaleY <= 0) {
            return;
        }

        float logicalX = screenX / scaleX;
        float logicalY = screenY / scaleY;
        int halfWidth = getHeroWidth() / 2;
        int halfHeight = getHeroHeight() / 2;

        float x = Math.max(halfWidth, Math.min(logicalX, GameConfig.WINDOW_WIDTH - halfWidth));
        float y = Math.max(halfHeight, Math.min(logicalY, GameConfig.WINDOW_HEIGHT - halfHeight));
        heroAircraft.setLocation(x, y);
    }

    private void clampHero() {
        if (heroAircraft == null) {
            return;
        }
        int halfWidth = getHeroWidth() / 2;
        int halfHeight = getHeroHeight() / 2;
        int x = Math.max(halfWidth, Math.min(heroAircraft.getLocationX(),
                GameConfig.WINDOW_WIDTH - halfWidth));
        int y = Math.max(halfHeight, Math.min(heroAircraft.getLocationY(),
                GameConfig.WINDOW_HEIGHT - halfHeight));
        heroAircraft.setLocation(x, y);
    }

    private int getHeroWidth() {
        Bitmap hero = ImageManager.HERO_IMAGE;
        return hero != null ? hero.getWidth() : 100;
    }

    private int getHeroHeight() {
        Bitmap hero = ImageManager.HERO_IMAGE;
        return hero != null ? hero.getHeight() : 83;
    }
}
