package edu.hitsz.application;

import edu.hitsz.record.Record;
import edu.hitsz.record.RecordDao;
import edu.hitsz.record.RecordDaoImpl;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

public class ScoreBoard {
    private final JPanel mainPanel;
    private final JTable scoreTable;
    private final RecordDao recordDao;
    private String difficulty;

    public ScoreBoard(String difficulty) {
        this.difficulty = difficulty;
        recordDao = new RecordDaoImpl(difficulty);

        mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout());

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));

        JPanel diffPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JLabel difficultyLabel = new JLabel("难度: " + difficulty);
        difficultyLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        diffPanel.add(difficultyLabel);

        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel headerLabel = new JLabel("排行榜");
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        headerLabel.setForeground(Color.RED);
        headerPanel.add(headerLabel);

        topPanel.add(diffPanel);
        topPanel.add(headerPanel);
        
        mainPanel.add(topPanel, BorderLayout.NORTH);

        scoreTable = new JTable();
        JScrollPane scrollPane = new JScrollPane(scoreTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        JButton deleteButton = new JButton("删除选中记录");
        bottomPanel.add(deleteButton);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        refreshTable();

        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = scoreTable.getSelectedRow();
                if (row != -1) {
                    int confirm = JOptionPane.showConfirmDialog(mainPanel, "是否确定删除选中的玩家?", "选择一个选项", JOptionPane.YES_NO_CANCEL_OPTION);
                    if (confirm == JOptionPane.YES_OPTION) {
                        String time = (String) scoreTable.getValueAt(row, 3);
                        recordDao.doDelete(time);
                        refreshTable();
                    }
                }
            }
        });
    }

    public JPanel getMainPanel() {
        return mainPanel;
    }

    private void refreshTable() {
        String[] columnNames = {"名次", "玩家名", "得分", "记录时间"};
        List<Record> records = recordDao.getAllRecords();
        Object[][] data = new Object[records.size()][4];
        for (int i = 0; i < records.size(); i++) {
            Record r = records.get(i);
            data[i][0] = i + 1;
            data[i][1] = r.getUserName();
            data[i][2] = r.getScore();
            data[i][3] = r.getTime();
        }
        DefaultTableModel model = new DefaultTableModel(data, columnNames) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        scoreTable.setModel(model);

        // 统一设置单元格居中对齐
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < scoreTable.getColumnCount(); i++) {
            scoreTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }
}
