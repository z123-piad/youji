package com.youji.fuellog.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import org.json.JSONObject

/** 附近站点推荐结果；distanceMeters 为高德返回的直线距离，天地图不提供。 */
data class PoiSuggestion(val name: String, val distanceMeters: Int? = null) {
    val displayName: String
        get() = if (distanceMeters != null && distanceMeters > 0) {
            val text = if (distanceMeters >= 1000) {
                String.format(Locale.CHINA, "%.1f km", distanceMeters / 1000.0)
            } else "$distanceMeters m"
            "$name · $text"
        } else name
}

sealed interface LocateOutcome {
    data object NotConfigured : LocateOutcome
    data class Failed(val message: String) : LocateOutcome
    data class Success(val address: String, val pois: List<PoiSuggestion>) : LocateOutcome
}

/**
 * 系统定位：使用 LocationManager（不引入 Play Services 依赖），
 * 优先网络定位，超时后回退到最后已知位置。
 */
class LocationService(private val context: Context) {
    data class Fix(val latitude: Double, val longitude: Double, val accuracy: Float, val time: Long)

    private val manager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun enabledProviders(): List<String> =
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

    fun lastKnown(): Fix? =
        (enabledProviders() + LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.toFix()

    @SuppressLint("MissingPermission")
    suspend fun current(timeoutMs: Long = 12_000): Fix? {
        if (!hasPermission()) return null
        val providers = enabledProviders()
        if (providers.isEmpty()) return lastKnown()
        val provider = when {
            LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
            else -> providers.first()
        }
        val fresh = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Fix?> { cont ->
                val done = AtomicBoolean(false)
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (done.compareAndSet(false, true)) {
                            runCatching { manager.removeUpdates(this) }
                            cont.resume(location.toFix())
                        }
                    }

                    override fun onProviderEnabled(provider: String) {}

                    override fun onProviderDisabled(provider: String) {}
                }
                cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                runCatching {
                    if (Build.VERSION.SDK_INT >= 30) {
                        manager.getCurrentLocation(provider, null, { it.run() }, listener::onLocationChanged)
                    } else {
                        @Suppress("DEPRECATION")
                        manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    }
                }.onFailure {
                    if (done.compareAndSet(false, true)) cont.resume(lastKnown())
                }
            }
        }
        return fresh ?: lastKnown()
    }
}

private fun Location.toFix(): LocationService.Fix =
    LocationService.Fix(latitude, longitude, accuracy, time)

/**
 * 地理编码与站点搜索客户端：仅使用 JDK HttpURLConnection + org.json，不引入额外依赖。
 * 高德：restapi.amap.com（Web 服务 Key）；天地图：api.tianditu.gov.cn（服务端 Token）。
 */
object GeoClient {
    private const val TIMEOUT_MS = 8_000

    /** 坐标 → 地址文本；失败返回 null。 */
    fun reverse(provider: MapProvider, token: String, lat: Double, lon: Double): String? = when (provider) {
        MapProvider.AMAP -> amapReverse(token, lat, lon)
        MapProvider.TIANDITU -> tdtReverse(token, lat, lon)
        MapProvider.NONE -> null
    }

    /** 关键字周边搜索，返回站点名称建议。 */
    fun nearby(
        provider: MapProvider,
        token: String,
        lat: Double,
        lon: Double,
        keyword: String
    ): List<PoiSuggestion> = when (provider) {
        MapProvider.AMAP -> amapNearby(token, lat, lon, keyword)
        MapProvider.TIANDITU -> tdtNearby(token, lat, lon, keyword)
        MapProvider.NONE -> emptyList()
    }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("User-Agent", "YoujiFuelLog/1.2")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("HTTP $code")
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun amapReverse(token: String, lat: Double, lon: Double): String? {
        val location = String.format(Locale.US, "%.6f,%.6f", lon, lat)
        val url = "https://restapi.amap.com/v3/geocode/regeo?key=${enc(token)}&location=${enc(location)}"
        val json = JSONObject(httpGet(url))
        if (json.optString("status") != "1") return null
        return json.optJSONObject("regeocode")
            ?.optString("formattedAddress")
            ?.takeIf { it.isNotBlank() }
    }

    private fun tdtReverse(token: String, lat: Double, lon: Double): String? {
        val post = """{"lon":$lon,"lat":$lat,"ver":1}"""
        val url = "https://api.tianditu.gov.cn/geocoder?postStr=${enc(post)}&type=geocode&tk=${enc(token)}"
        val json = JSONObject(httpGet(url))
        if (json.optString("status") != "0") return null
        return json.optJSONObject("result")
            ?.optString("formatted_address")
            ?.takeIf { it.isNotBlank() }
    }

    private fun amapNearby(token: String, lat: Double, lon: Double, keyword: String): List<PoiSuggestion> {
        val location = String.format(Locale.US, "%.6f,%.6f", lon, lat)
        val url = "https://restapi.amap.com/v3/place/around?key=${enc(token)}" +
            "&location=${enc(location)}&keywords=${enc(keyword)}&radius=3000&offset=10&page=1"
        val json = JSONObject(httpGet(url))
        if (json.optString("status") != "1") return emptyList()
        val pois = json.optJSONArray("pois") ?: return emptyList()
        return (0 until pois.length()).mapNotNull { index ->
            val poi = pois.optJSONObject(index) ?: return@mapNotNull null
            val name = poi.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PoiSuggestion(name, poi.optString("distance").toIntOrNull())
        }
    }

    private fun tdtNearby(token: String, lat: Double, lon: Double, keyword: String): List<PoiSuggestion> {
        // 约 5km x 4km 的搜索框，覆盖日常通勤半径
        val dLon = 0.045
        val dLat = 0.036
        val bound = String.format(Locale.US, "%.6f,%.6f,%.6f,%.6f", lon - dLon, lat - dLat, lon + dLon, lat + dLat)
        val post = """{"keyWord":${JSONObject.quote(keyword)},"mapBound":"$bound","queryType":"1","start":"0","count":"10"}"""
        val url = "https://api.tianditu.gov.cn/v2/search?postStr=${enc(post)}&type=query&tk=${enc(token)}"
        val json = JSONObject(httpGet(url))
        val pois = json.optJSONArray("pois") ?: return emptyList()
        return (0 until pois.length()).mapNotNull { index ->
            val poi = pois.optJSONObject(index) ?: return@mapNotNull null
            val name = poi.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PoiSuggestion(name)
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
