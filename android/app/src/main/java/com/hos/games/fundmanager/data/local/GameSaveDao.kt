package com.hos.games.fundmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM game_saves WHERE userId = :userId LIMIT 1")
    suspend fun getForUser(userId: String): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(save: GameSaveEntity)

    @Query("DELETE FROM game_saves WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}
