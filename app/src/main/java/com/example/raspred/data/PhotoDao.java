package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PhotoDao {
    @Insert
    void insert(Photo p);

    @Query("SELECT * FROM photos WHERE recordId = :recordId ORDER BY id")
    List<Photo> byRecord(long recordId);

    @Query("DELETE FROM photos WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM photos WHERE recordId = :recordId")
    void deleteByRecord(long recordId);
}
