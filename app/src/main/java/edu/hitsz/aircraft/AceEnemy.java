package edu.hitsz.aircraft;

import java.util.List;
import java.util.LinkedList;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.item.BaseItem;
import edu.hitsz.item.ItemFactory;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.NoneShootStrategy;

/**
 * 王牌敌机
 */
public class AceEnemy extends AbstractEnemyAircraft {

    public AceEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootNum = 3;
        this.power = 8;
        this.direction = 1;
        this.shootStrategy = new edu.hitsz.strategy.ScatterShootStrategy();
    }

    public List<BaseItem> dropItems() {
        List<BaseItem> res = new LinkedList<>();
        if (Math.random() < 0.5) { // 50% 概率产生道具
            double random = Math.random();
            String type;
            if (random < 0.2) {
                type = "HpItem";
            } else if (random < 0.4) {
                type = "FireItem";
            } else if (random < 0.6) {
                type = "BombItem";
            } else if (random < 0.8) {
                type = "SuperFireItem";
            } else {
                type = "FreezeItem"; // 包含 FreezeItem，共 5 种
            }
            res.add(ItemFactory.createItem(type, this.getLocationX(), this.getLocationY(), 0, 5));
        }
        return res;
    }

    @Override
    public void updateBomb() {
        this.decreaseHp(50);
        System.out.println("AceEnemyBomb");
    }

    @Override
    public void updateFreeze() {
        Runnable r = () -> {
            int oldSpeedX = this.speedX;
            int oldSpeedY = this.speedY;
            this.speedX = oldSpeedX / 2;
            this.speedY = oldSpeedY / 2;
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                // e.printStackTrace();
            }
            if (!this.notValid()) {
                this.speedX = oldSpeedX;
                this.speedY = oldSpeedY;
            }
        };
        new Thread(r).start();
    }
}
