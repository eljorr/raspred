package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "afhn_statuses")
public class AfhnStatus {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public int color;
    public int pos;
}
