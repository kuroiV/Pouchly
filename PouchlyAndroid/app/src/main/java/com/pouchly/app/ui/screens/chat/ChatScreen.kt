package com.pouchly.app.ui.screens.chat

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.core.util.TokenEstimator
import com.pouchly.app.domain.model.AiModel
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.Attachment
import com.pouchly.app.domain.model.ChatMessage
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.domain.model.McpApprovalState
import com.pouchly.app.domain.model.MessageRole
import com.pouchly.app.domain.model.ToolCallRecord
import com.pouchly.app.ui.components.AttachmentViewerDialog
import com.pouchly.app.ui.components.MarkdownMessageContent
import com.pouchly.app.ui.components.MonoChip
import com.pouchly.app.ui.components.RaccoonMascot
import com.pouchly.app.ui.components.StatusDot
import com.pouchly.app.ui.components.TierBadge
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentBorder
import com.pouchly.app.ui.theme.PouchlyAccentGlow
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyAccentSoft
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyBorderStrong
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMonoFont
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlyOk
import com.pouchly.app.ui.theme.PouchlyOkSoft
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlySurface3
import com.pouchly.app.ui.theme.PouchlyText
import com.pouchly.app.ui.theme.PouchlyWarn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    uiState: ChatUiState,
    showTokenUsage: Boolean,
    onComposerChange: (String) -> Unit,
    onSendOrStop: () -> Unit,
    onSelectModel: (AiModel) -> Unit,
    onAttachUri: (android.content.Context, android.net.Uri) -> Unit,
    onRemoveDraftAttachment: (String) -> Unit,
    onUpdateDraftAttachmentText: (String, String) -> Unit,
    onRegenerate: () -> Unit,
    onToggleLike: (ChatMessage) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onResolveMcp: (ChatMessage, String, Boolean, Boolean) -> Unit,
    onOpenArtifact: (name: String, language: String, code: String) -> Unit,
    onNavigateToKeys: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var viewingAttachment by remember { mutableStateOf<Pair<Attachment, Boolean>?>(null) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    // Rotating placeholder hints matching HTML
    var hintIndex by remember { mutableIntStateOf(0) }
    val hints = AppConfig.PLACEHOLDER_HINTS_ID
    LaunchedEffect(uiState.messages.isEmpty(), uiState.composerText.isEmpty()) {
        if (uiState.messages.isEmpty() && uiState.composerText.isEmpty()) {
            while (true) {
                delay(3800)
                hintIndex = (hintIndex + 1) % hints.size
            }
        }
    }

    // Idle sleep mood after 30s inactivity
    var isIdleSleep by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.messages.size, uiState.isStreaming, uiState.composerText) {
        isIdleSleep = false
        if (!uiState.isStreaming && uiState.messages.isNotEmpty()) {
            delay(30_000)
            isIdleSleep = true
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri -> onAttachUri(context, uri) }
    }

    val isEmpty = uiState.messages.isEmpty() && !uiState.isStreaming
    val showScrollBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            !isEmpty && layout.totalItemsCount > 0 && lastVisible < layout.totalItemsCount - 2
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.streamingBuffer.length, uiState.isStreaming) {
        val totalItems = listState.layoutInfo.totalItemsCount
        if (totalItems > 0 && (uiState.messages.isNotEmpty() || uiState.isStreaming)) {
            val rawTarget = if (uiState.isStreaming) uiState.messages.size else uiState.messages.size - 1
            val safeTarget = rawTarget.coerceIn(0, totalItems - 1)
            listState.animateScrollToItem(safeTarget)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(PouchlyAccentGlow, PouchlyBg),
                    radius = 900f
                )
            )
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isEmpty) {
                // Centered empty state + composer dock matching HTML Claude-like welcome
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RaccoonMascot(mood = MascotMood.HAPPY, size = 84.dp)
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = remember {
                            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                            val greet = when {
                                hour < 11 -> "Selamat pagi"
                                hour < 15 -> "Selamat siang"
                                hour < 19 -> "Selamat sore"
                                else -> "Selamat malam"
                            }
                            "$greet! Mau mulai dari mana?"
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = PouchlyText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(28.dp))
                    ComposerDock(
                        uiState = uiState,
                        placeholder = hints[hintIndex],
                        modelMenuExpanded = modelMenuExpanded,
                        onToggleModelMenu = { modelMenuExpanded = it },
                        onComposerChange = onComposerChange,
                        onSendOrStop = onSendOrStop,
                        onSelectModel = onSelectModel,
                        onPickFiles = { filePicker.launch(arrayOf("*/*")) },
                        onOpenDraftAttachment = { viewingAttachment = it to true },
                        onRemoveDraftAttachment = onRemoveDraftAttachment
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        if (msg.role == MessageRole.USER) {
                            UserMessageBubble(
                                message = msg,
                                onOpenAttachment = { viewingAttachment = it to false }
                            )
                        } else {
                            val isLastAssistant = msg.id == uiState.messages.lastOrNull()?.id
                            AssistantMessageRow(
                                message = msg,
                                mascotMood = when {
                                    msg.isError -> MascotMood.CONFUSED
                                    isLastAssistant && isIdleSleep -> MascotMood.SLEEPING
                                    else -> MascotMood.HAPPY
                                },
                                showTokenUsage = showTokenUsage,
                                showKeySetupButton = isLastAssistant && uiState.needsApiKeyForProvider != null,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onToast("Jawaban disalin")
                                },
                                onRegenerate = onRegenerate,
                                onToggleLike = { onToggleLike(msg) },
                                onDelete = { onDeleteMessage(msg) },
                                onNavigateToKeys = onNavigateToKeys,
                                onResolveMcp = { callId, approved, session ->
                                    onResolveMcp(msg, callId, approved, session)
                                },
                                onOpenArtifact = onOpenArtifact,
                                onToast = onToast
                            )
                        }
                    }

                    if (uiState.isStreaming) {
                        item(key = "streaming_row") {
                            StreamingAssistantRow(partialText = uiState.streamingBuffer)
                        }
                    }
                }

                ComposerDock(
                    uiState = uiState,
                    placeholder = "Balas Pouchly...",
                    modelMenuExpanded = modelMenuExpanded,
                    onToggleModelMenu = { modelMenuExpanded = it },
                    onComposerChange = onComposerChange,
                    onSendOrStop = onSendOrStop,
                    onSelectModel = onSelectModel,
                    onPickFiles = { filePicker.launch(arrayOf("*/*")) },
                    onOpenDraftAttachment = { viewingAttachment = it to true },
                    onRemoveDraftAttachment = onRemoveDraftAttachment
                )
            }
        }

        AnimatedVisibility(
            visible = showScrollBottom,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 128.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    scope.launch {
                        val last = (uiState.messages.size - 1).coerceAtLeast(0)
                        listState.animateScrollToItem(last)
                    }
                },
                containerColor = PouchlySurface,
                contentColor = PouchlyText,
                shape = CircleShape,
                modifier = Modifier
                    .size(40.dp)
                    .border(1.dp, PouchlyBorderStrong, CircleShape)
            ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Ke bawah", modifier = Modifier.size(18.dp))
            }
        }
    }

    viewingAttachment?.let { (att, editable) ->
        AttachmentViewerDialog(
            attachment = att,
            editable = editable,
            onSaveText = if (editable) {
                { updated -> onUpdateDraftAttachmentText(att.id, updated) }
            } else null,
            onDismiss = { viewingAttachment = null },
            onToast = onToast
        )
    }
}

