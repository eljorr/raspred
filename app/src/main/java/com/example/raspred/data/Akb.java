package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "akb")
public class Akb {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long date;          // дата создания документа
    public String storeName;
    public String storeAddress;
    public String tmcCode;     // 15165 / 15166
    public String tmcName;
    public String placement;   // Касса 1 / Касса 2 / Видеорегистратор / БИРП
    public int quantity;       // 1 или 2
    public long prevDate;      // дата предыдущей замены, 0 = не заполнена
    public String status;

    public Akb() { }
}
