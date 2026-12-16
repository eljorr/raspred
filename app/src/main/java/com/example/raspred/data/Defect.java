package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "defects")
public class Defect {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;

    public Defect() { }

    public Defect(String name) {
        this.name = name;
    }
}
