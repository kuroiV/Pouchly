package com.pouchly.app.ui.screens.keys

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.ApiKeyEntry
import com.pouchly.app.domain.model.ConnectionStatus
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.ui.components.ConnectionStatusBadge
import com.pouchly.app.ui.components.ProviderAvatar
import com.pouchly.app.ui.components.RaccoonMascot
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyErrSoft
import com.pouchly.app.ui.theme.PouchlyMonoFont
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlyText

@Composable
fun KeysScreen(
    savedKeys: List<ApiKeyEntry>,
    uiState: KeysUiState,
    onSelectProvider: (String) -> Unit,
    onKeyInputChange: (String) -> Unit,
    onModelOverrideChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onToggleVisibility: () -> Unit,
    onTestForm: () -> Unit,
    onSaveKey: () -> Unit,
    onTestSaved: (String) -> Unit,
    onEditSaved: (ApiKeyEntry) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onToast: (String) -> Unit,
    onClearMessage: () -> Unit
) {
    var providerMenuExpanded by remember { mutableStateOf(false) }
    val selectedSpec = AiProviderCatalog.providerOf(uiState.selectedProviderId)

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            onToast(it)
            onClearMessage()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PouchlyBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kunci API", style = MaterialTheme.typography.displaySmall, color = PouchlyText)
                Text(
                    "Disimpan terenkripsi dengan Android Keystore (AES-256-GCM) dan selalu disamarkan setelah disimpan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )
            }
        }

        if (savedKeys.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PouchlySurface)
                        .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RaccoonMascot(mood = MascotMood.SLEEPING, size = 72.dp)
                    Text("Belum ada kunci API tersimpan.", style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
                }
            }
        } else {
            items(savedKeys, key = { it.providerId }) { entry ->
                var confirmDelete by remember { mutableStateOf(false) }
                val isErr = entry.status == ConnectionStatus.REJECTED
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isErr) PouchlyErrSoft else PouchlySurface)
                        .border(
                            1.dp,
                            if (isErr) PouchlyErr.copy(alpha = 0.4f) else PouchlyBorder,
                            RoundedCornerShape(18.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProviderAvatar(providerId = entry.providerId, size = 30.dp)
                            Text(
                                AiProviderCatalog.providerOf(entry.providerId)?.label ?: entry.providerId,
                                style = MaterialTheme.typography.titleMedium,
                                color = PouchlyText
                            )
                        }
                        ConnectionStatusBadge(status = entry.status)
                    }
                    Text(
                        entry.maskedKey,
                        fontFamily = PouchlyMonoFont,
                        style = MaterialTheme.typography.bodySmall,
                        color = PouchlyMuted
                    )
                    if (isErr) {
                        Text(
                            "Kunci ditolak oleh provider. Tekan Ubah untuk mengganti lalu uji ulang.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PouchlyErr
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onTestSaved(entry.providerId) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Uji", color = PouchlyText)
                        }
                        OutlinedButton(onClick = { onEditSaved(entry) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Ubah", color = PouchlyText)
                        }
                        if (confirmDelete) {
                            TextButton(onClick = { confirmDelete = false; onDeleteSaved(entry.providerId) }) {
                                Text("Yakin hapus?", color = PouchlyErr)
                            }
                            TextButton(onClick = { confirmDelete = false }) {
                                Text("Batal", color = PouchlyMuted)
                            }
                        } else {
                            TextButton(onClick = { confirmDelete = true }) {
                                Text("Hapus", color = PouchlyErr)
                            }
                        }
                    }
                }
            }
        }

        // Add / Edit form
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PouchlySurface)
                    .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tambah / ubah kunci", style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                Text(
                    "Kunci disimpan hanya di perangkat ini dan dikirim langsung ke provider AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )

                ExposedDropdownMenuBox(
                    expanded = providerMenuExpanded,
                    onExpandedChange = { providerMenuExpanded = !providerMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedSpec?.label ?: uiState.selectedProviderId,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Provider") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = providerMenuExpanded,
                        onDismissRequest = { providerMenuExpanded = false },
                        modifier = Modifier.background(PouchlySurface)
                    ) {
                        AiProviderCatalog.providers.values.forEach { spec ->
                            DropdownMenuItem(
                                text = { Text(spec.label, color = PouchlyText) },
                                onClick = {
                                    onSelectProvider(spec.id)
                                    providerMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.keyInput,
                    onValueChange = onKeyInputChange,
                    label = { Text("Kunci API") },
                    placeholder = {
                        Text(if (selectedSpec?.noKeyRequired == true) "Kosongkan kalau tidak perlu" else "sk-...")
                    },
                    singleLine = true,
                    visualTransformation = if (uiState.showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onToggleVisibility) {
                            Icon(
                                if (uiState.showKeyPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan atau sembunyikan kunci",
                                tint = PouchlyMuted
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.modelOverride,
                    onValueChange = onModelOverrideChange,
                    label = { Text("ID model (opsional)") },
                    placeholder = { Text(selectedSpec?.defaultModel?.ifBlank { "nama-model" } ?: "nama-model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedSpec?.isCustom == true || selectedSpec?.isLocal == true) {
                    OutlinedTextField(
                        value = uiState.baseUrlOverride,
                        onValueChange = onBaseUrlChange,
                        label = { Text("Base URL") },
                        placeholder = { Text(selectedSpec.defaultUrl.ifBlank { "https://host/v1" }) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (selectedSpec?.isLocal == true) {
                        Text(
                            text = "Tips jaringan Android: gunakan 10.0.2.2 untuk Emulator (bukan 127.0.0.1). Di HP fisik, gunakan IP LAN komputer (mis. http://192.168.1.10:11434/v1) dan tambahkan IP tersebut ke network_security_config.xml.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PouchlyMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onTestForm,
                        enabled = !uiState.isTesting,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (uiState.isTesting) "Menguji..." else "Uji kunci", color = PouchlyText)
                    }
                    Button(
                        onClick = onSaveKey,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PouchlyAccent,
                            contentColor = PouchlyAccentInk
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan kunci")
                    }
                }
            }
        }
    }
}
