package com.library.entity;
//借阅记录实体类，对应CSV8个字段
import java.io.Serializable;
import java.time.LocalDate;

public class Record implements Serializable{
    private static final long serialVersionUID = 1L;

    private int id;
    private String reader;
    private String title;
    private String category;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int renewCount;
    private String borrowWeather;
    private String returnWeather;

    public Record() {}

    public Record(int id, String reader, String title, String category,
                  LocalDate borrowDate, LocalDate dueDate, LocalDate returnDate, int renewCount) {
        this.id = id;
        this.reader = reader;
        this.title = title;
        this.category = category;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.renewCount = renewCount;
    }

    public boolean isReturned() {
        return returnDate != null;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getReader() { return reader; }
    public void setReader(String reader) { this.reader = reader; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public void setBorrowDate(LocalDate borrowDate) { this.borrowDate = borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public int getRenewCount() { return renewCount; }
    public void setRenewCount(int renewCount) { this.renewCount = renewCount; }
    public String getBorrowWeather() { return borrowWeather; }
    public void setBorrowWeather(String borrowWeather) { this.borrowWeather = borrowWeather; }
    public String getReturnWeather() { return returnWeather; }
    public void setReturnWeather(String returnWeather) { this.returnWeather = returnWeather; }
}
