package com.youji.fuellog.data

import com.youji.fuellog.domain.FuelRecord
import com.youji.fuellog.domain.FuelRecordDraft
import com.youji.fuellog.domain.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

sealed interface ImageMutation {
    data object Keep : ImageMutation
    data object Remove : ImageMutation
    data class Replace(val bytes: ByteArray, val name: String) : ImageMutation
}

interface FuelRepository {
    fun observe(vehicleType: VehicleType): Flow<List<FuelRecord>>
    suspend fun get(id: String): FuelRecord?
    suspend fun save(
        id: String? = null,
        vehicleType: VehicleType,
        draft: FuelRecordDraft,
        image: ImageMutation = ImageMutation.Keep
    ): FuelRecord

    suspend fun delete(id: String)
    suspend fun clear(vehicleType: VehicleType)
    suspend fun resetDemo(vehicleType: VehicleType): Int
    suspend fun seedDemoIfEmpty(vehicleType: VehicleType): Int
    suspend fun seedAllIfFresh(): Int
    fun invoiceBytes(invoiceId: String): ByteArray?
    fun invoiceFile(invoiceId: String): File?
}

/**
 * Room + 私有文件的本地仓库实现。
 * 通过 FuelRepository 接口隔离后，后续可接入远端同步镜像而不改动界面与领域层。
 */
class LocalFuelRepository(
    private val dao: FuelDao,
    private val files: InvoiceFileStore
) : FuelRepository {

    override fun observe(vehicleType: VehicleType): Flow<List<FuelRecord>> =
        dao.observeByVehicle(vehicleType.name).map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: String): FuelRecord? = dao.getById(id)?.toDomain()

    override suspend fun save(
        id: String?,
        vehicleType: VehicleType,
        draft: FuelRecordDraft,
        image: ImageMutation
    ): FuelRecord {
        val existing = id?.let { dao.getById(it) }
        if (id != null && existing == null) throw IllegalStateException("要编辑的记录不存在或已被删除")
        val recordId = existing?.id ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val oldInvoiceId = existing?.invoiceId

        var invoiceId: String? = oldInvoiceId
        var invoiceMime: String? = existing?.invoiceMime
        var invoiceSize: Long? = existing?.invoiceSize
        var invoiceName: String? = existing?.invoiceName
        var newlySavedInvoice: String? = null

        when (image) {
            ImageMutation.Keep -> Unit
            ImageMutation.Remove -> {
                invoiceId = null
                invoiceMime = null
                invoiceSize = null
                invoiceName = null
            }
            is ImageMutation.Replace -> {
                val newId = UUID.randomUUID().toString()
                files.save(newId, image.bytes)
                newlySavedInvoice = newId
                invoiceId = newId
                invoiceMime = "image/jpeg"
                invoiceSize = image.bytes.size.toLong()
                invoiceName = image.name.ifBlank { "发票.jpg" }
            }
        }

        val entity = RecordEntity(
            id = recordId,
            vehicleType = vehicleType.name,
            fueledAt = draft.fueledAt,
            station = draft.station,
            odometer = draft.odometer,
            energyType = draft.energyType.name,
            volume = if (draft.energyType == com.youji.fuellog.domain.EnergyType.FUEL) draft.energyAmount else 0.0,
            energyKwh = if (draft.energyType == com.youji.fuellog.domain.EnergyType.ELECTRIC) draft.energyAmount else 0.0,
            unitPrice = draft.unitPrice,
            totalAmount = draft.totalAmount,
            chargeMode = draft.chargeMode?.name,
            note = draft.note,
            invoiceId = invoiceId,
            invoiceMime = invoiceMime,
            invoiceSize = invoiceSize,
            invoiceName = invoiceName,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            deletedAt = null
        )

        try {
            dao.upsert(entity)
        } catch (error: Throwable) {
            newlySavedInvoice?.let { files.delete(it) }
            throw error
        }

        if (!oldInvoiceId.isNullOrEmpty() && oldInvoiceId != invoiceId) {
            files.delete(oldInvoiceId)
        }
        return entity.toDomain()
    }

    override suspend fun delete(id: String) {
        val existing = dao.getById(id) ?: return
        dao.deleteById(id)
        existing.invoiceId?.let { files.delete(it) }
    }

    override suspend fun clear(vehicleType: VehicleType) {
        val existing = dao.getByVehicle(vehicleType.name)
        dao.deleteByVehicle(vehicleType.name)
        existing.forEach { entity -> entity.invoiceId?.let { files.delete(it) } }
    }

    override suspend fun resetDemo(vehicleType: VehicleType): Int {
        clear(vehicleType)
        return insertSeeds(vehicleType)
    }

    override suspend fun seedDemoIfEmpty(vehicleType: VehicleType): Int {
        if (dao.countByVehicle(vehicleType.name) > 0) return 0
        return insertSeeds(vehicleType)
    }

    override suspend fun seedAllIfFresh(): Int {
        if (dao.countAll() > 0) return 0
        var total = 0
        VehicleType.entries.forEach { type ->
            total += insertSeeds(type)
        }
        return total
    }

    private suspend fun insertSeeds(vehicleType: VehicleType): Int {
        val seeds = DemoData.seeds(vehicleType)
        val now = System.currentTimeMillis()
        val createdImages = mutableListOf<String>()
        val entities = seeds.mapIndexed { index, demo ->
            val draft = demo.draft
            var invoiceId: String? = null
            val invoiceData = demo.invoiceBytes
            if (invoiceData != null) {
                val candidate = UUID.randomUUID().toString()
                val saved = runCatching { files.save(candidate, invoiceData) }.isSuccess
                if (saved) {
                    createdImages += candidate
                    invoiceId = candidate
                }
            }
            RecordEntity(
                id = UUID.randomUUID().toString(),
                vehicleType = vehicleType.name,
                fueledAt = draft.fueledAt,
                station = draft.station,
                odometer = draft.odometer,
                energyType = draft.energyType.name,
                volume = if (draft.energyType == com.youji.fuellog.domain.EnergyType.FUEL) draft.energyAmount else 0.0,
                energyKwh = if (draft.energyType == com.youji.fuellog.domain.EnergyType.ELECTRIC) draft.energyAmount else 0.0,
                unitPrice = draft.unitPrice,
                totalAmount = draft.totalAmount,
                chargeMode = draft.chargeMode?.name,
                note = draft.note,
                invoiceId = invoiceId,
                invoiceMime = if (invoiceId != null) "image/jpeg" else null,
                invoiceSize = if (invoiceId != null) invoiceData?.size?.toLong() else null,
                invoiceName = if (invoiceId != null) demo.invoiceName else null,
                createdAt = now - (seeds.size - index) * 1000L,
                updatedAt = now,
                deletedAt = null
            )
        }
        try {
            dao.upsertAll(entities)
        } catch (error: Throwable) {
            createdImages.forEach { files.delete(it) }
            throw error
        }
        return entities.size
    }

    override fun invoiceBytes(invoiceId: String): ByteArray? = files.read(invoiceId)

    override fun invoiceFile(invoiceId: String): File? =
        files.fileFor(invoiceId).takeIf { it.isFile }
}
