package com.youji.fuellog.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.data.MapConfig
import com.youji.fuellog.data.AuthProvider
import com.youji.fuellog.data.AuthUser
import com.youji.fuellog.data.MapProvider
import com.youji.fuellog.data.UpdateResult
import com.youji.fuellog.data.configured
import com.youji.fuellog.domain.Snapshot
import com.youji.fuellog.domain.ThemePref
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.AppViewModel
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.ConfirmDialog
import com.youji.fuellog.ui.components.ScreenHeader
import com.youji.fuellog.ui.components.vehicleIcon
import com.youji.fuellog.ui.components.YoujiTopBar
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    state: AppUiState,
    viewModel: AppViewModel
) {
    val colors = YoujiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showReset by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }
    var showSyncInfo by remember { mutableStateOf(false) }
    var showMapConfig by remember { mutableStateOf(false) }
    var updateDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingUpdateUrl by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var calcExpanded by remember { mutableStateOf(false) }
    var mapHint by remember { mutableStateOf<String?>(null) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirm by remember { mutableStateOf<Uri?>(null) }
    var showSignOut by remember { mutableStateOf(false) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var deleteVehicleTarget by remember { mutableStateOf<com.youji.fuellog.domain.Vehicle?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = viewModel.exportBackup(uri)
            backupMessage = result.fold(
                onSuccess = { count -> "已备份 $count 条记录与关联发票" },
                onFailure = { it.message ?: "备份失败，请重试" }
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        showRestoreConfirm = uri
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            YoujiTopBar()
            ScreenHeader(
                title = "我的油迹",
                subtitle = "管理车型、数据与应用更新。",
                eyebrow = "车辆与偏好"
            )

            val meta = state.vehicleType
            AccountCard(
                session = state.session,
                onSignOut = { showSignOut = true }
            )

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("我的车辆", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("已绑定 ${state.vehicles.size} 辆 · 点击切换", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    state.vehicles.forEach { vehicle ->
                        val active = vehicle.id == state.activeVehicle?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .combinedClickable(
                                    onClick = { if (!active) viewModel.selectVehicle(vehicle.id) },
                                    onLongClick = { deleteVehicleTarget = vehicle }
                                )
                                .background(if (active) colors.accentSoft else colors.surface2)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(vehicleIcon(vehicle.type), null, tint = if (active) colors.accentInk else colors.muted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    vehicle.name,
                                    color = if (active) colors.accentInk else colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    "${vehicle.type.label} · ${vehicle.type.hint}",
                                    color = colors.muted,
                                    fontSize = 10.sp
                                )
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, "当前车辆", tint = colors.accentInk, modifier = Modifier.size(16.dp))
                            } else {
                                Text("使用", color = colors.muted, fontSize = 10.5.sp)
                            }
                        }
                        Spacer(Modifier.height(7.dp))
                    }
                    Surface(
                        onClick = { showAddVehicle = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(11.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Row(
                            modifier = Modifier.height(44.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = colors.accentInk, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("添加车辆", color = colors.accentInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "长按车辆可删除；当前车辆：${state.activeVehicle?.name ?: "—"}",
                        color = colors.muted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            DataOverviewCard(vehicleType = state.vehicleType, snapshot = state.snapshot)

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("外观主题", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("纸张 / 夜路", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(11.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ThemePref.entries.forEach { pref ->
                            val active = pref == state.themePref
                            Surface(
                                onClick = {
                                    viewModel.setThemePref(pref)
                                    Toast.makeText(context, "已切换为「${pref.label}」主题", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(11.dp),
                                color = if (active) colors.accentSoft else colors.surface2,
                                border = BorderStroke(1.dp, if (active) colors.accent else colors.line)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp))) {
                                        val swatches = themeSwatches(pref)
                                        swatches.forEach { Box(Modifier.weight(1f).height(22.dp).background(it)) }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(pref.label, color = if (active) colors.accentInk else colors.muted, fontSize = 10.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 0) {
                Column {
                    ActionRow(
                        icon = Icons.Rounded.CloudUpload,
                        title = "备份全部数据",
                        subtitle = "导出全部车辆、记录与发票为 zip 文件",
                        tail = "",
                        onClick = {
                            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.CHINA)
                                .format(java.util.Date())
                            runCatching { exportLauncher.launch("youji-backup-$stamp.zip") }
                                .onFailure { Toast.makeText(context, "无法创建备份文件", Toast.LENGTH_SHORT).show() }
                        }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.Restore,
                        title = "从备份恢复",
                        subtitle = "选择油迹备份文件，整库替换现有数据",
                        tail = "",
                        onClick = {
                            runCatching { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
                                .onFailure { Toast.makeText(context, "无法打开文件选择器", Toast.LENGTH_SHORT).show() }
                        }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.Settings,
                        title = "定位与地图服务",
                        subtitle = mapHint ?: mapSubtitle(state),                        tail = if (state.mapConfig.configured()) "已配置" else "未配置",
                        onClick = { showMapConfig = true }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = "重新载入示例数据",
                        subtitle = "恢复当前车型的示例记录与发票",
                        tail = "",
                        onClick = { showReset = true }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "应用更新",
                        subtitle = "当前版本 v${viewModel.updateService.currentVersion} · 检查在线更新",
                        tail = if (checkingUpdate) "检查中…" else "检查",
                        onClick = {
                            if (checkingUpdate) return@ActionRow
                            checkingUpdate = true
                            scope.launch {
                                val result = viewModel.checkForUpdate()
                                checkingUpdate = false
                                when (result) {
                                    is UpdateResult.NotConfigured -> {
                                        pendingUpdateUrl = null
                                        updateDialog = "已是最新版本" to
                                            "当前版本 v${result.currentVersion}。在线更新接口已预留，接入更新服务后，可在这里检查并下载新版本。"
                                    }
                                    is UpdateResult.UpToDate -> {
                                        pendingUpdateUrl = null
                                        updateDialog = "已是最新版本" to "当前版本 v${result.currentVersion}，无需更新。"
                                    }
                                    is UpdateResult.Available -> {
                                        pendingUpdateUrl = result.downloadUrl
                                        updateDialog = "发现新版本 v${result.version}" to
                                            (if (result.notes.isNotBlank()) result.notes + " " else "") +
                                            "当前版本 v${result.currentVersion}，可前往下载更新。"
                                    }
                                    is UpdateResult.Error -> {
                                        pendingUpdateUrl = null
                                        updateDialog = "暂时无法检查更新" to "${result.message}。当前版本 v${result.currentVersion}。"
                                    }
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.Cloud,
                        title = "云备份与同步",
                        subtitle = "接口已预留，后续版本开放",
                        tail = "规划中",
                        onClick = { showSyncInfo = true }
                    )
                    HorizontalDivider(color = colors.line)
                    ActionRow(
                        icon = Icons.Rounded.Delete,
                        title = "清空当前车型数据",
                        subtitle = "移除该车型全部补能记录与发票",
                        tail = "",
                        danger = true,
                        onClick = { showClear = true }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 0) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { calcExpanded = !calcExpanded }.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("能耗是怎么算的？", color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Icon(if (calcExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = colors.muted, modifier = Modifier.size(18.dp))
                    }
                    if (calcExpanded) {
                        HorizontalDivider(color = colors.line)
                        Text(
                            calcCopy(state.vehicleType),
                            color = colors.muted,
                            fontSize = 11.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("油迹 YOUJI", color = colors.ink2, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(4.dp))
                Text("版本 v${viewModel.updateService.currentVersion}", color = colors.muted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    backupMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { backupMessage = null },
            containerColor = colors.surface,
            title = { Text(if (message.startsWith("已备份")) "备份完成" else "操作未完成", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text(message, color = colors.muted, fontSize = 12.5.sp, lineHeight = 20.sp) },
            confirmButton = { TextButton(onClick = { backupMessage = null }) { Text("知道了", color = colors.accent, fontWeight = FontWeight.SemiBold) } }
        )
    }

    showRestoreConfirm?.let { uri ->
        ConfirmDialog(
            title = "从备份恢复？",
            text = "恢复会用备份文件中的车辆、记录与发票替换当前全部数据，现有数据将被覆盖且无法恢复。",
            confirmLabel = "覆盖恢复",
            onDismiss = { showRestoreConfirm = null },
            onConfirm = {
                showRestoreConfirm = null
                scope.launch {
                    val result = viewModel.importBackup(uri)
                    backupMessage = result.fold(
                        onSuccess = { count -> "已恢复 $count 条记录与关联发票" },
                        onFailure = { it.message ?: "恢复失败，请确认文件后重试" }
                    )
                }
            }
        )
    }

    if (showReset) {
        ConfirmDialog(
            title = "重新载入示例数据？",
            text = "将用当前车型的示例记录与示例发票替换现有数据，现有记录会被清除且无法恢复。",
            confirmLabel = "替换为示例",
            onDismiss = { showReset = false },
            onConfirm = {
                showReset = false
                viewModel.resetDemo()
                Toast.makeText(context, "已重新载入示例数据", Toast.LENGTH_SHORT).show()
            }
        )
    }
    if (showClear) {
        ConfirmDialog(
            title = "清空当前车型数据？",
            text = "当前车型的全部补能记录与发票图片都会被移除，且无法恢复。",
            confirmLabel = "清空全部",
            onDismiss = { showClear = false },
            onConfirm = {
                showClear = false
                viewModel.clearCurrent()
                Toast.makeText(context, "已清空当前车型数据", Toast.LENGTH_SHORT).show()
            }
        )
    }
    if (showSignOut) {
        ConfirmDialog(
            title = "退出登录？",
            text = "退出后需重新登录才能使用账号能力；本机数据与已绑定的车辆会保留。",
            confirmLabel = "退出登录",
            onDismiss = { showSignOut = false },
            onConfirm = {
                showSignOut = false
                viewModel.signOut()
            }
        )
    }
    if (showAddVehicle) {
        AddVehicleDialog(
            onDismiss = { showAddVehicle = false },
            onConfirm = { name, type ->
                viewModel.addVehicle(name, type)
                showAddVehicle = false
                Toast.makeText(context, "已添加「$name」并切换为当前车辆", Toast.LENGTH_SHORT).show()
            }
        )
    }
    deleteVehicleTarget?.let { vehicle ->
        ConfirmDialog(
            title = "删除「${vehicle.name}」？",
            text = "这辆车的全部补能记录与发票会一并删除，且无法恢复。至少需要保留一辆车。",
            confirmLabel = "删除车辆",
            onDismiss = { deleteVehicleTarget = null },
            onConfirm = {
                deleteVehicleTarget = null
                viewModel.deleteVehicle(vehicle.id) { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "已删除「${vehicle.name}」" else "至少保留一辆车，无法删除",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showSyncInfo) {
        AlertDialog(
            onDismissRequest = { showSyncInfo = false },
            containerColor = colors.surface,
            title = { Text("云备份与同步（规划中）", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("数据层已预留同步接口，后续版本可接入账号与多端同步；当前版本可先用「备份全部数据」导出 zip 文件。", color = colors.muted, fontSize = 12.5.sp, lineHeight = 20.sp) },
            confirmButton = { TextButton(onClick = { showSyncInfo = false }) { Text("知道了", color = colors.accent, fontWeight = FontWeight.SemiBold) } }
        )
    }
    if (showMapConfig) {
        MapConfigDialog(
            initialProvider = state.mapConfig.provider,
            initialToken = state.mapConfig.token,
            onDismiss = { showMapConfig = false },
            onSave = { provider, token ->
                viewModel.setMapConfig(provider, token)
                mapHint = null
                showMapConfig = false
                Toast.makeText(
                    context,
                    if (provider == MapProvider.NONE) "已停用定位服务" else "已启用${provider.label}定位服务",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
    updateDialog?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { updateDialog = null },
            containerColor = colors.surface,
            title = { Text(title, color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text(message, color = colors.muted, fontSize = 12.5.sp, lineHeight = 20.sp) },
            confirmButton = {
                if (pendingUpdateUrl != null) {
                    TextButton(onClick = {
                        val url = pendingUpdateUrl
                        updateDialog = null
                        if (url != null) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure { Toast.makeText(context, "无法打开下载链接", Toast.LENGTH_SHORT).show() }
                        }
                    }) { Text("立即更新", color = colors.accent, fontWeight = FontWeight.SemiBold) }
                } else {
                    TextButton(onClick = { updateDialog = null }) { Text("知道了", color = colors.accent, fontWeight = FontWeight.SemiBold) }
                }
            },
            dismissButton = if (pendingUpdateUrl != null) {
                { TextButton(onClick = { updateDialog = null }) { Text("稍后再说", color = colors.muted) } }
            } else null
        )
    }
}

/** 账号卡片：头像 + 昵称 + 渠道，点击退出登录。 */
@Composable
private fun AccountCard(session: AuthUser?, onSignOut: () -> Unit) {
    val colors = YoujiTheme.colors
    val user = session ?: return
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val mark = if (user.provider == AuthProvider.GUEST) "客" else user.provider.shortMark
            val tint = providerTint[user.provider] ?: colors.ink
            Box(Modifier.size(44.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
                Text(mark, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.nickname, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (user.isGuest) "游客模式 · 数据仅保存在本机" else "${user.provider.label}账号 · 可绑定多辆车",
                    color = colors.muted,
                    fontSize = 10.5.sp
                )
            }
            Surface(
                onClick = onSignOut,
                shape = RoundedCornerShape(9.dp),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Logout, null, tint = colors.ink2, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("退出登录", color = colors.ink2, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** 添加车辆：名称 + 类型。 */
@Composable
private fun AddVehicleDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, VehicleType) -> Unit
) {
    val colors = YoujiTheme.colors
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(VehicleType.FUEL) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("添加车辆", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.trim().take(16) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("车辆名称，如“家里那台油车”", color = colors.muted.copy(alpha = 0.7f), fontSize = 12.5.sp) },
                    shape = RoundedCornerShape(10.dp),
                    textStyle = TextStyle(fontSize = 13.sp, color = colors.ink),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.line,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        cursorColor = colors.accent
                    )
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    VehicleType.entries.forEach { option ->
                        val active = option == type
                        Surface(
                            onClick = { type = option },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) colors.accentSoft else colors.surface2,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.line)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    vehicleIcon(option), null,
                                    tint = if (active) colors.accentInk else colors.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    option.label,
                                    color = if (active) colors.accentInk else colors.muted,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "每辆车独立记账与统计，随时在列表里切换。",
                    color = colors.muted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name, type) }
            ) { Text("添加并使用", color = colors.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = colors.muted) }
        }
    )
}

private fun mapSubtitle(state: AppUiState): String = when (state.mapConfig.provider) {
    MapProvider.AMAP -> "高德 · Token 已保存" + if (state.mapConfig.token.isBlank()) "（待填写）" else ""
    MapProvider.TIANDITU -> "天地图 · Token 已保存" + if (state.mapConfig.token.isBlank()) "（待填写）" else ""
    MapProvider.NONE -> "使用系统定位 + 高德 / 天地图 Token 查询附近站点"
}

@Composable
private fun MapConfigDialog(
    initialProvider: MapProvider,
    initialToken: String,
    onDismiss: () -> Unit,
    onSave: (MapProvider, String) -> Unit
) {
    val colors = YoujiTheme.colors
    var provider by remember { mutableStateOf(initialProvider) }
    var token by remember { mutableStateOf(initialToken) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("定位与地图服务", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text(
                    "填写你自己申请的地图服务 Token 后，记一笔页面可获取当前位置并推荐附近站点。Token 仅保存在本机。",
                    color = colors.muted,
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        MapProvider.AMAP to "高德",
                        MapProvider.TIANDITU to "天地图",
                        MapProvider.NONE to "停用"
                    ).forEach { (option, label) ->
                        val active = provider == option
                        Surface(
                            onClick = { provider = option },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) colors.accentSoft else colors.surface2,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.line)
                        ) {
                            Text(
                                label,
                                color = if (active) colors.accentInk else colors.muted,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (provider == MapProvider.AMAP) {
                    DialogHint("高德「Web 服务」Key，在 lbs.amap.com 控制台申请")
                } else if (provider == MapProvider.TIANDITU) {
                    DialogHint("天地图服务端 Token，在 lbs.tianditu.gov.cn 控制台申请")
                }
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it.trim().take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = provider != MapProvider.NONE,
                    placeholder = {
                        Text(
                            if (provider == MapProvider.TIANDITU) "输入天地图 Token" else if (provider == MapProvider.AMAP) "输入高德 Key" else "已停用在线服务",
                            color = colors.muted.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    textStyle = TextStyle(fontSize = 13.sp, color = colors.ink),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.line,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        cursorColor = colors.accent
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(provider, token) },
                enabled = provider == MapProvider.NONE || token.isNotBlank()
            ) { Text("保存", color = colors.accent, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = colors.muted) }
        }
    )
}

@Composable
private fun DialogHint(text: String) {
    val colors = YoujiTheme.colors
    Text(
        text,
        color = colors.muted,
        fontSize = 10.sp,
        lineHeight = 15.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun DataOverviewCard(vehicleType: VehicleType, snapshot: Snapshot) {
    val colors = YoujiTheme.colors
    val s = snapshot.summary
    val countLabel = when (vehicleType) {
        VehicleType.FUEL -> "次加油"
        VehicleType.HYBRID -> "次补能"
        VehicleType.EV -> "次充电"
    }
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 16) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("数据概览", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text("${s.invoiceCount} 张发票 · ${s.count} $countLabel", color = colors.muted, fontSize = 10.5.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        Format.money(s.totalCost),
                        color = colors.ink,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text("累计花费", color = colors.muted, fontSize = 9.5.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.line)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                OverviewStat("累计里程", Format.number(s.totalDistance, 0, 0), "km", Modifier.weight(1f), false)
                OverviewStat("累计补能", s.count.toString(), "次", Modifier.weight(1f), true)
                OverviewStat("发票", s.invoiceCount.toString(), "张", Modifier.weight(1f), true)
            }
            if (vehicleType == VehicleType.HYBRID) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.line)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    OverviewStat(
                        "平均油耗",
                        s.averageConsumption?.let { Format.decimal(it) } ?: "—",
                        if (s.averageConsumption != null) "L/100km" else "",
                        Modifier.weight(1f),
                        false
                    )
                    OverviewStat(
                        "平均电耗",
                        s.averageEvConsumption?.let { Format.decimal(it) } ?: "—",
                        if (s.averageEvConsumption != null) "kWh/100km" else "",
                        Modifier.weight(1f),
                        true
                    )
                    OverviewStat("每公里成本", s.averageCostPerKm?.let { Format.money(it) } ?: "—", "/km", Modifier.weight(1f), true)
                }
            } else {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = colors.line)
                Spacer(Modifier.height(12.dp))
                if (vehicleType == VehicleType.FUEL) {
                    Row(Modifier.fillMaxWidth()) {
                        OverviewStat(
                            "平均油耗",
                            s.averageConsumption?.let { Format.decimal(it) } ?: "—",
                            if (s.averageConsumption != null) "L/100km" else "",
                            Modifier.weight(1f),
                            false
                        )
                        OverviewStat(
                            "每公里油费",
                            s.averageCostPerKm?.let { Format.money(it) } ?: "—",
                            "/km",
                            Modifier.weight(1f),
                            true
                        )
                        OverviewStat("累计油量", Format.number(s.totalVolume, 0, 2), "L", Modifier.weight(1f), true)
                    }
                } else {
                    Row(Modifier.fillMaxWidth()) {
                        OverviewStat(
                            "平均电耗",
                            s.averageEvConsumption?.let { Format.decimal(it) } ?: "—",
                            if (s.averageEvConsumption != null) "kWh/100km" else "",
                            Modifier.weight(1f),
                            false
                        )
                        OverviewStat(
                            "每公里电费",
                            s.averageCostPerKm?.let { Format.money(it) } ?: "—",
                            "/km",
                            Modifier.weight(1f),
                            true
                        )
                        OverviewStat("累计电量", Format.number(s.totalKwh, 0, 2), "kWh", Modifier.weight(1f), true)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewStat(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    divider: Boolean
) {
    val colors = YoujiTheme.colors
    Row(modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        if (divider) Box(Modifier.width(1.dp).fillMaxHeight().background(colors.line))
        Column(Modifier.padding(start = if (divider) 12.dp else 0.dp)) {
            Text(label, color = colors.muted, fontSize = 10.sp)
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(2.dp))
                    Text(unit, color = colors.muted, fontSize = 9.5.sp, modifier = Modifier.padding(bottom = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tail: String,
    onClick: () -> Unit,
    danger: Boolean = false
) {
    val colors = YoujiTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(if (danger) colors.claySoft else colors.surface2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (danger) colors.clay else colors.ink2, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = colors.muted, fontSize = 10.5.sp, lineHeight = 15.sp)
        }
        if (tail.isNotEmpty()) {
            Text(tail, color = colors.muted, fontSize = 10.sp, modifier = Modifier.padding(end = 2.dp))
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = colors.muted, modifier = Modifier.size(16.dp))
    }
}

private fun themeSwatches(pref: ThemePref): List<Color> = when (pref) {
    ThemePref.PAPER -> listOf(Color(0xFFF3F3F0), Color(0xFF171A18), Color(0xFF1F5A47))
    ThemePref.NIGHT -> listOf(Color(0xFF0F1110), Color(0xFFF1F3EF), Color(0xFF9CC5B0))
    ThemePref.SYSTEM -> listOf(Color(0xFFF3F3F0), Color(0xFF0F1110), Color(0xFF1F5A47))
}

private fun calcCopy(vehicleType: VehicleType): String = when (vehicleType) {
    VehicleType.FUEL ->
        "单次油耗 = 本次加油量 ÷（本次里程 − 上次里程）× 100，单位 L/100km。\n\n" +
            "平均油耗 = Σ有效区间加油量 ÷ Σ有效区间里程 × 100，不是简单算术平均。\n\n" +
            "每公里油费 = Σ有效区间金额 ÷ Σ同批区间里程。首条记录作为起点，不计算单次油耗。"
    VehicleType.EV ->
        "单次电耗 = 本次充电量 ÷（本次里程 − 上次里程）× 100，单位 kWh/100km。\n\n" +
            "平均电耗 = Σ有效区间充电量 ÷ Σ有效区间里程 × 100，不是简单算术平均。\n\n" +
            "每公里电费 = Σ有效区间金额 ÷ Σ同批区间里程。首条记录作为起点，不计算单次电耗。"
    VehicleType.HYBRID ->
        "单次油耗 / 电耗 = 本次加油量或充电量 ÷（本次里程 − 上次里程）× 100。\n\n" +
            "平均油耗与平均电耗分别按各自有效区间加权计算。\n\n" +
            "每公里综合成本 = Σ有效区间总花费 ÷ Σ同批区间里程。首条记录作为起点，不计算单次能耗。"
}
