package xyz.amayadori.melovia

import kotlin.math.max
import kotlin.math.sqrt

/**
 * 音声データからBPMを推定する分析クラス。
 *
 * samples: -1.0～1.0程度の音声サンプル
 * sampleRate: 1秒あたりのサンプル数
 */
object BpmAnalyzer {

    data class Result(
        val bpm: Int?,
        val message: String
    )

    /**
     * 音声の強さの変化を調べ、拍の周期を推定します。
     */
    fun analyzePcm(
        samples: FloatArray,
        sampleRate: Int
    ): Result {
        if (sampleRate <= 0 || samples.size < sampleRate * 5) {
            return Result(null, "分析には5秒以上の音声が必要です")
        }

        // 音声を短い区間に分けて、各区間の音量を計算します。
        val frameSize = 1024
        val hopSize = 512

        if (samples.size < frameSize * 2) {
            return Result(null, "音声データが短すぎます")
        }

        val energy = mutableListOf<Float>()
        var start = 0

        while (start + frameSize <= samples.size) {
            var sum = 0.0

            for (i in start until start + frameSize) {
                val value = samples[i].toDouble()
                sum += value * value
            }

            energy.add(sqrt(sum / frameSize).toFloat())
            start += hopSize
        }

        if (energy.size < 10) {
            return Result(null, "分析できる音声データが不足しています")
        }

        // 音量が増加した部分を、拍の候補として抽出します。
        val onset = FloatArray(energy.size)

        for (i in 1 until energy.size) {
            onset[i] = max(0f, energy[i] - energy[i - 1])
        }

        val mean = onset.average().toFloat()
        for (i in onset.indices) {
            onset[i] = max(0f, onset[i] - mean)
        }

        // 1分間に60～200拍の範囲で、周期の一致度を調べます。
        val frameRate = sampleRate.toDouble() / hopSize
        val minLag = (frameRate * 60.0 / 200.0).toInt().coerceAtLeast(1)
        val maxLag = (frameRate * 60.0 / 60.0).toInt()

        var bestLag = 0
        var bestScore = 0.0

        for (lag in minLag..minOf(maxLag, onset.size / 2)) {
            var correlation = 0.0
            var leftEnergy = 0.0
            var rightEnergy = 0.0

            for (i in lag until onset.size) {
                val a = onset[i].toDouble()
                val b = onset[i - lag].toDouble()

                correlation += a * b
                leftEnergy += a * a
                rightEnergy += b * b
            }

            val denominator = sqrt(leftEnergy * rightEnergy)
            val score = if (denominator > 0.0) {
                correlation / denominator
            } else {
                0.0
            }

            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }

        if (bestLag == 0 || bestScore < 0.05) {
            return Result(null, "BPMを推定できませんでした")
        }

        val bpm = (60.0 * frameRate / bestLag).toInt()

        return Result(
            bpm = bpm,
            message = "推定BPM：$bpm"
        )
    }
}