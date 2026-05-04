package com.pose.camera.ui.camera

import android.Manifest
import android.graphics.Bitmap
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.network.HttpException
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.ImageResult
import com.pose.camera.domain.model.Pose
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

private val UiBlack = Color(0xFF000000)
private val UiYellow = Color(0xFFFFD740)
private val ZoomChipSelectedBg = Color(0xFF424242)
private val ZoomChipUnselected = Color.White

@Composable
fun CameraScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToAlbum: () -> Unit,
    onNavigateToPoseLibrary: () -> Unit,
    onOpenMenu: () -> Unit = {},
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCameraPermission = granted }

    val previewViewRef = remember { mutableStateOf<PreviewView?>(null) }
    val overlayViewRef = remember { mutableStateOf<PoseOverlayView?>(null) }

    val poseLibraryThumbUrl = remember(uiState.posesByCategory) {
        uiState.posesByCategory.values.flatten().firstOrNull()?.thumbnailUrl
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(uiState.isFrontCamera, uiState.useUltraWideBack, uiState.livePhotoUiOn) {
        previewViewRef.value?.let { pv -> viewModel.bindCamera(pv, lifecycleOwner) }
    }

    Box(modifier = Modifier.fillMaxSize().background(UiBlack)) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val pv = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                    }
                    val scaleDetector = android.view.ScaleGestureDetector(
                        ctx,
                        object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                            override fun onScale(detector: android.view.ScaleGestureDetector): Boolean {
                                viewModel.pinchZoom(detector.scaleFactor)
                                return true
                            }
                        },
                    )

                    val gestureDetector = android.view.GestureDetector(
                        ctx,
                        object : android.view.GestureDetector.SimpleOnGestureListener() {
                            override fun onDoubleTap(e: android.view.MotionEvent): Boolean {
                                val cur = viewModel.getCurrentZoom()
                                val max = viewModel.getMaxZoom().coerceAtLeast(2f)
                                val target = if (cur < (max * 0.9f) && cur < 2f) {
                                    minOf(2f, max)
                                } else {
                                    1f
                                }
                                try {
                                    val factory = pv.meteringPointFactory
                                    val point = factory.createPoint(e.x, e.y)
                                    val action = FocusMeteringAction.Builder(
                                        point,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                                    )
                                        .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                                        .build()
                                    viewModel.startFocusAndMetering(action)
                                } catch (_: Exception) {
                                }
                                viewModel.setZoom(target)
                                return true
                            }
                        },
                    )

                    pv.setOnTouchListener { _, event ->
                        var handled = false
                        try {
                            handled = scaleDetector.onTouchEvent(event) || handled
                        } catch (_: Exception) {
                        }
                        try {
                            handled = gestureDetector.onTouchEvent(event) || handled
                        } catch (_: Exception) {
                        }
                        handled
                    }

                    pv.also { pview ->
                        previewViewRef.value = pview
                        viewModel.bindCamera(pview, lifecycleOwner)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            AndroidView(
                factory = { ctx ->
                    PoseOverlayView(ctx).also { overlayViewRef.value = it }
                },
                update = { view ->
                    view.onPinchZoom = viewModel::pinchZoom
                    view.visibility = if (uiState.selectedPose != null) View.VISIBLE else View.GONE
                },
                modifier = Modifier.fillMaxSize(),
            )

            LaunchedEffect(
                uiState.selectedPose?.id,
                uiState.selectedPose?.thumbnailUrl,
                uiState.selectedPose?.overlayUrl,
                overlayViewRef.value,
            ) {
                val pose = uiState.selectedPose
                val overlay = overlayViewRef.value ?: return@LaunchedEffect
                if (pose == null) {
                    overlay.clearBitmap()
                    return@LaunchedEffect
                }
                suspend fun loadToOverlay(data: String): Pair<Bitmap?, ImageResult> {
                    val r = context.imageLoader.execute(
                        ImageRequest.Builder(context).data(data).allowHardware(false).build(),
                    )
                    return r.drawable?.toBitmap() to r
                }
                val thumb = pose.thumbnailUrl
                if (thumb.isBlank()) {
                    Log.w("PoseCamera", "camera overlay: thumbnailUrl is blank for pose id=${pose.id}")
                    overlay.clearBitmap()
                    return@LaunchedEffect
                }
                var (bmp, result) = loadToOverlay(thumb)
                if (bmp == null && result is ErrorResult) {
                    val code = (result.throwable as? HttpException)?.response?.code
                    Log.w(
                        "PoseCamera",
                        "camera overlay: thumbnail failed ($thumb) code=$code, try overlay",
                        result.throwable,
                    )
                    val fallback = pose.overlayUrl
                    if (fallback.isNotBlank() && fallback != thumb) {
                        val second = loadToOverlay(fallback)
                        bmp = second.first
                        result = second.second
                    }
                }
                if (bmp != null) {
                    overlay.setBitmap(bmp)
                } else if (result is ErrorResult) {
                    Log.w("PoseCamera", "camera overlay load failed (no fallback)", result.throwable)
                    overlay.clearBitmap()
                }
            }

            LaunchedEffect(uiState.isFrontCamera) {
                overlayViewRef.value?.let {
                    it.isMirrored = uiState.isFrontCamera
                    it.invalidate()
                }
            }

            if (uiState.showGrid) GridOverlay()
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("需要相机权限才能使用", color = Color.White)
            }
        }

        CameraTopBar(
            onMenuClick = onOpenMenu,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )

        CameraRightRail(
            flashMode = uiState.flashMode,
            showGrid = uiState.showGrid,
            liveOn = uiState.livePhotoUiOn,
            timerOn = uiState.timerUiOn,
            onFlip = viewModel::flipCamera,
            onToggleFlash = viewModel::toggleFlash,
            onToggleLive = viewModel::toggleLivePhotoUi,
            onToggleTimer = viewModel::toggleTimerUi,
            onToggleGrid = viewModel::toggleGrid,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .statusBarsPadding()
                .padding(top = 52.dp, end = 6.dp, bottom = 120.dp),
        )

        VerticalZoomSlider(
            zoomRatio = uiState.zoomRatio,
            minZoom = uiState.minZoomRatio,
            maxZoom = uiState.maxZoomRatio,
            onZoomChange = viewModel::requestContinuousZoom,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 8.dp, bottom = 138.dp)
                .height(160.dp),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HuaweiStyleZoomBar(
                zoomRatio = uiState.zoomRatio,
                minZoom = uiState.minZoomRatio,
                maxZoom = uiState.maxZoomRatio,
                onDragZoom = viewModel::requestContinuousZoom,
                onDragEnd = { finalZoom ->
                    viewModel.flushContinuousZoom()
                    viewModel.setZoom(snapZoomHuawei(finalZoom, uiState.minZoomRatio, uiState.maxZoomRatio))
                },
                onTapZoom = { z ->
                    viewModel.setZoom(snapZoomHuawei(z, uiState.minZoomRatio, uiState.maxZoomRatio))
                },
            )
            Spacer(Modifier.height(6.dp))
            ZoomPresetRow(
                currentZoom = uiState.zoomRatio,
                minZoom = uiState.minZoomRatio,
                maxZoom = uiState.maxZoomRatio,
                onSelect = viewModel::applyZoomPreset,
            )
            Spacer(Modifier.height(10.dp))
            CameraBottomBar(
                isCapturing = uiState.isCapturing,
                cameraReady = uiState.isCameraReady,
                poseLibraryThumbUrl = poseLibraryThumbUrl,
                onCapture = {
                    viewModel.capturePhoto(context) { ok, withLive ->
                        val msg = when {
                            !ok -> "拍照失败，请看 Logcat: PoseCamera"
                            withLive -> "已保存照片与实况到应用相册"
                            else -> "已保存到应用相册"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenPoseLibrary = onNavigateToPoseLibrary,
                onOpenAlbum = onNavigateToAlbum,
            )
        }
    }
}

