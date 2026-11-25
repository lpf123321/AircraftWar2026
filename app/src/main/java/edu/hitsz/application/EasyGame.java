package edu.hitsz.application;

import android.content.Context;

/**
 * 简单模式游戏画面。
 *
 * <p>按实验二 PPT 的默认入口，由 {@code MainActivity} 通过
 * {@code new EasyGame(this)} 加载。当前继承 {@link BaseGame}，
 * 先完成 SurfaceView 游戏循环与“背景 + 英雄机”画面；
 * 难度递增、敌机与道具等逻辑在后续步骤接入。</p>
 */
public class EasyGame extends BaseGame {

    public EasyGame(Context context) {
        super(context);
    }
}
