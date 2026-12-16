package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DefectDao {

    @Query("SELECT * FROM defects ORDER BY name")
    List<Defect> all();

    @Query("SELECT * FROM defects WHERE name = :name LIMIT 1")
    Defect findByName(String name);

    @Insert
    long insert(Defect d);

    @Update
    void update(Defect d);

    @Delete
    void delete(Defect d);
}
