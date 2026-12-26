package xyz.amayadori.melovia

data class AiSelectionResult(
    val bpmCondition: String,
    val volumeVariationCondition: String,
    val brightnessCondition: String,
    val averageVolumeCondition: String,
    val candidates: List<Song>,
    val inferredMoods: Set<String>
)

suspend fun processAiSelection(
    request: String,
    songs: List<Song>,
    getEffectiveBpm: (Long) -> Int?,
    getEffectiveVolumeVariation: (Long) -> Float?,
    getEffectiveBrightness: (Long) -> Float?,
    getEffectiveAverageVolume: (Long) -> Float?
): AiSelectionResult {

    // 1. BPMの条件
    val bpmResponse =
        LocalAiModelManager.askAiBpmCondition(request)

    val aiBpmCondition =
        org.json.JSONObject(bpmResponse)
            .getString("bpmCondition")

    // 2. 音量変化の条件
    val volumeResponse =
        LocalAiModelManager.askAiVolumeVariationCondition(request)

    val aiVolumeCondition =
        org.json.JSONObject(volumeResponse)
            .getString("volumeVariationCondition")

    // 3. 音の明るさの条件
    val brightnessResponse =
        LocalAiModelManager.askAiBrightnessCondition(request)

    val aiBrightnessCondition =
        org.json.JSONObject(brightnessResponse)
            .getString("brightnessCondition")

    // 4. 平均音量の条件
    val averageVolumeResponse =
        LocalAiModelManager.askAiAverageVolumeCondition(request)

    val aiAverageVolumeCondition =
        org.json.JSONObject(averageVolumeResponse)
            .getString("averageVolumeCondition")

    // 5. 曲の雰囲気を推定
    val moodResponse =
        LocalAiModelManager.askAiMoodCandidates(request)

    val moodJson =
        org.json.JSONObject(moodResponse)

    val moodArray =
        moodJson.getJSONArray("moods")

    val aiMoodCandidates =
        (0 until moodArray.length())
            .map { index ->
                moodArray.getString(index)
            }
            .toSet()

    // 6. 4条件に合う曲を抽出
    val conditionMatchedCandidates =
        songs.filter { song ->

            val bpm = getEffectiveBpm(song.id)

            val variation =
                getEffectiveVolumeVariation(song.id)

            val brightness =
                getEffectiveBrightness(song.id)

            val averageVolume =
                getEffectiveAverageVolume(song.id)

            val bpmMatches =
                when (aiBpmCondition) {
                    "速め" -> bpm != null && bpm >= 120
                    "遅め" -> bpm != null && bpm <= 85
                    "指定なし" -> true
                    else -> throw IllegalStateException(
                        "想定外のBPM条件です：" + aiBpmCondition
                    )
                }

            val volumeMatches =
                when (aiVolumeCondition) {
                    "大きめ" ->
                        variation != null && variation >= 0.075f

                    "小さめ" ->
                        variation != null && variation <= 0.060f

                    "指定なし" -> true

                    else -> throw IllegalStateException(
                        "想定外の音量変化条件です：" + aiVolumeCondition
                    )
                }

            val brightnessMatches =
                when (aiBrightnessCondition) {
                    "明るめ" ->
                        brightness != null && brightness >= 3500f

                    "暗め" ->
                        brightness != null && brightness < 2000f

                    "指定なし" -> true

                    else -> throw IllegalStateException(
                        "想定外の音の明るさ条件です：" + aiBrightnessCondition
                    )
                }

            val averageVolumeMatches =
                when (aiAverageVolumeCondition) {
                    "大きめ" ->
                        averageVolume != null && averageVolume >= 0.22f

                    "小さめ" ->
                        averageVolume != null && averageVolume <= 0.18f

                    "指定なし" -> true

                    else -> throw IllegalStateException(
                        "想定外の平均音量条件です：" + aiAverageVolumeCondition
                    )
                }

            bpmMatches &&
                    volumeMatches &&
                    brightnessMatches &&
                    averageVolumeMatches
        }

    // 7. 雰囲気との一致度で並べ替え
    val candidates =
        conditionMatchedCandidates.sortedByDescending { song ->

            if (aiMoodCandidates.isEmpty()) {
                0
            } else {
                val songMood =
                    MoodAnalyzer.analyze(
                        bpm = getEffectiveBpm(song.id),
                        averageVolume = getEffectiveAverageVolume(song.id),
                        volumeVariation = getEffectiveVolumeVariation(song.id),
                        brightnessHz = getEffectiveBrightness(song.id)
                    )

                aiMoodCandidates.count { mood ->
                    songMood.contains(mood)
                }
            }
        }

    return AiSelectionResult(
        bpmCondition = aiBpmCondition,
        volumeVariationCondition = aiVolumeCondition,
        brightnessCondition = aiBrightnessCondition,
        averageVolumeCondition = aiAverageVolumeCondition,
        candidates = candidates,
        inferredMoods = aiMoodCandidates
    )
}

