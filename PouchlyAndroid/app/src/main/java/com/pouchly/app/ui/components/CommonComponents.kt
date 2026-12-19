package com.pouchly.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pouchly.app.domain.model.ConnectionStatus
import com.pouchly.app.domain.model.ModelTier
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentSoft
import com.pouchly.app.ui.theme.PouchlyBorder
import com.pouchly.app.ui.theme.PouchlyErr
import com.pouchly.app.ui.theme.PouchlyErrSoft
import com.pouchly.app.ui.theme.PouchlyFaint
import com.pouchly.app.ui.theme.PouchlyMuted
import com.pouchly.app.ui.theme.PouchlyOk
import com.pouchly.app.ui.theme.PouchlyOkSoft
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlyWarn
import com.pouchly.app.ui.theme.PouchlyWarnSoft

@Composable
fun TierBadge(tier: ModelTier, modifier: Modifier = Modifier) {
    val (bg, fg) = when (tier) {
        ModelTier.FREE -> PouchlyOkSoft to PouchlyOk
        ModelTier.PAID -> PouchlyAccentSoft to PouchlyAccent
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tier.labelId,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun StatusDot(
    color: Color,
    pulse: Boolean = false,
    size: Dp = 7.dp
) {
    val alpha = if (pulse) {
        val t = rememberInfiniteTransition(label = "dot_pulse")
        val a by t.animateFloat(
            initialValue = 1f,
            targetValue = 0.4f,
            animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
            label = "dot_alpha"
        )
        a
    } else 1f

    Box(
        modifier = Modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun ConnectionStatusBadge(
    status: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, dotPulse) = when (status) {
        ConnectionStatus.CONNECTED -> Triple(PouchlyOkSoft, PouchlyOk, true)
        ConnectionStatus.REJECTED -> Triple(PouchlyErrSoft, PouchlyErr, false)
        ConnectionStatus.UNTESTED -> Triple(PouchlyWarnSoft, PouchlyWarn, false)
        ConnectionStatus.OFFLINE -> Triple(PouchlySurface2, PouchlyFaint, false)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusDot(color = fg, pulse = dotPulse)
        Text(
            text = status.labelId,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun ProviderAvatar(
    providerId: String,
    size: Dp = 34.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(PouchlySurface2)
            .border(1.dp, PouchlyBorder, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = providerId.take(1).uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = PouchlyAccent
        )
    }
}

@Composable
fun MonoChip(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(PouchlySurface2)
            .border(1.dp, PouchlyBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = PouchlyMuted,
            maxLines = 1
        )
    }
}
