package xyz.amayadori.melovia

object MoodAnalyzer {

    fun analyze(
        bpm: Int?,
        averageVolume: Float?,
        volumeVariation: Float?,
        brightnessHz: Float?
    ): String {

        // BPMを3段階で判定
        val bpmLabel = when {
            bpm == null -> "BPM未分析"
            bpm >= 120 -> "速め"
            bpm <= 85 -> "遅め"
            else -> "普通"
        }

        // 平均音量を3段階で判定
        val volumeLabel = when {
            averageVolume == null -> "音量未分析"
            averageVolume >= 0.22f -> "音量大きめ"
            averageVolume <= 0.18f -> "音量小さめ"
            else -> "音量中"
        }

        // 音量変化を3段階で判定
        val volumeVariationLabel = when {
            volumeVariation == null -> "音量変化未分析"
            volumeVariation >= 0.075f -> "音量変化大きめ"
            volumeVariation <= 0.060f -> "音量変化小さめ"
            else -> "音量変化中"
        }

        // 音の明るさを3段階で判定
        val brightnessLabel = when {
            brightnessHz == null -> "明るさ未分析"
            brightnessHz >= 3500f -> "音が明るめ"
            brightnessHz < 2000f -> "音が暗め"
            else -> "音が普通"
        }

        // 活動性の判定にはBPMと音量変化を使う
        var energeticScore = 0
        var calmScore = 0
        var activityFeatures = 0

        if (bpm != null) {
            activityFeatures++

            if (bpm >= 120) {
                energeticScore++
            } else if (bpm <= 85) {
                calmScore++
            }
        }

        if (volumeVariation != null) {
            activityFeatures++

            if (volumeVariation >= 0.075f) {
                energeticScore++
            } else if (volumeVariation <= 0.060f) {
                calmScore++
            }
        }

        // 既存の活動性判定を維持
        val activityLabel = when {
            activityFeatures == 0 ->
                "活動性判定保留"

            energeticScore >= calmScore + 1 ->
                "活動的"

            calmScore >= energeticScore + 1 ->
                "落ち着いた"

            else ->
                "活動性判定保留"
        }

        // 追加ムードを判定
        val additionalMoods = mutableListOf<String>()

        if (bpm != null && bpm >= 120 &&
            brightnessHz != null && brightnessHz >= 3500f
        ) {
            additionalMoods.add("軽快・爽やか")
        }

        if (bpm != null && bpm >= 120 &&
            averageVolume != null && averageVolume >= 0.22f &&
            volumeVariation != null && volumeVariation >= 0.075f
        ) {
            additionalMoods.add("力強い・ダイナミック")
        }

        if (bpm != null && bpm <= 85 &&
            volumeVariation != null && volumeVariation <= 0.060f
        ) {
            additionalMoods.add("穏やか・安定")
        }

        if (averageVolume != null && averageVolume <= 0.18f &&
            brightnessHz != null && brightnessHz < 2000f
        ) {
            additionalMoods.add("深みのある・ダーク")
        }

        if (volumeVariation != null && volumeVariation >= 0.075f) {
            additionalMoods.add("ドラマチック")
        }

        if (averageVolume != null && averageVolume <= 0.18f &&
            brightnessHz != null && brightnessHz >= 3500f
        ) {
            additionalMoods.add("温かい・柔らかい")
        }

        if (bpm != null && bpm >= 120 &&
            averageVolume != null &&
            averageVolume > 0.18f && averageVolume < 0.22f &&
            volumeVariation != null && volumeVariation >= 0.075f
        ) {
            additionalMoods.add("軽やか・遊び心がある")
        }

        if (bpm != null && bpm in 86..119 &&
            volumeVariation != null && volumeVariation <= 0.060f
        ) {
            additionalMoods.add("一定・淡々")
        }

        // 判定された追加ムードを表示用の文字列にまとめる
        val additionalMoodText = if (additionalMoods.isEmpty()) {
            ""
        } else {
            "・" + additionalMoods.joinToString("・")
        }

        // 既存の活動性ラベルを先頭に維持する
        return "$activityLabel$additionalMoodText（$bpmLabel・$volumeLabel・$volumeVariationLabel・$brightnessLabel）"
    }
}