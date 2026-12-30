package com.youji.fuellog.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.roundToInt

object Calculator {

    fun sortAscending(records: List<FuelRecord>): List<FuelRecord> =
        records.sortedWith(
            compareBy<FuelRecord> { it.fueledAt }
                .thenBy { it.odometer }
                .thenBy { it.createdAt }
        )

    fun calculate(
        records: List<FuelRecord>,
        vehicleType: VehicleType = VehicleType.FUEL
    ): Snapshot {
        if (records.isEmpty()) return Snapshot(vehicleType = vehicleType)

        val sorted = sortAscending(records)
        var previous: FuelRecord? = null
        val list = sorted.mapIndexed { index, record ->
            val distance = previous?.let { record.odometer - it.odometer }
            val validDistance = distance?.takeIf { it > 0.0 }
            val energy = record.energyAmount
            val consumption = validDistance?.let { energy / it * 100.0 }
            val costPerKm = if (validDistance != null && record.totalAmount != null) {
                record.totalAmount / validDistance
            } else null
            val effectivePrice = record.unitPrice
                ?: record.totalAmount?.takeIf { energy > 0.0 }?.let { it / energy }
            val metrics = RecordMetrics(
                record = record,
                sequence = index + 1,
                energy = energy,
                distance = validDistance,
                consumption = consumption,
                costPerKm = costPerKm,
                effectivePrice = effectivePrice,
                prevOdometer = previous?.odometer
            )
            previous = record
            metrics
        }

        val fuelSegments = list.filter {
            it.record.energyType == EnergyType.FUEL && it.consumption != null
        }
        val evSegments = list.filter {
            it.record.energyType == EnergyType.ELECTRIC && it.consumption != null
        }
        val allSegments = list.filter { it.consumption != null }

        fun avgConsumption(segments: List<RecordMetrics>): Double? {
            val distance = segments.sumOf { it.distance ?: 0.0 }
            if (distance <= 0.0) return null
            return segments.sumOf { it.energy } / distance * 100.0
        }

        val avgFuel = avgConsumption(fuelSegments)
        val avgEv = avgConsumption(evSegments)
        val costSegments = allSegments.filter {
            (it.record.totalAmount ?: 0.0) > 0.0 && it.distance != null
        }
        val costDistance = costSegments.sumOf { it.distance ?: 0.0 }
        val avgCost = if (costDistance > 0.0) {
            costSegments.sumOf { it.record.totalAmount ?: 0.0 } / costDistance
        } else null

        val fuelRecords = list.map { it.record }.filter { it.energyType == EnergyType.FUEL }
        val evRecords = list.map { it.record }.filter { it.energyType == EnergyType.ELECTRIC }
        val totalVolume = fuelRecords.sumOf { it.volume }
        val totalKwh = evRecords.sumOf { it.energyKwh }
        val totalFuelCost = fuelRecords.sumOf { it.totalAmount ?: 0.0 }
        val totalEvCost = evRecords.sumOf { it.totalAmount ?: 0.0 }

        val primaryType = if (fuelSegments.isNotEmpty() || evSegments.isEmpty()) {
            EnergyType.FUEL
        } else {
            EnergyType.ELECTRIC
        }
        val primarySegments = if (primaryType == EnergyType.FUEL) fuelSegments else evSegments
        val best = primarySegments.minByOrNull { it.consumption ?: Double.MAX_VALUE }
        val worst = primarySegments.maxByOrNull { it.consumption ?: Double.MIN_VALUE }

        val lastFuel = fuelSegments.lastOrNull()
        val lastEv = evSegments.lastOrNull()
        val latest = list.lastOrNull()
        val latestType = latest?.record?.energyType ?: primaryType
        val latestAvg = if (latestType == EnergyType.FUEL) avgFuel else avgEv
        val latestVsAverage = if (latest?.consumption != null && latestAvg != null && latestAvg > 0.0) {
            (latest.consumption - latestAvg) / latestAvg * 100.0
        } else null

        val summary = FuelSummary(
            count = list.size,
            totalDistance = max(0.0, list.last().record.odometer - list.first().record.odometer),
            totalVolume = totalVolume,
            totalKwh = totalKwh,
            totalCost = totalFuelCost + totalEvCost,
            totalFuelCost = totalFuelCost,
            totalEvCost = totalEvCost,
            segmentCount = allSegments.size,
            fuelSegmentCount = fuelSegments.size,
            evSegmentCount = evSegments.size,
            fuelDistance = fuelSegments.sumOf { it.distance ?: 0.0 },
            evDistance = evSegments.sumOf { it.distance ?: 0.0 },
            averageConsumption = avgFuel,
            averageEvConsumption = avgEv,
            averagePrimaryConsumption = if (primaryType == EnergyType.FUEL) avgFuel else avgEv,
            averageCostPerKm = avgCost,
            averageFuelPrice = if (totalVolume > 0.0 && totalFuelCost > 0.0) totalFuelCost / totalVolume else null,
            averageEvPrice = if (totalKwh > 0.0 && totalEvCost > 0.0) totalEvCost / totalKwh else null,
            latestConsumption = latest?.consumption,
            latestEnergyType = latestType,
            latestVsAverage = latestVsAverage,
            latestFuelConsumption = lastFuel?.consumption,
            latestEvConsumption = lastEv?.consumption,
            primaryType = primaryType,
            bestId = best?.record?.id,
            worstId = worst?.record?.id,
            invoiceCount = list.count { it.record.invoice != null }
        )

        val zone = ZoneId.systemDefault()
        val monthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM")
        data class MonthAccum(
            val key: String,
            val year: Int,
            val month: Int,
            var fuelDistance: Double = 0.0,
            var evDistance: Double = 0.0,
            var fuelVolume: Double = 0.0,
            var evKwh: Double = 0.0,
            var fuelCost: Double = 0.0,
            var evCost: Double = 0.0,
            var fillCount: Int = 0,
            var chargeCount: Int = 0
        )

        val monthMap = linkedMapOf<String, MonthAccum>()
        list.forEach { item ->
            val date = Instant.ofEpochMilli(item.record.fueledAt).atZone(zone).toLocalDate()
            val key = date.format(monthKeyFormatter)
            val accum = monthMap.getOrPut(key) {
                MonthAccum(key = key, year = date.year, month = date.monthValue)
            }
            if (item.record.energyType == EnergyType.FUEL) {
                accum.fuelCost += item.record.totalAmount ?: 0.0
                accum.fillCount++
                if (item.consumption != null && item.distance != null) {
                    accum.fuelDistance += item.distance
                    accum.fuelVolume += item.record.volume
                }
            } else {
                accum.evCost += item.record.totalAmount ?: 0.0
                accum.chargeCount++
                if (item.consumption != null && item.distance != null) {
                    accum.evDistance += item.distance
                    accum.evKwh += item.record.energyKwh
                }
            }
        }
        val monthly = monthMap.values.sortedBy { it.key }.takeLast(6).map { a ->
            MonthlyStat(
                key = a.key,
                label = "${a.month}月",
                fullLabel = "${a.year}年${a.month}月",
                fuelDistance = a.fuelDistance,
                evDistance = a.evDistance,
                fuelVolume = a.fuelVolume,
                evKwh = a.evKwh,
                fuelCost = a.fuelCost,
                evCost = a.evCost,
                cost = a.fuelCost + a.evCost,
                fillCount = a.fillCount,
                chargeCount = a.chargeCount,
                fuelConsumption = if (a.fuelDistance > 0.0) a.fuelVolume / a.fuelDistance * 100.0 else null,
                evConsumption = if (a.evDistance > 0.0) a.evKwh / a.evDistance * 100.0 else null
            )
        }

        val stationMap = linkedMapOf<Pair<EnergyType, String>, Triple<Int, Double, Double>>()
        list.forEach { item ->
            val station = item.record.station.trim()
            if (station.isNotEmpty()) {
                val key = item.record.energyType to station
                val old = stationMap[key] ?: Triple(0, 0.0, 0.0)
                stationMap[key] = Triple(
                    old.first + 1,
                    old.second + (item.record.totalAmount ?: 0.0),
                    old.third + item.energy
                )
            }
        }
        val stations = stationMap.map { (key, value) ->
            StationStat(
                station = key.second,
                energyType = key.first,
                count = value.first,
                cost = value.second,
                energy = value.third,
                avgPrice = if (value.third > 0.0 && value.second > 0.0) value.second / value.third else null
            )
        }.sortedWith(compareByDescending<StationStat> { it.count }.thenByDescending { it.cost })

        return Snapshot(
            vehicleType = vehicleType,
            records = list,
            descending = list.reversed(),
            summary = summary,
            monthly = monthly,
            stations = stations
        )
    }

    fun monthKey(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        return "%04d-%02d".format(date.year, date.monthValue)
    }

    fun monthTitle(key: String): String {
        val parts = key.split("-")
        if (parts.size != 2) return key
        val month = parts[1].toIntOrNull() ?: return key
        return "${parts[0]}年${month}月"
    }
}
