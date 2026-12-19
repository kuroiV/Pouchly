package com.pouchly.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pouchly.app.domain.model.Attachment
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyMonoFont
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlyText
import java.io.File

@Composable
fun AttachmentViewerDialog(
    attachment: Attachment,
    editable: Boolean,
    onSaveText: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editing by remember { mutableStateOf(false) }
    var draftText by remember(attachment.id) { mutableStateOf(attachment.textContent.orEmpty()) }

    val imageBitmap = remember(attachment.localFilePath) {
        val path = attachment.localFilePath
        if (attachment.isImage && !path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else null
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PouchlyBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = PouchlyText)
                }
                Text(
                    text = attachment.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = PouchlyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (editable && !attachment.isImage) {
                    IconButton(onClick = {
                        if (editing) {
                            onSaveText?.invoke(draftText)
                            editing = false
                            onToast("Perubahan disimpan")
                        } else {
                            editing = true
                        }
                    }) {
                        Icon(
                            if (editing) Icons.Rounded.Check else Icons.Rounded.Edit,
                            contentDescription = if (editing) "Simpan" else "Edit",
                            tint = if (editing) PouchlyAccent else PouchlyMuted
                        )
                    }
                }
                if (!attachment.isImage) {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(draftText))
                        onToast("Teks disalin")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin", tint = PouchlyMuted)
                    }
                }
            }
            HorizontalDivider(color = PouchlyBorder)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                if (attachment.isImage) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = attachment.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PouchlySurface)
                                .border(1.dp, PouchlyBorder, RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(
                        text = buildString {
                            append("Lampiran gambar: ${attachment.name} (${attachment.mimeType})")
                            if (attachment.byteSize > 0) {
                                append(" · ${attachment.byteSize / 1024} KB")
                            }
                            if (imageBitmap == null) {
                                append("\nPratinjau lokal tidak tersedia (file sudah dihapus atau dipindahkan).")
                            } else {
                                append("\nGambar terkompresi disimpan secara privat dan dikirim sebagai data gambar ke model AI vision.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PouchlyMuted
                    )
                } else if (editing) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = PouchlyMonoFont,
                            color = PouchlyText
                        )
                    )
                } else {
                    Text(
                        text = draftText.ifEmpty { "(Lampiran kosong)" },
                        fontFamily = PouchlyMonoFont,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PouchlyText
                    )
                }
            }
        }
    }
}
