package com.pose.camera.domain.model

data class Pose(
    val id: String,
    val category: String,
    val subcategory: String?,
    val level: PoseLevel,
    val thumbnailUrl: String,
    val overlayUrl: String,
    val tags: List<String>,
    val sortOrder: Int,
    val isPremium: Boolean,
)

enum class PoseLevel { BASIC, PREMIUM }
