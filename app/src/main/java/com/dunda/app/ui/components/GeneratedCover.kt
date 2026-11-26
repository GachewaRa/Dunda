package com.dunda.app.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Deterministic cover palette: the same song always gets the same two colors,
 * derived from its title+artist, so generated covers are stable across
 * sessions and match the player's glow for art-less songs.
 */
fun generatedCoverColors(title: String, artist: String): Pair<Color, Color> {
    val seed = (title.trim().lowercase() + "|" + artist.trim().lowercase()).hashCode()
    val hue = ((seed % 360) + 360) % 360
    val hue2 = (hue + 36 + ((seed shr 8) and 31)) % 360
    val vibrant = Color.hsv(hue.toFloat(), 0.58f, 0.88f)
    val deep = Color.hsv(hue2.toFloat(), 0.60f, 0.24f)
    return vibrant to deep
}

/**
 * A generated album cover for songs with no embedded art: a seeded two-tone
 * gradient with soft color blooms and the title's initial. Pure function of
 * (title, artist) — no randomness, no storage.
 */
@Composable
fun GeneratedCover(
    title: String,
    artist: String,
    modifier: Modifier = Modifier,
) {
    val seed = remember(title, artist) {
        (title.trim().lowercase() + "|" + artist.trim().lowercase()).hashCode()
    }
    val colors = remember(title, artist) { generatedCoverColors(title, artist) }
    val vibrant = colors.first
    val deep = colors.second
    val initial = remember(title) {
        title.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "♪"
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Scale the initial with the tile: ~40% of the edge.
        val fontSize = (maxWidth.value * 0.40f).sp

        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    // Dark diagonal base; direction flips with the seed.
                    val flip = (seed and 1) == 0
                    drawRect(
                        Brush.linearGradient(
                            colors = listOf(deep, Color.hsv(0f, 0f, 0.07f)),
                            start = if (flip) Offset.Zero else Offset(w, 0f),
                            end = if (flip) Offset(w, h) else Offset(0f, h),
                        )
                    )
                    // Two soft blooms of the vibrant hue, placed by seed bits.
                    fun frac(bits: Int): Float = ((seed shr bits) and 0xFF) / 255f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(vibrant.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(w * (0.15f + 0.7f * frac(4)), h * (0.15f + 0.7f * frac(12))),
                            radius = w * 0.75f,
                        ),
                        radius = w * 0.75f,
                        center = Offset(w * (0.15f + 0.7f * frac(4)), h * (0.15f + 0.7f * frac(12))),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(vibrant.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(w * (0.15f + 0.7f * frac(20)), h * (0.15f + 0.7f * frac(26))),
                            radius = w * 0.55f,
                        ),
                        radius = w * 0.55f,
                        center = Offset(w * (0.15f + 0.7f * frac(20)), h * (0.15f + 0.7f * frac(26))),
                    )
                    // A thin off-center ring for a vinyl hint.
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = w * 0.46f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.012f),
                    )
                }
        )
        Text(
            text = initial,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
        )
    }
}