@Composable
private fun CameraTopBar(
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(onClick = onMenuClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .background(Color.White),
                    )
                }
            }
        }
        BrandLogoPill(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Spacer(Modifier.width(44.dp))
    }
}

private val LogoLime = Color(0xFFC8F53E)

@Composable
private fun BrandLogoPill(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF1A1A1A),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pose",
                    color = LogoLime,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "拍",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "鸭",
                    color = UiYellow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = " 📷",
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun CameraRightRail(
    flashMode: Int,
    showGrid: Boolean,
    liveOn: Boolean,
    timerOn: Boolean,
    onFlip: () -> Unit,
    onToggleFlash: () -> Unit,
    onToggleLive: () -> Unit,
    onToggleTimer: () -> Unit,
    onToggleGrid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RailIconLabel(text = "翻转", onClick = onFlip) {
            Text("⟲", color = Color.White, fontSize = 22.sp)
        }
        RailIconLabel(text = "闪光灯", onClick = onToggleFlash) {
            Text(
                text = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> "⚡"
                    ImageCapture.FLASH_MODE_AUTO -> "⚡A"
                    else -> "⚡̸"
                },
                color = Color.White,
                fontSize = 20.sp,
            )
        }
        RailIconLabel(text = "实况", onClick = onToggleLive) {
            Text(
                text = if (liveOn) "◎" else "⊘",
                color = if (liveOn) UiYellow else Color.White.copy(alpha = 0.85f),
                fontSize = 20.sp,
            )
        }
        RailIconLabel(text = "倒计时", onClick = onToggleTimer) {
            Text(
                text = "⏱",
                color = if (timerOn) UiYellow else Color.White.copy(alpha = 0.85f),
                fontSize = 20.sp,
            )
        }
        RailIconLabel(text = "网格", onClick = onToggleGrid) {
            Text(
                text = "#",
                color = if (showGrid) UiYellow else Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun RailIconLabel(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .width(52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 10.sp,
            lineHeight = 12.sp,
        )
    }
}

private data class ZoomPreset(val label: String, val ratio: Float)

private val zoomPresets = listOf(
    ZoomPreset("0.5", 0.5f),
    ZoomPreset("1", 1f),
    ZoomPreset("1.5x", 1.5f),
    ZoomPreset("2", 2f),
    ZoomPreset("5", 5f),
    ZoomPreset("25", 25f),
)

private fun zoomFromFraction(fraction: Float, minZ: Float, maxZ: Float): Float {
    val f = fraction.coerceIn(0f, 1f)
    val a = minZ.coerceAtLeast(0.05f)
    val b = maxZ.coerceAtLeast(a * 1.01f)
    val la = ln(a)
    val lb = ln(b)
    return exp(la + f * (lb - la)).toFloat()
}

private fun fractionFromZoom(z: Float, minZ: Float, maxZ: Float): Float {
    val a = minZ.coerceAtLeast(0.05f)
    val b = maxZ.coerceAtLeast(a * 1.01f)
    val t = z.coerceIn(a, b)
    val la = ln(a)
    val lb = ln(b)
    return ((ln(t) - la) / (lb - la)).toFloat().coerceIn(0f, 1f)
}

private fun snapCandidates(minZ: Float, maxZ: Float): List<Float> =
    buildList {
        add(minZ)
        add(maxZ)
        zoomPresets.forEach { add(it.ratio.coerceIn(minZ, maxZ)) }
    }.distinct().sorted()

private fun snapZoomHuawei(z: Float, minZ: Float, maxZ: Float): Float =
    snapCandidates(minZ, maxZ).minBy { abs(it - z) }

@Composable
private fun HuaweiStyleZoomBar(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    onDragZoom: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onTapZoom: (Float) -> Unit,
) {
    val view = LocalView.current
    var dragZoom by remember { mutableFloatStateOf(Float.NaN) }
    val displayZ = if (dragZoom.isNaN()) zoomRatio else dragZoom
    var lastMagnetIdx by remember(minZoom, maxZoom) { mutableIntStateOf(-1) }

    val onDragZoomState = rememberUpdatedState(onDragZoom)
    val onDragEndState = rememberUpdatedState(onDragEnd)
    val onTapZoomState = rememberUpdatedState(onTapZoom)

    fun zoomAtX(x: Float, widthPx: Float): Float =
        zoomFromFraction((x / widthPx).coerceIn(0f, 1f), minZoom, maxZoom)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .pointerInput(minZoom, maxZoom) {
                detectTapGestures { pos ->
                    val z = zoomAtX(pos.x, size.width.toFloat())
                    onTapZoomState.value(z)
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                }
            }
            .pointerInput(minZoom, maxZoom) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragZoom = zoomAtX(start.x, size.width.toFloat())
                        lastMagnetIdx = -1
                    },
                    onHorizontalDrag = { change, _ ->
                        val w = size.width.toFloat()
                        val z = zoomAtX(change.position.x, w)
                        dragZoom = z
                        onDragZoomState.value(z)
                        val cands = snapCandidates(minZoom, maxZoom)
                        val nearest = cands.minBy { abs(it - z) }
                        val idx = cands.indexOfFirst { abs(it - nearest) < 0.02f }
                        if (idx >= 0 && idx != lastMagnetIdx) {
                            lastMagnetIdx = idx
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        }
                        change.consume()
                    },
                    onDragEnd = {
                        val z = if (dragZoom.isNaN()) zoomRatio else dragZoom
                        dragZoom = Float.NaN
                        onDragEndState.value(z)
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    },
                    onDragCancel = {
                        val z = if (dragZoom.isNaN()) zoomRatio else dragZoom
                        dragZoom = Float.NaN
                        onDragEndState.value(z)
                    },
                )
            },
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val thumbFrac = fractionFromZoom(displayZ, minZoom, maxZoom)

        Canvas(Modifier.fillMaxSize()) {
            val tickColor = Color.White.copy(alpha = 0.35f)
            val stroke = 1.dp.toPx()
            snapCandidates(minZoom, maxZoom).forEach { tick ->
                val fx = fractionFromZoom(tick, minZoom, maxZoom)
                val x = fx * size.width
                drawLine(
                    tickColor,
                    Offset(x, size.height * 0.25f),
                    Offset(x, size.height * 0.75f),
                    stroke,
                )
            }
            val cx = thumbFrac * size.width
            drawCircle(
                color = UiYellow,
                radius = 10.dp.toPx(),
                center = Offset(cx.coerceIn(10.dp.toPx(), size.width - 10.dp.toPx()), size.height / 2f),
            )
        }
    }
}

