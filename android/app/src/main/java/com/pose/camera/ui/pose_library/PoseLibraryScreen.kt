package com.pose.camera.ui.pose_library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.pose.camera.domain.model.Pose
import com.pose.camera.domain.model.PoseLevel
import com.pose.camera.ui.camera.CameraViewModel
import com.pose.camera.ui.navigation.Routes

private val BgBlack = Color(0xFF000000)
private val SidebarBg = Color(0xFF1A1A1A)
private val Lime = Color(0xFFC0FF3E)
private val BadgeBasic = Color(0xFF2196F3)

private fun tabEmoji(tabId: String) = when (tabId) {
    "scene" -> "🤸"
    "style" -> "🧍"
    "shot" -> "📐"
    "people" -> "👫"
    else -> "◆"
}

@Composable
fun PoseLibraryScreen(
    navController: NavController,
    onNavigateToLogin: () -> Unit,
    viewModel: PoseLibraryViewModel = hiltViewModel(),
) {
    val cameraVm: CameraViewModel = hiltViewModel(navController.getBackStackEntry(Routes.CAMERA))
    val ui by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBlack)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { navController.popBackStack() },
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                "Pose 库",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(44.dp))
        }

        when {
            ui.isLoadingFacets && ui.tabs.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Lime, modifier = Modifier.size(40.dp))
                }
            }

            ui.errorMessage != null && ui.tabs.isEmpty() -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(ui.errorMessage!!, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "重试",
                        color = Lime,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.refreshFacets() }
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                    )
                }
            }

            else -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(ui.tabs, key = { it.id }) { tab ->
                        TopTabItem(
                            emoji = tabEmoji(tab.id),
                            label = tab.label,
                            selected = tab.id == ui.selectedTabId,
                            onClick = { viewModel.onTabSelected(tab.id) },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .width(108.dp)
                            .fillMaxHeight()
                            .background(SidebarBg),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(ui.facetOptions, key = { it }) { label ->
                            val sel = label == ui.selectedFacet
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .clickable { viewModel.onFacetSelected(label) }
                                    .background(if (sel) Color.White.copy(alpha = 0.08f) else Color.Transparent),
                            ) {
                                if (sel) {
                                    Box(
                                        Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(Lime),
                                    )
                                }
                                Text(
                                    text = label,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(BgBlack),
                    ) {
                        when {
                            ui.isLoadingPoses -> {
                                CircularProgressIndicator(
                                    color = Lime,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(36.dp),
                                )
                            }

                            ui.poses.isEmpty() -> {
                                Text(
                                    "暂无模板",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 14.sp,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }

                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(ui.poses, key = { it.id }) { pose ->
                                        PoseCard(
                                            pose = pose,
                                            unlocked = ui.isPremium || !pose.isPremium,
                                            onClick = {
                                                if (ui.isPremium || !pose.isPremium) {
                                                    cameraVm.selectPose(pose)
                                                    navController.popBackStack()
                                                } else {
                                                    onNavigateToLogin()
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopTabItem(
    emoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Lime else Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp),
                )
                .background(Color(0xFF222222)),
            contentAlignment = Alignment.Center,
        ) {
            Text(emoji, fontSize = 22.sp)
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) Lime else Color.Transparent,
        ) {
            Text(
                label,
                color = if (selected) Color.Black else Color.White,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun PoseCard(
    pose: Pose,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val advanced = pose.level == PoseLevel.PREMIUM
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF222222))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = pose.overlayUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = if (unlocked) 1f else 0.4f,
        )
        Text(
            if (advanced) "高级" else "基础",
            color = if (advanced) Color.Black else Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (advanced) Lime else BadgeBasic)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (!unlocked) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🔒", fontSize = 22.sp)
                    Text(
                        "会员解锁",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
