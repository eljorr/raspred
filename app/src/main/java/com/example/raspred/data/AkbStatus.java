package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "akb_statuses")
public class AkbStatus {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public int color;
    public int pos;
}
