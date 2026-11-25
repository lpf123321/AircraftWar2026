package edu.hitsz.item;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 火力道具
 */
public class FireItem extends BaseItem {

    public FireItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        heroAircraft.setShootNum(3);
        heroAircraft.setShootStrategy(new edu.hitsz.strategy.ScatterShootStrategy());
        System.out.println("FireSupply active! Scatter shoot, shootNum: " + heroAircraft.getShootNum());
        
        new Thread(() -> {
            try {
                Thread.sleep(10000); // 火力道具生效10秒
                heroAircraft.setShootNum(1);
                heroAircraft.setShootStrategy(new edu.hitsz.strategy.StraightShootStrategy());
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
