package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;

import java.util.List;

@Dao
public interface AkbStatusDao {
    @Query("SELECT * FROM akb_statuses ORDER BY pos")
    List<AkbStatus> all();

    @Query("SELECT * FROM akb_statuses WHERE name = :name LIMIT 1")
    AkbStatus byName(String name);

    @Insert
    void insert(AkbStatus s);

    @Update
    void update(AkbStatus s);

    @Delete
    void delete(AkbStatus s);

}
