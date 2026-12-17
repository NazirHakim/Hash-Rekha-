package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PalmReadingDao {
    @Query("SELECT * FROM palm_readings ORDER BY createdAtMillis DESC")
    fun observeAllReadings(): Flow<List<PalmReadingEntity>>

    @Query("SELECT * FROM palm_readings WHERE id = :id LIMIT 1")
    suspend fun getReadingById(id: String): PalmReadingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReading(entity: PalmReadingEntity)

    @Query("DELETE FROM palm_readings WHERE id = :id")
    suspend fun deleteReadingById(id: String)

    @Query("DELETE FROM palm_readings")
    suspend fun deleteAllReadings()
}
