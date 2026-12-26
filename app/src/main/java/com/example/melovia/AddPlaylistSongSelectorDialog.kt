package xyz.amayadori.melovia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun AddPlaylistSongSelectorDialog(
    show: Boolean,
    songs: List<Song>,
    selectedSongIds: Set<Long>,
    onSelectedSongIdsChange: (Set<Long>) -> Unit,
    playlists: List<MusicPlaylist>,
    selectedPlaylistName: String?,
    onSavePlaylists: (List<MusicPlaylist>) -> Unit,
    onDismiss: () -> Unit
) {
    if (show) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.85f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "追加する曲を選択",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Text(
                        text = "選択中：${selectedSongIds.size}曲"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                onSelectedSongIdsChange(
                                    songs.map { it.id }.toSet()
                                )
                            }
                        ) {
                            Text("全選択")
                        }

                        TextButton(
                            onClick = {
                                onSelectedSongIdsChange(emptySet())
                            }
                        ) {
                            Text("全解除")
                        }
                    }

                    HorizontalDivider()

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(
                            items = songs,
                            key = { it.id }
                        ) { song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectedSongIdsChange(
                                            if (song.id in selectedSongIds) {
                                                selectedSongIds - song.id
                                            } else {
                                                selectedSongIds + song.id
                                            }
                                        )
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = song.id in selectedSongIds,
                                    onCheckedChange = { checked ->
                                        onSelectedSongIdsChange(
                                            if (checked) {
                                                selectedSongIds + song.id
                                            } else {
                                                selectedSongIds - song.id
                                            }
                                        )
                                    }
                                )

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(song.title)

                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            HorizontalDivider()
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss
                        ) {
                            Text("キャンセル")
                        }

                        Button(
                            onClick = {
                                val currentPlaylist =
                                    playlists.firstOrNull {
                                        it.name == selectedPlaylistName
                                    }

                                if (currentPlaylist != null) {
                                    val updatedPlaylist =
                                        currentPlaylist.copy(
                                            songIds = (
                                                    currentPlaylist.songIds +
                                                            selectedSongIds
                                                    ).distinct()
                                        )

                                    onSavePlaylists(
                                        playlists.map {
                                            if (
                                                it.name == selectedPlaylistName
                                            ) {
                                                updatedPlaylist
                                            } else {
                                                it
                                            }
                                        }
                                    )
                                }

                                onDismiss()
                            }
                        ) {
                            Text("選択した曲を追加")
                        }
                    }
                }
            }
        }
    }
}