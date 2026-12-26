package xyz.amayadori.melovia

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize

@Composable
fun VisualizerContent(
    showVisualizer: Boolean,
    visualizerWaveform: List<Float>,
    visualizerFft: List<Float>,
    visualizerSamplingRateHz: Float,
    visualizerStyle: String
) {
    if (showVisualizer) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
                val waveform = visualizerWaveform

                // 波形データから現在の音量レベル（RMS）を計算
                val visualizerRms = kotlin.math.sqrt(
                    waveform.map { value ->
                        value * value
                    }.average().toFloat()
                )

// 音量に応じて描画倍率を変更する
// 小さい音では控えめに、大きい音では大きく表示する
                val visualizerGain =
                    (visualizerRms * 8f).coerceIn(0.1f, 2.0f)

                if (waveform.size > 1) {
                    when (visualizerStyle) {

                        // スペクトラム：波形データを使って縦棒を表示
                        // スペクトラム：FFTデータから周波数ごとの強さを表示
                        "スペクトラム" -> {
                            val fft = visualizerFft

                            if (fft.isNotEmpty()) {
                                val barCount = 36
                                val barWidth = size.width / barCount
                                val bottomY = size.height * 0.75f
                                val maxBarHeight = size.height * 0.40f

                                // 表示対象の周波数範囲
                                val minHz = 500f
                                val maxHz = 4000f

                                // FFTの元データサイズを復元
                                val captureSize = (fft.size + 1) * 2

                                // 1つのFFTビンが表す周波数幅
                                val binWidthHz =
                                    visualizerSamplingRateHz / captureSize

                                // 対数的に周波数を割り当てるための計算
                                val logRange =
                                    kotlin.math.ln(maxHz / minHz)

                                for (barIndex in 0 until barCount) {

                                    val startRatio =
                                        barIndex.toFloat() / barCount

                                    val endRatio =
                                        (barIndex + 1).toFloat() / barCount

                                    // 各棒が担当する周波数の下限と上限
                                    val startHz =
                                        minHz * kotlin.math.exp(
                                            logRange * startRatio
                                        )

                                    val endHz =
                                        minHz * kotlin.math.exp(
                                            logRange * endRatio
                                        )

                                    // 周波数をFFT配列のインデックスに変換
                                    // fft[0] は約1ビン目の周波数に相当する
                                    val startIndex =
                                        (
                                                kotlin.math.floor(
                                                    startHz / binWidthHz
                                                ).toInt() - 1
                                                ).coerceIn(0, fft.lastIndex)

                                    val endIndex =
                                        (
                                                kotlin.math.ceil(
                                                    endHz / binWidthHz
                                                ).toInt()
                                                ).coerceIn(startIndex + 1, fft.size)

                                    var total = 0f
                                    var count = 0

                                    for (i in startIndex until endIndex) {
                                        total += fft[i]
                                        count++
                                    }

                                    val average =
                                        if (count > 0) total / count else 0f

                                    // 高音側を人為的に増幅せず、実際の強さを反映
                                    val amplitude =
                                        kotlin.math.sqrt(average)
                                            .coerceIn(0f, 1.5f)

                                    // 無音に近い場合は棒を表示しない
                                    val barHeight =
                                        if (amplitude > 0.015f) {
                                            (
                                                    amplitude *
                                                            visualizerGain *
                                                            maxBarHeight
                                                    ).coerceIn(
                                                    1.dp.toPx(),
                                                    maxBarHeight
                                                )
                                        } else {
                                            0f
                                        }

                                    val x =
                                        barIndex * barWidth + barWidth / 2f

                                    if (barHeight > 0f) {
                                        // 外側の淡い光
                                        drawLine(
                                            color = androidx.compose.ui.graphics.Color.Cyan
                                                .copy(alpha = 0.08f),
                                            start = androidx.compose.ui.geometry.Offset(
                                                x = x,
                                                y = bottomY
                                            ),
                                            end = androidx.compose.ui.geometry.Offset(
                                                x = x,
                                                y = bottomY - barHeight
                                            ),
                                            strokeWidth = (barWidth * 0.85f)
                                                .coerceAtLeast(1.dp.toPx()),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )

                                        // 中心のグラデーション線：根元は白、先端はシアン
                                        drawLine(
                                            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                                colors = listOf(
                                                    androidx.compose.ui.graphics.Color.Cyan.copy(alpha = 0.45f),
                                                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f)
                                                ),
                                                startY = bottomY - barHeight,
                                                endY = bottomY
                                            ),
                                            start = androidx.compose.ui.geometry.Offset(
                                                x = x,
                                                y = bottomY
                                            ),
                                            end = androidx.compose.ui.geometry.Offset(
                                                x = x,
                                                y = bottomY - barHeight
                                            ),
                                            strokeWidth = (barWidth * 0.5f)
                                                .coerceAtLeast(1.dp.toPx()),
                                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }

                        // ミラー波形：中央から上下対称に描画
                        "ミラー波形" -> {
                            val centerY = size.height / 2f
                            val waveformPath = Path()
                            val mirroredPath = Path()

                            if (waveform.size > 1) {
                                val pointCount = waveform.size



                                waveform.forEachIndexed { index, value ->
                                    val x =
                                        index.toFloat() /
                                                (pointCount - 1) *
                                                size.width

                                    // 波形の振れ幅を抑え、上下に余裕を持たせる
                                    val normalizedValue =
                                        kotlin.math.abs(value) *
                                                visualizerGain

// 音の強弱を残しながら、振幅の増え方を緩やかにする
                                    val softenedAmplitude =
                                        normalizedValue / (1f + normalizedValue)

// 波形の振幅を調整
                                    val amplitude =
                                        softenedAmplitude *
                                                size.height * 0.35f

                                    // 上下の波形を同時に作る
                                    val upperY = centerY - amplitude
                                    val lowerY = centerY + amplitude * 0.75f

                                    if (index == 0) {
                                        waveformPath.moveTo(x, upperY)
                                        mirroredPath.moveTo(x, lowerY)
                                    } else {
                                        waveformPath.lineTo(x, upperY)
                                        mirroredPath.lineTo(x, lowerY)
                                    }
                                }

                                // 上側の波形
                                drawPath(
                                    path = waveformPath,
                                    color = androidx.compose.ui.graphics.Color.Cyan.copy(
                                        alpha = 0.45f
                                    ),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )

                                // 下側の波形：鏡に映り込んだように薄く描画
                                drawPath(
                                    path = mirroredPath,
                                    color = androidx.compose.ui.graphics.Color.Cyan.copy(
                                        alpha = 0.15f
                                    ),
                                    style = Stroke(
                                        width = 1.5f.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // 円形ビジュアライザー：円の周囲に放射状の線を描画
                        "円形ビジュアライザー" -> {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f

                            val center = androidx.compose.ui.geometry.Offset(
                                x = centerX,
                                y = centerY
                            )

                            // 画面の短い辺を基準に円の大きさを決める
                            val minDimension = minOf(size.width, size.height)
                            val baseRadius = minDimension * 0.35f
                            val maxAmplitude = minDimension * 0.25f

                            // 円周をより滑らかに見せる
                            val barCount = 64

                            // 波形データがある場合のみ描画する
                            if (waveform.size > 1) {
                                for (barIndex in 0 until barCount) {
                                    val dataIndex =
                                        barIndex * waveform.size / barCount

                                    val rawAmplitude =
                                        kotlin.math.abs(waveform[dataIndex]) *
                                                visualizerGain

                                    // 振幅を制限し、極端な伸びを抑える
                                    val normalizedAmplitude =
                                        (rawAmplitude / (1f + rawAmplitude))
                                            .coerceIn(0f, 0.75f)

                                    val amplitude =
                                        normalizedAmplitude * maxAmplitude

                                    val angle =
                                        barIndex.toFloat() / barCount *
                                                (2f * Math.PI.toFloat()) -
                                                (Math.PI.toFloat() / 2f)

                                    val startRadius = baseRadius
                                    val endRadius = baseRadius + amplitude

                                    val startX =
                                        centerX +
                                                kotlin.math.cos(angle) * startRadius

                                    val startY =
                                        centerY +
                                                kotlin.math.sin(angle) * startRadius

                                    val endX =
                                        centerX +
                                                kotlin.math.cos(angle) * endRadius

                                    val endY =
                                        centerY +
                                                kotlin.math.sin(angle) * endRadius

                                    // 音の強さに合わせて透明度を変える
                                    val lineAlpha =
                                        (0.35f + normalizedAmplitude * 0.65f)
                                            .coerceIn(0.35f, 0.85f)

                                    drawLine(
                                        color = androidx.compose.ui.graphics.Color.Cyan.copy(
                                            alpha = 0.45f
                                        ),
                                        start = androidx.compose.ui.geometry.Offset(
                                            x = startX,
                                            y = startY
                                        ),
                                        end = androidx.compose.ui.geometry.Offset(
                                            x = endX,
                                            y = endY
                                        ),
                                        strokeWidth = 6.dp.toPx(),
                                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                                    )
                                }
                            }
                        }

                        // それ以外は従来のライン波形を表示
                        else -> {
                            val waveformPath = Path()
                            val centerY = size.height / 2f

// 波形の高さを調整して、音の変化を見やすくする
                            waveform.forEachIndexed { index, value ->
                                val x =
                                    index.toFloat() /
                                            (waveform.size - 1) *
                                            size.width

                                val y =
                                    centerY +
                                            value * visualizerGain * size.height * 0.30f

                                if (index == 0) {
                                    waveformPath.moveTo(x, y)
                                } else {
                                    waveformPath.lineTo(x, y)
                                }
                            }

// 1段目：幅の広い半透明の線で光のにじみを表現
                            drawPath(
                                path = waveformPath,
                                color = androidx.compose.ui.graphics.Color.Cyan.copy(
                                    alpha = 0.08f
                                ),
                                style = Stroke(
                                    width = 6.dp.toPx()
                                )
                            )

// 2段目：明るい線を重ねて波形をはっきり表示
                            drawPath(
                                path = waveformPath,
                                color = androidx.compose.ui.graphics.Color.Cyan.copy(
                                    alpha = 0.45f
                                ),
                                style = Stroke(
                                    width = 2.dp.toPx()
                                )
                            )
                        }
                    }
                }
            }
        }
    }

