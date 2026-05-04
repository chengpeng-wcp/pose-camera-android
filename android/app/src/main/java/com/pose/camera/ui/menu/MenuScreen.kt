package com.pose.camera.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pose.camera.ui.auth.LoginSheetContent
import kotlinx.coroutines.launch

private val ScreenBlack = Color(0xFF000000)
private val CardDark = Color(0xFF1E1E1E)
private val SectionLabel = Color(0xFF8E8E93)
private val DividerColor = Color(0xFF3A3A3C)
private val BannerYellow = Color(0xFFE8F55A)
private val BannerGreen = Color(0xFF76C442)
private val Lime = Color(0xFFC8F53E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    isLoggedIn: Boolean = false,
    userName: String = "",
    onBack: () -> Unit,
    onNavigateToMembership: () -> Unit,
    onNavigateToLanguage: () -> Unit,
    onNavigateToTerms: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToFaq: () -> Unit,
    onShareApp: () -> Unit = {},
) {
    var showLoginSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            // Back button
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(44.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            }

            Spacer(Modifier.height(12.dp))

            // Profile row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!isLoggedIn) showLoginSheet = true
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3A3A3C)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoggedIn) {
                        Text("🦆", fontSize = 28.sp)
                    } else {
                        Text("🦆", fontSize = 28.sp, color = Color(0xFF8E8E93))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLoggedIn) userName else "立即登录",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isLoggedIn) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("V", color = Color(0xFFFFD700), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(4.dp))
                            Text("400 积分", color = SectionLabel, fontSize = 13.sp)
                        }
                    } else {
                        Text(
                            text = "微信一键登录，使用更多功能",
                            color = SectionLabel,
                            fontSize = 13.sp,
                        )
                    }
                }
                Text("›", color = SectionLabel, fontSize = 22.sp)
            }

            Spacer(Modifier.height(16.dp))

            // Membership banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(listOf(BannerYellow, BannerGreen)),
                    )
                    .clickable(onClick = onNavigateToMembership),
            ) {
                // Diamond pattern overlay (simulated with semi-transparent dots)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp, top = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "会员解锁专属权益",
                        color = Color(0xFF1A1A1A),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1A1A1A))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text("立即升级", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                // Character placeholder on right
                Text(
                    text = "📸",
                    fontSize = 48.sp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Settings & About card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark),
            ) {
                // Settings section
                Text(
                    text = "设置",
                    color = SectionLabel,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp),
                )
                MenuRowItem(
                    title = "语言",
                    trailing = "简体中文",
                    onClick = onNavigateToLanguage,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = DividerColor,
                    thickness = 0.5.dp,
                )

                // About section
                Text(
                    text = "关于",
                    color = SectionLabel,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp),
                )
                MenuRowItem(title = "使用条款", onClick = onNavigateToTerms)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = DividerColor,
                    thickness = 0.5.dp,
                )
                MenuRowItem(title = "隐私政策", onClick = onNavigateToPrivacy)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = DividerColor,
                    thickness = 0.5.dp,
                )
                MenuRowItem(title = "分享给好友", onClick = onShareApp)
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    color = DividerColor,
                    thickness = 0.5.dp,
                )
                MenuRowItem(title = "常见问题", onClick = onNavigateToFaq)
            }

            Spacer(Modifier.weight(1f))

            // Version info
            Text(
                text = "版本信息: V1.0.1",
                color = SectionLabel,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }

    // Login bottom sheet
    if (showLoginSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    showLoginSheet = false
                }
            },
            sheetState = sheetState,
            containerColor = Color(0xFF1C1C1E),
            dragHandle = null,
        ) {
            LoginSheetContent(
                termsAccepted = termsAccepted,
                onTermsToggle = { termsAccepted = !termsAccepted },
                onWechatLogin = {
                    if (!termsAccepted) {
                        showPrivacyDialog = true
                    } else {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            showLoginSheet = false
                        }
                    }
                },
                onGoogleLogin = {
                    if (!termsAccepted) {
                        showPrivacyDialog = true
                    }
                },
                onAppleLogin = {
                    if (!termsAccepted) {
                        showPrivacyDialog = true
                    }
                },
                onClose = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        showLoginSheet = false
                    }
                },
                onNavigateToPrivacy = onNavigateToPrivacy,
                onNavigateToTerms = onNavigateToTerms,
            )
        }
    }

    // Privacy policy dialog
    if (showPrivacyDialog) {
        PrivacyConsentDialog(
            onAgree = {
                termsAccepted = true
                showPrivacyDialog = false
            },
            onCancel = { showPrivacyDialog = false },
        )
    }
}

@Composable
private fun MenuRowItem(
    title: String,
    trailing: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = Color.White, fontSize = 16.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailing != null) {
                Text(trailing, color = SectionLabel, fontSize = 15.sp)
                Spacer(Modifier.width(6.dp))
            }
            Text("›", color = SectionLabel, fontSize = 20.sp)
        }
    }
}

@Composable
private fun PrivacyConsentDialog(
    onAgree: () -> Unit,
    onCancel: () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "隐私政策与使用条款",
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "为保证你的合法权益，请先阅读并同意隐私政策与使用条款。",
                color = Color(0xFF3C3C43),
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A1A1A))
                    .clickable(onClick = onAgree)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("同意并登录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFD1D1D6), RoundedCornerShape(12.dp))
                    .clickable(onClick = onCancel)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("取消", color = Color.Black, fontSize = 16.sp)
            }
        }
    }
}
