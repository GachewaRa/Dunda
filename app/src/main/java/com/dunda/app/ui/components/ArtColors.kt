package com.dunda.app.ui.components

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The current song's colors: a vibrant accent and a deeper muted companion,
 * both pulled from the album art and cross-faded when the song changes.
 * Falls back to the theme's amber when a song has no usable art.
 */
data class ArtColors(
    val vibrant: Color,
    val muted: Color,
    val fromArt: Boolean,
) {
    /** Legible icon/text color on top of [vibrant]. */
    val onVibrant: Color get() = if (vibrant.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White
}

@Composable
fun rememberArtColors(
    model: Any?,
    /** When set, art-less songs fall back to their generated-cover palette. */
    seedTitle: String? = null,
    seedArtist: String? = null,
): ArtColors {
    val context = LocalContext.current
    var extracted by remember { mutableStateOf<Pair<Color, Color>?>(null) }

    LaunchedEffect(model) {
        extracted = if (model == null) null else withContext(Dispatchers.IO) {
            runCatching {
                // Palette needs a software bitmap, so hardware decoding is off.
                val request = ImageRequest.Builder(context)
                    .data(model)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val bitmap = (context.imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching null
                val palette = Palette.from(bitmap).generate()
                val vibrant = palette.getVibrantColor(
                    palette.getLightVibrantColor(palette.getDominantColor(0))
                )
                val muted = palette.getDarkMutedColor(palette.getMutedColor(vibrant))
                if (vibrant == 0) null else Color(vibrant) to Color(muted)
            }.getOrNull()
        }
    }

    // Seeded fallback matches GeneratedCover, so glow and cover agree.
    val seeded = if (seedTitle != null) {
        remember(seedTitle, seedArtist) { generatedCoverColors(seedTitle, seedArtist ?: "") }
    } else null
    val fallbackVibrant = seeded?.first ?: MaterialTheme.colorScheme.primary
    val fallbackMuted = seeded?.second ?: MaterialTheme.colorScheme.surfaceVariant
    val vibrant by animateColorAsState(
        extracted?.first ?: fallbackVibrant, tween(700), label = "artVibrant"
    )
    val muted by animateColorAsState(
        extracted?.second ?: fallbackMuted, tween(700), label = "artMuted"
    )
    return ArtColors(vibrant, muted, fromArt = extracted != null)
}
