package com.pose.camera.ui.camera

import android.view.Choreographer
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.core.CameraFilter
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pose.camera.data.local.AppCaptureRepository
import com.pose.camera.data.local.UserPreferences
import com.pose.camera.data.repository.PoseRepository
import com.pose.camera.domain.model.Pose
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CameraUiState(
    val selectedPose: Pose? = null,
    val isFrontCamera: Boolean = false,
    val flashMode: Int = ImageCapture.FLASH_MODE_OFF,
    val showGrid: Boolean = true,
    val showLibrary: Boolean = false,
    val isPremium: Boolean = false,
    val categories: List<String> = emptyList(),
    val posesByCategory: Map<String, List<Pose>> = emptyMap(),
    val isCapturing: Boolean = false,
    val isCameraReady: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val livePhotoUiOn: Boolean = false,
    val timerUiOn: Boolean = false,
    val useUltraWideBack: Boolean = false,
)

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val poseRepository: PoseRepository,
    private val userPreferences: UserPreferences,
    private val appCaptureRepository: AppCaptureRepository,
) : ViewModel() {

    companion object {
        private const val TAG = "PoseCamera"
    }

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var zoomStateObserver: Observer<ZoomState>? = null
    private var observedZoomLiveData: LiveData<ZoomState>? = null

    private var lastZoomRatio: Float = 1f
    private var minZoomRatio: Float = 1f
    private var maxZoomRatio: Float = 1f

    private var ultraWideBackSelector: CameraSelector? = null
    private var pendingZoomAfterBind: Float? = null

    private val choreographer = Choreographer.getInstance()
    private var zoomFrameScheduled = false
    private var pendingZoomFrame: Float? = null
    private val zoomFrameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            zoomFrameScheduled = false
            val z = pendingZoomFrame ?: return
            pendingZoomFrame = null
            applyZoomRatioToCamera(z)
            if (pendingZoomFrame != null) {
                zoomFrameScheduled = true
                choreographer.postFrameCallback(this)
            }
        }
    }

    private fun clearZoomObservation() {
        zoomStateObserver?.let { obs -> observedZoomLiveData?.removeObserver(obs) }
        zoomStateObserver = null
        observedZoomLiveData = null
    }

    override fun onCleared() {
        choreographer.removeFrameCallback(zoomFrameCallback)
        clearZoomObservation()
        super.onCleared()
    }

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

    private fun starterZoom(zs: ZoomState): Float {
        val min = zs.minZoomRatio
        val max = zs.maxZoomRatio
        return minOf(1f, min).coerceIn(min, max)
    }

    private fun buildUltraWideSelector(context: Context, provider: ProcessCameraProvider): CameraSelector? {
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val focalById = mutableListOf<Pair<String, Float>>()
            for (id in cm.cameraIdList) {
                val ch = cm.getCameraCharacteristics(id)
                if (ch.get(CameraCharacteristics.LENS_FACING) != CameraCharacteristics.LENS_FACING_BACK) continue
                val fl = ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.minOrNull()
                    ?: continue
                focalById.add(id to fl)
            }
            if (focalById.size < 2) return@runCatching null
            val ultraId = focalById.minBy { it.second }.first
            val wideMainId = focalById.maxBy { it.second }.first
            if (ultraId == wideMainId) return@runCatching null
            val filter = CameraFilter { infos ->
                infos.filter { Camera2CameraInfo.from(it).cameraId == ultraId }
                    .ifEmpty { infos }
            }
            CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .addCameraFilter(filter)
                .build()
        }.getOrElse {
            Log.w(TAG, "buildUltraWideSelector failed", it)
            null
        }
    }

    fun bindCamera(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        _uiState.update { it.copy(isCameraReady = false) }
        val future = ProcessCameraProvider.getInstance(previewView.context)
        future.addListener({
            val provider = future.get()
            if (ultraWideBackSelector == null) {
                ultraWideBackSelector = buildUltraWideSelector(previewView.context, provider)
            }
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(_uiState.value.flashMode)
                .build()
            imageCapture = capture

            val s = _uiState.value
            val selector = when {
                s.isFrontCamera -> CameraSelector.DEFAULT_FRONT_CAMERA
                s.useUltraWideBack && ultraWideBackSelector != null -> ultraWideBackSelector!!
                else -> CameraSelector.DEFAULT_BACK_CAMERA
            }

            var zoomInitDone = false
            runCatching {
                clearZoomObservation()
                provider.unbindAll()
                camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                val cam = camera ?: error("camera null after bind")
                val obs = Observer<ZoomState> { zs ->
                    minZoomRatio = zs.minZoomRatio
                    maxZoomRatio = zs.maxZoomRatio
                    lastZoomRatio = zs.zoomRatio
                    _uiState.update {
                        it.copy(
                            minZoomRatio = zs.minZoomRatio,
                            maxZoomRatio = zs.maxZoomRatio,
                            zoomRatio = zs.zoomRatio,
                        )
                    }
                    if (!zoomInitDone) {
                        zoomInitDone = true
                        val pending = pendingZoomAfterBind
                        pendingZoomAfterBind = null
                        val z = (pending?.coerceIn(zs.minZoomRatio, zs.maxZoomRatio)
                            ?: starterZoom(zs))
                        runCatching { cam.cameraControl.setZoomRatio(z) }
                            .onSuccess {
                                lastZoomRatio = z
                                _uiState.update { it.copy(zoomRatio = z) }
                            }
                    }
                    Log.d(TAG, "zoomState min=${zs.minZoomRatio} max=${zs.maxZoomRatio} cur=${zs.zoomRatio}")
                }
                zoomStateObserver = obs
                observedZoomLiveData = cam.cameraInfo.zoomState
                observedZoomLiveData!!.observe(lifecycleOwner, obs)

                syncPreviewTorch(cam)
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
        val file = appCaptureRepository.createNewCaptureFile()
        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d(TAG, "Photo saved (app private): ${file.absolutePath}")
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
            },
        )
    }

    fun flipCamera() = _uiState.update {
        it.copy(isFrontCamera = !it.isFrontCamera, useUltraWideBack = false)
    }

    fun pinchZoom(scaleFactor: Float) {
        val cam = camera ?: return
        val zs = cam.cameraInfo.zoomState.value ?: return
        val min = zs.minZoomRatio
        val max = zs.maxZoomRatio
        if (max - min < 0.02f) {
            Log.w(TAG, "pinchZoom: zoom range too small min=$min max=$max")
            return
        }
        val current = zs.zoomRatio
        val target = (current * scaleFactor).coerceIn(min, max)
        requestContinuousZoom(target)
    }

    private fun syncPreviewTorch(cam: Camera? = camera) {
        val c = cam ?: return
        if (!c.cameraInfo.hasFlashUnit()) return
        val wantTorch = !_uiState.value.isFrontCamera &&
            _uiState.value.flashMode == ImageCapture.FLASH_MODE_ON
        runCatching { c.cameraControl.enableTorch(wantTorch) }
            .onFailure { Log.e(TAG, "enableTorch($wantTorch) failed", it) }
    }

    fun toggleFlash() {
        val next = when (_uiState.value.flashMode) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
            else -> ImageCapture.FLASH_MODE_OFF
        }
        imageCapture?.flashMode = next
        _uiState.update { it.copy(flashMode = next) }
        syncPreviewTorch()
    }

    fun toggleGrid() = _uiState.update { it.copy(showGrid = !it.showGrid) }

    fun toggleLivePhotoUi() = _uiState.update { it.copy(livePhotoUiOn = !it.livePhotoUiOn) }

    fun toggleTimerUi() = _uiState.update { it.copy(timerUiOn = !it.timerUiOn) }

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

    fun setZoom(ratio: Float) {
        choreographer.removeFrameCallback(zoomFrameCallback)
        zoomFrameScheduled = false
        pendingZoomFrame = null
        applyZoomRatioToCamera(ratio)
    }

    /** 拖拽/捏合：按帧合并到一次 setZoomRatio，减少卡顿。 */
    fun requestContinuousZoom(ratio: Float) {
        val cam = camera ?: return
        val zs = cam.cameraInfo.zoomState.value ?: return
        val t = ratio.coerceIn(zs.minZoomRatio, zs.maxZoomRatio)
        pendingZoomFrame = t
        if (!zoomFrameScheduled) {
            zoomFrameScheduled = true
            choreographer.postFrameCallback(zoomFrameCallback)
        }
    }

    fun flushContinuousZoom() {
        choreographer.removeFrameCallback(zoomFrameCallback)
        zoomFrameScheduled = false
        val z = pendingZoomFrame
        pendingZoomFrame = null
        if (z != null) applyZoomRatioToCamera(z)
    }

    private fun applyZoomRatioToCamera(ratio: Float) {
        val cam = camera ?: return
        val zs = cam.cameraInfo.zoomState.value ?: return
        val target = ratio.coerceIn(zs.minZoomRatio, zs.maxZoomRatio)
        runCatching { cam.cameraControl.setZoomRatio(target) }
            .onSuccess {
                lastZoomRatio = target
                _uiState.update { it.copy(zoomRatio = target) }
            }
    }

    fun applyZoomPreset(multiplier: Float) {
        val back = !_uiState.value.isFrontCamera
        val uw = ultraWideBackSelector
        if (back && multiplier <= 0.55f) {
            if (uw != null) {
                pendingZoomAfterBind = null
                _uiState.update { it.copy(useUltraWideBack = true) }
                return
            }
            setZoom(_uiState.value.minZoomRatio)
            return
        }
        if (_uiState.value.useUltraWideBack) {
            pendingZoomAfterBind = multiplier
            _uiState.update { it.copy(useUltraWideBack = false) }
            return
        }
        setZoom(multiplier.coerceIn(_uiState.value.minZoomRatio, _uiState.value.maxZoomRatio))
    }

    fun setExposure(index: Int) = camera?.cameraControl?.setExposureCompensationIndex(index)

    fun startFocusAndMetering(action: FocusMeteringAction) {
        try {
            camera?.cameraControl?.startFocusAndMetering(action)
        } catch (e: Exception) {
            Log.w(TAG, "startFocusAndMetering failed", e)
        }
    }

    fun getCurrentZoom(): Float = lastZoomRatio
    fun getMinZoom(): Float = minZoomRatio
    fun getMaxZoom(): Float = maxZoomRatio
}
