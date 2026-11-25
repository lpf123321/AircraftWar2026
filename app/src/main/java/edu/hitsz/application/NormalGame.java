package edu.hitsz.application;
public class NormalGame extends Game {
    public NormalGame(String difficulty) {
        super(difficulty);
    }
    @Override
    protected void updateDifficultyAction() {
        if (time % 10000 == 0) {
            if (enemySpawnCycle > 10) {
                enemySpawnCycle -= 0.5;
            }
            mobHp += 2;
            mobSpeedY += 1;
            System.out.printf("提高难度！精英机概率:%.2f, 敌机周期:%.2f, 敌机属性提升倍率:%.2f.\n", 0.25, enemySpawnCycle, mobHp / 30.0);
        }
    }
}