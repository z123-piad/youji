package com.youji.fuellog.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.youji.fuellog.data.ImageCompressor
import com.youji.fuellog.data.ImageMutation
import com.youji.fuellog.data.LocateOutcome
import com.youji.fuellog.data.MapProvider
import com.youji.fuellog.data.PoiSuggestion
import com.youji.fuellog.data.configured
import com.youji.fuellog.domain.ChargeMode
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.FormField
import com.youji.fuellog.domain.FuelRecord
import com.youji.fuellog.domain.RecordFormValues
import com.youji.fuellog.domain.Validator
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.AppViewModel
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.IconActionButton
import com.youji.fuellog.ui.components.OutlineButton
import com.youji.fuellog.ui.components.PrimaryButton
import com.youji.fuellog.ui.components.rememberInvoiceBitmap
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun FormScreen(
    recordId: String?,
    pendingInvoiceId: String?,
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onSaved: (String, Boolean) -> Unit
) {
    val colors = YoujiTheme.colors
    val existing = remember(recordId, state.snapshot.records) {
        recordId?.let { id -> state.snapshot.records.firstOrNull { it.record.id == id }?.record }
    }
    when {
        recordId != null && state.loading -> {
            Box(Modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
                Text("正在读取记录…", color = colors.muted, fontSize = 12.5.sp)
            }
        }
        recordId != null && existing == null -> {
            Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconActionButton(Icons.Rounded.ArrowBack, "返回", onBack)
                    Spacer(Modifier.width(10.dp))
                    Text("记录不存在", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(30.dp))
                Text("这条记录可能已被删除，返回列表重新选择。", color = colors.muted, fontSize = 13.sp)
            }
        }
        else -> {
            FormContent(
                recordId = recordId,
                pendingInvoiceId = pendingInvoiceId,
                existing = existing,
                state = state,
                viewModel = viewModel,
                onBack = onBack,
                onOpenProfile = onOpenProfile,
                onSaved = onSaved
            )
        }
    }
}

private fun parseNum(raw: String): Double? = raw.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
private fun roundTo(value: Double, digits: Int): Double {
    val factor = Math.pow(10.0, digits.toDouble())
    return (value * factor).roundToLong() / factor
}

