package com.youji.fuellog.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.MonthlyStat
import com.youji.fuellog.domain.Snapshot
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.AppUiState
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.components.CardBox
import com.youji.fuellog.ui.components.EmptyArt
import com.youji.fuellog.ui.components.EnergyTag
import com.youji.fuellog.ui.components.PrimaryButton
import com.youji.fuellog.ui.components.ScreenHeader
import com.youji.fuellog.ui.components.TrendChart
import com.youji.fuellog.ui.components.YoujiTopBar
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlin.math.max

@Composable
fun StatsScreen(
    state: AppUiState,
    onAdd: () -> Unit
) {
    val colors = YoujiTheme.colors
    val vehicleType = state.vehicleType
    val snapshot = state.snapshot
    val isEv = vehicleType == VehicleType.EV
    val isHybrid = vehicleType == VehicleType.HYBRID
    val options = when {
        isHybrid -> listOf("fuel" to "油耗", "ev" to "电耗", "cost" to "费用")
        isEv -> listOf("ev" to "电耗", "cost" to "电费")
        else -> listOf("fuel" to "油耗", "cost" to "油费")
    }
    var metric by rememberSaveable(vehicleType) { mutableStateOf(options.first().first) }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            YoujiTopBar()
            val countLabel = when (vehicleType) {
                VehicleType.FUEL -> "次加油"
                VehicleType.HYBRID -> "次补能"
                VehicleType.EV -> "次充电"
            }
            ScreenHeader(
                title = "每一程，都看得见",
                subtitle = if (snapshot.records.isNotEmpty())
                    "共 ${snapshot.summary.count} $countLabel，累计行驶 ${Format.number(snapshot.summary.totalDistance, 0, 0)} km。"
                else null,
                eyebrow = "行驶账本"
            )

            if (state.loading) {
                Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                    Text("正在读取统计数据…", color = colors.muted, fontSize = 12.5.sp)
                }
            } else if (snapshot.records.isEmpty()) {
                Spacer(Modifier.height(22.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyArt(icon = if (isEv) Icons.Rounded.Bolt else Icons.Rounded.WaterDrop)
                    Spacer(Modifier.height(14.dp))
                    Text("还没有可以统计的数据", color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "至少记录两次补能，油迹就能算出平均${if (isEv) "电耗" else "油耗"}、单次能耗与月度趋势。",
                        color = colors.muted, fontSize = 12.sp, lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton("记一笔补能", onAdd, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
                }
            } else {
                StatsContent(
                    vehicleType = vehicleType,
                    snapshot = snapshot,
                    metric = metric,
                    onMetric = { metric = it },
                    options = options
                )
            }
            Spacer(Modifier.height(26.dp))
        }
    }
}

private fun metricValue(stat: MonthlyStat, metric: String): Double? = when (metric) {
    "fuel" -> stat.fuelConsumption
    "ev" -> stat.evConsumption
    else -> stat.cost
}

private fun metricLegend(metric: String, isEv: Boolean, isHybrid: Boolean): String = when (metric) {
    "fuel" -> "当月有效行程加权油耗"
    "ev" -> "当月有效行程加权电耗"
    else -> if (isHybrid) "当月加油与充电总金额" else if (isEv) "当月充电总金额" else "当月加油总金额"
}

