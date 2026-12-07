package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveRoute
import com.example.data.ConfigStore
import com.example.data.ConnectionConfig
import com.example.data.ConnectionTestSummary
import com.example.data.DeviceCategory
import com.example.data.HaConnectionState
import com.example.data.HaEntity
import com.example.data.HomeAssistantClient
import com.example.data.RoutingPreference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class HasWaveTab {
    DASHBOARD,
    DEVICES,
    WEB_PANEL,
    SETTINGS
}

data class HasWaveUiState(
    val isLoadingConfig: Boolean = true,
    val config: ConnectionConfig = ConnectionConfig(),
    val connectionState: HaConnectionState = HaConnectionState.Idle,
    val entities: List<HaEntity> = emptyList(),
    val isRefreshing: Boolean = false,
    val pendingEntityIds: Set<String> = emptySet(),
    val isTestingConnection: Boolean = false,
    val testSummary: ConnectionTestSummary? = null,
    val selectedTab: HasWaveTab = HasWaveTab.DASHBOARD,
    val searchQuery: String = "",
    val selectedCategory: DeviceCategory = DeviceCategory.ALL,
    val inspectedEntityId: String? = null,
    val snackbarMessage: String? = null,
    val lastSyncedTime: String? = null
) {
    val activeUrl: String?
        get() = (connectionState as? HaConnectionState.Connected)?.activeUrl

    val inspectedEntity: HaEntity?
        get() = inspectedEntityId?.let { id -> entities.firstOrNull { it.entityId == id } }
}

class HasWaveViewModel(application: Application) : AndroidViewModel(application) {

    private val configStore = ConfigStore(application.applicationContext)
    private val haClient = HomeAssistantClient(application.applicationContext)

    private val _uiState = MutableStateFlow(HasWaveUiState())
    val uiState: StateFlow<HasWaveUiState> = _uiState.asStateFlow()

    private var autoRefreshJob: Job? = null
    private var lastConnectedSignature: String? = null

    init {
        observeConfiguration()
    }

