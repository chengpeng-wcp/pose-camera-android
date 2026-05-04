package com.pose.camera.ui.membership

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ScreenBlack = Color(0xFF000000)
private val CardDark = Color(0xFF1E1E1E)
private val LimeStart = Color(0xFFAEEA00)
private val LimeEnd = Color(0xFFE8F55A)
private val BenefitIconBg = Color(0xFF2A4A1A)
private val BenefitIconFg = Color(0xFFC8F53E)

@Composable
fun MembershipScreen(
    onClose: () -> Unit,
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToTerms: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Hero area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A3A0A), Color(0xFF000000)),
                        ),
                    ),
            ) {
                // Background green blobs
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 40.dp, y = (-20).dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF76C442).copy(alpha = 0.5f)),
                )
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.TopStart)
                        .offset(x = (-20).dp, y = 60.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFB8D400).copy(alpha = 0.3f)),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, bottom = 24.dp),
                ) {
                    // Sparkle effects
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Text("✦", color = Color.White, fontSize = 16.sp)
                        Text("✦", color = Color.White, fontSize = 10.sp)
                    }
                    Text(
                        text = "拍照不尴尬",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "POSE 鸭一下",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("✦", color = Color.White, fontSize = 20.sp)
                        Spacer(Modifier.width(6.dp))
                        Text("✦", color = Color.White, fontSize = 12.sp)
                    }
                }

                // Duck mascot
                Text(
                    text = "🦆",
                    fontSize = 48.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 40.dp, bottom = 20.dp),
                )
            }

            // Benefits card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardDark)
                    .padding(20.dp),
            ) {
                Text("成为会员", color = Color(0xFF8E8E93), fontSize = 14.sp)
                Text(
                    text = "解锁专属权益",
                    color = BenefitIconFg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(Modifier.height(20.dp))

                BenefitItem(icon = "🤸", label = "解锁所有高级姿势")
                Spacer(Modifier.height(16.dp))
                BenefitItem(icon = "HD", label = "照片保存高清无水印")
                Spacer(Modifier.height(16.dp))
                BenefitItem(icon = "AD", label = "免广告使用姿势库")
            }

            Spacer(Modifier.height(24.dp))

            // Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "¥29.9",
                    color = Color(0xFF8E8E93),
                    fontSize = 14.sp,
                    textDecoration = TextDecoration.LineThrough,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "¥9.9",
                    color = BenefitIconFg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text("永久会员", color = Color.White, fontSize = 16.sp)
            }

            Spacer(Modifier.height(16.dp))

            // CTA button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(LimeStart, LimeEnd)))
                    .clickable { /* purchase */ },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "立即开通",
                    color = Color.Black,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("开通会员即表示同意 ", color = Color(0xFF8E8E93), fontSize = 11.sp)
                Text(
                    text = "隐私政策",
                    color = Color(0xFF8E8E93),
                    fontSize = 11.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(onClick = onNavigateToPrivacy),
                )
                Text(" | ", color = Color(0xFF8E8E93), fontSize = 11.sp)
                Text(
                    text = "使用条款",
                    color = Color(0xFF8E8E93),
                    fontSize = 11.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(onClick = onNavigateToTerms),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "恢复购买",
                    color = Color(0xFF8E8E93),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { /* restore */ },
                )
            }
        }

        // Close button
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp)
                .align(Alignment.TopStart)
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF3A3A3C))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Text("✕", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BenefitItem(icon: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BenefitIconBg),
            contentAlignment = Alignment.Center,
        ) {
            if (icon.length <= 2 && icon.all { it.isLetter() }) {
                Text(icon, color = BenefitIconFg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else {
                Text(icon, fontSize = 20.sp)
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, fontSize = 16.sp)
    }
}
