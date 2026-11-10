package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface RecordDao {

    @Query("SELECT * FROM records ORDER BY date DESC")
    List<Record> all();

    @Query("SELECT * FROM records WHERE id = :id")
    Record byId(long id);

    @Insert
    long insert(Record r);

    @Update
    void update(Record r);

    @Delete
    void delete(Record r);

    @Query("SELECT DISTINCT defect FROM records WHERE defect IS NOT NULL AND defect != ''")
    List<String> allDefects();
    @Query("SELECT * FROM records WHERE storeName = :name ORDER BY date DESC")
    List<Record> byStore(String name);

}
