package com.pouchly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.Artifact
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyBgElevated
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface3
import com.pouchly.app.ui.theme.PouchlyText

@Composable
fun ArtifactBottomSheet(
    artifact: Artifact?,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPreview by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PouchlyBgElevated,
        contentColor = PouchlyText
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PouchlySurface)
                        .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TabPill("Kode", !showPreview) { showPreview = false }
                    TabPill("Pratinjau", showPreview) { showPreview = true }
                }
                Row {
                    IconButton(onClick = {
                        val content = artifact?.content
                        if (content.isNullOrBlank()) {
                            onToast("Belum ada artefak untuk disalin")
                        } else {
                            clipboard.setText(AnnotatedString(content))
                            onToast("Artefak disalin")
                        }
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin artefak", tint = PouchlyMuted)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup panel artefak", tint = PouchlyMuted)
                    }
                }
            }
            HorizontalDivider(color = PouchlyBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                if (artifact == null || artifact.content.isBlank()) {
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
                            "Belum ada artefak. Kode atau dokumen dari jawaban AI akan muncul di sini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PouchlyMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (!showPreview) {
                    CodeBlockCard(
                        language = artifact.name,
                        code = artifact.content,
                        onCopy = { onToast("Artefak disalin") }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PouchlySurface)
                            .border(1.dp, PouchlyBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        when (artifact.language.lowercase()) {
                            "md", "markdown", "txt", "text" -> {
                                MarkdownMessageContent(
                                    markdown = artifact.content,
                                    onCopyToast = onToast
                                )
                            }
                            "json" -> {
                                Text(
                                    text = highlightCode(artifact.content),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PouchlyText
                                )
                            }
                            else -> {
                                Text(
                                    text = "Pratinjau terender belum tersedia untuk format .${artifact.language}. Gunakan tab Kode untuk melihat dan menyalin isi artefak.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PouchlyMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) PouchlySurface3 else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) PouchlyAccent else PouchlyMuted
        )
    }
}
