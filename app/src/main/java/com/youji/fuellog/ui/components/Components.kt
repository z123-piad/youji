package com.youji.fuellog.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.RecordMetrics
import com.youji.fuellog.domain.VehicleType
import com.youji.fuellog.ui.Format
import com.youji.fuellog.ui.theme.YoujiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun vehicleIcon(type: VehicleType): ImageVector = when (type) {
    VehicleType.FUEL -> Icons.Rounded.LocalGasStation
    VehicleType.HYBRID -> Icons.Rounded.Eco
    VehicleType.EV -> Icons.Rounded.Bolt
}

fun energyIcon(type: EnergyType): ImageVector = when (type) {
    EnergyType.FUEL -> Icons.Rounded.LocalGasStation
    EnergyType.ELECTRIC -> Icons.Rounded.Bolt
}

@Composable
fun YoujiTopBar(
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(colors.ink),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.WaterDrop, null, tint = colors.bg, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text("油迹", color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun YoujiBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onAdd: () -> Unit
) {
    val colors = YoujiTheme.colors
    Surface(color = colors.surface, shadowElevation = 10.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(66.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem("home", "概览", Icons.Rounded.Home, currentRoute, onNavigate, Modifier.weight(1f))
            BottomItem("records", "记录", Icons.Rounded.ReceiptLong, currentRoute, onNavigate, Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.btnBg)
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, "记一笔补能", tint = colors.btnInk, modifier = Modifier.size(25.dp))
                }
            }
            BottomItem("stats", "统计", Icons.Rounded.BarChart, currentRoute, onNavigate, Modifier.weight(1f))
            BottomItem("profile", "我的", Icons.Rounded.Person, currentRoute, onNavigate, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BottomItem(
    route: String,
    label: String,
    icon: ImageVector,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    val active = currentRoute == route
    Column(
        modifier = modifier.height(52.dp).clip(RoundedCornerShape(12.dp)).clickable { onNavigate(route) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon, label,
            tint = if (active) colors.accent else colors.muted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (active) colors.ink else colors.muted,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val colors = YoujiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(eyebrow, color = colors.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                title,
                color = colors.ink,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            )
            if (subtitle != null) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = colors.muted, fontSize = 12.5.sp, lineHeight = 19.sp)
            }
        }
        trailing()
    }
}

@Composable
fun SectionTitle(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(actionLabel, color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Rounded.ChevronRight, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    content: @Composable () -> Unit
) {
    val colors = YoujiTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line),
        shadowElevation = 0.dp
    ) {
        Box(Modifier.padding(padding.dp)) { content() }
    }
}

@Composable
fun EnergyTag(type: EnergyType, modifier: Modifier = Modifier) {
    val colors = YoujiTheme.colors
    val electric = type == EnergyType.ELECTRIC
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(5.dp),
        color = if (electric) colors.accentSoft else colors.surface2
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                energyIcon(type), null,
                tint = if (electric) colors.accentInk else colors.ink2,
                modifier = Modifier.size(10.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                type.shortLabel,
                color = if (electric) colors.accentInk else colors.ink2,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (enabled) colors.btnBg else colors.btnBg.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, tint = colors.btnInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = colors.btnInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    danger: Boolean = false
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(13.dp),
        color = if (danger) colors.claySoft else colors.surface,
        border = if (danger) null else BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, tint = if (danger) colors.clay else colors.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = if (danger) colors.clay else colors.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun IconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val colors = YoujiTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = tint ?: colors.ink, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = true,
    dismissLabel: String = "取消"
) {
    val colors = YoujiTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.ink,
        textContentColor = colors.muted,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = { Text(text, fontSize = 12.5.sp, lineHeight = 20.sp) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (danger) colors.clay else colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = colors.muted)
            }
        }
    )
}

@Composable
fun rememberInvoiceBitmap(
    invoiceId: String?,
    loadBytes: (String?) -> ByteArray?
): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = invoiceId) {
        value = if (invoiceId == null) null else withContext(Dispatchers.IO) {
            loadBytes(invoiceId)?.let { bytes ->
                runCatching {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}

@Composable
fun InvoiceThumb(
    invoiceId: String?,
    loadBytes: (String?) -> ByteArray?,
    modifier: Modifier = Modifier
) {
    val colors = YoujiTheme.colors
    val bitmap = rememberInvoiceBitmap(invoiceId, loadBytes)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "发票缩略图",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, colors.line, RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = modifier.clip(RoundedCornerShape(10.dp)).background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Receipt, null, tint = colors.muted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun RecordRow(
    metrics: RecordMetrics,
    showEnergyTag: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null
) {
    val colors = YoujiTheme.colors
    val record = metrics.record
    val parts = Format.dateParts(record.fueledAt)
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(38.dp)) {
            Text(parts.day, color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(parts.month, color = colors.muted, fontSize = 10.sp)
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showEnergyTag) {
                    EnergyTag(record.energyType)
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    record.station,
                    color = colors.ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (record.invoice != null) {
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Rounded.Receipt, "已保存发票", tint = colors.muted, modifier = Modifier.size(12.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${Format.recordAmountText(record)} · ${Format.number(record.odometer, 0, 1)} km" +
                    if (record.note.isNotBlank()) " · ${record.note}" else "",
                color = colors.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (metrics.consumption != null) {
                        "${Format.decimal(metrics.consumption)} ${record.energyType.consumptionUnit}"
                    } else "起点记录",
                    color = if (metrics.consumption != null) colors.accentInk else colors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                if (metrics.distance != null) {
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "+${Format.number(metrics.distance, 0, 0)} km",
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
                if (record.energyType == EnergyType.ELECTRIC) {
                    Spacer(Modifier.width(9.dp))
                    Text(
                        (record.chargeMode ?: com.youji.fuellog.domain.ChargeMode.FAST).label,
                        color = colors.muted,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Text(
            Format.money(record.totalAmount),
            color = colors.ink,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
        if (onMore != null) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onMore),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MoreHoriz, "更多操作", tint = colors.muted, modifier = Modifier.size(19.dp))
            }
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

@Composable
fun RowDivider() {
    val colors = YoujiTheme.colors
    HorizontalDivider(thickness = 1.dp, color = colors.line)
}

@Composable
fun EmptyArt(icon: ImageVector) {
    val colors = YoujiTheme.colors
    Box(Modifier.size(140.dp, 118.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(88.dp, 96.dp)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
        )
        Box(
            Modifier
                .size(92.dp, 102.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
        ) {
            Column(Modifier.padding(16.dp)) {
                Box(Modifier.width(34.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.line))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.width(58.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.line))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.width(46.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.line))
                Spacer(Modifier.height(14.dp))
                Box(Modifier.width(52.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.accent.copy(alpha = 0.75f)))
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 4.dp).size(38.dp),
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = colors.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
