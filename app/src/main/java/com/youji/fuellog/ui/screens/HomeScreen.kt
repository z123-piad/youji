package com.youji.fuellog.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.FuelSummary
import com.youji.fuellog.domain.RecordMetrics
import com.youji.fuellog.domain.Snapshot
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.AppViewModel
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.PendingInvoice
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.ConsumptionGauge
import com.youji.fuellog.ui.components.EmptyArt
import com.youji.fuellog.ui.components.InvoiceThumb
import com.youji.fuellog.ui.components.OutlineButton
import com.youji.fuellog.ui.components.PrimaryButton
import com.youji.fuellog.ui.components.RecordRow
import com.youji.fuellog.ui.components.RowDivider
import com.youji.fuellog.ui.components.SectionTitle
import com.youji.fuellog.ui.components.YoujiTopBar
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun HomeScreen(
    state: AppUiState,
    viewModel: AppViewModel,
    onAdd: () -> Unit,
    onOpenPending: (String) -> Unit,
    onOpenRecords: () -> Unit,
    onOpenDetail: (String) -> Unit,
    loadInvoiceBytes: (String?) -> ByteArray?
) {
    val colors = YoujiTheme.colors
    val snapshot = state.snapshot
    val vehicleType = state.vehicleType
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pendingInvoices by viewModel.pendingInvoices.collectAsState()
    var showPendingSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var cameraPendingUri by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Uri?>(null) }

    // 快速拍照：拍下发票 / 里程表，先存入待补区，数据稍后补齐
    val quickCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraPendingUri
        if (success && uri != null) {
            scope.launch {
                val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { com.youji.fuellog.data.ImageCompressor.prepare(context, uri).bytes }
                }
                saved.onSuccess { bytes ->
                    viewModel.savePendingInvoice(bytes)
                    Toast.makeText(context, "已存入待补全，可稍后补齐数据", Toast.LENGTH_SHORT).show()
                }.onFailure { error ->
                    Toast.makeText(context, error.message ?: "照片处理失败，请重试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    fun launchQuickCamera() {
        runCatching {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "quick_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraPendingUri = uri
            quickCameraLauncher.launch(uri)
        }.onFailure { Toast.makeText(context, "无法调起相机，请检查设备相机", Toast.LENGTH_SHORT).show() }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            YoujiTopBar()
            when {
                state.loading -> {
                    Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) {
                        Text("正在读取记录…", color = colors.muted, fontSize = 12.5.sp)
                    }
                }
                snapshot.records.isEmpty() -> EmptyHome(vehicleType = vehicleType, onAdd = onAdd, onQuickPhoto = { launchQuickCamera() })
                else -> FullHome(
                    vehicleType = vehicleType,
                    viewModel = viewModel,
                    pendingInvoices = pendingInvoices,
                    showPendingSheet = showPendingSheet,
                    onDismissPendingSheet = { showPendingSheet = false },
                    onPhoto = { launchQuickCamera() },
                    onShowPending = { showPendingSheet = true },
                    onOpenPending = onOpenPending,
                    snapshot = snapshot,
                    onOpenRecords = onOpenRecords,
                    onOpenDetail = onOpenDetail,
                    loadInvoiceBytes = loadInvoiceBytes
                )
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

@Composable
private fun DateLine() {
    val colors = YoujiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
        Spacer(Modifier.width(6.dp))
        Text(Format.todayLabel(), color = colors.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun EmptyHome(vehicleType: VehicleType, onAdd: () -> Unit, onQuickPhoto: () -> Unit) {
    val colors = YoujiTheme.colors
    val title = when (vehicleType) {
        VehicleType.FUEL -> "把每一箱油，\n记成一条路。"
        VehicleType.HYBRID -> "把每一程，\n记成一条路。"
        VehicleType.EV -> "把每一度电，\n记成一条路。"
    }
    val subtitle = when (vehicleType) {
        VehicleType.FUEL -> "记下加油时的里程与油量。下一次加满，油迹就替你算出真实油耗。"
        VehicleType.HYBRID -> "加油、充电都能记。下一次补能，油迹就替你算出油耗与电耗。"
        VehicleType.EV -> "记下充电时的里程与电量。下一次补能，油迹就替你算出真实电耗。"
    }
    val icon = when (vehicleType) {
        VehicleType.FUEL -> Icons.Rounded.LocalGasStation
        VehicleType.HYBRID -> Icons.Rounded.Eco
        VehicleType.EV -> Icons.Rounded.Bolt
    }
    Spacer(Modifier.height(14.dp))
    DateLine()
    Spacer(Modifier.height(8.dp))
    Text(title, color = colors.ink, fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
    Spacer(Modifier.height(12.dp))
    Text(subtitle, color = colors.muted, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(end = 24.dp))
    Spacer(Modifier.height(22.dp))
    CardBox(padding = 18) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyArt(icon = icon)
            Spacer(Modifier.height(14.dp))
            Text("第一笔记录，从这里开始。", color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "不用注册，打开就能记。每次加油或充电的花费与能耗，都能随时回看。",
                color = colors.muted,
                fontSize = 12.sp,
                lineHeight = 20.sp
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = "记一笔补能",
                onClick = onAdd,
                icon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlineButton(
                text = "先拍张发票，稍后补数据",
                onClick = onQuickPhoto,
                icon = Icons.Rounded.CameraAlt,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    CardBox(padding = 16) {
        Column {
            Text("能耗怎么来", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            HowStep("01", "记下这次补能", "填好里程表读数、加油量或充电量，顺手拍下发票。")
            RowDivider()
            HowStep("02", "下一次补能", "再次补能时记录新的里程读数，区间里程自动算出。")
            RowDivider()
            HowStep("03", "看清每一程", "单次油耗、电耗与花费趋势会同步更新。")
        }
    }
    Spacer(Modifier.height(12.dp))
    Text(
        when (vehicleType) {
            VehicleType.FUEL -> "油耗按“本次加油量 ÷ 与上次的里程差 × 100”估算，适合每次加满油箱的记录方式。"
            VehicleType.HYBRID -> "油耗与电耗分别按对应补能记录和相邻里程差估算，首条记录作为起点。"
            VehicleType.EV -> "电耗按“本次充电量 ÷ 与上次的里程差 × 100”估算，适合在相近电量区间补能。"
        },
        color = colors.muted,
        fontSize = 10.5.sp,
        lineHeight = 18.sp
    )
}

@Composable
private fun HowStep(number: String, title: String, body: String) {
    val colors = YoujiTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(number, color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(28.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(body, color = colors.muted, fontSize = 11.5.sp, lineHeight = 18.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullHome(
    vehicleType: VehicleType,
    viewModel: AppViewModel,
    pendingInvoices: List<PendingInvoice>,
    showPendingSheet: Boolean,
    onDismissPendingSheet: () -> Unit,
    onPhoto: () -> Unit,
    onShowPending: () -> Unit,
    onOpenPending: (String) -> Unit,
    snapshot: Snapshot,
    onOpenRecords: () -> Unit,
    onOpenDetail: (String) -> Unit,
    loadInvoiceBytes: (String?) -> ByteArray?
) {
    val colors = YoujiTheme.colors
    val summary = snapshot.summary
    val isEv = vehicleType == VehicleType.EV
    val isHybrid = vehicleType == VehicleType.HYBRID
    val latest = snapshot.records.last()
    val latestRecord = latest.record
    val latestElectric = latestRecord.energyType == EnergyType.ELECTRIC
    val avg = if (isEv) summary.averageEvConsumption else summary.averageConsumption
    val gaugeMax = if (isEv) 25.0 else 15.0
    val heroLabel = if (isEv) "平均电耗" else "平均油耗"
    val heroUnit = if (isEv) "kWh / 100 km" else "L / 100 km"
    val segmentCount = if (isEv) summary.evSegmentCount else summary.fuelSegmentCount
    val vs = summary.latestVsAverage
    val good = vs == null || vs <= 0.0
    val animatedAvg by animateFloatAsState(
        targetValue = (avg ?: 0.0).toFloat(),
        animationSpec = tween(650),
        label = "average"
    )

    Spacer(Modifier.height(10.dp))
    DateLine()
    Spacer(Modifier.height(6.dp))
    Text("能耗概览", color = colors.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
    Spacer(Modifier.height(6.dp))
    Text(homeSubtitle(isEv, avg, vs, good), color = colors.muted, fontSize = 12.5.sp, lineHeight = 19.sp)

    Spacer(Modifier.height(14.dp))
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
        onClick = onPhoto
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CameraAlt, null, tint = colors.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("先拍一张，稍后补数据", color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "拍下发票或里程表，回到这里补齐记录",
                    color = colors.muted,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                )
            }
            Surface(
                onClick = onPhoto,
                shape = RoundedCornerShape(9.dp),
                color = colors.btnBg
            ) {
                Text(
                    "拍照",
                    color = colors.btnInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (pendingInvoices.isNotEmpty()) {
        Spacer(Modifier.height(9.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.accentSoft,
            onClick = onShowPending,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Receipt, null, tint = colors.accentInk, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    "待补全发票 ${pendingInvoices.size} 张，点击补齐",
                    color = colors.accentInk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChevronRight, null, tint = colors.accentInk, modifier = Modifier.size(15.dp))
            }
        }
    }

    Spacer(Modifier.height(18.dp))
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 18) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(heroLabel, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                HomeGaugePill(isEv, isHybrid, summary, good)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (avg == null) "--" else Format.decimal(animatedAvg.toDouble()),
                    color = colors.ink,
                    fontSize = 62.sp,
                    lineHeight = 62.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-3).sp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.padding(bottom = 6.dp)) {
                    Text(heroUnit, color = colors.ink2, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (avg == null) "等待下一次补能" else "基于 $segmentCount 段行程加权",
                        color = colors.muted,
                        fontSize = 10.5.sp
                    )
                }
            }
            ConsumptionGauge(value = avg, maxValue = gaugeMax, modifier = Modifier.padding(top = 4.dp))
            HorizontalDivider(color = colors.line)
            Spacer(Modifier.height(11.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Route, null, tint = colors.muted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("累计行驶 ${Format.number(summary.totalDistance, 0, 0)} km", color = colors.muted, fontSize = 11.sp)
                }
                Text(
                    "${summary.count} 次${if (isEv) "充电" else if (isHybrid) "补能" else "加油"}",
                    color = colors.muted,
                    fontSize = 11.sp
                )
            }
        }
    }

    Spacer(Modifier.height(20.dp))
    HomeLedger(vehicleType, summary)

    SectionTitle("最近补能", "全部记录", onOpenRecords)
    LatestTicketCard(
        latest = latest,
        vehicleType = vehicleType,
        onOpenDetail = onOpenDetail,
        loadInvoiceBytes = loadInvoiceBytes
    )

    SectionTitle("近期记录", "全部 ${summary.count} 条", onOpenRecords)
    Column {
        snapshot.descending.take(3).forEachIndexed { index, item ->
            RecordRow(
                metrics = item,
                showEnergyTag = isHybrid,
                onClick = { onOpenDetail(item.record.id) }
            )
            if (index < minOf(2, snapshot.descending.lastIndex)) RowDivider()
        }
    }

    Spacer(Modifier.height(18.dp))
    Surface(shape = RoundedCornerShape(16.dp), color = colors.surface2) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (isEv) Icons.Rounded.Bolt else Icons.Rounded.WaterDrop, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("想让${if (isEv) "电耗" else "能耗"}更准？", color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(
                    when (vehicleType) {
                        VehicleType.FUEL -> "尽量在每次加油时加满，并记录加油前的里程表读数。"
                        VehicleType.HYBRID -> "加油时尽量加满，充电时尽量补至相近电量，并记录补能前的里程表读数。"
                        VehicleType.EV -> "尽量在相近电量区间补能，并记录补能前的里程表读数。"
                    },
                    color = colors.muted,
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }

    if (showPendingSheet) {
        PendingSheet(
            items = pendingInvoices,
            viewModel = viewModel,
            onDismiss = onDismissPendingSheet,
            onOpenPending = onOpenPending
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendingSheet(
    items: List<PendingInvoice>,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onOpenPending: (String) -> Unit
) {
    val colors = YoujiTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.ink
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
            Text("待补全发票", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "先拍下的发票 / 里程表照片，点开补齐里程、油量或电量等数据，保存后成为正式记录。",
                color = colors.muted,
                fontSize = 11.5.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(14.dp))
            items.forEach { pending ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InvoiceThumb(
                        invoiceId = null,
                        loadBytes = { viewModel.pendingBytes(pending.id) },
                        modifier = Modifier.size(56.dp, 70.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            Format.dateParts(pending.capturedAt).let { "${it.month}${it.day}日 ${it.time} 拍摄" },
                            color = colors.ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("点击补齐数据", color = colors.muted, fontSize = 10.5.sp)
                    }
                    Surface(
                        onClick = { onOpenPending(pending.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = colors.accentSoft
                    ) {
                        Text(
                            "去补齐",
                            color = colors.accentInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Delete,
                        "删除这张待补照片",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.deletePendingInvoice(pending.id) }
                    )
                }
            }
        }
    }
}

private fun homeSubtitle(isEv: Boolean, avg: Double?, vs: Double?, good: Boolean): String {
    if (avg == null) return if (isEv) "再记一次充电，就能算出第一段电耗。" else "再记一次加油，就能算出第一段油耗。"
    if (vs == null) return "每次补能并记录里程，能耗会越来越准。"
    val subject = if (isEv) "最近一次充电" else "最近一次补能"
    if (Math.abs(vs) < 0.05) return "${subject}与平均能耗持平，状态稳定。"
    val delta = String.format(java.util.Locale.CHINA, "%.1f%%", Math.abs(vs))
    return if (good) "${subject}比平均低 $delta，状态不错。" else "${subject}比平均高 $delta，留意路况与胎压。"
}

@Composable
private fun HomeGaugePill(isEv: Boolean, isHybrid: Boolean, summary: FuelSummary, good: Boolean) {
    val colors = YoujiTheme.colors
    val text: String
    val pillColor: Color
    val contentColor: Color
    val icon = if (good) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp
    when {
        isHybrid && summary.averageEvConsumption != null -> {
            text = "平均电耗 ${Format.decimal(summary.averageEvConsumption)}"
            pillColor = colors.accentSoft
            contentColor = colors.accentInk
        }
        summary.latestConsumption != null && summary.latestVsAverage != null -> {
            text = (if (isEv) "最近一次 " else "最近一箱 ") + Format.decimal(summary.latestConsumption)
            pillColor = if (good) colors.accentSoft else colors.claySoft
            contentColor = if (good) colors.accentInk else colors.clay
        }
        else -> return
    }
    Surface(shape = RoundedCornerShape(6.dp), color = pillColor) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!(isHybrid && summary.averageEvConsumption != null)) {
                Icon(icon, null, tint = contentColor, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, color = contentColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun HomeLedger(vehicleType: VehicleType, summary: FuelSummary) {
    val colors = YoujiTheme.colors
    val cells = when (vehicleType) {
        VehicleType.HYBRID -> listOf(
            Triple("累计里程", Format.number(summary.totalDistance, 0, 0), "km"),
            Triple("累计油费", Format.money(summary.totalFuelCost), ""),
            Triple("累计电费", Format.money(summary.totalEvCost), "")
        )
        VehicleType.EV -> listOf(
            Triple("累计里程", Format.number(summary.totalDistance, 0, 0), "km"),
            Triple("累计电费", Format.money(summary.totalEvCost), ""),
            Triple("累计电量", Format.number(summary.totalKwh, 0, 2), "kWh")
        )
        VehicleType.FUEL -> listOf(
            Triple("累计里程", Format.number(summary.totalDistance, 0, 0), "km"),
            Triple("累计油费", Format.money(summary.totalFuelCost), ""),
            Triple("累计油量", Format.number(summary.totalVolume, 0, 2), "L")
        )
    }
    Row(Modifier.fillMaxWidth()) {
        cells.forEachIndexed { index, (label, value, unit) ->
            if (index > 0) {
                Box(Modifier.width(1.dp).height(42.dp).background(colors.line))
            }
            Column(Modifier.weight(1f).padding(start = if (index == 0) 0.dp else 14.dp)) {
                Text(label, color = colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(value, color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (unit.isNotEmpty()) {
                        Spacer(Modifier.width(2.dp))
                        Text(unit, color = colors.muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestTicketCard(
    latest: RecordMetrics,
    vehicleType: VehicleType,
    onOpenDetail: (String) -> Unit,
    loadInvoiceBytes: (String?) -> ByteArray?
) {
    val colors = YoujiTheme.colors
    val record = latest.record
    val parts = Format.dateParts(record.fueledAt)
    val electric = record.energyType == EnergyType.ELECTRIC
    val isHybrid = vehicleType == VehicleType.HYBRID

    Surface(
        onClick = { onOpenDetail(record.id) },
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (electric) "最近一次充电" else "最近一次加油", color = colors.muted, fontSize = 11.sp)
                Text("${parts.month}${parts.day}日 ${parts.time}", color = colors.muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isHybrid) {
                            com.youji.fuellog.ui.components.EnergyTag(record.energyType)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            record.station,
                            color = colors.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Format.money(record.totalAmount),
                            color = colors.ink,
                            fontSize = 30.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1).sp
                        )
                        Spacer(Modifier.width(7.dp))
                        Text("本次合计", color = colors.muted, fontSize = 10.5.sp, modifier = Modifier.padding(bottom = 2.dp))
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (latest.consumption != null)
                                "${Format.decimal(latest.consumption)} ${record.energyType.consumptionUnit}"
                            else "起点记录",
                            color = if (latest.consumption != null) colors.accentInk else colors.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (electric) {
                            Spacer(Modifier.width(8.dp))
                            Text((record.chargeMode ?: com.youji.fuellog.domain.ChargeMode.FAST).label, color = colors.muted, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                if (record.invoice != null) {
                    InvoiceThumb(
                        invoiceId = record.invoice.id,
                        loadBytes = loadInvoiceBytes,
                        modifier = Modifier.size(78.dp, 98.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier.size(78.dp, 98.dp).clip(RoundedCornerShape(10.dp)).background(colors.surface2),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Receipt, null, tint = colors.muted, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("未传发票", color = colors.muted, fontSize = 9.5.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.line)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                TicketFact(if (electric) "充电量" else "加油量", Format.recordAmountText(record), Modifier.weight(1f))
                TicketFact("行驶里程", if (latest.distance != null) "${Format.number(latest.distance, 0, 0)} km" else "—", Modifier.weight(1f))
                TicketFact("里程表读数", "${Format.number(record.odometer, 0, 1)} km", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.line)
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("第 ${latest.sequence} 次补能", color = colors.muted, fontSize = 9.5.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("查看详情", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.accent, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun TicketFact(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = YoujiTheme.colors
    Column(modifier) {
        Text(label, color = colors.muted, fontSize = 10.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
