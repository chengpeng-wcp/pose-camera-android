package com.pose.camera.ui.auth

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val SheetBg = Color(0xFF1C1C1E)
private val ButtonBg = Color(0xFF2C2C2E)
private val WechatGreen = Color(0xFF07C160)
private val TextGray = Color(0xFF8E8E93)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
) {
    var termsAccepted by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(SheetBg)
                .navigationBarsPadding(),
        ) {
            LoginSheetContent(
                termsAccepted = termsAccepted,
                onTermsToggle = { termsAccepted = !termsAccepted },
                onWechatLogin = {
                    if (!termsAccepted) showPrivacyDialog = true else onBack()
                },
                onGoogleLogin = {
                    if (!termsAccepted) showPrivacyDialog = true
                },
                onAppleLogin = {
                    if (!termsAccepted) showPrivacyDialog = true
                },
                onClose = onBack,
                onNavigateToPrivacy = onNavigateToPrivacy,
                onNavigateToTerms = onNavigateToTerms,
            )
        }
    }

    if (showPrivacyDialog) {
        Dialog(onDismissRequest = { showPrivacyDialog = false }) {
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
                        .clickable {
                            termsAccepted = true
                            showPrivacyDialog = false
                        }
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
                        .clickable { showPrivacyDialog = false }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("取消", color = Color.Black, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun LoginSheetContent(
    termsAccepted: Boolean,
    onTermsToggle: () -> Unit,
    onWechatLogin: () -> Unit,
    onGoogleLogin: () -> Unit,
    onAppleLogin: () -> Unit,
    onClose: () -> Unit,
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Title row
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "欢迎登录 Pose 相机",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3A3A3C))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Text("✕", color = Color.White, fontSize = 14.sp)
            }
        }

        Spacer(Modifier.height(24.dp))

        // App logo
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF3A3A3C), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🦆", fontSize = 32.sp)
                Text(
                    text = "Pose",
                    color = Color(0xFFC8F53E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        // WeChat login button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ButtonBg)
                .clickable(onClick = onWechatLogin)
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(WechatGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("💬", fontSize = 12.sp)
                }
                Text("微信登录", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Google + Apple row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ButtonBg)
                    .clickable(onClick = onGoogleLogin)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("G", color = Color(0xFF4285F4), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("谷歌登录", color = Color.White, fontSize = 14.sp)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ButtonBg)
                    .clickable(onClick = onAppleLogin)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("", color = Color.White, fontSize = 18.sp)
                    Text("Apple 登录", color = Color.White, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Terms row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (termsAccepted) Color(0xFFC8F53E) else Color.Transparent)
                    .border(1.5.dp, if (termsAccepted) Color(0xFFC8F53E) else TextGray, CircleShape)
                    .clickable(onClick = onTermsToggle),
                contentAlignment = Alignment.Center,
            ) {
                if (termsAccepted) {
                    Text("✓", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = TextGray, fontSize = 13.sp)) { append("已阅读并同意 ") }
                    withStyle(SpanStyle(color = Color.White, fontSize = 13.sp, textDecoration = TextDecoration.Underline)) { append("隐私政策") }
                    withStyle(SpanStyle(color = TextGray, fontSize = 13.sp)) { append(" | ") }
                    withStyle(SpanStyle(color = Color.White, fontSize = 13.sp, textDecoration = TextDecoration.Underline)) { append("使用条款") }
                },
                modifier = Modifier.clickable(onClick = onTermsToggle),
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}
