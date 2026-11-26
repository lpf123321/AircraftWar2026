package edu.hitsz.application;

import android.content.Context;

/**
 * 普通模式游戏画面。
 *
 * <p>使用普通模式背景，敌机生成速度快于简单模式，
 * 并随游戏时间逐步提升难度。</p>
 */
public class NormalGame extends BaseGame {

    public NormalGame(Context context) {
        super(context, DIFFICULTY_NORMAL);
    }
}
