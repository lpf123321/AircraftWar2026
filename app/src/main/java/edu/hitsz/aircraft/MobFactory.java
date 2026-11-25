package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;

public class MobFactory implements EnemyFactory {
    private int hp;
    private int speedY;

    public MobFactory(int hp, int speedY) {
        this.hp = hp;
        this.speedY = speedY;
    }

    @Override
    public AbstractAircraft createEnemy() {
        return new MobEnemy(
                (int) (Math.random() * (GameConfig.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * GameConfig.WINDOW_HEIGHT * 0.05),
                0,
                this.speedY,
                this.hp
        );
    }
}