@Composable
private fun UserMessageBubble(
    message: ChatMessage,
    onOpenAttachment: (Attachment) -> Unit
) {
    val timeText = remember(message.timestampMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMs))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                .background(PouchlySurface2)
                .border(1.dp, PouchlyBorder, RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                .padding(horizontal = 15.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = PouchlyText
            )
            if (message.attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.attachments.forEach { att ->
                        AttachmentCard(
                            attachment = att,
                            removable = false,
                            onClick = { onOpenAttachment(att) },
                            onRemove = {}
                        )
                    }
                }
            }
        }
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelSmall,
            color = PouchlyFaint,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun AssistantMessageRow(
    message: ChatMessage,
    mascotMood: MascotMood,
    showTokenUsage: Boolean,
    showKeySetupButton: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit,
    onNavigateToKeys: () -> Unit,
    onResolveMcp: (toolCallId: String, approved: Boolean, forSession: Boolean) -> Unit,
    onOpenArtifact: (String, String, String) -> Unit,
    onToast: (String) -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PouchlySurface)
                .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            RaccoonMascot(mood = mascotMood, size = 26.dp)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MarkdownMessageContent(
                markdown = message.content,
                onOpenArtifact = onOpenArtifact,
                onCopyToast = onToast
            )

            if (showKeySetupButton) {
                Button(
                    onClick = onNavigateToKeys,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PouchlyAccent,
                        contentColor = PouchlyAccentInk
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Buka Kunci API")
                }
            }

            // MCP Tool Calls & Approval Cards
            message.toolCalls.forEach { call ->
                McpToolCallCard(
                    call = call,
                    onApprove = { forSession -> onResolveMcp(call.id, true, forSession) },
                    onReject = { onResolveMcp(call.id, false, false) }
                )
            }

            // Footer actions + token chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.ContentCopy, "Salin jawaban", tint = PouchlyMuted, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onRegenerate, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Refresh, "Buat ulang", tint = PouchlyMuted, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Rounded.ThumbUp,
                            "Suka",
                            tint = if (message.liked) PouchlyAccent else PouchlyMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (confirmDelete) {
                        TextButton(onClick = { confirmDelete = false; onDelete() }) {
                            Text("Ya", color = PouchlyErr, fontSize = 12.sp)
                        }
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Batal", color = PouchlyMuted, fontSize = 12.sp)
                        }
                    } else {
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = PouchlyMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (showTokenUsage && message.modelName != null && message.durationSec != null) {
                    MonoChip(
                        text = "${message.modelName} · ${String.format(Locale.US, "%.1f", message.durationSec)}s · ${message.tokensIn ?: 0}/${message.tokensOut ?: 0} tok"
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantRow(partialText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PouchlySurface)
                .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            RaccoonMascot(mood = MascotMood.WORKING, size = 26.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            if (partialText.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusDot(color = PouchlyAccent, pulse = true)
                    Text("Berpikir...", style = MaterialTheme.typography.bodyMedium, color = PouchlyFaint)
                }
            } else {
                Text(
                    text = "$partialText▍",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PouchlyText
                )
            }
        }
    }
}

