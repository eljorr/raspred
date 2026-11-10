package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface StoreDao {

    @Query("SELECT * FROM stores ORDER BY name")
    List<Store> all();

    @Query("SELECT * FROM stores WHERE name = :name LIMIT 1")
    Store findByName(String name);
    @Query("SELECT * FROM stores WHERE id = :id")
    Store byId(long id);

    @Insert
    long insert(Store s);

    @Update
    void update(Store s);

    @Delete
    void delete(Store s);

    @Query("UPDATE stores SET sv = :sv WHERE id = :id")
    void updateSv(long id, String sv);

    @Query("SELECT * FROM stores WHERE name = :name LIMIT 1")
    Store byName(String name);

}
