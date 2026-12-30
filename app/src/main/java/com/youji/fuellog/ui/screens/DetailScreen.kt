package com.youji.fuellog.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.RecordMetrics
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.AppViewModel
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.ConfirmDialog
import com.youji.fuellog.ui.components.EmptyArt
import com.youji.fuellog.ui.components.IconActionButton
import com.youji.fuellog.ui.components.OutlineButton
import com.youji.fuellog.ui.components.PrimaryButton
import com.youji.fuellog.ui.components.rememberInvoiceBitmap
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    recordId: String,
    state: AppUiState,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    val colors = YoujiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val item: RecordMetrics? = state.snapshot.records.firstOrNull { it.record.id == recordId }
    var showDelete by remember { mutableStateOf(false) }
    var showInvoice by remember { mutableStateOf(false) }

    if (state.loading) {
        Box(Modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.Center) {
            Text("正在读取记录…", color = colors.muted, fontSize = 12.5.sp)
        }
        return
    }

    if (item == null) {
        Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconActionButton(Icons.Rounded.ArrowBack, "返回", onBack)
                Spacer(Modifier.width(10.dp))
                Text("记录详情", color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(40.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyArt(Icons.Rounded.Receipt)
                Spacer(Modifier.height(14.dp))
                Text("记录不存在", color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text("这条记录可能已被删除，返回列表重新选择。", color = colors.muted, fontSize = 12.sp)
                Spacer(Modifier.height(18.dp))
                PrimaryButton("返回记录列表", onBack, Modifier.fillMaxWidth())
            }
        }
        return
    }

    val record = item.record
    val parts = Format.dateParts(record.fueledAt)
    val electric = record.energyType == EnergyType.ELECTRIC
    val consumptionLabel = if (electric) "单次电耗" else "单次油耗"
    val costLabel = if (electric) "每公里电费" else "每公里油费"
    val invoiceBitmap = rememberInvoiceBitmap(record.invoice?.id, viewModel::invoiceBytes)
    val priceText = when {
        record.unitPrice != null -> Format.price(record.unitPrice) + if (electric) " /kWh" else " /L"
        item.effectivePrice != null -> "约 " + Format.price(item.effectivePrice)
        else -> "—"
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconActionButton(Icons.Rounded.ArrowBack, "返回", onBack)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("记录详情", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("补能记录", color = colors.muted, fontSize = 10.sp)
                }
                IconActionButton(Icons.Rounded.Edit, "编辑记录", onEdit)
            }

            Spacer(Modifier.height(12.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 18) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DateRange, null, tint = colors.muted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(parts.fullYear, color = colors.muted, fontSize = 11.5.sp)
                    }
                    Spacer(Modifier.height(11.dp))
                    Text(record.station, color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Format.money(record.totalAmount),
                            color = colors.ink,
                            fontSize = 42.sp,
                            lineHeight = 44.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-1.6).sp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("本次合计", color = colors.muted, fontSize = 10.5.sp, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        DetailChip(
                            text = if (item.consumption != null) "$consumptionLabel ${Format.decimal(item.consumption)} ${record.energyType.consumptionUnit}" else "起点记录",
                            icon = if (electric) Icons.Rounded.Bolt else Icons.Rounded.BarChart,
                            accent = true
                        )
                        DetailChip(
                            text = if (item.distance != null) "行驶 ${Format.number(item.distance, 0, 1)} km" else "首条记录",
                            icon = null,
                            accent = false
                        )
                        if (electric) {
                            DetailChip(
                                text = (record.chargeMode ?: com.youji.fuellog.domain.ChargeMode.FAST).label,
                                icon = null,
                                accent = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 16) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("费用与里程", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("第 ${item.sequence} 次补能", color = colors.muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    LedgerRow(if (electric) "充电量" else "加油量", Format.recordAmountText(record))
                    if (electric) LedgerRow("充电方式", (record.chargeMode ?: com.youji.fuellog.domain.ChargeMode.FAST).label)
                    LedgerRow(if (electric) "电价" else "单价", priceText)
                    LedgerRow("总金额", Format.money(record.totalAmount))
                    LedgerRow("里程表读数", "${Format.number(record.odometer, 0, 1)} km")
                    LedgerRow("上次读数", if (item.prevOdometer != null) "${Format.number(item.prevOdometer, 0, 1)} km" else "—")
                    LedgerRow("区间里程", if (item.distance != null) "${Format.number(item.distance, 0, 1)} km" else "—")
                    LedgerRow(
                        consumptionLabel,
                        if (item.consumption != null) "${Format.decimal(item.consumption)} ${record.energyType.consumptionUnit}" else "起点记录",
                        accent = true,
                        last = false
                    )
                    LedgerRow(costLabel, if (item.costPerKm != null) "${Format.money(item.costPerKm)} /km" else "—", last = true)
                }
            }

            if (record.note.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                    Column {
                        Text("备注", color = colors.muted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(5.dp))
                        Text(record.note, color = colors.ink2, fontSize = 12.5.sp, lineHeight = 21.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("发票凭证", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (record.invoice != null) {
                            Surface(shape = RoundedCornerShape(6.dp), color = colors.accentSoft) {
                                Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Check, null, tint = colors.accentInk, modifier = Modifier.size(11.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("已关联发票", color = colors.accentInk, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(11.dp))
                    if (invoiceBitmap != null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.82f).clip(RoundedCornerShape(12.dp))
                                .clickable { showInvoice = true }
                        ) {
                            Image(
                                bitmap = invoiceBitmap,
                                contentDescription = "发票原图",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().background(Color(0xFFE9E7DF))
                            )
                            Surface(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).size(34.dp),
                                shape = RoundedCornerShape(17.dp),
                                color = Color(0xB3141715)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ZoomIn, "查看大图", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        Surface(shape = RoundedCornerShape(14.dp), color = colors.surface2) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(colors.surface), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Receipt, null, tint = colors.muted, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("本次未添加发票", color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    Text("可以拍照或从相册补上一张", color = colors.muted, fontSize = 10.5.sp)
                                }
                                Text(
                                    "去添加",
                                    color = colors.accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onEdit).padding(6.dp)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlineButton(
                    text = "删除",
                    onClick = { showDelete = true },
                    icon = Icons.Rounded.Delete,
                    danger = true,
                    modifier = Modifier.weight(0.42f)
                )
                PrimaryButton(
                    text = "编辑记录",
                    onClick = onEdit,
                    icon = Icons.Rounded.Edit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "删除这条记录？",
            text = "删除后，这条记录以及关联的发票图片会一并移除，相关能耗会重新计算，且无法恢复。",
            confirmLabel = "删除记录",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                scope.launch {
                    viewModel.deleteRecord(record.id)
                    Toast.makeText(context, "记录已删除", Toast.LENGTH_SHORT).show()
                    onDeleted()
                }
            }
        )
    }

    if (showInvoice && invoiceBitmap != null) {
        Dialog(
            onDismissRequest = { showInvoice = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xF20A0E0C)).clickable { showInvoice = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = invoiceBitmap,
                    contentDescription = "发票大图",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                )
                IconActionButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "关闭发票大图",
                    onClick = { showInvoice = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, accent: Boolean) {
    val colors = YoujiTheme.colors
    Surface(shape = RoundedCornerShape(7.dp), color = if (accent) colors.accentSoft else colors.surface2) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = if (accent) colors.accentInk else colors.muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(text, color = if (accent) colors.accentInk else colors.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun LedgerRow(label: String, value: String, accent: Boolean = false, last: Boolean = false) {
    val colors = YoujiTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = colors.muted, fontSize = 12.sp)
            Text(
                value,
                color = if (accent) colors.accentInk else colors.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        if (!last) HorizontalDivider(color = colors.line)
    }
}
