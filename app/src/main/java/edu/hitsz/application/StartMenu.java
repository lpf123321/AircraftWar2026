package edu.hitsz.application;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class StartMenu {
    private final JPanel mainPanel;
    private final JButton easyButton;
    private final JButton normalButton;
    private final JButton hardButton;

    public StartMenu() {
        mainPanel = new JPanel();
        mainPanel.setLayout(new GridBagLayout());

        easyButton = new JButton("简单模式");
        normalButton = new JButton("普通模式");
        hardButton = new JButton("困难模式");

        Dimension buttonSize = new Dimension(200, 50);
        easyButton.setPreferredSize(buttonSize);
        normalButton.setPreferredSize(buttonSize);
        hardButton.setPreferredSize(buttonSize);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(20, 0, 20, 0);
        gbc.gridx = 0;

        gbc.gridy = 0;
        mainPanel.add(easyButton, gbc);

        gbc.gridy = 1;
        mainPanel.add(normalButton, gbc);

        gbc.gridy = 2;
        mainPanel.add(hardButton, gbc);

        easyButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startGame("EASY");
            }
        });

        normalButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startGame("NORMAL");
            }
        });

        hardButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startGame("HARD");
            }
        });
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }

    private void startGame(String difficulty) {
        Main.showGamePanel(difficulty);
    }
}
