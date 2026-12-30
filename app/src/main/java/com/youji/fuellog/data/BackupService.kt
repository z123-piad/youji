package com.youji.fuellog.data

import android.content.Context
import android.net.Uri
import com.youji.fuellog.domain.ChargeMode
import com.youji.fuellog.domain.EnergyType
import com.youji.fuellog.domain.VehicleType
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地备份：把全部车型记录 + 发票图片打包为 zip 写入用户选择的文件（SAF）。
 * 备份内含 manifest.json / records.json / invoices/<id>.jpg，恢复时整库替换。
 */
class BackupService(
    private val context: Context,
    private val dao: FuelDao,
    private val files: InvoiceFileStore
) {
    suspend fun exportTo(uri: Uri): Result<Int> = runCatching {
        val records = dao.getAllRaw()
        val output = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("无法写入所选文件")
        output.use { raw ->
            ZipOutputStream(raw.buffered()).use { zip ->
                val manifest = JSONObject()
                    .put("app", "youji")
                    .put("version", 1)
                    .put("recordCount", records.size)
                    .put("invoiceCount", records.count { it.invoiceId != null })
                zip.writeEntry("manifest.json", manifest.toString().toByteArray(Charsets.UTF_8))

                val array = JSONArray()
                records.forEach { array.put(it.toJson()) }
                zip.writeEntry("records.json", JSONObject().put("records", array).toString().toByteArray(Charsets.UTF_8))

                records.forEach { record ->
                    val id = record.invoiceId ?: return@forEach
                    val bytes = files.read(id) ?: return@forEach
                    zip.putNextEntry(ZipEntry("invoices/$id.jpg"))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
        }
        records.size
    }

    suspend fun importFrom(uri: Uri): Result<Int> = runCatching {
        var manifestOk = false
        var recordsJson: JSONObject? = null
        val invoices = mutableListOf<Pair<String, ByteArray>>()
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("无法读取所选文件")
        input.use { raw ->
            ZipInputStream(raw.buffered()).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.isDirectory -> Unit
                        entry.name == "manifest.json" -> {
                            val manifest = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                            manifestOk = manifest.optString("app") == "youji"
                        }
                        entry.name == "records.json" ->
                            recordsJson = JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                        entry.name.startsWith("invoices/") -> {
                            val id = entry.name.removePrefix("invoices/").removeSuffix(".jpg")
                            if (id.isNotBlank()) invoices += id to zip.readBytes()
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        }
        require(manifestOk && recordsJson != null) { "不是有效的油迹备份文件" }

        val entities = recordsJson!!.getJSONArray("records").let { array ->
            (0 until array.length()).map { index -> array.getJSONObject(index).toEntity() }
        }

        // 整库替换：先清空数据库与本地发票文件，再写入备份内容
        dao.deleteAll()
        files.clearAll()
        invoices.forEach { (id, bytes) -> runCatching { files.save(id, bytes) } }
        dao.upsertAll(entities)
        entities.size
    }
}

private fun ZipOutputStream.writeEntry(name: String, bytes: ByteArray) {
    putNextEntry(ZipEntry(name))
    write(bytes)
    closeEntry()
}

private fun RecordEntity.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("vehicleType", vehicleType)
    .put("fueledAt", fueledAt)
    .put("station", station)
    .put("odometer", odometer)
    .put("energyType", energyType)
    .put("volume", volume)
    .put("energyKwh", energyKwh)
    .put("unitPrice", unitPrice ?: JSONObject.NULL)
    .put("totalAmount", totalAmount ?: JSONObject.NULL)
    .put("chargeMode", chargeMode ?: JSONObject.NULL)
    .put("note", note)
    .put("invoiceId", invoiceId ?: JSONObject.NULL)
    .put("invoiceMime", invoiceMime ?: JSONObject.NULL)
    .put("invoiceSize", invoiceSize ?: JSONObject.NULL)
    .put("invoiceName", invoiceName ?: JSONObject.NULL)
    .put("createdAt", createdAt)
    .put("updatedAt", updatedAt)

private fun JSONObject.toEntity(): RecordEntity {
    val id = optString("id").trim().ifBlank { UUID.randomUUID().toString() }
    val fueledAt = optLong("fueledAt")
    require(fueledAt > 0) { "备份中存在无效的补能时间" }
    val odometer = optDouble("odometer")
    require(!odometer.isNaN() && odometer >= 0) { "备份中存在无效的里程读数" }
    val energy = if (has("volume") && !isNull("volume")) optDouble("volume") else 0.0
    val energyKwh = if (has("energyKwh") && !isNull("energyKwh")) optDouble("energyKwh") else 0.0
    fun optionalString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).ifBlank { null } else null
    fun optionalDouble(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null
    fun optionalLong(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key).takeIf { it > 0 } else null
    return RecordEntity(
        id = id,
        vehicleType = VehicleType.fromKey(optString("vehicleType")).name,
        fueledAt = fueledAt,
        station = optString("station"),
        odometer = odometer,
        energyType = EnergyType.fromKey(optString("energyType")).name,
        volume = energy,
        energyKwh = energyKwh,
        unitPrice = optionalDouble("unitPrice"),
        totalAmount = optionalDouble("totalAmount"),
        chargeMode = optionalString("chargeMode")?.let { ChargeMode.fromKey(it).name },
        note = optString("note"),
        invoiceId = optionalString("invoiceId"),
        invoiceMime = optionalString("invoiceMime") ?: "image/jpeg",
        invoiceSize = optionalLong("invoiceSize"),
        invoiceName = optionalString("invoiceName") ?: "发票.jpg",
        createdAt = optLong("createdAt", fueledAt),
        updatedAt = optLong("updatedAt", fueledAt)
    )
}
