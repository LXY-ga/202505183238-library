package com.library.dao;  //对象序列化持久化，保存/加载数据
import com.library.entity.Record;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
public class DataStore {
    /**
     * 将所有借阅记录序列化保存到本地文件
     */
    public static void saveRecords(List<Record> records, String filePath) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath))) {
            oos.writeObject(records);
        }
    }

    /**
     * 从本地文件加载记录，文件不存在则返回空列表
     */
    @SuppressWarnings("unchecked")
    public static List<Record> loadRecords(String filePath) {
        File file = new File(filePath);
        if (!file.exists()) return new ArrayList<>();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
            return (List<Record>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            return new ArrayList<>();
        }
    }
}
