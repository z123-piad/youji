package com.youji.fuellog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {
    private fun record(
        id: String,
        time: Long,
        odometer: Double,
        type: EnergyType,
        amount: Double,
        total: Double,
        vehicle: VehicleType = VehicleType.FUEL
    ) = FuelRecord(
        id = id,
        vehicleType = vehicle,
        fueledAt = time,
        station = "测试站",
        odometer = odometer,
        energyType = type,
        volume = if (type == EnergyType.FUEL) amount else 0.0,
        energyKwh = if (type == EnergyType.ELECTRIC) amount else 0.0,
        unitPrice = total / amount,
        totalAmount = total,
        chargeMode = if (type == EnergyType.ELECTRIC) ChargeMode.FAST else null,
        note = "",
        invoice = null,
        createdAt = time,
        updatedAt = time
    )

    @Test
    fun `fuel single and average consumption use full tank formula`() {
        val records = listOf(
            record("a", 1000L, 1000.0, EnergyType.FUEL, 40.0, 300.0),
            record("b", 2000L, 1500.0, EnergyType.FUEL, 35.0, 280.0)
        )
        val snapshot = Calculator.calculate(records)

        assertEquals(2, snapshot.summary.count)
        assertNull(snapshot.records.first().consumption)
        assertEquals(7.0, snapshot.records[1].consumption!!, 0.0001)
        assertEquals(7.0, snapshot.summary.averageConsumption!!, 0.0001)
        assertEquals(500.0, snapshot.summary.totalDistance, 0.0001)
        assertEquals(580.0, snapshot.summary.totalCost, 0.0001)
        assertEquals(280.0 / 500.0, snapshot.records[1].costPerKm!!, 0.0001)
        assertEquals(280.0 / 500.0, snapshot.summary.averageCostPerKm!!, 0.0001)
    }

    @Test
    fun `average consumption is distance weighted not arithmetic average`() {
        val records = listOf(
            record("a", 1L, 0.0, EnergyType.FUEL, 40.0, 300.0),
            record("b", 2L, 1000.0, EnergyType.FUEL, 80.0, 600.0), // 8.0 L/100km
            record("c", 3L, 1500.0, EnergyType.FUEL, 25.0, 200.0)  // 5.0 L/100km
        )
        val snapshot = Calculator.calculate(records)

        assertEquals(8.0, snapshot.records[1].consumption!!, 0.0001)
        assertEquals(5.0, snapshot.records[2].consumption!!, 0.0001)
        assertEquals(105.0 / 1500.0 * 100.0, snapshot.summary.averageConsumption!!, 0.0001)
        assertEquals("c", snapshot.summary.bestId)
        assertEquals("b", snapshot.summary.worstId)
    }

    @Test
    fun `records are sorted by fueledAt regardless of input order`() {
        val records = listOf(
            record("late", 3000L, 1500.0, EnergyType.FUEL, 35.0, 280.0),
            record("early", 1000L, 1000.0, EnergyType.FUEL, 40.0, 300.0)
        )
        val snapshot = Calculator.calculate(records)

        assertEquals(listOf("early", "late"), snapshot.records.map { it.record.id })
        assertEquals(7.0, snapshot.records[1].consumption!!, 0.0001)
    }

    @Test
    fun `hybrid keeps fuel and electric averages separate`() {
        val records = listOf(
            record("a", 1L, 1000.0, EnergyType.FUEL, 40.0, 300.0, VehicleType.HYBRID),
            record("b", 2L, 1500.0, EnergyType.FUEL, 30.0, 250.0, VehicleType.HYBRID),   // 6.0 L/100km
            record("c", 3L, 2000.0, EnergyType.ELECTRIC, 80.0, 100.0, VehicleType.HYBRID) // 16.0 kWh/100km
        )
        val snapshot = Calculator.calculate(records, VehicleType.HYBRID)

        assertEquals(6.0, snapshot.summary.averageConsumption!!, 0.0001)
        assertEquals(16.0, snapshot.summary.averageEvConsumption!!, 0.0001)
        assertEquals(550.0, snapshot.summary.totalFuelCost, 0.0001)
        assertEquals(100.0, snapshot.summary.totalEvCost, 0.0001)
        assertEquals(650.0, snapshot.summary.totalCost, 0.0001)
        assertEquals(650.0, snapshot.monthly.sumOf { it.cost }, 0.0001)
    }

    @Test
    fun `electric records compute kwh consumption and electric cost`() {
        val records = listOf(
            record("a", 1L, 12000.0, EnergyType.ELECTRIC, 60.0, 90.0, VehicleType.EV),
            record("b", 2L, 12500.0, EnergyType.ELECTRIC, 70.0, 105.0, VehicleType.EV)
        )
        val snapshot = Calculator.calculate(records, VehicleType.EV)

        assertEquals(14.0, snapshot.records[1].consumption!!, 0.0001)
        assertEquals(14.0, snapshot.summary.averageEvConsumption!!, 0.0001)
        assertNull(snapshot.summary.averageConsumption)
        assertEquals(105.0 / 500.0, snapshot.summary.averageCostPerKm!!, 0.0001)
    }

    @Test
    fun `monthly stats aggregate weighted consumption and station count`() {
        val day = 24 * 60 * 60 * 1000L
        val records = listOf(
            record("a", 10 * day, 0.0, EnergyType.FUEL, 40.0, 300.0),
            record("b", 11 * day, 500.0, EnergyType.FUEL, 35.0, 280.0),
            record("c", 12 * day, 1000.0, EnergyType.FUEL, 35.0, 280.0)
        )
        val snapshot = Calculator.calculate(records)

        assertEquals(1, snapshot.monthly.size)
        val month = snapshot.monthly.first()
        assertNotNull(month.fuelConsumption)
        assertEquals((35.0 + 35.0) / 1000.0 * 100.0, month.fuelConsumption!!, 0.0001)
        assertEquals(860.0, month.cost, 0.0001)
        assertEquals(3, snapshot.stations.first().count)
    }
}
