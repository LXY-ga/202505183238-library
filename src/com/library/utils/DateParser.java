package com.library.utils;  //日期解析工具，支持3种格式，统一处理日期
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
public class DateParser {
    public static final LocalDate CHECK_DATE = LocalDate.of(2026, 4, 1);

    private static final List<DateTimeFormatter> FORMATTERS = new ArrayList<>();

    static {
        FORMATTERS.add(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        FORMATTERS.add(DateTimeFormatter.ofPattern("yyyy/M/d"));
        FORMATTERS.add(DateTimeFormatter.ofPattern("yyyy年M月d日"));
    }

    public static LocalDate parse(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        String str = dateStr.trim();
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return LocalDate.parse(str, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    public static String format(LocalDate date) {
        if (date == null) {
            return "未还";
        }
        return date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}
