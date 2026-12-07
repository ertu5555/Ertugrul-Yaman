package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Blinds
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WindPower
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActiveRoute
import com.example.data.ConnectionTestSummary
import com.example.data.EndpointTestResult
import com.example.data.HaConnectionState
import com.example.data.HaEntity
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.LocalEmerald
import com.example.ui.theme.RemoteIndigo
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WaveCyan

@Composable
fun HasWaveLogoMark(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.size(44.dp)) {
        val w = size.width
        val h = size.height

        // Subtle glowing backing circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.6f
            )
        )

        // Stylized smart roof
        val roof = Path().apply {
            moveTo(w * 0.14f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.48f)
        }
        drawPath(
            path = roof,
            color = onSurface,
            style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
        )

        // Lower cyan wave
        val wave1 = Path().apply {
            moveTo(w * 0.22f, h * 0.72f)
            cubicTo(w * 0.36f, h * 0.58f, w * 0.48f, h * 0.86f, w * 0.78f, h * 0.68f)
        }
        drawPath(
            path = wave1,
            color = primary,
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )

        // Upper signal wave
        val wave2 = Path().apply {
            moveTo(w * 0.32f, h * 0.56f)
            cubicTo(w * 0.44f, h * 0.45f, w * 0.56f, h * 0.45f, w * 0.68f, h * 0.56f)
        }
        drawPath(
            path = wave2,
            color = primary.copy(alpha = 0.7f),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
        )

        // Warm amber pulse dot
        drawCircle(
            color = secondary,
            radius = w * 0.065f,
            center = Offset(w * 0.50f, h * 0.36f)
        )
    }
}

@Composable
fun ConnectionStatusPill(
    connectionState: HaConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val (dotColor, icon, text) = when (connectionState) {
        is HaConnectionState.Connected -> when (connectionState.route) {
            ActiveRoute.LOCAL_WIFI -> Triple(
                LocalEmerald,
                Icons.Default.Wifi,
                "${stringResource(R.string.status_local_wifi)} • ${connectionState.latencyMs}ms"
            )
            ActiveRoute.REMOTE_NABU_CASA -> Triple(
                RemoteIndigo,
                Icons.Default.Cloud,
                "${stringResource(R.string.status_remote_nabu)} • ${connectionState.latencyMs}ms"
            )
            ActiveRoute.DISCONNECTED -> Triple(
                AlertCoral,
                Icons.Default.CloudOff,
                stringResource(R.string.status_disconnected)
            )
        }
        is HaConnectionState.Connecting -> Triple(
            WaveCyan,
            Icons.Default.Refresh,
            stringResource(R.string.status_connecting)
        )
        is HaConnectionState.Error -> Triple(
            AlertCoral,
            Icons.Default.CloudOff,
            stringResource(R.string.status_disconnected)
        )
        HaConnectionState.Idle -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Default.CloudOff,
            stringResource(R.string.status_disconnected)
        )
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
        modifier = modifier.testTag("connection_status_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (connectionState is HaConnectionState.Connected) pulseAlpha else 1f))
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun entityIconFor(entity: HaEntity): ImageVector = when (entity.domain) {
    "light" -> if (entity.isActive) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb
    "switch", "input_boolean" -> Icons.Default.PowerSettingsNew
    "climate" -> if (entity.state.equals("cool", ignoreCase = true)) Icons.Default.AcUnit else Icons.Default.Thermostat
    "fan" -> Icons.Default.WindPower
    "cover" -> Icons.Default.Blinds
    "media_player" -> Icons.Default.MusicNote
    "lock" -> if (entity.isActive) Icons.Default.Lock else Icons.Default.LockOpen
    "scene" -> Icons.Default.AutoAwesome
    "script" -> Icons.Default.PlayArrow
    "automation" -> Icons.Default.Tune
    "vacuum" -> Icons.Default.CleaningServices
    "person", "device_tracker" -> Icons.Default.Person
    "sensor", "binary_sensor" -> when (entity.deviceClass) {
        "temperature" -> Icons.Default.Thermostat
        "humidity", "moisture" -> Icons.Default.WaterDrop
        "power", "energy", "voltage", "current" -> Icons.Default.Bolt
        "door", "window", "garage_door", "opening" -> Icons.Default.DoorFront
        else -> Icons.Default.Sensors
    }
    else -> Icons.Default.DevicesOther
}

@Composable
fun entityAccentColor(entity: HaEntity): Color = when {
    entity.isUnavailable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    !entity.isActive -> MaterialTheme.colorScheme.onSurfaceVariant
    entity.domain == "light" -> WarmAmber
    entity.domain == "climate" -> if (entity.state.equals("cool", ignoreCase = true)) WaveCyan else WarmAmber
    entity.domain == "lock" -> LocalEmerald
    entity.domain == "scene" || entity.domain == "script" -> RemoteIndigo
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun EntityBentoCard(
    entity: HaEntity,
    isFavorite: Boolean,
    isPending: Boolean,
    onToggle: () -> Unit,
    onInspect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = entityAccentColor(entity)
    val containerColor by animateColorAsState(
        targetValue = if (entity.isActive && !entity.isUnavailable) {
            accent.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (entity.isActive && !entity.isUnavailable) {
            accent.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "cardBorder"
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable {
                if (entity.isControllable) onToggle() else onInspect()
            }
            .testTag("entity_card_${entity.entityId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (entity.isActive && !entity.isUnavailable) {
                                accent.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    } else {
                        Icon(
                            imageVector = entityIconFor(entity),
                            contentDescription = entity.friendlyName,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (isFavorite) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onInspect,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "${entity.friendlyName} detayları",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = entity.friendlyName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entity.formattedState(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (entity.isActive && !entity.isUnavailable) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (entity.isActive) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EndpointDiagnosticCard(
    summary: ConnectionTestSummary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (summary.isOnWifi) Icons.Default.Wifi else Icons.Default.Cloud,
                    contentDescription = null,
                    tint = if (summary.isOnWifi) LocalEmerald else RemoteIndigo,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (summary.isOnWifi) {
                        "Cihaz Wi-Fi ağında (Öncelik: Ev İçi)"
                    } else {
                        "Mobil ağ / Wi-Fi yok (Öncelik: Nabu Casa)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            summary.localResult?.let { EndpointResultRow("Ev İçi Adres", it) }
            summary.remoteResult?.let { EndpointResultRow("Uzaktan Adres (Nabu Casa)", it) }
        }
    }
}

@Composable
private fun EndpointResultRow(title: String, result: EndpointTestResult) {
    val tint = if (result.success) LocalEmerald else AlertCoral
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.1f))
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = result.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = result.message,
                style = MaterialTheme.typography.bodySmall,
                color = tint,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ConnectionErrorBanner(
    error: HaConnectionState.Error,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Home Assistant'a Bağlanılamadı",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = error.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (error.attemptedUrls.isNotEmpty()) {
                Text(
                    text = "Denenen adresler: ${error.attemptedUrls.joinToString(" → ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("retry_connection_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_retry))
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_from_error_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_open_settings))
                }
            }
        }
    }
}