@Composable
private fun McpToolCallCard(
    call: ToolCallRecord,
    onApprove: (forSession: Boolean) -> Unit,
    onReject: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var allowSession by remember { mutableStateOf(false) }
    val resolved = call.approvalState != McpApprovalState.PENDING
    val approved = call.approvalState == McpApprovalState.APPROVED || call.approvalState == McpApprovalState.APPROVED_SESSION

    val borderColor = when {
        !resolved -> PouchlyAccentBorder
        approved -> PouchlyOk.copy(alpha = 0.45f)
        else -> PouchlyBorderStrong
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    !resolved -> PouchlyAccentSoft
                    approved -> PouchlyOkSoft
                    else -> PouchlySurface
                }
            )
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MCP Tool · ${call.toolName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = PouchlyText
                )
                Text(
                    text = call.serverName,
                    style = MaterialTheme.typography.labelSmall,
                    color = PouchlyMuted
                )
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = PouchlyMuted
            )
        }

        if (expanded || !resolved) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PouchlySurface2)
                    .padding(10.dp)
            ) {
                Text(
                    text = call.argumentsJson,
                    fontFamily = PouchlyMonoFont,
                    fontSize = 12.sp,
                    color = PouchlyText
                )
            }
        }

        if (!resolved) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { allowSession = !allowSession }
            ) {
                Checkbox(
                    checked = allowSession,
                    onCheckedChange = { allowSession = it },
                    colors = CheckboxDefaults.colors(checkedColor = PouchlyAccent)
                )
                Text("Izinkan untuk sesi ini", style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onApprove(allowSession) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PouchlyAccent,
                        contentColor = PouchlyAccentInk
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Setujui")
                }
                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Tolak", color = PouchlyText)
                }
            }
        } else {
            val statusText = when {
                !approved -> "Ditolak oleh pengguna"
                call.isError -> "Gagal (${call.durationMs}ms)"
                else -> "Disetujui · ${call.durationMs}ms"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = if (approved && !call.isError) PouchlyOk else if (call.isError) PouchlyErr else PouchlyMuted
            )
            call.resultText?.let { res ->
                Text(
                    text = res,
                    fontFamily = PouchlyMonoFont,
                    fontSize = 11.5.sp,
                    color = PouchlyMuted
                )
            }
        }
    }
}

