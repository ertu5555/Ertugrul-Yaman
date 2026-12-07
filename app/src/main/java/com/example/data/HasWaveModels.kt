package com.example.data

enum class RoutingPreference(val key: String) {
    AUTO("auto"),
    LOCAL_ONLY("local_only"),
    REMOTE_ONLY("remote_only");

    companion object {
        fun fromKey(key: String?): RoutingPreference =
            entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class ActiveRoute {
    LOCAL_WIFI,
    REMOTE_NABU_CASA,
    DISCONNECTED
}

data class ConnectionConfig(
    val localUrl: String = "",
    val remoteUrl: String = "",
    val apiToken: String = "",
    val routingPreference: RoutingPreference = RoutingPreference.AUTO,
    val refreshIntervalSeconds: Int = 10,
    val favoriteEntityIds: Set<String> = emptySet(),
    val darkTheme: Boolean = true
) {
    val isConfigured: Boolean
        get() = apiToken.isNotBlank() && (localUrl.isNotBlank() || remoteUrl.isNotBlank())
}

data class HaServerInfo(
    val locationName: String = "Evim",
    val version: String = "",
    val temperatureUnit: String = "°C",
    val timeZone: String = ""
)

data class EndpointTestResult(
    val url: String,
    val isLocal: Boolean,
    val success: Boolean,
    val latencyMs: Long? = null,
    val httpCode: Int? = null,
    val message: String
)

data class ConnectionTestSummary(
    val isOnWifi: Boolean,
    val localResult: EndpointTestResult? = null,
    val remoteResult: EndpointTestResult? = null
)

sealed interface HaConnectionState {
    data object Idle : HaConnectionState
    data object Connecting : HaConnectionState
    data class Connected(
        val route: ActiveRoute,
        val activeUrl: String,
        val latencyMs: Long,
        val serverInfo: HaServerInfo
    ) : HaConnectionState

    data class Error(
        val message: String,
        val httpCode: Int? = null,
        val isOnWifi: Boolean = false,
        val attemptedUrls: List<String> = emptyList()
    ) : HaConnectionState
}

enum class DeviceCategory(val label: String) {
    ALL("Tümü"),
    LIGHTS("Işıklar"),
    SWITCHES("Priz & Anahtar"),
    CLIMATE("İklim"),
    COVERS("Panjur"),
    MEDIA("Medya"),
    SENSORS("Sensörler"),
    SCENES("Sahne & Otomasyon"),
    SECURITY("Güvenlik")
}

data class HaEntity(
    val entityId: String,
    val domain: String,
    val friendlyName: String,
    val state: String,
    val lastUpdated: String,
    val unitOfMeasurement: String? = null,
    val deviceClass: String? = null,
    val brightness: Int? = null,
    val colorTempKelvin: Int? = null,
    val minColorTempKelvin: Int? = null,
    val maxColorTempKelvin: Int? = null,
    val currentTemperature: Double? = null,
    val targetTemperature: Double? = null,
    val minTemp: Double? = null,
    val maxTemp: Double? = null,
    val hvacModes: List<String> = emptyList(),
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val volumeLevel: Double? = null,
    val currentPosition: Int? = null,
    val percentage: Int? = null,
    val rawAttributes: Map<String, String> = emptyMap()
) {
    val isUnavailable: Boolean
        get() = state.equals("unavailable", ignoreCase = true) ||
            state.equals("unknown", ignoreCase = true)

    val isActive: Boolean
        get() = when (domain) {
            "light", "switch", "fan", "input_boolean", "automation", "script" ->
                state.equals("on", ignoreCase = true)
            "climate" ->
                state.lowercase() !in setOf("off", "unavailable", "unknown")
            "cover" ->
                state.lowercase() in setOf("open", "opening")
            "lock" ->
                state.equals("locked", ignoreCase = true)
            "media_player" ->
                state.lowercase() in setOf("playing", "paused", "on", "buffering")
            "binary_sensor" ->
                state.equals("on", ignoreCase = true)
            "vacuum" ->
                state.lowercase() in setOf("cleaning", "returning")
            "person", "device_tracker" ->
                state.equals("home", ignoreCase = true)
            else -> false
        }

    val isControllable: Boolean
        get() = domain in setOf(
            "light", "switch", "fan", "climate", "cover",
            "media_player", "lock", "scene", "script",
            "automation", "input_boolean", "vacuum"
        )

    val brightnessPercent: Int?
        get() = brightness?.let { ((it.coerceIn(0, 255) / 255f) * 100f).toInt() }

    val category: DeviceCategory
        get() = when (domain) {
            "light" -> DeviceCategory.LIGHTS
            "switch", "fan", "input_boolean", "vacuum" -> DeviceCategory.SWITCHES
            "climate" -> DeviceCategory.CLIMATE
            "cover" -> DeviceCategory.COVERS
            "media_player" -> DeviceCategory.MEDIA
            "sensor", "binary_sensor" -> DeviceCategory.SENSORS
            "scene", "script", "automation" -> DeviceCategory.SCENES
            "lock", "alarm_control_panel", "person" -> DeviceCategory.SECURITY
            else -> DeviceCategory.ALL
        }

    fun formattedState(): String {
        if (isUnavailable) return "Erişilemiyor"
        return when (domain) {
            "light" -> if (isActive) {
                brightnessPercent?.let { "Açık • %$it" } ?: "Açık"
            } else {
                "Kapalı"
            }
            "switch", "input_boolean" -> if (isActive) "Açık" else "Kapalı"
            "fan" -> if (isActive) {
                percentage?.let { "Açık • %$it" } ?: "Açık"
            } else {
                "Kapalı"
            }
            "climate" -> {
                val modeLabel = translateHvacMode(state)
                val tempText = currentTemperature?.let { "${"%.1f".format(it)}°" }
                if (tempText != null) "$modeLabel • $tempText" else modeLabel
            }
            "cover" -> when (state.lowercase()) {
                "open" -> currentPosition?.let { "Açık • %$it" } ?: "Açık"
                "closed" -> "Kapalı"
                "opening" -> "Açılıyor..."
                "closing" -> "Kapanıyor..."
                else -> state
            }
            "lock" -> when (state.lowercase()) {
                "locked" -> "Kilitli"
                "unlocked" -> "Kilit Açık"
                "locking" -> "Kilitleniyor..."
                "unlocking" -> "Açılıyor..."
                else -> state
            }
            "media_player" -> when (state.lowercase()) {
                "playing" -> mediaTitle?.takeIf { it.isNotBlank() } ?: "Oynatılıyor"
                "paused" -> "Duraklatıldı"
                "idle" -> "Boşta"
                "standby" -> "Beklemede"
                "off" -> "Kapalı"
                else -> state
            }
            "scene" -> "Çalıştır"
            "script" -> if (isActive) "Çalışıyor" else "Başlat"
            "automation" -> if (isActive) "Etkin" else "Devre Dışı"
            "binary_sensor" -> when (deviceClass) {
                "door", "window", "garage_door", "opening" -> if (isActive) "Açık" else "Kapalı"
                "motion", "occupancy", "presence" -> if (isActive) "Algılandı" else "Temiz"
                "connectivity" -> if (isActive) "Bağlı" else "Koptu"
                "smoke", "gas", "moisture" -> if (isActive) "Uyarı!" else "Normal"
                else -> if (isActive) "Aktif" else "Pasif"
            }
            "person", "device_tracker" -> if (state.equals("home", ignoreCase = true)) "Evde" else "Dışarıda"
            "sensor" -> if (!unitOfMeasurement.isNullOrBlank()) "$state $unitOfMeasurement" else state
            else -> if (!unitOfMeasurement.isNullOrBlank()) "$state $unitOfMeasurement" else state
        }
    }

    companion object {
        fun translateHvacMode(mode: String): String = when (mode.lowercase()) {
            "heat" -> "Isıtma"
            "cool" -> "Soğutma"
            "heat_cool", "auto" -> "Otomatik"
            "dry" -> "Nem Alma"
            "fan_only" -> "Fan"
            "off" -> "Kapalı"
            else -> mode.replaceFirstChar { it.uppercase() }
        }
    }
}
