package edu.hitsz.aircraft;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class BossFactory implements EnemyFactory {
    private int hp;

    public BossFactory(int hp) {
        this.hp = hp;
    }

    @Override
    public AbstractAircraft createEnemy() {
        return new BossEnemy(
                Main.WINDOW_WIDTH / 2 - ImageManager.BOSS_ENEMY_IMAGE.getWidth() / 2,
                Main.WINDOW_HEIGHT / 10,
                5,
                0,
                this.hp
        );
    }
}
