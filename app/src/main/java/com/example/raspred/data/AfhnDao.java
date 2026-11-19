package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AfhnDao {
    @Query("SELECT * FROM afhn ORDER BY fixedDate DESC, id DESC")
    List<Afhn> all();

    @Query("SELECT * FROM afhn WHERE id = :id")
    Afhn byId(long id);

    @Insert
    long insert(Afhn a);

    @Update
    void update(Afhn a);

    @Delete
    void delete(Afhn a);
}
