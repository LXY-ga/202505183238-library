package com.library.utils;//读取config.properties，学号、水印、城市等配置
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream is = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is == null) {
                throw new RuntimeException("未找到config.properties，请放在src根目录下");
            }
            PROPS.load(is);
        } catch (IOException e) {
            throw new RuntimeException("配置文件加载失败：" + e.getMessage(), e);
        }
    }

    public static String getStudentId() {
        return PROPS.getProperty("student.id");
    }

    public static String getWatermark() {
        return PROPS.getProperty("watermark");
    }

    public static String getWeatherCity() {
        return PROPS.getProperty("weather.city");
    }

    public static String getCsvFileName() {
        return PROPS.getProperty("data.csv");
    }

    public static String getSerializeFileName() {
        return PROPS.getProperty("data.serialize");
    }
}
