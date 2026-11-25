package edu.hitsz.bullet;

import edu.hitsz.application.Main;
import edu.hitsz.basic.Observer;

/**
 * 敌机子弹
 *
 * @author hitsz
 */
public class EnemyBullet extends BaseBullet implements Observer {

    public EnemyBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY, power);
    }

    @Override
    public void updateBomb() {
        this.vanish();
    }

    @Override
    public void updateFreeze() {
        Runnable r = () -> {
            int oldSpeedX = this.speedX;
            int oldSpeedY = this.speedY;
            this.speedX = 0;
            this.speedY = 0;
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
