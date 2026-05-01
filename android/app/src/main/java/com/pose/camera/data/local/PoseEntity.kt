package com.pose.camera.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "poses",
    indices = [
        Index(value = ["category", "level"]),
        Index(value = ["updatedAt"]),
    ],
)
data class PoseEntity(
    @PrimaryKey val id: String,
    val category: String,
    val subcategory: String?,
    val level: String,
    val thumbnailUrl: String,
    val overlayUrl: String,
    val tags: String,
    val sortOrder: Int,
    val isPremium: Boolean,
    val updatedAt: String,
)
