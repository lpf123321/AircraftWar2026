package edu.hitsz.application;

import android.content.Context;

/**
 * 困难模式游戏画面。
 *
 * <p>使用困难模式背景，敌机生成和射击更快、血量更高，
 * 难度提升速度也更快。</p>
 */
public class HardGame extends BaseGame {

    public HardGame(Context context) {
        super(context, DIFFICULTY_HARD);
    }
}
