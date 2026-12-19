package com.pouchly.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pouchly.app.domain.model.MascotMood
import com.pouchly.app.ui.theme.MascotCheek
import com.pouchly.app.ui.theme.MascotEarDark
import com.pouchly.app.ui.theme.MascotEarIn
import com.pouchly.app.ui.theme.MascotFur
import com.pouchly.app.ui.theme.MascotFurHi
import com.pouchly.app.ui.theme.MascotMask
import com.pouchly.app.ui.theme.MascotMouth
import com.pouchly.app.ui.theme.MascotMuzzle
import com.pouchly.app.ui.theme.MascotNose
import com.pouchly.app.ui.theme.MascotOutline
import com.pouchly.app.ui.theme.MascotShadow
import com.pouchly.app.ui.theme.MascotWhisker
import com.pouchly.app.ui.theme.PouchlyAccent
import com.pouchly.app.ui.theme.PouchlyAccentBorder
import com.pouchly.app.ui.theme.PouchlySurface2
import com.pouchly.app.ui.theme.PouchlySurface3
import com.pouchly.app.ui.theme.PouchlyText
import kotlinx.coroutines.delay

/**
 * Native Compose Canvas rendering of the Pouchly Raccoon app logo (exact match to HTML SVG).
 */
@Composable
fun PouchlyLogoIcon(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 64f
        val sy = this.size.height / 64f
        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

        drawRoundRect(
            color = PouchlySurface2,
            topLeft = Offset.Zero,
            size = this.size,
            cornerRadius = CornerRadius(16f * sx, 16f * sy)
        )
        drawRoundRect(
            color = PouchlyAccentBorder,
            topLeft = Offset(sx, sy),
            size = Size(this.size.width - 2f * sx, this.size.height - 2f * sy),
            cornerRadius = CornerRadius(15f * sx, 15f * sy),
            style = Stroke(width = 2f * sx)
        )

        // Ears
        val earL = Path().apply {
            moveTo(17f * sx, 24f * sy); lineTo(13f * sx, 11f * sy); lineTo(25f * sx, 18f * sy); close()
        }
        val earR = Path().apply {
            moveTo(47f * sx, 24f * sy); lineTo(51f * sx, 11f * sy); lineTo(39f * sx, 18f * sy); close()
        }
        drawPath(earL, MascotEarDark)
        drawPath(earR, MascotEarDark)

        // Head
        drawCircle(color = MascotFur, radius = 17f * sx, center = p(32f, 34f))
        drawCircle(color = MascotOutline, radius = 17f * sx, center = p(32f, 34f), style = Stroke(1.4f * sx))

        // Mask
        val mask = Path().apply {
            moveTo(16f * sx, 33f * sy)
            cubicTo(20f * sx, 26f * sy, 27f * sx, 26f * sy, 32f * sx, 30f * sy)
            cubicTo(37f * sx, 26f * sy, 44f * sx, 26f * sy, 48f * sx, 33f * sy)
            cubicTo(47f * sx, 39f * sy, 41f * sx, 40f * sy, 35f * sx, 37f * sy)
            cubicTo(33f * sx, 36f * sy, 31f * sx, 36f * sy, 29f * sx, 37f * sy)
            cubicTo(23f * sx, 40f * sy, 17f * sx, 39f * sy, 16f * sx, 33f * sy)
            close()
        }
        drawPath(mask, MascotMask)

        // Eyes
        drawCircle(color = PouchlyText, radius = 2.8f * sx, center = p(25.5f, 33.5f))
        drawCircle(color = PouchlyText, radius = 2.8f * sx, center = p(38.5f, 33.5f))
        drawCircle(color = MascotNose, radius = 1.4f * sx, center = p(25.5f, 33.5f))
        drawCircle(color = MascotNose, radius = 1.4f * sx, center = p(38.5f, 33.5f))

        // Muzzle & Nose
        drawOval(color = MascotMuzzle, topLeft = p(24f, 36f), size = Size(16f * sx, 12f * sy))
        drawCircle(color = MascotNose, radius = 2.4f * sx, center = p(32f, 40f))

        // Copper dot badge
        drawCircle(color = PouchlyAccent, radius = 4f * sx, center = p(50f, 14f))
    }
}

