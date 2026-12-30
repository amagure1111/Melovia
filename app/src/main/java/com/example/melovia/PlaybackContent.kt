package xyz.amayadori.melovia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.padding

@Composable
fun PlaybackContent(
    showPlaybackControls: Boolean,
    playbackQueue: List<Song>,
    onPlaybackQueueChange: (List<Song>) -> Unit,
    getPlaybackSongs: () -> List<Song>,
    getCurrentShuffleSongs: () -> List<Song>,
    filteredSongs: List<Song>,
    allSongs: List<Song>,
    hiddenSongIds: Set<Long>,
    effectiveKeyBySongId: Map<Long, String>,
    considerKeyCompatibilityForShuffle: Boolean,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    onPlaySong: (Song) -> Unit,
    recommendationCountMode: String,
    onRecommendationCountModeChange: (String) -> Unit,
    recommendationCountText: String,
    onRecommendationCountTextChange: (String) -> Unit,
    recommendationPurposeMenuExpanded: Boolean,
    onRecommendationPurposeMenuExpandedChange: (Boolean) -> Unit,
    recommendationPurpose: String,
    onRecommendationPurposeChange: (String) -> Unit,
    favoriteSongIds: Set<Long>,
    playCountBySongId: Map<Long, Int>,
    getEffectiveBpm: (Long) -> Int?,
    getEffectiveAverageVolume: (Long) -> Float?,
    getEffectiveVolumeVariation: (Long) -> Float?,
    getEffectiveBrightness: (Long) -> Float?,
    naturalLanguageRequest: String,
    bpmBySongId: Map<Long, Int>,
    averageVolumeBySongId: Map<Long, Float>,
    volumeVariationBySongId: Map<Long, Float>,
    brightnessBySongId: Map<Long, Float>,
    recommendationCount: Int,
    discoveryConditionText: String?,
    onDiscoveryConditionTextChange: (String?) -> Unit
) {
    // おすすめ再生では、曲タブで非表示の曲を候補から除外する
    fun getRecommendationSongs(): List<Song> {
        return getPlaybackSongs().filter { song ->
            song.id !in hiddenSongIds
        }
    }
    if (showPlaybackControls) {
        Column(
            modifier = Modifier
                .fillMaxWidth()

        ) {
            Spacer(Modifier.height(4.dp))

            Text(
                "通常再生操作",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp
                )
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    val newQueue = getCurrentShuffleSongs()
                    onPlaybackQueueChange(newQueue)

                    if (newQueue.isNotEmpty()) {
                        onPlaySong(newQueue.first())
                    }
                },
                enabled = filteredSongs.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("絞り込んだ曲の先頭から再生")
            }

            Button(
                onClick = {
                    // 現在表示している曲一覧をシャッフル対象にする
                    val songsToShuffle = getCurrentShuffleSongs()

                    if (songsToShuffle.isNotEmpty()) {
                        // バックグラウンド処理に渡す値を先に取得する
                        val keyDataForShuffle = effectiveKeyBySongId
                        val useKeyCompatibility =
                            considerKeyCompatibilityForShuffle

                        // 非同期処理を開始する
                        coroutineScope.launch {
                            val shuffledSongs = if (useKeyCompatibility) {
                                // キー相性の計算はバックグラウンドで行う
                                withContext(Dispatchers.Default) {
                                    shuffleSongsByKeyCompatibility(
                                        songsToShuffle,
                                        keyDataForShuffle
                                    )
                                }
                            } else {
                                // 従来どおりのランダムシャッフル
                                songsToShuffle.shuffled()
                            }

                            // 計算完了後、再生キューを更新する
                            onPlaybackQueueChange(shuffledSongs)

                            // シャッフル後の先頭曲を再生する
                            shuffledSongs.firstOrNull()?.let { song ->
                                onPlaySong(song)
                            }
                        }
                    }
                },
                enabled = getCurrentShuffleSongs().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("シャッフル再生")
            }


            Spacer(Modifier.height(20.dp))

            Text(
                "おすすめ再生操作",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp
                )
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "おすすめ曲数",
                style = MaterialTheme.typography.titleMedium
            )


            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onRecommendationCountModeChange("3曲")
                    }
                ) {
                    Text("3曲")
                }

                Button(
                    onClick = {
                        onRecommendationCountModeChange("5曲")
                    }
                ) {
                    Text("5曲")
                }

                Button(
                    onClick = {
                        onRecommendationCountModeChange("10曲")
                    }
                ) {
                    Text("10曲")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onRecommendationCountModeChange("20曲")
                    }
                ) {
                    Text("20曲")
                }

                Button(
                    onClick = {
                        onRecommendationCountModeChange("全曲")
                    }
                ) {
                    Text("全曲")
                }

                Button(
                    onClick = {
                        onRecommendationCountModeChange("自由入力")
                    }
                ) {
                    Text("自由")
                }
            }

            Text(
                "現在の設定：$recommendationCountMode"
            )

            if (recommendationCountMode == "自由入力") {
                OutlinedTextField(
                    value = recommendationCountText,
                    onValueChange = { newValue ->
                        if (
                            newValue.all { it.isDigit() } &&
                            newValue.length <= 4
                        ) {
                            onRecommendationCountTextChange(newValue)
                        }
                    },
                    label = {
                        Text("おすすめ曲数を入力")
                    },
                    placeholder = {
                        Text("例：30")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(4.dp))

            // おすすめ目的
            Box {
                OutlinedButton(
                    onClick = {
                        onRecommendationPurposeMenuExpandedChange(true)
                    }
                ) {
                    Text("おすすめ目的：$recommendationPurpose")
                }

                DropdownMenu(
                    expanded = recommendationPurposeMenuExpanded,
                    onDismissRequest = {
                        onRecommendationPurposeMenuExpandedChange(false)
                    }
                ) {
                    listOf(
                        "指定なし",
                        "一日の疲れを癒やしたい",
                        "作業のリズムを整えたい",
                        "気分を明るく切り替えたい",
                        "移動時間を楽しみたい",
                        "自分の好みを再発見したい"
                    ).forEach { purpose ->
                        DropdownMenuItem(
                            text = {
                                Text(purpose)
                            },
                            onClick = {
                                onRecommendationPurposeChange(purpose)
                                onRecommendationPurposeMenuExpandedChange(false)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))


            Button(
                onClick = {
                    // お気に入り曲だけを抽出する
                    val favoriteSongs = getPlaybackSongs()
                        .filter { song ->
                            song.id in favoriteSongIds
                        }

                    // お気に入り曲をランダムな順番にし、
                    // おすすめ曲数で指定された数だけ選ぶ
                    val newQueue = favoriteSongs
                        .shuffled()
                        .take(recommendationCount)

                    // 選ばれた曲を再生キューに反映する
                    onPlaybackQueueChange(newQueue)

// 選ばれた曲の先頭から再生する
                    newQueue.firstOrNull()?.let { song ->
                        onPlaySong(song)
                    }
                },
                enabled = getPlaybackSongs().any { song ->
                    song.id in favoriteSongIds
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("お気に入りからシャッフル再生")
            }

            Button(
                onClick = {
                    val recommendedSongs = getPlaybackSongs()
                        .filter { song ->
                            song.id in favoriteSongIds
                        }
                        .sortedByDescending { song ->
                            playCountBySongId[song.id] ?: 0
                        }

                    val newQueue = recommendedSongs.take(recommendationCount)
                    onPlaybackQueueChange(newQueue)

                    if (newQueue.isNotEmpty()) {
                        onPlaySong(newQueue.first())
                    }
                },
                enabled = getPlaybackSongs().any { song ->
                    song.id in favoriteSongIds
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("お気に入りから再生数順再生")
            }

            Button(
                onClick = {
                    val recommendedSongs = getRecommendationSongs()
                        .filter { song ->
                            (playCountBySongId[song.id] ?: 0) <= 5
                        }
                        .shuffled()

                    val newQueue = recommendedSongs.take(recommendationCount)

                    onPlaybackQueueChange(newQueue)

                    newQueue.firstOrNull()?.let { song ->
                        onPlaySong(song)
                    }
                },
                enabled = getPlaybackSongs().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("未開拓な曲のおすすめ再生")
            }

            Button(
                onClick = {
                    val recommendedSongs = getRecommendationSongs()
                        .groupBy { song ->
                            playCountBySongId[song.id] ?: 0
                        }
                        .toSortedMap()
                        .values
                        .flatMap { songs ->
                            songs.shuffled()
                        }

                    val newQueue = recommendedSongs.take(recommendationCount)

                    onPlaybackQueueChange(newQueue)

                    newQueue.firstOrNull()?.let { song ->
                        onPlaySong(song)
                    }
                },
                enabled = getPlaybackSongs().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("聴かない曲からおすすめ再生")
            }



            Button(
                onClick = {
                    if (recommendationPurpose == "自分の好みを再発見したい") {
                        val bpmChoices = listOf(
                            "指定なし", "速め", "普通", "遅め"
                        )
                        val variationChoices = listOf(
                            "指定なし", "大きめ", "中", "小さめ"
                        )
                        val volumeChoices = listOf(
                            "指定なし", "大きめ", "中", "小さめ"
                        )
                        val brightnessChoices = listOf(
                            "指定なし", "明るめ", "普通", "暗め"
                        )

                        var selectedConditions: List<String>? = null
                        var selectedSongs: List<Song> = emptyList()

                        // 条件をランダムに選び、最大10回まで曲を探す
                        repeat(10) {
                            if (selectedSongs.isEmpty()) {
                                val conditions = listOf(
                                    bpmChoices.random(),
                                    variationChoices.random(),
                                    volumeChoices.random(),
                                    brightnessChoices.random()
                                )

                                val candidates = allSongs.filter { song ->
                                    val bpm = getEffectiveBpm(song.id)
                                    val variation =
                                        getEffectiveVolumeVariation(song.id)
                                    val volume =
                                        getEffectiveAverageVolume(song.id)
                                    val brightness =
                                        getEffectiveBrightness(song.id)

                                    val bpmMatches = when (conditions[0]) {
                                        "速め" -> bpm != null && bpm >= 120
                                        "普通" -> bpm != null && bpm in 86..119
                                        "遅め" -> bpm != null && bpm <= 85
                                        else -> true
                                    }

                                    val variationMatches = when (conditions[1]) {
                                        "大きめ" ->
                                            variation != null && variation >= 0.075f
                                        "中" ->
                                            variation != null &&
                                                    variation > 0.060f &&
                                                    variation < 0.075f
                                        "小さめ" ->
                                            variation != null && variation <= 0.060f
                                        else -> true
                                    }

                                    val volumeMatches = when (conditions[2]) {
                                        "大きめ" -> volume != null && volume >= 0.22f
                                        "中" ->
                                            volume != null &&
                                                    volume > 0.18f &&
                                                    volume < 0.22f
                                        "小さめ" -> volume != null && volume <= 0.18f
                                        else -> true
                                    }

                                    val brightnessMatches = when (conditions[3]) {
                                        "明るめ" ->
                                            brightness != null && brightness >= 3500f
                                        "普通" ->
                                            brightness != null &&
                                                    brightness >= 2000f &&
                                                    brightness < 3500f
                                        "暗め" -> brightness != null && brightness < 2000f
                                        else -> true
                                    }

                                    song.id !in hiddenSongIds &&
                                            bpmMatches &&
                                            variationMatches &&
                                            volumeMatches &&
                                            brightnessMatches
                                }

                                if (candidates.isNotEmpty()) {
                                    selectedConditions = conditions
                                    selectedSongs = candidates.shuffled()
                                }
                            }
                        }

                        onDiscoveryConditionTextChange(
                            selectedConditions?.let { conditions ->
                            "今回選ばれた条件\n" +
                                    "BPM：${conditions[0]}\n" +
                                    "音量変化：${conditions[1]}\n" +
                                    "平均音量：${conditions[2]}\n" +
                                    "音の明るさ：${conditions[3]}"
                            } ?: "今回選ばれた条件\n条件に合う曲が見つかりませんでした。"
                        )

                        val newQueue = selectedSongs.take(recommendationCount)
                        onPlaybackQueueChange(newQueue)

                        if (newQueue.isNotEmpty()) {
                            onPlaySong(newQueue.first())
                        }
                    } else {
                        onDiscoveryConditionTextChange(null)

                        val songs = getRecommendationSongs()

                    val combinedPurposes =
                        detectCombinedPurposes(naturalLanguageRequest)

                    val useCombinedPurpose = combinedPurposes.size >= 2

                    // 曲の雰囲気を判定し、指定された雰囲気なら優先順位を上げる
                    fun moodPriority(song: Song, targetMood: String): Int {
                        val mood = MoodAnalyzer.analyze(
                            bpm = bpmBySongId[song.id],
                            averageVolume = averageVolumeBySongId[song.id],
                            volumeVariation = volumeVariationBySongId[song.id],
                            brightnessHz = brightnessBySongId[song.id]
                        )

                        return if (mood.startsWith(targetMood)) 0 else 1
                    }

                    fun favoritePriority(song: Song): Int {
                        return if (song.id in favoriteSongIds) 0 else 1
                    }

                    fun playCount(song: Song): Int {
                        return playCountBySongId[song.id] ?: 0
                    }

                    fun bpmAscending(song: Song): Int {
                        return bpmBySongId[song.id] ?: Int.MAX_VALUE
                    }

                    fun bpmDescending(song: Song): Int {
                        return bpmBySongId[song.id] ?: Int.MIN_VALUE
                    }

                    val recommendedSongs =
                        if (useCombinedPurpose) {
                            when {
                                // 3つの目的：集中＋お気に入り＋新しい曲
                                combinedPurposes.contains("集中したい") &&
                                        combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 3つの目的：元気＋お気に入り＋新しい曲
                                combinedPurposes.contains("元気を出したい") &&
                                        combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "活動的")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 3つの目的：集中＋お気に入り＋落ち着いた曲
                                combinedPurposes.contains("集中したい") &&
                                        combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("落ち着いた曲を優先したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            bpmAscending(it)
                                        }
                                    )
                                }

                                // 3つの目的：集中＋落ち着いた曲＋新しい曲
                                combinedPurposes.contains("集中したい") &&
                                        combinedPurposes.contains("落ち着いた曲を優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            playCount(it)
                                        }.thenBy {
                                            bpmAscending(it)
                                        }
                                    )
                                }

                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("落ち着いた曲を優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 3つの目的：お気に入り＋活動的＋新しい曲
                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("元気を出したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "活動的")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }


                                // 2つの目的：集中＋落ち着いた曲
                                combinedPurposes.contains("集中したい") &&
                                        combinedPurposes.contains("落ち着いた曲を優先したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            bpmAscending(it)
                                        }
                                    )
                                }

                                // 2つの目的：元気＋新しい曲
                                combinedPurposes.contains("元気を出したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            moodPriority(it, "活動的")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 2つの目的：集中＋新しい曲
                                combinedPurposes.contains("集中したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 2つの目的：お気に入り＋集中
                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("集中したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            bpmAscending(it)
                                        }
                                    )
                                }

                                // 2つの目的：お気に入り＋落ち着いた曲
                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("落ち着いた曲を優先したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            bpmAscending(it)
                                        }
                                    )
                                }

                                // 2つの目的：お気に入り＋元気
                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("元気を出したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            moodPriority(it, "活動的")
                                        }.thenByDescending {
                                            bpmDescending(it)
                                        }
                                    )
                                }



                                // 2つの目的：お気に入り＋新しい曲
                                combinedPurposes.contains("お気に入りを優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            favoritePriority(it)
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }

                                // 2つの目的：落ち着いた曲＋新しい曲
                                combinedPurposes.contains("落ち着いた曲を優先したい") &&
                                        combinedPurposes.contains("新しい曲を発見したい") -> {
                                    songs.sortedWith(
                                        compareBy<Song> {
                                            moodPriority(it, "落ち着いた")
                                        }.thenBy {
                                            playCount(it)
                                        }
                                    )
                                }



                                else -> {
                                    songs.sortedByDescending { song ->
                                        var score = 0

                                        // お気に入りを優先
                                        if (
                                            "お気に入りを優先したい" in combinedPurposes &&
                                            favoritePriority(song) == 0
                                        ) {
                                            score += 100
                                        }

                                        // 集中・落ち着きを優先
                                        if (
                                            (
                                                    "集中したい" in combinedPurposes ||
                                                            "落ち着いた曲を優先したい" in combinedPurposes
                                                    ) &&
                                            moodPriority(song, "落ち着いた") == 0
                                        ) {
                                            score += 50
                                        }

                                        // 元気を出したい場合は活動的な曲を優先
                                        if (
                                            "元気を出したい" in combinedPurposes &&
                                            moodPriority(song, "活動的") == 0
                                        ) {
                                            score += 50
                                        }

                                        // 再生回数が少ない曲を優先
                                        if ("新しい曲を発見したい" in combinedPurposes) {
                                            score += 20 - playCount(song).coerceIn(0, 20)
                                        }

                                        score
                                    }
                                }
                            }
                        } else {
                            fun purposeScore(song: Song): Int {
                                val bpm = getEffectiveBpm(song.id)
                                val variation =
                                    getEffectiveVolumeVariation(song.id)
                                val volume =
                                    getEffectiveAverageVolume(song.id)
                                val brightness =
                                    getEffectiveBrightness(song.id)

                                var score = 0

                                when (recommendationPurpose) {

                                    "一日の疲れを癒やしたい" -> {
                                        when {
                                            bpm != null && bpm <= 85 -> score += 3
                                            bpm != null && bpm in 86..119 -> score += 1
                                            bpm != null && bpm >= 120 -> score -= 2
                                        }

                                        when {
                                            variation != null &&
                                                    variation <= 0.060f -> score += 3
                                            variation != null &&
                                                    variation < 0.075f -> score += 1
                                            variation != null -> score -= 2
                                        }

                                        when {
                                            volume != null && volume <= 0.18f ->
                                                score += 2
                                            volume != null && volume < 0.22f ->
                                                score += 1
                                            volume != null -> score -= 1
                                        }

                                        when {
                                            brightness != null &&
                                                    brightness < 2000f -> score += 1
                                            brightness != null &&
                                                    brightness >= 3500f -> score -= 1
                                        }
                                    }

                                    "作業のリズムを整えたい" -> {
                                        when {
                                            bpm != null && bpm in 86..119 ->
                                                score += 3
                                            bpm != null && bpm <= 85 ->
                                                score += 1
                                            bpm != null -> score -= 1
                                        }

                                        when {
                                            variation != null &&
                                                    variation <= 0.060f -> score += 3
                                            variation != null &&
                                                    variation < 0.075f -> score += 1
                                            variation != null -> score -= 2
                                        }

                                        when {
                                            volume != null &&
                                                    volume > 0.18f &&
                                                    volume < 0.22f -> score += 2
                                            volume != null && volume <= 0.18f ->
                                                score += 1
                                            volume != null && volume >= 0.22f ->
                                                score -= 1
                                        }

                                        if (
                                            brightness != null &&
                                            brightness >= 2000f &&
                                            brightness < 3500f
                                        ) {
                                            score += 1
                                        }
                                    }

                                    "気分を明るく切り替えたい" -> {
                                        when {
                                            brightness != null && brightness >= 3500f ->
                                                score += 4
                                            brightness != null && brightness >= 2000f ->
                                                score += 1
                                            brightness != null ->
                                                score -= 2
                                        }

                                        when {
                                            bpm != null && bpm >= 120 ->
                                                score += 4
                                            bpm != null && bpm in 86..119 ->
                                                score += 1
                                            bpm != null ->
                                                score -= 2
                                        }

                                        when {
                                            variation != null && variation >= 0.075f ->
                                                score += 3
                                            variation != null && variation > 0.060f ->
                                                score += 1
                                        }

                                        when {
                                            volume != null && volume >= 0.22f ->
                                                score += 2
                                            volume != null && volume > 0.18f ->
                                                score += 1
                                            volume != null ->
                                                score -= 1
                                        }
                                    }

                                    "移動時間を楽しみたい" -> {
                                        when {
                                            bpm != null && bpm >= 120 -> score += 2
                                            bpm != null && bpm >= 86 -> score += 2
                                        }

                                        when {
                                            variation != null &&
                                                    variation >= 0.075f -> score += 2
                                            variation != null &&
                                                    variation > 0.060f -> score += 1
                                        }

                                        when {
                                            brightness != null &&
                                                    brightness >= 3500f -> score += 2
                                            brightness != null &&
                                                    brightness >= 2000f -> score += 1
                                        }

                                        when {
                                            volume != null && volume >= 0.22f ->
                                                score += 1
                                            volume != null && volume > 0.18f ->
                                                score += 1
                                        }
                                    }
                                }

                                return score
                            }

                            val scoredSongs =
                                songs.map { song ->
                                    song to purposeScore(song)
                                }

                            val purposeFilteredSongs =
                                if (recommendationPurpose == "指定なし") {
                                    songs.shuffled()
                                } else if (
                                    recommendationPurpose == "作業のリズムを整えたい"
                                ) {
                                    val highestScore =
                                        scoredSongs.maxOfOrNull { it.second } ?: 0

                                    scoredSongs
                                        .filter { it.second >= highestScore - 2 }
                                        .shuffled()
                                        .map { it.first }
                                } else {
                                    scoredSongs
                                        .groupBy { it.second }
                                        .toSortedMap(
                                            compareByDescending<Int> { it }
                                        )
                                        .values
                                        .flatMap { group ->
                                            group.shuffled().map { it.first }
                                        }
                                }

                            purposeFilteredSongs
                        }


                        val newQueue = recommendedSongs.take(recommendationCount)
                    onPlaybackQueueChange(newQueue)

                    if (newQueue.isNotEmpty()) {
                        onPlaySong(newQueue.first())
                    }
                    }
                },
                enabled = getPlaybackSongs().isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("目的に合わせておすすめ再生")
            }

            if (recommendationPurpose == "自分の好みを再発見したい") {
                discoveryConditionText?.let { conditionText ->
                    Text(
                        text = conditionText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 8.dp,
                                vertical = 4.dp
                            )
                    )
                }
            }












        }
    }
}
