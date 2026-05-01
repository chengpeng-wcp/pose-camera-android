package com.pose.camera.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PoseDao {

    @Query("SELECT * FROM poses ORDER BY category ASC, sortOrder ASC")
    fun getAllPoses(): Flow<List<PoseEntity>>

    @Query("SELECT * FROM poses WHERE category = :category ORDER BY sortOrder ASC")
    fun getPosesByCategory(category: String): Flow<List<PoseEntity>>

    @Query("SELECT DISTINCT category FROM poses ORDER BY category ASC")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT MAX(updatedAt) FROM poses")
    suspend fun getLastUpdatedAt(): String?

    @Upsert
    suspend fun upsertPoses(poses: List<PoseEntity>)

    @Query("DELETE FROM poses")
    suspend fun deleteAll()
}
