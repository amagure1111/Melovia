package xyz.amayadori.melovia

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun FullPlayerFavoriteContent(
    currentSong: Song?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {

    currentSong?.let { song ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // お気に入り登録・解除
            TextButton(
                onClick = {
                    onToggleFavorite()
                }
            ) {
                Text(
                    if (isFavorite) {
                        "★ お気に入り解除"
                    } else {
                        "☆ お気に入り登録"
                    }
                )
            }

            // プレイリスト追加
            TextButton(
                onClick = {
                    onAddToPlaylist()
                }
            ) {
                Text("＋ プレイリストに追加")
            }
        }
    }


}