@Composable
private fun ZoomPresetRow(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelect: (Float) -> Unit,
) {
    val selected = zoomPresets.minByOrNull { abs(it.ratio - currentZoom) }
    val selectedLabel = selected?.takeIf { abs(it.ratio - currentZoom) < 0.35f }?.label

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        zoomPresets.forEach { preset ->
            val isSelected = preset.label == selectedLabel
            val showDisabled = preset.ratio < minZoom - 0.05f || preset.ratio > maxZoom + 0.05f
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) ZoomChipSelectedBg else Color.Transparent)
                    .clickable {
                        val target = preset.ratio.coerceIn(minZoom, maxZoom)
                        onSelect(target)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = preset.label,
                    color = when {
                        showDisabled -> Color.White.copy(alpha = 0.35f)
                        isSelected -> UiYellow
                        else -> ZoomChipUnselected
                    },
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun CameraBottomBar(
    isCapturing: Boolean,
    cameraReady: Boolean,
    poseLibraryThumbUrl: String?,
    onCapture: () -> Unit,
    onOpenPoseLibrary: () -> Unit,
    onOpenAlbum: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
                .width(72.dp)
                .clickable(onClick = onOpenPoseLibrary),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2A2A2A)),
            ) {
                if (poseLibraryThumbUrl != null) {
                    AsyncImage(
                        model = poseLibraryThumbUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Pose", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Pose库", color = Color.White, fontSize = 11.sp)
        }

        Box(modifier = Modifier.align(Alignment.Center)) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            )
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(enabled = !isCapturing && cameraReady, onClick = onCapture),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isCapturing) Color.LightGray else Color.White),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .width(72.dp)
                .clickable(onClick = onOpenAlbum),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AlbumGlyphIcon()
            Spacer(Modifier.height(6.dp))
            Text("相册", color = Color.White, fontSize = 11.sp)
        }
    }
}

