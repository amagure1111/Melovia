package xyz.amayadori.melovia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun MiniPlayerContent(
    currentSong: Song?,
    isPlayerPlaying: Boolean,
    onOpenFullPlayer: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit
) {



    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .pointerInput(Unit) {
                var totalVerticalDrag = 0f

                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalVerticalDrag += dragAmount
                    },
                    onDragEnd = {
                        if (totalVerticalDrag < -80f) {
                            onOpenFullPlayer()
                        }

                        totalVerticalDrag = 0f
                    },
                    onDragCancel = {
                        totalVerticalDrag = 0f
                    }
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 左側：曲名とアーティスト名
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable {
                    onOpenFullPlayer()
                }
        ) {
            Text(
                text = currentSong?.title ?: "曲が選択されていません",
                modifier = Modifier.basicMarquee(),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )

            Text(
                text = currentSong?.artist ?: "",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 右側のアイコンに使用する色
        val miniPlayerIconColor = MaterialTheme.colorScheme.onSurface
        val miniPlayerPrimaryColor = MaterialTheme.colorScheme.primary

// 右側：前の曲・再生／一時停止・次の曲
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 前の曲
            IconButton(
                onClick = {
                    onPrevious()
                }
            ) {
                Canvas(
                    modifier = Modifier.size(24.dp)
                ) {
                    val iconColor = miniPlayerIconColor
                    val w = size.width
                    val h = size.height

                    drawLine(
                        color = iconColor,
                        start = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.2f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.8f),
                        strokeWidth = 2.dp.toPx()
                    )

                    val triangle = Path().apply {
                        moveTo(w * 0.25f, h * 0.5f)
                        lineTo(w * 0.78f, h * 0.18f)
                        lineTo(w * 0.78f, h * 0.82f)
                        close()
                    }

                    drawPath(triangle, iconColor)
                }
            }

            // 再生／一時停止
            IconButton(
                onClick = {
                    onTogglePlayback()
                }
            ) {
                Canvas(
                    modifier = Modifier.size(28.dp)
                ) {
                    val iconColor = miniPlayerPrimaryColor
                    val w = size.width
                    val h = size.height

                    if (isPlayerPlaying) {
                        // 一時停止：縦棒2本
                        drawRect(
                            color = iconColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.22f, h * 0.16f),
                            size = androidx.compose.ui.geometry.Size(w * 0.19f, h * 0.68f)
                        )
                        drawRect(
                            color = iconColor,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.59f, h * 0.16f),
                            size = androidx.compose.ui.geometry.Size(w * 0.19f, h * 0.68f)
                        )
                    } else {
                        // 再生：三角形
                        val triangle = Path().apply {
                            moveTo(w * 0.25f, h * 0.12f)
                            lineTo(w * 0.82f, h * 0.5f)
                            lineTo(w * 0.25f, h * 0.88f)
                            close()
                        }

                        drawPath(triangle, iconColor)
                    }
                }
            }

            // 次の曲
            IconButton(
                onClick = {
                    onNext()
                }
            ) {
                Canvas(
                    modifier = Modifier.size(24.dp)
                ) {
                    val iconColor = miniPlayerIconColor
                    val w = size.width
                    val h = size.height

                    drawLine(
                        color = iconColor,
                        start = androidx.compose.ui.geometry.Offset(w * 0.8f, h * 0.2f),
                        end = androidx.compose.ui.geometry.Offset(w * 0.8f, h * 0.8f),
                        strokeWidth = 2.dp.toPx()
                    )

                    val triangle = Path().apply {
                        moveTo(w * 0.75f, h * 0.5f)
                        lineTo(w * 0.22f, h * 0.18f)
                        lineTo(w * 0.22f, h * 0.82f)
                        close()
                    }

                    drawPath(triangle, iconColor)
                }
            }
        }
    }

}

