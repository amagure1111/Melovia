package xyz.amayadori.melovia

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun DetailQueuePanelContent(
    playbackQueue: List<Song>,
    currentSong: Song?,
    onClose: () -> Unit,
    onShuffle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        TextButton(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var totalDrag = 0f

                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                        },
                        onDragEnd = {
                            if (totalDrag > 60f) {
                                onClose()
                            }
                            totalDrag = 0f
                        },
                        onDragCancel = {
                            totalDrag = 0f
                        }
                    )
                }
        ) {
            Text("⌄ 再生キューを閉じる")
        }

        Text(
            text = "再生キュー：${playbackQueue.size}曲",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onShuffle,
            enabled = currentSong != null && playbackQueue.size >= 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("再生キューをシャッフル")
        }

        Spacer(modifier = Modifier.height(8.dp))

        content()
    }
}

