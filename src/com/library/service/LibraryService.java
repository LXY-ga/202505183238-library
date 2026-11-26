package com.library.service;  //核心业务逻辑，借阅、归还、统计、逾期管理
import com.library.entity.Record;
import com.library.utils.DateParser;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
public class LibraryService {
    private List<Record> records;

    public LibraryService(List<Record> records) {
        this.records = records;
    }

    public List<Record> getRecords() {
        return records;
    }

    // 记录浏览：按借阅日期升序排序
    public List<Record> getSortedRecords() {
        return records.stream()
                .sorted(Comparator.comparing(Record::getBorrowDate))
                .collect(Collectors.toList());
    }

    // 统计总览：总笔数、在借数、已还数
    public int getTotalCount() {
        return records.size();
    }

    public int getBorrowingCount() {
        return (int) records.stream().filter(r -> !r.isReturned()).count();
    }

    public int getReturnedCount() {
        return (int) records.stream().filter(Record::isReturned).count();
    }

    // 新增借阅记录，id重复返回false
    public boolean addRecord(Record record) {
        boolean exists = records.stream().anyMatch(r -> r.getId() == record.getId());
        if (exists) return false;
        records.add(record);
        return true;
    }

    // 根据id查找记录
    public Record findRecordById(int id) {
        return records.stream()
                .filter(r -> r.getId() == id)
                .findFirst()
                .orElse(null);
    }

    // 办理归还：校验存在、未还、归还日期不早于借阅日
    public boolean returnBook(int id, LocalDate returnDate) {
        Record record = findRecordById(id);
        if (record == null || record.isReturned()) return false;
        if (returnDate.isBefore(record.getBorrowDate())) return false;
        record.setReturnDate(returnDate);
        return true;
    }

    // ========== 变体B：逾期管理 ==========

    // 计算单条记录逾期天数，未逾期返回0
    public long getOverdueDays(Record record) {
        LocalDate endDate = record.isReturned() ? record.getReturnDate() : DateParser.CHECK_DATE;
        if (endDate.isAfter(record.getDueDate())) {
            return ChronoUnit.DAYS.between(record.getDueDate(), endDate);
        }
        return 0;
    }

    // 计算单条罚款：每天0.1元，单笔封顶5元
    public double calculateFine(Record record) {
        long days = getOverdueDays(record);
        double fine = days * 0.1;
        return Math.min(fine, 5.0);
    }

    // 获取全部逾期记录（已还、未还都包含）
    public List<Record> getAllOverdueRecords() {
        return records.stream()
                .filter(r -> getOverdueDays(r) > 0)
                .collect(Collectors.toList());
    }

    // 罚款总额
    public double getTotalFine() {
        return records.stream()
                .mapToDouble(this::calculateFine)
                .sum();
    }

    // 催还名单：未还且逾期，按读者分组
    public Map<String, List<Record>> getReminderList() {
        return records.stream()
                .filter(r -> !r.isReturned() && getOverdueDays(r) > 0)
                .collect(Collectors.groupingBy(Record::getReader));
    }
}
