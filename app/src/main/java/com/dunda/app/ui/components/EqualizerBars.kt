package com.dunda.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * Four dancing bars marking the song that's playing — frozen mid-pose when
 * paused. Each bar runs its own tempo so they never sync up.
 */
@Composable
fun EqualizerBars(
    color: Color,
    animating: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val b1 by transition.animateFloat(
        0.30f, 0.95f,
        infiniteRepeatable(tween(400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by transition.animateFloat(
        0.90f, 0.35f,
        infiniteRepeatable(tween(330, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by transition.animateFloat(
        0.45f, 1.00f,
        infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val b4 by transition.animateFloat(
        1.00f, 0.40f,
        infiniteRepeatable(tween(370, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4",
    )
    val heights = if (animating) listOf(b1, b2, b3, b4) else listOf(0.45f, 0.75f, 0.55f, 0.85f)

    Canvas(modifier) {
        val gap = 0.6f
        val barWidth = size.width / (4 + 3 * gap)
        heights.forEachIndexed { i, h ->
            val x = i * barWidth * (1 + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height * (1 - h)),
                size = Size(barWidth, size.height * h),
                cornerRadius = CornerRadius(barWidth / 2),
            )
        }
    }
}
