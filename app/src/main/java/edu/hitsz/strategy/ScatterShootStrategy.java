package edu.hitsz.strategy;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

public class ScatterShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> res = new LinkedList<>();
        int direction = aircraft.getDirection();
        int power = aircraft.getPower();
        int shootNum = aircraft.getShootNum();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction * 2;
        int speedY = aircraft.getSpeedY() + direction * 5;

        for (int i = 0; i < shootNum; i++) {
            // 扇形散射：左右子弹的 speedX 指向外侧
            // 以中心为主，左右分散，增大偏移乘数以扩大发射角度
            int speedX = (i - (shootNum - 1) / 2) * 4;
            if (shootNum % 2 == 0 && i >= shootNum / 2) {
                // 如果是偶数颗子弹，稍微调整使它对称避开完全的垂直向下
                speedX = (i - shootNum / 2 + 1) * 4;
            }

            int bulletX = x + (i * 2 - shootNum + 1) * 10;
            BaseBullet bullet;
            if (aircraft instanceof HeroAircraft) {
                bullet = new HeroBullet(bulletX, y, speedX, speedY, power);
            } else {
                bullet = new EnemyBullet(bulletX, y, speedX, speedY, power);
            }
            res.add(bullet);
        }
        return res;
    }
}