@Composable
private fun AttachmentCard(
    attachment: Attachment,
    removable: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PouchlySurface)
            .border(1.dp, PouchlyBorderStrong, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MonoChip(text = attachment.extensionBadge)
            Text(
                text = attachment.name,
                style = MaterialTheme.typography.labelMedium,
                color = PouchlyText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (removable) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(PouchlyText)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Hapus ${attachment.name}",
                    tint = PouchlyBg,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ComposerDock(
    uiState: ChatUiState,
    placeholder: String,
    modelMenuExpanded: Boolean,
    onToggleModelMenu: (Boolean) -> Unit,
    onComposerChange: (String) -> Unit,
    onSendOrStop: () -> Unit,
    onSelectModel: (AiModel) -> Unit,
    onPickFiles: () -> Unit,
    onOpenDraftAttachment: (Attachment) -> Unit,
    onRemoveDraftAttachment: (String) -> Unit
) {
    val canSend = uiState.isStreaming || uiState.composerText.isNotBlank() || uiState.draftAttachments.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (uiState.draftAttachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.draftAttachments.forEach { att ->
                    AttachmentCard(
                        attachment = att,
                        removable = true,
                        onClick = { onOpenDraftAttachment(att) },
                        onRemove = { onRemoveDraftAttachment(att.id) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PouchlySurface)
                .border(1.dp, PouchlyBorderStrong, RoundedCornerShape(22.dp))
                .padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = uiState.composerText,
                onValueChange = onComposerChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = PouchlyText),
                cursorBrush = SolidColor(PouchlyAccent),
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                decorationBox = { inner ->
                    if (uiState.composerText.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PouchlyFaint
                        )
                    }
                    inner()
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onPickFiles, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.AttachFile,
                        contentDescription = "Tambah lampiran",
                        tint = PouchlyMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(PouchlySurface2)
                            .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp))
                            .clickable { onToggleModelMenu(true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = uiState.activeModel.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = PouchlyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 150.dp)
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = PouchlyMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = modelMenuExpanded,
                        onDismissRequest = { onToggleModelMenu(false) },
                        modifier = Modifier
                            .background(PouchlySurface)
                            .widthIn(min = 240.dp)
                    ) {
                        AiProviderCatalog.allModels.forEach { model ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                model.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (model.displayName == uiState.activeModel.displayName) PouchlyAccent else PouchlyText
                                            )
                                            Text(
                                                "${model.providerId} · ${model.contextWindow}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PouchlyFaint
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        TierBadge(tier = model.tier)
                                    }
                                },
                                onClick = {
                                    onToggleModelMenu(false)
                                    onSelectModel(model)
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                if (uiState.composerText.isNotEmpty()) {
                    Text(
                        text = TokenEstimator.formatCounter(uiState.composerText),
                        style = MaterialTheme.typography.labelSmall,
                        color = PouchlyFaint,
                        maxLines = 1
                    )
                }

                Surface(
                    onClick = onSendOrStop,
                    enabled = canSend,
                    shape = CircleShape,
                    color = when {
                        uiState.isStreaming -> PouchlySurface3
                        canSend -> PouchlyAccent
                        else -> PouchlyAccent.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isStreaming) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                            contentDescription = if (uiState.isStreaming) "Hentikan" else "Kirim",
                            tint = if (uiState.isStreaming) PouchlyText else PouchlyAccentInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
