package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.basic.Observer;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.NoneShootStrategy;

/**
 * 所有种类敌机的抽象父类
 */
public abstract class AbstractEnemyAircraft extends AbstractAircraft implements Observer {

    public AbstractEnemyAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    @Override
    public void updateBomb() {
        // 默认行为
    }

    @Override
    public void updateFreeze() {
        // 默认行为
    }
}
