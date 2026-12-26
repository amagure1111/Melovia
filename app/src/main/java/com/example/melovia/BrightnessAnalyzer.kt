package xyz.amayadori.melovia

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object BrightnessAnalyzer {

    data class BrightnessResult(
        val spectralCentroidHz: Float
    )

    private const val FRAME_SIZE = 1024
    private const val HOP_SIZE = 512
    private const val BIN_COUNT = FRAME_SIZE / 2

    // 変化しない計算結果を事前に用意する
    private val window = DoubleArray(FRAME_SIZE) { n ->
        0.5 - 0.5 * cos(
            2.0 * PI * n / (FRAME_SIZE - 1)
        )
    }

    private val cosTable = Array(BIN_COUNT) { k ->
        DoubleArray(FRAME_SIZE) { n ->
            cos(2.0 * PI * (k + 1) * n / FRAME_SIZE)
        }
    }

    private val sinTable = Array(BIN_COUNT) { k ->
        DoubleArray(FRAME_SIZE) { n ->
            sin(2.0 * PI * (k + 1) * n / FRAME_SIZE)
        }
    }

    fun analyze(
        samples: FloatArray,
        sampleRate: Int
    ): BrightnessResult? {

        if (samples.isEmpty() || sampleRate <= 0) {
            return null
        }

        if (samples.size < FRAME_SIZE) {
            return null
        }

        var totalCentroid = 0.0
        var frameCount = 0
        var start = 0

        while (start + FRAME_SIZE <= samples.size) {
            var weightedSum = 0.0
            var magnitudeSum = 0.0

            for (k in 0 until BIN_COUNT) {
                var real = 0.0
                var imaginary = 0.0

                val cosValues = cosTable[k]
                val sinValues = sinTable[k]

                for (n in 0 until FRAME_SIZE) {
                    val sample =
                        samples[start + n].toDouble() * window[n]

                    real += sample * cosValues[n]
                    imaginary -= sample * sinValues[n]
                }

                val magnitude = sqrt(
                    real * real + imaginary * imaginary
                )

                val frequency =
                    (k + 1).toDouble() * sampleRate / FRAME_SIZE

                weightedSum += frequency * magnitude
                magnitudeSum += magnitude
            }

            if (magnitudeSum > 0.0) {
                totalCentroid += weightedSum / magnitudeSum
                frameCount++
            }

            start += HOP_SIZE
        }

        if (frameCount == 0) {
            return null
        }

        return BrightnessResult(
            spectralCentroidHz =
                (totalCentroid / frameCount).toFloat()
        )
    }
}