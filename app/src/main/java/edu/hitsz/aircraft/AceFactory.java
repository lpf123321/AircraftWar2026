

package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.application.ImageManager;

public class AceFactory implements EnemyFactory {
    private int hp;
    private int speedY;

    public AceFactory(int hp, int speedY) {
        this.hp = hp;
        this.speedY = speedY;
    }

    @Override
    public AbstractAircraft createEnemy() {
        return new AceEnemy(
                (int) (Math.random() * (GameConfig.WINDOW_WIDTH - ImageManager.ACE_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * GameConfig.WINDOW_HEIGHT * 0.05),
                (Math.random() > 0.5 ? 1 : -1) * 5,
                this.speedY,
                this.hp
        );
    }
}
