package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "notes")
public class Note {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String storeName;   // null = общая заметка (без магазина)
    public String text;
    public int color;          // 0 = без цвета (обычный фон)
    public int pinned;         // 1 = закреплена
    public long date;          // дата создания

    public Note() { }
}
