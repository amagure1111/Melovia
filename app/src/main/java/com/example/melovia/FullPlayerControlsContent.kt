package xyz.amayadori.melovia

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FullPlayerControlsContent(
    currentSong: Song?,
    isPlaying: Boolean,
    playbackMode: String,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit,
    onPlaybackModeClick: () -> Unit
) {

    // 再生操作をアイコン1列にまとめる
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // シャッフル
        IconButton(
            onClick = {
                onShuffle()
            },
            enabled = currentSong != null
        ) {
            Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = "シャッフル",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        // 前の曲
        IconButton(
            onClick = {
                onPrevious()
            }
        ) {
            Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "前の曲"
            )
        }

        // 再生／一時停止
        IconButton(
            onClick = {
                onTogglePlayback()
            }
        ) {
            Icon(
                imageVector = if (isPlaying) {
                    Icons.Filled.Pause
                } else {
                    Icons.Filled.PlayArrow
                },
                contentDescription = if (isPlaying) {
                    "一時停止"
                } else {
                    "再生"
                },
                modifier = Modifier.size(32.dp)
            )
        }

        // 次の曲
        IconButton(
            onClick = {
                onNext()
            }
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "次の曲"
            )
        }

        // 再生モード
        IconButton(
            onClick = {
                onPlaybackModeClick()
            }
        ) {
            Icon(
                imageVector = when (playbackMode) {
                    "1曲リピート" ->
                        Icons.Filled.RepeatOne
                    else ->
                        Icons.Filled.Repeat
                },
                contentDescription = "再生モード：$playbackMode",
                tint = if (playbackMode == "リピートなし") {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }

}

