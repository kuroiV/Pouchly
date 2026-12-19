package com.pouchly.app.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pouchly.app.BuildConfig
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.AppSettings
import com.pouchly.app.domain.model.AppThemeMode
import com.pouchly.app.ui.components.PouchlyLogoIcon
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlyText

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenOnboarding: () -> Unit,
    onDeleteAllChats: () -> Unit,
    onNavigateToModels: () -> Unit,
    onNavigateToKeys: () -> Unit,
    onNavigateToMcp: () -> Unit
) {
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PouchlyBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Pengaturan", style = MaterialTheme.typography.displaySmall, color = PouchlyText)
                Text(
                    "Preferensi workspace, tampilan, privasi riwayat, dan informasi aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )
            }
        }

        // Umum
        item {
            SettingsGroupCard("Umum") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Model bawaan", style = MaterialTheme.typography.bodyLarge, color = PouchlyText)
                    Text("Dipakai otomatis saat membuka chat baru.", style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
                    ExposedDropdownMenuBox(
                        expanded = modelMenuExpanded,
                        onExpandedChange = { modelMenuExpanded = !modelMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = settings.defaultModelName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(modelMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = modelMenuExpanded,
                            onDismissRequest = { modelMenuExpanded = false },
                            modifier = Modifier.background(PouchlySurface)
                        ) {
                            AiProviderCatalog.allModels.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text("${m.displayName} (${m.tier.labelId})", color = PouchlyText) },
                                    onClick = {
                                        onUpdateSettings { it.copy(defaultModelName = m.displayName) }
                                        modelMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = PouchlyBorder)
                SettingsLinkRow("Provider & API", "Kelola kunci API terenkripsi", "Buka", onNavigateToKeys)
                HorizontalDivider(color = PouchlyBorder)
                SettingsLinkRow("Model AI", "Jelajahi seluruh pustaka model", "Buka", onNavigateToModels)
                HorizontalDivider(color = PouchlyBorder)
                SettingsLinkRow("Server MCP", "Konfigurasi endpoint dan tool MCP", "Buka", onNavigateToMcp)
            }
        }

        // Tampilan & Preferensi
        item {
            SettingsGroupCard("Tampilan & Preferensi") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tema aplikasi", style = MaterialTheme.typography.bodyLarge, color = PouchlyText)
                    val themeLabel = when (settings.themeMode) {
                        AppThemeMode.WARM_CHARCOAL -> "Warm Charcoal (Bawaan)"
                        AppThemeMode.HIGH_CONTRAST_DARK -> "Gelap Kontras Tinggi"
                        AppThemeMode.SYSTEM -> "Ikuti Sistem (Gelap)"
                    }
                    ExposedDropdownMenuBox(
                        expanded = themeMenuExpanded,
                        onExpandedChange = { themeMenuExpanded = !themeMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = themeLabel,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(themeMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = themeMenuExpanded,
                            onDismissRequest = { themeMenuExpanded = false },
                            modifier = Modifier.background(PouchlySurface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Warm Charcoal (Bawaan)", color = PouchlyText) },
                                onClick = {
                                    onUpdateSettings { it.copy(themeMode = AppThemeMode.WARM_CHARCOAL) }
                                    themeMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Gelap Kontras Tinggi", color = PouchlyText) },
                                onClick = {
                                    onUpdateSettings { it.copy(themeMode = AppThemeMode.HIGH_CONTRAST_DARK) }
                                    themeMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                HorizontalDivider(color = PouchlyBorder)
                SettingsSwitchRow(
                    title = "Streaming jawaban",
                    subtitle = "Tampilkan balasan AI secara real-time saat diterima.",
                    checked = settings.streamingEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(streamingEnabled = checked) } }
                )
                HorizontalDivider(color = PouchlyBorder)
                SettingsSwitchRow(
                    title = "Tampilkan penggunaan token",
                    subtitle = "Tampilkan chip model, waktu, dan estimasi token di bawah balasan AI.",
                    checked = settings.showTokenUsage,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(showTokenUsage = checked) } }
                )
            }
        }

        // Privasi & Onboarding
        item {
            SettingsGroupCard("Privasi & Onboarding") {
                SettingsSwitchRow(
                    title = "Simpan riwayat chat",
                    subtitle = "Simpan percakapan secara lokal di database perangkat ini.",
                    checked = settings.saveHistory,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(saveHistory = checked) } }
                )
                HorizontalDivider(color = PouchlyBorder)
                SettingsLinkRow(
                    title = "Panduan awal",
                    subtitle = "Putar ulang onboarding 3 langkah bersama maskot rakun.",
                    actionLabel = "Buka",
                    onClick = onOpenOnboarding
                )
                HorizontalDivider(color = PouchlyBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hapus semua chat", style = MaterialTheme.typography.bodyLarge, color = PouchlyText)
                        Text("Kosongkan seluruh riwayat percakapan lokal.", style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
                    }
                    OutlinedButton(
                        onClick = { confirmDeleteAll = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PouchlyErr),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Hapus semua")
                    }
                }
            }
        }

        // Tentang
        item {
            SettingsGroupCard("Tentang") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PouchlyLogoIcon(size = 44.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Pouchly — Raccoon AI Workspace", style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                        Text("Versi ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = PouchlyAccent)
                        Text(
                            "Aplikasi personal lokal-pertama tanpa wajib login. Semua kunci API dienkripsi dengan Android Keystore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PouchlyMuted
                        )
                    }
                }
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = PouchlySurface,
            title = { Text("Hapus semua percakapan?", color = PouchlyText) },
            text = { Text("Semua riwayat chat lokal akan dihapus permanen.", color = PouchlyMuted) },
            confirmButton = {
                TextButton(onClick = { confirmDeleteAll = false; onDeleteAllChats() }) {
                    Text("Hapus semua", color = PouchlyErr)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text("Batal", color = PouchlyMuted) }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PouchlySurface)
            .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp))
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = PouchlyFaint,
            modifier = Modifier
                .fillMaxWidth()
                .background(PouchlySurface2)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        HorizontalDivider(color = PouchlyBorder)
        content()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = PouchlyText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PouchlyAccent,
                checkedTrackColor = PouchlyAccent.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = PouchlyText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
        }
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
            Text(actionLabel, color = PouchlyText)
        }
    }
}
