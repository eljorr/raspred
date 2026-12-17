package com.example.raspred.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "akb_replacements")
public class AkbReplacement {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String storeName;    // № магазина, как в акте
    public String placement;    // Касса 1 / Касса 2 / Видеорегистратор / БИРП
    public long replaceDate;    // дата фактической замены

    public AkbReplacement() { }
}
