package com.youji.fuellog.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.data.AuthProvider
import com.youji.fuellog.ui.theme.YoujiTheme

val providerTint = mapOf(
    AuthProvider.WECHAT to Color(0xFF2AAE67),
    AuthProvider.QQ to Color(0xFF3F9BDC),
    AuthProvider.HUAWEI to Color(0xFFCE4B3B),
    AuthProvider.APPLE to Color(0xFF171A18)
)

private val loginChannels = listOf(AuthProvider.WECHAT, AuthProvider.QQ, AuthProvider.HUAWEI, AuthProvider.APPLE)

/** 登录页：第三方账号授权（本地模拟，接入真实 OAuth 时替换实现即可）。 */
@Composable
fun LoginScreen(
    onSignIn: (AuthProvider, (Result<Unit>) -> Unit) -> Unit,
    onGuest: () -> Unit
) {
    val colors = YoujiTheme.colors
    var pendingProvider by remember { mutableStateOf<AuthProvider?>(null) }
    var authorizing by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(72.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(colors.ink),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.WaterDrop, null, tint = colors.bg, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text("油迹", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(26.dp))
        Text("登录油迹", color = colors.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "一个账号绑定多辆车，切换自如；\n云端数据同步即将开放，登录先备好身份。",
            color = colors.muted,
            fontSize = 12.5.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(30.dp))
        loginChannels.forEach { provider ->
            Surface(
                onClick = { if (!authorizing) pendingProvider = provider },
                modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                shape = RoundedCornerShape(13.dp),
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.line)
            ) {
                Row(
                    modifier = Modifier.height(56.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(providerTint[provider] ?: colors.ink),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            provider.shortMark,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${provider.label}登录",
                        color = colors.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text("授权登录", color = colors.muted, fontSize = 11.sp)
                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.muted, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "点击登录即代表同意《用户协议》与《隐私政策》；\n授权信息仅用于建立你的账号，当前版本数据仍保存在本机。",
            color = colors.muted,
            fontSize = 10.sp,
            lineHeight = 16.sp
        )

        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                "暂不登录，离线使用",
                color = colors.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !authorizing) { onGuest() }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
    }

    pendingProvider?.let { provider ->
        AlertDialog(
            onDismissRequest = { if (!authorizing) pendingProvider = null },
            containerColor = colors.surface,
            title = { Text("${provider.label}授权", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(
                        "「油迹」申请获取以下信息：",
                        color = colors.muted,
                        fontSize = 12.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    AuthScopeRow("你的昵称与头像")
                    AuthScopeRow("OpenID（用于标识账号）")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "授权仅在本机生成登录会话，不会上传你的补能记录。",
                        color = colors.muted,
                        fontSize = 10.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !authorizing,
                    onClick = {
                        authorizing = true
                        onSignIn(provider) { result ->
                            authorizing = false
                            pendingProvider = null
                            // 成功后 session 流更新，外层自动进入主界面
                            result.exceptionOrNull()
                        }
                    }
                ) {
                    Text(
                        if (authorizing) "授权中…" else "同意授权",
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !authorizing, onClick = { pendingProvider = null }) {
                    Text("取消", color = colors.muted)
                }
            }
        )
    }
}

@Composable
private fun AuthScopeRow(text: String) {
    val colors = YoujiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
        Spacer(Modifier.width(7.dp))
        Text(text, color = colors.ink2, fontSize = 11.5.sp)
    }
}
