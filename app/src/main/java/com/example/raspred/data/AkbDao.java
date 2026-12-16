package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AkbDao {

    @Query("SELECT * FROM akb ORDER BY date DESC")
    List<Akb> all();

    @Query("SELECT * FROM akb WHERE id = :id")
    Akb byId(long id);

    @Insert
    long insert(Akb r);

    @Update
    void update(Akb r);

    @Delete
    void delete(Akb r);
}
