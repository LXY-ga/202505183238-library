package com.library.ui;  //控制台主菜单，程序入口

import com.library.dao.CsvImporter;
import com.library.dao.DataStore;
import com.library.entity.Record;
import com.library.service.LibraryService;
import com.library.utils.Config;
import com.library.utils.DateParser;
import com.library.utils.InputUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.library.utils.WeatherKit;

public class Main {
    public static void main(String[] args) {
        // 启动时自动加载本地持久化数据
        List<Record> records = DataStore.loadRecords(Config.getSerializeFileName());
        LibraryService service = new LibraryService(records);

        System.out.println("========================================");
        System.out.println("    图书馆借阅管理系统（控制台版）");
        System.out.println("========================================");
        System.out.println("已加载本地数据，共 " + records.size() + " 条记录");

        // 主循环，直到用户选择退出
        while (true) {
            printMainMenu();
            int choice = InputUtil.readInt(0, 8, "请输入功能编号：");

            switch (choice) {
                case 1 -> importCsvData(service);
                case 2 -> showAllRecords(service);
                case 3 -> handleBorrow(service);
                case 4 -> handleReturn(service);
                case 5 -> showStatistics(service);
                case 6 -> overdueMenu(service);
                case 7 -> showAbout();
                case 8 -> {
                    // 检查是不是纯命令行环境（防止在 Linux/虚拟机 里崩溃）
                    if (java.awt.GraphicsEnvironment.isHeadless()) {
                        System.out.println("【提示】当前系统为纯命令行环境，不支持图形界面。请在 Windows 下运行此功能。");
                    } else {
                        // 启动 GUI 界面
                        javax.swing.SwingUtilities.invokeLater(() -> {
                            new com.library.gui.MainWindow().setVisible(true);
                        });
                    }
                }
                case 0 -> {
                    // 退出前自动保存数据
                    try {
                        DataStore.saveRecords(service.getRecords(), Config.getSerializeFileName());
                        System.out.println("\n数据已成功保存，程序退出。");
                    } catch (IOException e) {
                        System.out.println("\n警告：数据保存失败 - " + e.getMessage());
                    }
                    return;
                }
            }
        }
    }

    // 打印主菜单
    private static void printMainMenu() {
        System.out.println("\n========== 主功能菜单 ==========");
        System.out.println("1. 导入CSV数据");
        System.out.println("2. 浏览全部借阅记录");
        System.out.println("3. 办理借阅");
        System.out.println("4. 办理归还");
        System.out.println("5. 统计总览");
        System.out.println("6. 逾期管理（变体B）");
        System.out.println("7. 关于");
        System.out.println("8. 打开图形界面 (GUI)");
        System.out.println("0. 退出并保存");
        System.out.println("================================");
    }

    // 1. 导入CSV数据
    private static void importCsvData(LibraryService service) {
        String fileName = Config.getCsvFileName();
        try {
            CsvImporter.ImportResult result = CsvImporter.importCsv(fileName);
            System.out.println("\n===== 数据导入结果 =====");
            System.out.println("数据总行数：" + result.totalRows);
            System.out.println("有效行数：" + result.validRows);
            System.out.println("丢弃行数：" + result.discardRows);

            System.out.println("\n----- 丢弃原因明细 -----");
            for (String reason : result.discardReasons) {
                System.out.println(reason);
            }

            // 合并数据：按id去重，新导入的覆盖已有同id记录
            Map<Integer, Record> recordMap = new LinkedHashMap<>();
            for (Record r : service.getRecords()) {
                recordMap.put(r.getId(), r);
            }
            for (Record r : result.validRecords) {
                recordMap.put(r.getId(), r);
            }
            service.getRecords().clear();
            service.getRecords().addAll(recordMap.values());

            System.out.println("\n数据合并完成，当前系统总记录数：" + service.getTotalCount());
        } catch (IOException e) {
            System.out.println("导入失败：找不到文件或读取错误 - " + e.getMessage());
        }
    }

    // 2. 浏览全部记录（按借阅日期排序）
    private static void showAllRecords(LibraryService service) {
        List<Record> list = service.getSortedRecords();
        if (list.isEmpty()) {
            System.out.println("\n暂无借阅记录，请先导入数据。");
            return;
        }

        System.out.println("\n==================== 借阅记录列表（按借阅日期升序） ====================");
        System.out.printf("%-6s%-6s%-22s%-8s%-12s%-12s%-12s%-6s%n",
                "ID", "读者", "书名", "类别", "借阅日期", "应还日期", "归还状态", "续借次数");
        System.out.println("--------------------------------------------------------------------------");
        for (Record r : list) {
            String returnStatus = r.isReturned() ? DateParser.format(r.getReturnDate()) : "未还";
            System.out.printf("%-6d%-6s%-22s%-8s%-12s%-12s%-12s%-6d%n",
                    r.getId(), r.getReader(), r.getTitle(), r.getCategory(),
                    DateParser.format(r.getBorrowDate()),
                    DateParser.format(r.getDueDate()),
                    returnStatus,
                    r.getRenewCount());
        }
    }

