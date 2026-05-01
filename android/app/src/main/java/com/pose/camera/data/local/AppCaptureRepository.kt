package com.pose.camera.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import javax.inject.Inject
import javax.inject.Singleton

/** 应用内拍摄目录（非系统相册），导出见 [exportToPublicPictures]。 */
@Singleton
class AppCaptureRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val captureDir: File
        get() = File(context.filesDir, "app_captures").apply { mkdirs() }

    fun createNewCaptureFile(): File =
        File(captureDir, "POSE_${System.currentTimeMillis()}.jpg")

    fun listCapturesDescending(): List<File> =
        captureDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jpg", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    fun delete(file: File): Boolean = file.delete()

    fun exportToPublicPictures(file: File): Boolean {
        val resolver = context.contentResolver
        val name = file.name
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/PoseCamera",
                )
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { it.copyTo(out) }
                true
            } ?: false
        }.getOrDefault(false)
    }
}
