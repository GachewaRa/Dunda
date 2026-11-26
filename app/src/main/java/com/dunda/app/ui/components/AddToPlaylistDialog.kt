package com.dunda.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dunda.app.data.model.Song
import com.dunda.app.viewmodel.MusicViewModel

/**
 * One dialog for "put this song where it belongs": every playlist with a
 * checkbox showing current membership. Ticking adds, unticking removes,
 * both applied instantly — no duplicate-add worries, no separate remove
 * flow. "New playlist" creates one with the song already in it.
 */
@Composable
fun AddToPlaylistDialog(
    song: Song,
    musicViewModel: MusicViewModel,
    onDismiss: () -> Unit,
) {
    val playlists by musicViewModel.playlists.collectAsState()
    val memberIds by musicViewModel.playlistIdsForSong(song.id)
        .collectAsState(initial = emptyList())
    val memberSet = memberIds.toSet()
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        text = {
            Column {
                Text(
                    "Tick to add, untick to remove.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .padding(top = 4.dp),
                ) {
                    item {
                        if (creating) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                OutlinedTextField(
                                    value = newName,
                                    onValueChange = { newName = it },
                                    placeholder = { Text("Playlist name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    enabled = newName.isNotBlank(),
                                    onClick = {
                                        musicViewModel.createPlaylistWithSongs(
                                            newName.trim(), listOf(song.id)
                                        )
                                        creating = false
                                        newName = ""
                                    },
                                ) { Text("Create") }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { creating = true }
                                    .padding(vertical = 12.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "New playlist",
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            }
                        }
                    }
                    items(playlists, key = { it.id }) { playlist ->
                        val isMember = playlist.id in memberSet
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isMember) {
                                        musicViewModel.removeSongFromPlaylist(playlist.id, song.id)
                                    } else {
                                        musicViewModel.addSongToPlaylist(playlist.id, song.id)
                                    }
                                },
                        ) {
                            Checkbox(checked = isMember, onCheckedChange = null)
                            Text(
                                playlist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
