package xyz.amayadori.melovia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable

@Composable
fun PlaylistSelectionDialog(
    songToAddToPlaylistId: Long?,
    playlists: List<MusicPlaylist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (MusicPlaylist) -> Unit,
    onCreatePlaylist: () -> Unit
) {
    if (songToAddToPlaylistId != null) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.7f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "追加先のプレイリストを選択",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )

                    if (playlists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("プレイリストがありません。")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            items(
                                items = playlists,
                                key = { it.name }
                            ) { playlist ->
                                TextButton(
                                    onClick = {
                                        onSelectPlaylist(playlist)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "${playlist.name}（${playlist.songIds.size}曲）"
                                    )
                                }

                                HorizontalDivider()
                            }
                        }
                    }

                    HorizontalDivider()

                    TextButton(
                        onClick = onCreatePlaylist,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("＋ 新しいプレイリストを作成")
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("キャンセル")
                    }
                }
            }
        }
    }
}