    private fun observeConfiguration() {
        viewModelScope.launch {
            configStore.configFlow.collect { config ->
                val signature = "${config.localUrl}|${config.remoteUrl}|${config.apiToken}|${config.routingPreference}"
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        config = config
                    )
                }
                if (config.isConfigured) {
                    if (signature != lastConnectedSignature) {
                        lastConnectedSignature = signature
                        connectAndSync(forceResolve = true)
                    }
                    restartAutoRefresh(config.refreshIntervalSeconds)
                } else {
                    lastConnectedSignature = null
                    autoRefreshJob?.cancel()
                    _uiState.update {
                        it.copy(
                            connectionState = HaConnectionState.Idle,
                            entities = emptyList(),
                            inspectedEntityId = null
                        )
                    }
                }
            }
        }
    }

    private fun restartAutoRefresh(intervalSeconds: Int) {
        autoRefreshJob?.cancel()
        if (intervalSeconds <= 0) return
        autoRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(intervalSeconds * 1000L)
                val state = _uiState.value
                if (state.config.isConfigured && !state.isRefreshing) {
                    val connected = state.connectionState as? HaConnectionState.Connected
                    if (connected != null) {
                        syncStatesOnly(connected.activeUrl, state.config.apiToken)
                    }
                }
            }
        }
    }

    fun selectTab(tab: HasWaveTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: DeviceCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun inspectEntity(entityId: String?) {
        _uiState.update { it.copy(inspectedEntityId = entityId) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun clearTestSummary() {
        _uiState.update { it.copy(testSummary = null) }
    }

    fun testConnection(localUrl: String, remoteUrl: String, apiToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, testSummary = null) }
            val result = haClient.testBothEndpoints(localUrl, remoteUrl, apiToken)
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    testSummary = result
                )
            }
        }
    }

    fun saveAndConnect(
        localUrl: String,
        remoteUrl: String,
        apiToken: String,
        routingPreference: RoutingPreference? = null,
        navigateToDashboard: Boolean = true
    ) {
        viewModelScope.launch {
            configStore.saveConnection(localUrl, remoteUrl, apiToken, routingPreference)
            _uiState.update {
                it.copy(
                    testSummary = null,
                    selectedTab = if (navigateToDashboard) HasWaveTab.DASHBOARD else it.selectedTab,
                    snackbarMessage = "Bağlantı ayarları kaydedildi."
                )
            }
        }
    }

    fun updateRoutingPreference(preference: RoutingPreference) {
        viewModelScope.launch {
            configStore.updateRoutingPreference(preference)
        }
    }

    fun updateRefreshInterval(seconds: Int) {
        viewModelScope.launch {
            configStore.updateRefreshInterval(seconds)
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            configStore.updateDarkTheme(enabled)
        }
    }

    fun toggleFavorite(entityId: String) {
        viewModelScope.launch {
            configStore.toggleFavorite(entityId)
        }
    }

    fun resetConfiguration() {
        viewModelScope.launch {
            autoRefreshJob?.cancel()
            lastConnectedSignature = null
            configStore.clearAll()
            _uiState.update {
                it.copy(
                    selectedTab = HasWaveTab.DASHBOARD,
                    testSummary = null,
                    snackbarMessage = "Kurulum sıfırlandı."
                )
            }
        }
    }

    fun connectAndSync(forceResolve: Boolean = true) {
        val config = _uiState.value.config
        if (!config.isConfigured) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    connectionState = if (forceResolve || it.connectionState !is HaConnectionState.Connected) {
                        HaConnectionState.Connecting
                    } else {
                        it.connectionState
                    }
                )
            }

            val resolved = haClient.resolveRoute(config)
            _uiState.update { it.copy(connectionState = resolved) }

            if (resolved is HaConnectionState.Connected) {
                syncStatesOnly(resolved.activeUrl, config.apiToken)
            } else {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private suspend fun syncStatesOnly(activeUrl: String, token: String) {
        val statesResult = haClient.fetchStates(activeUrl, token)
        statesResult.onSuccess { list ->
            val nowText = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date())
            _uiState.update {
                it.copy(
                    entities = list,
                    isRefreshing = false,
                    lastSyncedTime = nowText
                )
            }
        }.onFailure { err ->
            // If active route dropped (e.g. left home Wi-Fi), automatically re-resolve route once!
            val currentConfig = _uiState.value.config
            val currentRoute = (_uiState.value.connectionState as? HaConnectionState.Connected)?.route
            val fallbackRoute = haClient.resolveRoute(currentConfig)
            if (fallbackRoute is HaConnectionState.Connected && fallbackRoute.route != currentRoute) {
                _uiState.update {
                    it.copy(
                        connectionState = fallbackRoute,
                        snackbarMessage = if (fallbackRoute.route == ActiveRoute.REMOTE_NABU_CASA) {
                            "Wi-Fi değişti, otomatik Nabu Casa'ya geçildi."
                        } else {
                            "Ev Wi-Fi ağı algılandı, yerel bağlantıya geçildi."
                        }
                    )
                }
                val retryStates = haClient.fetchStates(fallbackRoute.activeUrl, currentConfig.apiToken)
                retryStates.onSuccess { list ->
                    _uiState.update { it.copy(entities = list, isRefreshing = false) }
                }.onFailure {
                    _uiState.update { it.copy(isRefreshing = false) }
                }
            } else if (fallbackRoute is HaConnectionState.Error) {
                _uiState.update {
                    it.copy(
                        connectionState = fallbackRoute,
                        isRefreshing = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        snackbarMessage = err.message ?: "Durum güncellenemedi."
                    )
                }
            }
        }
    }

    fun toggleEntity(entity: HaEntity) {
        if (entity.isUnavailable) {
            _uiState.update { it.copy(snackbarMessage = "${entity.friendlyName} şu an erişilemiyor.") }
            return
        }
        val (domain, service) = when (entity.domain) {
            "light", "switch", "fan", "input_boolean", "automation" -> entity.domain to "toggle"
            "scene" -> "scene" to "turn_on"
            "script" -> "script" to "turn_on"
            "lock" -> "lock" to if (entity.isActive) "unlock" else "lock"
            "cover" -> "cover" to if (entity.isActive) "close_cover" else "open_cover"
            "media_player" -> "media_player" to "media_play_pause"
            "climate" -> "climate" to if (entity.isActive) "turn_off" else "turn_on"
            "vacuum" -> "vacuum" to if (entity.isActive) "return_to_base" else "start"
            else -> return
        }
        val payload = JSONObject().put("entity_id", entity.entityId)
        executeServiceCall(
            entityId = entity.entityId,
            domain = domain,
            service = service,
            payload = payload,
            successNotice = if (entity.domain == "scene" || entity.domain == "script") {
                "${entity.friendlyName} çalıştırıldı."
            } else null
        )
    }

    fun setLightBrightness(entityId: String, brightness: Int) {
        val clamped = brightness.coerceIn(1, 255)
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("brightness", clamped)
        executeServiceCall(entityId, "light", "turn_on", payload)
    }

    fun setLightColorTemp(entityId: String, kelvin: Int) {
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("color_temp_kelvin", kelvin)
        executeServiceCall(entityId, "light", "turn_on", payload)
    }

    fun setClimateTemperature(entityId: String, temperature: Double) {
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("temperature", temperature)
        executeServiceCall(entityId, "climate", "set_temperature", payload)
    }

    fun setClimateHvacMode(entityId: String, mode: String) {
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("hvac_mode", mode)
        executeServiceCall(entityId, "climate", "set_hvac_mode", payload)
    }

    fun controlCover(entityId: String, service: String) {
        val payload = JSONObject().put("entity_id", entityId)
        executeServiceCall(entityId, "cover", service, payload)
    }

    fun controlMedia(entityId: String, service: String) {
        val payload = JSONObject().put("entity_id", entityId)
        executeServiceCall(entityId, "media_player", service, payload)
    }

    fun setMediaVolume(entityId: String, volumeLevel: Double) {
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("volume_level", volumeLevel.coerceIn(0.0, 1.0))
        executeServiceCall(entityId, "media_player", "volume_set", payload)
    }

    fun setFanPercentage(entityId: String, percentage: Int) {
        val payload = JSONObject()
            .put("entity_id", entityId)
            .put("percentage", percentage.coerceIn(0, 100))
        executeServiceCall(entityId, "fan", "set_percentage", payload)
    }

    private fun executeServiceCall(
        entityId: String,
        domain: String,
        service: String,
        payload: JSONObject,
        successNotice: String? = null
    ) {
        val state = _uiState.value
        val activeUrl = state.activeUrl ?: run {
            _uiState.update { it.copy(snackbarMessage = "Sunucu bağlantısı aktif değil.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(pendingEntityIds = it.pendingEntityIds + entityId) }
            val result = haClient.callService(
                baseUrl = activeUrl,
                token = state.config.apiToken,
                domain = domain,
                service = service,
                payload = payload
            )
            result.onSuccess {
                if (successNotice != null) {
                    _uiState.update { it.copy(snackbarMessage = successNotice) }
                }
                delay(350L)
                syncStatesOnly(activeUrl, state.config.apiToken)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(snackbarMessage = err.message ?: "Komut gönderilemedi.")
                }
            }
            _uiState.update { it.copy(pendingEntityIds = it.pendingEntityIds - entityId) }
        }
    }
}
