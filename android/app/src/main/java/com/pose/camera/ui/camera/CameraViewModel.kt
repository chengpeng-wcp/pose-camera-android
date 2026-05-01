package com.pose.camera.ui.camera

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.repository.PoseRepository
import com.pose.camera.domain.model.Pose
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CameraUiState(
    val selectedPose: Pose? = null,
    val isFrontCamera: Boolean = false,
    val flashMode: Int = ImageCapture.FLASH_MODE_OFF,
    val showGrid: Boolean = false,
    val showLibrary: Boolean = false,
    val isPremium: Boolean = false,
    val categories: List<String> = emptyList(),
    val posesByCategory: Map<String, List<Pose>> = emptyMap(),
    val isCapturing: Boolean = false,
    val isCameraReady: Boolean = false,
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val poseRepository: PoseRepository,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    companion object {
        private const val TAG = "PoseCamera"
    }

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null

    init {
        viewModelScope.launch {
            userPreferences.isPremium.collect { isPremium ->
                _uiState.update { it.copy(isPremium = isPremium) }
            }
        }
        viewModelScope.launch {
            poseRepository.getCategories().collect { categories ->
                _uiState.update { it.copy(categories = categories) }
            }
        }
        viewModelScope.launch {
            poseRepository.getAllPoses().collect { poses ->
                _uiState.update { it.copy(posesByCategory = poses.groupBy { p -> p.category }) }
            }
        }
        viewModelScope.launch {
            runCatching { poseRepository.syncPoses() }
        }
    }

    fun bindCamera(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        _uiState.update { it.copy(isCameraReady = false) }
        val future = ProcessCameraProvider.getInstance(previewView.context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(_uiState.value.flashMode)
                .build()
            imageCapture = capture

            val selector = if (_uiState.value.isFrontCamera)
                CameraSelector.DEFAULT_FRONT_CAMERA
            else
                CameraSelector.DEFAULT_BACK_CAMERA

            runCatching {
                provider.unbindAll()
                camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                _uiState.update { it.copy(isCameraReady = true) }
                Log.d(TAG, "Camera bound, imageCapture ready")
            }.onFailure { e ->
                imageCapture = null
                Log.e(TAG, "bindToLifecycle failed", e)
                _uiState.update { it.copy(isCameraReady = false) }
            }
        }, ContextCompat.getMainExecutor(previewView.context))
    }

    fun capturePhoto(context: Context, onResult: (Boolean) -> Unit) {
        val capture = imageCapture
        if (capture == null) {
            Log.w(TAG, "capturePhoto: imageCapture is null (camera not ready yet)")
            onResult(false)
            return
        }
        _uiState.update { it.copy(isCapturing = true) }

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "POSE_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/PoseCamera",
                )
            }
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues,
        ).build()

        capture.takePicture(outputOptions, ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo saved: ${output.savedUri}")
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(true)
                }
                override fun onError(e: ImageCaptureException) {
                    Log.e(
                        TAG,
                        "takePicture failed code=${e.imageCaptureError} msg=${e.message}",
                        e,
                    )
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(false)
                }
            })
    }

    fun flipCamera() = _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }

    fun toggleFlash() {
        val next = when (_uiState.value.flashMode) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        imageCapture?.flashMode = next
        _uiState.update { it.copy(flashMode = next) }
    }

    fun toggleGrid() = _uiState.update { it.copy(showGrid = !it.showGrid) }

    fun toggleLibrary() {
        val willShow = !_uiState.value.showLibrary
        _uiState.update { it.copy(showLibrary = willShow) }
        if (willShow) {
            val s = _uiState.value
            val poseCount = s.posesByCategory.values.sumOf { it.size }
            Log.d(TAG, "Pose library open: categories=${s.categories.size} poses=$poseCount")
            viewModelScope.launch {
                runCatching { poseRepository.syncPoses() }
                    .onFailure { Log.e(TAG, "sync on library open failed", it) }
            }
        }
    }
    fun selectPose(pose: Pose?) = _uiState.update { it.copy(selectedPose = pose, showLibrary = false) }
    fun canSelectPose(pose: Pose) = !pose.isPremium || _uiState.value.isPremium

    fun setZoom(ratio: Float) = camera?.cameraControl?.setZoomRatio(ratio)
    fun setExposure(index: Int) = camera?.cameraControl?.setExposureCompensationIndex(index)
}
