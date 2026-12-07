package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HaConnectionState
import com.example.data.HaEntity
import com.example.ui.components.ConnectionErrorBanner
import com.example.ui.components.ConnectionStatusPill
import com.example.ui.components.EntityBentoCard
import com.example.ui.components.HasWaveLogoMark
import com.example.ui.components.entityIconFor
import com.example.ui.theme.LocalEmerald
import com.example.ui.theme.RemoteIndigo
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WaveCyan
import com.example.viewmodel.HasWaveUiState

@Composable
fun DashboardScreen(
    uiState: HasWaveUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleEntity: (HaEntity) -> Unit,
    onInspectEntity: (HaEntity) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val favorites = remember(uiState.entities, uiState.config.favoriteEntityIds) {
        uiState.entities.filter { it.entityId in uiState.config.favoriteEntityIds }
    }
    val scenes = remember(uiState.entities) {
        uiState.entities.filter { it.domain == "scene" || it.domain == "script" }
    }
    val quickControls = remember(uiState.entities, uiState.config.favoriteEntityIds) {
        uiState.entities.filter {
            it.domain in setOf("light", "switch", "climate", "fan", "cover", "media_player", "lock") &&
                it.entityId !in uiState.config.favoriteEntityIds
        }.take(16)
    }
    val keySensors = remember(uiState.entities) {
        uiState.entities.filter {
            (it.domain == "sensor" && it.deviceClass in setOf("temperature", "humidity", "power", "energy", "battery")) ||
                (it.domain == "binary_sensor" && it.deviceClass in setOf("door", "window", "motion", "smoke", "moisture"))
        }.take(10)
    }

    val lightsOn = remember(uiState.entities) {
        uiState.entities.count { it.domain == "light" && it.isActive }
    }
    val switchesOn = remember(uiState.entities) {
        uiState.entities.count { it.domain in setOf("switch", "fan", "climate") && it.isActive }
    }
    val totalSensors = remember(uiState.entities) {
        uiState.entities.count { it.domain == "sensor" || it.domain == "binary_sensor" }
    }

    val homeName = (uiState.connectionState as? HaConnectionState.Connected)
        ?.serverInfo?.locationName ?: "HasWave"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridColumns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Bar + Home Overview Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            HasWaveLogoMark(modifier = Modifier.size(38.dp))
                            Column {
                                Text(
                                    text = homeName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                uiState.lastSyncedTime?.let { synced ->
                                    Text(
                                        text = "Son güncelleme: $synced",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            if (uiState.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Active route pill + Summary Bento Strip
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ConnectionStatusPill(
                                    connectionState = uiState.connectionState,
                                    onClick = onRefresh
                                )
                                Text(
                                    text = "${uiState.entities.size} varlık",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatMiniTile(
                                    icon = Icons.Default.Lightbulb,
                                    value = "$lightsOn",
                                    label = "Açık Işık",
                                    tint = WarmAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniTile(
                                    icon = Icons.Default.PowerSettingsNew,
                                    value = "$switchesOn",
                                    label = "Aktif Cihaz",
                                    tint = WaveCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniTile(
                                    icon = Icons.Default.Sensors,
                                    value = "$totalSensors",
                                    label = "Sensör",
                                    tint = LocalEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Connection error or initial connecting state
            when (val conn = uiState.connectionState) {
                is HaConnectionState.Error -> {
                    item {
                        ConnectionErrorBanner(
                            error = conn,
                            onRetry = onRefresh,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }
                is HaConnectionState.Connecting -> {
                    if (uiState.entities.isEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(24.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                    Column {
                                        Text(
                                            text = "Home Assistant'a bağlanılıyor...",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Wi-Fi yerel adres ve Nabu Casa otomatik kontrol ediliyor.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> Unit
            }

            // Quick Scenes strip
            if (scenes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = stringResource(R.string.section_scenes))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(scenes, key = { it.entityId }) { scene ->
                                val pending = scene.entityId in uiState.pendingEntityIds
                                Surface(
                                    shape = CircleShape,
                                    color = RemoteIndigo.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, RemoteIndigo.copy(alpha = 0.38f)),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onToggleEntity(scene) }
                                        .testTag("scene_chip_${scene.entityId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (pending) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = RemoteIndigo
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = RemoteIndigo,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Text(
                                            text = scene.friendlyName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Favorites Bento Grid
            if (favorites.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.section_favorites))
                }
                val rows = favorites.chunked(gridColumns)
                items(rows, key = { chunk -> "fav_" + chunk.joinToString { it.entityId } }) { rowItems ->
                    BentoRow(
                        rowItems = rowItems,
                        columns = gridColumns,
                        favorites = uiState.config.favoriteEntityIds,
                        pendingIds = uiState.pendingEntityIds,
                        onToggleEntity = onToggleEntity,
                        onInspectEntity = onInspectEntity,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            // Main Quick Controls Bento Grid
            if (quickControls.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.section_controls))
                }
                val rows = quickControls.chunked(gridColumns)
                items(rows, key = { chunk -> "ctrl_" + chunk.joinToString { it.entityId } }) { rowItems ->
                    BentoRow(
                        rowItems = rowItems,
                        columns = gridColumns,
                        favorites = uiState.config.favoriteEntityIds,
                        pendingIds = uiState.pendingEntityIds,
                        onToggleEntity = onToggleEntity,
                        onInspectEntity = onInspectEntity,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            // Key Environmental Sensors Strip
            if (keySensors.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = stringResource(R.string.section_sensors))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(keySensors, key = { it.entityId }) { sensor ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onInspectEntity(sensor) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = entityIconFor(sensor),
                                            contentDescription = null,
                                            tint = if (sensor.isActive) WarmAmber else WaveCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = sensor.formattedState(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sensor.friendlyName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Empty state when connected but no controllable devices returned
            if (uiState.connectionState is HaConnectionState.Connected &&
                favorites.isEmpty() && quickControls.isEmpty() && scenes.isEmpty()
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Thermostat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = stringResource(R.string.empty_devices_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Home Assistant sunucusunda kayıtlı kontrol edilebilir cihaz bulunamadı.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun BentoRow(
    rowItems: List<HaEntity>,
    columns: Int,
    favorites: Set<String>,
    pendingIds: Set<String>,
    onToggleEntity: (HaEntity) -> Unit,
    onInspectEntity: (HaEntity) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        rowItems.forEach { entity ->
            EntityBentoCard(
                entity = entity,
                isFavorite = entity.entityId in favorites,
                isPending = entity.entityId in pendingIds,
                onToggle = { onToggleEntity(entity) },
                onInspect = { onInspectEntity(entity) },
                onToggleFavorite = { onToggleFavorite(entity.entityId) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(columns - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun StatMiniTile(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
