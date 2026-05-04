package com.pose.camera.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.pose.camera.BuildConfig
import com.pose.camera.data.dev.LocalPoseDevSeed
import com.pose.camera.data.local.PoseDao
import com.pose.camera.data.local.PoseEntity
import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.remote.ApiService
import com.pose.camera.data.remote.dto.PoseDto
import com.pose.camera.domain.model.Pose
import com.pose.camera.domain.model.PoseLevel
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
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
    @ApplicationContext private val appContext: Context,
) {
    private val gson = Gson()
    private val tagsType = object : TypeToken<List<String>>() {}.type

    fun getAllPoses(): Flow<List<Pose>> =
        poseDao.getAllPoses().map { list -> list.map { it.toDomain() } }

    fun getPosesByCategory(category: String): Flow<List<Pose>> =
        poseDao.getPosesByCategory(category).map { list -> list.map { it.toDomain() } }

    fun getCategories(): Flow<List<String>> =
        poseDao.getCategories()

    suspend fun syncPoses() {
        if (BuildConfig.USE_LOCAL_POSE_ASSETS) {
            runCatching {
                val seeded = LocalPoseDevSeed.entities(appContext)
                poseDao.deleteAll()
                poseDao.upsertPoses(seeded)
                Log.d(TAG, "syncPoses: local dev assets seeded (${seeded.size} poses)")
            }.onFailure { e ->
                Log.e(TAG, "syncPoses: local seed failed", e)
            }
            return
        }
        runCatching {
            val lastSync = userPreferences.lastSyncAt.first()
            Log.d(TAG, "syncPoses: request since=$lastSync")
            val response = apiService.getPoseUpdates(since = lastSync)
            Log.d(TAG, "syncPoses: API returned ${response.data.size} rows, syncedAt=${response.syncedAt}")
            if (response.data.isNotEmpty()) {
                poseDao.upsertPoses(response.data.map { it.toEntity() })
            }
            userPreferences.saveLastSyncAt(response.syncedAt)
        }.onFailure { e ->
            Log.e(TAG, "syncPoses failed (check BASE_URL / backend / network)", e)
        }
    }

    suspend fun fetchPoseLibraryFacets() = runCatching { apiService.getPoseLibraryFacets() }

    suspend fun fetchPoseLibraryPoses(tab: String, value: String) =
        runCatching { apiService.getPoseLibraryPoses(tab, value).data }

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

    companion object {
        private const val TAG = "PoseCamera"
    }
}
