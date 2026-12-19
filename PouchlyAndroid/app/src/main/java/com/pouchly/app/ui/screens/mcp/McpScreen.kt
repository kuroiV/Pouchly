package com.pouchly.app.ui.screens.mcp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.domain.model.McpServer
import com.pouchly.app.domain.model.McpTool
import com.pouchly.app.ui.components.ConnectionStatusBadge
import com.pouchly.app.ui.components.MonoChip
import com.pouchly.app.ui.components.RaccoonMascot
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMonoFont
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlyText

@Composable
fun McpScreen(
    servers: List<McpServer>,
    uiState: McpUiState,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onAuthChange: (String) -> Unit,
    onTestForm: () -> Unit,
    onSaveServer: () -> Unit,
    onEditServer: (McpServer) -> Unit,
    onTestServer: (String) -> Unit,
    onDeleteServer: (String) -> Unit,
    onExecuteTool: (serverId: String, toolName: String, argsJson: String) -> Unit,
    onResetForm: () -> Unit,
    onToast: (String) -> Unit,
    onClearMessage: () -> Unit,
    onClearToolResult: () -> Unit
) {
    var pendingToolExec by remember { mutableStateOf<Pair<McpServer, McpTool>?>(null) }
    var toolArgsInput by remember { mutableStateOf("{}") }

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
                Text("Server MCP", style = MaterialTheme.typography.displaySmall, color = PouchlyText)
                Text(
                    "Kelola server Model Context Protocol, latensi koneksi nyata, dan daftar tool aktif.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )
            }
        }

        if (servers.isEmpty()) {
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
                    Text(
                        "Belum ada server MCP. Tambahkan lewat formulir di bawah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PouchlyMuted
                    )
                }
            }
        } else {
            items(servers, key = { it.id }) { server ->
                var confirmDelete by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PouchlySurface)
                        .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(server.name, style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                        ConnectionStatusBadge(status = server.status)
                    }
                    Text(server.url, style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                    Text(
                        buildString {
                            append("Latensi: ${server.latencyMs?.let { "${it}ms" } ?: "—"}")
                            server.protocolVersion?.let { append(" · MCP $it") }
                            server.serverInfoName?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = PouchlyMuted
                    )
                    server.lastError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = PouchlyErr)
                    }
                    if (server.tools.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            server.tools.forEach { tool ->
                                OutlinedButton(
                                    onClick = {
                                        toolArgsInput = "{}"
                                        pendingToolExec = server to tool
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(tool.name, fontFamily = PouchlyMonoFont, style = MaterialTheme.typography.labelSmall, color = PouchlyAccent)
                                }
                            }
                        }
                    } else {
                        MonoChip("Belum ada tool ditemukan")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { onTestServer(server.id) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Uji", color = PouchlyText)
                        }
                        OutlinedButton(onClick = { onEditServer(server) }, shape = RoundedCornerShape(10.dp)) {
                            Text("Atur", color = PouchlyText)
                        }
                        if (confirmDelete) {
                            TextButton(onClick = { confirmDelete = false; onDeleteServer(server.id) }) {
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

        // Add / Edit MCP server form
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
                Text(
                    if (uiState.editingServerId == null) "Konfigurasi server baru" else "Perbarui server MCP",
                    style = MaterialTheme.typography.titleMedium,
                    color = PouchlyText
                )
                Text(
                    "Komunikasi nyata JSON-RPC 2.0 Streamable HTTP (initialize, notifications/initialized, tools/list, tools/call). Header otorisasi dienkripsi via Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )

                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    label = { Text("Nama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.url,
                    onValueChange = onUrlChange,
                    label = { Text("Server URL") },
                    placeholder = { Text("https://server-anda.com/mcp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.authHeader,
                    onValueChange = onAuthChange,
                    label = { Text("Header otorisasi (opsional)") },
                    placeholder = { Text("Bearer ...") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.editingServerId != null) {
                        TextButton(onClick = onResetForm) { Text("Batal", color = PouchlyMuted) }
                    }
                    OutlinedButton(
                        onClick = onTestForm,
                        enabled = !uiState.isTesting,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(if (uiState.isTesting) "Menguji..." else "Uji koneksi", color = PouchlyText)
                    }
                    Button(
                        onClick = onSaveServer,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PouchlyAccent,
                            contentColor = PouchlyAccentInk
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan server")
                    }
                }
            }
        }
    }

    // Approval confirmation before executing MCP tool
    pendingToolExec?.let { (server, tool) ->
        AlertDialog(
            onDismissRequest = { pendingToolExec = null },
            containerColor = PouchlySurface,
            title = { Text("Konfirmasi eksekusi tool", color = PouchlyText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Jalankan tool \"${tool.name}\" pada server ${server.name}?",
                        style = MaterialTheme.typography.bodySmall,
                        color = PouchlyMuted
                    )
                    if (tool.description.isNotBlank()) {
                        Text(tool.description, style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                    }
                    OutlinedTextField(
                        value = toolArgsInput,
                        onValueChange = { toolArgsInput = it },
                        label = { Text("Argumen JSON") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExecuteTool(server.id, tool.name, toolArgsInput)
                        pendingToolExec = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PouchlyAccent,
                        contentColor = PouchlyAccentInk
                    )
                ) {
                    Text("Setujui & Jalankan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingToolExec = null }) { Text("Batal", color = PouchlyMuted) }
            }
        )
    }

    uiState.toolResultPreview?.let { resultText ->
        AlertDialog(
            onDismissRequest = onClearToolResult,
            containerColor = PouchlySurface,
            title = { Text("Hasil tool MCP", color = PouchlyText) },
            text = {
                Text(
                    resultText,
                    fontFamily = PouchlyMonoFont,
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PouchlySurface2)
                        .padding(10.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = onClearToolResult) { Text("Tutup", color = PouchlyAccent) }
            }
        )
    }
}
