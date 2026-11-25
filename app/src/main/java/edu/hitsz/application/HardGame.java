package edu.hitsz.application;
public class HardGame extends Game {
    public HardGame(String difficulty) {
        super(difficulty);
    }
    @Override
    protected void updateDifficultyAction() {
        if (time % 8000 == 0) {
            if (enemySpawnCycle > 8) {
                enemySpawnCycle -= 0.5;
            }
            if (heroShootCycle > 5) {
                heroShootCycle -= 0.5;
            }
            if (enemyShootCycle > 10) {
                enemyShootCycle -= 0.5;
            }
            mobHp += 5;
            mobSpeedY += 1;
            bossHp += 50;
            System.out.printf("提高难度！精英机概率:%.2f, 敌机周期:%.2f, 敌机属性提升倍率:%.2f.\n", 0.45, enemySpawnCycle, mobHp / 30.0);
            System.out.printf("Boss敌机血量倍率:%.2f.\n", bossHp / 500.0);
        }
    }
}