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
fun FolderLibraryContent(
    sortedSongs: List<Song>,
    selectedFolderPath: String?,
    onSelectedFolderPathChange: (String?) -> Unit,
    folderListState: LazyListState,
    folderSongListState: LazyListState,
    songScrollbarColor: Color,
    songListCoroutineScope: CoroutineScope,
    onPlaySong: (List<Song>, Song) -> Unit,
    allSongs: List<Song>,
    hiddenSongIds: Set<Long>,
    onToggleFolderVisibility: (String) -> Unit,
    onToggleSongVisibility: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
        // フォルダ一覧を作成する
        val folderPaths = sortedSongs
            .mapNotNull { song ->
                song.folderPath
                    .takeIf { it.isNotBlank() }
            }
            .distinct()
            .sorted()

        if (selectedFolderPath == null) {

            // フォルダ一覧画面
            Box(
                modifier = modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    state = folderListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            // フォルダ一覧を描画
                            drawContent()

                            val totalItems =
                                folderListState.layoutInfo.totalItemsCount

                            val visibleItems =
                                folderListState.layoutInfo.visibleItemsInfo.size

                            // スクロールが必要な場合だけ表示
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
                                    (size.height - thumbHeight).coerceAtLeast(0f)

                                val maxFirstIndex =
                                    (totalItems - visibleItems).coerceAtLeast(1)

                                val scrollProgress =
                                    folderListState.firstVisibleItemIndex.toFloat() /
                                            maxFirstIndex.toFloat()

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
                        items = folderPaths,
                        key = { it }
                    ) { folderPath ->

                        val folderName =
                            java.io.File(folderPath).name.ifBlank {
                                folderPath
                            }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onSelectedFolderPathChange(folderPath)
                                    }
                                    .padding(
                                        vertical = 12.dp,
                                        horizontal = 8.dp
                                    )
                            ) {
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    text = folderPath,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text(
                                    text = "${sortedSongs.count { it.folderPath == folderPath }}曲",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            val allFolderSongs = allSongs.filter {
                                it.folderPath == folderPath
                            }

                            TextButton(
                                onClick = {
                                    onToggleFolderVisibility(folderPath)
                                }
                            ) {
                                Text(
                                    text = if (
                                        allFolderSongs.isNotEmpty() &&
                                        allFolderSongs.all { it.id in hiddenSongIds }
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

                // 右端をドラッグして一覧をスクロール
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(folderListState) {
                            detectDragGestures { change, _ ->
                                change.consume()

                                val totalItems =
                                    folderListState.layoutInfo.totalItemsCount

                                if (totalItems > 0 && size.height > 0) {
                                    val progress = (
                                            change.position.y / size.height.toFloat()
                                            ).coerceIn(0f, 1f)

                                    val targetIndex = (
                                            progress * (totalItems - 1)
                                            ).toInt()

                                    songListCoroutineScope.launch {
                                        folderListState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                )
            }



        } else {

            // 選択したフォルダ内の曲一覧
            val folderSongs = sortedSongs.filter {
                it.folderPath == selectedFolderPath
            }

            Column(
                modifier = modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        onSelectedFolderPathChange(null)
                    }
                ) {
                    Text("← フォルダ一覧に戻る")
                }

                Text(
                    text = java.io.File(selectedFolderPath!!).name
                        .ifBlank { selectedFolderPath!! },
                    style = MaterialTheme.typography.titleMedium
                )

                if (folderSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("このフォルダに表示できる曲はありません")
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(
                            state = folderSongListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithContent {
                                    // フォルダ内の曲一覧を描画
                                    drawContent()

                                    val totalItems =
                                        folderSongListState.layoutInfo.totalItemsCount

                                    val visibleItems =
                                        folderSongListState.layoutInfo.visibleItemsInfo.size

                                    // スクロールが必要な場合だけ表示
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
                                            (size.height - thumbHeight).coerceAtLeast(0f)

                                        val maxFirstIndex =
                                            (totalItems - visibleItems).coerceAtLeast(1)

                                        val scrollProgress =
                                            folderSongListState.firstVisibleItemIndex.toFloat() /
                                                    maxFirstIndex.toFloat()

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
                                items = folderSongs,
                                key = { it.id }
                            ) { song ->

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            vertical = 4.dp,
                                            horizontal = 8.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onPlaySong(folderSongs, song)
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

                        // 右端をドラッグして曲一覧をスクロール
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(24.dp)
                                .fillMaxHeight()
                                .pointerInput(folderSongListState) {
                                    detectDragGestures { change, _ ->
                                        change.consume()

                                        val totalItems =
                                            folderSongListState.layoutInfo.totalItemsCount

                                        if (totalItems > 0 && size.height > 0) {
                                            val progress = (
                                                    change.position.y / size.height.toFloat()
                                                    ).coerceIn(0f, 1f)

                                            val targetIndex = (
                                                    progress * (totalItems - 1)
                                                    ).toInt()

                                            songListCoroutineScope.launch {
                                                folderSongListState.scrollToItem(targetIndex)
                                            }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
}
