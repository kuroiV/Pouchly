package com.pouchly.app.ui.screens.models

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.AiModel
import com.pouchly.app.domain.model.AiProviderCatalog
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.domain.model.ModelTier
import com.pouchly.app.ui.components.ProviderAvatar
import com.pouchly.app.ui.components.RaccoonMascot
import com.pouchly.app.ui.components.StatusDot
import com.pouchly.app.ui.components.TierBadge
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentBorder
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyAccentSoft
import com.pouchly.app.ui.theme.PouchlyBg
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlyOk
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlySurface3
import com.pouchly.app.ui.theme.PouchlyText

@Composable
fun ModelsScreen(
    activeModel: AiModel,
    onSelectModelAndOpenChat: (AiModel) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Semua") }

    val models = remember(query, filter) {
        val q = query.trim().lowercase()
        AiProviderCatalog.allModels.filter { m ->
            val tierMatch = when (filter) {
                "Gratis" -> m.tier == ModelTier.FREE
                "Berbayar" -> m.tier == ModelTier.PAID
                else -> true
            }
            val queryMatch = q.isEmpty() ||
                m.displayName.lowercase().contains(q) ||
                m.providerId.lowercase().contains(q)
            tierMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PouchlyBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pustaka model", style = MaterialTheme.typography.displaySmall, color = PouchlyText)
                Text(
                    "Pilih model AI untuk chat baru atau aktifkan langsung di composer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PouchlyMuted
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari model...", color = PouchlyFaint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PouchlyFaint) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PouchlySurface,
                    unfocusedContainerColor = PouchlySurface,
                    focusedBorderColor = PouchlyAccentBorder,
                    unfocusedBorderColor = PouchlyBorder,
                    focusedTextColor = PouchlyText,
                    unfocusedTextColor = PouchlyText
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PouchlySurface)
                    .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Semua", "Gratis", "Berbayar").forEach { label ->
                    val selected = filter == label
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) PouchlySurface3 else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { filter = label }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) PouchlyText else PouchlyMuted
                        )
                    }
                }
            }
        }

        if (models.isEmpty()) {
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
                    RaccoonMascot(mood = MascotMood.CONFUSED, size = 72.dp)
                    Text("Model tidak ditemukan untuk kata kunci tersebut.", color = PouchlyMuted)
                }
            }
        } else {
            items(models, key = { "${it.providerId}_${it.displayName}" }) { model ->
                val isActive = model.displayName == activeModel.displayName
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isActive) PouchlyAccentSoft else PouchlySurface)
                        .border(
                            1.dp,
                            if (isActive) PouchlyAccentBorder else PouchlyBorder,
                            RoundedCornerShape(18.dp)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ProviderAvatar(providerId = model.providerId)
                            Column {
                                Text(model.displayName, style = MaterialTheme.typography.titleMedium, color = PouchlyText)
                                Text(model.providerId, style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                            }
                        }
                        TierBadge(tier = model.tier)
                    }

                    Text(model.description, style = MaterialTheme.typography.bodySmall, color = PouchlyMuted)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(model.contextWindow, style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                        Text("·", style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                        Text(model.priceLabel, style = MaterialTheme.typography.labelSmall, color = PouchlyFaint)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusDot(color = if (isActive) PouchlyOk else PouchlyFaint, pulse = isActive)
                            Text(
                                if (isActive) "Aktif" else "Siap",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) PouchlyOk else PouchlyMuted
                            )
                        }
                        if (isActive) {
                            OutlinedButton(
                                onClick = { onSelectModelAndOpenChat(model) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Buka chat", color = PouchlyText)
                            }
                        } else {
                            Button(
                                onClick = { onSelectModelAndOpenChat(model) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PouchlyAccent,
                                    contentColor = PouchlyAccentInk
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Pakai di chat")
                            }
                        }
                    }
                }
            }
        }
    }
}
