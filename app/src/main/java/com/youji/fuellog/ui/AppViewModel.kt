package com.youji.fuellog.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.youji.fuellog.YoujiApplication
import com.youji.fuellog.data.AuthProvider
import com.youji.fuellog.data.AuthUser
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
import com.youji.fuellog.domain.Vehicle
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

data class AppUiState(
    val vehicleType: VehicleType = VehicleType.FUEL,
    val vehicles: List<Vehicle> = emptyList(),
    val activeVehicle: Vehicle? = null,
    val session: AuthUser? = null,
    val snapshot: Snapshot = Snapshot(),
    val themePref: ThemePref = ThemePref.PAPER,
    val mapConfig: MapConfig = MapConfig(),
    val loading: Boolean = true,
    val authResolved: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as YoujiApplication).container
    private val repository = container.repository
    private val preferences = container.preferences
    private val accountService = container.accountService
    val updateService = container.updateService

    private val seeded = MutableStateFlow(false)
    private val themePref = preferences.themePref.stateIn(
        viewModelScope, SharingStarted.Eagerly, ThemePref.PAPER
    )
    private val mapConfig = preferences.mapConfig.stateIn(
        viewModelScope, SharingStarted.Eagerly, MapConfig()
    )
    private val session = preferences.session.stateIn(
        viewModelScope, SharingStarted.Eagerly, null as AuthUser?
    )

    /** 会话是否已从本地恢复（用于避免登录页闪烁）。 */
    val authResolved: StateFlow<Boolean> = preferences.session
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val vehicles: StateFlow<List<Vehicle>> = seeded
        .flatMapLatest { ready ->
            if (!ready) kotlinx.coroutines.flow.flowOf(emptyList())
            else repository.observeVehicles()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val activeVehicleId = preferences.activeVehicleId.stateIn(
        viewModelScope, SharingStarted.Eagerly, null as String?
    )

    private val legacyVehicleType = preferences.vehicleType.stateIn(
        viewModelScope, SharingStarted.Eagerly, VehicleType.FUEL
    )

    /** 当前激活车辆：优先记住的 id，其次沿用旧版车型偏好，最后取第一辆。 */
    private val activeVehicle: StateFlow<Vehicle?> = combine(
        vehicles, activeVehicleId, legacyVehicleType
    ) { list, savedId, legacyType ->
        list.firstOrNull { it.id == savedId }
            ?: list.firstOrNull { it.type == legacyType }
            ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val records: StateFlow<List<FuelRecord>> = seeded
        .flatMapLatest { ready ->
            if (!ready) kotlinx.coroutines.flow.flowOf(emptyList())
            else activeVehicle.flatMapLatest { vehicle ->
                if (vehicle == null) kotlinx.coroutines.flow.flowOf(emptyList())
                else repository.observe(vehicle.id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<AppUiState> = combine(
        combine(seeded, vehicles, activeVehicle, records, themePref) { ready, cars, active, list, theme ->
            Quintet(ready, cars, active, list, theme)
        },
        session, mapConfig, authResolved
    ) { core, user, map, resolved ->
        AppUiState(
            vehicleType = core.active?.type ?: VehicleType.FUEL,
            vehicles = core.vehicles,
            activeVehicle = core.active,
            session = user,
            snapshot = Calculator.calculate(core.records, core.active?.type ?: VehicleType.FUEL),
            themePref = core.theme,
            mapConfig = map,
            loading = !core.ready,
            authResolved = resolved
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())

    private data class Quintet(
        val ready: Boolean,
        val vehicles: List<Vehicle>,
        val active: Vehicle?,
        val records: List<FuelRecord>,
        val theme: ThemePref
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { com.youji.fuellog.data.seedFreshInstall(repository as com.youji.fuellog.data.LocalFuelRepository, container.database.vehicleDao()) }
            seeded.value = true
        }
    }

    // ---- 账号 ----

    fun signIn(provider: AuthProvider, onDone: (Result<AuthUser>) -> Unit) {
        viewModelScope.launch {
            val result = accountService.authorize(provider)
            if (result.isSuccess) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        repository.claimVehicles(result.getOrThrow().openId)
                    }
                }
            }
            onDone(result)
        }
    }

    fun signInGuest() {
        viewModelScope.launch {
            preferences.setSession(
                AuthUser(
                    provider = AuthProvider.GUEST,
                    openId = "guest",
                    nickname = "游客模式",
                    authorizedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun signOut() {
        viewModelScope.launch { accountService.signOut() }
    }

    // ---- 车辆 ----

    fun selectVehicle(id: String) {
        viewModelScope.launch { preferences.setActiveVehicleId(id) }
    }

    fun addVehicle(name: String, type: VehicleType, onDone: (Vehicle) -> Unit = {}) {
        viewModelScope.launch {
            val vehicle = repository.addVehicle(name, type, session.value?.openId)
            preferences.setActiveVehicleId(vehicle.id)
            onDone(vehicle)
        }
    }

    fun renameVehicle(id: String, name: String) {
        viewModelScope.launch(Dispatchers.IO) { runCatching { repository.renameVehicle(id, name) } }
    }

    /** 删除车辆及其全部记录与发票；至少保留一辆。 */
    fun deleteVehicle(id: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = vehicles.value.size
            if (count <= 1) {
                onResult(false)
                return@launch
            }
            runCatching { repository.deleteVehicle(id) }
            if (activeVehicle.value?.id == id) {
                val next = vehicles.value.firstOrNull { it.id != id }?.id
                preferences.setActiveVehicleId(next)
            }
            onResult(true)
        }
    }

    // ---- 偏好 ----

    fun setThemePref(pref: ThemePref) {
        viewModelScope.launch { preferences.setThemePref(pref) }
    }

    fun setMapConfig(provider: MapProvider, token: String) {
        viewModelScope.launch { preferences.setMapConfig(provider, token) }
    }

    // ---- 记录 ----

    suspend fun saveRecord(
        id: String?,
        vehicle: Vehicle?,
        draft: FuelRecordDraft,
        image: ImageMutation
    ): Result<FuelRecord> = withContext(Dispatchers.IO) {
        if (vehicle == null) {
            Result.failure(IllegalStateException("当前没有可用车辆"))
        } else {
            runCatching { repository.save(id, vehicle, draft, image) }
        }
    }

    suspend fun deleteRecord(id: String) {
        withContext(Dispatchers.IO) { repository.delete(id) }
    }

    suspend fun deleteRecordSuspend(id: String) = deleteRecord(id)

    fun resetDemo() {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.resetDemo(vehicle) }
        }
    }

    fun clearCurrent() {
        val vehicle = activeVehicle.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.clear(vehicle.id) }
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

    /** 备份全部车辆、记录与发票到用户选择的文件。 */
    suspend fun exportBackup(uri: android.net.Uri): Result<Int> = withContext(Dispatchers.IO) {
        container.backupService.exportTo(uri)
    }

    /** 从备份文件恢复（整库替换，覆盖所有车辆）。 */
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

/** 待补全发票的轻量描述。 */
data class PendingInvoice(val id: String, val capturedAt: Long)