@Composable
private fun AlbumGlyphIcon() {
    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.TopStart)
                .offset(x = 2.dp, y = 2.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(1.5.dp, Color.White, RoundedCornerShape(3.dp)),
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .align(Alignment.BottomEnd)
                .offset(x = (-2).dp, y = 2.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(1.5.dp, Color.White, RoundedCornerShape(3.dp)),
        )
        Canvas(Modifier.size(14.dp).align(Alignment.Center)) {
            val p = Path().apply {
                moveTo(size.width * 0.15f, size.height * 0.75f)
                lineTo(size.width * 0.4f, size.height * 0.45f)
                lineTo(size.width * 0.55f, size.height * 0.6f)
                lineTo(size.width * 0.85f, size.height * 0.3f)
            }
            drawPath(
                p,
                color = Color.White,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun VerticalZoomSlider(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxLabel = if (maxZoom >= 10f) maxZoom.toInt().toString() else "%.1f".format(maxZoom)
    val fraction = fractionFromZoom(zoomRatio, minZoom, maxZoom)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .width(28.dp)
                .weight(1f)
                .pointerInput(minZoom, maxZoom) {
                    detectDragGestures { change, _ ->
                        val f = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        val a = ln(minZoom.coerceAtLeast(0.05f))
                        val b = ln(maxZoom.coerceAtLeast(minZoom * 1.01f))
                        onZoomChange(exp(a + f * (b - a)))
                        change.consume()
                    }
                },
        ) {
            val cx = size.width / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 2.dp.toPx(),
            )
            val thumbY = ((1f - fraction) * size.height).coerceIn(
                10.dp.toPx(),
                size.height - 10.dp.toPx(),
            )
            drawCircle(
                color = UiYellow,
                radius = 10.dp.toPx(),
                center = Offset(cx, thumbY),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = maxLabel,
            color = Color.White,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun GridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val color = Color.White.copy(alpha = 0.28f)
        val stroke = 1.dp.toPx()
        drawLine(color, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
        drawLine(color, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), stroke)
        drawLine(color, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
        drawLine(color, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), stroke)
    }
}

private object ImageCapture {
    const val FLASH_MODE_OFF = 0
    const val FLASH_MODE_ON = 1
    const val FLASH_MODE_AUTO = 2
}
