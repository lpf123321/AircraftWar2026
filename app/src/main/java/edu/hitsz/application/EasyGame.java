package edu.hitsz.application;

import android.content.Context;

/**
 * 简单模式游戏画面。
 *
 * <p>由 {@code GameActivity} 根据 Intent 中的难度参数创建；
 * 简单模式敌机生成较慢，难度不随时间提升。</p>
 */
public class EasyGame extends BaseGame {

    public EasyGame(Context context) {
        super(context, DIFFICULTY_EASY);
    }
}
