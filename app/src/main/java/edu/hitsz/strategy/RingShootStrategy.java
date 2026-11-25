package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

public class RingShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int direction = aircraft.getDirection();
        int power = aircraft.getPower();
        int shootNum = aircraft.getShootNum();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * 2;

        // 环射发射大量子弹，假设 360 度均匀分布
        double radius = Math.PI * 2 / shootNum;
        int baseSpeed = 8; // 基础速度

        for (int i = 0; i < shootNum; i++) {
            double angle = i * radius;
            int speedX = (int) Math.round(Math.sin(angle) * baseSpeed);
            int speedY = (int) Math.round(Math.cos(angle) * baseSpeed);

            BaseBullet bullet;
            if (aircraft instanceof HeroAircraft) {
                bullet = new HeroBullet(x, y, speedX, speedY, power);
            } else {
                bullet = new EnemyBullet(x, y, speedX, speedY, power);
            }
            res.add(bullet);
        }
        return res;
    }
}
