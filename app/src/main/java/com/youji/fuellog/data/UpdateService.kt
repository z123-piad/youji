package com.youji.fuellog.data

import com.youji.fuellog.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateResult {
    val currentVersion: String

    data class NotConfigured(override val currentVersion: String) : UpdateResult
    data class UpToDate(override val currentVersion: String, val latestVersion: String) : UpdateResult
    data class Available(
        override val currentVersion: String,
        val version: String,
        val downloadUrl: String,
        val notes: String,
        val force: Boolean
    ) : UpdateResult

    data class Error(override val currentVersion: String, val message: String) : UpdateResult
}

/**
 * 应用在线更新预留接口。
 *
 * 清单 JSON 契约：
 * { "version": "1.2.0", "downloadUrl": "https://...", "notes": "...", "force": false }
 *
 * 默认 manifestUrl 为空，此时不发起任何网络请求。
 * 未来配置地址时需要同时在 AndroidManifest 中声明 INTERNET 权限。
 */
class UpdateService(private val manifestUrl: String? = null) {
    val currentVersion: String = BuildConfig.VERSION_NAME

    suspend fun checkForUpdate(): UpdateResult = withContext(Dispatchers.IO) {
        if (manifestUrl.isNullOrBlank()) {
            return@withContext UpdateResult.NotConfigured(currentVersion)
        }
        runCatching {
            val connection = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("更新服务返回异常（$code）")
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val version = json.optString("version").trim()
                val downloadUrl = json.optString("downloadUrl").trim()
                if (version.isEmpty() || downloadUrl.isEmpty()) {
                    throw IllegalStateException("更新清单格式不正确")
                }
                if (compareVersions(version, currentVersion) > 0) {
                    UpdateResult.Available(
                        currentVersion = currentVersion,
                        version = version,
                        downloadUrl = downloadUrl,
                        notes = json.optString("notes"),
                        force = json.optBoolean("force", false)
                    )
                } else {
                    UpdateResult.UpToDate(currentVersion = currentVersion, latestVersion = version)
                }
            } finally {
                connection.disconnect()
            }
        }.getOrElse { error ->
            UpdateResult.Error(
                currentVersion = currentVersion,
                message = error.message ?: "检查更新失败，请稍后重试"
            )
        }
    }

    companion object {
        fun compareVersions(a: String, b: String): Int {
            val pa = a.removePrefix("v").removePrefix("V").split(".")
            val pb = b.removePrefix("v").removePrefix("V").split(".")
            val length = maxOf(pa.size, pb.size)
            for (i in 0 until length) {
                val x = pa.getOrNull(i)?.toIntOrNull() ?: 0
                val y = pb.getOrNull(i)?.toIntOrNull() ?: 0
                if (x != y) return if (x > y) 1 else -1
            }
            return 0
        }
    }
}
