package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "afhn")
public class Afhn {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long date;        // когда создан акт
    public long fixedDate;   // дата фиксации
    public String status;

    public String storeName;
    public String storeAddress;
    public String tmcCode;
    public String tmcName;
    public String defect;
}
