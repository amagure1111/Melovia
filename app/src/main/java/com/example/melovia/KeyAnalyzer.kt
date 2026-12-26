package xyz.amayadori.melovia

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

object KeyAnalyzer {

    data class KeyResult(
        val name: String,
        val confidence: Double
    )

    private const val FFT_SIZE = 4096
    private const val MIN_FREQUENCY = 40.0
    private const val MAX_FREQUENCY = 5000.0

    private val noteNames = arrayOf(
        "C", "C#", "D", "D#", "E", "F",
        "F#", "G", "G#", "A", "A#", "B"
    )

    private val majorProfile = doubleArrayOf(
        6.35, 2.23, 3.48, 2.33, 4.38, 4.09,
        2.52, 5.19, 2.39, 3.66, 2.29, 2.88
    )

    private val minorProfile = doubleArrayOf(
        6.33, 2.68, 3.52, 5.38, 2.60, 3.53,
        2.54, 4.75, 3.98, 2.69, 3.34, 3.17
    )

    /**
     * PCM音声からキーを推定します。
     * 重い処理なので、メインスレッド以外から呼び出してください。
     */
    fun analyze(
        samples: FloatArray,
        sampleRate: Int
    ): KeyResult? {
        if (samples.size < FFT_SIZE || sampleRate <= 0) {
            return null
        }

        val chroma = DoubleArray(12)
        val real = DoubleArray(FFT_SIZE)
        val imaginary = DoubleArray(FFT_SIZE)

        val hopSize = FFT_SIZE / 2
        var frameCount = 0
        var start = 0

        while (start + FFT_SIZE <= samples.size) {
            for (i in 0 until FFT_SIZE) {
                val window = 0.5 -
                        0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))

                real[i] = samples[start + i] * window
                imaginary[i] = 0.0
            }

            fft(real, imaginary)

            for (bin in 1 until FFT_SIZE / 2) {
                val frequency =
                    bin.toDouble() * sampleRate / FFT_SIZE

                if (
                    frequency < MIN_FREQUENCY ||
                    frequency > MAX_FREQUENCY
                ) {
                    continue
                }

                val magnitude = sqrt(
                    real[bin] * real[bin] +
                            imaginary[bin] * imaginary[bin]
                )

                if (magnitude <= 0.0) continue

                val midi =
                    69.0 + 12.0 * log2(frequency / 440.0)

                val nearestNote = midi.toInt()
                val distance = kotlin.math.abs(midi - nearestNote)

                // 音程の中心に近い周波数を重視します。
                val pitchWeight = 1.0 / (1.0 + distance * 4.0)

                val pitchClass =
                    ((nearestNote % 12) + 12) % 12

                chroma[pitchClass] +=
                    magnitude * pitchWeight
            }

            frameCount++
            start += hopSize
        }

        if (frameCount == 0 || chroma.all { it <= 0.0 }) {
            return null
        }

        // 音量差の影響を抑え、各音階の相対的な強さを比較します。
        val total = chroma.sum()
        if (total <= 0.0) return null

        for (i in chroma.indices) {
            chroma[i] /= total
        }

        var bestName: String? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var secondScore = Double.NEGATIVE_INFINITY

        for (root in 0 until 12) {
            val majorScore = correlation(
                chroma,
                rotate(majorProfile, root)
            )

            val minorScore = correlation(
                chroma,
                rotate(minorProfile, root)
            )

            val candidates = listOf(
                "${noteNames[root]} Major" to majorScore,
                "${noteNames[root]} Minor" to minorScore
            )

            for ((name, score) in candidates) {
                if (score > bestScore) {
                    secondScore = bestScore
                    bestScore = score
                    bestName = name
                } else if (score > secondScore) {
                    secondScore = score
                }
            }
        }

        val name = bestName ?: return null

        // 似た候補が多い場合は信頼度が低くなります。
        val confidence = if (bestScore > 0.0) {
            ((bestScore - max(0.0, secondScore)) /
                    max(0.000001, kotlin.math.abs(bestScore)))
                .coerceIn(0.0, 1.0)
        } else {
            0.0
        }

        return KeyResult(name, confidence)
    }

    private fun rotate(
        profile: DoubleArray,
        root: Int
    ): DoubleArray {
        return DoubleArray(12) { i ->
            profile[(i - root + 12) % 12]
        }
    }

    private fun correlation(
        first: DoubleArray,
        second: DoubleArray
    ): Double {
        val firstMean = first.average()
        val secondMean = second.average()

        var numerator = 0.0
        var firstPower = 0.0
        var secondPower = 0.0

        for (i in first.indices) {
            val a = first[i] - firstMean
            val b = second[i] - secondMean

            numerator += a * b
            firstPower += a * a
            secondPower += b * b
        }

        val denominator = sqrt(firstPower * secondPower)

        return if (denominator > 0.0) {
            numerator / denominator
        } else {
            0.0
        }
    }

    /**
     * FFT（高速フーリエ変換）
     */
    private fun fft(
        real: DoubleArray,
        imaginary: DoubleArray
    ) {
        val n = real.size

        var j = 0

        for (i in 1 until n) {
            var bit = n shr 1

            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }

            j = j xor bit

            if (i < j) {
                val tempReal = real[i]
                real[i] = real[j]
                real[j] = tempReal

                val tempImaginary = imaginary[i]
                imaginary[i] = imaginary[j]
                imaginary[j] = tempImaginary
            }
        }

        var length = 2

        while (length <= n) {
            val angle = -2.0 * PI / length
            val stepReal = cos(angle)
            val stepImaginary = sin(angle)
            val half = length / 2

            var start = 0

            while (start < n) {
                var wr = 1.0
                var wi = 0.0

                for (k in 0 until half) {
                    val even = start + k
                    val odd = even + half

                    val oddReal =
                        real[odd] * wr - imaginary[odd] * wi
                    val oddImaginary =
                        real[odd] * wi + imaginary[odd] * wr

                    real[odd] = real[even] - oddReal
                    imaginary[odd] =
                        imaginary[even] - oddImaginary

                    real[even] += oddReal
                    imaginary[even] += oddImaginary

                    val nextWr = wr * stepReal - wi * stepImaginary
                    wi = wr * stepImaginary + wi * stepReal
                    wr = nextWr
                }

                start += length
            }

            length *= 2
        }
    }
}