    // 3. 办理借阅
    private static void handleBorrow(LibraryService service) {
        System.out.println("\n===== 办理借阅 =====");
        int id = InputUtil.readInt(1, 99999, "请输入记录编号：");

        if (service.findRecordById(id) != null) {
            System.out.println("操作失败：该记录编号已存在");
            return;
        }

        String reader = InputUtil.readNonEmptyString("请输入读者编号：");
        String title = InputUtil.readNonEmptyString("请输入书名：");
        String category = InputUtil.readNonEmptyString("请输入图书类别：");

        LocalDate borrowDate = InputUtil.readDate("请输入借阅日期：", false);
        LocalDate dueDate;
        while (true) {
            dueDate = InputUtil.readDate("请输入应还日期：", false);
            if (dueDate.isBefore(borrowDate)) {
                System.out.println("应还日期不能早于借阅日期，请重新输入");
            } else {
                break;
            }
        }

        int renewCount = InputUtil.readInt(0, 9, "请输入续借次数（0-9）：");

        Record newRecord = new Record(id, reader, title, category, borrowDate, dueDate, null, renewCount);

        // 加分项：查询借阅当日天气
        try {
            String weather = WeatherKit.now(Config.getWeatherCity());
            newRecord.setBorrowWeather(weather);
            System.out.println("借阅当日天气：" + weather);
        } catch (WeatherKit.ApiException e) {
            System.out.println("天气查询失败：" + e.getMessage() + "，不影响借阅办理");
        }

        if (service.addRecord(newRecord)) {
            System.out.println("借阅办理成功！");
        } else {
            System.out.println("借阅办理失败");
        }
    }

    // 4. 办理归还
    private static void handleReturn(LibraryService service) {
        System.out.println("\n===== 办理归还 =====");
        int id = InputUtil.readInt(1, 99999, "请输入要归还的记录编号：");
        Record record = service.findRecordById(id);

        if (record == null) {
            System.out.println("未找到该记录");
            return;
        }
        if (record.isReturned()) {
            System.out.println("该图书已归还，无需重复操作");
            return;
        }

        System.out.println("默认归还日期为盘点日：" + DateParser.format(DateParser.CHECK_DATE));
        LocalDate returnDate = InputUtil.readDate("请输入归还日期（直接回车使用默认）：", true);
        if (returnDate == null) {
            returnDate = DateParser.CHECK_DATE;
        }

        if (returnDate.isBefore(record.getBorrowDate())) {
            System.out.println("归还日期不能早于借阅日期，归还失败");
            return;
        }

        if (service.returnBook(id, returnDate)) {
            // 加分项：查询归还当日天气
            try {
                String weather = WeatherKit.now(Config.getWeatherCity());
                record.setReturnWeather(weather);
                System.out.println("还书当日天气：" + weather);
            } catch (WeatherKit.ApiException e) {
                System.out.println("天气查询失败：" + e.getMessage() + "，不影响归还办理");
            }
            System.out.println("归还办理成功！");
        } else {
            System.out.println("归还办理失败");
        }
    }

    // 5. 统计总览
    private static void showStatistics(LibraryService service) {
        System.out.println("\n===== 统计总览 =====");
        System.out.println("借阅总笔数（去重后）：" + service.getTotalCount());
        System.out.println("当前在借笔数：" + service.getBorrowingCount());
        System.out.println("已还笔数：" + service.getReturnedCount());
    }

    // 6. 逾期管理子菜单（变体B）
    private static void overdueMenu(LibraryService service) {
        while (true) {
            System.out.println("\n--- 逾期管理子菜单 ---");
            System.out.println("1. 查看全部逾期记录");
            System.out.println("2. 查看罚款总额");
            System.out.println("3. 查看催还名单");
            System.out.println("0. 返回主菜单");

            int choice = InputUtil.readInt(0, 3, "请输入选项：");
            switch (choice) {
                case 1 -> showOverdueRecords(service);
                case 2 ->
                        System.out.println("全部逾期罚款总计：" + String.format("%.2f", service.getTotalFine()) + " 元");
                case 3 -> showReminderList(service);
                case 0 -> {
                    return;
                }
            }
        }
    }

    private static void showOverdueRecords(LibraryService service) {
        List<Record> overdueList = service.getAllOverdueRecords();
        if (overdueList.isEmpty()) {
            System.out.println("暂无逾期记录");
            return;
        }

        System.out.println("\n===== 全部逾期记录 =====");
        System.out.printf("%-6s%-6s%-20s%-12s%-12s%-8s%-8s%n",
                "ID", "读者", "书名", "应还日期", "截止日期", "逾期天数", "罚款(元)");
        System.out.println("----------------------------------------------------------------");
        for (Record r : overdueList) {
            long days = service.getOverdueDays(r);
            double fine = service.calculateFine(r);
            String endDate = r.isReturned() ? DateParser.format(r.getReturnDate()) : DateParser.format(DateParser.CHECK_DATE);
            System.out.printf("%-6d%-6s%-20s%-12s%-12s%-8d%-8.2f%n",
                    r.getId(), r.getReader(), r.getTitle(),
                    DateParser.format(r.getDueDate()),
                    endDate, days, fine);
        }
    }

    private static void showReminderList(LibraryService service) {
        Map<String, List<Record>> reminderMap = service.getReminderList();
        if (reminderMap.isEmpty()) {
            System.out.println("暂无需要催还的记录");
            return;
        }

        System.out.println("\n===== 催还名单（当前未还且已逾期） =====");
        for (Map.Entry<String, List<Record>> entry : reminderMap.entrySet()) {
            System.out.println("\n读者编号：" + entry.getKey());
            for (Record r : entry.getValue()) {
                System.out.printf("  记录%d：《%s》，应还日期 %s，已逾期 %d 天%n",
                        r.getId(), r.getTitle(), DateParser.format(r.getDueDate()), service.getOverdueDays(r));
            }
        }
    }

    // 7. 关于
    private static void showAbout() {
        System.out.println("\n===== 关于 =====");
        System.out.println("程序名称：图书馆借阅管理系统（控制台版）");
        System.out.println("作者学号：" + Config.getStudentId());
        System.out.println("个人水印：" + Config.getWatermark());
    }
}
