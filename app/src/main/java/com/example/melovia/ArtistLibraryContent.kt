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
fun ArtistLibraryContent(
    sortedSongs: List<Song>,
    selectedArtist: String?,
    onSelectedArtistChange: (String?) -> Unit,
    artistListState: LazyListState,
    songScrollbarColor: Color,
    songListCoroutineScope: CoroutineScope,
    onPlaySong: (List<Song>, Song) -> Unit,
    hiddenArtists: Set<String>,
    onToggleArtistVisibility: (String) -> Unit,
    hiddenSongIds: Set<Long>,
    onToggleSongVisibility: (Song) -> Unit,
    allSongs: List<Song>,
    modifier: Modifier = Modifier
) {
        // 共通絞り込み後の曲からアーティスト名を抽出
        val artistNames = sortedSongs
            .map { it.artist }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        if (selectedArtist == null) {

            // アーティスト一覧
            Box(
                modifier = modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    state = artistListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            // まずアーティスト一覧本体を描画する
                            drawContent()

                            val totalItems =
                                artistListState.layoutInfo.totalItemsCount

                            val visibleItems =
                                artistListState.layoutInfo.visibleItemsInfo.size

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
                                    artistListState.firstVisibleItemIndex
                                        .toFloat() / maxFirstIndex.toFloat()

                                val thumbTop =
                                    maxScrollOffset * scrollProgress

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
                        items = artistNames,
                        key = { it }
                    ) { artist ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    onSelectedArtistChange(artist)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = artist,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            TextButton(
                                onClick = {
                                    onToggleArtistVisibility(artist)
                                }
                            ) {
                                Text(
                                    if (
                                        allSongs
                                            .filter { it.artist == artist }
                                            .all { it.id in hiddenSongIds }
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

                // 右端をドラッグして一覧を移動する領域
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(artistListState) {
                            detectDragGestures { change, _ ->
                                change.consume()

                                val totalItems =
                                    artistListState.layoutInfo.totalItemsCount

                                if (totalItems > 0 && size.height > 0) {
                                    val progress = (
                                            change.position.y / size.height.toFloat()
                                            ).coerceIn(0f, 1f)

                                    val targetIndex = (
                                            progress * (totalItems - 1)
                                            ).toInt()

                                    songListCoroutineScope.launch {
                                        artistListState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                )
            }

        } else {

            // 選択したアーティストの曲一覧
            val artistSongs = sortedSongs.filter {
                it.artist == selectedArtist
            }

            val artistSongListState = rememberLazyListState()

            Column(
                modifier = modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        onSelectedArtistChange(null)
                    }
                ) {
                    Text("← アーティスト一覧に戻る")
                }

                Text(
                    text = "$selectedArtist（${artistSongs.size}曲）",
                    style = MaterialTheme.typography.titleMedium
                )

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    LazyColumn(
                        state = artistSongListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()

                                val totalItems =
                                    artistSongListState.layoutInfo.totalItemsCount
                                val visibleItems =
                                    artistSongListState.layoutInfo.visibleItemsInfo.size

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
                                        artistSongListState.firstVisibleItemIndex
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
                            items = artistSongs,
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
                                            onPlaySong(artistSongs, song)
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
                                        onToggleSongVisibility(song)
                                    }
                                ) {
                                    Text(
                                        if (
                                            song.artist in hiddenArtists ||
                                            song.id in hiddenSongIds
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

                    // 右端をドラッグして曲一覧を移動する領域
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(24.dp)
                            .fillMaxHeight()
                            .pointerInput(artistSongListState) {
                                detectDragGestures { change, _ ->
                                    change.consume()

                                    val totalItems =
                                        artistSongListState.layoutInfo.totalItemsCount

                                    if (totalItems > 0 && size.height > 0) {
                                        val progress = (
                                                change.position.y /
                                                        size.height.toFloat()
                                                ).coerceIn(0f, 1f)

                                        val targetIndex = (
                                                progress * (totalItems - 1)
                                                ).toInt()

                                        songListCoroutineScope.launch {
                                            artistSongListState.scrollToItem(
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
