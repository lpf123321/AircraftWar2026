package edu.hitsz.application;
public class EasyGame extends Game {
    public EasyGame(String difficulty) {
        super(difficulty);
    }
    @Override
    protected void updateDifficultyAction() {
        // 简单难度，不随时间变化
    }
}