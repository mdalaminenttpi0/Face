package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MorphVersionDao {
    @Query("SELECT * FROM morph_versions WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeVersionsForUser(userId: String): Flow<List<MorphVersionEntity>>

    @Query("SELECT COALESCE(MAX(versionNumber), 0) FROM morph_versions WHERE userId = :userId")
    suspend fun getMaxVersionNumber(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersion(version: MorphVersionEntity): Long

    @Query("DELETE FROM morph_versions WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: Long, userId: String)
}
