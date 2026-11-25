package edu.hitsz.item;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.application.GameConfig;
import edu.hitsz.aircraft.HeroAircraft;

/**
 * 所有道具的抽象父类
 */
public abstract class BaseItem extends AbstractFlyingObject {

    public BaseItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT ) {
            vanish();
        }
    }

    /**
     * 道具生效方法
     * @param heroAircraft 英雄机
     */
    public abstract void active(HeroAircraft heroAircraft);

}
