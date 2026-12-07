package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HaConnectionState
import com.example.data.RoutingPreference
import com.example.ui.components.EndpointDiagnosticCard
import com.example.ui.theme.LocalEmerald
import com.example.ui.theme.RemoteIndigo
import com.example.viewmodel.HasWaveUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: HasWaveUiState,
    onTestConnection: (String, String, String) -> Unit,
    onSaveConnection: (String, String, String) -> Unit,
    onUpdateRouting: (RoutingPreference) -> Unit,
    onUpdateRefreshInterval: (Int) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onResetConfig: () -> Unit
) {
    var localUrl by rememberSaveable { mutableStateOf(uiState.config.localUrl) }
    var remoteUrl by rememberSaveable { mutableStateOf(uiState.config.remoteUrl) }
    var apiToken by rememberSaveable { mutableStateOf(uiState.config.apiToken) }
    var showToken by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.config.localUrl, uiState.config.remoteUrl, uiState.config.apiToken) {
        if (localUrl.isEmpty() && uiState.config.localUrl.isNotEmpty()) localUrl = uiState.config.localUrl
        if (remoteUrl.isEmpty() && uiState.config.remoteUrl.isNotEmpty()) remoteUrl = uiState.config.remoteUrl
        if (apiToken.isEmpty() && uiState.config.apiToken.isNotEmpty()) apiToken = uiState.config.apiToken
    }

    fun validate(): Boolean {
        val cleanLocal = localUrl.trim()
        val cleanRemote = remoteUrl.trim()
        if (cleanLocal.isBlank() && cleanRemote.isBlank()) {
            validationError = "En az bir Ev İçi veya Uzaktan adres girmelisiniz."
            return false
        }
        if (cleanLocal.isNotBlank() &&
            !cleanLocal.startsWith("http://", ignoreCase = true) &&
            !cleanLocal.startsWith("https://", ignoreCase = true)
        ) {
            validationError = "Ev İçi Adres http:// veya https:// ile başlamalıdır."
            return false
        }
        if (cleanRemote.isNotBlank() &&
            !cleanRemote.startsWith("http://", ignoreCase = true) &&
            !cleanRemote.startsWith("https://", ignoreCase = true)
        ) {
            validationError = "Uzaktan Adres http:// veya https:// ile başlamalıdır."
            return false
        }
        if (apiToken.isBlank()) {
            validationError = "API Token boş bırakılamaz."
            return false
        }
        validationError = null
        return true
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Kurulumu Sıfırla") },
            text = {
                Text("Kayıtlı yerel adres, Nabu Casa adresi, API Token ve favoriler silinecek. Devam etmek istiyor musunuz?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetConfig()
                    }
                ) {
                    Text("Sıfırla", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("İptal")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Bağlantı adresleri, otomatik geçiş ve uygulama tercihleri",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Server Info Card
        val connected = uiState.connectionState as? HaConnectionState.Connected
        if (connected != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Aktif Sunucu: ${connected.serverInfo.locationName}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = "Bağlı Adres: ${connected.activeUrl}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (connected.serverInfo.version.isNotBlank()) {
                            Text(
                                text = "Home Assistant Core ${connected.serverInfo.version} • Gecikme: ${connected.latencyMs} ms",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Connection Credentials Form
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_connection_title),
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = localUrl,
                        onValueChange = { localUrl = it; validationError = null },
                        label = { Text(stringResource(R.string.label_local_url)) },
                        placeholder = { Text(stringResource(R.string.hint_local_url)) },
                        leadingIcon = {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = LocalEmerald)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_local_url_input")
                    )

                    OutlinedTextField(
                        value = remoteUrl,
                        onValueChange = { remoteUrl = it; validationError = null },
                        label = { Text(stringResource(R.string.label_remote_url)) },
                        placeholder = { Text(stringResource(R.string.hint_remote_url)) },
                        leadingIcon = {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = RemoteIndigo)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_remote_url_input")
                    )

                    OutlinedTextField(
                        value = apiToken,
                        onValueChange = { apiToken = it; validationError = null },
                        label = { Text(stringResource(R.string.label_api_token)) },
                        leadingIcon = {
                            Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        },
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_password)
                                )
                            }
                        },
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_token_input")
                    )

                    validationError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    AnimatedVisibility(visible = uiState.testSummary != null) {
                        uiState.testSummary?.let { EndpointDiagnosticCard(summary = it) }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (validate()) onTestConnection(localUrl, remoteUrl, apiToken) },
                            enabled = !uiState.isTestingConnection,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_button")
                        ) {
                            if (uiState.isTestingConnection) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Et")
                        }

                        Button(
                            onClick = { if (validate()) onSaveConnection(localUrl, remoteUrl, apiToken) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kaydet")
                        }
                    }
                }
            }
        }

        // Routing Priority Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_routing_title),
                        style = MaterialTheme.typography.titleMedium
                    )

                    val options = listOf(
                        RoutingPreference.AUTO to stringResource(R.string.routing_auto),
                        RoutingPreference.LOCAL_ONLY to stringResource(R.string.routing_local),
                        RoutingPreference.REMOTE_ONLY to stringResource(R.string.routing_remote)
                    )
                    options.forEach { (pref, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateRouting(pref) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.config.routingPreference == pref,
                                onClick = { onUpdateRouting(pref) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Auto-refresh + Theme Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_refresh_title),
                        style = MaterialTheme.typography.titleMedium
                    )

                    val intervals = listOf(5 to "5 sn", 10 to "10 sn", 30 to "30 sn", 0 to "Manuel")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        intervals.forEach { (sec, label) ->
                            FilterChip(
                                selected = uiState.config.refreshIntervalSeconds == sec,
                                onClick = { onUpdateRefreshInterval(sec) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Koyu Obsidian Tema",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Switch(
                            checked = uiState.config.darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("dark_theme_switch")
                        )
                    }
                }
            }
        }

        // Reset Button
        item {
            OutlinedButton(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(50.dp)
                    .testTag("reset_config_button")
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.btn_reset_config))
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
