package com.pose.camera.data.dev

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import com.pose.camera.R
import com.pose.camera.data.local.PoseEntity

object LocalPoseDevSeed {

    fun entities(context: Context): List<PoseEntity> {
        val c = context.applicationContext
        return listOf(
            PoseEntity(
                id = "local-dev-001",
                category = "示例",
                subcategory = null,
                level = "BASIC",
                thumbnailUrl = c.drawableResourceUri(R.drawable.pose_dev_001_thumb),
                overlayUrl = c.drawableResourceUri(R.drawable.pose_dev_001_overlay),
                tags = "[]",
                sortOrder = 0,
                isPremium = false,
                updatedAt = "2026-01-01T00:00:00Z",
            ),
            PoseEntity(
                id = "local-dev-002",
                category = "示例",
                subcategory = null,
                level = "BASIC",
                thumbnailUrl = c.drawableResourceUri(R.drawable.pose_dev_002_thumb),
                overlayUrl = c.drawableResourceUri(R.drawable.pose_dev_002_overlay),
                tags = "[]",
                sortOrder = 1,
                isPremium = false,
                updatedAt = "2026-01-01T00:00:00Z",
            ),
        )
    }

    private fun Context.drawableResourceUri(@DrawableRes resId: Int): String =
        Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(packageName)
            .appendPath(resources.getResourceTypeName(resId))
            .appendPath(resources.getResourceEntryName(resId))
            .build()
            .toString()
}
