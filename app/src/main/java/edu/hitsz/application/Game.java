package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.item.BaseItem;
import edu.hitsz.item.HpItem;
import edu.hitsz.item.FireItem;
import edu.hitsz.item.SuperFireItem;
import edu.hitsz.item.BombItem;
import edu.hitsz.item.FreezeItem;
import edu.hitsz.basic.Publisher;
import edu.hitsz.basic.Observer;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.Timer;
import java.util.concurrent.*;
import edu.hitsz.record.Record;
import edu.hitsz.record.RecordDao;
import edu.hitsz.record.RecordDaoImpl;
import java.text.SimpleDateFormat;

/**
 * 游戏主面板，游戏启动
 * @author hitsz
 */
public abstract class Game extends JPanel {

    private int backGroundTop = 0;
    protected int time = 0;
    
    // 用于难度提升的变量
    protected int mobHp = 30;
    protected int mobSpeedY = 10;
    protected int bossHp = 500;

    //调度器, 用于定时任务调度
    private final Timer timer;
    //时间间隔(ms)，控制刷新频率
    private final int timeInterval = 40;

    private final HeroAircraft heroAircraft;
    private final List<AbstractAircraft> enemyAircrafts;
    private final List<BaseBullet> heroBullets;
    private final List<BaseBullet> enemyBullets;
    private final List<BaseItem> items;

    //屏幕中出现的敌机最大数量
    private final int enemyMaxNumber = 5;

    //敌机生成周期
    protected double enemySpawnCycle  =  20;
    private int enemySpawnCounter = 0;

    //英雄机射击周期
    protected double heroShootCycle = 10;
    private int heroShootCounter = 0;

    //敌机射击周期
    protected double enemyShootCycle = 20;
    private int enemyShootCounter = 0;

    //当前玩家分数
    private int score = 0;

    //游戏结束标志
    private boolean gameOverFlag = false;

    // Boss 状态控制
    private boolean hasBoss = false;
    private int bossThreshold = 500;

    private String difficulty;
    private BufferedImage backgroundImage;

    public Game(String difficulty) {
        this.difficulty = difficulty;
        
        // 设置难度相关参数
        if ("EASY".equals(difficulty)) {
            backgroundImage = ImageManager.BACKGROUND_IMAGE;
            enemySpawnCycle = 30; // 较慢
            bossThreshold = Integer.MAX_VALUE; // 不产生boss
        } else if ("HARD".equals(difficulty)) {
            backgroundImage = ImageManager.BACKGROUND_IMAGE_HARD;
            enemySpawnCycle = 15; // 较快
            bossThreshold = 300;
        } else {
            // NORMAL
            backgroundImage = ImageManager.BACKGROUND_IMAGE_NORMAL;
            enemySpawnCycle = 20;
            bossThreshold = 500;
        }

        heroAircraft = HeroAircraft.getInstance(
                Main.WINDOW_WIDTH / 2,
                Main.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight() ,
                0, 0, 100);

        enemyAircrafts = new CopyOnWriteArrayList<>();
        heroBullets = new CopyOnWriteArrayList<>();
        enemyBullets = new CopyOnWriteArrayList<>();
        items = new CopyOnWriteArrayList<>();

        //启动英雄机鼠标监听
        new HeroController(this, heroAircraft);

        this.timer = new Timer("game-action-timer", true);

    }

    protected abstract void updateDifficultyAction();

    /**
     * 游戏启动入口，执行游戏逻辑
     */
    public final void action() {

        // 播放背景音乐
        AudioManager.playBgm();

        // 定时任务：绘制、对象产生、碰撞判定、及结束判定
        TimerTask task = new TimerTask() {
            @Override
            public void run() {

                time += timeInterval;
                updateDifficultyAction();

                // 检查并生成 Boss
                if (score >= bossThreshold && !hasBoss) {
                    hasBoss = true;
                    bossThreshold += 500;
                    EnemyFactory bossFactory = new BossFactory(bossHp);
                    enemyAircrafts.add(bossFactory.createEnemy());
                    System.out.println("Boss 敌机出现! score: " + score);
                    AudioManager.playBossBgm();
                }

                enemySpawnCounter++;
                if (enemySpawnCounter >=enemySpawnCycle) {
                    enemySpawnCounter = 0;
                    if (enemyAircrafts.size() < enemyMaxNumber) {
                        EnemyFactory factory;
                        double random = Math.random();
                        if (random < 0.1) { // 10%
                            factory = new AceFactory(mobHp * 5, Math.max(mobSpeedY - 3, 2));
                        } else if (random < 0.25) { // 15%
                            factory = new ElitePlusFactory(mobHp * 3, Math.max(mobSpeedY - 1, 2));
                        } else if (random < 0.45) { // 20%
                            factory = new EliteFactory(mobHp * 2, mobSpeedY);
                        } else { // 55%
                            factory = new MobFactory(mobHp, mobSpeedY);
                        }
                        enemyAircrafts.add(factory.createEnemy());
                    }
                }

                // 飞机发射子弹
                shootAction();
                // 子弹移动
                bulletsMoveAction();
                // 道具移动
                itemsMoveAction();
                // 飞机移动
                aircraftsMoveAction();
                // 撞击检测
                crashCheckAction();
                // 后处理
                postProcessAction();
                // 重绘界面
                repaint();
                // 游戏结束检查
                checkResultAction();
            }
        };
        // 以固定延迟时间进行执行：本次任务执行完成后，延迟 timeInterval 再执行下一次
        timer.schedule(task,0,timeInterval);

    }

    //***********************
    //      Action 各部分
    //***********************

    private void shootAction() {
        heroShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            //英雄机射击
            heroBullets.addAll(heroAircraft.shoot());
        }
        
