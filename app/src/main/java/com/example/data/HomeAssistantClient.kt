package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

class HomeAssistantClient(private val context: Context) {

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(3000, TimeUnit.MILLISECONDS)
        .writeTimeout(3000, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    suspend fun probeEndpoint(
        rawUrl: String,
        token: String,
        isLocal: Boolean
    ): EndpointTestResult = withContext(Dispatchers.IO) {
        val cleanUrl = ConfigStore.normalizeUrl(rawUrl)
        if (cleanUrl.isBlank()) {
            return@withContext EndpointTestResult(
                url = cleanUrl,
                isLocal = isLocal,
                success = false,
                message = "Adres girilmemiş."
            )
        }
        val startMs = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url("$cleanUrl/api/")
                .header("Authorization", "Bearer ${token.trim()}")
                .header("Content-Type", "application/json")
                .get()
                .build()

            val client = if (isLocal) probeClient else apiClient
            client.newCall(request).execute().use { response ->
                val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                when {
                    response.isSuccessful -> EndpointTestResult(
                        url = cleanUrl,
                        isLocal = isLocal,
                        success = true,
                        latencyMs = elapsed,
                        httpCode = response.code,
                        message = "Bağlantı başarılı (${elapsed} ms)"
                    )
                    response.code == 401 -> EndpointTestResult(
                        url = cleanUrl,
                        isLocal = isLocal,
                        success = false,
                        latencyMs = elapsed,
                        httpCode = 401,
                        message = "API Token geçersiz veya reddedildi (HTTP 401)."
                    )
                    else -> EndpointTestResult(
                        url = cleanUrl,
                        isLocal = isLocal,
                        success = false,
                        latencyMs = elapsed,
                        httpCode = response.code,
                        message = "Sunucu beklenmeyen yanıt verdi (HTTP ${response.code})."
                    )
                }
            }
        } catch (e: Exception) {
            EndpointTestResult(
                url = cleanUrl,
                isLocal = isLocal,
                success = false,
                message = mapExceptionToTurkish(e, isLocal)
            )
        }
    }

    suspend fun testBothEndpoints(
        localUrl: String,
        remoteUrl: String,
        token: String
    ): ConnectionTestSummary = withContext(Dispatchers.IO) {
        val wifi = isOnWifi()
        val localRes = if (localUrl.isNotBlank()) {
            probeEndpoint(localUrl, token, isLocal = true)
        } else null
        val remoteRes = if (remoteUrl.isNotBlank()) {
            probeEndpoint(remoteUrl, token, isLocal = false)
        } else null
        ConnectionTestSummary(
            isOnWifi = wifi,
            localResult = localRes,
            remoteResult = remoteRes
        )
    }

