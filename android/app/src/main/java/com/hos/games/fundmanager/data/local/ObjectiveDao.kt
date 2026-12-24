package com.hos.games.fundmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ObjectiveDao {
    @Query("SELECT * FROM objectives")
    suspend fun getAll(): List<ObjectiveEntity>

    @Query("SELECT COUNT(*) FROM objectives")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(objectives: List<ObjectiveEntity>)
}