        enemyShootCounter++;
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            // 敌机射击
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                enemyBullets.addAll(enemyAircraft.shoot());
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void itemsMoveAction() {
        for (BaseItem item : items) {
            item.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }


    /**
     * 碰撞检测：
     * 1. 敌机攻击英雄
     * 2. 英雄攻击/撞击敌机
     * 3. 英雄获得补给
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
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    // 已被其他子弹击毁的敌机，不再检测
                    // 避免多个子弹重复击毁同一敌机的判定
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    // 敌机撞击到英雄机子弹
                    // 敌机损失一定生命值
                    AudioManager.playBulletHit();
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        // 获得分数，产生道具补给
                        score += 10;
                        items.addAll(enemyAircraft.dropItems());
                    }
                }
                // 英雄机 与 敌机 相撞，均损毁
                if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                    enemyAircraft.vanish();
                    heroAircraft.decreaseHp(Integer.MAX_VALUE);
                }
            }
        }

        // 我方获得道具，道具生效
        for (BaseItem item : items) {
            if (item.notValid()) {
                continue;
            }
            if (heroAircraft.crash(item)) {
                AudioManager.playGetSupply();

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
                
                List<AbstractAircraft> validEnemiesBefore = new ArrayList<>();
                if (item instanceof BombItem) {
                    for (AbstractAircraft enemy : enemyAircrafts) {
                        if (!enemy.notValid()) {
                            validEnemiesBefore.add(enemy);
                        }
                    }
                }

                item.active(heroAircraft);
                
                if (item instanceof BombItem) {
                    AudioManager.playBombExplosion();
                    for (AbstractAircraft enemy : validEnemiesBefore) {
                        if (enemy.notValid()) {
                            score += 10;
                        }
                    }
                }
                item.vanish();
            }
        }

    }

    /**
     * 后处理：
     * 1. 删除无效的子弹
     * 2. 删除无效的敌机
     * 3. 删除无效的道具
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);

        // 检查 Boss 是否已死亡
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft instanceof BossEnemy && enemyAircraft.notValid()) {
                hasBoss = false;
                System.out.println("Boss 敌机被击败!");
                AudioManager.stopBossBgm();
            }
        }
        
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        items.removeIf(AbstractFlyingObject::notValid);
    }

    /**
     * 检查游戏是否结束，若结束：关闭线程池
     */
    private void checkResultAction(){
        // 游戏结束检查英雄机是否存活
        if (heroAircraft.getHp() <= 0) {
            timer.cancel(); // 取消定时器并终止所有调度任务
            gameOverFlag = true;
            AudioManager.stopAll();
            AudioManager.playGameOver();
            System.out.println("Game Over!");

            // 弹出输入窗口供玩家填写姓名
            String userName = JOptionPane.showInputDialog(
                    this,
                    "游戏结束，你的得分为" + score + ".\n请输入名字记录得分：",
                    "输入",
                    JOptionPane.QUESTION_MESSAGE
            );
            if (userName == null || userName.trim().isEmpty()) {
                userName = "testUserName";
            }
            
            RecordDao recordDao = new RecordDaoImpl(difficulty);
            SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm");
            String timeStr = sdf.format(new Date());
            Record record = new Record(userName, score, timeStr);
            recordDao.doAdd(record);

            System.out.println("*******************************************************");
            System.out.println("                      得分排行榜");
            System.out.println("*******************************************************");
            List<Record> allRecords = recordDao.getAllRecords();
            for (int i = 0; i < allRecords.size(); i++) {
                Record r = allRecords.get(i);
                System.out.println("第" + (i + 1) + "名: " + r.getUserName() + "," + r.getScore() + "," + r.getTime());
            }

            // 显示排行榜界面
            Main.showScoreBoard(difficulty);
        }
    }

    //***********************
    //      Paint 各部分
    //***********************
    /**
     * 重写 paint方法
     * 通过重复调用paint方法，实现游戏动画
     */
    @Override
    public void paint(Graphics g) {
        super.paint(g);

        // 绘制背景,图片滚动
        g.drawImage(backgroundImage, 0, this.backGroundTop - Main.WINDOW_HEIGHT, null);
        g.drawImage(backgroundImage, 0, this.backGroundTop, null);
        this.backGroundTop += 1;
        if (this.backGroundTop == Main.WINDOW_HEIGHT) {
            this.backGroundTop = 0;
        }

        // 先绘制子弹，后绘制飞机
        // 这样子弹显示在飞机的下层
        paintImageWithPositionRevised(g, enemyBullets);
        paintImageWithPositionRevised(g, heroBullets);
        paintImageWithPositionRevised(g, enemyAircrafts);
        paintImageWithPositionRevised(g, items);

        g.drawImage(ImageManager.HERO_IMAGE, heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2,
                heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2, null);

        //绘制得分和生命值
        paintScoreAndLife(g);

    }

    private void paintImageWithPositionRevised(Graphics g, List<? extends AbstractFlyingObject> objects) {
        if (objects.isEmpty()) {
            return;
        }

        for (AbstractFlyingObject object : objects) {
            BufferedImage image = object.getImage();
            assert image != null : objects.getClass().getName() + " has no image! ";
            g.drawImage(image, object.getLocationX() - image.getWidth() / 2,
                    object.getLocationY() - image.getHeight() / 2, null);
        }
    }

    private void paintScoreAndLife(Graphics g) {
        int x = 10;
        int y = 25;
        g.setColor(Color.RED);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("SCORE: " + this.score, x, y);
        y = y + 20;
        g.drawString("LIFE: " + this.heroAircraft.getHp(), x, y);
    }

}