    suspend fun resolveRoute(config: ConnectionConfig): HaConnectionState =
        withContext(Dispatchers.IO) {
            val wifi = isOnWifi()
            val local = ConfigStore.normalizeUrl(config.localUrl)
            val remote = ConfigStore.normalizeUrl(config.remoteUrl)
            val token = config.apiToken.trim()
            val attempted = mutableListOf<String>()

            if (token.isBlank() || (local.isBlank() && remote.isBlank())) {
                return@withContext HaConnectionState.Error(
                    message = "Bağlantı bilgileri eksik. Lütfen kurulumu tamamlayın.",
                    isOnWifi = wifi
                )
            }

            // Build priority list based on routing preference + live Wi-Fi status
            val candidates: List<Pair<String, ActiveRoute>> = when (config.routingPreference) {
                RoutingPreference.LOCAL_ONLY -> listOfNotNull(
                    local.takeIf { it.isNotBlank() }?.let { it to ActiveRoute.LOCAL_WIFI }
                )
                RoutingPreference.REMOTE_ONLY -> listOfNotNull(
                    remote.takeIf { it.isNotBlank() }?.let { it to ActiveRoute.REMOTE_NABU_CASA }
                )
                RoutingPreference.AUTO -> buildList {
                    if (wifi) {
                        if (local.isNotBlank()) add(local to ActiveRoute.LOCAL_WIFI)
                        if (remote.isNotBlank()) add(remote to ActiveRoute.REMOTE_NABU_CASA)
                    } else {
                        if (remote.isNotBlank()) add(remote to ActiveRoute.REMOTE_NABU_CASA)
                        if (local.isNotBlank()) add(local to ActiveRoute.LOCAL_WIFI)
                    }
                }
            }

            if (candidates.isEmpty()) {
                return@withContext HaConnectionState.Error(
                    message = "Seçili bağlantı modu için kayıtlı bir adres bulunamadı.",
                    isOnWifi = wifi
                )
            }

            var lastFailure: EndpointTestResult? = null
            for ((url, route) in candidates) {
                attempted.add(url)
                val probe = probeEndpoint(
                    rawUrl = url,
                    token = token,
                    isLocal = route == ActiveRoute.LOCAL_WIFI
                )
                if (probe.success) {
                    val info = fetchServerInfo(url, token)
                    return@withContext HaConnectionState.Connected(
                        route = route,
                        activeUrl = url,
                        latencyMs = probe.latencyMs ?: 1L,
                        serverInfo = info
                    )
                }
                lastFailure = probe
                // Stop immediately on 401 unauthorized - token itself is wrong
                if (probe.httpCode == 401) {
                    return@withContext HaConnectionState.Error(
                        message = probe.message,
                        httpCode = 401,
                        isOnWifi = wifi,
                        attemptedUrls = attempted
                    )
                }
            }

            HaConnectionState.Error(
                message = lastFailure?.message
                    ?: "Home Assistant sunucusuna ulaşılamadı.",
                httpCode = lastFailure?.httpCode,
                isOnWifi = wifi,
                attemptedUrls = attempted
            )
        }

    suspend fun fetchServerInfo(baseUrl: String, token: String): HaServerInfo =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${ConfigStore.normalizeUrl(baseUrl)}/api/config")
                    .header("Authorization", "Bearer ${token.trim()}")
                    .get()
                    .build()

                apiClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext HaServerInfo()
                    val body = response.body?.string() ?: return@withContext HaServerInfo()
                    val json = JSONObject(body)
                    val unitSystem = json.optJSONObject("unit_system")
                    HaServerInfo(
                        locationName = json.optString("location_name", "Evim").ifBlank { "Evim" },
                        version = json.optString("version", ""),
                        temperatureUnit = unitSystem?.optString("temperature", "°C") ?: "°C",
                        timeZone = json.optString("time_zone", "")
                    )
                }
            } catch (_: Exception) {
                HaServerInfo()
            }
        }

    suspend fun fetchStates(baseUrl: String, token: String): Result<List<HaEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("${ConfigStore.normalizeUrl(baseUrl)}/api/states")
                    .header("Authorization", "Bearer ${token.trim()}")
                    .get()
                    .build()

                apiClient.newCall(request).execute().use { response ->
                    if (response.code == 401) {
                        return@withContext Result.failure(
                            IOException("API Token geçersiz (HTTP 401).")
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IOException("Durumlar alınamadı (HTTP ${response.code}).")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val array = JSONArray(body)
                    val entities = ArrayList<HaEntity>(array.length())
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        parseEntity(obj)?.let { entities.add(it) }
                    }
                    Result.success(entities.sortedBy { it.friendlyName.lowercase() })
                }
            } catch (e: Exception) {
                Result.failure(IOException(mapExceptionToTurkish(e, isLocal = false), e))
            }
        }

    suspend fun callService(
        baseUrl: String,
        token: String,
        domain: String,
        service: String,
        payload: JSONObject
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val body = payload.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url("${ConfigStore.normalizeUrl(baseUrl)}/api/services/$domain/$service")
                .header("Authorization", "Bearer ${token.trim()}")
                .header("Content-Type", "application/json")
                .post(body)
                .build()

            apiClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("Komut başarısız oldu (HTTP ${response.code})."))
                }
            }
        } catch (e: Exception) {
            Result.failure(IOException(mapExceptionToTurkish(e, isLocal = false), e))
        }
    }

    private fun parseEntity(obj: JSONObject): HaEntity? {
        val entityId = obj.optString("entity_id", "")
        if (entityId.isBlank() || !entityId.contains('.')) return null
        val domain = entityId.substringBefore('.')
        val state = obj.optString("state", "unknown")
        val lastUpdated = obj.optString("last_updated", "")
        val attrs = obj.optJSONObject("attributes") ?: JSONObject()

        val friendlyName = attrs.optString("friendly_name", "")
            .ifBlank {
                entityId.substringAfter('.')
                    .replace('_', ' ')
                    .replaceFirstChar { it.uppercase() }
            }

        val hvacModes = mutableListOf<String>()
        val hvacArray = attrs.optJSONArray("hvac_modes")
        if (hvacArray != null) {
            for (i in 0 until hvacArray.length()) {
                hvacArray.optString(i)?.takeIf { it.isNotBlank() }?.let { hvacModes.add(it) }
            }
        }

        val rawMap = linkedMapOf<String, String>()
        val keys = attrs.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = attrs.opt(k)
            if (v != null && v != JSONObject.NULL && k != "friendly_name") {
                val rendered = v.toString()
                if (rendered.length <= 120) {
                    rawMap[k] = rendered
                }
            }
        }

        return HaEntity(
            entityId = entityId,
            domain = domain,
            friendlyName = friendlyName,
            state = state,
            lastUpdated = lastUpdated,
            unitOfMeasurement = attrs.optString("unit_of_measurement", "").ifBlank { null },
            deviceClass = attrs.optString("device_class", "").ifBlank { null },
            brightness = if (attrs.has("brightness") && !attrs.isNull("brightness")) {
                attrs.optInt("brightness")
            } else null,
            colorTempKelvin = if (attrs.has("color_temp_kelvin") && !attrs.isNull("color_temp_kelvin")) {
                attrs.optInt("color_temp_kelvin")
            } else null,
            minColorTempKelvin = if (attrs.has("min_color_temp_kelvin") && !attrs.isNull("min_color_temp_kelvin")) {
                attrs.optInt("min_color_temp_kelvin")
            } else null,
            maxColorTempKelvin = if (attrs.has("max_color_temp_kelvin") && !attrs.isNull("max_color_temp_kelvin")) {
                attrs.optInt("max_color_temp_kelvin")
            } else null,
            currentTemperature = attrs.optDoubleOrNull("current_temperature"),
            targetTemperature = attrs.optDoubleOrNull("temperature"),
            minTemp = attrs.optDoubleOrNull("min_temp"),
            maxTemp = attrs.optDoubleOrNull("max_temp"),
            hvacModes = hvacModes,
            mediaTitle = attrs.optString("media_title", "").ifBlank { null },
            mediaArtist = attrs.optString("media_artist", "").ifBlank { null },
            volumeLevel = attrs.optDoubleOrNull("volume_level"),
            currentPosition = if (attrs.has("current_position") && !attrs.isNull("current_position")) {
                attrs.optInt("current_position")
            } else null,
            percentage = if (attrs.has("percentage") && !attrs.isNull("percentage")) {
                attrs.optInt("percentage")
            } else null,
            rawAttributes = rawMap
        )
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return if (value.isNaN()) null else value
    }

    private fun mapExceptionToTurkish(e: Exception, isLocal: Boolean): String = when (e) {
        is SocketTimeoutException -> if (isLocal) {
            "Yerel IP zaman aşımına uğradı (ev Wi-Fi ağında olmayabilirsiniz)."
        } else {
            "Sunucu yanıt vermedi (zaman aşımı)."
        }
        is UnknownHostException -> "Sunucu adresi çözümlenemedi. Adresi ve interneti kontrol edin."
        is ConnectException -> if (isLocal) {
            "Yerel adrese bağlanılamadı (port 8123 veya IP adresini kontrol edin)."
        } else {
            "Uzaktan sunucuya bağlantı reddedildi."
        }
        is SSLException -> "SSL/HTTPS sertifika doğrulama hatası."
        is IllegalArgumentException -> "Geçersiz adres biçimi. http:// veya https:// ile başlamalıdır."
        else -> e.localizedMessage ?: "Ağ bağlantısı kurulamadı."
    }
}