@Composable
private fun StatsContent(
    vehicleType: VehicleType,
    snapshot: Snapshot,
    metric: String,
    onMetric: (String) -> Unit,
    options: List<Pair<String, String>>
) {
    val colors = YoujiTheme.colors
    val s = snapshot.summary
    val isEv = vehicleType == VehicleType.EV
    val isHybrid = vehicleType == VehicleType.HYBRID
    val mainType = if (isEv) EnergyType.ELECTRIC else EnergyType.FUEL
    val mainAvg = if (isEv) s.averageEvConsumption else s.averageConsumption
    val mainLabel = if (isEv) "平均电耗" else "平均油耗"
    val best = s.bestId?.let { id -> snapshot.records.firstOrNull { it.record.id == id } }
    val worst = s.worstId?.let { id -> snapshot.records.firstOrNull { it.record.id == id } }
    val vsText = when {
        s.latestVsAverage == null -> "等待更多记录"
        Math.abs(s.latestVsAverage) < 0.05 -> "与平均持平"
        else -> "${Format.signedPercent(s.latestVsAverage)} 较平均"
    }
    val latestText = if (s.latestConsumption != null) {
        "最近 ${Format.decimal(s.latestConsumption)} ${s.latestEnergyType.consumptionUnit}"
    } else "等待更多记录"
    val scoreFootLeft = if (isHybrid) {
        "平均电耗 " + if (s.averageEvConsumption != null) "${Format.decimal(s.averageEvConsumption)} ${EnergyType.ELECTRIC.consumptionUnit}"
        else "--"
    } else if (isEv) {
        "最近一次 ${s.latestConsumption?.let { Format.decimal(it) } ?: "--"}"
    } else {
        "最近一箱 ${s.latestFuelConsumption?.let { Format.decimal(it) } ?: "--"}"
    }
    val scoreFootRight = if (isHybrid) latestText else vsText

    if (s.segmentCount == 0) {
        Spacer(Modifier.height(14.dp))
        Surface(shape = RoundedCornerShape(14.dp), color = colors.accentSoft) {
            Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.Top) {
                Icon(if (isEv) Icons.Rounded.Bolt else Icons.Rounded.WaterDrop, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    "还差一次补能。现有 1 条起点记录，再记一次补能就能算出第一段${if (isEv) "电耗" else "油耗"}和平均值。",
                    color = colors.accentInk, fontSize = 11.5.sp, lineHeight = 18.sp
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 18) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(mainLabel, color = colors.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Surface(shape = RoundedCornerShape(6.dp), color = colors.surface2) {
                    Text("${s.segmentCount} 段有效行程", color = colors.muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    mainAvg?.let { Format.decimal(it) } ?: "--",
                    color = colors.ink,
                    fontSize = 54.sp,
                    lineHeight = 54.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-2.4).sp
                )
                Spacer(Modifier.width(9.dp))
                Text(mainType.consumptionUnit, color = colors.ink2, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 7.dp))
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = colors.line, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
            Spacer(Modifier.height(11.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(scoreFootLeft, color = colors.muted, fontSize = 10.5.sp)
                Text(scoreFootRight, color = colors.accentInk, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KpiCard(
            label = if (isEv) "每公里电费" else if (isHybrid) "每公里综合成本" else "每公里油费",
            value = s.averageCostPerKm?.let { Format.money(it) } ?: "--",
            note = "按有效区间估算",
            modifier = Modifier.weight(1f)
        )
        KpiCard(
            label = if (isEv) "最省一次" else "最省一箱",
            value = best?.consumption?.let { Format.decimal(it) } ?: "--",
            note = best?.let { Format.dateParts(it.record.fueledAt).let { d -> "${d.month}${d.day.removePrefix("0")}日 · ${d.weekday}" } } ?: "等待更多数据",
            modifier = Modifier.weight(1f)
        )
        KpiCard(
            label = if (isEv) "最费一次" else "最费一箱",
            value = worst?.consumption?.let { Format.decimal(it) } ?: "--",
            note = worst?.let { Format.dateParts(it.record.fueledAt).let { d -> "${d.month}${d.day.removePrefix("0")}日 · ${d.weekday}" } } ?: "等待更多数据",
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(14.dp))
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 14) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("月度走势", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text("按补能时间归集 · 最近 ${snapshot.monthly.size.coerceAtMost(5)} 个月", color = colors.muted, fontSize = 10.sp)
                }
                Surface(shape = RoundedCornerShape(9.dp), color = colors.surface2) {
                    Row(Modifier.padding(3.dp)) {
                        options.forEach { (key, label) ->
                            val active = key == metric
                            Surface(
                                onClick = { onMetric(key) },
                                shape = RoundedCornerShape(7.dp),
                                color = if (active) colors.btnBg else colors.surface2
                            ) {
                                Text(
                                    label,
                                    color = if (active) colors.btnInk else colors.muted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            TrendChart(
                monthly = snapshot.monthly.takeLast(5),
                metric = metric
            )
            Surface(color = colors.line, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(colors.accent, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(5.dp))
                    Text(metricLegend(metric, isEv, isHybrid), color = colors.muted, fontSize = 9.5.sp)
                }
                val summaryText = if (metric == "cost") {
                    "合计 ${Format.money(snapshot.monthly.takeLast(5).sumOf { it.cost })}"
                } else {
                    val last = snapshot.monthly.takeLast(5).lastOrNull()
                    val value = last?.let { metricValue(it, metric) }
                    if (value != null) "最新 ${Format.decimal(value)} ${if (metric == "fuel") "L/100km" else "kWh/100km"}" else "暂无"
                }
                Text(summaryText, color = colors.muted, fontSize = 9.5.sp)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    CardBox(modifier = Modifier.fillMaxWidth(), padding = 15) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isEv) "常去的充电站" else if (isHybrid) "常用补能站" else "常去的油站",
                    color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                )
                Text("${snapshot.stations.size} 个站点", color = colors.muted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(4.dp))
            val maxCount = snapshot.stations.maxOfOrNull { it.count } ?: 1
            snapshot.stations.take(3).forEachIndexed { index, station ->
                if (index > 0) Surface(color = colors.line, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
                Column(Modifier.padding(vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            String.format(java.util.Locale.US, "%02d", index + 1),
                            color = if (index == 0) colors.accent else colors.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(24.dp)
                        )
                        if (isHybrid) {
                            EnergyTag(station.energyType)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            station.station,
                            color = colors.ink,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${station.count} 次", color = colors.muted, fontSize = 10.5.sp)
                    }
                    Box(
                        Modifier.padding(start = if (isHybrid) 36.dp else 29.dp, top = 9.dp, bottom = 7.dp)
                            .fillMaxWidth().height(4.dp).background(colors.surface2, RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            Modifier.fillMaxWidth((max(16, station.count * 100 / maxCount) / 100f).coerceIn(0.16f, 1f))
                                .height(4.dp).background(colors.accent.copy(alpha = 0.75f), RoundedCornerShape(2.dp))
                        )
                    }
                    Row(
                        modifier = Modifier.padding(start = if (isHybrid) 36.dp else 29.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "均价 " + if (station.avgPrice != null) "${Format.price(station.avgPrice)}/${station.energyType.unit}" else "—",
                            color = colors.muted, fontSize = 10.sp
                        )
                        Text("累计 ${Format.money(station.cost)}", color = colors.muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Surface(shape = RoundedCornerShape(16.dp), color = colors.surface2) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(34.dp).background(colors.surface, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Info, null, tint = colors.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("统计口径", color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(
                    when (vehicleType) {
                        VehicleType.FUEL -> "单次油耗 = 本次加油量 ÷ 与上次的里程差 × 100；平均油耗按有效区间加权计算。首条记录作为起点。"
                        VehicleType.EV -> "单次电耗 = 本次充电量 ÷ 与上次的里程差 × 100；平均电耗按有效区间加权计算。首条记录作为起点。"
                        VehicleType.HYBRID -> "油耗与电耗分别按对应补能记录和相邻里程差估算；综合成本按所有有效区间的花费与里程计算。"
                    },
                    color = colors.muted, fontSize = 10.5.sp, lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, note: String, modifier: Modifier = Modifier) {
    val colors = YoujiTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Text(label, color = colors.muted, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.height(5.dp))
            Text(value, color = colors.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(note, color = colors.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
