package com.youji.fuellog.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.youji.fuellog.domain.ChargeMode
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.FuelRecord
import com.youji.fuellog.domain.InvoiceMeta
import com.youji.fuellog.domain.VehicleType

@Entity(
    tableName = "fuel_records",
    indices = [Index("vehicleType"), Index("fueledAt"), Index("vehicleId")]
)
data class RecordEntity(
    @PrimaryKey val id: String,
    val vehicleType: String,
    val vehicleId: String = "",
    val fueledAt: Long,
    val station: String,
    val odometer: Double,
    val energyType: String,
    val volume: Double,
    val energyKwh: Double,
    val unitPrice: Double?,
    val totalAmount: Double?,
    val chargeMode: String?,
    val note: String,
    val invoiceId: String?,
    val invoiceMime: String?,
    val invoiceSize: Long?,
    val invoiceName: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

fun RecordEntity.toDomain(): FuelRecord = FuelRecord(
    id = id,
    vehicleType = VehicleType.fromKey(vehicleType),
    fueledAt = fueledAt,
    station = station,
    odometer = odometer,
    energyType = EnergyType.fromKey(energyType),
    volume = volume,
    energyKwh = energyKwh,
    unitPrice = unitPrice,
    totalAmount = totalAmount,
    chargeMode = chargeMode?.let { ChargeMode.fromKey(it) },
    note = note,
    invoice = invoiceId?.let {
        InvoiceMeta(
            id = it,
            mimeType = invoiceMime ?: "image/jpeg",
            size = invoiceSize ?: 0L,
            name = invoiceName ?: "发票.jpg"
        )
    },
    createdAt = createdAt,
    updatedAt = updatedAt
)
