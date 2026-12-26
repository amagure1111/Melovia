package xyz.amayadori.melovia

import kotlin.math.sqrt

object VolumeAnalyzer {

    data class VolumeResult(
        val averageVolume: Float,
        val volumeVariation: Float
    )

    fun analyze(samples: FloatArray): VolumeResult? {
        if (samples.isEmpty()) {
            return null
        }

        var sumSquares = 0.0

        for (sample in samples) {
            sumSquares += sample.toDouble() * sample.toDouble()
        }

        val rms = sqrt(sumSquares / samples.size).toFloat()

        val windowSize = 4096
        val windowVolumes = mutableListOf<Float>()

        var start = 0

        while (start < samples.size) {
            val end = minOf(start + windowSize, samples.size)

            var windowSumSquares = 0.0

            for (i in start until end) {
                val sample = samples[i].toDouble()
                windowSumSquares += sample * sample
            }

            val windowRms =
                sqrt(windowSumSquares / (end - start)).toFloat()

            windowVolumes.add(windowRms)
            start = end
        }

        val variation = if (windowVolumes.size >= 2) {
            val average = windowVolumes.average().toFloat()

            val variance = windowVolumes
                .map { volume ->
                    val difference = volume - average
                    difference * difference
                }
                .average()
                .toFloat()

            sqrt(variance.toDouble()).toFloat()
        } else {
            0f
        }

        return VolumeResult(
            averageVolume = rms,
            volumeVariation = variation
        )
    }
}