package com.pose.camera.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.pose.camera.domain.model.Pose
import com.pose.camera.domain.model.PoseLevel

data class PoseDto(
    val id: String,
    val category: String,
    val subcategory: String?,
    val level: String,
    @SerializedName("thumbnailUrl") val thumbnailUrl: String,
    @SerializedName("overlayUrl") val overlayUrl: String,
    val tags: List<String>,
    @SerializedName("sortOrder") val sortOrder: Int,
    @SerializedName("isPremium") val isPremium: Boolean,
    @SerializedName("updatedAt") val updatedAt: String,
)

data class PoseListResponse(
    val data: List<PoseDto>,
    val total: Int,
    val page: Int,
    @SerializedName("pageSize") val pageSize: Int,
)

data class PoseUpdatesResponse(
    val data: List<PoseDto>,
    @SerializedName("syncedAt") val syncedAt: String,
)

data class CategoryDto(
    val name: String,
    val count: Int,
)

fun PoseDto.toDomain() = Pose(
    id = id,
    category = category,
    subcategory = subcategory,
    level = if (level == "PREMIUM") PoseLevel.PREMIUM else PoseLevel.BASIC,
    thumbnailUrl = thumbnailUrl,
    overlayUrl = overlayUrl,
    tags = tags,
    sortOrder = sortOrder,
    isPremium = isPremium,
)
