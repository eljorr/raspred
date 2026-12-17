package com.example.raspred.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface NoteDao {

    @Query("SELECT * FROM notes ORDER BY date DESC")
    List<Note> all();

    @Query("SELECT * FROM notes WHERE id = :id")
    Note byId(long id);

    @Insert
    long insert(Note n);

    @Update
    void update(Note n);

    @Delete
    void delete(Note n);
}
