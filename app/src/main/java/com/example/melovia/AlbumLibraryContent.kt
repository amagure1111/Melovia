package xyz.amayadori.melovia

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun AlbumLibraryContent(
    sortedSongs: List<Song>,
    selectedAlbumId: Long?,
    onSelectedAlbumIdChange: (Long?) -> Unit,
    songScrollbarColor: Color,
    songListCoroutineScope: CoroutineScope,
    onPlaySong: (List<Song>, Song) -> Unit,
    allSongs: List<Song>,
    hiddenSongIds: Set<Long>,
    onToggleAlbumVisibility: (Long) -> Unit,
    onToggleSongVisibility: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
        // 共通絞り込み後の曲をアルバムIDごとにまとめる
        val albumGroups = sortedSongs
            .groupBy { it.albumId }
            .entries
            .sortedBy {
                it.value.firstOrNull()?.album
                    ?: "不明なアルバム"
            }

        if (selectedAlbumId == null) {

            // アルバム一覧
            val albumListState = rememberLazyListState()

            Box(
                modifier = modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    state = albumListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            // 通常のアルバム一覧を描画
                            drawContent()

                            // アルバム数と表示中の項目数を取得
                            val totalItems =
                                albumListState.layoutInfo.totalItemsCount

                            val visibleItems =
                                albumListState.layoutInfo.visibleItemsInfo.size

                            // スクロールが必要な場合だけバーを表示
                            if (
                                totalItems > 0 &&
                                visibleItems > 0 &&
                                totalItems > visibleItems &&
                                size.height >= 24.dp.toPx()
                            ) {
                                val barWidth = 4.dp.toPx()
                                val minThumbHeight = 24.dp.toPx()

                                val thumbHeight = (
                                        size.height *
                                                visibleItems.toFloat() /
                                                totalItems.toFloat()
                                        ).coerceIn(
                                        minThumbHeight,
                                        size.height
                                    )

                                val maxScrollOffset =
                                    (size.height - thumbHeight)
                                        .coerceAtLeast(0f)

                                val maxFirstIndex =
                                    (totalItems - visibleItems)
                                        .coerceAtLeast(1)

                                val scrollProgress =
                                    albumListState.firstVisibleItemIndex
                                        .toFloat() /
                                            maxFirstIndex.toFloat()

                                val thumbTop =
                                    maxScrollOffset * scrollProgress

                                // スクロールバーを描画
                                drawRoundRect(
                                    color = songScrollbarColor,
                                    topLeft = androidx.compose.ui.geometry.Offset(
                                        x = size.width - barWidth,
                                        y = thumbTop
                                    ),
                                    size = androidx.compose.ui.geometry.Size(
                                        width = barWidth,
                                        height = thumbHeight
                                    ),
                                    cornerRadius =
                                        androidx.compose.ui.geometry.CornerRadius(
                                            x = barWidth,
                                            y = barWidth
                                        )
                                )
                            }
                        }
                ) {
                    items(
                        items = albumGroups,
                        key = { it.key }
                    ) { albumEntry ->

                        val albumSongs = albumEntry.value
                        val firstSong = albumSongs.first()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    onSelectedAlbumIdChange(albumEntry.key)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = firstSong.album,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(
                                        text = "${firstSong.artist}・${albumSongs.size}曲",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            val allAlbumSongs = allSongs.filter {
                                it.albumId == albumEntry.key
                            }

                            TextButton(
                                onClick = {
                                    onToggleAlbumVisibility(albumEntry.key)
                                }
                            ) {
                                Text(
                                    text = if (
                                        allAlbumSongs.isNotEmpty() &&
                                        allAlbumSongs.all {
                                            it.id in hiddenSongIds
                                        }
                                    ) {
                                        "表示"
                                    } else {
                                        "非表示"
                                    }
                                )
                            }
                        }

                        HorizontalDivider()
                    }
                }

                // 右端のスクロールバーをドラッグする領域
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(albumListState) {
                            detectDragGestures { change, _ ->
                                change.consume()

                                val totalItems =
                                    albumListState.layoutInfo.totalItemsCount

                                if (totalItems > 0 && size.height > 0) {
                                    val progress = (
                                            change.position.y /
                                                    size.height.toFloat()
                                            ).coerceIn(0f, 1f)

                                    val targetIndex = (
                                            progress * (totalItems - 1)
                                            ).toInt()

                                    songListCoroutineScope.launch {
                                        albumListState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                )
            }

        } else {

            // 選択したアルバムの曲一覧
            val albumSongs = sortedSongs.filter {
                it.albumId == selectedAlbumId
            }

            val albumSongListState = rememberLazyListState()

            Column(
                modifier = modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        onSelectedAlbumIdChange(null)
                    }
                ) {
                    Text("← アルバム一覧に戻る")
                }

                Text(
                    text = albumSongs.firstOrNull()?.album
                        ?: "不明なアルバム",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "${albumSongs.size}曲",
                    style = MaterialTheme.typography.bodySmall
                )

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    LazyColumn(
                        state = albumSongListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()

                                val totalItems =
                                    albumSongListState.layoutInfo.totalItemsCount
                                val visibleItems =
                                    albumSongListState.layoutInfo.visibleItemsInfo.size

                                if (
                                    totalItems > 0 &&
                                    visibleItems > 0 &&
                                    totalItems > visibleItems &&
                                    size.height >= 24.dp.toPx()
                                ) {
                                    val barWidth = 4.dp.toPx()

                                    val thumbHeight = (
                                            size.height *
                                                    visibleItems.toFloat() /
                                                    totalItems.toFloat()
                                            ).coerceIn(
                                            24.dp.toPx(),
                                            size.height
                                        )

                                    val maxScrollOffset =
                                        (size.height - thumbHeight)
                                            .coerceAtLeast(0f)

                                    val maxFirstIndex =
                                        (totalItems - visibleItems)
                                            .coerceAtLeast(1)

                                    val progress =
                                        albumSongListState.firstVisibleItemIndex
                                            .toFloat() /
                                                maxFirstIndex.toFloat()

                                    drawRoundRect(
                                        color = songScrollbarColor,
                                        topLeft = androidx.compose.ui.geometry.Offset(
                                            x = size.width - barWidth,
                                            y = maxScrollOffset * progress
                                        ),
                                        size = androidx.compose.ui.geometry.Size(
                                            width = barWidth,
                                            height = thumbHeight
                                        ),
                                        cornerRadius =
                                            androidx.compose.ui.geometry.CornerRadius(
                                                x = barWidth,
                                                y = barWidth
                                            )
                                    )
                                }
                            }
                    ) {
                        items(
                            items = albumSongs,
                            key = { it.id }
                        ) { song ->

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            onPlaySong(albumSongs, song)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = song.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        onToggleSongVisibility(song.id)
                                    }
                                ) {
                                    Text(
                                        text = if (song.id in hiddenSongIds) {
                                            "表示"
                                        } else {
                                            "非表示"
                                        }
                                    )
                                }
                            }

                            HorizontalDivider()
                        }
                    }

                    // 右端をドラッグして曲一覧を移動する領域
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .fillMaxHeight()
                            .pointerInput(albumSongListState) {
                                detectDragGestures { change, _ ->
                                    change.consume()

                                    val totalItems =
                                        albumSongListState.layoutInfo.totalItemsCount

                                    if (totalItems > 0 && size.height > 0) {
                                        val progress = (
                                                change.position.y /
                                                        size.height.toFloat()
                                                ).coerceIn(0f, 1f)

                                        val targetIndex = (
                                                progress * (totalItems - 1)
                                                ).toInt()

                                        songListCoroutineScope.launch {
                                            albumSongListState.scrollToItem(
                                                targetIndex
                                            )
                                        }
                                    }
                                }
                            }
                    )
                }
            }
        }
}
