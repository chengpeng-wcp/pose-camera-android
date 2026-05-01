package com.pose.camera.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pose.camera.data.local.PoseDao
import com.pose.camera.data.local.PoseEntity
import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.remote.ApiService
import com.pose.camera.data.remote.dto.PoseDto
import com.pose.camera.domain.model.Pose
import com.pose.camera.domain.model.PoseLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PoseRepository @Inject constructor(
    private val apiService: ApiService,
    private val poseDao: PoseDao,
    private val userPreferences: UserPreferences,
) {
    private val gson = Gson()
    private val tagsType = object : TypeToken<List<String>>() {}.type

    fun getAllPoses(): Flow<List<Pose>> =
        poseDao.getAllPoses().map { it.map(PoseEntity::toDomain) }

    fun getPosesByCategory(category: String): Flow<List<Pose>> =
        poseDao.getPosesByCategory(category).map { it.map(PoseEntity::toDomain) }

    fun getCategories(): Flow<List<String>> =
        poseDao.getCategories()

    suspend fun syncPoses() {
        val lastSync = userPreferences.lastSyncAt.first()
        val response = apiService.getPoseUpdates(since = lastSync)
        if (response.data.isNotEmpty()) {
            poseDao.upsertPoses(response.data.map { it.toEntity() })
        }
        userPreferences.saveLastSyncAt(response.syncedAt)
    }

    private fun PoseEntity.toDomain() = Pose(
        id = id,
        category = category,
        subcategory = subcategory,
        level = if (level == "PREMIUM") PoseLevel.PREMIUM else PoseLevel.BASIC,
        thumbnailUrl = thumbnailUrl,
        overlayUrl = overlayUrl,
        tags = gson.fromJson(tags, tagsType),
        sortOrder = sortOrder,
        isPremium = isPremium,
    )

    private fun PoseDto.toEntity() = PoseEntity(
        id = id,
        category = category,
        subcategory = subcategory,
        level = level,
        thumbnailUrl = thumbnailUrl,
        overlayUrl = overlayUrl,
        tags = gson.toJson(tags),
        sortOrder = sortOrder,
        isPremium = isPremium,
        updatedAt = updatedAt,
    )
}