/**
 * Animated Pouchly Raccoon Mascot supporting all 5 moods from the original HTML:
 * HAPPY (float), WORKING (sway + laptop), SLEEPING (breathe + closed eyes),
 * CONFUSED (tilt + uneven eyes), SURPRISED (pop + wide eyes).
 */
@Composable
fun RaccoonMascot(
    mood: MascotMood = MascotMood.HAPPY,
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mascot_${mood.name}")
    val animValue by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    MascotMood.HAPPY -> 1800
                    MascotMood.WORKING -> 950
                    MascotMood.SLEEPING -> 2000
                    MascotMood.CONFUSED -> 1900
                    MascotMood.SURPRISED -> 1200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_motion"
    )

    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(mood) {
        if (mood == MascotMood.SLEEPING) {
            blinking = false
            return@LaunchedEffect
        }
        while (true) {
            delay((3000L..5500L).random())
            blinking = true
            delay(130L)
            blinking = false
        }
    }

    val motionModifier = modifier
        .size(size)
        .graphicsLayer {
            when (mood) {
                MascotMood.HAPPY -> translationY = -animValue * 4f.dp.toPx()
                MascotMood.WORKING -> {
                    rotationZ = -2.5f + animValue * 5f
                    translationY = -animValue * 1.5f.dp.toPx()
                }
                MascotMood.SLEEPING -> {
                    scaleX = 1f + animValue * 0.03f
                    scaleY = 1f - animValue * 0.03f
                }
                MascotMood.CONFUSED -> rotationZ = -animValue * 5f
                MascotMood.SURPRISED -> {
                    translationY = -animValue * 5f.dp.toPx()
                    val s = 1f + animValue * 0.04f
                    scaleX = s
                    scaleY = s
                }
            }
        }

    Canvas(modifier = motionModifier) {
        val sx = this.size.width / 96f
        val sy = this.size.height / 96f

        // Ground shadow
        drawOval(
            color = MascotShadow,
            topLeft = Offset(26f * sx, 78.5f * sy),
            size = Size(44f * sx, 9f * sy)
        )

        // Left Ear
        drawPath(
            Path().apply {
                moveTo(23f * sx, 36f * sy)
                lineTo(16f * sx, 14f * sy)
                lineTo(36f * sx, 22f * sy)
                close()
            },
            MascotEarDark
        )
        drawPath(
            Path().apply {
                moveTo(24f * sx, 31f * sy)
                lineTo(20f * sx, 18.5f * sy)
                lineTo(31f * sx, 25f * sy)
                close()
            },
            MascotEarIn
        )

        // Right Ear
        drawPath(
            Path().apply {
                moveTo(73f * sx, 36f * sy)
                lineTo(80f * sx, 14f * sy)
                lineTo(60f * sx, 22f * sy)
                close()
            },
            MascotEarDark
        )
        drawPath(
            Path().apply {
                moveTo(72f * sx, 31f * sy)
                lineTo(76f * sx, 18.5f * sy)
                lineTo(65f * sx, 25f * sy)
                close()
            },
            MascotEarIn
        )

        // Main Head
        val head = Path().apply {
            moveTo(16f * sx, 50f * sy)
            cubicTo(16f * sx, 32f * sy, 30f * sx, 20f * sy, 48f * sx, 20f * sy)
            cubicTo(66f * sx, 20f * sy, 80f * sx, 32f * sy, 80f * sx, 50f * sy)
            cubicTo(80f * sx, 67f * sy, 66f * sx, 76f * sy, 48f * sx, 76f * sy)
            cubicTo(30f * sx, 76f * sy, 16f * sx, 67f * sy, 16f * sx, 50f * sy)
            close()
        }
        drawPath(head, MascotFur)
        drawPath(head, MascotOutline, style = Stroke(width = 1.8f * sx))

        // Forehead Fur Highlight
        val hi = Path().apply {
            moveTo(28f * sx, 29f * sy)
            cubicTo(35f * sx, 23f * sy, 42f * sx, 22f * sy, 48f * sx, 22f * sy)
            cubicTo(54f * sx, 22f * sy, 61f * sx, 23f * sy, 68f * sx, 29f * sy)
            cubicTo(60f * sx, 27f * sy, 54f * sx, 26f * sy, 48f * sx, 26f * sy)
            cubicTo(42f * sx, 26f * sy, 36f * sx, 27f * sy, 28f * sx, 29f * sy)
            close()
        }
        drawPath(hi, MascotFurHi.copy(alpha = 0.55f))

        // Bandit Mask
        val mask = Path().apply {
            moveTo(18.5f * sx, 48f * sy)
            cubicTo(23f * sx, 39f * sy, 34f * sx, 37f * sy, 48f * sx, 44f * sy)
            cubicTo(62f * sx, 37f * sy, 73f * sx, 39f * sy, 77.5f * sx, 48f * sy)
            cubicTo(77.5f * sx, 57f * sy, 69f * sx, 60f * sy, 58f * sx, 55.5f * sy)
            cubicTo(52f * sx, 53f * sy, 44f * sx, 53f * sy, 38f * sx, 55.5f * sy)
            cubicTo(27f * sx, 60f * sy, 18.5f * sx, 57f * sy, 18.5f * sx, 48f * sy)
            close()
        }
        drawPath(mask, MascotMask)

        // Muzzle
        drawOval(
            color = MascotMuzzle,
            topLeft = Offset(33.5f * sx, 50.5f * sy),
            size = Size(29f * sx, 22f * sy)
        )
        drawOval(
            color = MascotOutline,
            topLeft = Offset(33.5f * sx, 50.5f * sy),
            size = Size(29f * sx, 22f * sy),
            style = Stroke(1.2f * sx)
        )

        // Copper Cheeks
        drawOval(MascotCheek, Offset(24.8f * sx, 56.6f * sy), Size(8.4f * sx, 4.8f * sy))
        drawOval(MascotCheek, Offset(62.8f * sx, 56.6f * sy), Size(8.4f * sx, 4.8f * sy))

        // Whiskers
        val ws = 1.2f * sx
        drawLine(MascotWhisker, Offset(28f * sx, 60f * sy), Offset(17f * sx, 58f * sy), ws, StrokeCap.Round)
        drawLine(MascotWhisker, Offset(28f * sx, 63f * sy), Offset(17.5f * sx, 64f * sy), ws, StrokeCap.Round)
        drawLine(MascotWhisker, Offset(68f * sx, 60f * sy), Offset(79f * sx, 58f * sy), ws, StrokeCap.Round)
        drawLine(MascotWhisker, Offset(68f * sx, 63f * sy), Offset(78.5f * sx, 64f * sy), ws, StrokeCap.Round)

        // Eyes by mood
        drawMascotEyes(mood, blinking, sx, sy)

        // Nose + glint
        val nose = Path().apply {
            moveTo(43.5f * sx, 57.5f * sy)
            cubicTo(43.5f * sx, 55.8f * sy, 45.6f * sx, 54.8f * sy, 48f * sx, 54.8f * sy)
            cubicTo(50.4f * sx, 54.8f * sy, 52.5f * sx, 55.8f * sy, 52.5f * sx, 57.5f * sy)
            cubicTo(52.5f * sx, 59.5f * sy, 49.9f * sx, 61f * sy, 48f * sx, 61f * sy)
            cubicTo(46.1f * sx, 61f * sy, 43.5f * sx, 59.5f * sy, 43.5f * sx, 57.5f * sy)
            close()
        }
        drawPath(nose, MascotNose)
        drawOval(Color.White.copy(alpha = 0.4f), Offset(45.2f * sx, 55.7f * sy), Size(2.8f * sx, 1.6f * sy))

        // Mouth & Mood Extras
        when (mood) {
            MascotMood.HAPPY -> {
                drawPath(
                    Path().apply {
                        moveTo(43f * sx, 64.5f * sy)
                        cubicTo(45f * sx, 67.5f * sy, 51f * sx, 67.5f * sy, 53f * sx, 64.5f * sy)
                    },
                    MascotMouth,
                    style = Stroke(2.1f * sx, cap = StrokeCap.Round)
                )
            }
            MascotMood.WORKING -> {
                drawLine(MascotMouth, Offset(44f * sx, 65f * sy), Offset(52f * sx, 65f * sy), 2f * sx, StrokeCap.Round)
                // Mini Laptop
                drawRoundRect(
                    color = PouchlySurface3,
                    topLeft = Offset(27f * sx, 71f * sy),
                    size = Size(42f * sx, 10f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy)
                )
                drawRoundRect(
                    color = PouchlyAccentBorder,
                    topLeft = Offset(27f * sx, 71f * sy),
                    size = Size(42f * sx, 10f * sy),
                    cornerRadius = CornerRadius(3f * sx, 3f * sy),
                    style = Stroke(1.3f * sx)
                )
                drawRoundRect(
                    color = PouchlyAccent,
                    topLeft = Offset(39f * sx, 74.5f * sy),
                    size = Size(18f * sx, 3f * sy),
                    cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy)
                )
            }
            MascotMood.SLEEPING -> {
                drawCircle(MascotMouth, radius = 2.2f * sx, center = Offset(48f * sx, 65.2f * sy))
                // Small Z shapes in copper
                val zPath = Path().apply {
                    moveTo(67f * sx, 18f * sy)
                    lineTo(74f * sx, 18f * sy)
                    lineTo(67f * sx, 25f * sy)
                    lineTo(74f * sx, 25f * sy)
                }
                drawPath(zPath, PouchlyAccent, style = Stroke(1.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            MascotMood.CONFUSED -> {
                drawPath(
                    Path().apply {
                        moveTo(43f * sx, 65f * sy)
                        cubicTo(45f * sx, 63.4f * sy, 47f * sx, 66.2f * sy, 49f * sx, 64.6f * sy)
                        cubicTo(51f * sx, 63f * sy, 52.5f * sx, 65.8f * sy, 54f * sx, 64.6f * sy)
                    },
                    MascotMouth,
                    style = Stroke(2f * sx, cap = StrokeCap.Round)
                )
                // Question mark
                val qPath = Path().apply {
                    moveTo(71f * sx, 16f * sy)
                    cubicTo(71f * sx, 11f * sy, 79f * sx, 11f * sy, 79f * sx, 16f * sy)
                    cubicTo(79f * sx, 19.5f * sy, 75f * sx, 20f * sy, 75f * sx, 23f * sy)
                }
                drawPath(qPath, PouchlyAccent, style = Stroke(2.2f * sx, cap = StrokeCap.Round))
                drawCircle(PouchlyAccent, radius = 1.5f * sx, center = Offset(75f * sx, 26.8f * sy))
            }
            MascotMood.SURPRISED -> {
                drawCircle(MascotMouth, radius = 3.3f * sx, center = Offset(48f * sx, 65.5f * sy))
                // Exclamation mark
                drawLine(PouchlyAccent, Offset(75f * sx, 11f * sy), Offset(75f * sx, 21f * sy), 2.5f * sx, StrokeCap.Round)
                drawCircle(PouchlyAccent, radius = 1.6f * sx, center = Offset(75f * sx, 26f * sy))
            }
        }
    }
}

private fun DrawScope.drawMascotEyes(
    mood: MascotMood,
    blinking: Boolean,
    sx: Float,
    sy: Float
) {
    if (mood == MascotMood.SLEEPING || blinking) {
        drawPath(
            Path().apply {
                moveTo(31.5f * sx, 49f * sy)
                cubicTo(33.5f * sx, 51.8f * sy, 38.5f * sx, 51.8f * sy, 40.5f * sx, 49f * sy)
            },
            PouchlyText,
            style = Stroke(2.1f * sx, cap = StrokeCap.Round)
        )
        drawPath(
            Path().apply {
                moveTo(55.5f * sx, 49f * sy)
                cubicTo(57.5f * sx, 51.8f * sy, 62.5f * sx, 51.8f * sy, 64.5f * sx, 49f * sy)
            },
            PouchlyText,
            style = Stroke(2.1f * sx, cap = StrokeCap.Round)
        )
        return
    }

    when (mood) {
        MascotMood.HAPPY -> {
            drawCircle(PouchlyText, 4.3f * sx, Offset(36f * sx, 48.5f * sy))
            drawCircle(PouchlyText, 4.3f * sx, Offset(60f * sx, 48.5f * sy))
            drawCircle(MascotNose, 2.1f * sx, Offset(36f * sx, 48.5f * sy))
            drawCircle(MascotNose, 2.1f * sx, Offset(60f * sx, 48.5f * sy))
            drawCircle(PouchlyText, 0.8f * sx, Offset(35.1f * sx, 47.4f * sy))
            drawCircle(PouchlyText, 0.8f * sx, Offset(59.1f * sx, 47.4f * sy))
        }
        MascotMood.WORKING -> {
            drawRoundRect(PouchlyText, Offset(31f * sx, 45f * sy), Size(10f * sx, 7f * sy), CornerRadius(3f * sx, 3f * sy))
            drawRoundRect(PouchlyText, Offset(55f * sx, 45f * sy), Size(10f * sx, 7f * sy), CornerRadius(3f * sx, 3f * sy))
            drawCircle(MascotNose, 2f * sx, Offset(36f * sx, 48.8f * sy))
            drawCircle(MascotNose, 2f * sx, Offset(60f * sx, 48.8f * sy))
            drawCircle(PouchlyText, 0.7f * sx, Offset(35.2f * sx, 47.8f * sy))
            drawCircle(PouchlyText, 0.7f * sx, Offset(59.2f * sx, 47.8f * sy))
        }
        MascotMood.CONFUSED -> {
            drawCircle(PouchlyText, 3.5f * sx, Offset(36f * sx, 49f * sy))
            drawCircle(PouchlyText, 4.6f * sx, Offset(60f * sx, 48f * sy))
            drawCircle(MascotNose, 1.8f * sx, Offset(36f * sx, 49f * sy))
            drawCircle(MascotNose, 2.2f * sx, Offset(60f * sx, 48f * sy))
            drawCircle(PouchlyText, 0.8f * sx, Offset(59.1f * sx, 46.9f * sy))
        }
        MascotMood.SURPRISED -> {
            drawCircle(PouchlyText, 5f * sx, Offset(36f * sx, 48.5f * sy))
            drawCircle(PouchlyText, 5f * sx, Offset(60f * sx, 48.5f * sy))
            drawCircle(MascotNose, 2.2f * sx, Offset(36f * sx, 48.5f * sy))
            drawCircle(MascotNose, 2.2f * sx, Offset(60f * sx, 48.5f * sy))
            drawCircle(PouchlyText, 0.9f * sx, Offset(34.9f * sx, 47.3f * sy))
            drawCircle(PouchlyText, 0.9f * sx, Offset(58.9f * sx, 47.3f * sy))
        }
        MascotMood.SLEEPING -> Unit
    }
}
