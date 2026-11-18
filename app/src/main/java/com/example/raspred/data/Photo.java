package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "photos")
public class Photo {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long recordId; // id распреда
    public String path;   // абсолютный путь к файлу снимка
}
