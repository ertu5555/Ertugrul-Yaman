package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HaEntity
import com.example.ui.components.entityAccentColor
import com.example.ui.components.entityIconFor
import com.example.ui.theme.WarmAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntityDetailSheet(
    entity: HaEntity,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggle: () -> Unit,
    onSetBrightness: (Int) -> Unit,
    onSetColorTemp: (Int) -> Unit,
    onSetClimateTemp: (Double) -> Unit,
    onSetClimateMode: (String) -> Unit,
    onControlCover: (String) -> Unit,
    onControlMedia: (String) -> Unit,
    onSetMediaVolume: (Double) -> Unit,
    onSetFanPercentage: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = entityAccentColor(entity)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = entityIconFor(entity),
                        contentDescription = entity.friendlyName,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.friendlyName,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${entity.entityId} • ${entity.formattedState()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (isFavorite) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Primary Power / Trigger button for controllable domains
            if (entity.isControllable && !entity.isUnavailable && entity.domain != "cover") {
                val actionLabel = when (entity.domain) {
                    "scene", "script" -> "Şimdi Çalıştır"
                    "lock" -> if (entity.isActive) "Kilidi Aç" else "Kilitle"
                    "media_player" -> "Oynat / Duraklat"
                    else -> if (entity.isActive) "Kapat" else "Aç"
                }
                Button(
                    onClick = onToggle,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (entity.isActive) accent else MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sheet_primary_action_button")
                ) {
                    Icon(
                        imageVector = if (entity.domain == "scene" || entity.domain == "script") {
                            Icons.Default.PlayArrow
                        } else {
                            Icons.Default.PowerSettingsNew
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(actionLabel)
                }
            }

            // Domain-specific fine controls
            when (entity.domain) {
                "light" -> {
                    var brightnessSlider by remember(entity.entityId, entity.brightness) {
                        mutableFloatStateOf((entity.brightness ?: if (entity.isActive) 255 else 0).toFloat())
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Parlaklık", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "%${((brightnessSlider / 255f) * 100f).roundToInt()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WarmAmber
                                )
                            }
                            Slider(
                                value = brightnessSlider,
                                onValueChange = { brightnessSlider = it },
                                onValueChangeFinished = {
                                    onSetBrightness(brightnessSlider.roundToInt().coerceIn(1, 255))
                                },
                                valueRange = 1f..255f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WarmAmber,
                                    activeTrackColor = WarmAmber
                                )
                            )

                            val minK = entity.minColorTempKelvin
                            val maxK = entity.maxColorTempKelvin
                            if (minK != null && maxK != null && maxK > minK) {
                                var kelvinSlider by remember(entity.entityId, entity.colorTempKelvin) {
                                    mutableFloatStateOf(
                                        (entity.colorTempKelvin ?: ((minK + maxK) / 2))
                                            .coerceIn(minK, maxK).toFloat()
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Renk Sıcaklığı", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${kelvinSlider.roundToInt()} K",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = kelvinSlider,
                                    onValueChange = { kelvinSlider = it },
                                    onValueChangeFinished = {
                                        onSetColorTemp(kelvinSlider.roundToInt())
                                    },
                                    valueRange = minK.toFloat()..maxK.toFloat()
                                )
                            }
                        }
                    }
                }

                "climate" -> {
                    val targetTemp = entity.targetTemperature ?: 22.0
                    val minT = entity.minTemp ?: 16.0
                    val maxT = entity.maxTemp ?: 30.0
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Hedef Sıcaklık",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val next = (targetTemp - 0.5).coerceAtLeast(minT)
                                        onSetClimateTemp(next)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Sıcaklığı düşür")
                                }

                                Text(
                                    text = "${"%.1f".format(targetTemp)}°",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = accent
                                )

                                OutlinedButton(
                                    onClick = {
                                        val next = (targetTemp + 0.5).coerceAtMost(maxT)
                                        onSetClimateTemp(next)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Sıcaklığı artır")
                                }
                            }

                            entity.currentTemperature?.let { current ->
                                Text(
                                    text = "Mevcut Oda Sıcaklığı: ${"%.1f".format(current)}°",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (entity.hvacModes.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    entity.hvacModes.forEach { mode ->
                                        FilterChip(
                                            selected = entity.state.equals(mode, ignoreCase = true),
                                            onClick = { onSetClimateMode(mode) },
                                            label = { Text(HaEntity.translateHvacMode(mode)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "cover" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onControlCover("open_cover") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Aç")
                        }
                        OutlinedButton(
                            onClick = { onControlCover("stop_cover") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Durdur")
                        }
                        Button(
                            onClick = { onControlCover("close_cover") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kapat")
                        }
                    }
                }

                "media_player" -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            entity.mediaTitle?.let {
                                Text(it, style = MaterialTheme.typography.titleMedium)
                            }
                            entity.mediaArtist?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(onClick = { onControlMedia("media_previous_track") }) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Önceki")
                                }
                                IconButton(onClick = { onControlMedia("media_play_pause") }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Oynat / Duraklat")
                                }
                                IconButton(onClick = { onControlMedia("media_next_track") }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Sonraki")
                                }
                            }
                            entity.volumeLevel?.let { vol ->
                                var volSlider by remember(entity.entityId, vol) {
                                    mutableFloatStateOf(vol.toFloat())
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Ses Seviyesi", style = MaterialTheme.typography.titleSmall)
                                    Text("%${(volSlider * 100f).roundToInt()}", style = MaterialTheme.typography.labelLarge)
                                }
                                Slider(
                                    value = volSlider,
                                    onValueChange = { volSlider = it },
                                    onValueChangeFinished = { onSetMediaVolume(volSlider.toDouble()) },
                                    valueRange = 0f..1f
                                )
                            }
                        }
                    }
                }

                "fan" -> {
                    var speedSlider by remember(entity.entityId, entity.percentage) {
                        mutableFloatStateOf((entity.percentage ?: if (entity.isActive) 50 else 0).toFloat())
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Fan Hızı", style = MaterialTheme.typography.titleSmall)
                                Text("%${speedSlider.roundToInt()}", style = MaterialTheme.typography.labelLarge)
                            }
                            Slider(
                                value = speedSlider,
                                onValueChange = { speedSlider = it },
                                onValueChangeFinished = { onSetFanPercentage(speedSlider.roundToInt()) },
                                valueRange = 0f..100f
                            )
                        }
                    }
                }
            }

            // Entity Technical Attributes
            if (entity.rawAttributes.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Varlık Özellikleri",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        entity.rawAttributes.entries.take(12).forEachIndexed { idx, (k, v) ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = k,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.45f)
                                )
                                Text(
                                    text = v,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
