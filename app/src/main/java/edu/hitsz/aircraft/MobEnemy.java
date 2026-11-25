package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 普通敌机
 * 不可射击、不掉落道具
 * @author hitsz
 */
public class MobEnemy extends AbstractEnemyAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootStrategy = new edu.hitsz.strategy.NoneShootStrategy();
        this.shootNum = 0;
        this.power = 0;
        this.direction = 1;
    }

    @Override
    public void updateBomb() {
        this.vanish();
        System.out.println("MobEnemyCrash");
    }

    @Override
    public void updateFreeze() {
        this.speedX = 0;
        this.speedY = 0;
    }
}
