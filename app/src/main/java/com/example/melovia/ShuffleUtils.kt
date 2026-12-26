package xyz.amayadori.melovia

fun shuffleSongsByKeyCompatibility(
    targetSongs: List<Song>,
    keyData: Map<Long, String>
): List<Song> {

    val circleOfFifths = listOf(
        0, 7, 2, 9, 4, 11,
        6, 1, 8, 3, 10, 5
    )

    fun getKeyPosition(keyName: String?): Int? {
        if (keyName.isNullOrBlank()) {
            return null
        }

        val match = Regex(
            "^([A-G])([#b]?)\\s+(Major|Minor)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(keyName.trim()) ?: return null

        val note = match.groupValues[1].uppercase()
        val accidental = match.groupValues[2]
        val mode = match.groupValues[3].uppercase()

        val basePitch = when (note) {
            "C" -> 0
            "D" -> 2
            "E" -> 4
            "F" -> 5
            "G" -> 7
            "A" -> 9
            "B" -> 11
            else -> return null
        }

        var pitchClass = when (accidental) {
            "#" -> basePitch + 1
            "b" -> basePitch - 1
            else -> basePitch
        }

        pitchClass = ((pitchClass % 12) + 12) % 12

        if (mode == "MINOR") {
            pitchClass = (pitchClass + 3) % 12
        }

        val position = circleOfFifths.indexOf(pitchClass)
        return position.takeIf { it >= 0 }
    }

    if (targetSongs.size <= 1) {
        return targetSongs
    }

    // キー位置を曲ごとに一度だけ計算する
    val keyPositionBySongId = targetSongs.associate { song ->
        song.id to getKeyPosition(keyData[song.id])
    }

    // キー位置ごとに曲を分類する
    val songsByKeyPosition = Array(12) {
        mutableListOf<Song>()
    }

    val unknownKeySongs = mutableListOf<Song>()

    targetSongs.forEach { song ->
        val position = keyPositionBySongId[song.id]

        if (position == null) {
            unknownKeySongs.add(song)
        } else {
            songsByKeyPosition[position].add(song)
        }
    }

    // 各グループの曲をランダムな順番にする
    songsByKeyPosition.forEach { group ->
        group.shuffle()
    }
    unknownKeySongs.shuffle()

    val result = mutableListOf<Song>()

    // 最初の曲は全曲からランダムに選ぶ
    val firstIndex = kotlin.random.Random.nextInt(targetSongs.size)
    val firstSong = targetSongs[firstIndex]
    result.add(firstSong)

    val firstPosition = keyPositionBySongId[firstSong.id]

    if (firstPosition == null) {
        unknownKeySongs.remove(firstSong)
    } else {
        songsByKeyPosition[firstPosition].remove(firstSong)
    }

    // キーが分かる曲が残っているかを高速に確認する
    fun hasKnownKeySongs(): Boolean {
        return songsByKeyPosition.any { it.isNotEmpty() }
    }

    // 直前の曲に最も近いキー位置から順に候補を探す
    while (hasKnownKeySongs()) {
        val previousPosition =
            keyPositionBySongId[result.last().id]

        var nextPosition: Int? = null

        if (previousPosition != null) {
            for (distance in 0..6) {
                val positions = if (distance == 0) {
                    listOf(previousPosition)
                } else {
                    listOf(
                        (previousPosition + distance) % 12,
                        (previousPosition - distance + 12) % 12
                    ).distinct()
                }

                val availablePositions = positions.filter {
                    songsByKeyPosition[it].isNotEmpty()
                }

                if (availablePositions.isNotEmpty()) {
                    nextPosition = availablePositions.random()
                    break
                }
            }
        }

        // 前の曲のキーが不明な場合は、残っているキーグループから選ぶ
        if (nextPosition == null) {
            val availablePositions = songsByKeyPosition.indices.filter {
                songsByKeyPosition[it].isNotEmpty()
            }

            if (availablePositions.isEmpty()) {
                break
            }

            nextPosition = availablePositions.random()
        }

        val nextSong = songsByKeyPosition[nextPosition].removeAt(
            songsByKeyPosition[nextPosition].lastIndex
        )

        result.add(nextSong)
    }

    // キー不明の曲も漏れなく再生キューに含める
    result.addAll(unknownKeySongs)

    return result
}

fun detectCombinedPurposes(request: String): Set<String> {
    val text = request.trim()
    val purposes = mutableSetOf<String>()

    // 否定表現の対象になっている単語かどうかを判定
    fun isNegated(vararg keywords: String): Boolean {
        val negativeEndings =
            "(ではなくて|ではなく|じゃなくて|じゃなく)"

        return keywords.any { keyword ->
            Regex(
                Regex.escape(keyword) +
                        "[^、。]{0,8}" +
                        negativeEndings
            ).containsMatchIn(text)
        }
    }

    // 集中・作業・勉強
    if (
        (
                text.contains("集中") ||
                        text.contains("作業") ||
                        text.contains("勉強") ||
                        text.contains("仕事")
                ) &&
        !isNegated("集中", "作業", "勉強", "仕事")
    ) {
        purposes.add("集中したい")
    }

    // 元気・盛り上がり
    if (
        (
                text.contains("元気") ||
                        text.contains("盛り上") ||
                        text.contains("テンション") ||
                        text.contains("気分を上げ") ||
                        text.contains("やる気")
                ) &&
        !isNegated(
            "元気", "盛り上", "テンション",
            "気分を上げ", "やる気"
        )
    ) {
        purposes.add("元気を出したい")
    }

    // 落ち着き・リラックス
    if (
        (
                text.contains("落ち着") ||
                        text.contains("リラックス") ||
                        text.contains("ゆったり") ||
                        text.contains("穏やか") ||
                        text.contains("静か") ||
                        text.contains("のんびり")
                ) &&
        !isNegated(
            "落ち着", "リラックス", "ゆったり",
            "穏やか", "静か", "のんびり"
        )
    ) {
        purposes.add("落ち着いた曲を優先したい")
    }

    // 新しい曲の発見
    if (
        (
                text.contains("新しい曲") ||
                        text.contains("知らない曲") ||
                        text.contains("発見") ||
                        text.contains("新しい音楽") ||
                        text.contains("あまり聴いていない")
                ) &&
        !isNegated(
            "新しい曲", "知らない曲", "発見",
            "新しい音楽", "あまり聴いていない"
        )
    ) {
        purposes.add("新しい曲を発見したい")
    }

    // お気に入り
    if (
        (
                text.contains("お気に入り") ||
                        text.contains("好きな曲") ||
                        text.contains("好きな音楽")
                ) &&
        !isNegated("お気に入り", "好きな曲", "好きな音楽")
    ) {
        purposes.add("お気に入りを優先したい")
    }

    return purposes
}