package com.library.gui;  //Swing图形界面
import com.library.dao.CsvImporter;
import com.library.dao.DataStore;
import com.library.entity.Record;
import com.library.service.LibraryService;
import com.library.utils.Config;
import com.library.utils.DateParser;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;
public class MainWindow extends JFrame {
    private LibraryService service;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;
    private JTable recordTable;

    public MainWindow() {
        // 初始化数据
        List<Record> records = DataStore.loadRecords(Config.getSerializeFileName());
        service = new LibraryService(records);

        // 窗口基础设置
        setTitle("图书馆借阅管理系统");
        setSize(900, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // 顶部按钮栏
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnImport = new JButton("导入CSV数据");
        JButton btnBorrow = new JButton("办理借阅");
        JButton btnReturn = new JButton("办理归还");
        JButton btnStat = new JButton("统计总览");
        JButton btnOverdue = new JButton("逾期管理");
        JButton btnAbout = new JButton("关于");
        JButton btnSave = new JButton("保存数据");

        topPanel.add(btnImport);
        topPanel.add(btnBorrow);
        topPanel.add(btnReturn);
        topPanel.add(btnStat);
        topPanel.add(btnOverdue);
        topPanel.add(btnAbout);
        topPanel.add(btnSave);
        add(topPanel, BorderLayout.NORTH);

        // 中间表格
        String[] columns = {"ID", "读者", "书名", "类别", "借阅日期", "应还日期", "归还状态", "续借次数"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        recordTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(recordTable);
        add(scrollPane, BorderLayout.CENTER);

        // 底部状态栏
        statusLabel = new JLabel("就绪 | 当前记录数：" + service.getTotalCount());
        add(statusLabel, BorderLayout.SOUTH);

        // 按钮事件
        btnImport.addActionListener(e -> importData());
        btnBorrow.addActionListener(e -> JOptionPane.showMessageDialog(this, "借阅功能可在控制台完整使用"));
        btnReturn.addActionListener(e -> JOptionPane.showMessageDialog(this, "归还功能可在控制台完整使用"));
        btnStat.addActionListener(e -> showStatistics());
        btnOverdue.addActionListener(e -> showOverdueInfo());
        btnAbout.addActionListener(e -> showAbout());
        btnSave.addActionListener(e -> saveData());

        // 窗口关闭时自动保存
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                saveData();
            }
        });

        refreshTable();
    }

    // 刷新表格数据
    private void refreshTable() {
        tableModel.setRowCount(0);
        List<Record> list = service.getSortedRecords();
        for (Record r : list) {
            String returnStatus = r.isReturned() ? DateParser.format(r.getReturnDate()) : "未还";
            Object[] row = {
                    r.getId(), r.getReader(), r.getTitle(), r.getCategory(),
                    DateParser.format(r.getBorrowDate()),
                    DateParser.format(r.getDueDate()),
                    returnStatus,
                    r.getRenewCount()
            };
            tableModel.addRow(row);
        }
        if (statusLabel != null) {
            statusLabel.setText("就绪 | 当前记录数：" + service.getTotalCount());
        }
    }

    // 导入CSV
    private void importData() {
        try {
            CsvImporter.ImportResult result = CsvImporter.importCsv(Config.getCsvFileName());
            // 合并数据
            java.util.Map<Integer, Record> map = new java.util.LinkedHashMap<>();
            for (Record r : service.getRecords()) map.put(r.getId(), r);
            for (Record r : result.validRecords) map.put(r.getId(), r);
            service.getRecords().clear();
            service.getRecords().addAll(map.values());

            refreshTable();
            JOptionPane.showMessageDialog(this,
                    "导入完成\n总行数：" + result.totalRows +
                            "\n有效行数：" + result.validRows +
                            "\n丢弃行数：" + result.discardRows);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "导入失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 统计总览
    private void showStatistics() {
        JOptionPane.showMessageDialog(this,
                "借阅总笔数：" + service.getTotalCount() +
                        "\n当前在借：" + service.getBorrowingCount() +
                        "\n已还笔数：" + service.getReturnedCount());
    }

    // 逾期信息
    private void showOverdueInfo() {
        List<Record> overdueList = service.getAllOverdueRecords();
        StringBuilder sb = new StringBuilder();
        sb.append("逾期记录总数：").append(overdueList.size()).append("\n");
        sb.append("罚款总额：").append(String.format("%.2f", service.getTotalFine())).append(" 元\n\n");
        sb.append("催还名单：\n");
        Map<String, List<Record>> reminder = service.getReminderList();
        if (reminder.isEmpty()) {
            sb.append("暂无催还记录");
        } else {
            for (Map.Entry<String, List<Record>> entry : reminder.entrySet()) {
                sb.append("读者").append(entry.getKey()).append("：\n");
                for (Record r : entry.getValue()) {
                    sb.append("  《").append(r.getTitle()).append("》逾期").append(service.getOverdueDays(r)).append("天\n");
                }
            }
        }
        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(textArea);
        scroll.setPreferredSize(new Dimension(400, 300));
        JOptionPane.showMessageDialog(this, scroll, "逾期管理", JOptionPane.INFORMATION_MESSAGE);
    }

    // 关于
    private void showAbout() {
        JOptionPane.showMessageDialog(this,
                "图书馆借阅管理系统\n" +
                        "作者学号：" + Config.getStudentId() + "\n" +
                        "个人水印：" + Config.getWatermark());
    }

    // 保存数据
    private void saveData() {
        try {
            DataStore.saveRecords(service.getRecords(), Config.getSerializeFileName());
            JOptionPane.showMessageDialog(this, "数据保存成功");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "保存失败：" + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainWindow().setVisible(true));
    }
}
