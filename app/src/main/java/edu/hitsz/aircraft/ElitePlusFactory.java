package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;

public class ElitePlusFactory implements EnemyFactory {
    private int hp;
    private int speedY;

    public ElitePlusFactory(int hp, int speedY) {
        this.hp = hp;
        this.speedY = speedY;
    }

    @Override
    public AbstractAircraft createEnemy() {
        return new ElitePlusEnemy(
                (int) (Math.random() * (GameConfig.WINDOW_WIDTH - ImageManager.ELITE_PLUS_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * GameConfig.WINDOW_HEIGHT * 0.05),
                (Math.random() > 0.5 ? 1 : -1) * 4,
                this.speedY,
                this.hp
        );
    }
}
