package xyz.amayadori.melovia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@Composable
fun FullPlayerSeekBarContent(
    currentPosition: Long,
    duration: Long,
    currentPositionText: String,
    durationText: String,
    isLandscape: Boolean,
    canSeek: Boolean,
    onSeek: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = currentPositionText,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = durationText,
            style = MaterialTheme.typography.bodySmall
        )
    }

    val sliderProgress = (
            currentPosition.toFloat() /
                    duration.coerceAtLeast(1L).toFloat()
            ).coerceIn(0f, 1f)

    val activeSliderColor = MaterialTheme.colorScheme.primary
    val inactiveSliderColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 20.dp else 32.dp)
            .pointerInput(duration, canSeek) {
                if (canSeek && duration > 0L) {
                    detectTapGestures { offset ->
                        val progress =
                            (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((progress * duration).toLong())
                    }
                }
            }
            .pointerInput(duration, canSeek) {
                if (canSeek && duration > 0L) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val progress =
                            (change.position.x / size.width)
                                .coerceIn(0f, 1f)
                        onSeek((progress * duration).toLong())
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
        ) {
            val centerY = size.height / 2f
            drawLine(
                color = inactiveSliderColor,
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = size.height
            )
            drawLine(
                color = activeSliderColor,
                start = Offset(0f, centerY),
                end = Offset(size.width * sliderProgress, centerY),
                strokeWidth = size.height
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val thumbX = size.width * sliderProgress
            drawCircle(
                color = androidx.compose.ui.graphics.Color.Transparent,
                radius = 6.dp.toPx(),
                center = Offset(thumbX, size.height / 2f)
            )
        }
    }
}
