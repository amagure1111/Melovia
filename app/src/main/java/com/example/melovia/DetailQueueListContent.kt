package xyz.amayadori.melovia

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyListState

@Composable
fun DetailQueueListContent(
    playbackQueue: List<Song>,
    currentSong: Song?,
    detailQueueListState: LazyListState,
    modifier: Modifier = Modifier,
    detailQueueDraggingSongId: Long?,
    detailQueueDraggingCenterY: Float,
    detailQueueItemBounds: MutableMap<Long, Rect>,
    detailQueueViewportBounds: Rect?,
    detailQueueOverlayBounds: Rect?,
    onViewportBoundsChange: (Rect) -> Unit,
    onOverlayBoundsChange: (Rect) -> Unit,
    onItemBoundsChange: (Long, Rect) -> Unit,
    onDragStart: (Float, Float) -> Unit,
    onDragMove: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onRemoveSong: (Int, Song) -> Unit
) {
    if (playbackQueue.isEmpty()) {
        Text("再生キューに曲がありません")
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .onGloballyPositioned {
                    onOverlayBoundsChange(it.boundsInRoot())
                }
                .pointerInput(playbackQueue) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            val overlay = detailQueueOverlayBounds
                            val viewport = detailQueueViewportBounds

                            if (overlay != null && viewport != null) {
                                val rootX = overlay.left + offset.x
                                val rootY = overlay.top + offset.y

                                onDragStart(
                                    rootX - viewport.left,
                                    rootY - viewport.top
                                )
                            }
                        },
                        onDrag = { change, _ ->
                            val overlay = detailQueueOverlayBounds
                            val viewport = detailQueueViewportBounds

                            if (overlay != null && viewport != null) {
                                change.consume()

                                val rootY =
                                    overlay.top + change.position.y

                                onDragMove(rootY - viewport.top)
                            }
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel
                    )
                }
        ) {
            LazyColumn(
                state = detailQueueListState,
                userScrollEnabled = detailQueueDraggingSongId == null,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        onViewportBoundsChange(it.boundsInRoot())
                    }
            ) {
                itemsIndexed(
                    items = playbackQueue,
                    key = { _, song -> song.id }
                ) { queueIndex, song ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                onItemBoundsChange(
                                    song.id,
                                    it.boundsInRoot()
                                )
                            }

                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha =
                                        if (detailQueueDraggingSongId == song.id) {
                                            0f
                                        } else {
                                            1f
                                        }
                                }
                                .clickable {
                                    if (detailQueueDraggingSongId == null) {
                                        onPlaySong(song)
                                    }
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "${queueIndex + 1}. ${song.title}",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (currentSong?.id == song.id) {
                                Text(
                                    text = "▶ 再生中",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onRemoveSong(queueIndex, song)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("削除")
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                }
            }

            val draggedSongInfo = remember(
                playbackQueue,
                detailQueueDraggingSongId
            ) {
                val index = playbackQueue.indexOfFirst {
                    it.id == detailQueueDraggingSongId
                }

                if (index >= 0) {
                    index to playbackQueue[index]
                } else {
                    null
                }
            }

            val draggedSong = draggedSongInfo?.second
            val draggedSongIndex = draggedSongInfo?.first ?: -1

            if (draggedSong != null) {
                val itemBounds = detailQueueItemBounds[draggedSong.id]
                val overlayBounds = detailQueueOverlayBounds

                if (itemBounds != null && overlayBounds != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY =
                                    detailQueueDraggingCenterY -
                                            overlayBounds.top -
                                            itemBounds.height / 2f
                            }
                            .zIndex(10f)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "${draggedSongIndex + 1}. ${draggedSong.title}",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = draggedSong.artist,
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (currentSong?.id == draggedSong.id) {
                            Text(
                                text = "▶ 再生中",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
