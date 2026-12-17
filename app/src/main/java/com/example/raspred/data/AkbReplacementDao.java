package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

@Dao
public interface AkbReplacementDao {

    @Insert
    long insert(AkbReplacement r);

    /** Последняя дата замены для пары «магазин + размещение»; null — замен ещё не было */
    @Query("SELECT replaceDate FROM akb_replacements " +
            "WHERE storeName = :storeName AND placement = :placement " +
            "ORDER BY replaceDate DESC LIMIT 1")
    Long latest(String storeName, String placement);
}
