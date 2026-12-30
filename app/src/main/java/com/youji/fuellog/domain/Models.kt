package com.youji.fuellog.domain

enum class VehicleType(
    val label: String,
    val description: String,
    val hint: String
) {
    FUEL("纯油", "只记录加油", "油耗 · 油费"),
    HYBRID("混动", "加油与充电都记录", "油耗 · 电耗 · 费用"),
    EV("纯电", "只记录充电", "电耗 · 电费");

    val allowsFuel: Boolean get() = this != EV
    val allowsElectric: Boolean get() = this != FUEL

    companion object {
        fun fromKey(key: String?): VehicleType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: FUEL
    }
}

enum class EnergyType(
    val label: String,
    val shortLabel: String,
    val unit: String,
    val consumptionUnit: String,
    val priceUnit: String
) {
    FUEL("加油", "油", "L", "L/100km", "元/L"),
    ELECTRIC("充电", "电", "kWh", "kWh/100km", "元/kWh");

    companion object {
        fun fromKey(key: String?): EnergyType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: FUEL
    }
}

enum class ChargeMode(val label: String) {
    FAST("快充"),
    SLOW("慢充"),
    HOME("家充");

    companion object {
        fun fromKey(key: String?): ChargeMode =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: FAST
    }
}

enum class ThemePref(val label: String) {
    PAPER("纸张"),
    NIGHT("夜路"),
    SYSTEM("跟随系统");

    companion object {
        fun fromKey(key: String?): ThemePref =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PAPER
    }
}

data class InvoiceMeta(
    val id: String,
    val mimeType: String,
    val size: Long,
    val name: String
)

/** 账号绑定的车辆；记录与统计都挂在具体车辆上，可添加多辆并切换。 */
data class Vehicle(
    val id: String,
    val ownerId: String?,
    val name: String,
    val type: VehicleType,
    val createdAt: Long
)

data class FuelRecord(
    val id: String,
    val vehicleType: VehicleType,
    val fueledAt: Long,
    val station: String,
    val odometer: Double,
    val energyType: EnergyType,
    val volume: Double,
    val energyKwh: Double,
    val unitPrice: Double?,
    val totalAmount: Double?,
    val chargeMode: ChargeMode?,
    val note: String,
    val invoice: InvoiceMeta?,
    val createdAt: Long,
    val updatedAt: Long
) {
    val energyAmount: Double
        get() = if (energyType == EnergyType.ELECTRIC) energyKwh else volume
}

data class FuelRecordDraft(
    val fueledAt: Long,
    val station: String,
    val odometer: Double,
    val energyType: EnergyType,
    val energyAmount: Double,
    val unitPrice: Double?,
    val totalAmount: Double?,
    val chargeMode: ChargeMode?,
    val note: String
)

data class RecordMetrics(
    val record: FuelRecord,
    val sequence: Int,
    val energy: Double,
    val distance: Double?,
    val consumption: Double?,
    val costPerKm: Double?,
    val effectivePrice: Double?,
    val prevOdometer: Double?
)

data class FuelSummary(
    val count: Int = 0,
    val totalDistance: Double = 0.0,
    val totalVolume: Double = 0.0,
    val totalKwh: Double = 0.0,
    val totalCost: Double = 0.0,
    val totalFuelCost: Double = 0.0,
    val totalEvCost: Double = 0.0,
    val segmentCount: Int = 0,
    val fuelSegmentCount: Int = 0,
    val evSegmentCount: Int = 0,
    val fuelDistance: Double = 0.0,
    val evDistance: Double = 0.0,
    val averageConsumption: Double? = null,
    val averageEvConsumption: Double? = null,
    val averagePrimaryConsumption: Double? = null,
    val averageCostPerKm: Double? = null,
    val averageFuelPrice: Double? = null,
    val averageEvPrice: Double? = null,
    val latestConsumption: Double? = null,
    val latestEnergyType: EnergyType = EnergyType.FUEL,
    val latestVsAverage: Double? = null,
    val latestFuelConsumption: Double? = null,
    val latestEvConsumption: Double? = null,
    val primaryType: EnergyType = EnergyType.FUEL,
    val bestId: String? = null,
    val worstId: String? = null,
    val invoiceCount: Int = 0
)

data class MonthlyStat(
    val key: String,
    val label: String,
    val fullLabel: String,
    val fuelDistance: Double,
    val evDistance: Double,
    val fuelVolume: Double,
    val evKwh: Double,
    val fuelCost: Double,
    val evCost: Double,
    val cost: Double,
    val fillCount: Int,
    val chargeCount: Int,
    val fuelConsumption: Double?,
    val evConsumption: Double?
)

data class StationStat(
    val station: String,
    val energyType: EnergyType,
    val count: Int,
    val cost: Double,
    val energy: Double,
    val avgPrice: Double?
)

data class Snapshot(
    val vehicleType: VehicleType = VehicleType.FUEL,
    val records: List<RecordMetrics> = emptyList(),
    val descending: List<RecordMetrics> = emptyList(),
    val summary: FuelSummary = FuelSummary(),
    val monthly: List<MonthlyStat> = emptyList(),
    val stations: List<StationStat> = emptyList()
)
