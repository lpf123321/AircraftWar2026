package edu.hitsz.item;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 加血道具
 */
public class HpItem extends BaseItem {

    private int hpAmount = 20;

    public HpItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        heroAircraft.increaseHp(hpAmount);
    }
}
