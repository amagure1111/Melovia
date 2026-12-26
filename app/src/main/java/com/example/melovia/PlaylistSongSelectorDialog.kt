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
fun PlaylistSongSelectorDialog(
    show: Boolean,
    songs: List<Song>,
    selectedSongIds: Set<Long>,
    onSelectedSongIdsChange: (Set<Long>) -> Unit,
    newPlaylistName: String,
    playlists: List<MusicPlaylist>,
    onNewPlaylistNameChange: (String) -> Unit,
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
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "登録する曲を選択",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "選択した曲だけをプレイリストに登録します"
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "選択中：${selectedSongIds.size}曲",
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = {
                                onSelectedSongIdsChange(
                                    if (selectedSongIds.size == songs.size) {
                                        emptySet()
                                    } else {
                                        songs.map { it.id }.toSet()
                                    }
                                )
                            }
                        ) {
                            Text(
                                if (
                                    songs.isNotEmpty() &&
                                    selectedSongIds.size == songs.size
                                ) {
                                    "全解除"
                                } else {
                                    "全選択"
                                }
                            )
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
                                    Text(text = song.title)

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
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("キャンセル")
                        }

                        Button(
                            onClick = {
                                val name = newPlaylistName.trim()

                                if (
                                    name.isNotBlank() &&
                                    playlists.none {
                                        it.name.equals(
                                            name,
                                            ignoreCase = true
                                        )
                                    }
                                ) {
                                    onSavePlaylists(
                                        playlists + MusicPlaylist(
                                            name = name,
                                            songIds = songs
                                                .filter {
                                                    it.id in selectedSongIds
                                                }
                                                .map { it.id }
                                        )
                                    )

                                    onNewPlaylistNameChange("")
                                    onSelectedSongIdsChange(emptySet())
                                    onDismiss()
                                }
                            },
                            enabled = newPlaylistName.isNotBlank() &&
                                    playlists.none {
                                        it.name.equals(
                                            newPlaylistName.trim(),
                                            ignoreCase = true
                                        )
                                    },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("作成")
                        }
                    }
                }
            }
        }
    }
}