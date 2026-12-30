package com.youji.fuellog.domain

import java.util.Locale
import kotlin.math.abs

enum class FormField {
    TIME, STATION, ODOMETER, ENERGY, UNIT_PRICE, TOTAL_AMOUNT, NOTE
}

data class RecordFormValues(
    val fueledAt: Long? = null,
    val station: String = "",
    val odometer: String = "",
    val energyAmount: String = "",
    val unitPrice: String = "",
    val totalAmount: String = "",
    val note: String = "",
    val energyType: EnergyType = EnergyType.FUEL,
    val chargeMode: ChargeMode = ChargeMode.FAST
)

data class ValidationResult(
    val errors: Map<FormField, String> = emptyMap(),
    val draft: FuelRecordDraft? = null
)

object Validator {
    const val ODOMETER_MAX = 9_999_999.0
    const val ENERGY_MAX = 500.0
    const val UNIT_PRICE_MAX = 99.999
    const val TOTAL_AMOUNT_MAX = 999_999.99
    const val STATION_MAX_LENGTH = 30
    const val NOTE_MAX_LENGTH = 200
    private const val FUTURE_TOLERANCE_MS = 2 * 60 * 1000L

    fun validate(
        values: RecordFormValues,
        vehicleRecords: List<FuelRecord>,
        editingId: String? = null,
        now: Long = System.currentTimeMillis()
    ): ValidationResult {
        val errors = linkedMapOf<FormField, String>()
        val electric = values.energyType == EnergyType.ELECTRIC

        // Time
        val time = values.fueledAt
        if (time == null) {
            errors[FormField.TIME] = "请选择补能时间"
        } else if (time > now + FUTURE_TOLERANCE_MS) {
            errors[FormField.TIME] = "补能时间不能晚于现在"
        }

        // Station
        val station = values.station.trim()
        if (station.isEmpty()) {
            errors[FormField.STATION] = "请填写${if (electric) "充电站" else "加油站"}名称"
        } else if (station.length > STATION_MAX_LENGTH) {
            errors[FormField.STATION] = "站点名称最多 $STATION_MAX_LENGTH 个字"
        }

        // Odometer
        val odoRaw = values.odometer.trim()
        val odo = odoRaw.toDoubleOrNull()
        if (odoRaw.isEmpty()) {
            errors[FormField.ODOMETER] = "请填写里程表读数"
        } else if (odo == null || odo.isNaN() || odo.isInfinite()) {
            errors[FormField.ODOMETER] = "请输入有效的数字"
        } else if (odo < 0.0) {
            errors[FormField.ODOMETER] = "里程表读数不能小于 0"
        } else if (odo > ODOMETER_MAX) {
            errors[FormField.ODOMETER] = "里程表读数不能超过 9,999,999 km"
        } else if (decimalPlaces(odoRaw) > 1) {
            errors[FormField.ODOMETER] = "里程表读数最多保留 1 位小数"
        }

        // Energy amount
        val energyRaw = values.energyAmount.trim()
        val energy = energyRaw.toDoubleOrNull()
        val energyName = if (electric) "充电量" else "油量"
        if (energyRaw.isEmpty()) {
            errors[FormField.ENERGY] = "请填写$energyName"
        } else if (energy == null || energy.isNaN() || energy.isInfinite()) {
            errors[FormField.ENERGY] = "请输入有效的数字"
        } else if (energy <= 0.0) {
            errors[FormField.ENERGY] = "${energyName}必须大于 0"
        } else if (energy > ENERGY_MAX) {
            errors[FormField.ENERGY] = "${energyName}不能超过 500 ${values.energyType.unit}"
        } else if (decimalPlaces(energyRaw) > 2) {
            errors[FormField.ENERGY] = "${energyName}最多保留 2 位小数"
        }

        // Unit price
        val priceRaw = values.unitPrice.trim()
        val price = priceRaw.toDoubleOrNull()
        if (priceRaw.isNotEmpty()) {
            if (price == null || price.isNaN() || price.isInfinite()) {
                errors[FormField.UNIT_PRICE] = "请输入有效的数字"
            } else if (price <= 0.0) {
                errors[FormField.UNIT_PRICE] = "${if (electric) "电价" else "单价"}必须大于 0"
            } else if (price > UNIT_PRICE_MAX) {
                errors[FormField.UNIT_PRICE] = "${if (electric) "电价" else "单价"}不能超过 99.999 元"
            } else if (decimalPlaces(priceRaw) > 3) {
                errors[FormField.UNIT_PRICE] = "${if (electric) "电价" else "单价"}最多保留 3 位小数"
            }
        }

        // Total amount
        val amountRaw = values.totalAmount.trim()
        val amount = amountRaw.toDoubleOrNull()
        if (amountRaw.isNotEmpty()) {
            if (amount == null || amount.isNaN() || amount.isInfinite()) {
                errors[FormField.TOTAL_AMOUNT] = "请输入有效的数字"
            } else if (amount <= 0.0) {
                errors[FormField.TOTAL_AMOUNT] = "总金额必须大于 0"
            } else if (amount > TOTAL_AMOUNT_MAX) {
                errors[FormField.TOTAL_AMOUNT] = "总金额超出可记录范围"
            } else if (decimalPlaces(amountRaw) > 2) {
                errors[FormField.TOTAL_AMOUNT] = "总金额最多保留 2 位小数"
            }
        }

        // Note
        val note = values.note.trim()
        if (note.length > NOTE_MAX_LENGTH) {
            errors[FormField.NOTE] = "备注最多 $NOTE_MAX_LENGTH 个字"
        }

        // Neighbor odometer check
        if (time != null && FormField.TIME !in errors && FormField.ODOMETER !in errors && odo != null) {
            val others = vehicleRecords.filter { it.id != editingId }
            val sameMinute = others.firstOrNull { it.fueledAt / 60_000L == time / 60_000L }
            val previous = others.filter { it.fueledAt < time }.maxByOrNull { it.fueledAt }
            val next = others.filter { it.fueledAt > time }.minByOrNull { it.fueledAt }
            when {
                sameMinute != null -> errors[FormField.TIME] = "这个时间已有一条记录，请调整补能时间"
                previous != null && odo <= previous.odometer ->
                    errors[FormField.ODOMETER] = "应大于上次读数 ${formatOne(previous.odometer)} km"
                next != null && odo >= next.odometer ->
                    errors[FormField.ODOMETER] = "应小于下次读数 ${formatOne(next.odometer)} km"
            }
        }

        if (errors.isNotEmpty()) return ValidationResult(errors = errors)

        val draft = FuelRecordDraft(
            fueledAt = time!!,
            station = station,
            odometer = odo!!,
            energyType = values.energyType,
            energyAmount = energy!!,
            unitPrice = price,
            totalAmount = amount,
            chargeMode = if (electric) values.chargeMode else null,
            note = note
        )
        return ValidationResult(draft = draft)
    }

