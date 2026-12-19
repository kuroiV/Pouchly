package com.pouchly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentBorder
import com.pouchly.app.ui.theme.PouchlyAccentInk
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlySurface
import com.pouchly.app.ui.theme.PouchlySurface3
import com.pouchly.app.ui.theme.PouchlyText

private data class OnboardStepData(
    val mood: MascotMood,
    val title: String,
    val description: String
)

private val onboardSteps = listOf(
    OnboardStepData(
        mood = MascotMood.HAPPY,
        title = "1. Tambah kunci API",
        description = "Hubungkan provider favoritmu di halaman Kunci API agar bisa memilih berbagai model dalam satu tempat."
    ),
    OnboardStepData(
        mood = MascotMood.WORKING,
        title = "2. Pilih model AI",
        description = "Pakai Gemini Flash atau Llama 70B yang gratis, atau aktifkan Claude Sonnet 5.5 untuk analisis mendalam."
    ),
    OnboardStepData(
        mood = MascotMood.SURPRISED,
        title = "3. Kirim chat pertama",
        description = "Lampiran disimpan di kantong Pouchly, dan setiap aksi MCP akan meminta persetujuanmu terlebih dulu."
    )
)

@Composable
fun OnboardingDialog(
    onComplete: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = onboardSteps[stepIndex]

    Dialog(onDismissRequest = onComplete) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PouchlySurface)
                .border(1.dp, PouchlyAccentBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RaccoonMascot(mood = step.mood, size = 88.dp)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                onboardSteps.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (idx == stepIndex) PouchlyAccent else PouchlySurface3)
                    )
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.headlineSmall,
                color = PouchlyText,
                textAlign = TextAlign.Center
            )
            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = PouchlyMuted,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onComplete) {
                    Text("Lewati", color = PouchlyMuted)
                }
                Button(
                    onClick = {
                        if (stepIndex < onboardSteps.lastIndex) stepIndex++
                        else onComplete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PouchlyAccent,
                        contentColor = PouchlyAccentInk
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (stepIndex == onboardSteps.lastIndex) "Mulai pakai" else "Lanjut")
                }
            }
        }
    }
}
