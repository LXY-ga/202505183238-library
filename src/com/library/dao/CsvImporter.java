package com.library.dao;  //CSV文件读取、数据清洗、去重（变体B规则）
import com.library.entity.Record;
import com.library.utils.DateParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
public class CsvImporter {
    // 导入结果封装：有效记录、统计数据、丢弃原因
    public static class ImportResult {
        public List<Record> validRecords;
        public int totalRows;
        public int validRows;
        public int discardRows;
        public List<String> discardReasons;

        public ImportResult() {
            validRecords = new ArrayList<>();
            discardReasons = new ArrayList<>();
        }
    }

    /**
     * 导入CSV并完成全量清洗 + 变体B去重
     * @param filePath CSV文件路径
     * @return 导入结果对象
     */
    public static ImportResult importCsv(String filePath) throws IOException {
        ImportResult result = new ImportResult();
        Map<Integer, Record> recordMap = new LinkedHashMap<>();
        Map<Integer, Integer> idRowMap = new HashMap<>(); // 记录每个id对应的行号
        int rowNum = 0;

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8))) {

            // 跳过表头行（首行不计入数据）
            String header = br.readLine();
            if (header == null) return result;

            String line;
            while ((line = br.readLine()) != null) {
                rowNum++;
                result.totalRows++;
                line = line.trim();

                // 空行直接丢弃
                if (line.isEmpty()) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：空行");
                    continue;
                }

                String[] columns = line.split(",");
                // 规则1：列数不等于8
                if (columns.length != 8) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：列数异常，实际为" + columns.length + "列");
                    continue;
                }

                // 提取字段并去空格
                String idStr = columns[0].trim();
                String reader = columns[1].trim();
                String title = columns[2].trim();
                String category = columns[3].trim();
                String borrowDateStr = columns[4].trim();
                String dueDateStr = columns[5].trim();
                String returnDateStr = columns[6].trim();
                String renewCountStr = columns[7].trim();

                // 规则6：书名或类别为空
                if (title.isEmpty()) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：书名字段为空");
                    continue;
                }
                if (category.isEmpty()) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：类别字段为空");
                    continue;
                }

                // 规则2：借阅日期无法解析
                LocalDate borrowDate = DateParser.parse(borrowDateStr);
                if (borrowDate == null) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：借阅日期格式无法识别");
                    continue;
                }

                // 规则2：应还日期无法解析
                LocalDate dueDate = DateParser.parse(dueDateStr);
                if (dueDate == null) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：应还日期格式无法识别");
                    continue;
                }

                // 规则3：应还日期早于借阅日期
                if (dueDate.isBefore(borrowDate)) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：应还日期早于借阅日期");
                    continue;
                }

                // 规则4：归还日期校验
                LocalDate returnDate = null;
                if (!returnDateStr.isEmpty()) {
                    returnDate = DateParser.parse(returnDateStr);
                    if (returnDate == null) {
                        result.discardRows++;
                        result.discardReasons.add("第" + rowNum + "行：归还日期格式无法识别");
                        continue;
                    }
                    if (returnDate.isBefore(borrowDate)) {
                        result.discardRows++;
                        result.discardReasons.add("第" + rowNum + "行：归还日期早于借阅日期");
                        continue;
                    }
                }

                // 规则5：续借次数不是0-9的整数
                int renewCount;
                try {
                    renewCount = Integer.parseInt(renewCountStr);
                    if (renewCount < 0 || renewCount > 9) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：续借次数不是0-9的有效整数");
                    continue;
                }

                // 校验记录编号id
                int recordId;
                try {
                    recordId = Integer.parseInt(idStr);
                } catch (NumberFormatException e) {
                    result.discardRows++;
                    result.discardReasons.add("第" + rowNum + "行：记录编号不是有效数字");
                    continue;
                }

                // 变体B去重：id相同保留最后出现的一条，之前的记录丢弃
                if (idRowMap.containsKey(recordId)) {
                    int oldRow = idRowMap.get(recordId);
                    result.discardRows++;
                    result.discardReasons.add("第" + oldRow + "行：id重复，保留第" + rowNum + "行的记录");
                }
                idRowMap.put(recordId, rowNum);

                // 构建有效记录，存入map（后续重复id会自动覆盖）
                Record record = new Record(recordId, reader, title, category,
                        borrowDate, dueDate, returnDate, renewCount);
                recordMap.put(recordId, record);
            }
        }

        // 整理最终有效数据
        result.validRecords.addAll(recordMap.values());
        result.validRows = result.validRecords.size();
        return result;
    }
}
