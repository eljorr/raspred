package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SupervisorDao {

    @Query("SELECT * FROM supervisors ORDER BY name")
    List<Supervisor> all();

    @Query("SELECT * FROM supervisors WHERE name = :name LIMIT 1")
    Supervisor findByName(String name);

    @Insert
    long insert(Supervisor s);

    @Update
    void update(Supervisor s);

    @Delete
    void delete(Supervisor s);
}
