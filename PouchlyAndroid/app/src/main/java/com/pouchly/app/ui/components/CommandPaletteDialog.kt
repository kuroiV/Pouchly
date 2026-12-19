package com.pouchly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pouchly.app.domain.model.AiModel
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentSoft
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyBorderStrong
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlyText

data class PaletteCommand(
    val label: String,
    val category: String,
    val onExecute: () -> Unit
)

@Composable
fun CommandPaletteDialog(
    models: List<AiModel>,
    onDismiss: () -> Unit,
    onNewChat: () -> Unit,
    onToggleArtifact: () -> Unit,
    onNavigate: (String) -> Unit,
    onSelectModel: (AiModel) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val commands = remember(models) {
        buildList {
            add(PaletteCommand("Chat baru", "Aksi") { onNewChat() })
            add(PaletteCommand("Buka / tutup panel artefak", "Aksi") { onToggleArtifact() })
            add(PaletteCommand("Chat", "Halaman") { onNavigate("chat") })
            add(PaletteCommand("Pustaka model", "Halaman") { onNavigate("models") })
            add(PaletteCommand("Server MCP", "Halaman") { onNavigate("mcp") })
            add(PaletteCommand("Kunci API", "Halaman") { onNavigate("keys") })
            add(PaletteCommand("Riwayat chat", "Halaman") { onNavigate("history") })
            add(PaletteCommand("Pengaturan", "Halaman") { onNavigate("settings") })
            models.forEach { m ->
                add(PaletteCommand("Pakai model ${m.displayName}", "Model") {
                    onSelectModel(m)
                    onNavigate("chat")
                })
            }
        }
    }

    val filtered = remember(query, commands) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) commands
        else commands.filter {
            it.label.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PouchlySurface)
                .border(1.dp, PouchlyBorderStrong, RoundedCornerShape(18.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = PouchlyFaint)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PouchlyText),
                    cursorBrush = SolidColor(PouchlyAccent),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                "Pindah halaman, ganti model, atau chat baru...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PouchlyFaint
                            )
                        }
                        inner()
                    }
                )
            }
            HorizontalDivider(color = PouchlyBorder)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .padding(6.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "Perintah tidak ditemukan",
                            style = MaterialTheme.typography.bodySmall,
                            color = PouchlyFaint,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(filtered) { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onDismiss()
                                    cmd.onExecute()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                cmd.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PouchlyText
                            )
                            Text(
                                cmd.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = PouchlyMuted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PouchlyAccentSoft)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
