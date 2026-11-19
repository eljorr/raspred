package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AfhnStatusDao {
    @Query("SELECT * FROM afhn_statuses ORDER BY pos")
    List<AfhnStatus> all();

    @Query("SELECT * FROM afhn_statuses WHERE name = :name LIMIT 1")
    AfhnStatus byName(String name);
}
