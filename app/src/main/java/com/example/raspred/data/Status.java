package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "statuses")
public class Status {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public int color;   // цвет в формате ARGB (int)
    public int pos;     // порядок в списке

    public Status() { }

    public Status(String name, int color) {
        this.name = name;
        this.color = color;
    }
}
