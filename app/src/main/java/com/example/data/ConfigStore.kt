package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hasWaveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "haswave_config"
)

class ConfigStore(private val context: Context) {

    private object Keys {
        val LOCAL_URL = stringPreferencesKey("local_url")
        val REMOTE_URL = stringPreferencesKey("remote_url")
        val API_TOKEN = stringPreferencesKey("api_token")
        val ROUTING_PREFERENCE = stringPreferencesKey("routing_preference")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_seconds")
        val FAVORITES = stringSetPreferencesKey("favorite_entity_ids")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val configFlow: Flow<ConnectionConfig> = context.hasWaveDataStore.data.map { prefs ->
        ConnectionConfig(
            localUrl = prefs[Keys.LOCAL_URL].orEmpty(),
            remoteUrl = prefs[Keys.REMOTE_URL].orEmpty(),
            apiToken = prefs[Keys.API_TOKEN].orEmpty(),
            routingPreference = RoutingPreference.fromKey(prefs[Keys.ROUTING_PREFERENCE]),
            refreshIntervalSeconds = prefs[Keys.REFRESH_INTERVAL] ?: 10,
            favoriteEntityIds = prefs[Keys.FAVORITES] ?: emptySet(),
            darkTheme = prefs[Keys.DARK_THEME] ?: true
        )
    }

    suspend fun saveConnection(
        localUrl: String,
        remoteUrl: String,
        apiToken: String,
        routingPreference: RoutingPreference? = null
    ) {
        context.hasWaveDataStore.edit { prefs ->
            prefs[Keys.LOCAL_URL] = normalizeUrl(localUrl)
            prefs[Keys.REMOTE_URL] = normalizeUrl(remoteUrl)
            prefs[Keys.API_TOKEN] = apiToken.trim()
            if (routingPreference != null) {
                prefs[Keys.ROUTING_PREFERENCE] = routingPreference.key
            }
        }
    }

    suspend fun updateRoutingPreference(preference: RoutingPreference) {
        context.hasWaveDataStore.edit { prefs ->
            prefs[Keys.ROUTING_PREFERENCE] = preference.key
        }
    }

    suspend fun updateRefreshInterval(seconds: Int) {
        context.hasWaveDataStore.edit { prefs ->
            prefs[Keys.REFRESH_INTERVAL] = seconds
        }
    }

    suspend fun toggleFavorite(entityId: String) {
        context.hasWaveDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            prefs[Keys.FAVORITES] = if (entityId in current) {
                current - entityId
            } else {
                current + entityId
            }
        }
    }

    suspend fun updateDarkTheme(enabled: Boolean) {
        context.hasWaveDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun clearAll() {
        context.hasWaveDataStore.edit { it.clear() }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            return raw.trim().trimEnd('/')
        }
    }
}
