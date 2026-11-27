package com.library.utils;  //控制台输入校验工具，处理用户输入不崩溃
import java.time.LocalDate;
import java.util.Scanner;
public class InputUtil {
    private static final Scanner SCANNER = new Scanner(System.in, "UTF-8");

    // 读取指定范围的整数，超出/非法则重输
    public static int readInt(int min, int max, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int num = Integer.parseInt(SCANNER.nextLine().trim());
                if (num >= min && num <= max) {
                    return num;
                }
                System.out.println("输入无效，请输入 " + min + " ~ " + max + " 之间的整数");
            } catch (NumberFormatException e) {
                System.out.println("输入无效，请输入合法整数");
            }
        }
    }

    // 读取非空字符串
    public static String readNonEmptyString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String str = SCANNER.nextLine().trim();
            if (!str.isEmpty()) {
                return str;
            }
            System.out.println("输入不能为空，请重新输入");
        }
    }

    // 读取日期，支持三种格式；allowEmpty=true 时回车可返回null
    public static LocalDate readDate(String prompt, boolean allowEmpty) {
        while (true) {
            System.out.print(prompt);
            String str = SCANNER.nextLine().trim();
            if (allowEmpty && str.isEmpty()) {
                return null;
            }
            LocalDate date = DateParser.parse(str);
            if (date != null) {
                return date;
            }
            System.out.println("日期格式无效，支持：2026-01-05、2026/1/5、2026年1月5日，请重输");
        }
    }

    // 读取 y/n 确认
    public static boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String str = SCANNER.nextLine().trim().toLowerCase();
            if (str.equals("y") || str.equals("yes")) return true;
            if (str.equals("n") || str.equals("no")) return false;
            System.out.println("请输入 y 或 n");
        }
    }
}
