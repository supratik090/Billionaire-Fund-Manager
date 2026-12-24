package com.hos.games.fundmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resume_experiences WHERE userId = :userId ORDER BY jobStartWeekIndex DESC")
    suspend fun getForUser(userId: String): List<ResumeExperienceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ResumeExperienceEntity)

    @Query("DELETE FROM resume_experiences WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}
