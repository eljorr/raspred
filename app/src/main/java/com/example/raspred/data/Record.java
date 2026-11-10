package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "records")
public class Record {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long date;
    public long fixedDate; // дата фиксации дефекта, millis

    public String storeName;
    public String storeAddress;
    public String supervisor;
    public String tmcCode;
    public String tmcName;
    public String defect;
    public Double damage;
    public String status;
}
