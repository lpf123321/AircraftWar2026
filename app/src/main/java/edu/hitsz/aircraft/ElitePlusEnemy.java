package edu.hitsz.aircraft;

import java.util.List;
import java.util.LinkedList;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.item.BaseItem;
import edu.hitsz.item.ItemFactory;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.NoneShootStrategy;

/**
 * 精锐敌机
 */
public class ElitePlusEnemy extends AbstractEnemyAircraft {

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootNum = 2;
        this.power = 5;
        this.direction = 1;
        this.shootStrategy = new edu.hitsz.strategy.StraightShootStrategy();
    }

    public List<BaseItem> dropItems() {
        List<BaseItem> res = new LinkedList<>();
        if (Math.random() < 0.5) { // 50% 概率产生道具
            double random = Math.random();
            String type;
            if (random < 0.25) {
                type = "HpItem";
            } else if (random < 0.5) {
                type = "FireItem";
            } else if (random < 0.75) {
                type = "BombItem";
            } else {
                type = "SuperFireItem"; // 不含 FreezeItem
            }
            res.add(ItemFactory.createItem(type, this.getLocationX(), this.getLocationY(), 0, 5));
        }
        return res;
    }

    @Override
    public void updateBomb() {
        this.vanish();
        System.out.println("ElitePlusEnemyCrash");
    }

    @Override
    public void updateFreeze() {
        Runnable r = () -> {
            int oldSpeedX = this.speedX;
            int oldSpeedY = this.speedY;
            ShootStrategy oldStrategy = this.shootStrategy;
            this.speedX = 0;
            this.speedY = 0;
            this.setShootStrategy(new NoneShootStrategy());
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                // e.printStackTrace();
            }
            if (!this.notValid()) {
                this.speedX = oldSpeedX;
                this.speedY = oldSpeedY;
                this.setShootStrategy(oldStrategy);
            }
        };
        new Thread(r).start();
    }
}
