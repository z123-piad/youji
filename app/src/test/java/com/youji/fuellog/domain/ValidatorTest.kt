package com.youji.fuellog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorTest {
    private val now = 2_000_000_000_000L

    private fun record(
        id: String,
        time: Long,
        odometer: Double,
        type: EnergyType = EnergyType.FUEL
    ) = FuelRecord(
        id = id,
        vehicleType = VehicleType.HYBRID,
        fueledAt = time,
        station = "测试站",
        odometer = odometer,
        energyType = type,
        volume = if (type == EnergyType.FUEL) 30.0 else 0.0,
        energyKwh = if (type == EnergyType.ELECTRIC) 30.0 else 0.0,
        unitPrice = 7.0,
        totalAmount = 210.0,
        chargeMode = null,
        note = "",
        invoice = null,
        createdAt = time,
        updatedAt = time
    )

    @Test
    fun `valid fuel form produces normalized draft`() {
        val result = Validator.validate(
            RecordFormValues(
                fueledAt = now - 60_000,
                station = "  中国石化 · 滨江路站  ",
                odometer = "29455.5",
                energyAmount = "35.50",
                unitPrice = "7.80",
                totalAmount = "276.90",
                note = " 加满 "
            ),
            emptyList(),
            now = now
        )
        assertTrue(result.errors.isEmpty())
        val draft = result.draft
        assertNotNull(draft)
        assertEquals("中国石化 · 滨江路站", draft!!.station)
        assertEquals(29455.5, draft.odometer, 0.0)
        assertEquals(35.5, draft.energyAmount, 0.0)
        assertEquals("加满", draft.note)
    }

    @Test
    fun `odometer must be between previous and next records`() {
        val records = listOf(
            record("a", now - 200_000, 1000.0),
            record("b", now - 60_000, 2000.0)
        )
        val low = Validator.validate(
            RecordFormValues(
                fueledAt = now - 100_000,
                station = "站",
                odometer = "900",
                energyAmount = "30"
            ),
            records,
            now = now
        )
        assertTrue(low.errors[FormField.ODOMETER]!!.contains("应大于上次读数"))

        val high = Validator.validate(
            RecordFormValues(
                fueledAt = now - 100_000,
                station = "站",
                odometer = "2100",
                energyAmount = "30"
            ),
            records,
            now = now
        )
        assertTrue(high.errors[FormField.ODOMETER]!!.contains("应小于下次读数"))
    }

    @Test
    fun `future time and duplicate minute are rejected`() {
        val future = Validator.validate(
            RecordFormValues(
                fueledAt = now + 5 * 60_000,
                station = "站",
                odometer = "1500",
                energyAmount = "30"
            ),
            emptyList(),
            now = now
        )
        assertTrue(future.errors.containsKey(FormField.TIME))

        val existing = listOf(record("a", now - 60_000, 1000.0))
        val duplicate = Validator.validate(
            RecordFormValues(
                fueledAt = (now - 60_000) + 20_000,
                station = "站",
                odometer = "1500",
                energyAmount = "30"
            ),
            existing,
            now = now
        )
        assertTrue(duplicate.errors[FormField.TIME]!!.contains("已有一条记录"))
    }

    @Test
    fun `energy and price bounds and precision`() {
        val zero = Validator.validate(
            RecordFormValues(
                fueledAt = now - 60_000,
                station = "站",
                odometer = "1000",
                energyAmount = "0"
            ),
            emptyList(),
            now = now
        )
        assertTrue(zero.errors.containsKey(FormField.ENERGY))

        val tooBig = Validator.validate(
            RecordFormValues(
                fueledAt = now - 60_000,
                station = "站",
                odometer = "1000",
                energyAmount = "500.01"
            ),
            emptyList(),
            now = now
        )
        assertTrue(tooBig.errors.containsKey(FormField.ENERGY))

        val precision = Validator.validate(
            RecordFormValues(
                fueledAt = now - 60_000,
                station = "站",
                odometer = "1000.12",
                energyAmount = "30.123",
                unitPrice = "7.1234"
            ),
            emptyList(),
            now = now
        )
        assertTrue(precision.errors.containsKey(FormField.ODOMETER))
        assertTrue(precision.errors.containsKey(FormField.ENERGY))
        assertTrue(precision.errors.containsKey(FormField.UNIT_PRICE))
    }

    @Test
    fun `electric form keeps charge mode and accepts kwh`() {
        val result = Validator.validate(
            RecordFormValues(
                fueledAt = now - 60_000,
                station = "特来电 · 滨江充电站",
                odometer = "1500",
                energyAmount = "42.5",
                unitPrice = "1.25",
                totalAmount = "53.13",
                energyType = EnergyType.ELECTRIC,
                chargeMode = ChargeMode.HOME
            ),
            emptyList(),
            now = now
        )
        assertNull(result.errors[FormField.TIME])
        assertEquals(ChargeMode.HOME, result.draft!!.chargeMode)
        assertEquals(EnergyType.ELECTRIC, result.draft!!.energyType)
    }
}
