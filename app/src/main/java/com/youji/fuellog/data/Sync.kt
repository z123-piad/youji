package com.youji.fuellog.data

import com.youji.fuellog.domain.FuelRecord

/**
 * 云备份与同步预留契约。当前版本注入 DisabledSyncAdapter，
 * 不读取、不上传任何数据。
 */
data class FuelSnapshot(
    val schemaVersion: Int = 1,
    val generatedAt: Long,
    val records: List<FuelRecord>
)

data class PullResult(val snapshot: FuelSnapshot, val cursor: String?)
data class PushResult(val cursor: String?, val acceptedRecordIds: List<String>)

interface FuelSyncAdapter {
    val provider: String
    suspend fun pull(cursor: String?): PullResult
    suspend fun push(snapshot: FuelSnapshot, cursor: String?): PushResult
}

class SyncNotConfiguredException : Exception("云同步服务尚未配置")

class DisabledSyncAdapter : FuelSyncAdapter {
    override val provider: String = "local"
    override suspend fun pull(cursor: String?): PullResult = throw SyncNotConfiguredException()
    override suspend fun push(snapshot: FuelSnapshot, cursor: String?): PushResult = throw SyncNotConfiguredException()
}

sealed interface SyncStatus {
    data object NotConfigured : SyncStatus
    data class Synced(val at: Long) : SyncStatus
    data class Failed(val message: String) : SyncStatus
}

class SyncService(
    private val repository: FuelRepository,
    private val adapter: FuelSyncAdapter = DisabledSyncAdapter()
) {
    suspend fun syncNow(vehicleType: com.youji.fuellog.domain.VehicleType): SyncStatus {
        return try {
            val snapshot = FuelSnapshot(
                generatedAt = System.currentTimeMillis(),
                records = repository.observe(vehicleType).let { _ -> emptyList() }
            )
            val result = adapter.push(snapshot, null)
            SyncStatus.Synced(System.currentTimeMillis())
        } catch (_: SyncNotConfiguredException) {
            SyncStatus.NotConfigured
        } catch (error: Throwable) {
            SyncStatus.Failed(error.message ?: "同步失败")
        }
    }
}
