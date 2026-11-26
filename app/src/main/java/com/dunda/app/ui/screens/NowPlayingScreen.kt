package com.dunda.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.RepeatOneOn
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.dunda.app.player.RepeatMode
import com.dunda.app.ui.components.rememberArtColors
import com.dunda.app.viewmodel.MusicViewModel
import com.dunda.app.viewmodel.PlayerViewModel

private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    musicViewModel: MusicViewModel,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    onOpenQueue: () -> Unit = {}
) {
    val currentSong by playerViewModel.currentSong.collectAsState()
    val isPlaying by playerViewModel.isPlaying.collectAsState()
    val position by playerViewModel.currentPosition.collectAsState()
    val duration by playerViewModel.duration.collectAsState()
    val isShuffleEnabled by playerViewModel.isShuffleEnabled.collectAsState()
    val repeatMode by playerViewModel.repeatMode.collectAsState()
    val isSoloMode by playerViewModel.isSoloMode.collectAsState()
    val playCounts by musicViewModel.playCounts.collectAsState()
    val allSongs by musicViewModel.songs.collectAsState()

    // Live library copy of the playing song, so favourite/metadata edits
    // reflect immediately (the queue's Song snapshot can be stale).
    val song = currentSong?.let { playing ->
        allSongs.firstOrNull { it.id == playing.id } ?: playing
    }

    // The song colors the room: a wash pulled from the album art, deepest at
    // the top, settling into the normal background at the bottom.
    val artColors = rememberArtColors(song?.albumArtUri)
    val backgroundColor = MaterialTheme.colorScheme.background
    val roomGradient = Brush.verticalGradient(
        0f to artColors.muted.copy(alpha = 0.60f),
        0.45f to artColors.vibrant.copy(alpha = 0.16f),
        1f to backgroundColor,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .background(roomGradient)
    ) {
        val sleepTimer by playerViewModel.sleepTimer.collectAsState()
        var showSleepDialog by remember { mutableStateOf(false) }

        TopAppBar(
            title = { Text("Now Playing", style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close")
                }
            },
            actions = {
                IconButton(onClick = { showSleepDialog = true }) {
                    Icon(
                        Icons.Default.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (sleepTimer != 0L) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                IconButton(onClick = onOpenQueue) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )

        if (showSleepDialog) {
            AlertDialog(
                onDismissRequest = { showSleepDialog = false },
                title = { Text("Sleep timer") },
                text = {
                    Column {
                        if (sleepTimer > 0L) {
                            val mins = ((sleepTimer - System.currentTimeMillis()) / 60_000).coerceAtLeast(0)
                            Text(
                                "Pausing in about $mins min",
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (sleepTimer == -1L) {
                            Text(
                                "Pausing at the end of this song",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        listOf(15, 30, 45, 60).forEach { mins ->
                            TextButton(onClick = {
                                playerViewModel.setSleepTimer(mins)
                                showSleepDialog = false
                            }) { Text("$mins minutes") }
                        }
                        TextButton(onClick = {
                            playerViewModel.setSleepAtEndOfSong()
                            showSleepDialog = false
                        }) { Text("End of current song") }
                        if (sleepTimer != 0L) {
                            TextButton(onClick = {
                                playerViewModel.setSleepTimer(0)
                                showSleepDialog = false
                            }) { Text("Turn off", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showSleepDialog = false }) { Text("Close") }
                }
            )
        }

        if (song == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Nothing playing",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Album art (falls back to a music-note tile). Swipe left/right
            // to skip to the next/previous song. While playing, a glow in the
            // art's own color breathes behind it; pausing freezes the glow
            // and lets the art settle back slightly.
            var dragTotal by remember { mutableStateOf(0f) }
            val breathing = rememberInfiniteTransition(label = "glow")
            val pulse by breathing.animateFloat(
                0.90f, 1.10f,
                infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
                label = "pulse",
            )
            val glowScale = if (isPlaying) pulse else 0.95f
            val artScale by animateFloatAsState(if (isPlaying) 1f else 0.94f, label = "artScale")
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(330.dp)
                        .graphicsLayer { scaleX = glowScale; scaleY = glowScale }
                        .background(
                            Brush.radialGradient(
                                listOf(artColors.vibrant.copy(alpha = 0.40f), Color.Transparent)
                            )
                        )
                )
                SubcomposeAsyncImage(
                    model = song.albumArtUri,
                    contentDescription = "Album art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(280.dp)
                        .graphicsLayer { scaleX = artScale; scaleY = artScale }
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragTotal = 0f },
                                onDragEnd = {
                                    if (dragTotal < -120f) playerViewModel.skipNext()
                                    else if (dragTotal > 120f) playerViewModel.skipPrevious()
                                }
                            ) { _, dragAmount -> dragTotal += dragAmount }
                        },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(96.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Clickable: jumps to the artist's song list
            Text(
                text = artistDisplayName(song.artist),
                style = MaterialTheme.typography.titleMedium,
                color = artColors.vibrant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onArtistClick(song.artist) }
            )
            Spacer(modifier = Modifier.height(4.dp))
            val plays = playCounts[song.id] ?: 0
            val details = buildList {
                if (song.album.isNotBlank() && song.album != "audio") add(song.album)
                add(if (plays == 1) "1 play" else "$plays plays")
                song.bpm?.let { add("$it BPM") }
            }.joinToString(" • ")
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Seek bar — drag target wins over the live ticker until release
            var dragFraction by remember { mutableStateOf<Float?>(null) }
            val progress = if (duration > 0) {
                (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Slider(
                value = dragFraction ?: progress,
                onValueChange = { dragFraction = it },
                onValueChangeFinished = {
                    dragFraction?.let { playerViewModel.seekTo((it * duration).toLong()) }
                    dragFraction = null
                },
                enabled = duration > 0,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = artColors.vibrant,
                    activeTrackColor = artColors.vibrant,
                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                )
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    formatTime(dragFraction?.let { (it * duration).toLong() } ?: position),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    formatTime(duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val activeColor = artColors.vibrant
            val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { playerViewModel.toggleShuffle() }) {
                    Icon(
                        Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleEnabled) activeColor else inactiveColor
                    )
                }
                IconButton(onClick = { playerViewModel.skipPrevious() }) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        modifier = Modifier.size(36.dp)
                    )
                }
                // Play button wears the song's colors too
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(artColors.vibrant, artColors.muted))
                        )
                        .clickable { playerViewModel.playPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = artColors.onVibrant,
                        modifier = Modifier.size(40.dp)
                    )
                }
                IconButton(onClick = { playerViewModel.skipNext() }) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = "Next",
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { playerViewModel.cycleRepeatMode() }) {
                    Icon(
                        imageVector = when (repeatMode) {
                            RepeatMode.OFF -> Icons.Default.Repeat
                            RepeatMode.ALL -> Icons.Default.RepeatOn
                            RepeatMode.ONE -> Icons.Default.RepeatOneOn
                            RepeatMode.ONCE -> Icons.Default.RepeatOne
                        },
                        contentDescription = "Repeat mode",
                        tint = if (repeatMode == RepeatMode.OFF) inactiveColor else activeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            var showAddToPlaylist by remember { mutableStateOf(false) }
            if (showAddToPlaylist) {
                com.dunda.app.ui.components.AddToPlaylistDialog(
                    song = song,
                    musicViewModel = musicViewModel,
                    onDismiss = { showAddToPlaylist = false }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                IconButton(onClick = { showAddToPlaylist = true }) {
                    Icon(
                        Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = inactiveColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { playerViewModel.toggleSoloMode() }) {
                        Icon(
                            Icons.Default.PanTool,
                            contentDescription = if (isSoloMode) "Solo mode on" else "Solo mode off",
                            tint = if (isSoloMode) activeColor else inactiveColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (isSoloMode) {
                        Text("solo", style = MaterialTheme.typography.labelSmall, color = activeColor)
                    }
                }
                IconButton(onClick = { musicViewModel.toggleFavourite(song) }) {
                    Icon(
                        imageVector = if (song.isFavourite) Icons.Default.Favorite
                                      else Icons.Default.FavoriteBorder,
                        contentDescription = if (song.isFavourite) "Remove from favourites"
                                             else "Add to favourites",
                        tint = if (song.isFavourite) activeColor else inactiveColor
                    )
                }
            }
        }
    }
}
