package com.pose.camera.ui.album

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import java.io.File

private val ScreenBlack = Color(0xFF000000)
private val LimeSelect = Color(0xFFB2FF59)
private val LimeGradientStart = Color(0xFFAEEA00)
private val LimeGradientEnd = Color(0xFFE8F55A)
private val PillGray = Color(0xFF3A3A3A)
private val ThumbPlaceholder = Color(0xFFBDBDBD)

@Composable
fun AlbumScreen(
    onBack: () -> Unit,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val viewer = uiState.viewerFile

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack),
    ) {
        if (viewer != null) {
            AsyncImage(
                model = viewer,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 88.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 52.dp, bottom = if (uiState.selectionMode && uiState.selectedPaths.isNotEmpty()) 88.dp else 16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.items, key = { it.absolutePath }) { file ->
                    AlbumThumbCell(
                        file = file,
                        hasLive = viewModel.hasLivePhoto(file),
                        selectionMode = uiState.selectionMode,
                        selected = file.absolutePath in uiState.selectedPaths,
                        onClick = {
                            if (uiState.selectionMode) {
                                viewModel.toggleSelectItem(file)
                            } else {
                                viewModel.openViewer(file)
                            }
                        },
                    )
                }
            }
        }

        AlbumTopBar(
            selectionMode = uiState.selectionMode,
            onBack = {
                if (viewer != null) viewModel.closeViewer()
                else onBack()
            },
            onSelectClick = viewModel::toggleSelectionMode,
            onCancelSelection = viewModel::cancelSelectionMode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )

        val showBottomActions = when {
            viewer != null -> true
            uiState.selectionMode && uiState.selectedPaths.isNotEmpty() -> true
            else -> false
        }
        if (showBottomActions) {
            val targets: List<File> = when {
                viewer != null -> listOf(viewer)
                else -> uiState.items.filter { it.absolutePath in uiState.selectedPaths }
            }
            AlbumBottomActions(
                onDelete = {
                    viewModel.deleteFiles(targets)
                    Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                },
                onSaveToGallery = {
                    val n = viewModel.exportFiles(targets)
                    Toast.makeText(
                        context,
                        if (n > 0) "已保存 $n 项到系统相册（图片/实况视频）" else "保存失败",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun AlbumTopBar(
    selectionMode: Boolean,
    onBack: () -> Unit,
    onSelectClick: () -> Unit,
    onCancelSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "<",
            color = Color.White,
            fontSize = 22.sp,
            modifier = Modifier
                .padding(start = 8.dp)
                .clickable(onClick = onBack),
        )
        Text(
            text = "相册",
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(PillGray)
                    .clickable(onClick = onCancelSelection)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text("取消", color = Color.White, fontSize = 14.sp)
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LimeSelect)
                    .clickable(onClick = onSelectClick)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text("选择", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AlbumThumbCell(
    file: File,
    hasLive: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(10.dp))
            .background(ThumbPlaceholder)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = file,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
        if (hasLive && !selectionMode) {
            Text(
                text = "实况",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) LimeSelect else Color.Transparent)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Text("✓", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AlbumBottomActions(
    onDelete: () -> Unit,
    onSaveToGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .clickable(onClick = onDelete)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("删除", color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier = Modifier
                .weight(1.4f)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(LimeGradientStart, LimeGradientEnd),
                    ),
                )
                .clickable(onClick = onSaveToGallery)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "保存到手机相册",
                color = Color.Black,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
