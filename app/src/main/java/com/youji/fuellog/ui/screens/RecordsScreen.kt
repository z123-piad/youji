package com.youji.fuellog.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.domain.RecordMetrics
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.ConfirmDialog
import com.youji.fuellog.ui.components.EmptyArt
import com.youji.fuellog.ui.components.PrimaryButton
import com.youji.fuellog.ui.components.RecordRow
import com.youji.fuellog.ui.components.RowDivider
import com.youji.fuellog.ui.components.ScreenHeader
import com.youji.fuellog.ui.components.YoujiTopBar
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(
    state: AppUiState,
    onAdd: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDelete: suspend (String) -> Unit
) {
    val colors = YoujiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot = state.snapshot
    val vehicleType = state.vehicleType
    var query by rememberSaveable { mutableStateOf("") }
    var selectedMonth by rememberSaveable { mutableStateOf("all") }
    var moreItem by androidx.compose.runtime.remember { mutableStateOf<RecordMetrics?>(null) }
    var deleteItem by androidx.compose.runtime.remember { mutableStateOf<RecordMetrics?>(null) }

    val months = snapshot.descending.groupBy { Format.monthKey(it.record.fueledAt) }.map { (key, list) ->
        key to list.size
    }
    if (selectedMonth != "all" && months.none { it.first == selectedMonth }) selectedMonth = "all"
    val keyword = query.trim().lowercase()
    val filtered = snapshot.descending.filter { item ->
        val record = item.record
        val monthOk = selectedMonth == "all" || Format.monthKey(record.fueledAt) == selectedMonth
        val queryOk = keyword.isEmpty() || record.station.lowercase().contains(keyword) || record.note.lowercase().contains(keyword)
        monthOk && queryOk
    }
    val groups = mutableListOf<Pair<String, MutableList<RecordMetrics>>>()
    filtered.forEach { item ->
        val key = Format.monthKey(item.record.fueledAt)
        if (groups.isEmpty() || groups.last().first != key) groups.add(key to mutableListOf())
        groups.last().second.add(item)
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            YoujiTopBar()
            val countLabel = when (vehicleType) {
                VehicleType.FUEL -> "次加油"
                VehicleType.HYBRID -> "次补能"
                VehicleType.EV -> "次充电"
            }
            ScreenHeader(
                title = when (vehicleType) {
                    VehicleType.FUEL -> "加油记录"
                    VehicleType.HYBRID -> "补能记录"
                    VehicleType.EV -> "充电记录"
                },
                subtitle = if (snapshot.summary.count > 0)
                    "${snapshot.summary.count} $countLabel · 累计 ${Format.money(snapshot.summary.totalCost)}"
                else "记录每一次补能，也留住每一张发票。",
                eyebrow = "每一笔都有迹可循"
            )

            if (state.loading) {
                Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                    Text("正在读取记录…", color = colors.muted, fontSize = 12.5.sp)
                }
            } else if (snapshot.records.isEmpty()) {
                Spacer(Modifier.height(18.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyArt(icon = if (vehicleType == VehicleType.EV) Icons.Rounded.Receipt else Icons.Rounded.Receipt)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        when (vehicleType) {
                            VehicleType.FUEL -> "还没有加油记录"
                            VehicleType.HYBRID -> "还没有补能记录"
                            VehicleType.EV -> "还没有充电记录"
                        },
                        color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "从最近一次加油或充电开始记起。发票可以现场拍，也能从相册里补上。",
                        color = colors.muted, fontSize = 12.sp, lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton("记一笔补能", onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
                }
            } else {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("搜索油站、充电站或备注", color = colors.muted.copy(alpha = 0.75f), fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.muted, modifier = Modifier.size(19.dp)) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            Icon(
                                Icons.Rounded.Close, "清空搜索", tint = colors.muted,
                                modifier = Modifier.size(18.dp).clickable { query = "" }
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.5.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.line,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        cursorColor = colors.accent
                    )
                )
                Spacer(Modifier.height(11.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    MonthChip("全部", snapshot.records.size, selectedMonth == "all") { selectedMonth = "all" }
                    months.forEach { (key, count) ->
                        MonthChip(Format.monthTitle(key), count, selectedMonth == key) { selectedMonth = key }
                    }
                }

                if (query.isNotBlank() || selectedMonth != "all") {
                    Spacer(Modifier.height(13.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("找到 ${filtered.size} 条记录", color = colors.muted, fontSize = 11.sp)
                        Text(
                            "清除筛选",
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable {
                                query = ""
                                selectedMonth = "all"
                            }.padding(4.dp)
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    CardBox(modifier = Modifier.fillMaxWidth(), padding = 18) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Search, null, tint = colors.muted, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("没有匹配的记录", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text("换一个油站、充电站或备注关键词，或者清除筛选再试试。", color = colors.muted, fontSize = 11.5.sp)
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                onClick = { query = ""; selectedMonth = "all" },
                                shape = RoundedCornerShape(11.dp),
                                color = colors.btnBg
                            ) {
                                Text("清除筛选条件", color = colors.btnInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                            }
                        }
                    }
                } else {
                    groups.forEach { (key, items) ->
                        Spacer(Modifier.height(22.dp))
                        val cost = items.sumOf { it.record.totalAmount ?: 0.0 }
                        val distance = items.sumOf { it.distance ?: 0.0 }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(Format.monthTitle(key), color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${items.size} 次 · ${Format.money(cost)}" + if (distance > 0) " · ${Format.number(distance, 0, 0)} km" else "",
                                color = colors.muted, fontSize = 10.5.sp
                            )
                        }
                        RowDivider()
                        items.forEachIndexed { index, item ->
                            RecordRow(
                                metrics = item,
                                showEnergyTag = vehicleType == VehicleType.HYBRID,
                                onClick = { onOpenDetail(item.record.id) },
                                onMore = { moreItem = item }
                            )
                            if (index < items.lastIndex) RowDivider()
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    moreItem?.let { item ->
        val record = item.record
        ModalBottomSheet(
            onDismissRequest = { moreItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.ink
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp)) {
                Text(record.station, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text(
                    "${Format.dateParts(record.fueledAt).fullYear} · ${Format.money(record.totalAmount)}" +
                        if (item.consumption != null) " · ${Format.decimal(item.consumption)} ${record.energyType.consumptionUnit}" else " · 起点记录",
                    color = colors.muted, fontSize = 11.5.sp
                )
                Spacer(Modifier.height(16.dp))
                SheetAction("编辑记录", Icons.Rounded.Edit) {
                    moreItem = null
                    onEdit(record.id)
                }
                SheetAction("查看详情", Icons.Rounded.Receipt) {
                    moreItem = null
                    onOpenDetail(record.id)
                }
                SheetAction("删除记录", Icons.Rounded.Delete, danger = true) {
                    moreItem = null
                    deleteItem = item
                }
            }
        }
    }

    deleteItem?.let { item ->
        ConfirmDialog(
            title = "删除这条记录？",
            text = "删除后，这条记录以及关联的发票图片会一并移除，相关能耗会重新计算，且无法恢复。",
            confirmLabel = "删除记录",
            onDismiss = { deleteItem = null },
            onConfirm = {
                val id = item.record.id
                deleteItem = null
                scope.launch {
                    onDelete(id)
                    Toast.makeText(context, "记录已删除", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun MonthChip(label: String, count: Int, active: Boolean, onClick: () -> Unit) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (active) colors.btnBg else colors.surface,
        border = if (active) null else BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.height(30.dp).padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = if (active) colors.btnInk else colors.ink2, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(5.dp))
            Text("$count", color = (if (active) colors.btnInk else colors.muted).copy(alpha = 0.65f), fontSize = 9.5.sp)
        }
    }
}

@Composable
private fun SheetAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (danger) colors.claySoft else colors.surface,
        border = if (danger) null else BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (danger) colors.clay else colors.ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = if (danger) colors.clay else colors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
