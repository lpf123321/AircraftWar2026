package edu.hitsz.item;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 超级火力道具
 */
public class SuperFireItem extends BaseItem {

    public SuperFireItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        heroAircraft.setShootNum(20);
        heroAircraft.setShootStrategy(new edu.hitsz.strategy.RingShootStrategy());
        System.out.println("SuperFireSupply active! Ring shoot.");
        
        new Thread(() -> {
            try {
                Thread.sleep(10000); // 超级火力道具生效12秒
                heroAircraft.setShootNum(1);
                heroAircraft.setShootStrategy(new edu.hitsz.strategy.StraightShootStrategy());
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
