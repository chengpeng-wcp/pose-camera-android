package com.pose.camera.ui.camera

import android.Manifest
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.imageLoader
import coil.request.ImageRequest
import com.pose.camera.domain.model.Pose
import com.pose.camera.domain.model.PoseLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    onNavigateToLogin: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val previewViewRef = remember { mutableStateOf<PreviewView?>(null) }
    val overlayViewRef = remember { mutableStateOf<PoseOverlayView?>(null) }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Rebind camera when front/back changes
    LaunchedEffect(uiState.isFrontCamera) {
        previewViewRef.value?.let { pv -> viewModel.bindCamera(pv, lifecycleOwner) }
    }

    // Load overlay bitmap when selected pose changes
    LaunchedEffect(uiState.selectedPose?.id) {
        val pose = uiState.selectedPose
        val overlay = overlayViewRef.value ?: return@LaunchedEffect
        if (pose == null) {
            overlay.clearBitmap()
            return@LaunchedEffect
        }
        val result = context.imageLoader.execute(
            ImageRequest.Builder(context).data(pose.overlayUrl).allowHardware(false).build()
        )
        result.drawable?.toBitmap()?.let { overlay.setBitmap(it) }
    }

    // Auto-mirror for front camera
    LaunchedEffect(uiState.isFrontCamera) {
        overlayViewRef.value?.let { it.isMirrored = uiState.isFrontCamera; it.invalidate() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            // Camera preview
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).also { pv ->
                        previewViewRef.value = pv
                        viewModel.bindCamera(pv, lifecycleOwner)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            // Pose overlay (always in hierarchy, visibility toggled)
            AndroidView(
                factory = { ctx ->
                    PoseOverlayView(ctx).also { overlayViewRef.value = it }
                },
                update = { view ->
                    view.visibility = if (uiState.selectedPose != null) View.VISIBLE else View.GONE
                },
                modifier = Modifier.fillMaxSize(),
            )

            if (uiState.showGrid) GridOverlay()
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("需要相机权限才能使用", color = Color.White)
            }
        }

        // Top bar
        TopBar(
            flashMode = uiState.flashMode,
            showGrid = uiState.showGrid,
            onToggleFlash = viewModel::toggleFlash,
            onToggleGrid = viewModel::toggleGrid,
            onFlip = viewModel::flipCamera,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
        )

        // Bottom bar
        BottomBar(
            isCapturing = uiState.isCapturing,
            cameraReady = uiState.isCameraReady,
            hasPose = uiState.selectedPose != null,
            onCapture = {
                viewModel.capturePhoto(context) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "已保存到相册「Pictures/PoseCamera」" else "拍照失败，请看 Logcat: PoseCamera",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onOpenLibrary = viewModel::toggleLibrary,
            onClearPose = { viewModel.selectPose(null) },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )

        // Pose library bottom sheet
        if (uiState.showLibrary) {
            ModalBottomSheet(
                onDismissRequest = viewModel::toggleLibrary,
                containerColor = Color(0xFF1E1E1E),
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) {
                PoseLibraryContent(
                    categories = uiState.categories,
                    posesByCategory = uiState.posesByCategory,
                    isPremium = uiState.isPremium,
                    onSelectPose = viewModel::selectPose,
                    onLockedPoseTapped = onNavigateToLogin,
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    flashMode: Int,
    showGrid: Boolean,
    onToggleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onToggleFlash) {
            Text(
                text = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> "⚡"
                    ImageCapture.FLASH_MODE_AUTO -> "⚡A"
                    else -> "⚡✕"
                },
                color = Color.White, fontSize = 18.sp,
            )
        }
        IconButton(onClick = onToggleGrid) {
            Text(if (showGrid) "⊞" else "⊟", color = Color.White, fontSize = 18.sp)
        }
        IconButton(onClick = onFlip) {
            Text("⟳", color = Color.White, fontSize = 22.sp)
        }
    }
}

@Composable
private fun BottomBar(
    isCapturing: Boolean,
    cameraReady: Boolean,
    hasPose: Boolean,
    onCapture: () -> Unit,
    onOpenLibrary: () -> Unit,
    onClearPose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (hasPose) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                .clickable(enabled = hasPose, onClick = onClearPose),
            contentAlignment = Alignment.Center,
        ) {
            if (hasPose) Text("✕", color = Color.White, fontSize = 18.sp)
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(enabled = !isCapturing && cameraReady, onClick = onCapture),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(if (isCapturing) Color.LightGray else Color.White),
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
                .clickable(onClick = onOpenLibrary),
            contentAlignment = Alignment.Center,
        ) {
            Text("🖼", fontSize = 22.sp)
        }
    }
}

@Composable
private fun GridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val color = Color.White.copy(alpha = 0.35f)
        val stroke = 1.dp.toPx()
        drawLine(color, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
        drawLine(color, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), stroke)
        drawLine(color, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
        drawLine(color, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), stroke)
    }
}

@Composable
private fun PoseLibraryContent(
    categories: List<String>,
    posesByCategory: Map<String, List<Pose>>,
    isPremium: Boolean,
    onSelectPose: (Pose) -> Unit,
    onLockedPoseTapped: () -> Unit,
) {
    var selectedCategory by remember(categories) {
        mutableStateOf(categories.firstOrNull().orEmpty())
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        labelColor = Color.White,
        selectedLabelColor = Color.White,
        containerColor = Color(0xFF333333),
        selectedContainerColor = Color(0xFF4CAF50),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .navigationBarsPadding(),
    ) {
        if (categories.isEmpty()) {
            Text(
                text = "暂无 Pose 数据。\n" +
                    "请确认：电脑已运行 API；手机已 adb reverse；\n" +
                    "数据库有 poses 记录。打开本抽屉时会自动再同步一次。\n" +
                    "看 Logcat 过滤标签：PoseCamera",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        } else {
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 13.sp) },
                        colors = chipColors,
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

            val poses = posesByCategory[selectedCategory].orEmpty()
            if (poses.isEmpty()) {
                Text(
                    text = "「$selectedCategory」下暂无模板",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                )
            } else {
                LazyRow(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(poses, key = { it.id }) { pose ->
                        PoseThumbnailItem(
                            pose = pose,
                            isUnlocked = isPremium || !pose.isPremium,
                            onSelect = { if (isPremium || !pose.isPremium) onSelectPose(pose) else onLockedPoseTapped() },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PoseThumbnailItem(
    pose: Pose,
    isUnlocked: Boolean,
    onSelect: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF2A2A2A))
            .clickable(onClick = onSelect),
    ) {
        coil.compose.AsyncImage(
            model = pose.thumbnailUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            alpha = if (isUnlocked) 1f else 0.45f,
        )
        if (!isUnlocked) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("🔒", fontSize = 20.sp)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF4CAF50))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text("高级", color = Color.White, fontSize = 9.sp)
            }
        }
    }
}

// Required for flash mode constants inside the composable scope
private object ImageCapture {
    const val FLASH_MODE_OFF = 0
    const val FLASH_MODE_ON = 1
    const val FLASH_MODE_AUTO = 2
}
