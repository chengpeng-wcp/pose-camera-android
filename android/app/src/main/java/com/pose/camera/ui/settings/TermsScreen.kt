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
fun TermsScreen(onBack: () -> Unit) {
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
                text = "使用条款",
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

            TermsText(
                """
欢迎使用 Pose 相机

感谢您选择 Pose 相机（以下简称"本应用"）。在使用本应用之前，请您仔细阅读以下条款，一旦使用，即视为接受。

1. 服务内容

Pose 相机是一款帮助用户拍出更好照片的应用，提供 Pose 参考、姿势库、拍照辅助等功能。本服务仅供个人非商业使用。

2. 用户行为

用户须遵守所有适用法律法规，不得将本应用用于任何违法、侵权或不当用途。禁止上传、分享或传播违法、色情、暴力或侵犯他人权益的内容。

3. 账户与信息

您需要登录账户才能使用高级功能。我们会妥善保管您的账户信息，但不对因用户自身操作失误导致的损失负责。

4. 知识产权

本应用内所有内容（包括但不限于文字、图片、图标、代码）均受版权保护，未经许可，不得复制、传播或商业使用。

5. 会员服务

会员服务为一次性付费，购买后永久有效，不支持退款。具体会员权益以应用内说明为准。

6. 免责声明

本应用内的 AI 生成内容及虚拟人物形象不代表真实人物，本应用不对用户生成的内容承担法律责任。

7. 隐私保护

请参阅我们的隐私政策了解我们如何收集和使用您的信息。

8. 条款变更

我们可能不定期更新本条款。重大变更会通过应用内通知或更新说明告知您。继续使用即视为接受更新后的条款。

9. 适用法律

本条款受中华人民共和国法律管辖。

10. 联系我们

如有疑问，请通过 help@posecamera.app 联系我们。

最后更新时间：2026 年 4 月 22 日
                """.trimIndent(),
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun TermsText(text: String) {
    Text(
        text = text,
        color = Color(0xFFD1D1D6),
        fontSize = 14.sp,
        lineHeight = 22.sp,
    )
}
