package com.youji.fuellog.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.youji.fuellog.domain.ThemePref
import com.youji.fuellog.domain.VehicleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "youji_prefs")

/** 地图服务提供方：定位与站点搜索使用，Token 由用户在「我的」中手动配置。 */
enum class MapProvider(val label: String) {
    NONE("不使用"),
    AMAP("高德"),
    TIANDITU("天地图");

    companion object {
        fun fromKey(key: String?): MapProvider =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: NONE
    }
}

data class MapConfig(val provider: MapProvider = MapProvider.NONE, val token: String = "")

fun MapConfig.configured(): Boolean = provider != MapProvider.NONE && token.isNotBlank()

class UserPreferences(private val context: Context) {
    private val vehicleKey = stringPreferencesKey("vehicle_type")
    private val themeKey = stringPreferencesKey("theme_pref")
    private val mapProviderKey = stringPreferencesKey("map_provider")
    private val mapTokenKey = stringPreferencesKey("map_token")

    val vehicleType: Flow<VehicleType> = context.dataStore.data.map {
        VehicleType.fromKey(it[vehicleKey])
    }

    val themePref: Flow<ThemePref> = context.dataStore.data.map {
        ThemePref.fromKey(it[themeKey])
    }

    val mapConfig: Flow<MapConfig> = context.dataStore.data.map {
        MapConfig(
            provider = MapProvider.fromKey(it[mapProviderKey]),
            token = it[mapTokenKey].orEmpty().trim()
        )
    }

    suspend fun setVehicleType(type: VehicleType) {
        context.dataStore.edit { it[vehicleKey] = type.name }
    }

    suspend fun setThemePref(pref: ThemePref) {
        context.dataStore.edit { it[themeKey] = pref.name }
    }

    suspend fun setMapConfig(provider: MapProvider, token: String) {
        context.dataStore.edit {
            it[mapProviderKey] = provider.name
            it[mapTokenKey] = token.trim()
        }
    }
}
