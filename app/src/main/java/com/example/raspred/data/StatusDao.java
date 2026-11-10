package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface StatusDao {
    @Query("SELECT * FROM statuses ORDER BY pos")
    List<Status> all();

    @Query("SELECT COUNT(*) FROM statuses")
    int count();

    @Insert
    long insert(Status s);

    @Update
    void update(Status s);

    @Delete
    void delete(Status s);
}
