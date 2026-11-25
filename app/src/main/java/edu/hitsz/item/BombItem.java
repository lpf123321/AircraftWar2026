package edu.hitsz.item;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.Publisher;
import edu.hitsz.basic.Observer;
import java.util.ArrayList;
import java.util.List;

/**
 * 炸弹道具
 */
public class BombItem extends BaseItem implements Publisher {

    private List<Observer> observers = new ArrayList<>();

    public BombItem(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void active(HeroAircraft heroAircraft) {
        System.out.println("BombSupply active!");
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
            observer.updateBomb();
        }
    }
}
