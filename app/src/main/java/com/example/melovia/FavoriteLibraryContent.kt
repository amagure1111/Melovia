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
fun FavoriteLibraryContent(
    sortedSongs: List<Song>,
    favoriteSongIds: Set<Long>,
    favoriteListState: LazyListState,
    songScrollbarColor: Color,
    songListCoroutineScope: CoroutineScope,
    onPlaySong: (List<Song>, Song) -> Unit,
    modifier: Modifier = Modifier
) {
        // 共通絞り込み後の曲からお気に入りだけを抽出
        val favoriteSongs = sortedSongs.filter {
            it.id in favoriteSongIds
        }

        if (favoriteSongs.isEmpty()) {

            // お気に入りがない場合
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "お気に入りの曲はありません",
                    style = MaterialTheme.typography.bodyLarge
                )
            }

        } else {

            // お気に入り曲一覧
            Box(
                modifier = modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    state = favoriteListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            // お気に入り一覧を描画
                            drawContent()

                            val totalItems =
                                favoriteListState.layoutInfo.totalItemsCount

                            val visibleItems =
                                favoriteListState.layoutInfo.visibleItemsInfo.size

                            // 一覧が画面内に収まらない場合に表示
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
                                    favoriteListState.firstVisibleItemIndex.toFloat() /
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
                        items = favoriteSongs,
                        key = { it.id }
                    ) { song ->

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPlaySong(favoriteSongs, song)
                                }
                                .padding(vertical = 12.dp)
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

                        HorizontalDivider()
                    }
                }

                // 右端をドラッグして一覧をスクロール
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(favoriteListState) {
                            detectDragGestures { change, _ ->
                                change.consume()

                                val totalItems =
                                    favoriteListState.layoutInfo.totalItemsCount

                                if (totalItems > 0 && size.height > 0) {
                                    val progress = (
                                            change.position.y / size.height.toFloat()
                                            ).coerceIn(0f, 1f)

                                    val targetIndex = (
                                            progress * (totalItems - 1)
                                            ).toInt()

                                    songListCoroutineScope.launch {
                                        favoriteListState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                )
            }
        }
}
