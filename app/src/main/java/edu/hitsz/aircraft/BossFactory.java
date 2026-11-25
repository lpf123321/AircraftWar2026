package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;

public class BossFactory implements EnemyFactory {
    private int hp;

    public BossFactory(int hp) {
        this.hp = hp;
    }

    @Override
    public AbstractAircraft createEnemy() {
        return new BossEnemy(
                GameConfig.WINDOW_WIDTH / 2 - ImageManager.BOSS_ENEMY_IMAGE.getWidth() / 2,
                GameConfig.WINDOW_HEIGHT / 10,
                5,
                0,
                this.hp
        );
    }
}
