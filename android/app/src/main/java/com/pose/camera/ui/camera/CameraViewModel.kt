package com.pose.camera.ui.camera

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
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
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private val captureHandler = Handler(Looper.getMainLooper())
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
        activeRecording?.stop()
        activeRecording = null
        captureHandler.removeCallbacksAndMessages(null)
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
            val videoCap = if (s.livePhotoUiOn && !s.isFrontCamera) {
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.SD))
                    .build()
                VideoCapture.withOutput(recorder).also { videoCapture = it }
            } else {
                videoCapture = null
                null
            }

            val selector = when {
                s.isFrontCamera -> CameraSelector.DEFAULT_FRONT_CAMERA
                s.useUltraWideBack && ultraWideBackSelector != null -> ultraWideBackSelector!!
                else -> CameraSelector.DEFAULT_BACK_CAMERA
            }

            var zoomInitDone = false
            runCatching {
                clearZoomObservation()
                provider.unbindAll()
                camera = if (videoCap != null) {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture, videoCap)
                } else {
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                }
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
                videoCapture = null
                Log.e(TAG, "bindToLifecycle failed", e)
                _uiState.update { it.copy(isCameraReady = false) }
            }
        }, ContextCompat.getMainExecutor(previewView.context))
    }

    fun capturePhoto(context: Context, onResult: (Boolean, Boolean) -> Unit) {
        val capture = imageCapture
        if (capture == null) {
            Log.w(TAG, "capturePhoto: imageCapture is null (camera not ready yet)")
            onResult(false, false)
            return
        }
        if (useLiveVideo()) {
            captureLivePhoto(context, capture, onResult)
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
                    onResult(true, false)
                }

                override fun onError(e: ImageCaptureException) {
                    Log.e(
                        TAG,
                        "takePicture failed code=${e.imageCaptureError} msg=${e.message}",
                        e,
                    )
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(false, false)
                }
            },
        )
    }

    private fun useLiveVideo(): Boolean {
        val s = _uiState.value
        return s.livePhotoUiOn && videoCapture != null && !s.isFrontCamera
    }

    private fun captureLivePhoto(
        context: Context,
        capture: ImageCapture,
        onResult: (Boolean, Boolean) -> Unit,
    ) {
        val vc = videoCapture ?: run {
            capturePhotoStillOnly(context, capture, onResult)
            return
        }
        val ts = System.currentTimeMillis()
        val (jpg, mp4) = appCaptureRepository.createLiveCapturePair(ts)
        mp4.delete()
        _uiState.update { it.copy(isCapturing = true) }
        val exec = ContextCompat.getMainExecutor(context)
        val recording = try {
            vc.output
                .prepareRecording(context, FileOutputOptions.Builder(mp4).build())
                .start(exec) { event ->
                    if (event is VideoRecordEvent.Finalize && event.hasError()) {
                        Log.e(TAG, "Video finalize error=${event.error} cause=${event.cause}")
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "prepareRecording failed", e)
            _uiState.update { it.copy(isCapturing = false) }
            onResult(false, true)
            return
        }
        activeRecording = recording
        val recordStart = SystemClock.elapsedRealtime()
        val totalMs = 3200L
        val shutterDelayMs = 380L
        val failsafeMs = totalMs + shutterDelayMs + 1200L

        val stopRecording: (Recording) -> Unit = { rec ->
            runCatching { rec.stop() }
            if (activeRecording === rec) activeRecording = null
        }

        captureHandler.postDelayed({
            capture.takePicture(
                ImageCapture.OutputFileOptions.Builder(jpg).build(),
                exec,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        val elapsed = SystemClock.elapsedRealtime() - recordStart
                        val remaining = (totalMs - elapsed).coerceAtLeast(400L)
                        captureHandler.postDelayed({
                            stopRecording(recording)
                            _uiState.update { it.copy(isCapturing = false) }
                            onResult(true, true)
                        }, remaining)
                    }

                    override fun onError(e: ImageCaptureException) {
                        Log.e(TAG, "live takePicture failed", e)
                        stopRecording(recording)
                        _uiState.update { it.copy(isCapturing = false) }
                        mp4.delete()
                        onResult(false, true)
                    }
                },
            )
        }, shutterDelayMs)

        captureHandler.postDelayed({
            if (activeRecording === recording) stopRecording(recording)
        }, failsafeMs)
    }

    private fun capturePhotoStillOnly(
        context: Context,
        capture: ImageCapture,
        onResult: (Boolean, Boolean) -> Unit,
    ) {
        _uiState.update { it.copy(isCapturing = true) }
        val file = appCaptureRepository.createNewCaptureFile()
        capture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(true, false)
                }

                override fun onError(e: ImageCaptureException) {
                    _uiState.update { it.copy(isCapturing = false) }
                    onResult(false, false)
                }
            },
        )
    }

    fun flipCamera() {
        activeRecording?.stop()
        activeRecording = null
        captureHandler.removeCallbacksAndMessages(null)
        _uiState.update {
            it.copy(isFrontCamera = !it.isFrontCamera, useUltraWideBack = false)
        }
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

    fun toggleLivePhotoUi() {
        activeRecording?.stop()
        activeRecording = null
        captureHandler.removeCallbacksAndMessages(null)
        _uiState.update { it.copy(livePhotoUiOn = !it.livePhotoUiOn) }
    }

    fun toggleTimerUi() = _uiState.update { it.copy(timerUiOn = !it.timerUiOn) }

    fun selectPose(pose: Pose?) = _uiState.update { it.copy(selectedPose = pose) }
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
