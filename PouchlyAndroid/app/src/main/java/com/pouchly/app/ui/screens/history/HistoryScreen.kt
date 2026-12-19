package com.pouchly.app.ui.screens.history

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.pouchly.app.domain.model.Conversation
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.ui.components.RaccoonMascot
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlyText
import java.util.Calendar

@Composable
fun HistoryScreen(
    conversations: List<Conversation>,
    onNewChat: () -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<Conversation?>(null) }
    var renameText by remember { mutableStateOf("") }

    val grouped = remember(conversations, query) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) conversations
        else conversations.filter { it.title.lowercase().contains(q) }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val weekStart = todayStart - 6L * 86_400_000L

        val today = filtered.filter { it.updatedAtMs >= todayStart }
        val week = filtered.filter { it.updatedAtMs in weekStart until todayStart }
        val older = filtered.filter { it.updatedAtMs < weekStart }

        listOf(
            "Hari ini" to today,
            "Minggu ini" to week,
            "Lebih lama" to older
        ).filter { it.second.isNotEmpty() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PouchlyBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Riwayat chat", style = MaterialTheme.typography.displaySmall, color = PouchlyText)
                    Text("Kelola seluruh percakapan tersimpan secara lokal.", style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
                }
                Button(
                    onClick = onNewChat,
                    colors = ButtonDefaults.buttonColors(containerColor = PouchlyAccent, contentColor = PouchlyAccentInk),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("Baru")
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter riwayat...", color = PouchlyFaint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PouchlyFaint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (grouped.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PouchlySurface)
                        .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp))
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RaccoonMascot(mood = MascotMood.SLEEPING, size = 84.dp)
                    Text("Riwayat masih kosong", style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                    Text(
                        "Mulai chat baru untuk melihat percakapanmu tersimpan di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PouchlyMuted
                    )
                }
            }
        } else {
            grouped.forEach { (label, itemsInGroup) ->
                item {
                    Text(
                        label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PouchlyFaint,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(itemsInGroup, key = { it.id }) { conv ->
                    var confirmDelete by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PouchlySurface)
                            .border(1.dp, PouchlyBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(conv.title, style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                        Text(
                            "${conv.modelName} · ${conv.messageCount} pesan",
                            style = MaterialTheme.typography.labelSmall,
                            color = PouchlyFaint
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onOpenConversation(conv) }, shape = RoundedCornerShape(10.dp)) {
                                Text("Buka", color = PouchlyText)
                            }
                            OutlinedButton(
                                onClick = {
                                    renameTarget = conv
                                    renameText = conv.title
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Ganti nama", color = PouchlyText)
                            }
                            if (confirmDelete) {
                                TextButton(onClick = { confirmDelete = false; onDeleteConversation(conv.id) }) {
                                    Text("Yakin?", color = PouchlyErr)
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
        }
    }

    renameTarget?.let { conv ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = PouchlySurface,
            title = { Text("Ganti nama percakapan", color = PouchlyText) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameConversation(conv.id, renameText)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PouchlyAccent, contentColor = PouchlyAccentInk)
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Batal", color = PouchlyMuted) }
            }
        )
    }
}