@Composable
private fun FormContent(
    recordId: String?,
    pendingInvoiceId: String?,
    existing: FuelRecord?,
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onSaved: (String, Boolean) -> Unit
) {
    val colors = YoujiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vehicleType = state.vehicleType
    val isHybrid = vehicleType == VehicleType.HYBRID
    val editing = recordId != null
    val vehicleRecords = state.snapshot.records.map { it.record }

    var energyType by remember(recordId) {
        mutableStateOf(
            when {
                vehicleType == VehicleType.EV -> EnergyType.ELECTRIC
                isHybrid && existing != null -> existing.energyType
                else -> EnergyType.FUEL
            }
        )
    }
    var fueledAt by remember(recordId) { mutableStateOf(existing?.fueledAt ?: System.currentTimeMillis()) }
    var station by remember(recordId) { mutableStateOf(existing?.station ?: "") }
    var odometer by remember(recordId) { mutableStateOf(existing?.odometer?.let { Format.number(it, 0, 1).replace(",", "") } ?: "") }
    var energyAmount by remember(recordId) { mutableStateOf(existing?.energyAmount?.let { Format.number(it, 0, 2).replace(",", "") } ?: "") }
    var unitPrice by remember(recordId) { mutableStateOf(existing?.unitPrice?.toString() ?: "") }
    var totalAmount by remember(recordId) { mutableStateOf(existing?.totalAmount?.let { Format.number(it, 0, 2).replace(",", "") } ?: "") }
    var note by remember(recordId) { mutableStateOf(existing?.note ?: "") }
    var chargeMode by remember(recordId) { mutableStateOf(existing?.chargeMode ?: ChargeMode.FAST) }
    var priceAuto by remember(recordId) { mutableStateOf(false) }
    var amountAuto by remember(recordId) { mutableStateOf(false) }
    var errors by remember(recordId) { mutableStateOf<Map<FormField, String>>(emptyMap()) }
    var saving by remember { mutableStateOf(false) }

    var removedImage by remember(recordId) { mutableStateOf(false) }
    var newImageBytes by remember(recordId, pendingInvoiceId) {
        mutableStateOf(
            pendingInvoiceId?.let { id -> viewModel.pendingBytes(id) }
        )
    }
    var newImageName by remember(recordId, pendingInvoiceId) {
        mutableStateOf(
            pendingInvoiceId?.let { Format.dateParts(System.currentTimeMillis()).let { d -> "待补发票 ${d.month}${d.day}.jpg" } }
        )
    }
    var newImageBitmap by remember(recordId, pendingInvoiceId) {
        mutableStateOf(
            newImageBytes?.let { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
        )
    }
    var uploading by remember { mutableStateOf(false) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    // 定位推荐：基于用户在「我的」中配置的地图服务 Token
    var locating by remember { mutableStateOf(false) }
    var locationHint by remember { mutableStateOf<String?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var poiSuggestions by remember { mutableStateOf<List<PoiSuggestion>>(emptyList()) }

    fun clearError(field: FormField) {
        if (errors.containsKey(field)) errors = errors - field
    }

    suspend fun runLocate() {
        val outcome = viewModel.locate(energyType)
        locating = false
        when (outcome) {
            LocateOutcome.NotConfigured -> {
                locationError = null
                locationHint = null
                poiSuggestions = emptyList()
                Toast.makeText(context, "先在「我的 → 定位与地图服务」中配置高德或天地图 Token", Toast.LENGTH_LONG).show()
                onOpenProfile()
            }
            is LocateOutcome.Failed -> {
                locationHint = null
                poiSuggestions = emptyList()
                locationError = outcome.message
            }
            is LocateOutcome.Success -> {
                locationError = null
                locationHint = outcome.address
                poiSuggestions = outcome.pois
                if (station.isBlank() && outcome.pois.isNotEmpty()) {
                    station = outcome.pois.first().name
                    clearError(FormField.STATION)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            locating = true
            scope.launch { runLocate() }
        } else {
            locationError = "未授予定位权限，可在系统设置中开启"
        }
    }

    fun launchLocate() {
        if (locating) return
        locationError = null
        if (viewModel.locationService.hasPermission()) {
            locating = true
            scope.launch { runLocate() }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val scrollState = rememberScrollState()
    val existingBitmap = rememberInvoiceBitmap(existing?.invoice?.id, viewModel::invoiceBytes)
    val previewBitmap: ImageBitmap? = newImageBitmap ?: if (!removedImage) existingBitmap else null
    val electric = energyType == EnergyType.ELECTRIC
    val energyLabel = if (electric) "充电" else "加油"
    val energyUnit = if (electric) "kWh" else "L"

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun handleUri(uri: Uri) {
        uploading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val prepared = ImageCompressor.prepare(context, uri)
                    val name = ImageCompressor.displayName(context, uri)
                    prepared to name
                }
            }
            uploading = false
            result.onSuccess { (prepared, name) ->
                newImageBytes = prepared.bytes
                newImageName = name
                newImageBitmap = runCatching {
                    BitmapFactory.decodeByteArray(prepared.bytes, 0, prepared.bytes.size)?.asImageBitmap()
                }.getOrNull()
                removedImage = false
                toast("发票已关联，保存后写入记录")
            }.onFailure { error ->
                toast(error.message ?: "图片处理失败，请重试")
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) handleUri(uri) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) cameraUri?.let { handleUri(it) } }

    fun launchCamera() {
        runCatching {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "invoice_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure { toast("无法调起相机，请检查设备相机") }
    }

    fun launchGallery() {
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun showTimePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = fueledAt }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = fueledAt
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                fueledAt = updated.timeInMillis
                clearError(FormField.TIME)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            true
        ).show()
    }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = fueledAt }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = fueledAt
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                fueledAt = updated.timeInMillis
                clearError(FormField.TIME)
                showTimePicker()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun switchEnergyType(next: EnergyType) {
        if (next == energyType) return
        energyType = next
        energyAmount = ""
        unitPrice = ""
        totalAmount = ""
        station = ""
        priceAuto = false
        amountAuto = false
        chargeMode = ChargeMode.FAST
        errors = emptyMap()
        poiSuggestions = emptyList()
        locationHint = null
        locationError = null
    }

    fun onEnergyAmountChange(value: String) {
        energyAmount = value
        clearError(FormField.ENERGY)
        val amount = parseNum(value)
        if (amount == null || amount <= 0.0) return
        // 总金额 = 加油量 × 单价；单价未填而已有总金额时，反算单价
        val price = parseNum(unitPrice)
        if (price != null && price > 0.0) {
            totalAmount = String.format(Locale.US, "%.2f", roundTo(amount * price, 2))
            amountAuto = true
            clearError(FormField.TOTAL_AMOUNT)
        } else {
            val total = parseNum(totalAmount)
            if (total != null && total > 0.0) {
                unitPrice = trimDecimal(roundTo(total / amount, 3), 3)
                priceAuto = true
                clearError(FormField.UNIT_PRICE)
            }
        }
    }

    fun onPriceChange(value: String) {
        unitPrice = value
        priceAuto = false
        clearError(FormField.UNIT_PRICE)
        // 改单价 → 总金额 = 加油量 × 单价（不考虑优惠）
        val price = parseNum(value)
        val amount = parseNum(energyAmount)
        if (amount != null && amount > 0.0 && price != null && price > 0.0) {
            totalAmount = String.format(Locale.US, "%.2f", roundTo(amount * price, 2))
            amountAuto = true
            clearError(FormField.TOTAL_AMOUNT)
        }
    }

    fun onTotalAmountChange(value: String) {
        totalAmount = value
        amountAuto = false
        clearError(FormField.TOTAL_AMOUNT)
        // 手改总金额 → 单价 = 总金额 ÷ 加油量
        val total = parseNum(value)
        val amount = parseNum(energyAmount)
        if (amount != null && amount > 0.0 && total != null && total > 0.0) {
            unitPrice = trimDecimal(roundTo(total / amount, 3), 3)
            priceAuto = true
            clearError(FormField.UNIT_PRICE)
        }
    }

    val calcInfo = remember(fueledAt, odometer, energyAmount, energyType, vehicleRecords, recordId) {
        runCalcHint(fueledAt, parseNum(odometer), parseNum(energyAmount), energyType, vehicleRecords, recordId)
    }

    val saveTotal = parseNum(totalAmount)?.takeIf { it > 0.0 }
    val timeText = Format.dateParts(fueledAt).let { "${it.fullYear}" }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().imePadding()
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(scrollState).padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconActionButton(Icons.Rounded.ArrowBack, "返回", onBack)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (editing) "编辑记录" else "记一笔", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("补能记录", color = colors.muted, fontSize = 10.sp)
                }
                Spacer(Modifier.width(50.dp))
            }

            Spacer(Modifier.height(14.dp))
            Text(if (editing) "调整这条记录" else "新的补能记录", color = colors.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(if (editing) "编辑补能" else "记一笔补能", color = colors.ink, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            Spacer(Modifier.height(6.dp))
            Text(
                if (editing) "修改后会重新计算相邻区间的能耗。" else "记下里程与能量，下一次补能就能算出真实能耗。",
                color = colors.muted, fontSize = 12.5.sp
            )

            // 补能信息
            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("这次$energyLabel", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("带 * 为必填", color = colors.muted, fontSize = 10.sp)
                    }
                    if (isHybrid) {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SegmentButton("加油", Icons.Rounded.LocalGasStation, energyType == EnergyType.FUEL, Modifier.weight(1f)) {
                                switchEnergyType(EnergyType.FUEL)
                            }
                            SegmentButton("充电", Icons.Rounded.Bolt, energyType == EnergyType.ELECTRIC, Modifier.weight(1f)) {
                                switchEnergyType(EnergyType.ELECTRIC)
                            }
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    FieldLabel("${energyLabel}时间 *")
                    Surface(
                        onClick = { showDatePicker() },
                        shape = RoundedCornerShape(11.dp),
                        color = colors.surface2,
                        border = if (errors[FormField.TIME] != null) BorderStroke(1.dp, colors.clay) else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.DateRange, null, tint = colors.muted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(timeText, color = colors.ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text("修改", color = colors.accent, fontSize = 11.sp)
                        }
                    }
                    errors[FormField.TIME]?.let { ErrorText(it) }

                    Spacer(Modifier.height(13.dp))
                    FieldLabel(if (electric) "充电站 *" else "加油站 *")
                    FormTextField(
                        value = station,
                        onValueChange = { station = it.take(30); clearError(FormField.STATION) },
                        placeholder = if (electric) "例如：特来电 · 滨江充电站" else "例如：中国石化 · 滨江路站",
                        error = errors[FormField.STATION],
                        leadingIcon = Icons.Rounded.LocationOn,
                        keyboardType = KeyboardType.Text
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surface2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    null,
                                    tint = if (locating) colors.accent else colors.muted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    when {
                                        locating -> "正在获取当前位置并查询附近站点…"
                                        locationError != null -> locationError!!
                                        locationHint != null -> locationHint!!
                                        state.mapConfig.configured() ->
                                            "获取当前位置，自动推荐附近${if (electric) "充电站" else "加油站"}"
                                        else -> "在「我的 · 定位与地图服务」中配置高德或天地图 Token 后可定位推荐"
                                    },
                                    color = if (locationError != null) colors.clay else if (locationHint != null) colors.accentInk else colors.muted,
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = { launchLocate() },
                                    enabled = !locating,
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (locating) colors.surface else colors.accentSoft
                                ) {
                                    Text(
                                        if (locating) "定位中" else "定位",
                                        color = if (locating) colors.muted else colors.accentInk,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (poiSuggestions.isNotEmpty()) {
                                Spacer(Modifier.height(7.dp))
                                poiSuggestions.take(4).chunked(2).forEach { rowItems ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { poi ->
                                            SuggestChip(poi.displayName, Modifier.weight(1f)) {
                                                station = poi.name
                                                clearError(FormField.STATION)
                                            }
                                        }
                                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 里程与能量
            Spacer(Modifier.height(12.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (electric) Icons.Rounded.Bolt else Icons.Rounded.Check, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (electric) "里程与电量" else "里程与油量", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        val prev = vehicleRecords.filter { it.id != recordId && it.fueledAt < fueledAt }.maxByOrNull { it.fueledAt }
                        val next = vehicleRecords.filter { it.id != recordId && it.fueledAt > fueledAt }.minByOrNull { it.fueledAt }
                        Text(
                            when {
                                prev != null && next != null -> "${Format.number(prev.odometer, 0, 1)} – ${Format.number(next.odometer, 0, 1)} km"
                                prev != null -> "上次 ${Format.number(prev.odometer, 0, 1)} km"
                                next != null -> "下次 ${Format.number(next.odometer, 0, 1)} km"
                                else -> "首次记录 · 起点"
                            },
                            color = colors.muted, fontSize = 10.sp
                        )
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("里程表读数 *")
                            FormTextField(
                                value = odometer,
                                onValueChange = { odometer = it; clearError(FormField.ODOMETER) },
                                placeholder = "29455.0",
                                suffix = "km",
                                error = errors[FormField.ODOMETER],
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("${if (electric) "充电量" else "加油量"} *")
                            FormTextField(
                                value = energyAmount,
                                onValueChange = { onEnergyAmountChange(it) },
                                placeholder = if (electric) "42.50" else "35.50",
                                suffix = energyUnit,
                                error = errors[FormField.ENERGY],
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }

                    if (electric) {
                        Spacer(Modifier.height(13.dp))
                        FieldLabel("充电方式")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChargeMode.entries.forEach { mode ->
                                val selected = mode == chargeMode
                                Surface(
                                    onClick = { chargeMode = mode },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) colors.accentSoft else colors.surface,
                                    border = BorderStroke(1.dp, if (selected) colors.accent else colors.line)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(mode.label, color = if (selected) colors.accentInk else colors.muted, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when (calcInfo.second) {
                            1 -> colors.claySoft
                            2 -> colors.accentSoft
                            else -> colors.surface2
                        }
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, null, tint = if (calcInfo.second == 1) colors.clay else colors.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                calcInfo.first,
                                color = if (calcInfo.second == 1) colors.clay else if (calcInfo.second == 2) colors.accentInk else colors.muted,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            // 费用
            Spacer(Modifier.height(12.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wallet, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("费用", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("金额 = ${if (electric) "充电量" else "加油量"} × 单价，手改金额自动反算单价", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel(if (electric) "电价" else "单价", auto = priceAuto)
                            FormTextField(
                                value = unitPrice,
                                onValueChange = { onPriceChange(it) },
                                placeholder = if (electric) "1.25" else "7.80",
                                prefix = "¥",
                                suffix = if (electric) "/kWh" else "/L",
                                error = errors[FormField.UNIT_PRICE],
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("总金额", auto = amountAuto)
                            FormTextField(
                                value = totalAmount,
                                onValueChange = { onTotalAmountChange(it) },
                                placeholder = if (electric) "53.13" else "276.90",
                                prefix = "¥",
                                error = errors[FormField.TOTAL_AMOUNT],
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                }
            }

            // 备注
            Spacer(Modifier.height(12.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("备注", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("${note.length}/200", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 200) { note = it; clearError(FormField.NOTE) } },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("路况、油品、充电体验或当时的心情…", color = colors.muted.copy(alpha = 0.65f), fontSize = 12.5.sp) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(11.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, lineHeight = 20.sp),
                        colors = formFieldColors(),
                        isError = errors[FormField.NOTE] != null
                    )
                    errors[FormField.NOTE]?.let { ErrorText(it) }
                }
            }

            // 发票
            Spacer(Modifier.height(12.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Receipt, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("发票凭证", color = colors.ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("选填 · 可拍照或相册", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    if (previewBitmap != null) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "发票预览",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(92.dp, 116.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("发票图片", color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text("保存后会关联到这条记录，可随时查看。", color = colors.muted, fontSize = 11.sp, lineHeight = 17.sp)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallAction("重拍", Icons.Rounded.CameraAlt) { launchCamera() }
                                    SmallAction("换图", Icons.Rounded.PhotoLibrary) { launchGallery() }
                                    SmallAction("移除", Icons.Rounded.Delete, danger = true) {
                                        removedImage = true
                                        newImageBytes = null
                                        newImageBitmap = null
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface2).padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                                    Icon(if (electric) Icons.Rounded.Bolt else Icons.Rounded.Receipt, null, tint = colors.accent, modifier = Modifier.size(21.dp))
                                }
                                Spacer(Modifier.width(11.dp))
                                Column {
                                    Text("添加${energyLabel}发票", color = colors.ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(2.dp))
                                    Text("支持 JPG / PNG / HEIC，最大 12 MB", color = colors.muted, fontSize = 10.5.sp)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlineButton(
                                    text = if (uploading) "处理中…" else "拍照",
                                    onClick = { launchCamera() },
                                    enabled = !uploading,
                                    icon = Icons.Rounded.CameraAlt,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlineButton(
                                    text = "从相册选择",
                                    onClick = { launchGallery() },
                                    enabled = !uploading,
                                    icon = Icons.Rounded.PhotoLibrary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        Surface(color = colors.bg) {
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.padding(end = 14.dp)) {
                    Text("本次合计", color = colors.muted, fontSize = 10.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (saveTotal != null) Format.money(saveTotal) else "—",
                        color = colors.ink,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                PrimaryButton(
                    text = if (saving) "保存中…" else if (editing) "保存修改" else "保存记录",
                    onClick = {
                        if (saving) return@PrimaryButton
                        val values = RecordFormValues(
                            fueledAt = fueledAt,
                            station = station,
                            odometer = odometer,
                            energyAmount = energyAmount,
                            unitPrice = unitPrice,
                            totalAmount = totalAmount,
                            note = note,
                            energyType = energyType,
                            chargeMode = chargeMode
                        )
                        val validation = Validator.validate(values, vehicleRecords, recordId)
                        if (validation.draft == null) {
                            errors = validation.errors
                            toast("请检查标红的字段")
                            scope.launch { scrollState.animateScrollTo(0) }
                            return@PrimaryButton
                        }
                        val mutation: ImageMutation = when {
                            newImageBytes != null -> ImageMutation.Replace(newImageBytes!!, newImageName ?: "发票.jpg")
                            removedImage -> ImageMutation.Remove
                            else -> ImageMutation.Keep
                        }
                        saving = true
                        scope.launch {
                            viewModel.saveRecord(recordId, state.activeVehicle, validation.draft, mutation)
                                .onSuccess { saved ->
                                    saving = false
                                    toast("已保存")
                                    pendingInvoiceId?.let { id -> viewModel.deletePendingInvoice(id) }
                                    onSaved(saved.id, editing)
                                }
                                .onFailure { error ->
                                    saving = false
                                    toast(error.message ?: "保存失败，请重试")
                                }
                        }
                    },
                    enabled = !saving,
                    icon = Icons.Rounded.ArrowForward,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun runCalcHint(
    time: Long,
    odometer: Double?,
    energy: Double?,
    energyType: EnergyType,
    records: List<FuelRecord>,
    editingId: String?
): Pair<String, Int> {
    val electric = energyType == EnergyType.ELECTRIC
    if (odometer == null) return "填写里程与${if (electric) "充电量" else "油量"}，自动估算这一段${if (electric) "电耗" else "油耗"}" to 0
    Validator.neighborHint(time, odometer, records, editingId)?.let { (message, warn) ->
        if (warn) return message to 1
    }
    val sameMinute = records.any { it.id != editingId && it.fueledAt / 60_000L == time / 60_000L }
    if (sameMinute) return "这个时间已有一条记录，请调整补能时间" to 1
    val previous = records.filter { it.id != editingId && it.fueledAt < time }.maxByOrNull { it.fueledAt }
        ?: return if (energy != null && energy > 0.0) {
            "起点记录 · 再记一次补能后计算单次${if (electric) "电耗" else "油耗"}" to 2
        } else "起点记录 · 填写${if (electric) "充电量" else "油量"}后可保存" to 0
    val distance = odometer - previous.odometer
    if (distance <= 0.0) return "里程应大于上次读数 ${Format.number(previous.odometer, 0, 1)} km" to 1
    if (energy != null && energy > 0.0) {
        val consumption = energy / distance * 100.0
        return "距上次行驶 ${Format.number(distance, 0, 1)} km · 预计单次${if (electric) "电耗" else "油耗"} ${Format.decimal(consumption)} ${energyType.consumptionUnit}" to 2
    }
    return "距上次行驶 ${Format.number(distance, 0, 1)} km · 再填写${if (electric) "充电量" else "油量"}" to 0
}

private fun trimDecimal(value: Double, digits: Int): String {
    val raw = String.format(Locale.US, "%.${digits}f", value)
    return raw.trimEnd('0').trimEnd('.').ifEmpty { "0" }
}

@Composable
private fun formFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = YoujiTheme.colors.accent,
    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
    focusedContainerColor = YoujiTheme.colors.surface,
    unfocusedContainerColor = YoujiTheme.colors.inputBg(),
    cursorColor = YoujiTheme.colors.accent,
    focusedTextColor = YoujiTheme.colors.ink,
    unfocusedTextColor = YoujiTheme.colors.ink
)

@Composable
private fun com.youji.fuellog.ui.theme.YoujiColors.inputBg() = surface2

@Composable
private fun FieldLabel(text: String, auto: Boolean = false) {
    val colors = YoujiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
        Text(text, color = colors.ink2, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        if (auto) {
            Spacer(Modifier.width(4.dp))
            Surface(shape = RoundedCornerShape(4.dp), color = colors.accentSoft) {
                Text("自动", color = colors.accentInk, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text, color = YoujiTheme.colors.clay, fontSize = 10.5.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    error: String?,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    prefix: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Decimal
) {
    val colors = YoujiTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        isError = error != null,
        placeholder = { Text(placeholder, color = colors.muted.copy(alpha = 0.65f), fontSize = 12.5.sp) },
        leadingIcon = leadingIcon?.let {
            { Icon(it, null, tint = colors.muted, modifier = Modifier.size(18.dp)) }
        },
        prefix = prefix?.let { { Text(it, color = colors.muted, fontSize = 12.5.sp) } },
        suffix = suffix?.let { { Text(it, color = colors.muted, fontSize = 10.5.sp) } },
        shape = RoundedCornerShape(11.dp),
        textStyle = androidx.compose.ui.text.TextStyle(
            fontSize = if (prefix != null || suffix != null) 17.sp else 13.sp,
            fontWeight = if (prefix != null || suffix != null) FontWeight.SemiBold else FontWeight.Medium
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = formFieldColors()
    )
    error?.let { ErrorText(it) }
}

@Composable
private fun SegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) colors.accentSoft else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.line)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = if (selected) colors.accentInk else colors.muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = if (selected) colors.accentInk else colors.muted, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
private fun SuggestChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Text(
            label,
            color = colors.muted,
            fontSize = 10.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SmallAction(
    label: String,
    icon: ImageVector,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (danger) colors.claySoft else colors.surface,
        border = if (danger) null else BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (danger) colors.clay else colors.ink2, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(3.dp))
            Text(label, color = if (danger) colors.clay else colors.ink2, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}
