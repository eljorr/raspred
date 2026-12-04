package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;

import java.util.List;

@Dao
public interface AfhnStatusDao {
    @Query("SELECT * FROM afhn_statuses ORDER BY pos")
    List<AfhnStatus> all();

    @Query("SELECT * FROM afhn_statuses WHERE name = :name LIMIT 1")
    AfhnStatus byName(String name);

    @Insert
    void insert(AfhnStatus s);

    @Update
    void update(AfhnStatus s);

    @Delete
    void delete(AfhnStatus s);

}
