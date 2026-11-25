package edu.hitsz.aircraft;

import java.util.List;
import java.util.LinkedList;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.item.BaseItem;
import edu.hitsz.item.ItemFactory;

/**
 * Boss 敌机
 */
public class BossEnemy extends AbstractEnemyAircraft {

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootNum = 20;
        this.power = 10;
        this.direction = 1;
        this.speedY = 0; // 强制设置下落速度为0，确保其悬浮于界面上方
        this.shootStrategy = new edu.hitsz.strategy.RingShootStrategy();
    }

    @Override
    public void forward() {
        // 仅执行基础的移动逻辑（包含左右到达边界反弹），但不执行向下出界的销毁逻辑
        super.forward();
    }

    public List<BaseItem> dropItems() {
        List<BaseItem> res = new LinkedList<>();
        // Boss 敌机被击毁时，随机掉落 3 个道具
        for (int i = 0; i < 3; i++) {
            double random = Math.random();
            String type;
            if (random < 0.2) {
                type = "HpItem";
            } else if (random < 0.4) {
                type = "FireItem";
            } else if (random < 0.6) {
                type = "BombItem";
            } else if (random < 0.8) {
                type = "SuperFireItem";
            } else {
                type = "FreezeItem";
            }
            // 横向错开位置掉落
            int offsetX = (i - 1) * 30;
            res.add(ItemFactory.createItem(type, this.getLocationX() + offsetX, this.getLocationY(), 0, 5));
        }
        return res;
    }
}
