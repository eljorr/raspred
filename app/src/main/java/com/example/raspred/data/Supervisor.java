package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "supervisors")
public class Supervisor {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;

    public Supervisor() { }

    public Supervisor(String name) {
        this.name = name;
    }
}
