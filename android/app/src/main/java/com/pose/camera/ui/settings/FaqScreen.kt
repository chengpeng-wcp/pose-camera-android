package com.pose.camera.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable

private val ScreenBlack = Color(0xFF000000)
private val CardDark = Color(0xFF1E1E1E)
private val DividerColor = Color(0xFF3A3A3C)

private data class FaqItem(val question: String, val answer: String)

private val faqItems = listOf(
    FaqItem(
        question = "会员是一次性付费吗?",
        answer = "是的，只需支付¥9.9即可永久解锁所有会员权益，无需订阅或续费。",
    ),
    FaqItem(
        question = "支付后多久生效?",
        answer = "支付成功后会员权益立即生效，您可以立即使用所有高级功能。",
    ),
    FaqItem(
        question = "购买会员后，可以退款吗?",
        answer = "由于是数字商品，付费后无法退款。如遇到问题，请尽快通过邮箱联系我们协助解决。",
    ),
    FaqItem(
        question = "更换设备后还能使用吗?",
        answer = "会员权益绑定您的账号，更换设备后重新登录即可继续使用。",
    ),
)

@Composable
fun FaqScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            }
            Text(
                text = "常见问题",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CardDark)
                .verticalScroll(rememberScrollState()),
        ) {
            faqItems.forEachIndexed { index, item ->
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Text(
                        text = "• ${item.question}",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.answer,
                        color = Color(0xFF8E8E93),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                    )
                }
                if (index < faqItems.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = DividerColor,
                        thickness = 0.5.dp,
                    )
                }
            }
        }
    }
}
