package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tmcs")
public class Tmc {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String code;
    public String name;

    public Tmc() { }

    public Tmc(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
