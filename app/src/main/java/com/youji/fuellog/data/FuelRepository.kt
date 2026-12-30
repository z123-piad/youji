package com.youji.fuellog.data

import com.youji.fuellog.domain.FuelRecord
import com.youji.fuellog.domain.FuelRecordDraft
import com.youji.fuellog.domain.Vehicle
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
    // ---- 车辆 ----
    fun observeVehicles(): Flow<List<Vehicle>>
    suspend fun addVehicle(name: String, type: VehicleType, ownerId: String?): Vehicle
    suspend fun renameVehicle(id: String, name: String)
    suspend fun claimVehicles(ownerId: String)
    suspend fun deleteVehicle(id: String)
    suspend fun getVehicle(id: String): Vehicle?

    // ---- 记录（挂在具体车辆上） ----
    fun observe(vehicleId: String): Flow<List<FuelRecord>>
    suspend fun get(id: String): FuelRecord?
    suspend fun save(
        id: String? = null,
        vehicle: Vehicle,
        draft: FuelRecordDraft,
        image: ImageMutation = ImageMutation.Keep
    ): FuelRecord

    suspend fun delete(id: String)
    suspend fun clear(vehicleId: String)
    suspend fun resetDemo(vehicle: Vehicle): Int
    fun invoiceBytes(invoiceId: String): ByteArray?
    fun invoiceFile(invoiceId: String): File?
}

/**
 * Room + 私有文件的本地仓库实现。
 * 记录挂在 vehicleId 上，账号通过 ownerId 绑定多辆车；
 * 通过 FuelRepository 接口隔离后，后续可接入远端同步镜像而不改动界面与领域层。
 */
class LocalFuelRepository(
    private val dao: FuelDao,
    private val vehicleDao: VehicleDao,
    private val files: InvoiceFileStore
) : FuelRepository {

    override fun observeVehicles(): Flow<List<Vehicle>> =
        vehicleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addVehicle(name: String, type: VehicleType, ownerId: String?): Vehicle =
        vehicleDao.addVehicle(name.trim().ifBlank { type.defaultName }, type, ownerId).toDomain()

    override suspend fun renameVehicle(id: String, name: String) {
        val existing = vehicleDao.getById(id) ?: return
        vehicleDao.renameAndClaim(id, name.trim(), existing.ownerId)
    }

    override suspend fun claimVehicles(ownerId: String) = claimVehiclesTo(vehicleDao, ownerId)

    override suspend fun deleteVehicle(id: String) {
        // 先删记录与关联发票，再删车辆本身
        val records = dao.getByVehicle(id)
        dao.deleteByVehicle(id)
        records.forEach { entity -> entity.invoiceId?.let { files.delete(it) } }
        vehicleDao.deleteById(id)
    }

    override suspend fun getVehicle(id: String): Vehicle? = vehicleDao.getById(id)?.toDomain()

    override fun observe(vehicleId: String): Flow<List<FuelRecord>> =
        dao.observeByVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: String): FuelRecord? = dao.getById(id)?.toDomain()

    override suspend fun save(
        id: String?,
        vehicle: Vehicle,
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
            vehicleType = vehicle.type.name,
            vehicleId = vehicle.id,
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

    override suspend fun clear(vehicleId: String) {
        val existing = dao.getByVehicle(vehicleId)
        dao.deleteByVehicle(vehicleId)
        existing.forEach { entity -> entity.invoiceId?.let { files.delete(it) } }
    }

    override suspend fun resetDemo(vehicle: Vehicle): Int {
        clear(vehicle.id)
        return insertSeeds(vehicle)
    }

    override fun invoiceBytes(invoiceId: String): ByteArray? = files.read(invoiceId)

    override fun invoiceFile(invoiceId: String): File? =
        files.fileFor(invoiceId).takeIf { it.isFile }

    private suspend fun insertSeeds(vehicle: Vehicle): Int {
        val seeds = DemoData.seeds(vehicle.type)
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
                vehicleType = vehicle.type.name,
                vehicleId = vehicle.id,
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
}

/** 首次安装：创建三辆示例车并写入示例数据，保留原 demo 体验。 */
suspend fun seedFreshInstall(repository: LocalFuelRepository, vehicleDao: VehicleDao): Int {
    if (vehicleDao.count() > 0) return 0
    var total = 0
    listOf(
        Triple("我的纯油车", VehicleType.FUEL, "vehicle-fuel"),
        Triple("我的混动车", VehicleType.HYBRID, "vehicle-hybrid"),
        Triple("我的纯电车", VehicleType.EV, "vehicle-ev")
    ).forEach { (name, type, fixedId) ->
        val vehicle = Vehicle(
            id = fixedId,
            ownerId = null,
            name = name,
            type = type,
            createdAt = System.currentTimeMillis()
        )
        vehicleDao.upsert(
            VehicleEntity(
                id = vehicle.id,
                ownerId = null,
                name = vehicle.name,
                type = vehicle.type.name,
                createdAt = vehicle.createdAt
            )
        )
        total += repository.resetDemo(vehicle)
    }
    return total
}

/** 默认车辆名。 */
val VehicleType.defaultName: String
    get() = when (this) {
        VehicleType.FUEL -> "我的纯油车"
        VehicleType.HYBRID -> "我的混动车"
        VehicleType.EV -> "我的纯电车"
    }
