package com.hos.games.fundmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface JobOfferDao {
    @Query("SELECT * FROM job_offers ORDER BY fundSizeUsd ASC")
    suspend fun getAll(): List<JobOfferEntity>

    @Query("SELECT * FROM job_offers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): JobOfferEntity?

    @Query("SELECT COUNT(*) FROM job_offers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(offers: List<JobOfferEntity>)
}
