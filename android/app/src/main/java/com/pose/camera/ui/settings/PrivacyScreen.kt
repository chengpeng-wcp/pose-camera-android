package com.pose.camera.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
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
                text = "隐私协议",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = """
欢迎使用 Pose 相机

我们非常重视您的隐私，并承诺保护您的个人信息。请您仔细阅读以下隐私政策。

1. 信息收集

我们仅收集在提供服务所必要的最少信息。我们不会收集您的真实姓名、银行卡号、电话号码等高度敏感信息。收集信息仅包括：登录账户信息、设备标识符、使用日志（匿名统计）。

2. 信息使用

我们收集的信息用于：提供和改进应用功能；保存您的偏好设置；统计用户行为以优化体验。我们不会将您的信息出售给第三方，也不会用于与服务无关的目的。

3. 数据安全

我们采用合理的技术措施保护您的个人信息。所有数据传输均加密处理，不同用户的数据相互隔离。

4. 相机和存储权限

相机权限：用于为您拍摄照片和对标 Pose 库。存储权限：用于保存您拍摄的照片到设备。我们不会将您的照片上传至云端。

5. AI 生成内容说明

本应用内的 AI 生成人物形象为虚构形象，不代表任何真实人物。如有相似，纯属巧合，不构成对真实人物的描绘。

6. AI 生成内容版权说明

6.1 App 内 AI 生成人物均为虚构形象，由 AI 工具生成并经平台处理，与任何真实人物无关。任何使用，不视为对真实人物形象权的侵权，本平台不对此承担法律责任。

6.2 用户使用 App 拍摄的照片版权归用户所有，平台不对用户生成内容承担版权责任。

7. 政策更新

我们可能不时修订本隐私政策。重大变更会通过应用内通知告知您。

8. 联系我们

如对本隐私政策有任何疑问，请联系：1641635616@qq.com

最后更新时间：2026 年 4 月 22 日
                """.trimIndent(),
                color = Color(0xFFD1D1D6),
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}
