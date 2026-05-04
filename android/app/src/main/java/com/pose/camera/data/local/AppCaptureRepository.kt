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

    /** 静图与实况视频同一次快门：POSE_ts.jpg + POSE_ts_live.mp4 */
    fun createLiveCapturePair(ts: Long): Pair<File, File> =
        File(captureDir, "POSE_${ts}.jpg") to File(captureDir, "POSE_${ts}_live.mp4")

    fun liveVideoForPhoto(jpg: File): File? {
        if (!jpg.name.endsWith(".jpg", ignoreCase = true)) return null
        val base = jpg.nameWithoutExtension
        val live = File(jpg.parentFile, "${base}_live.mp4")
        return live.takeIf { it.exists() }
    }

    fun listCapturesDescending(): List<File> =
        captureDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jpg", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

    fun delete(file: File): Boolean {
        if (file.extension.equals("jpg", ignoreCase = true)) {
            val parent = file.parentFile ?: return file.delete()
            File(parent, "${file.nameWithoutExtension}_live.mp4").delete()
        }
        return file.delete()
    }

    fun exportToPublicPictures(file: File): Boolean {
        val resolver = context.contentResolver
        val name = file.name
        return if (file.extension.equals("mp4", ignoreCase = true)) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/PoseCamera",
                    )
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { it.copyTo(out) }
                    true
                } ?: false
            }.getOrDefault(false)
        } else {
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
            runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { it.copyTo(out) }
                    true
                } ?: false
            }.getOrDefault(false)
        }
    }
}
