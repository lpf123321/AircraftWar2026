package edu.hitsz.application;

import javax.swing.*;
import java.awt.*;

/**
 * 程序入口
 * @author hitsz
 */
public class Main {

    public static final int WINDOW_WIDTH = 512;
    public static final int WINDOW_HEIGHT = 768;

    private static JFrame frame;
    private static JPanel cards;
    private static CardLayout cardLayout;
    private static Game game;

    public static void main(String[] args) {

        System.out.println("Hello Aircraft War");

        // 获得屏幕的分辨率，初始化 Frame
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        frame = new JFrame("Aircraft War");
        frame.setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        frame.setResizable(false);
        //设置窗口的大小和位置,居中放置
        frame.setBounds(((int) screenSize.getWidth() - WINDOW_WIDTH) / 2, 0,
                WINDOW_WIDTH, WINDOW_HEIGHT);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);

        StartMenu startMenu = new StartMenu();
        cards.add(startMenu.getMainPanel(), "StartMenu");

        frame.add(cards);
        frame.setVisible(true);
    }

    public static void showGamePanel(String difficulty) {
        if ("EASY".equals(difficulty)) {
            game = new EasyGame(difficulty);
        } else if ("HARD".equals(difficulty)) {
            game = new HardGame(difficulty);
        } else {
            game = new NormalGame(difficulty);
        }
        cards.add(game, "Game");
        cardLayout.show(cards, "Game");
        game.action(); // Start the game action loop
    }

    public static void showScoreBoard(String difficulty) {
        ScoreBoard scoreBoard = new ScoreBoard(difficulty);
        cards.add(scoreBoard.getMainPanel(), "ScoreBoard");
        cardLayout.show(cards, "ScoreBoard");
    }
}
