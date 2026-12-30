package com.youji.fuellog.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.youji.fuellog.domain.ChargeMode
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.FuelRecordDraft
import com.youji.fuellog.domain.VehicleType
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class DemoSeed(
    val draft: FuelRecordDraft,
    val invoiceNumber: String? = null,
    val invoiceBytes: ByteArray? = null,
    val invoiceName: String? = null
)

object DemoData {
    private fun time(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun round(value: Double, digits: Int): Double {
        val factor = Math.pow(10.0, digits.toDouble())
        return (value * factor).roundToLong() / factor
    }

    fun seeds(vehicleType: VehicleType): List<DemoSeed> = when (vehicleType) {
        VehicleType.FUEL -> fuelSeeds()
        VehicleType.HYBRID -> hybridSeeds()
        VehicleType.EV -> evSeeds()
    }

    private data class FuelSpec(
        val odometer: Double,
        val amount: Double,
        val price: Double,
        val station: String,
        val note: String,
        val invoice: Boolean,
        val date: Long
    )

    private fun seed(
        vehicleType: VehicleType,
        index: Int,
        date: Long,
        station: String,
        odometer: Double,
        energyType: EnergyType,
        amount: Double,
        price: Double,
        chargeMode: ChargeMode?,
        note: String,
        hasInvoice: Boolean,
        prefix: String
    ): DemoSeed {
        val draft = FuelRecordDraft(
            fueledAt = date,
            station = station,
            odometer = odometer,
            energyType = energyType,
            energyAmount = amount,
            unitPrice = price,
            totalAmount = round(amount * price, 2),
            chargeMode = if (energyType == EnergyType.ELECTRIC) chargeMode ?: ChargeMode.FAST else null,
            note = note
        )
        if (!hasInvoice) return DemoSeed(draft)
        val number = "YJ" + (20260000 + (index + 1) * 173 + 31)
        return DemoSeed(
            draft = draft,
            invoiceNumber = number,
            invoiceBytes = drawInvoice(draft, number, prefix),
            invoiceName = "示例发票-$number.jpg"
        )
    }

    private fun fuelSeeds(): List<DemoSeed> {
        val specs = listOf(
            FuelSpec(23840.0, 42.50, 7.86, "中国石化 · 滨江路站", "首次记录，加满 95#", false, time(2026, 8, 5, 18, 20)),
            FuelSpec(24368.0, 41.71, 7.92, "中国石油 · 望江东路站", "通勤一周后加满", true, time(2026, 8, 20, 8, 10)),
            FuelSpec(24844.0, 34.99, 8.05, "中国石化 · 滨江路站", "周末近郊往返", false, time(2026, 9, 3, 19, 5)),
            FuelSpec(25456.0, 49.69, 7.88, "壳牌 · 绕城东站", "早高峰通勤较多", true, time(2026, 9, 18, 7, 50)),
            FuelSpec(26001.0, 39.13, 7.76, "中国石油 · 望江东路站", "高速返程后加满", false, time(2026, 10, 2, 18, 40)),
            FuelSpec(26489.0, 37.19, 7.68, "中国海油 · 高新大道站", "加满 95#，油价比上次低", true, time(2026, 10, 16, 9, 15)),
            FuelSpec(27085.0, 42.08, 7.82, "中国石化 · 滨江路站", "夜间加油，路况顺畅", false, time(2026, 10, 30, 20, 10)),
            FuelSpec(27537.0, 35.62, 7.95, "中国石油 · 望江东路站", "市区办事，短途较多", true, time(2026, 11, 14, 8, 5)),
            FuelSpec(28075.0, 38.95, 8.02, "壳牌 · 绕城东站", "长途前检查胎压并加满", false, time(2026, 11, 28, 18, 35)),
            FuelSpec(28581.0, 37.75, 7.84, "中国石化 · 滨江路站", "通勤两周", true, time(2026, 12, 13, 9, 25)),
            FuelSpec(29055.0, 33.09, 7.72, "中国石油 · 望江东路站", "本周油耗不错，继续保持", true, time(2026, 12, 27, 17, 50))
        )
        return specs.mapIndexed { i, s ->
            seed(VehicleType.FUEL, i, s.date, s.station, s.odometer, EnergyType.FUEL, s.amount, s.price, null, s.note, s.invoice, "油迹示例电子票据")
        }
    }

    private fun evSeeds(): List<DemoSeed> {
        data class EvSpec(
            val odometer: Double,
            val rate: Double,
            val price: Double,
            val station: String,
            val mode: ChargeMode,
            val note: String,
            val invoice: Boolean,
            val date: Long
        )
        val specs = listOf(
            EvSpec(12480.0, 58.00, 1.15, "特来电 · 滨江充电站", ChargeMode.FAST, "首次记录，补至 80%", false, time(2026, 9, 6, 19, 10)),
            EvSpec(12980.0, 14.2, 1.28, "星星充电 · 万象城站", ChargeMode.FAST, "商场快充，补至 80%", true, time(2026, 9, 21, 12, 30)),
            EvSpec(13510.0, 13.6, 1.18, "家充 · 地下车位", ChargeMode.HOME, "夜间谷电，慢充一整晚", false, time(2026, 10, 5, 23, 15)),
            EvSpec(14020.0, 15.1, 1.35, "国家电网 · 城东快充站", ChargeMode.FAST, "高速出行前快充", true, time(2026, 10, 19, 10, 20)),
            EvSpec(14560.0, 13.9, 1.22, "小桔充电 · 高新站", ChargeMode.FAST, "通勤补能", false, time(2026, 11, 2, 18, 50)),
            EvSpec(15100.0, 14.8, 1.16, "家充 · 地下车位", ChargeMode.HOME, "夜间家充，谷电", false, time(2026, 11, 16, 23, 20)),
            EvSpec(15620.0, 13.2, 1.42, "特来电 · 滨江充电站", ChargeMode.FAST, "路况顺畅，电耗较低", true, time(2026, 11, 30, 12, 10)),
            EvSpec(16180.0, 15.6, 1.25, "星星充电 · 万象城站", ChargeMode.SLOW, "周末市区，空调常开", false, time(2026, 12, 10, 16, 40)),
            EvSpec(16740.0, 13.8, 1.19, "家充 · 地下车位", ChargeMode.HOME, "日常通勤", false, time(2026, 12, 20, 23, 5)),
            EvSpec(17300.0, 14.4, 1.30, "国家电网 · 城东快充站", ChargeMode.FAST, "长途返程后补能", true, time(2026, 12, 28, 11, 15))
        )
        var previous = specs.first().odometer
        return specs.mapIndexed { i, s ->
            val distance = if (i == 0) 0.0 else s.odometer - previous
            val kwh = if (i == 0) s.rate else round(distance * s.rate / 100.0, 2)
            previous = s.odometer
            seed(VehicleType.EV, i, s.date, s.station, s.odometer, EnergyType.ELECTRIC, kwh, s.price, s.mode, s.note, s.invoice, "充电服务示例电子票据")
        }
    }

    private fun hybridSeeds(): List<DemoSeed> {
        data class HybridSpec(
            val odometer: Double,
            val energyType: EnergyType,
            val rate: Double,
            val price: Double,
            val station: String,
            val mode: ChargeMode?,
            val note: String,
            val invoice: Boolean,
            val date: Long
        )
        val specs = listOf(
            HybridSpec(31200.0, EnergyType.FUEL, 40.00, 7.82, "中国石化 · 滨江路站", null, "首次记录，加满 95#", false, time(2026, 9, 2, 18, 30)),
            HybridSpec(31780.0, EnergyType.FUEL, 6.59, 7.95, "中国石油 · 望江东路站", null, "通勤一周后加满", true, time(2026, 9, 16, 8, 15)),
            HybridSpec(32260.0, EnergyType.ELECTRIC, 17.2, 1.18, "家充 · 地下车位", ChargeMode.HOME, "夜间家充，谷电", false, time(2026, 9, 30, 23, 10)),
            HybridSpec(32840.0, EnergyType.ELECTRIC, 16.6, 1.25, "特来电 · 滨江充电站", ChargeMode.FAST, "商场快充，补至 80%", true, time(2026, 10, 14, 12, 25)),
            HybridSpec(33390.0, EnergyType.FUEL, 6.33, 8.02, "中国石化 · 滨江路站", null, "周末近郊往返", false, time(2026, 10, 28, 18, 45)),
            HybridSpec(33960.0, EnergyType.ELECTRIC, 16.7, 1.20, "家充 · 地下车位", ChargeMode.HOME, "夜间谷电", false, time(2026, 11, 11, 23, 20)),
            HybridSpec(34480.0, EnergyType.FUEL, 6.23, 7.86, "中国石油 · 望江东路站", null, "高速返程后加满", true, time(2026, 11, 25, 8, 10)),
            HybridSpec(35080.0, EnergyType.ELECTRIC, 16.9, 1.32, "星星充电 · 万象城站", ChargeMode.FAST, "周末补能", false, time(2026, 12, 7, 13, 5)),
            HybridSpec(35610.0, EnergyType.FUEL, 6.34, 7.72, "中国石化 · 滨江路站", null, "通勤两周", false, time(2026, 12, 18, 18, 40)),
            HybridSpec(36210.0, EnergyType.ELECTRIC, 16.6, 1.15, "家充 · 地下车位", ChargeMode.HOME, "本周电耗稳定", true, time(2026, 12, 28, 22, 50))
        )
        var previous = specs.first().odometer
        return specs.mapIndexed { i, s ->
            val distance = if (i == 0) 0.0 else s.odometer - previous
            val amount = if (i == 0) s.rate else round(distance * s.rate / 100.0, 2)
            previous = s.odometer
            seed(VehicleType.HYBRID, i, s.date, s.station, s.odometer, s.energyType, amount, s.price, s.mode, s.note, s.invoice, "补能示例电子票据")
        }
    }

    private fun drawInvoice(draft: FuelRecordDraft, number: String, prefix: String): ByteArray {
        val width = 720
        val height = 960
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val electric = draft.energyType == EnergyType.ELECTRIC

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawColor(Color.parseColor("#E8E6E0"))
        fill.color = Color.parseColor("#FFFEFB")
        canvas.drawRoundRect(RectF(34f, 26f, 686f, 934f), 8f, 8f, fill)

        text.color = Color.parseColor("#7A817C")
        text.textSize = 15f
        text.letterSpacing = 0.08f
        canvas.drawText("YOUJI · ENERGY RECEIPT", 78f, 86f, text)
        text.letterSpacing = 0f

        bold.color = Color.parseColor("#151816")
        bold.textSize = 32f
        canvas.drawText(prefix, 78f, 132f, bold)

        stroke.color = Color.parseColor("#1F5A47")
        stroke.strokeWidth = 2.5f
        canvas.drawCircle(612f, 96f, 25f, stroke)
        fill.color = Color.parseColor("#1F5A47")
        if (electric) {
            val bolt = android.graphics.Path().apply {
                moveTo(614f, 79f); lineTo(601f, 99f); lineTo(611f, 99f); lineTo(610f, 114f)
                lineTo(623f, 94f); lineTo(613f, 94f); close()
            }
            canvas.drawPath(bolt, fill)
        } else {
            val drop = android.graphics.Path().apply {
                moveTo(612f, 80f)
                cubicTo(606f, 88f, 601f, 92f, 601f, 98f)
                cubicTo(601f, 106f, 606f, 111f, 612f, 111f)
                cubicTo(618f, 111f, 623f, 106f, 623f, 98f)
                cubicTo(623f, 92f, 618f, 88f, 612f, 80f)
                close()
            }
            canvas.drawPath(drop, fill)
        }

        stroke.color = Color.parseColor("#151816")
        stroke.strokeWidth = 2f
        canvas.drawLine(78f, 164f, 642f, 164f, stroke)

        text.color = Color.parseColor("#7A817C")
        text.textSize = 19f
        canvas.drawText("发票号码", 78f, 204f, text)
        bold.color = Color.parseColor("#151816")
        bold.textSize = 19f
        bold.textAlign = Paint.Align.RIGHT
        canvas.drawText(number, 642f, 204f, bold)
        bold.textAlign = Paint.Align.LEFT

        val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(draft.fueledAt))
        val rows = if (electric) {
            listOf(
                "充电站点" to draft.station,
                "充电方式" to (draft.chargeMode ?: ChargeMode.FAST).label,
                "充电时间" to date,
                "充电量" to String.format(Locale.CHINA, "%.2f kWh", draft.energyAmount),
                "电价" to String.format(Locale.CHINA, "¥ %.2f / kWh", draft.unitPrice ?: 0.0),
                "里程表读数" to String.format(Locale.CHINA, "%,.1f km", draft.odometer)
            )
        } else {
            listOf(
                "加油站点" to draft.station,
                "油品" to "95# 车用汽油",
                "加油时间" to date,
                "加油量" to String.format(Locale.CHINA, "%.2f L", draft.energyAmount),
                "单价" to String.format(Locale.CHINA, "¥ %.2f / L", draft.unitPrice ?: 0.0),
                "里程表读数" to String.format(Locale.CHINA, "%,.1f km", draft.odometer)
            )
        }
        var y = 300f
        rows.forEach { (label, value) ->
            text.color = Color.parseColor("#7A817C")
            text.textSize = 20f
            canvas.drawText(label, 78f, y, text)
            bold.color = Color.parseColor("#151816")
            bold.textSize = 22f
            bold.textAlign = Paint.Align.RIGHT
            canvas.drawText(value, 642f, y, bold)
            bold.textAlign = Paint.Align.LEFT
            text.color = Color.parseColor("#ECEAE3")
            text.textSize = 14f
            canvas.drawText("────────────────────────────────────", 78f, y + 20f, text)
            y += 56f
        }

        fill.color = Color.parseColor("#F4F5F1")
        stroke.color = Color.parseColor("#E3E5E0")
        stroke.strokeWidth = 1.5f
        canvas.drawRoundRect(RectF(78f, 646f, 642f, 772f), 12f, 12f, fill)
        canvas.drawRoundRect(RectF(78f, 646f, 642f, 772f), 12f, 12f, stroke)
        text.color = Color.parseColor("#7A817C")
        text.textSize = 19f
        canvas.drawText("价税合计", 104f, 694f, text)
        text.textSize = 16f
        canvas.drawText(if (electric) "本次充电总金额" else "本次加油总金额", 104f, 738f, text)
        bold.color = Color.parseColor("#1F5A47")
        bold.textSize = 52f
        bold.textAlign = Paint.Align.RIGHT
        canvas.drawText(String.format(Locale.CHINA, "¥ %.2f", draft.totalAmount ?: 0.0), 616f, 730f, bold)
        bold.textAlign = Paint.Align.LEFT

        fill.color = Color.parseColor("#151816")
        var x = 76f
        var i = 0
        val widths = intArrayOf(2, 4, 1, 5, 3)
        val gaps = intArrayOf(3, 2, 4, 2)
        while (x < 648f) {
            val bar = widths[i % widths.size].toFloat()
            canvas.drawRect(x, 842f, x + bar, 888f, fill)
            x += bar + gaps[i % gaps.size]
            i++
        }
        text.color = Color.parseColor("#7A817C")
        text.textSize = 16f
        canvas.drawText("示例电子票据 · 仅用于「油迹」演示", 78f, 914f, text)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        bitmap.recycle()
        return out.toByteArray()
    }
}