    private fun decimalPlaces(raw: String): Int {
        val index = raw.trim().indexOf('.')
        return if (index < 0) 0 else raw.trim().length - index - 1
    }

    private fun formatOne(value: Double): String =
        String.format(Locale.CHINA, "%,.1f", value)

    /** For live preview: compare parsed odometer with neighbors; returns a message and tone. */
    fun neighborHint(
        time: Long?,
        odometer: Double?,
        vehicleRecords: List<FuelRecord>,
        editingId: String?
    ): Pair<String, Boolean>? {
        if (time == null || odometer == null) return null
        val others = vehicleRecords.filter { it.id != editingId }
        val sameMinute = others.firstOrNull { it.fueledAt / 60_000L == time / 60_000L }
        if (sameMinute != null) return "这个时间已有一条记录，请调整补能时间" to true
        val previous = others.filter { it.fueledAt < time }.maxByOrNull { it.fueledAt }
        val next = others.filter { it.fueledAt > time }.minByOrNull { it.fueledAt }
        if (previous != null && odometer <= previous.odometer) {
            return "里程应大于上次读数 ${formatOne(previous.odometer)} km" to true
        }
        if (next != null && odometer >= next.odometer) {
            return "里程应小于下次读数 ${formatOne(next.odometer)} km" to true
        }
        if (previous == null) return "起点记录 · 再记一次补能后计算单次能耗" to false
        return null
    }

    fun approxEquals(a: Double, b: Double, epsilon: Double = 1e-6): Boolean = abs(a - b) < epsilon
}
