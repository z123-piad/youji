package com.youji.fuellog.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youji.fuellog.YoujiApplication
import com.youji.fuellog.data.ImageMutation
import com.youji.fuellog.data.MapConfig
import com.youji.fuellog.data.MapProvider
import com.youji.fuellog.data.UpdateResult
import com.youji.fuellog.data.configured
import com.youji.fuellog.domain.Calculator
import com.youji.fuellog.domain.FuelRecord
import com.youji.fuellog.domain.FuelRecordDraft
import com.youji.fuellog.domain.Snapshot
import com.youji.fuellog.domain.ThemePref
import com.youji.fuellog.domain.VehicleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 待补全发票的轻量描述。 */
data class PendingInvoice(val id: String, val capturedAt: Long)

data class AppUiState(
    val vehicleType: VehicleType = VehicleType.FUEL,
    val snapshot: Snapshot = Snapshot(),
    val themePref: ThemePref = ThemePref.PAPER,
    val mapConfig: MapConfig = MapConfig(),
    val loading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as YoujiApplication).container
    private val repository = container.repository
    private val preferences = container.preferences
    val updateService = container.updateService

    private val seeded = MutableStateFlow(false)
    private val vehicleType = preferences.vehicleType.stateIn(
        viewModelScope, SharingStarted.Eagerly, VehicleType.FUEL
    )
    private val themePref = preferences.themePref.stateIn(
        viewModelScope, SharingStarted.Eagerly, ThemePref.PAPER
    )
    private val mapConfig = preferences.mapConfig.stateIn(
        viewModelScope, SharingStarted.Eagerly, MapConfig()
    )

    private val records: StateFlow<List<FuelRecord>> = seeded
        .flatMapLatest { ready ->
            if (!ready) kotlinx.coroutines.flow.flowOf(emptyList())
            else vehicleType.flatMapLatest { type -> repository.observe(type) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<AppUiState> = combine(
        seeded, vehicleType, records, themePref, mapConfig
    ) { ready, type, list, theme, map ->
        AppUiState(
            vehicleType = type,
            snapshot = Calculator.calculate(list, type),
            themePref = theme,
            mapConfig = map,
            loading = !ready
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.seedAllIfFresh() }
            seeded.value = true
        }
    }

    fun setVehicleType(type: VehicleType) {
        if (type == vehicleType.value) return
        viewModelScope.launch {
            preferences.setVehicleType(type)
            withContext(Dispatchers.IO) { runCatching { repository.seedDemoIfEmpty(type) } }
        }
    }

    fun setThemePref(pref: ThemePref) {
        viewModelScope.launch { preferences.setThemePref(pref) }
    }

    fun setMapConfig(provider: MapProvider, token: String) {
        viewModelScope.launch { preferences.setMapConfig(provider, token) }
    }

    suspend fun saveRecord(
        id: String?,
        vehicleType: VehicleType,
        draft: FuelRecordDraft,
        image: ImageMutation
    ): Result<FuelRecord> = withContext(Dispatchers.IO) {
        runCatching { repository.save(id, vehicleType, draft, image) }
    }

    suspend fun deleteRecord(id: String) {
        withContext(Dispatchers.IO) { repository.delete(id) }
    }

    suspend fun deleteRecordSuspend(id: String) = deleteRecord(id)

    fun resetDemo() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.resetDemo(vehicleType.value) }
        }
    }

    fun clearCurrent() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.clear(vehicleType.value) }
        }
    }

    suspend fun getRecord(id: String): FuelRecord? = withContext(Dispatchers.IO) {
        repository.get(id)
    }

    fun invoiceBytes(invoiceId: String?): ByteArray? =
        invoiceId?.let { repository.invoiceBytes(it) }

    fun invoiceFile(invoiceId: String?): File? =
        invoiceId?.let { repository.invoiceFile(it) }

    suspend fun checkForUpdate(): UpdateResult = updateService.checkForUpdate()

    val locationService: com.youji.fuellog.data.LocationService get() = container.locationService

    /** 定位并推荐附近站点；未配置地图服务时返回 NotConfigured。 */
    suspend fun locate(energyType: com.youji.fuellog.domain.EnergyType): com.youji.fuellog.data.LocateOutcome =
        withContext(Dispatchers.IO) {
            val config = mapConfig.value
            if (!config.configured()) return@withContext com.youji.fuellog.data.LocateOutcome.NotConfigured
            if (!container.locationService.hasPermission()) {
                return@withContext com.youji.fuellog.data.LocateOutcome.Failed("未授予定位权限")
            }
            val fix = container.locationService.current()
                ?: return@withContext com.youji.fuellog.data.LocateOutcome.Failed("未能获取位置，请检查定位服务是否开启")
            val address = runCatching {
                com.youji.fuellog.data.GeoClient.reverse(config.provider, config.token, fix.latitude, fix.longitude)
            }.getOrNull()
            val keyword = if (energyType == com.youji.fuellog.domain.EnergyType.ELECTRIC) "充电站" else "加油站"
            val pois = runCatching {
                com.youji.fuellog.data.GeoClient.nearby(config.provider, config.token, fix.latitude, fix.longitude, keyword)
            }.getOrDefault(emptyList())
            if (address == null && pois.isEmpty()) {
                com.youji.fuellog.data.LocateOutcome.Failed("定位成功，但在线查询失败，请检查 Token 与网络")
            } else {
                val fallback = String.format(java.util.Locale.US, "当前位置 %.4f, %.4f", fix.latitude, fix.longitude)
                com.youji.fuellog.data.LocateOutcome.Success(address ?: fallback, pois)
            }
        }

    /** 备份全部车型记录与发票到用户选择的文件。 */
    suspend fun exportBackup(uri: android.net.Uri): Result<Int> = withContext(Dispatchers.IO) {
        container.backupService.exportTo(uri)
    }

    /** 从备份文件恢复（整库替换，覆盖所有车型）。 */
    suspend fun importBackup(uri: android.net.Uri): Result<Int> = withContext(Dispatchers.IO) {
        container.backupService.importFrom(uri)
    }

    val backupService: com.youji.fuellog.data.BackupService get() = container.backupService

    /** 待补全发票列表（先拍照、后补数据的流程）。 */
    val pendingInvoices: StateFlow<List<PendingInvoice>> = container.files.pendingFlow()
        .map { ids ->
            ids.mapNotNull { id ->
                container.files.pendingFile(id)?.let { PendingInvoice(id, it.lastModified()) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun savePendingInvoice(bytes: ByteArray) {
        viewModelScope.launch(Dispatchers.IO) { container.files.savePending(bytes) }
    }

    fun deletePendingInvoice(id: String) {
        viewModelScope.launch(Dispatchers.IO) { container.files.deletePending(id) }
    }

    fun pendingBytes(id: String): ByteArray? = container.files.readPending(id)
}
