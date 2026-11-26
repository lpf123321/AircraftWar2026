package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.item.BaseItem;
import java.util.List;
import java.util.LinkedList;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject {

    //最大生命值
    protected int maxHp;
    protected int hp;
    
    // 子弹发射策略
    protected edu.hitsz.strategy.ShootStrategy shootStrategy;

    // 每次射击发射子弹数量
    protected int shootNum;

    // 子弹威力
    protected int power;

    // 子弹射击方向 (向上发射：-1，向下发射：1)
    protected int direction;

    public AbstractAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
    }

    public void decreaseHp(int decrease){
        hp -= decrease;
        if(hp <= 0){
            hp=0;
            vanish();
        }
    }

    public int getHp() {
        return hp;
    }

    public void increaseHp(int increase) {
        long newHp = (long) hp + increase;
        hp = (int) Math.max(0, Math.min((long) maxHp, newHp));
    }

    public void setShootStrategy(edu.hitsz.strategy.ShootStrategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }

    public void setShootNum(int shootNum) {
        this.shootNum = shootNum;
    }

    public int getShootNum() {
        return shootNum;
    }

    public void setPower(int power) {
        this.power = power;
    }

    public int getPower() {
        return power;
    }

    public void setDirection(int direction) {
        this.direction = direction;
    }

    public int getDirection() {
        return direction;
    }

    /**
     * 飞机射击方法
     * @return
     *  根据绑定的策略返回子弹列表
     */
    public List<BaseBullet> shoot() {
        if (shootStrategy != null) {
            return shootStrategy.shoot(this);
        }
        return new LinkedList<>();
    }

    /**
     * 敌机掉落道具
     * @return 返回道具列表
     */
    public List<BaseItem> dropItems() {
        return new LinkedList<>();
    }

}
