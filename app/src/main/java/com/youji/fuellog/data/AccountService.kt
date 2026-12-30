package com.youji.fuellog.data

import com.youji.fuellog.domain.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

/**
 * 第三方登录渠道。当前版本使用本地模拟授权生成会话（为云同步做准备），
 * 接入真实 OAuth / 后端时只需替换 AccountService 实现，UI 与数据层不变。
 */
enum class AuthProvider(val label: String, val defaultNickname: String, val shortMark: String) {
    WECHAT("微信", "微信用户", "微"),
    QQ("QQ", "QQ用户", "Q"),
    HUAWEI("华为账号", "华为用户", "华"),
    APPLE("Apple", "Apple用户", "A"),
    GUEST("游客", "游客", "客");

    companion object {
        fun fromKey(key: String?): AuthProvider =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: GUEST
    }
}

/** 已登录的第三方账号会话。 */
data class AuthUser(
    val provider: AuthProvider,
    val openId: String,
    val nickname: String,
    val authorizedAt: Long
) {
    val isGuest: Boolean get() = provider == AuthProvider.GUEST
}

/**
 * 账号服务契约：授权登录 / 恢复会话 / 退出。
 * 当前实现为本地模拟授权；接入真实第三方 SDK 或自有后端时实现此接口即可。
 */
interface AccountService {
    /** 发起第三方授权，成功返回会话用户。 */
    suspend fun authorize(provider: AuthProvider): Result<AuthUser>

    /** 退出登录，清除本地会话。 */
    suspend fun signOut()
}

/**
 * 本地模拟实现：不发起网络请求，生成稳定的本地身份。
 * 登录后会把本地车辆认领到该账号（ownerId），为多端同步做数据准备。
 */
class MockAccountService(private val preferences: UserPreferences) : AccountService {

    private val authorized = MutableStateFlow<AuthUser?>(null)

    /** 会话状态流：由 DataStore 持久化，冷启动自动恢复。 */
    val session: Flow<AuthUser?> get() = preferences.session

    override suspend fun authorize(provider: AuthProvider): Result<AuthUser> = runCatching {
        require(provider != AuthProvider.GUEST) { "游客模式无需授权" }
        val suffix = (1000..9999).random()
        val user = AuthUser(
            provider = provider,
            openId = "${provider.name.lowercase()}_${UUID.randomUUID().toString().take(8)}",
            nickname = "${provider.defaultNickname}$suffix",
            authorizedAt = System.currentTimeMillis()
        )
        preferences.setSession(user)
        authorized.value = user
        user
    }

    override suspend fun signOut() {
        preferences.clearSession()
        authorized.value = null
    }
}

/** 登录后把本地车辆归属到当前账号；游客/未登录创建的车辆也会被认领。 */
suspend fun claimVehiclesTo(dao: VehicleDao, ownerId: String) {
    dao.getAllRaw().forEach { vehicle ->
        if (vehicle.ownerId != ownerId) {
            dao.renameAndClaim(vehicle.id, vehicle.name, ownerId)
        }
    }
}

/** 便捷构造：新车辆。 */
suspend fun VehicleDao.addVehicle(name: String, type: VehicleType, ownerId: String?): VehicleEntity {
    val vehicle = newVehicleEntity(name, type, ownerId, System.currentTimeMillis())
    upsert(vehicle)
    return vehicle
}
