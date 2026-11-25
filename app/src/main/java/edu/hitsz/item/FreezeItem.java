package edu.hitsz.item;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.Publisher;
import edu.hitsz.basic.Observer;
import java.util.ArrayList;
import java.util.List;

/**
 * 冰冻道具
 */
public class FreezeItem extends BaseItem implements Publisher {

    private List<Observer> observers = new ArrayList<>();

    public FreezeItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        System.out.println("FreezeSupply active!");
        notifyAllObservers();
    }

    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyAllObservers() {
        for (Observer observer : observers) {
            observer.updateFreeze();
        }
    }
}
