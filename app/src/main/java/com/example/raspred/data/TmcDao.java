package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TmcDao {

    @Query("SELECT * FROM tmcs ORDER BY code")
    List<Tmc> all();

    @Query("SELECT * FROM tmcs WHERE code = :code LIMIT 1")
    Tmc findByCode(String code);

    @Insert
    long insert(Tmc t);

    @Update
    void update(Tmc t);

    @Delete
    void delete(Tmc t);
}
