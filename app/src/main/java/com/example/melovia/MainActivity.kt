package xyz.amayadori.melovia


import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import android.content.Context
import java.io.File
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.compose.runtime.DisposableEffect
import androidx.media3.common.Player
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Surface
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import android.media.audiofx.Visualizer
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.platform.LocalConfiguration



data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val uri: Uri,
    val albumId: Long = -1L,
    val album: String = "不明なアルバム",
    val folderPath: String = ""
)

// プレイリストのデータ
data class MusicPlaylist(
    val name: String,
    val songIds: List<Long>
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val context = LocalContext.current

            // カラーテーマの保存先
            val themePreferences = remember {
                context.getSharedPreferences(
                    "app_theme_settings",
                    Context.MODE_PRIVATE
                )
            }

            // 保存済みのテーマを読み込む
            var selectedColorTheme by remember {
                mutableStateOf(
                    themePreferences.getString(
                        "color_theme",
                        "ブルー"
                    ) ?: "ブルー"
                )
            }

            // 選択されたテーマに応じて配色を決める
            val appColorScheme = when (selectedColorTheme) {

                "グリーン" -> lightColorScheme(
                    primary = Color(0xFF2E7D32),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFC8E6C9),
                    onPrimaryContainer = Color(0xFF1B5E20),
                    secondary = Color(0xFF558B2F),
                    tertiary = Color(0xFF00695C)
                )

                "パープル" -> lightColorScheme(
                    primary = Color(0xFF6750A4),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFEADDFF),
                    onPrimaryContainer = Color(0xFF21005D),
                    secondary = Color(0xFF625B71),
                    tertiary = Color(0xFF7D5260)
                )

                "ダーク" -> darkColorScheme(
                    primary = Color(0xFFD0BCFF),
                    onPrimary = Color(0xFF381E72),
                    primaryContainer = Color(0xFF4F378B),
                    onPrimaryContainer = Color(0xFFEADDFF),
                    secondary = Color(0xFFCCC2DC),
                    tertiary = Color(0xFFEFB8C8)
                )

                else -> lightColorScheme(
                    primary = Color(0xFF3568B8),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFD7E3FF),
                    onPrimaryContainer = Color(0xFF001B3F),
                    secondary = Color(0xFF565F71),
                    tertiary = Color(0xFF725572)
                )
            }

            MaterialTheme(
                colorScheme = appColorScheme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    MusicScreen(
                        selectedColorTheme = selectedColorTheme,
                        onColorThemeChange = { newTheme ->
                            selectedColorTheme = newTheme

                            themePreferences.edit()
                                .putString("color_theme", newTheme)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

// ミリ秒を「分:秒」に変換する
fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%02d:%02d".format(minutes, seconds)
}

data class AiSelectionConditions(
    val activity: String = "",
    val tempo: String = "",
    val purpose: String = ""
)

fun extractAiSelectionConditions(
    response: String
): AiSelectionConditions {

    // まずJSON形式の回答を読み取る
    try {
        val json = org.json.JSONObject(response)

        val activity = json.optString("activity").trim()
        val tempo = json.optString("tempo").trim()
        val purpose = json.optString("purpose").trim()

        if (
            activity.isNotBlank() ||
            tempo.isNotBlank() ||
            purpose.isNotBlank()
        ) {
            return correctAiSelectionConditions(
                AiSelectionConditions(
                    activity = activity,
                    tempo = tempo,
                    purpose = purpose
                )
            )
        }
    } catch (_: Exception) {
        // JSONとして読めない場合は、従来の文章形式を試す
    }

    // 従来の「活動性：活動的」のような回答も読み取る
    fun extractValue(vararg labels: String): String {
        for (label in labels) {
            val pattern = Regex(
                "(?m)^[\\s　]*${Regex.escape(label)}[\\s　]*[:：][\\s　]*(.*?)\\s*$"
            )

            val value = pattern.find(response)
                ?.groupValues
                ?.getOrNull(1)
                ?.trim()
                .orEmpty()

            if (value.isNotBlank()) {
                return value
            }
        }

        return ""
    }

    return correctAiSelectionConditions(
        AiSelectionConditions(
            activity = extractValue("活動性", "activity"),
            tempo = extractValue("テンポ", "tempo"),
            purpose = extractValue("選曲目的", "選択目的", "purpose")
        )
    )
}

fun correctAiSelectionConditions(
    conditions: AiSelectionConditions
): AiSelectionConditions {

    val correctedActivity = when (conditions.purpose) {
        "読書・集中",
        "リラックス・休息",
        "作業・勉強" -> "落ち着いた"

        "ランニング・運動" -> "活動的"

        else -> conditions.activity
    }

    val correctedTempo = when (conditions.purpose) {
        "読書・集中",
        "リラックス・休息" -> {
            if (conditions.tempo == "指定なし" ||
                conditions.tempo.isBlank()
            ) {
                "遅め"
            } else {
                conditions.tempo
            }
        }

        "ランニング・運動" -> {
            if (conditions.tempo == "指定なし" ||
                conditions.tempo.isBlank()
            ) {
                "速め"
            } else {
                conditions.tempo
            }
        }

        else -> conditions.tempo
    }

    return conditions.copy(
        activity = correctedActivity,
        tempo = correctedTempo
    )
}

private fun sortFilteredSongs(
    filteredSongs: List<Song>,
    bpmSort: String,
    getEffectiveBpm: (Long) -> Int?,
    getEffectiveBrightness: (Long) -> Float?,
    playCountBySongId: Map<Long, Int>,
    averageVolumeBySongId: Map<Long, Float>,
    volumeVariationBySongId: Map<Long, Float>,
    effectiveKeyBySongId: Map<Long, String>
): List<Song> {

    // キーの音名を、Cから始まる半音順の数値に変換する
    fun getKeyOrder(songId: Long): Int {
        val keyName = effectiveKeyBySongId[songId]
            ?: return Int.MAX_VALUE

        val note = keyName.trim()
            .substringBefore(" ")
            .replace("♯", "#")
            .replace("♭", "b")

        return when (note) {
            "C" -> 0
            "C#", "Db" -> 1
            "D" -> 2
            "D#", "Eb" -> 3
            "E" -> 4
            "F" -> 5
            "F#", "Gb" -> 6
            "G" -> 7
            "G#", "Ab" -> 8
            "A" -> 9
            "A#", "Bb" -> 10
            "B" -> 11
            else -> Int.MAX_VALUE
        }
    }

    return when (bpmSort) {

        "BPMが高い順" -> filteredSongs.sortedByDescending {
            getEffectiveBpm(it.id) ?: Int.MIN_VALUE
        }

        "BPMが低い順" -> filteredSongs.sortedBy {
            getEffectiveBpm(it.id) ?: Int.MAX_VALUE
        }

        "平均音量が大きい順" -> filteredSongs.sortedByDescending {
            averageVolumeBySongId[it.id] ?: Float.NEGATIVE_INFINITY
        }

        "平均音量が小さい順" -> filteredSongs.sortedBy {
            averageVolumeBySongId[it.id] ?: Float.POSITIVE_INFINITY
        }

        "音量変化が大きい順" -> filteredSongs.sortedByDescending {
            volumeVariationBySongId[it.id] ?: Float.NEGATIVE_INFINITY
        }

        "音量変化が小さい順" -> filteredSongs.sortedBy {
            volumeVariationBySongId[it.id] ?: Float.POSITIVE_INFINITY
        }

        "明るさが高い順" -> filteredSongs.sortedByDescending {
            getEffectiveBrightness(it.id) ?: Float.NEGATIVE_INFINITY
        }

        "明るさが低い順" -> filteredSongs.sortedBy {
            getEffectiveBrightness(it.id) ?: Float.POSITIVE_INFINITY
        }

        "キー順（Cから）" -> filteredSongs.sortedBy {
            getKeyOrder(it.id)
        }

        "再生回数が多い順" -> filteredSongs.sortedByDescending {
            playCountBySongId[it.id] ?: 0
        }

        "再生回数が少ない順" -> filteredSongs.sortedBy {
            playCountBySongId[it.id] ?: 0
        }

        else -> filteredSongs
    }
}

@Composable
fun MusicScreen(
    selectedColorTheme: String,
    onColorThemeChange: (String) -> Unit
) {
    val context = LocalContext.current



    // 接続が完了するまで使用する仮のプレイヤー
    val fallbackPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

// 既存の再生処理から利用するプレイヤー
    var player by remember {
        mutableStateOf<Player>(fallbackPlayer)
    }

// バックグラウンド再生サービスへの接続
    val connection = remember(context) {
        MusicPlayerConnection(context)
    }

// 接続が完了したら、サービス側のプレイヤーに切り替える
    DisposableEffect(connection) {
        val listener = Runnable {
            try {
                val controller = connection.controllerFuture.get()

                player = controller

                // 仮のプレイヤーは不要になるため解放する
                fallbackPlayer.release()
            } catch (_: Exception) {
                // 接続に失敗した場合は、仮のプレイヤーを維持する
            }
        }

        connection.controllerFuture.addListener(
            listener,
            ContextCompat.getMainExecutor(context)
        )

        onDispose {
            connection.release()
            fallbackPlayer.release()
        }
    }

    val songsState = remember {
        mutableStateOf<List<Song>>(emptyList())
    }
    var songs by songsState

    // プレイリストの保存先
    val playlistPreferences = remember {
        context.getSharedPreferences(
            "playlist_data",
            Context.MODE_PRIVATE
        )
    }

// 保存済みプレイリストを読み込む
    var playlists by remember {
        mutableStateOf(
            run {
                val savedJson = playlistPreferences.getString(
                    "playlists",
                    "[]"
                ) ?: "[]"

                runCatching {
                    val jsonArray = org.json.JSONArray(savedJson)

                    List(jsonArray.length()) { index ->
                        val item = jsonArray.getJSONObject(index)

                        val songIdsJson = item.getJSONArray("songIds")

                        MusicPlaylist(
                            name = item.getString("name"),
                            songIds = List(songIdsJson.length()) {
                                songIdsJson.getLong(it)
                            }
                        )
                    }
                }.getOrDefault(emptyList())
            }
        )
    }

    // 新しいプレイリストの入力名
    var newPlaylistName by remember {
        mutableStateOf("")
    }

    // 新規プレイリストに登録する曲の選択状態
    var selectedPlaylistSongIds by remember {
        mutableStateOf<Set<Long>>(emptySet())
    }

// 新規プレイリスト作成画面の表示状態
    var showPlaylistSongSelector by remember {
        mutableStateOf(false)
    }

    // 既存プレイリストに追加する曲の選択状態
    var selectedAddPlaylistSongIds by remember {
        mutableStateOf<Set<Long>>(emptySet())
    }

// 既存プレイリストへの曲追加画面の表示状態
    var showAddPlaylistSongSelector by remember {
        mutableStateOf(false)
    }

    // プレイリストの曲追加メニューの表示状態
    var showPlaylistAddButtons by remember {
        mutableStateOf(false)
    }

    // 詳細画面からプレイリストへ追加する曲のID
    var songToAddToPlaylistId by remember {
        mutableStateOf<Long?>(null)
    }

    // 詳細画面から新規作成するプレイリストに追加する曲のID
    var songToCreatePlaylistWithId by remember {
        mutableStateOf<Long?>(null)
    }

// 詳細画面からの新規プレイリスト作成ダイアログの表示状態
    var showCreatePlaylistFromPlayer by remember {
        mutableStateOf(false)
    }

// 詳細画面から新規作成するプレイリスト名
    var playerPlaylistName by remember {
        mutableStateOf("")
    }

// 選択中のプレイリスト名
    var selectedPlaylistName by remember {
        mutableStateOf<String?>(null)
    }

    // プレイリストを端末内に保存する
    fun savePlaylists(targetPlaylists: List<MusicPlaylist>) {
        val jsonArray = org.json.JSONArray()

        targetPlaylists.forEach { playlist ->
            val songIdsJson = org.json.JSONArray()

            playlist.songIds.forEach { songId ->
                songIdsJson.put(songId)
            }

            val item = org.json.JSONObject().apply {
                put("name", playlist.name)
                put("songIds", songIdsJson)
            }

            jsonArray.put(item)
        }

        playlistPreferences.edit()
            .putString("playlists", jsonArray.toString())
            .apply()

        playlists = targetPlaylists
    }

    val currentSongState = remember {
        mutableStateOf<Song?>(null)
    }
    var currentSong by currentSongState

    // 保存済みの再生回数を読み込む
    val playCountPreferences =
        remember {
            context.getSharedPreferences("play_count_data", 0)
        }

    var playCountBySongId by remember {
        mutableStateOf(
            playCountPreferences.all
                .mapNotNull { (key, value) ->
                    val songId = key.toLongOrNull()
                    val count = (value as? Int)

                    if (songId != null && count != null) {
                        songId to count
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }

    val statusState = remember {
        mutableStateOf("音楽を読み込んでいます")
    }

    var status by statusState

    // BPM分析の結果
    val bpmResultState = remember {
        mutableStateOf("")
    }
    var bpmResult by bpmResultState

    // 全曲音量分析の進捗表示
    val batchVolumeResultState = remember {
        mutableStateOf("")
    }
    var batchVolumeResult by batchVolumeResultState

    // BPM分析中かどうか
    val isAnalyzingState = remember {
        mutableStateOf(false)
    }
    var isAnalyzing by isAnalyzingState

    // 全曲BPM分析の進捗表示
    val batchBpmResultState = remember {
        mutableStateOf("")
    }
    var batchBpmResult by batchBpmResultState

    val volumeResultState = remember {
        mutableStateOf("")
    }
    var volumeResult by volumeResultState

    val isVolumeAnalyzingState = remember {
        mutableStateOf(false)
    }
    var isVolumeAnalyzing by isVolumeAnalyzingState

    val brightnessResultState = remember {
        mutableStateOf("")
    }
    var brightnessResult by brightnessResultState

    val isBrightnessAnalyzingState = remember {
        mutableStateOf(false)
    }
    var isBrightnessAnalyzing by isBrightnessAnalyzingState

    // 全曲明るさ分析の進捗表示
    val batchBrightnessResultState = remember {
        mutableStateOf("")
    }
    var batchBrightnessResult by batchBrightnessResultState

    var songDataExportResult by remember {
        mutableStateOf("")
    }

    // 保存済みのBPMを読み込む
    val bpmBySongIdState = remember {
        mutableStateOf(
            context.getSharedPreferences("bpm_data", 0)
                .all
                .mapNotNull { (key, value) ->
                    val songId = key.toLongOrNull()
                    val bpm = value as? Int

                    if (songId != null && bpm != null) {
                        songId to bpm
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }
    var bpmBySongId by bpmBySongIdState

    val averageVolumeBySongIdState = remember {
        mutableStateOf(
            context.getSharedPreferences("volume_data", 0)
                .all
                .mapNotNull { (key, value) ->
                    val songId = key
                        .removeSuffix("_average")
                        .takeIf { key.endsWith("_average") }
                        ?.toLongOrNull()

                    val volume = value as? Float

                    if (songId != null && volume != null) {
                        songId to volume
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }
    var averageVolumeBySongId by averageVolumeBySongIdState

    val brightnessBySongIdState = remember {
        mutableStateOf(
            context.getSharedPreferences("brightness_data", 0)
                .all
                .mapNotNull { (key, value) ->
                    val songId = key.toLongOrNull()
                    val brightness = value as? Float

                    if (songId != null && brightness != null) {
                        songId to brightness
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }
    var brightnessBySongId by brightnessBySongIdState

    // 保存済みのキー分析結果を読み込む
    val keyBySongIdState = remember {
        mutableStateOf(
            context.getSharedPreferences("key_data", 0)
                .all
                .mapNotNull { (key, value) ->
                    val songId = key.toLongOrNull()
                    val keyName = value as? String

                    if (
                        songId != null &&
                        !keyName.isNullOrBlank()
                    ) {
                        songId to keyName
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }

    var keyBySongId by keyBySongIdState

    // 手動編集したキー分析結果を別途読み込む
    val manualKeyOverridesState = remember {
        mutableStateOf(
            context.getSharedPreferences(
                "manual_key_overrides", 0
            ).all.mapNotNull { (key, value) ->
                val songId = key.toLongOrNull()
                val keyName = value as? String

                if (songId != null && !keyName.isNullOrBlank()) {
                    songId to keyName
                } else {
                    null
                }
            }.toMap()
        )
    }

    // 手動編集したキー分析結果を更新・参照する変数
    var manualKeyOverrides by manualKeyOverridesState

    // 手動編集値を優先し、なければ自動分析値を使う
    val effectiveKeyBySongId = keyBySongId + manualKeyOverrides

    // キー分析が実行中かどうか
    var isKeyAnalyzing by remember {
        mutableStateOf(false)
    }

// キー分析の進捗メッセージ
    var keyAnalysisStatus by remember {
        mutableStateOf("")
    }

    val volumeVariationBySongIdState = remember {
        mutableStateOf(
            context.getSharedPreferences("volume_data", 0)
                .all
                .mapNotNull { (key, value) ->
                    val songId = key
                        .removeSuffix("_variation")
                        .takeIf { key.endsWith("_variation") }
                        ?.toLongOrNull()

                    val volume = value as? Float

                    if (songId != null && volume != null) {
                        songId to volume
                    } else {
                        null
                    }
                }
                .toMap()
        )
    }
    var volumeVariationBySongId by volumeVariationBySongIdState

    // 手動で設定した分析結果の分類ラベルを読み込む
    val manualAnalysisOverrides = remember {
        context.getSharedPreferences(
            "manual_analysis_overrides", 0
        ).all
    }

    var favoriteSongIds by remember {
        mutableStateOf(
            context.getSharedPreferences("favorite_data", 0)
                .all.keys.mapNotNull { it.toLongOrNull() }
                .toSet()
        )
    }

    // 曲タブに表示しないアーティスト
    var hiddenArtists by remember {
        mutableStateOf(
            context.getSharedPreferences("library_visibility_data", 0)
                .getStringSet("hidden_artists", emptySet())
                ?.toSet() ?: emptySet()
        )
    }

// 曲タブに表示しないアルバム（albumId）
    var hiddenAlbumIds by remember {
        mutableStateOf(
            context.getSharedPreferences("library_visibility_data", 0)
                .getStringSet("hidden_album_ids", emptySet())
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet() ?: emptySet()
        )
    }

// 曲タブに表示しないフォルダ
    var hiddenFolderPaths by remember {
        mutableStateOf(
            context.getSharedPreferences("library_visibility_data", 0)
                .getStringSet("hidden_folder_paths", emptySet())
                ?.toSet() ?: emptySet()
        )
    }

// 曲タブに表示しない個別の曲（MediaStore ID）
    var hiddenSongIds by remember {
        mutableStateOf(
            context.getSharedPreferences("library_visibility_data", 0)
                .getStringSet("hidden_song_ids", emptySet())
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet() ?: emptySet()
        )
    }

    // アーティストなどが非表示でも、個別に表示する曲
    var visibleSongIds by remember {
        mutableStateOf(
            context.getSharedPreferences("library_visibility_data", 0)
                .getStringSet("visible_song_ids", emptySet())
                ?.mapNotNull { it.toLongOrNull() }
                ?.toSet() ?: emptySet()
        )
    }

    // 非表示設定を保存する
    fun saveLibraryVisibilitySettings() {
        context.getSharedPreferences("library_visibility_data", 0)
            .edit()
            .putStringSet("hidden_artists", hiddenArtists.toSet())
            .putStringSet(
                "hidden_album_ids",
                hiddenAlbumIds.map { it.toString() }.toSet()
            )
            .putStringSet("hidden_folder_paths", hiddenFolderPaths.toSet())
            .putStringSet(
                "hidden_song_ids",
                hiddenSongIds.map { it.toString() }.toSet()
            )
            .putStringSet(
                "visible_song_ids",
                visibleSongIds.map { it.toString() }.toSet()
            )
            .apply()
    }

    // 音楽ライブラリの選択中タブ
    var selectedLibraryTab by remember {
        mutableStateOf("曲")
    }

    // サイドパネルの開閉状態
    val isLeftPanelOpenState = remember {
        mutableStateOf(false)
    }
    var isLeftPanelOpen by isLeftPanelOpenState

    var isRightPanelOpen by remember {
        mutableStateOf(false)
    }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val density = androidx.compose.ui.platform.LocalDensity.current

    val screenWidthPx = with(density) {
        configuration.screenWidthDp.dp.toPx()
    }

    val leftPanelProgressState = remember {
        mutableStateOf(0f)
    }
    var leftPanelProgress by leftPanelProgressState

    // サイドパネルを開く・閉じる
    fun openLeftPanel() {
        leftPanelProgress = 1f
        isLeftPanelOpen = true
        isRightPanelOpen = false
    }

    fun closeLeftPanel() {
        leftPanelProgress = 0f
        isLeftPanelOpen = false
    }

    fun openRightPanel() {
        leftPanelProgress = 0f
        isRightPanelOpen = true
        isLeftPanelOpen = false
    }

    fun closeRightPanel() {
        isRightPanelOpen = false
    }

    // 選択中のアーティスト
    var selectedArtist by remember {
        mutableStateOf<String?>(null)
    }

    // 選択中のアルバムID
    var selectedAlbumId by remember {
        mutableStateOf<Long?>(null)
    }

    // 選択中のフォルダパス
    var selectedFolderPath by remember {
        mutableStateOf<String?>(null)
    }

    // 音楽ライブラリのタブの並び順を保存する場所
    val libraryTabPreferences = remember {
        context.getSharedPreferences(
            "library_tab_settings",
            Context.MODE_PRIVATE
        )
    }

    // タブの初期順序
    val defaultLibraryTabs = listOf(
        "曲",
        "アーティスト",
        "アルバム",
        "お気に入り",
        "プレイリスト",
        "フォルダ"
    )

    // 保存済みの順序を読み込み、タブ一覧として使用する
    val libraryTabs = remember {
        mutableStateListOf<String>().apply {
            val savedTabs = libraryTabPreferences
                .getString("order", null)
                ?.split("|")

            if (
                savedTabs != null &&
                savedTabs.size == defaultLibraryTabs.size &&
                savedTabs.toSet() == defaultLibraryTabs.toSet()
            ) {
                addAll(savedTabs)
            } else {
                addAll(defaultLibraryTabs)
            }
        }
    }

// 設定画面で並べ替え中のタブ
    var draggedLibraryTab by remember {
        mutableStateOf<String?>(null)
    }

    // ドラッグ中の指の画面上のY座標
    var libraryTabDragPointerY by remember {
        mutableStateOf(0f)
    }

    // ドラッグを開始したときの指のY座標
    var libraryTabDragStartPointerY by remember {
        mutableStateOf(0f)
    }

    // 各タブ行の画面上の位置
    val libraryTabRowTops = remember {
        mutableStateMapOf<String, Float>()
    }

    val libraryTabRowCenters = remember {
        mutableStateMapOf<String, Float>()
    }

    // 並べ替えた順番を保存する
    val saveLibraryTabOrder: () -> Unit = {
        libraryTabPreferences.edit()
            .putString("order", libraryTabs.joinToString("|"))
            .apply()
    }

// おすすめ目的
    var recommendationPurpose by remember {
        mutableStateOf("指定なし")
    }

// 好み再発見で抽出した条件の表示を保持する
    var discoveryConditionText by remember {
        mutableStateOf<String?>(null)
    }

    // おすすめ目的メニューの開閉状態
    var recommendationPurposeMenuExpanded by remember {
        mutableStateOf(false)
    }

    var naturalLanguageRequest by remember {
        mutableStateOf("")
    }

    // 音声入力の状態表示
    var voiceInputStatus by remember {
        mutableStateOf("")
    }

// 音声認識の結果を受け取る
    val speechRecognizerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == Activity.RESULT_OK) {
                val recognizedText = result.data
                    ?.getStringArrayListExtra(
                        RecognizerIntent.EXTRA_RESULTS
                    )
                    ?.firstOrNull()

                if (!recognizedText.isNullOrBlank()) {
                    naturalLanguageRequest = recognizedText
                    voiceInputStatus = "音声を文字に変換しました"
                } else {
                    voiceInputStatus = "音声を認識できませんでした"
                }
            } else {
                voiceInputStatus = "音声入力はキャンセルされました"
            }
        }




    var recommendedMinBpmText by remember {
        mutableStateOf("120")
    }

    var recommendedMaxBpmText by remember {
        mutableStateOf("140")
    }

    var recommendedSlowMaxBpmText by remember {
        mutableStateOf("120")
    }

    var recommendedMediumMinBpmText by remember {
        mutableStateOf("100")
    }

    var showRecommendationSettings by remember {
        mutableStateOf(false)
    }

    // おすすめ曲数の設定を保存する場所
    val recommendationCountPreferences = remember {
        context.getSharedPreferences("recommendation_count_data", 0)
    }

// 保存済みのおすすめ曲数の設定を読み込む
    var recommendationCountMode by remember {
        mutableStateOf(
            recommendationCountPreferences.getString("mode", "5曲") ?: "5曲"
        )
    }

// 保存済みの自由入力されたおすすめ曲数を読み込む
    var recommendationCountText by remember {
        mutableStateOf(
            recommendationCountPreferences.getString("text", "5") ?: "5"
        )
    }

    // おすすめ曲数の設定が変更されたら自動保存する
    LaunchedEffect(
        recommendationCountMode,
        recommendationCountText
    ) {
        recommendationCountPreferences.edit()
            .putString("mode", recommendationCountMode)
            .putString("text", recommendationCountText)
            .apply()
    }


    // 選択されたおすすめ曲数を数値に変換する
    val recommendationCount = when (recommendationCountMode) {
        "3曲" -> 3
        "5曲" -> 5
        "10曲" -> 10
        "20曲" -> 20
        "全曲" -> Int.MAX_VALUE
        "自由入力" -> {
            recommendationCountText.toIntOrNull()
                ?.coerceAtLeast(1)
                ?: 5
        }
        else -> 5
    }

    var showFavoritesOnly by remember { mutableStateOf(false) }

    // AIと手動操作で共通して使用する4項目の絞り込み条件
    var bpmCondition by remember {
        mutableStateOf("指定なし")
    }

    var volumeVariationCondition by remember {
        mutableStateOf("指定なし")
    }

    var brightnessCondition by remember {
        mutableStateOf("指定なし")
    }

    var averageVolumeCondition by remember {
        mutableStateOf("指定なし")
    }

    // 絞り込みプリセットメニューの開閉状態
    var moodPresetMenuExpanded by remember {
        mutableStateOf(false)
    }

    // 4項目の設定メニューの開閉状態
    var bpmConditionMenuExpanded by remember {
        mutableStateOf(false)
    }

    var volumeVariationConditionMenuExpanded by remember {
        mutableStateOf(false)
    }

    var brightnessConditionMenuExpanded by remember {
        mutableStateOf(false)
    }

    var averageVolumeConditionMenuExpanded by remember {
        mutableStateOf(false)
    }

    var bpmSort by remember { mutableStateOf("登録順") }

    var playbackQueue by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    // 再生キューのドラッグ並べ替え用
    var draggingSongId by remember {
        mutableStateOf<Long?>(null)
    }

    // ドラッグ中の曲の中心位置（ルート座標）
    var draggingCenterY by remember {
        mutableStateOf(0f)
    }

    // 各曲の表示位置
// 位置情報の更新だけでは Compose の再構成を発生させない
    val queueItemBounds = remember {
        mutableMapOf<Long, Rect>()
    }

    // 再生キュー一覧のスクロール状態
    val queueListState = rememberLazyListState()

    // メインの曲一覧のスクロール状態
    val songListState = rememberLazyListState()

    // プレイリスト一覧のスクロール状態
    val playlistListState = rememberLazyListState()

    // プレイリスト内の曲一覧のスクロール状態
    val playlistSongListState = rememberLazyListState()

    // お気に入り一覧のスクロール状態
    val favoriteListState = rememberLazyListState()

    // フォルダ一覧のスクロール状態
    val folderListState = rememberLazyListState()

    // フォルダ内の曲一覧のスクロール状態
    val folderSongListState = rememberLazyListState()

    // アーティスト一覧のスクロール状態
    val artistListState = rememberLazyListState()

    val songListCoroutineScope = rememberCoroutineScope()

    // 曲一覧のスクロールバーの色
    val songScrollbarColor = MaterialTheme.colorScheme.primary

    // 再生キュー一覧の表示領域
    var queueViewportBounds by remember {
        mutableStateOf<Rect?>(null)
    }

    // ドラッグ中の曲を重ねて表示する領域
    var queueOverlayBounds by remember {
        mutableStateOf<Rect?>(null)
    }

    val latestPlaybackQueue by rememberUpdatedState(playbackQueue)



// 再生キューを端末内に保存するための設定
    val playbackQueuePreferences = remember {
        context.getSharedPreferences("playback_queue_data", 0)
    }

// 音楽一覧の読み込みが完了したかどうか
    var songsLoaded by remember {
        mutableStateOf(false)
    }

// 保存済みの再生キューを復元し終えたかどうか
    var queueRestorationComplete by remember {
        mutableStateOf(false)
    }



    fun createQueueMediaItem(song: Song): MediaItem {

        // カスタムジャケット画像を取得
        val customCoverUri = context
            .getSharedPreferences("custom_cover_data", 0)
            .getString(song.id.toString(), null)
            ?.takeIf { it.isNotBlank() }
            ?.let { Uri.parse(it) }

        // Android 10以降では従来のアルバム画像URIを使用する
        // Android 9以下では、問題のある旧式URIを使用しない
        val artworkUri = customCoverUri
            ?: if (
                android.os.Build.VERSION.SDK_INT >=
                android.os.Build.VERSION_CODES.Q &&
                song.albumId >= 0L
            ) {
                Uri.parse(
                    "content://media/external/audio/albumart/${song.albumId}"
                )
            } else {
                null
            }

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkUri(artworkUri)
                    .setExtras(
                        android.os.Bundle().apply {
                            putLong("melovia_album_id", song.albumId)
                        }
                    )
                    .build()
            )
            .build()
    }

    // アプリ側の再生キューとMedia3側の再生キューを同期する
    fun syncPlayerQueue(targetQueue: List<Song>) {

        val targetIds = targetQueue.map {
            it.id.toString()
        }.toSet()

        // 目的のキューに存在しない曲をMedia3側から削除する
        for (index in player.mediaItemCount - 1 downTo 0) {
            val mediaId = player.getMediaItemAt(index).mediaId

            if (mediaId !in targetIds) {
                player.removeMediaItem(index)
            }
        }

        // Media3側の曲を追加、またはメタデータを更新する
        for (index in targetQueue.indices) {

            val song = targetQueue[index]
            val mediaId = song.id.toString()

            // 最新のジャケット情報を含むMediaItemを作成
            val newMediaItem = createQueueMediaItem(song)

            val existingIndex = (0 until player.mediaItemCount)
                .firstOrNull {
                    player.getMediaItemAt(it).mediaId == mediaId
                }

            if (existingIndex == null) {

                // Media3側に存在しない曲を追加
                player.addMediaItem(
                    index.coerceAtMost(player.mediaItemCount),
                    newMediaItem
                )

            } else {

                // 既存の曲のメタデータを確認
                val existingMediaItem =
                    player.getMediaItemAt(existingIndex)

                val existingMetadata =
                    existingMediaItem.mediaMetadata

                val newMetadata =
                    newMediaItem.mediaMetadata

                val needsUpdate =
                    existingMediaItem.localConfiguration?.uri != song.uri ||
                            existingMetadata.title != newMetadata.title ||
                            existingMetadata.artist != newMetadata.artist ||
                            existingMetadata.artworkUri != newMetadata.artworkUri

                // ジャケット情報などが古い場合は更新する
                if (needsUpdate) {
                    player.replaceMediaItem(
                        existingIndex,
                        newMediaItem
                    )
                }
            }
        }

        // アプリ側と同じ曲順になるように並べ替える
        for (targetIndex in targetQueue.indices) {

            val targetId =
                targetQueue[targetIndex].id.toString()

            val currentIndex = (0 until player.mediaItemCount)
                .firstOrNull {
                    player.getMediaItemAt(it).mediaId == targetId
                }

            if (currentIndex != null && currentIndex != targetIndex) {
                player.moveMediaItem(
                    currentIndex,
                    targetIndex
                )
            }
        }
    }

    // ドラッグ中の曲を、指の位置に応じた順番へ移動する
    // ドラッグ中の曲を、指の位置に応じた順番へ移動する
    fun reorderDraggedSongAtPosition() {
        val draggedId = draggingSongId ?: return
        val queue = latestPlaybackQueue

        val fromIndex = queue.indexOfFirst {
            it.id == draggedId
        }

        if (fromIndex < 0 || queue.isEmpty()) return

        val visibleItems = queueListState.layoutInfo.visibleItemsInfo

        val firstVisibleIndex =
            visibleItems.minOfOrNull { it.index } ?: 0

        // 画面より上にある曲の数
        val hiddenBeforeCount = (
                firstVisibleIndex -
                        if (fromIndex < firstVisibleIndex) 1 else 0
                ).coerceAtLeast(0)

        // 指より上にある、画面内の曲の数
        val visibleAboveCount = visibleItems.count { item ->
            val otherSong = queue.getOrNull(item.index)

            otherSong != null &&
                    otherSong.id != draggedId &&
                    queueItemBounds[otherSong.id]
                        ?.center
                        ?.y
                        ?.let { it < draggingCenterY } == true
        }

        val targetIndex = (
                hiddenBeforeCount + visibleAboveCount
                ).coerceIn(0, queue.lastIndex)

        if (fromIndex == targetIndex) return

        val newQueue = queue.toMutableList()
        val draggedSong = newQueue.removeAt(fromIndex)
        newQueue.add(targetIndex, draggedSong)

// アプリ側の再生キューの順番だけを更新する
        playbackQueue = newQueue
    }

    // ドラッグ中、リストの上下端で自動スクロールする
    LaunchedEffect(draggingSongId) {
        while (draggingSongId != null) {
            val viewport = queueViewportBounds

            if (viewport != null) {
                val edgeSize = 72f

                val scrollAmount = when {
                    draggingCenterY < viewport.top + edgeSize -> -12f
                    draggingCenterY > viewport.bottom - edgeSize -> 12f
                    else -> 0f
                }

                if (scrollAmount != 0f) {
                    queueListState.scrollBy(scrollAmount)
                    //reorderDraggedSongAtPosition()
                }
            }

            delay(16)
        }
    }

    // 再生モード
    var playbackMode by remember {
        mutableStateOf("通常再生")
    }

    // 再生キューの表示・非表示
    var showPlaybackQueue by remember {
        mutableStateOf(false)
    }

    // 現在表示しているページ
// library：音楽ライブラリ
// queue：再生キュー
// search：検索
    var currentMainPage by remember {
        mutableStateOf("library")
    }

    // 検索欄の表示・非表示
    var showSongSearch by remember {
        mutableStateOf(false)
    }

// 曲名・アーティスト名の検索文字列
    var songSearchQuery by remember {
        mutableStateOf("")
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }


    // BPM範囲の入力値
    var minBpmText by remember {
        mutableStateOf("100")
    }

    var maxBpmText by remember {
        mutableStateOf("130")
    }

    // 音量変化の範囲入力値
    var minVolumeVariationText by remember {
        mutableStateOf("0.000")
    }

    var maxVolumeVariationText by remember {
        mutableStateOf("0.200")
    }

    // 音の明るさの範囲入力値
    var minBrightnessText by remember {
        mutableStateOf("2000")
    }

    var maxBrightnessText by remember {
        mutableStateOf("3500")
    }

    // 平均音量の範囲入力値
    var minAverageVolumeText by remember {
        mutableStateOf("0.000")
    }

    var maxAverageVolumeText by remember {
        mutableStateOf("1.000")
    }

    // ボタンから非同期処理を実行するための準備
    val coroutineScope = rememberCoroutineScope()

    val modelFileStatusState = remember {
        mutableStateOf("AIモデルファイルは未選択です")
    }
    var modelFileStatus by modelFileStatusState

    var localAiResponse by remember {
        mutableStateOf("")
    }

    var bpmConditionResponse by remember { mutableStateOf("") }

    var volumeVariationConditionResponse by remember { mutableStateOf("") }

    var brightnessConditionResponse by remember {
        mutableStateOf("")
    }

    var averageVolumeConditionResponse by remember { mutableStateOf("") }

    var bpmCandidateResponse by remember { mutableStateOf("") }

    var aiCandidateSongs by remember {
        mutableStateOf<List<Song>?>(null)
    }

    var extractedAiConditions by remember {
        mutableStateOf(AiSelectionConditions())
    }

    var aiSongSelectionResponse by remember {
        mutableStateOf("")
    }

    var showFullPlayer by remember { mutableStateOf(false) }

    // ジャケット写真の再読み込みを管理する
    var coverArtRefreshKey by remember {
        mutableStateOf(0)
    }

    // 楽曲情報編集画面の表示状態
    var showSongInfoEditor by remember {
        mutableStateOf(false)
    }

    // 編集対象の曲IDを保持する
    var editingSongId by remember {
        mutableStateOf<Long?>(null)
    }

    // 編集中に選択したジャケット写真
    var editCoverUri by remember {
        mutableStateOf<Uri?>(null)
    }

    // ジャケット写真を削除するかどうか
    var editCoverRemoved by remember {
        mutableStateOf(false)
    }

// 編集中の曲名
    var editSongTitle by remember {
        mutableStateOf("")
    }

// 編集中のアーティスト名
    var editSongArtist by remember {
        mutableStateOf("")
    }

// 編集中のBPM
    var editBpmText by remember {
        mutableStateOf("")
    }

// 編集中の明るさ
    var editBrightnessHzText by remember {
        mutableStateOf("")
    }

// 編集中の平均音量
    var editAverageVolumeText by remember {
        mutableStateOf("")
    }

// 編集中の音量変化
    var editVolumeVariationText by remember {
        mutableStateOf("")
    }

    // 編集中のキー分析結果
    var editSongKey by remember {
        mutableStateOf("")
    }

// キー選択ボックスの開閉状態
    var editSongKeyMenuExpanded by remember {
        mutableStateOf(false)
    }

    var showSettingsScreen by remember {
        mutableStateOf(false)
    }

    // キー相性を考慮したシャッフルの設定を保存する場所
    val shuffleKeyPreferences = remember {
        context.getSharedPreferences(
            "shuffle_key_settings",
            Context.MODE_PRIVATE
        )
    }

    // キー相性を考慮するかどうか（初期値：OFF）
    var considerKeyCompatibilityForShuffle by remember {
        mutableStateOf(
            shuffleKeyPreferences.getBoolean(
                "considerKeyCompatibilityForShuffle",
                false
            )
        )
    }

    // カラーテーマの選択メニュー
    var colorThemeMenuExpanded by remember {
        mutableStateOf(false)
    }

    // ビジュアライザーの設定
    val visualizerPreferences = remember {
        context.getSharedPreferences(
            "visualizer_settings",
            Context.MODE_PRIVATE
        )
    }

// ビジュアライザーの表示設定（初期値：OFF）
    var showVisualizer by remember {
        mutableStateOf(
            visualizerPreferences.getBoolean(
                "showVisualizer",
                false
            )
        )
    }

    // ビジュアライザーの表示スタイル
// 初期値は現在のライン波形
    var visualizerStyle by remember {
        mutableStateOf(
            visualizerPreferences.getString(
                "visualizerStyle",
                "ライン波形"
            ) ?: "ライン波形"
        )
    }

    // ビジュアライザー用の音声取得権限
    var audioCapturePermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // ビジュアライザー専用の権限リクエスト
    val visualizerPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            audioCapturePermissionGranted = granted

            if (!granted) {
                // 許可されなかった場合は表示設定をOFFに戻す
                showVisualizer = false

                visualizerPreferences.edit()
                    .putBoolean("showVisualizer", false)
                    .apply()

                status =
                    "音声取得が許可されていないため、ビジュアライザーを使用できません"
            }
        }

    // ビジュアライザーに表示する波形データ
    var visualizerWaveform by remember {
        mutableStateOf<List<Float>>(emptyList())
    }

    // スペクトラム表示用の周波数データ
    var visualizerFft by remember {
        mutableStateOf<List<Float>>(emptyList())
    }

    // FFTデータのサンプリングレート（Hz）
    var visualizerSamplingRateHz by remember {
        mutableStateOf(44100f)
    }

    // ミニプレイヤーに表示する再生状態
    var isPlayerPlaying by remember {
        mutableStateOf(player.isPlaying)
    }

    // 再生状態を監視し、画面と波形に反映する
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // ミニプレイヤーの表示を即時更新
                isPlayerPlaying = isPlaying

                // 一時停止時は波形を消去
                if (!isPlaying) {
                    visualizerWaveform = emptyList()
                }
            }
        }

        // 登録直後にも現在の状態を反映
        isPlayerPlaying = player.isPlaying

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    // ビジュアライザーの原因調査用表示
    var visualizerDebugInfo by remember {
        mutableStateOf("音声セッションIDを確認中")
    }

    // ビジュアライザーがONの間だけ波形を取得する
    LaunchedEffect(
        showVisualizer,
        audioCapturePermissionGranted
    ) {
        if (!showVisualizer || !audioCapturePermissionGranted) {
            visualizerWaveform = emptyList()
            visualizerFft = emptyList()
            return@LaunchedEffect
        }

        var activeVisualizer: Visualizer? = null
        var attachedSessionId = 0

        val mainHandler = Handler(Looper.getMainLooper())

        try {
            while (true) {
                // 再生サービスが保存した音声セッションIDを確認
                val sessionId = visualizerPreferences
                    .getInt("audioSessionId", 0)
                visualizerDebugInfo = "音声セッションID: $sessionId"

                // セッションIDが変わった場合のみ接続し直す
                if (sessionId != attachedSessionId) {
                    activeVisualizer?.release()
                    activeVisualizer = null
                    attachedSessionId = sessionId
                    visualizerWaveform = emptyList()
                    visualizerFft = emptyList()

                    if (sessionId > 0) {
                        try {
                            val newVisualizer = Visualizer(sessionId)

                            try {
                                newVisualizer.captureSize =
                                    Visualizer.getCaptureSizeRange()[1]

                                newVisualizer.setDataCaptureListener(
                                    object : Visualizer.OnDataCaptureListener {

                                        override fun onWaveFormDataCapture(
                                            visualizer: Visualizer?,
                                            waveform: ByteArray?,
                                            samplingRate: Int
                                        ) {
                                            if (waveform == null) {
                                                return
                                            }

                                            // 波形データを -1.0～1.0 に変換
                                            val values = waveform.map {
                                                ((it.toInt() and 0xFF) - 128) / 128f
                                            }

                                            // Composeの状態はメインスレッドで更新
                                            mainHandler.post {
                                                // 再生中のデータだけを表示する
                                                if (player.isPlaying) {
                                                    visualizerWaveform = values

                                                    visualizerDebugInfo =
                                                        "波形取得成功 / データ数: ${values.size}"
                                                } else {
                                                    // 一時停止・停止中は古い波形を表示しない
                                                    visualizerWaveform = emptyList()
                                                    visualizerFft = emptyList()
                                                }
                                            }
                                        }

                                        override fun onFftDataCapture(
                                            visualizer: Visualizer?,
                                            fft: ByteArray?,
                                            samplingRate: Int
                                        ) {
                                            if (fft == null || fft.size < 4) {
                                                return
                                            }

                                            // FFTデータから各周波数成分の強さを計算する
                                            val values = mutableListOf<Float>()

                                            // 最初の2バイトは特殊な成分なので飛ばし、
                                            // 以降の実数部・虚数部から強さを計算する
                                            var i = 2

                                            while (i + 1 < fft.size) {
                                                val real = fft[i].toInt()
                                                val imaginary = fft[i + 1].toInt()

                                                val magnitude = kotlin.math.sqrt(
                                                    (
                                                            real * real +
                                                                    imaginary * imaginary
                                                            ).toFloat()
                                                ) / 128f

                                                values.add(magnitude)

                                                i += 2
                                            }

                                            // Composeの状態はメインスレッドで更新する
                                            mainHandler.post {
                                                visualizerFft = values

                                                // Androidから渡されるサンプリングレートはmHz単位
                                                visualizerSamplingRateHz =
                                                    samplingRate / 1000f
                                            }
                                        }
                                    },
                                    Visualizer.getMaxCaptureRate() / 2,
                                    true,
                                    true
                                )

                                newVisualizer.enabled = true
                                activeVisualizer = newVisualizer

                                visualizerDebugInfo =
                                    "Visualizer有効化成功 / セッションID: $sessionId"

                            } catch (e: Exception) {
                                newVisualizer.release()
                                throw e
                            }
                        } catch (e: Exception) {
                            visualizerDebugInfo =
                                "取得エラー: ${e.javaClass.simpleName} / ${e.message}"

                            visualizerWaveform = emptyList()
                        }
                    }
                }

                // セッションIDの変化を定期的に確認
                delay(500)
            }
        } finally {
            // OFFにした場合や画面を離れた場合に解放する
            activeVisualizer?.release()
            activeVisualizer = null
            visualizerWaveform = emptyList()
        }
    }

    // 楽曲一覧の表示設定を保存する場所
    val songDisplayPreferences = remember {
        context.getSharedPreferences(
            "song_display_settings",
            Context.MODE_PRIVATE
        )
    }

// BPMの表示設定（初期値：OFF）
    var showSongBpm by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongBpm", false)
        )
    }

// 平均音量の表示設定（初期値：OFF）
    var showSongAverageVolume by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongAverageVolume", false)
        )
    }

// 音量変化の表示設定（初期値：OFF）
    var showSongVolumeVariation by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongVolumeVariation", false)
        )
    }

// 音の明るさの表示設定（初期値：OFF）
    var showSongBrightness by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongBrightness", false)
        )
    }

    // キーの表示設定（初期値：OFF）
    var showSongKey by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongKey", false)
        )
    }

// 雰囲気の表示設定（初期値：ON）
    var showSongMood by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongMood", true)
        )
    }

// 再生回数の表示設定（初期値：OFF）
    var showSongPlayCount by remember {
        mutableStateOf(
            songDisplayPreferences.getBoolean("showSongPlayCount", false)
        )
    }

    // 詳細な再生画面内のキュー表示状態
    var showQueuePanel by remember {
        mutableStateOf(false)
    }

    // 各曲の表示位置
    val detailQueueItemBounds = remember {
        mutableMapOf<Long, Rect>()
    }

// 詳細画面の再生キューのスクロール状態
    val detailQueueListState = rememberLazyListState()

// 再生キューの表示領域
    var detailQueueViewportBounds by remember {
        mutableStateOf<Rect?>(null)
    }

// ドラッグ中の曲を重ねて表示する領域
    var detailQueueOverlayBounds by remember {
        mutableStateOf<Rect?>(null)
    }

// ドラッグ処理から最新の再生キューを参照する
    val latestDetailPlaybackQueue by rememberUpdatedState(playbackQueue)

    // 詳細画面の再生キュー専用：ドラッグ中の曲ID
    var detailQueueDraggingSongId by remember {
        mutableStateOf<Long?>(null)
    }

// 詳細画面の再生キュー専用：ドラッグ中の指の位置
    var detailQueueDraggingCenterY by remember {
        mutableStateOf(0f)
    }

    // 詳細画面の再生キュー：ドラッグ終了時に並べ替える
    fun reorderDetailDraggedSongAtPosition() {
        val draggedId = detailQueueDraggingSongId ?: return
        val queue = latestDetailPlaybackQueue

        val fromIndex = queue.indexOfFirst {
            it.id == draggedId
        }

        if (fromIndex < 0 || queue.isEmpty()) return

        val visibleItems =
            detailQueueListState.layoutInfo.visibleItemsInfo

        val firstVisibleIndex =
            visibleItems.minOfOrNull { it.index } ?: 0

// 画面より上にある曲の数
        val hiddenBeforeCount = (
                firstVisibleIndex -
                        if (fromIndex < firstVisibleIndex) 1 else 0
                ).coerceAtLeast(0)

// ドラッグした曲以外で、指より上にある曲の数
        val visibleAboveCount = visibleItems.count { item ->
            val otherSong = queue.getOrNull(item.index)

            otherSong != null &&
                    otherSong.id != draggedId &&
                    detailQueueItemBounds[otherSong.id]
                        ?.center
                        ?.y
                        ?.let { it < detailQueueDraggingCenterY } == true
        }

// 移動先を決定
        val targetIndex = (
                hiddenBeforeCount + visibleAboveCount
                ).coerceIn(0, queue.lastIndex)

        if (fromIndex == targetIndex) return

        val newQueue = queue.toMutableList()
        val draggedSong = newQueue.removeAt(fromIndex)
        newQueue.add(targetIndex, draggedSong)

        // アプリ側のキューの順番だけを更新する
        // ドラッグ中・並べ替え時にMedia3のキュー全体は同期しない
        playbackQueue = newQueue
    }

// 詳細画面の再生キュー：ドラッグ中の自動スクロール
    LaunchedEffect(detailQueueDraggingSongId) {
        while (detailQueueDraggingSongId != null) {
            val viewport = detailQueueViewportBounds

            if (viewport != null) {
                val edgeSize = 72f

                val scrollAmount = when {
                    detailQueueDraggingCenterY <
                            viewport.top + edgeSize -> -12f

                    detailQueueDraggingCenterY >
                            viewport.bottom - edgeSize -> 12f

                    else -> 0f
                }

                if (scrollAmount != 0f) {
                    detailQueueListState.scrollBy(scrollAmount)
                }
            }

            delay(16)
        }
    }

    val modelFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                modelFileStatus = "モデルをコピーしています..."

                try {
                    val file =
                        LocalAiModelManager.copyModelToInternalStorage(
                            context = context,
                            sourceUri = uri
                        )

                    modelFileStatus =
                        "モデルのコピー完了：${file.length() / 1024 / 1024} MB"
                } catch (e: Exception) {
                    modelFileStatus =
                        "モデルのコピーに失敗しました：${e.message ?: "原因不明"}"
                }
            }
        }
    }

    // ジャケット写真を選択する
    val coverImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            editCoverRemoved = false
            // 選択した画像へのアクセス権を保持する
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            // 選択した画像のURIを一時的に保持する
            editCoverUri = uri
        }
    }

    // 現在の再生位置（ミリ秒）
    var currentPosition by remember {
        mutableLongStateOf(0L)
    }

    var showPlaybackControls by remember {
        mutableStateOf(false)
    }

    // 分析機能の表示・非表示
    val showAnalysisControlsState = remember {
        mutableStateOf(false)
    }
    var showAnalysisControls by showAnalysisControlsState

    var showFilterSettings by remember {
        mutableStateOf(false)
    }

    val showAiModelSettingsState = remember {
        mutableStateOf(false)
    }
    var showAiModelSettings by showAiModelSettingsState


// 曲全体の長さ（ミリ秒）
    var duration by remember {
        mutableLongStateOf(0L)
    }

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= 33)
                    Manifest.permission.READ_MEDIA_AUDIO
                else
                    Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var aiSelectedSongs by remember {
        mutableStateOf<List<Song>>(emptyList())
    }

    var aiSongSelectionLog by remember {
        mutableStateOf("")
    }


    val permission = if (Build.VERSION.SDK_INT >= 33) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            permissionGranted = granted

            if (!granted) {
                status = "音楽ファイルへのアクセスが必要です"
            }
        }

    // 音楽ファイルを読み込む
    LaunchedEffect(permissionGranted) {
        if (!permissionGranted) return@LaunchedEffect

        status = "音楽を検索しています"

        val result = withContext(Dispatchers.IO) {
            val list = mutableListOf<Song>()
            val collection =
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DATA
            )

            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->

                val idCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media._ID
                )
                val titleCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.TITLE
                )
                val artistCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ARTIST
                )

                val albumIdCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM_ID
                )

                val albumCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.ALBUM
                )

                val dataCol = cursor.getColumnIndexOrThrow(
                    MediaStore.Audio.Media.DATA
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)

                    val songInfoPreferences = context.getSharedPreferences(
                        "song_info_overrides",
                        0
                    )

                    val originalTitle = cursor.getString(titleCol)
                        ?: "不明な曲"

                    val originalArtist = cursor.getString(artistCol)
                        ?: "不明なアーティスト"

                    val savedTitle = songInfoPreferences.getString(
                        "${id}_title",
                        null
                    )

                    val savedArtist = songInfoPreferences.getString(
                        "${id}_artist",
                        null
                    )

                    list.add(
                        Song(
                            id = id,
                            title = savedTitle
                                ?.takeIf { it.isNotBlank() }
                                ?: originalTitle,
                            artist = savedArtist
                                ?.takeIf { it.isNotBlank() }
                                ?: originalArtist,
                            uri = ContentUris.withAppendedId(
                                collection, id
                            ),
                            albumId = cursor.getLong(albumIdCol),
                            album = cursor.getString(albumCol)
                                ?.takeIf { it.isNotBlank() }
                                ?: "不明なアルバム",
                            folderPath = cursor.getString(dataCol)
                                ?.let { java.io.File(it).parent }
                                .orEmpty()
                        )
                    )
                }
            }

            list
        }

        songs = result

// 音楽一覧の読み込みが完了したことを記録する
        songsLoaded = true

        status = if (result.isEmpty()) {
            "音楽が見つかりません"
        } else {
            "${result.size} 曲を読み込みました"
        }
    }

    // 楽曲一覧の読み込み完了後、
// 現在存在しない曲のIDをプレイリストから整理する
    LaunchedEffect(songsLoaded, songs) {
        if (!songsLoaded) {
            return@LaunchedEffect
        }

        // 現在存在する曲だけを各プレイリストに残す
        val cleanedPlaylists = playlists.map { playlist ->
            playlist.copy(
                songIds = playlist.songIds.filter { songId ->
                    songs.any { song -> song.id == songId }
                }
            )
        }

        // 変更があった場合だけ保存する
        if (cleanedPlaylists != playlists) {
            savePlaylists(cleanedPlaylists)
        }
    }

    // 保存済みの再生キューを復元する
    LaunchedEffect(songsLoaded) {
        if (!songsLoaded) return@LaunchedEffect

        val savedIds = playbackQueuePreferences
            .getString("song_ids", "")
            .orEmpty()
            .split(",")
            .mapNotNull { it.toLongOrNull() }

        // 曲IDから曲をすぐに検索できる対応表を作る
        val songsById = songs.associateBy { it.id }

        // 保存されていたIDを、現在の音楽一覧に対応づける
        // 端末から削除された曲など、見つからない曲は除外する
        val restoredQueue = savedIds.mapNotNull { savedId ->
            songsById[savedId]
        }

        playbackQueue = restoredQueue

        // 現在再生中の曲を確認する
        val currentMediaId = player.currentMediaItem
            ?.mediaId
            ?.toLongOrNull()

        // 現在再生中の曲が復元対象のキューに含まれているか確認する
        val currentSongIsInRestoredQueue =
            currentMediaId == null ||
                    restoredQueue.any { it.id == currentMediaId }

        if (
            restoredQueue.isNotEmpty() &&
            currentSongIsInRestoredQueue
        ) {
            if (player.mediaItemCount == 0) {
                // Media3側のキューが空なら、一括登録する
                val mediaItems = restoredQueue.map { song ->
                    createQueueMediaItem(song)
                }

                player.setMediaItems(mediaItems)
            } else {
                // 曲IDが一致していても、ジャケット情報などを最新化する
                syncPlayerQueue(restoredQueue)

            }
        }

        queueRestorationComplete = true
    }

    // 再生キューが変更されたら自動保存する
    // 復元が完了するまでは、空のキューで保存内容を上書きしない
    LaunchedEffect(playbackQueue, queueRestorationComplete) {
        if (!queueRestorationComplete) {
            return@LaunchedEffect
        }

        val savedIds = playbackQueue.joinToString(",") {
            it.id.toString()
        }

        playbackQueuePreferences.edit()
            .putString("song_ids", savedIds)
            .apply()
    }

    // サービス側の再生状態をアプリ画面に反映する
    DisposableEffect(player, songs) {

        val mediaId = player.currentMediaItem
            ?.mediaId
            ?.toLongOrNull()

        val restoredSong = songs.firstOrNull {
            it.id == mediaId
        }

        if (restoredSong != null) {
            currentSong = restoredSong

            status = if (player.isPlaying) {
                "再生中：${restoredSong.title}"
            } else {
                "一時停止中：${restoredSong.title}"
            }
        }

        onDispose {
            // この処理自体でプレイヤーを解放しない
        }
    }

    // 再生位置と曲の長さを定期的に更新する
    LaunchedEffect(player, currentSong) {
        while (true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)

            duration = player.duration
                .takeIf { it >= 0L }
                ?: 0L

            delay(500)
        }
    }





    fun getPlaybackSongs(): List<Song> {
        val filtered = songs.filter { song ->
            if (showFavoritesOnly && song.id !in favoriteSongIds) {
                return@filter false
            }


            val bpm = bpmBySongId[song.id]


            // 共通の4項目の絞り込み条件
            val averageVolume = averageVolumeBySongId[song.id]
            val volumeVariation = volumeVariationBySongId[song.id]
            val brightness = brightnessBySongId[song.id]

            val passesBpmCondition = when (bpmCondition) {
                "速め" ->
                    bpm != null && bpm >= 120

                "普通" ->
                    bpm != null && bpm in 86..119

                "遅め" ->
                    bpm != null && bpm <= 85
                "未分析" ->
                    bpm == null
                "指定範囲" -> {
                    val minBpm = minBpmText.toIntOrNull()
                    val maxBpm = maxBpmText.toIntOrNull()

                    bpm != null &&
                            (minBpm == null || bpm >= minBpm) &&
                            (maxBpm == null || bpm <= maxBpm) &&
                            (minBpm != null || maxBpm != null)
                }
                else -> true
            }

            val passesVolumeVariationCondition =
                when (volumeVariationCondition) {
                    "大きめ" ->
                        volumeVariation != null &&
                                volumeVariation >= 0.075f

                    "中" ->
                        volumeVariation != null &&
                                volumeVariation > 0.060f &&
                                volumeVariation < 0.075f

                    "小さめ" ->
                        volumeVariation != null &&
                                volumeVariation <= 0.060f

                    "未分析" ->
                        volumeVariation == null

                    "指定範囲" -> {
                        val minVolumeVariation =
                            minVolumeVariationText.toFloatOrNull()
                        val maxVolumeVariation =
                            maxVolumeVariationText.toFloatOrNull()

                        volumeVariation != null &&
                                minVolumeVariation != null &&
                                maxVolumeVariation != null &&
                                minVolumeVariation >= 0f &&
                                maxVolumeVariation >= minVolumeVariation &&
                                volumeVariation >= minVolumeVariation &&
                                volumeVariation <= maxVolumeVariation
                    }

                    else -> true
                }

            val passesBrightnessCondition =
                when (brightnessCondition) {
                    "明るめ" ->
                        brightness != null &&
                                brightness >= 3500f

                    "普通" ->
                        brightness != null &&
                                brightness >= 2000f &&
                                brightness < 3500f

                    "暗め" ->
                        brightness != null &&
                                brightness < 2000f
                    "未分析" ->
                        brightness == null

                    "指定範囲" -> {
                        val minBrightness = minBrightnessText.toFloatOrNull()
                        val maxBrightness = maxBrightnessText.toFloatOrNull()

                        brightness != null &&
                                minBrightness != null &&
                                maxBrightness != null &&
                                minBrightness >= 0f &&
                                maxBrightness >= minBrightness &&
                                brightness >= minBrightness &&
                                brightness <= maxBrightness
                    }

                    else -> true
                }

            val passesAverageVolumeCondition =
                when (averageVolumeCondition) {
                    "大きめ" ->
                        averageVolume != null &&
                                averageVolume >= 0.22f

                    "中" ->
                        averageVolume != null &&
                                averageVolume > 0.18f &&
                                averageVolume < 0.22f

                    "小さめ" ->
                        averageVolume != null &&
                                averageVolume <= 0.18f
                    "未分析" ->
                        averageVolume == null

                    "指定範囲" -> {
                        val minAverageVolume =
                            minAverageVolumeText.toFloatOrNull()
                        val maxAverageVolume =
                            maxAverageVolumeText.toFloatOrNull()

                        averageVolume != null &&
                                minAverageVolume != null &&
                                maxAverageVolume != null &&
                                minAverageVolume >= 0f &&
                                maxAverageVolume >= minAverageVolume &&
                                averageVolume >= minAverageVolume &&
                                averageVolume <= maxAverageVolume
                    }

                    else -> true
                }

            if (
                !passesBpmCondition ||
                !passesVolumeVariationCondition ||
                !passesBrightnessCondition ||
                !passesAverageVolumeCondition
            ) {
                return@filter false
            }

// 雰囲気を判定
            val mood = MoodAnalyzer.analyze(
                bpm = bpm,
                averageVolume = averageVolumeBySongId[song.id],
                volumeVariation = volumeVariationBySongId[song.id],
                brightnessHz = brightnessBySongId[song.id]
            )

// 雰囲気フィルターは適用しない。
// 共通の4項目の条件を満たした曲を候補にする。
            true
        }

        return when (bpmSort) {
            "BPMが低い順" -> filtered.sortedBy {
                bpmBySongId[it.id] ?: Int.MAX_VALUE
            }

            "BPMが高い順" -> filtered.sortedByDescending {
                bpmBySongId[it.id] ?: Int.MIN_VALUE
            }

            "明るさが高い順" -> filtered.sortedByDescending {
                brightnessBySongId[it.id] ?: Float.NEGATIVE_INFINITY
            }

            "明るさが低い順" -> filtered.sortedBy {
                brightnessBySongId[it.id] ?: Float.POSITIVE_INFINITY
            }

            "再生回数が多い順" -> filtered.sortedByDescending {
                playCountBySongId[it.id] ?: 0
            }

            "再生回数が少ない順" -> filtered.sortedBy {
                playCountBySongId[it.id] ?: 0
            }

            else -> filtered
        }
    }

    // 1曲のBPM分析を共通化する
    suspend fun analyzeSongBpm(song: Song): BpmAnalyzer.Result {
        return withContext(Dispatchers.IO) {
            val pcm = AudioPcmReader.read(
                context = context,
                uri = song.uri,
                maxSeconds = 10
            )

            if (pcm == null) {
                BpmAnalyzer.Result(
                    null,
                    "音声を読み取れませんでした"
                )
            } else {
                BpmAnalyzer.analyzePcm(
                    samples = pcm.samples,
                    sampleRate = pcm.sampleRate
                )
            }
        }
    }

    // 1曲の明るさ分析を共通化する
    suspend fun analyzeSongBrightness(song: Song) =
        withContext(Dispatchers.IO) {
            val pcm = AudioPcmReader.read(
                context = context,
                uri = song.uri,
                maxSeconds = 1
            )

            if (pcm == null) {
                null
            } else {
                BrightnessAnalyzer.analyze(
                    samples = pcm.samples,
                    sampleRate = pcm.sampleRate
                )
            }
        }

    // 1曲の音量分析を共通化する
    suspend fun analyzeSongVolume(song: Song) =
        withContext(Dispatchers.IO) {
            val pcm = AudioPcmReader.read(
                context = context,
                uri = song.uri,
                maxSeconds = 30
            )

            if (pcm == null) {
                null
            } else {
                VolumeAnalyzer.analyze(pcm.samples)
            }
        }

    // 1曲のキー分析を共通化する
    suspend fun analyzeSongKey(
        song: Song
    ): KeyAnalyzer.KeyResult? =
        withContext(Dispatchers.IO) {

            val pcm = AudioPcmReader.read(
                context = context,
                uri = song.uri,
                maxSeconds = 10
            )

            if (pcm == null) {
                null
            } else {
                KeyAnalyzer.analyze(
                    samples = pcm.samples,
                    sampleRate = pcm.sampleRate
                )
            }
        }

    // 指定した曲を再生する
    fun playSong(song: Song) {
        currentSong = song

        // 再生回数を更新
        val newCount = (playCountBySongId[song.id] ?: 0) + 1

        playCountPreferences.edit()
            .putInt(song.id.toString(), newCount)
            .apply()

        playCountBySongId =
            playCountBySongId + (song.id to newCount)

        // 現在の再生キューを取得する
        val queue = if (playbackQueue.isNotEmpty()) {
            playbackQueue
        } else {
            getPlaybackSongs()
        }

        // 再生する曲がキューに含まれているか確認する
        val targetIndex = queue.indexOfFirst {
            it.id == song.id
        }

        // 対象曲が見つからない場合は、その曲だけを再生する
        val songsToPlay = if (targetIndex >= 0) {
            queue
        } else {
            listOf(song)
        }

        val actualTargetIndex = if (targetIndex >= 0) {
            targetIndex
        } else {
            0
        }

        // 再生キューの全曲にメディア情報を設定する
// カスタムジャケットがある曲だけ、画像URIを明示的に設定する
        val mediaItems = songsToPlay.map { queueSong ->

            val customCoverUri = context
                .getSharedPreferences("custom_cover_data", 0)
                .getString(queueSong.id.toString(), null)
                ?.let { Uri.parse(it) }

            val metadataBuilder = MediaMetadata.Builder()
                .setTitle(queueSong.title)
                .setArtist(queueSong.artist)

            if (customCoverUri != null) {
                metadataBuilder.setArtworkUri(customCoverUri)
            }

            MediaItem.Builder()
                .setMediaId(queueSong.id.toString())
                .setUri(queueSong.uri)
                .setMediaMetadata(
                    metadataBuilder.build()
                )
                .build()
        }

        // 再生キュー全体をプレイヤーへ登録する
        player.setMediaItems(
            mediaItems,
            actualTargetIndex,
            0L
        )

        player.prepare()
        player.play()

        status = "再生中：${song.title}"
    }

    fun exportSongData(
        context: Context,
        songs: List<Song>,
        bpmBySongId: Map<Long, Int>,
        averageVolumeBySongId: Map<Long, Float>,
        volumeVariationBySongId: Map<Long, Float>,
        brightnessBySongId: Map<Long, Float>
    ): File {
        val file = File(context.filesDir, "ai_song_data.txt")

        file.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine(
                "曲ID\t曲名\tアーティスト\tBPM\t平均音量\t音量変化\t音の明るさHz"
            )

            songs.forEach { song ->
                val bpm = bpmBySongId[song.id]?.toString() ?: "未分析"
                val averageVolume =
                    averageVolumeBySongId[song.id]?.toString() ?: "未分析"
                val volumeVariation =
                    volumeVariationBySongId[song.id]?.toString() ?: "未分析"
                val brightness =
                    brightnessBySongId[song.id]?.toString() ?: "未分析"

                val title = song.title
                    .replace("\t", " ")
                    .replace("\n", " ")

                val artist = song.artist
                    .replace("\t", " ")
                    .replace("\n", " ")

                writer.appendLine(
                    "${song.id}\t$title\t$artist\t$bpm\t" +
                            "$averageVolume\t$volumeVariation\t$brightness"
                )
            }
    }

        return file
    }

    fun loadSongData(context: Context): String {
        val file = File(
            context.filesDir,
            "ai_song_data.txt"
        )

        if (!file.exists() || file.length() == 0L) {
            throw IllegalStateException(
                "曲データがありません。先に「AI向けの曲データを保存」を実行してください"
            )
        }

        return file.readText(Charsets.UTF_8)
    }



    // 現在の曲を維持して、それ以外の全曲をシャッフルする
    fun shuffleFromCurrentSong() {
        // 現在の再生キューを取得する
        val songsToShuffle = if (playbackQueue.isNotEmpty()) {
            playbackQueue
        } else {
            getPlaybackSongs()
        }

        if (songsToShuffle.isEmpty()) return

        // 現在再生中の曲を取得する
        val currentMediaId = player.currentMediaItem?.mediaId
            ?: return

        val currentIndex = player.currentMediaItemIndex

        // 現在位置が有効か確認する
        if (currentIndex !in songsToShuffle.indices) {
            status = "シャッフルできませんでした：再生キューを確認してください"
            return
        }

        // 再生中の曲を曲IDで特定する
        val currentSong = songsToShuffle.firstOrNull {
            it.id.toString() == currentMediaId
        }

        if (currentSong == null) {
            status = "シャッフルできませんでした：再生中の曲がキューにありません"
            return
        }

        // プレイヤー側とアプリ側の曲数が一致するか確認する
        if (player.mediaItemCount != songsToShuffle.size) {
            status = "シャッフルできませんでした：再生キューの曲数が一致しません"
            return
        }

        // バックグラウンド処理に渡す設定を保存する
        val keyDataForShuffle = effectiveKeyBySongId
        val useKeyCompatibility = considerKeyCompatibilityForShuffle

        // 現在の曲を除いた曲を用意する
        val otherSongs = songsToShuffle.filter {
            it.id != currentSong.id
        }

        // シャッフル処理をバックグラウンドで実行する
        coroutineScope.launch {
            val shuffledOtherSongs = withContext(Dispatchers.Default) {
                if (useKeyCompatibility) {
                    shuffleSongsByKeyCompatibility(
                        otherSongs,
                        keyDataForShuffle
                    )
                } else {
                    otherSongs.shuffled()
                }
            }

            // 計算中に再生中の曲が変わっていないか確認する
            if (player.currentMediaItem?.mediaId != currentMediaId) {
                status = "シャッフルを中止しました：再生中の曲が変更されました"
                return@launch
            }

            // 計算中にキューの曲数が変わっていないか確認する
            if (player.mediaItemCount != songsToShuffle.size) {
                status = "シャッフルを中止しました：再生キューが変更されました"
                return@launch
            }

            // 現在の曲を先頭にした新しいキューを作る
            val shuffledQueue = listOf(currentSong) + shuffledOtherSongs

            // アプリ側の再生キューを更新する
            playbackQueue = shuffledQueue

            // 現在の曲より前にある曲を削除する
            if (currentIndex > 0) {
                player.removeMediaItems(0, currentIndex)
            }

            // 現在の曲より後ろにある曲を削除する
            if (player.mediaItemCount > 1) {
                player.removeMediaItems(1, player.mediaItemCount)
            }

            // シャッフルした曲を再生キューに追加する
            val mediaItems = shuffledOtherSongs.map { song ->
                createQueueMediaItem(song)
            }

            if (mediaItems.isNotEmpty()) {
                player.addMediaItems(1, mediaItems)
            }

            status = if (useKeyCompatibility) {
                "キー相性を考慮してシャッフルしました：${currentSong.title}"
            } else {
                "全曲をシャッフルしました：${currentSong.title}"
            }
        }
    }

    // 次の曲へ移動する
    fun playNext() {
        // 再生キューが空の場合は、現在の絞り込み結果を使用する
        val queue = if (playbackQueue.isNotEmpty()) {
            playbackQueue
        } else {
            getPlaybackSongs()
        }

        if (queue.isEmpty()) return

        // 現在再生中の曲の位置を調べる
        val currentIndex = queue.indexOfFirst {
            it.id == currentSong?.id
        }

        // 次の曲の位置を決める
        val nextIndex = if (
            currentIndex < 0 || currentIndex == queue.lastIndex
        ) {
            0
        } else {
            currentIndex + 1
        }

        // 次の曲を再生する
        playSong(queue[nextIndex])
    }

    // 前の曲へ移動する
    fun playPrevious() {
        // 再生キューが空の場合は、現在の絞り込み結果を使用する
        val queue = if (playbackQueue.isNotEmpty()) {
            playbackQueue
        } else {
            getPlaybackSongs()
        }

        if (queue.isEmpty()) return

        // 現在再生中の曲の位置を調べる
        val currentIndex = queue.indexOfFirst {
            it.id == currentSong?.id
        }

        // 前の曲の位置を決める
        val previousIndex = when {
            currentIndex < 0 -> queue.lastIndex
            currentIndex == 0 -> queue.lastIndex
            else -> currentIndex - 1
        }

        // 前の曲を再生する
        playSong(queue[previousIndex])
    }

    // 曲が終了したときの処理
    DisposableEffect(player, playbackMode) {

        // 再生モードに応じて、プレイヤーの繰り返し設定を変更する
        player.repeatMode = when (playbackMode) {
            "通常再生" -> Player.REPEAT_MODE_ALL
            "1曲リピート" -> Player.REPEAT_MODE_ONE
            "リピートなし" -> Player.REPEAT_MODE_OFF
            else -> Player.REPEAT_MODE_OFF
        }

        val listener = object : Player.Listener {
            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int
            ) {
                val songId = mediaItem?.mediaId?.toLongOrNull()
                    ?: return

                val transitionedSong = songs.firstOrNull {
                    it.id == songId
                } ?: return

                // アプリ内の操作ですでに更新済みの場合は重複処理しない
                if (currentSong?.id != transitionedSong.id) {
                    currentSong = transitionedSong

                    // 通知から次の曲へ移動した場合も再生回数を更新
                    val newCount =
                        (playCountBySongId[transitionedSong.id] ?: 0) + 1

                    playCountPreferences.edit()
                        .putInt(transitionedSong.id.toString(), newCount)
                        .apply()

                    playCountBySongId =
                        playCountBySongId + (transitionedSong.id to newCount)

                    status = "再生中：${transitionedSong.title}"
                }
            }
            override fun onPlaybackStateChanged(
                playbackState: Int
            ) {
                if (playbackState == Player.STATE_ENDED) {
                    when (playbackMode) {
                        "1曲リピート" -> {
                            // 同じ曲を最初から再生する
                            player.seekTo(0)
                            player.play()
                        }

                        "リピートなし" -> {
                            // 現在の再生キューを取得する
                            val queue = if (playbackQueue.isNotEmpty()) {
                                playbackQueue
                            } else {
                                getPlaybackSongs()
                            }

                            // 現在の曲の位置を確認する
                            val currentIndex = queue.indexOfFirst {
                                it.id == currentSong?.id
                            }

                            if (
                                queue.isNotEmpty() &&
                                currentIndex >= 0 &&
                                currentIndex < queue.lastIndex
                            ) {
                                // 最後の曲でなければ次へ進む
                                playNext()
                            } else {
                                // 最後の曲なら自動再生を終了する
                                status = "再生が終了しました"
                            }
                        }

                        else -> {
                            // 通常再生は従来どおり次の曲へ進む
                            playNext()
                        }
                    }
                }
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
        }
    }

    // 手動分類を優先した実効分析値を取得する
    // 手動分類が未設定の場合は、自動分析値をそのまま使用する

    val effectiveAnalysisPreferences = remember {
        context.getSharedPreferences(
            "manual_analysis_overrides",
            0
        )
    }

    // BPM：速め・普通・遅め
    fun getEffectiveBpm(songId: Long): Int? {
        return when (
            effectiveAnalysisPreferences.getString(
                "${songId}_bpm",
                null
            )
        ) {
            "速め" -> 120
            "普通" -> 100
            "遅め" -> 85
            else -> bpmBySongId[songId]
        }
    }

    // 音の明るさ：明るめ・普通・暗め
    fun getEffectiveBrightness(songId: Long): Float? {
        return when (
            effectiveAnalysisPreferences.getString(
                "${songId}_brightness",
                null
            )
        ) {
            "明るめ" -> 3500f
            "普通" -> 2500f
            "暗め" -> 1999f
            else -> brightnessBySongId[songId]
        }
    }

    // 平均音量：大きめ・中・小さめ
    fun getEffectiveAverageVolume(songId: Long): Float? {
        return when (
            effectiveAnalysisPreferences.getString(
                "${songId}_averageVolume",
                null
            )
        ) {
            "大きめ" -> 0.23f
            "中" -> 0.20f
            "小さめ" -> 0.18f
            else -> averageVolumeBySongId[songId]
        }
    }

    // 音量変化：大きめ・中・小さめ
    fun getEffectiveVolumeVariation(songId: Long): Float? {
        return when (
            effectiveAnalysisPreferences.getString(
                "${songId}_volumeVariation",
                null
            )
        ) {
            "大きめ" -> 0.075f
            "中" -> 0.067f
            "小さめ" -> 0.060f
            else -> volumeVariationBySongId[songId]
        }
    }



    // 選択した条件に応じて曲を絞り込む
    val filteredSongs = songs.filter { song ->

        // 曲名・アーティスト名の検索条件
        if (
            songSearchQuery.isNotBlank() &&
            !song.title.contains(
                songSearchQuery.trim(),
                ignoreCase = true
            ) &&
            !song.artist.contains(
                songSearchQuery.trim(),
                ignoreCase = true
            )
        ) {
            return@filter false
        }

        // お気に入りフィルター
        if (showFavoritesOnly && song.id !in favoriteSongIds) {
            return@filter false
        }

        // BPMフィルター：手動分類があれば優先する
        val bpm = getEffectiveBpm(song.id)

        // 曲ごとの分析データ：手動分類があれば優先する
        val averageVolume =
            getEffectiveAverageVolume(song.id)

        val volumeVariation =
            getEffectiveVolumeVariation(song.id)

        val brightness =
            getEffectiveBrightness(song.id)

        // 共通のBPM条件
        val passesBpmCondition = when (bpmCondition) {
            "速め" ->
                bpm != null && bpm >= 120

            "普通" ->
                bpm != null && bpm in 86..119

            "遅め" ->
                bpm != null && bpm <= 85
            "未分析" ->
                bpm == null
            "指定範囲" -> {
                val minBpm = minBpmText.toIntOrNull()
                val maxBpm = maxBpmText.toIntOrNull()

                bpm != null &&
                        (minBpm == null || bpm >= minBpm) &&
                        (maxBpm == null || bpm <= maxBpm) &&
                        (minBpm != null || maxBpm != null)
            }
            else -> true
        }

        if (!passesBpmCondition) {
            return@filter false
        }

        // 共通の音量変化条件
        val passesVolumeVariationCondition =
            when (volumeVariationCondition) {
                "大きめ" ->
                    volumeVariation != null &&
                            volumeVariation >= 0.075f

                "中" ->
                    volumeVariation != null &&
                            volumeVariation > 0.060f &&
                            volumeVariation < 0.075f

                "小さめ" ->
                    volumeVariation != null &&
                            volumeVariation <= 0.060f

                "未分析" ->
                    volumeVariation == null

                "指定範囲" -> {
                    val minVolumeVariation =
                        minVolumeVariationText.toFloatOrNull()
                    val maxVolumeVariation =
                        maxVolumeVariationText.toFloatOrNull()

                    volumeVariation != null &&
                            minVolumeVariation != null &&
                            maxVolumeVariation != null &&
                            minVolumeVariation >= 0f &&
                            maxVolumeVariation >= minVolumeVariation &&
                            volumeVariation >= minVolumeVariation &&
                            volumeVariation <= maxVolumeVariation
                }

                else -> true
            }

        if (!passesVolumeVariationCondition) {
            return@filter false
        }

        // 共通の音の明るさ条件
        val passesBrightnessCondition =
            when (brightnessCondition) {
                "明るめ" ->
                    brightness != null &&
                            brightness >= 3500f

                "普通" ->
                    brightness != null &&
                            brightness >= 2000f &&
                            brightness < 3500f

                "暗め" ->
                    brightness != null &&
                            brightness < 2000f
                "未分析" ->
                    brightness == null

                "指定範囲" -> {
                    val minBrightness = minBrightnessText.toFloatOrNull()
                    val maxBrightness = maxBrightnessText.toFloatOrNull()

                    brightness != null &&
                            minBrightness != null &&
                            maxBrightness != null &&
                            minBrightness >= 0f &&
                            maxBrightness >= minBrightness &&
                            brightness >= minBrightness &&
                            brightness <= maxBrightness
                }

                else -> true
            }

        if (!passesBrightnessCondition) {
            return@filter false
        }

        // 共通の平均音量条件
        val passesAverageVolumeCondition =
            when (averageVolumeCondition) {
                "大きめ" ->
                    averageVolume != null &&
                            averageVolume >= 0.22f

                "中" ->
                    averageVolume != null &&
                            averageVolume > 0.18f &&
                            averageVolume < 0.22f

                "小さめ" ->
                    averageVolume != null &&
                            averageVolume <= 0.18f
                "未分析" ->
                    averageVolume == null

                "指定範囲" -> {
                    val minAverageVolume =
                        minAverageVolumeText.toFloatOrNull()
                    val maxAverageVolume =
                        maxAverageVolumeText.toFloatOrNull()

                    averageVolume != null &&
                            minAverageVolume != null &&
                            maxAverageVolume != null &&
                            minAverageVolume >= 0f &&
                            maxAverageVolume >= minAverageVolume &&
                            averageVolume >= minAverageVolume &&
                            averageVolume <= maxAverageVolume
                }

                else -> true
            }

        if (!passesAverageVolumeCondition) {
            return@filter false
        }

        // 雰囲気を推定
        val mood = MoodAnalyzer.analyze(
            bpm = bpm,
            averageVolume = averageVolume,
            volumeVariation = volumeVariation,
            brightnessHz = brightness
        )

        // 雰囲気フィルター
        true
    }

    val sortedSongs = sortFilteredSongs(
        filteredSongs = filteredSongs,
        bpmSort = bpmSort,
        getEffectiveBpm = ::getEffectiveBpm,
        getEffectiveBrightness = ::getEffectiveBrightness,
        playCountBySongId = playCountBySongId,
        averageVolumeBySongId = averageVolumeBySongId,
        volumeVariationBySongId = volumeVariationBySongId,
        effectiveKeyBySongId = effectiveKeyBySongId
    )

    // 非表示設定を反映した「曲」タブ専用リスト
    val songsTabVisibleSongs = sortedSongs.filter { song ->
        song.id !in hiddenSongIds
    }


    // 現在表示している曲一覧に対応するシャッフル対象を取得する
    fun getCurrentShuffleSongs(): List<Song> {
        return when (selectedLibraryTab) {

            // 曲一覧：現在の手動フィルター・検索・並べ替えを反映
            "曲" -> songsTabVisibleSongs

            // お気に入り：現在の絞り込み結果からお気に入りを抽出
            "お気に入り" -> sortedSongs.filter {
                it.id in favoriteSongIds
            }

            // アーティスト：選択中のアーティストの曲
            "アーティスト" -> {
                val artist = selectedArtist

                if (artist != null) {
                    sortedSongs.filter {
                        it.artist == artist
                    }
                } else {
                    sortedSongs
                }
            }

            // アルバム：選択中のアルバムの曲
            "アルバム" -> {
                val albumId = selectedAlbumId

                if (albumId != null) {
                    sortedSongs.filter {
                        it.albumId == albumId
                    }
                } else {
                    sortedSongs
                }
            }

            // プレイリスト：登録されている曲
            "プレイリスト" -> {
                val playlistName = selectedPlaylistName

                if (playlistName != null) {
                    val songIds = playlists
                        .firstOrNull { it.name == playlistName }
                        ?.songIds
                        ?: emptyList()

                    val songsById = songs.associateBy { it.id }

                    songIds.mapNotNull { songId ->
                        songsById[songId]
                    }
                } else {
                    sortedSongs
                }
            }

            // フォルダ：選択中のフォルダの曲
            "フォルダ" -> {
                val folderPath = selectedFolderPath

                if (folderPath != null) {
                    sortedSongs.filter {
                        it.folderPath == folderPath
                    }
                } else {
                    sortedSongs
                }
            }

            // その他の場合は現在の絞り込み結果を使用
            else -> sortedSongs
        }
    }

    // サイドパネルが開いている場合は、戻る操作で閉じる
    BackHandler(
        enabled = isLeftPanelOpen || isRightPanelOpen
    ) {
        if (isLeftPanelOpen) {
            closeLeftPanel()
        } else if (isRightPanelOpen) {
            closeRightPanel()
        }
    }

    // スマホ本体の戻る操作で、一覧の上の階層に戻る
    BackHandler(
        enabled =
            !showPlaylistSongSelector &&
                    !showAddPlaylistSongSelector &&
                    when (selectedLibraryTab) {
                        "アーティスト" -> selectedArtist != null
                        "アルバム" -> selectedAlbumId != null
                        "プレイリスト" -> selectedPlaylistName != null
                        "フォルダ" -> selectedFolderPath != null
                        else -> false
                    }
    ) {
        when (selectedLibraryTab) {
            "アーティスト" -> {
                selectedArtist = null
            }

            "アルバム" -> {
                selectedAlbumId = null
            }

            "プレイリスト" -> {
                selectedPlaylistName = null
            }

            "フォルダ" -> {
                selectedFolderPath = null
            }
        }
    }

    // 再生キュー・検索ページからライブラリに戻る
    BackHandler(
        enabled = currentMainPage != "library"
    ) {
        currentMainPage = "library"
    }





    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(isLeftPanelOpen, isRightPanelOpen) {
                var dragStartX = 0f
                var totalHorizontalDrag = 0f
                var canDragLeftPanel = false
                var canDragRightPanel = false

                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragStartX = offset.x
                        totalHorizontalDrag = 0f

                        canDragLeftPanel =
                            isLeftPanelOpen ||
                                    (!isRightPanelOpen &&
                                            dragStartX < size.width * 0.20f)

                        canDragRightPanel =
                            isRightPanelOpen ||
                                    (!isLeftPanelOpen &&
                                            dragStartX > size.width * 0.80f)

                        if (canDragLeftPanel) {
                            leftPanelProgress =
                                if (isLeftPanelOpen) 1f else 0f
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (canDragLeftPanel) {
                            change.consume()
                            totalHorizontalDrag += dragAmount

                            val panelWidth = size.width * 0.8f

                            if (panelWidth > 0f) {
                                val startProgress =
                                    if (isLeftPanelOpen) 1f else 0f

                                leftPanelProgress =
                                    (
                                            startProgress +
                                                    totalHorizontalDrag / panelWidth
                                            ).coerceIn(0f, 1f)
                            }
                        } else if (canDragRightPanel) {
                            change.consume()
                            totalHorizontalDrag += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (canDragLeftPanel) {
                            if (leftPanelProgress >= 0.5f) {
                                openLeftPanel()
                            } else {
                                closeLeftPanel()
                            }
                        } else if (canDragRightPanel) {
                            if (!isRightPanelOpen && totalHorizontalDrag < -80f) {
                                openRightPanel()
                            }
                        }

                        totalHorizontalDrag = 0f
                        canDragLeftPanel = false
                        canDragRightPanel = false
                    },
                    onDragCancel = {
                        totalHorizontalDrag = 0f
                        canDragLeftPanel = false
                        canDragRightPanel = false

                        leftPanelProgress =
                            if (isLeftPanelOpen) 1f else 0f
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            // アプリタイトルと検索・再生キューの操作ボタン
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Melovia",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 再生キューページを開く・閉じる
                    IconButton(
                        onClick = {
                            currentMainPage =
                                if (currentMainPage == "queue") {
                                    "library"
                                } else {
                                    "queue"
                                }
                        }
                    ) {
                        Text(
                            "☷",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    // 検索ページを開く・閉じる
                    IconButton(
                        onClick = {
                            currentMainPage =
                                if (currentMainPage == "search") {
                                    "library"
                                } else {
                                    "search"
                                }
                        }
                    ) {
                        Text(
                            "⌕",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                }
            }


            Spacer(Modifier.height(10.dp))

// 左右のサイドパネルを開閉するボタン
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // 左側：操作パネル
                Button(
                    onClick = {
                        if (isLeftPanelOpen) {
                            closeLeftPanel()
                        } else {
                            openLeftPanel()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (isLeftPanelOpen) {
                            "操作パネルを閉じる"
                        } else {
                            "操作パネルを開く"
                        },
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                // 右側：イコライザー
                OutlinedButton(
                    onClick = {
                        if (isRightPanelOpen) {
                            closeRightPanel()
                        } else {
                            openRightPanel()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (isRightPanelOpen) {
                            "EQを閉じる"
                        } else {
                            "EQを開く"
                        },
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (currentMainPage == "library") {
            // 検索欄を開いている場合だけ表示
            if (showSongSearch) {
                OutlinedTextField(
                    value = songSearchQuery,
                    onValueChange = { newValue ->
                        songSearchQuery = newValue
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("曲名・アーティスト名を検索")
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (songSearchQuery.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    songSearchQuery = ""
                                }
                            ) {
                                Text("クリア")
                            }
                        }
                    }
                )

                Spacer(Modifier.height(8.dp))
            }























                // ライブラリ専用の操作領域を閉じる
            }

        }



            // 音楽ライブラリのタブ欄
            if (currentMainPage == "library") {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(selectedLibraryTab) {
                    var totalHorizontalDrag = 0f

                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            totalHorizontalDrag += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            val currentIndex =
                                libraryTabs.indexOf(selectedLibraryTab)

                            if (
                                totalHorizontalDrag < -80f &&
                                currentIndex < libraryTabs.lastIndex
                            ) {
                                selectedLibraryTab =
                                    libraryTabs[currentIndex + 1]
                            } else if (
                                totalHorizontalDrag > 80f &&
                                currentIndex > 0
                            ) {
                                selectedLibraryTab =
                                    libraryTabs[currentIndex - 1]
                            }

                            totalHorizontalDrag = 0f
                        },
                        onDragCancel = {
                            totalHorizontalDrag = 0f
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(
                        rememberScrollState()
                    ),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                libraryTabs.forEach { tab ->

                    val tabBringIntoViewRequester = remember(tab) {
                        BringIntoViewRequester()
                    }

                    LaunchedEffect(selectedLibraryTab) {
                        if (selectedLibraryTab == tab) {
                            tabBringIntoViewRequester.bringIntoView()
                        }
                    }

                    TextButton(
                        modifier = Modifier.bringIntoViewRequester(
                            tabBringIntoViewRequester
                        ),
                        onClick = {
                            selectedLibraryTab = tab
                        }
                    ) {
                        Text(
                            text = tab,
                            color = if (selectedLibraryTab == tab) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = if (selectedLibraryTab == tab) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    }
                }
            }



        HorizontalDivider()

        // 選択中のタブに応じて表示内容を切り替える
        if (selectedLibraryTab != "曲") {

            if (selectedLibraryTab == "アーティスト") {
                ArtistLibraryContent(
                    sortedSongs = sortedSongs,
                    selectedArtist = selectedArtist,
                    onSelectedArtistChange = { selectedArtist = it },
                    artistListState = artistListState,
                    songScrollbarColor = songScrollbarColor,
                    songListCoroutineScope = songListCoroutineScope,
                    onPlaySong = { queue, song ->
                        playbackQueue = queue
                        playSong(song)
                    },
                    hiddenArtists = hiddenArtists,
                    onToggleArtistVisibility = { artist ->
                        val artistSongIds = songs
                            .filter { it.artist == artist }
                            .map { it.id }
                            .toSet()

                        val allHidden = artistSongIds.isNotEmpty() &&
                                artistSongIds.all { it in hiddenSongIds }

                        hiddenSongIds = if (allHidden) {
                            hiddenSongIds - artistSongIds
                        } else {
                            hiddenSongIds + artistSongIds
                        }

                        saveLibraryVisibilitySettings()
                    },
                    hiddenSongIds = hiddenSongIds,
                    allSongs = songs,
                    onToggleSongVisibility = { song ->
                        val songId: Long = song.id

                        hiddenSongIds = if (songId in hiddenSongIds) {
                            hiddenSongIds - songId
                        } else {
                            hiddenSongIds + songId
                        }

                        saveLibraryVisibilitySettings()
                    },

                    modifier = Modifier.weight(1f)
                )

            } else if (selectedLibraryTab == "アルバム") {
                AlbumLibraryContent(
                    sortedSongs = sortedSongs,
                    selectedAlbumId = selectedAlbumId,
                    onSelectedAlbumIdChange = { selectedAlbumId = it },
                    songScrollbarColor = songScrollbarColor,
                    songListCoroutineScope = songListCoroutineScope,
                    onPlaySong = { queue, song ->
                        playbackQueue = queue
                        playSong(song)
                    },
                    allSongs = songs,
                    hiddenSongIds = hiddenSongIds,
                    onToggleAlbumVisibility = { albumId ->
                        val albumSongIds: Set<Long> = songs
                            .filter { it.albumId == albumId }
                            .map { it.id }
                            .toSet()

                        val allHidden = albumSongIds.isNotEmpty() &&
                                albumSongIds.all { it in hiddenSongIds }

                        hiddenSongIds = if (allHidden) {
                            hiddenSongIds - albumSongIds
                        } else {
                            hiddenSongIds + albumSongIds
                        }

                        saveLibraryVisibilitySettings()
                    },
                    onToggleSongVisibility = { songId ->
                        hiddenSongIds = if (songId in hiddenSongIds) {
                            hiddenSongIds - songId
                        } else {
                            hiddenSongIds + songId
                        }

                        saveLibraryVisibilitySettings()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else if (selectedLibraryTab == "お気に入り") {
                FavoriteLibraryContent(
                    sortedSongs = sortedSongs,
                    favoriteSongIds = favoriteSongIds,
                    favoriteListState = favoriteListState,
                    songScrollbarColor = songScrollbarColor,
                    songListCoroutineScope = songListCoroutineScope,
                    onPlaySong = { queue, song ->
                        playbackQueue = queue
                        playSong(song)
                    },
                    modifier = Modifier.weight(1f)
                )
            } else if (selectedLibraryTab == "プレイリスト") {

                if (selectedPlaylistName == null) {

                    // プレイリスト一覧画面
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = newPlaylistName,
                                onValueChange = {
                                    newPlaylistName = it
                                },
                                modifier = Modifier.weight(1f),
                                label = {
                                    Text("プレイリスト名")
                                },
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    val name = newPlaylistName.trim()

                                    if (
                                        name.isNotBlank() &&
                                        playlists.none {
                                            it.name.equals(
                                                name,
                                                ignoreCase = true
                                            )
                                        }
                                    ) {
                                        // 曲の選択状態をリセット
                                        selectedPlaylistSongIds = emptySet()

                                        // 曲の選択画面を開く
                                        showPlaylistSongSelector = true
                                    }
                                },
                                enabled = newPlaylistName.isNotBlank()
                            ) {
                                Text("作成")
                            }
                        }

                        if (playlists.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("プレイリストはまだありません")
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                LazyColumn(
                                    state = playlistListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            // 通常のプレイリスト一覧を描画
                                            drawContent()

                                            // 一覧全体の項目数と表示中の項目数
                                            val totalItems =
                                                playlistListState.layoutInfo.totalItemsCount

                                            val visibleItems =
                                                playlistListState.layoutInfo.visibleItemsInfo.size

                                            // スクロールが必要な場合だけバーを表示
                                            if (
                                                totalItems > 0 &&
                                                visibleItems > 0 &&
                                                totalItems > visibleItems &&
                                                size.height >= 24.dp.toPx()
                                            ) {
                                                val barWidth = 4.dp.toPx()
                                                val minThumbHeight = 24.dp.toPx()

                                                val thumbHeight = (
                                                        size.height *
                                                                visibleItems.toFloat() /
                                                                totalItems.toFloat()
                                                        ).coerceIn(
                                                        minThumbHeight,
                                                        size.height
                                                    )

                                                val maxScrollOffset =
                                                    (size.height - thumbHeight).coerceAtLeast(0f)

                                                val maxFirstIndex =
                                                    (totalItems - visibleItems).coerceAtLeast(1)

                                                val scrollProgress =
                                                    playlistListState.firstVisibleItemIndex.toFloat() /
                                                            maxFirstIndex.toFloat()

                                                val thumbTop =
                                                    maxScrollOffset * scrollProgress

                                                drawRoundRect(
                                                    color = songScrollbarColor,
                                                    topLeft = androidx.compose.ui.geometry.Offset(
                                                        x = size.width - barWidth,
                                                        y = thumbTop
                                                    ),
                                                    size = androidx.compose.ui.geometry.Size(
                                                        width = barWidth,
                                                        height = thumbHeight
                                                    ),
                                                    cornerRadius =
                                                        androidx.compose.ui.geometry.CornerRadius(
                                                            x = barWidth,
                                                            y = barWidth
                                                        )
                                                )
                                            }
                                        }
                                ) {
                                    items(
                                        items = playlists,
                                        key = { it.name }
                                    ) { playlist ->

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    selectedPlaylistName = playlist.name
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = playlist.name,
                                                        style = MaterialTheme.typography.titleMedium
                                                    )

                                                    Text(
                                                        text = "${playlist.songIds.size}曲",
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            }

                                            TextButton(
                                                onClick = {
                                                    savePlaylists(
                                                        playlists.filter {
                                                            it.name != playlist.name
                                                        }
                                                    )
                                                }
                                            ) {
                                                Text("削除")
                                            }
                                        }

                                        HorizontalDivider()
                                    }
                                }

                                // 右端をドラッグして一覧を素早くスクロール
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(24.dp)
                                        .fillMaxHeight()
                                        .pointerInput(playlistListState) {
                                            detectDragGestures { change, _ ->
                                                change.consume()

                                                val totalItems =
                                                    playlistListState.layoutInfo.totalItemsCount

                                                if (totalItems > 0 && size.height > 0) {
                                                    val progress = (
                                                            change.position.y / size.height.toFloat()
                                                            ).coerceIn(0f, 1f)

                                                    val targetIndex = (
                                                            progress * (totalItems - 1)
                                                            ).toInt()

                                                    songListCoroutineScope.launch {
                                                        playlistListState.scrollToItem(targetIndex)
                                                    }
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }

                    PlaylistSongSelectorDialog(
                        show = showPlaylistSongSelector,
                        songs = songs,
                        selectedSongIds = selectedPlaylistSongIds,
                        onSelectedSongIdsChange = {
                            selectedPlaylistSongIds = it
                        },
                        newPlaylistName = newPlaylistName,
                        playlists = playlists,
                        onNewPlaylistNameChange = {
                            newPlaylistName = it
                        },
                        onSavePlaylists = { updatedPlaylists ->
                            savePlaylists(updatedPlaylists)
                        },
                        onDismiss = {
                            showPlaylistSongSelector = false
                        }
                    )

                } else {

                    // 選択したプレイリストの曲一覧
                    val selectedPlaylist = playlists.firstOrNull {
                        it.name == selectedPlaylistName
                    }

                    val songsById = songs.associateBy { it.id }

                    val playlistSongs = selectedPlaylist?.songIds
                        ?.mapNotNull { songId ->
                            songsById[songId]
                        }
                        ?: emptyList()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = {
                                selectedPlaylistName = null
                            }
                        ) {
                            Text("← プレイリスト一覧に戻る")
                        }

                        Text(
                            text = selectedPlaylistName ?: "",
                            style = MaterialTheme.typography.titleMedium
                        )

                        TextButton(
                            onClick = {
                                showPlaylistAddButtons = !showPlaylistAddButtons
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (showPlaylistAddButtons) {
                                    "曲の追加メニューを閉じる ▲"
                                } else {
                                    "曲を追加する ▼"
                                }
                            )
                        }

                        if (showPlaylistAddButtons) {
                            Button(
                                onClick = {
                                    val currentPlaylist = playlists.firstOrNull {
                                        it.name == selectedPlaylistName
                                    }

                                    if (currentPlaylist != null) {
                                        val updatedPlaylist = currentPlaylist.copy(
                                            songIds = (
                                                    currentPlaylist.songIds +
                                                            sortedSongs.map { it.id }
                                                    ).distinct()
                                        )

                                        savePlaylists(
                                            playlists.map {
                                                if (it.name == selectedPlaylistName) {
                                                    updatedPlaylist
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    }
                                },
                                enabled = sortedSongs.isNotEmpty()
                            ) {
                                Text("現在の絞り込み対象の曲を追加")
                            }

                            Button(
                                onClick = {
                                    val currentPlaylist = playlists.firstOrNull {
                                        it.name == selectedPlaylistName
                                    }

                                    if (currentPlaylist != null) {
                                        val queueSongIds = playbackQueue.map { it.id }

                                        val updatedPlaylist = currentPlaylist.copy(
                                            songIds = (
                                                    currentPlaylist.songIds + queueSongIds
                                                    ).distinct()
                                        )

                                        savePlaylists(
                                            playlists.map { playlist ->
                                                if (playlist.name == selectedPlaylistName) {
                                                    updatedPlaylist
                                                } else {
                                                    playlist
                                                }
                                            }
                                        )
                                    }
                                },
                                enabled = playbackQueue.isNotEmpty()
                            ) {
                                Text("現在の再生キューの曲を追加")
                            }

                            Button(
                                onClick = {
                                    val currentPlaylist = playlists.firstOrNull {
                                        it.name == selectedPlaylistName
                                    }

                                    selectedAddPlaylistSongIds =
                                        currentPlaylist?.songIds?.toSet() ?: emptySet()

                                    showAddPlaylistSongSelector = true
                                },
                                enabled = selectedPlaylistName != null
                            ) {
                                Text("曲を選択して追加")
                            }
                        }

                        AddPlaylistSongSelectorDialog(
                            show = showAddPlaylistSongSelector,
                            songs = songs,
                            selectedSongIds = selectedAddPlaylistSongIds,
                            onSelectedSongIdsChange = {
                                selectedAddPlaylistSongIds = it
                            },
                            playlists = playlists,
                            selectedPlaylistName = selectedPlaylistName,
                            onSavePlaylists = { updatedPlaylists ->
                                savePlaylists(updatedPlaylists)
                            },
                            onDismiss = {
                                showAddPlaylistSongSelector = false
                            }
                        )

                        Text(
                            text = "表示中：${playlistSongs.size}曲",
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (playlistSongs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "曲がありません。「現在の絞り込み対象の曲を追加」を押してください。"
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                LazyColumn(
                                    state = playlistSongListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            // プレイリスト内の曲一覧を描画
                                            drawContent()

                                            val totalItems =
                                                playlistSongListState.layoutInfo.totalItemsCount

                                            val visibleItems =
                                                playlistSongListState.layoutInfo.visibleItemsInfo.size

                                            if (
                                                totalItems > 0 &&
                                                visibleItems > 0 &&
                                                totalItems > visibleItems &&
                                                size.height >= 24.dp.toPx()
                                            ) {
                                                val barWidth = 4.dp.toPx()
                                                val minThumbHeight = 24.dp.toPx()

                                                val thumbHeight = (
                                                        size.height *
                                                                visibleItems.toFloat() /
                                                                totalItems.toFloat()
                                                        ).coerceIn(
                                                        minThumbHeight,
                                                        size.height
                                                    )

                                                val maxScrollOffset =
                                                    (size.height - thumbHeight).coerceAtLeast(0f)

                                                val maxFirstIndex =
                                                    (totalItems - visibleItems).coerceAtLeast(1)

                                                val scrollProgress =
                                                    playlistSongListState
                                                        .firstVisibleItemIndex
                                                        .toFloat() / maxFirstIndex.toFloat()

                                                val thumbTop =
                                                    maxScrollOffset * scrollProgress

                                                drawRoundRect(
                                                    color = songScrollbarColor,
                                                    topLeft = androidx.compose.ui.geometry.Offset(
                                                        x = size.width - barWidth,
                                                        y = thumbTop
                                                    ),
                                                    size = androidx.compose.ui.geometry.Size(
                                                        width = barWidth,
                                                        height = thumbHeight
                                                    ),
                                                    cornerRadius =
                                                        androidx.compose.ui.geometry.CornerRadius(
                                                            x = barWidth,
                                                            y = barWidth
                                                        )
                                                )
                                            }
                                        }
                                ) {
                                    items(
                                        items = playlistSongs,
                                        key = { it.id }
                                    ) { song ->

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // 曲名とアーティスト名
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        playbackQueue = playlistSongs
                                                        playSong(song)
                                                    }
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = song.title,
                                                    style = MaterialTheme.typography.titleMedium
                                                )

                                                Text(
                                                    text = song.artist,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }

                                            // プレイリストから曲を削除
                                            TextButton(
                                                onClick = {
                                                    val currentPlaylist = playlists.firstOrNull {
                                                        it.name == selectedPlaylistName
                                                    }

                                                    if (currentPlaylist != null) {
                                                        val updatedPlaylist = currentPlaylist.copy(
                                                            songIds = currentPlaylist.songIds.filter {
                                                                it != song.id
                                                            }
                                                        )

                                                        savePlaylists(
                                                            playlists.map {
                                                                if (it.name == selectedPlaylistName) {
                                                                    updatedPlaylist
                                                                } else {
                                                                    it
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            ) {
                                                Text("削除")
                                            }
                                        }

                                        HorizontalDivider()
                                    }
                                }

                                // 右端をドラッグして曲一覧をスクロール
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(24.dp)
                                        .fillMaxHeight()
                                        .pointerInput(playlistSongListState) {
                                            detectDragGestures { change, _ ->
                                                change.consume()

                                                val totalItems =
                                                    playlistSongListState.layoutInfo.totalItemsCount

                                                if (totalItems > 0 && size.height > 0) {
                                                    val progress = (
                                                            change.position.y / size.height.toFloat()
                                                            ).coerceIn(0f, 1f)

                                                    val targetIndex = (
                                                            progress * (totalItems - 1)
                                                            ).toInt()

                                                    songListCoroutineScope.launch {
                                                        playlistSongListState.scrollToItem(targetIndex)
                                                    }
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

            } else if (selectedLibraryTab == "フォルダ") {
                FolderLibraryContent(
                    sortedSongs = sortedSongs,
                    selectedFolderPath = selectedFolderPath,
                    onSelectedFolderPathChange = { selectedFolderPath = it },
                    folderListState = folderListState,
                    folderSongListState = folderSongListState,
                    songScrollbarColor = songScrollbarColor,
                    songListCoroutineScope = songListCoroutineScope,
                    onPlaySong = { queue, song ->
                        playbackQueue = queue
                        playSong(song)
                    },
                    allSongs = songs,
                    hiddenSongIds = hiddenSongIds,
                    onToggleFolderVisibility = { folderPath ->
                        val folderSongIds: Set<Long> = songs
                            .filter { it.folderPath == folderPath }
                            .map { it.id }
                            .toSet()

                        val allHidden = folderSongIds.isNotEmpty() &&
                                folderSongIds.all { it in hiddenSongIds }

                        hiddenSongIds = if (allHidden) {
                            hiddenSongIds - folderSongIds
                        } else {
                            hiddenSongIds + folderSongIds
                        }

                        saveLibraryVisibilitySettings()
                    },
                    onToggleSongVisibility = { songId ->
                        hiddenSongIds = if (songId in hiddenSongIds) {
                            hiddenSongIds - songId
                        } else {
                            hiddenSongIds + songId
                        }

                        saveLibraryVisibilitySettings()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {

                // ほかのタブは次の工程で実装
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${selectedLibraryTab}タブは次の工程で実装します",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

        } else {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {

                LazyColumn(
                    state = songListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                        // まず通常の曲一覧を描画する
                        drawContent()

                        // 曲の総数と、画面内に見えている項目数を取得
                        val totalItems =
                            songListState.layoutInfo.totalItemsCount

                        val visibleItems =
                            songListState.layoutInfo.visibleItemsInfo.size

                        // スクロールが必要な場合だけバーを表示
                        if (
                            totalItems > 0 &&
                            visibleItems > 0 &&
                            totalItems > visibleItems &&
                            size.height >= 24.dp.toPx()
                        ) {
                            val barWidth = 4.dp.toPx()
                            val minThumbHeight = 24.dp.toPx()

                            val thumbHeight = (
                                    size.height *
                                            visibleItems.toFloat() /
                                            totalItems.toFloat()
                                    ).coerceIn(
                                    minThumbHeight,
                                    size.height
                                )

                            val maxScrollOffset =
                                (size.height - thumbHeight).coerceAtLeast(0f)

                            val maxFirstIndex =
                                (totalItems - visibleItems).coerceAtLeast(1)

                            val scrollProgress =
                                songListState.firstVisibleItemIndex.toFloat() /
                                        maxFirstIndex.toFloat()

                            val thumbTop =
                                maxScrollOffset * scrollProgress

                            drawRoundRect(
                                color = songScrollbarColor,
                                topLeft = androidx.compose.ui.geometry.Offset(
                                    x = size.width - barWidth,
                                    y = thumbTop
                                ),
                                size = androidx.compose.ui.geometry.Size(
                                    width = barWidth,
                                    height = thumbHeight
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    x = barWidth,
                                    y = barWidth
                                )
                            )
                        }
                    }
            ) {
                    items(songsTabVisibleSongs, key = { it.id }) { song ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            // 現在の共通絞り込み結果を再生キューに設定する
                            playbackQueue = songsTabVisibleSongs

// 選択した曲を再生する
                            playSong(song)
                        }
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        song.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodySmall
                    )

                    // 再生回数の表示
                    if (showSongPlayCount) {
                        Text(
                            text = "再生回数：${playCountBySongId[song.id] ?: 0}回",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    // BPMの表示
                    if (showSongBpm) {
                        val bpm = bpmBySongId[song.id]

                        if (bpm != null) {
                            Text(
                                text = "推定BPM：$bpm",
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Text(
                                text = "BPM分析：未分析",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // 音量と音量変化の分析データを取得
                    val averageVolume = averageVolumeBySongId[song.id]
                    val volumeVariation = volumeVariationBySongId[song.id]

                    // 平均音量の表示
                    if (showSongAverageVolume) {
                        if (averageVolume != null) {
                            Text(
                                text = "平均音量：${"%.4f".format(averageVolume)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Text(
                                text = "平均音量：未分析",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // 音量の変化の表示
                    if (showSongVolumeVariation) {
                        if (volumeVariation != null) {
                            Text(
                                text = "音量の変化：${"%.4f".format(volumeVariation)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Text(
                                text = "音量の変化：未分析",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // 音の明るさの表示
                    if (showSongBrightness) {
                        val brightness = brightnessBySongId[song.id]

                        if (brightness != null) {
                            Text(
                                text = "音の明るさ：${"%.1f".format(brightness)} Hz",
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Text(
                                text = "明るさ分析：未分析",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // キーの表示
                    if (showSongKey) {
                        val keyName = effectiveKeyBySongId[song.id]

                        if (!keyName.isNullOrBlank()) {
                            Text(
                                text = "キー：$keyName",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // 雰囲気の推定処理
                    val mood = MoodAnalyzer.analyze(
                        bpm = getEffectiveBpm(song.id),
                        averageVolume = getEffectiveAverageVolume(song.id),
                        volumeVariation = getEffectiveVolumeVariation(song.id),
                        brightnessHz = getEffectiveBrightness(song.id)
                    )

                    // 雰囲気の表示
                    if (showSongMood) {
                        Text(
                            text = "推定した雰囲気：$mood",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (currentSong?.id == song.id) {
                        Text(
                            "再生中",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = {
                            val songId = song.id
                            val newIsFavorite = songId !in favoriteSongIds

                            favoriteSongIds = if (newIsFavorite) {
                                favoriteSongIds + songId
                            } else {
                                favoriteSongIds - songId
                            }

                            val preferences = context.getSharedPreferences(
                                "favorite_data",
                                0
                            )
                            preferences.edit().apply {
                                if (newIsFavorite) {
                                    putBoolean(songId.toString(), true)
                                } else {
                                    remove(songId.toString())
                                }
                                apply()
                            }
                        }
                    ) {
                        Text(
                            if (song.id in favoriteSongIds) {
                                "★ お気に入り解除"
                            } else {
                                "☆ お気に入り登録"
                            }
                        )
                    }
                }

                HorizontalDivider()
            }
        }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(songListState) {
                            detectDragGestures { change, _ ->
                                change.consume()

                                val totalItems =
                                    songListState.layoutInfo.totalItemsCount

                                if (totalItems > 0 && size.height > 0) {
                                    val progress = (
                                            change.position.y / size.height.toFloat()
                                            ).coerceIn(0f, 1f)

                                    val targetIndex = (
                                            progress * (totalItems - 1)
                                            ).toInt()

                                    songListCoroutineScope.launch {
                                        songListState.scrollToItem(targetIndex)
                                    }
                                }
                            }
                        }
                )
        }
        }
        }

            } else if (currentMainPage == "search") {

                // 独立した検索ページ
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "曲を検索",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = songSearchQuery,
                        onValueChange = { newValue ->
                            songSearchQuery = newValue
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("曲名・アーティスト名を検索")
                        },
                        singleLine = true,
                        trailingIcon = {
                            if (songSearchQuery.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        songSearchQuery = ""
                                    }
                                ) {
                                    Text("クリア")
                                }
                            }
                        }
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "${sortedSongs.size} 曲表示中",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(
                            sortedSongs,
                            key = { song -> song.id }
                        ) { song ->

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        playSong(song)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.bodyLarge
                                )

                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            HorizontalDivider()
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            currentMainPage = "library"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("音楽ライブラリに戻る")
                    }
                }

            } else if (currentMainPage == "queue") {

                // 独立した再生キューページ
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "再生キュー",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "${playbackQueue.size} 曲",
                        style = MaterialTheme.typography.bodyMedium
                    )



                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            shuffleFromCurrentSong()
                        },
                        enabled = currentSong != null &&
                                playbackQueue.size >= 2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("再生キューをシャッフル")
                    }

                    Spacer(Modifier.height(8.dp))

                    if (playbackQueue.isEmpty()) {
                        Text("再生キューに曲がありません")
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    queueOverlayBounds = coordinates.boundsInRoot()
                                }
                        ) {
                            LazyColumn(
                                state = queueListState,
                                userScrollEnabled = draggingSongId == null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { offset ->
                                            val viewport = queueViewportBounds

                                            if (viewport != null) {
                                                val rootPosition = Offset(
                                                    x = viewport.left + offset.x,
                                                    y = viewport.top + offset.y
                                                )

                                                val targetSong = playbackQueue.firstOrNull { song ->
                                                    queueItemBounds[song.id]
                                                        ?.contains(rootPosition) == true
                                                }

                                                if (targetSong != null) {
                                                    draggingSongId = targetSong.id
                                                    draggingCenterY = rootPosition.y
                                                }
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (draggingSongId != null) {
                                                change.consume()

                                                val viewport = queueViewportBounds

                                                if (viewport != null) {
                                                    // 指の現在位置を基準にドラッグ位置を更新する
                                                    draggingCenterY = viewport.top + change.position.y
                                                }

                                                //reorderDraggedSongAtPosition()
                                            }
                                        },
                                        onDragEnd = {
                                            reorderDraggedSongAtPosition()
                                            draggingSongId = null
                                        },
                                        onDragCancel = {
                                            draggingSongId = null
                                        }
                                    )
                                }
                                .onGloballyPositioned { coordinates ->
                                    queueViewportBounds = coordinates.boundsInRoot()
                                }
                        ) {
                                itemsIndexed(
                                    items = playbackQueue,
                                    key = { _, song -> song.id }
                                ) { queueIndex, song ->

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coordinates ->
                                            queueItemBounds[song.id] =
                                                coordinates.boundsInRoot()
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                alpha = if (draggingSongId == song.id) {
                                                    0f
                                                } else {
                                                    1f
                                                }
                                            }

                                            .clickable {
                                                if (draggingSongId == null) {
                                                    playSong(song)
                                                }
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "${queueIndex + 1}. ${song.title}",
                                            style = MaterialTheme.typography.bodyLarge
                                        )

                                        Text(
                                            text = song.artist,
                                            style = MaterialTheme.typography.bodySmall
                                        )

                                        if (currentSong?.id == song.id) {
                                            Text(
                                                text = "▶ 再生中",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val newQueue = playbackQueue.filter {
                                                        it.id != song.id
                                                    }

                                                    val playerQueueMatches =
                                                        player.mediaItemCount == playbackQueue.size &&
                                                                queueIndex in 0 until player.mediaItemCount &&
                                                                player.getMediaItemAt(queueIndex).mediaId ==
                                                                song.id.toString()

                                                    playbackQueue = newQueue

                                                    if (playerQueueMatches) {
                                                        player.removeMediaItem(queueIndex)
                                                    } else {
                                                        syncPlayerQueue(newQueue)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("削除")
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()
                            }
                        }
                            // ドラッグ中の曲と曲番号を取得する
// 指の移動による再描画では、キュー内を再検索しない
                            val draggedSongInfo = remember(playbackQueue, draggingSongId) {
                                val index = playbackQueue.indexOfFirst {
                                    it.id == draggingSongId
                                }

                                if (index >= 0) {
                                    index to playbackQueue[index]
                                } else {
                                    null
                                }
                            }

                            val draggedSong = draggedSongInfo?.second
                            val draggedSongIndex = draggedSongInfo?.first ?: -1

// ドラッグ中の曲を一覧とは別に表示する
                            if (draggedSong != null) {
                                val itemBounds = queueItemBounds[draggedSong.id]
                                val overlayBounds = queueOverlayBounds

                                if (itemBounds != null && overlayBounds != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                translationY =
                                                    draggingCenterY -
                                                            overlayBounds.top -
                                                            itemBounds.height / 2f
                                            }
                                            .zIndex(10f)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "${draggedSongIndex + 1}. ${draggedSong.title}",
                                            style = MaterialTheme.typography.bodyLarge
                                        )

                                        Text(
                                            text = draggedSong.artist,
                                            style = MaterialTheme.typography.bodySmall
                                        )

                                        if (currentSong?.id == draggedSong.id) {
                                            Text(
                                                text = "▶ 再生中",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }


                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            currentMainPage = "library"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("音楽ライブラリに戻る")
                    }
                }
            }

            // 画面下部のミニプレイヤー
            HorizontalDivider()

            MiniPlayerContent(
                currentSong = currentSong,
                isPlayerPlaying = isPlayerPlaying,
                onOpenFullPlayer = {
                    showFullPlayer = true
                },
                onPrevious = {
                    if (!permissionGranted) {
                        permissionLauncher.launch(permission)
                    } else {
                        playPrevious()
                    }
                },
                onTogglePlayback = {
                    if (!permissionGranted) {
                        permissionLauncher.launch(permission)
                    } else if (player.isPlaying) {
                        player.pause()
                        status = "一時停止しました"
                    } else if (currentSong != null) {
                        player.play()
                        status = "再生中：${currentSong!!.title}"
                    } else {
                        songs.firstOrNull()?.let {
                            playSong(it)
                        }
                    }
                },
                onNext = {
                    if (!permissionGranted) {
                        permissionLauncher.launch(permission)
                    } else {
                        playNext()
                    }
                }
            )

            val configuration = LocalConfiguration.current
            val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

        // 詳細な再生画面
        if (showFullPlayer) {
            Dialog(
                onDismissRequest = {
                    showFullPlayer = false
                },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false
                )
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            var totalVerticalDrag = 0f

                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalVerticalDrag += dragAmount
                                },
                                onDragEnd = {
                                    if (totalVerticalDrag > 100f) {
                                        showFullPlayer = false
                                    }

                                    totalVerticalDrag = 0f
                                },
                                onDragCancel = {
                                    totalVerticalDrag = 0f
                                }
                            )
                        },
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(showFullPlayer, currentSong?.id) {
                                var totalDrag = 0f
                                var isCenterSwipe = false

                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        totalDrag = 0f

                                        // 左右のサイドパネル判定領域を除外する
                                        val edgeWidth = 24.dp.toPx()

                                        isCenterSwipe =
                                            offset.x > edgeWidth &&
                                                    offset.x < size.width - edgeWidth
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (isCenterSwipe) {
                                            change.consume()
                                            totalDrag += dragAmount
                                        }
                                    },
                                    onDragEnd = {
                                        if (isCenterSwipe) {
                                            if (totalDrag < -80f) {
                                                // 左へスワイプ：次の曲
                                                if (permissionGranted) {
                                                    playNext()
                                                } else {
                                                    permissionLauncher.launch(permission)
                                                }
                                            } else if (totalDrag > 80f) {
                                                // 右へスワイプ：前の曲
                                                if (permissionGranted) {
                                                    playPrevious()
                                                } else {
                                                    permissionLauncher.launch(permission)
                                                }
                                            }
                                        }

                                        totalDrag = 0f
                                        isCenterSwipe = false
                                    },
                                    onDragCancel = {
                                        totalDrag = 0f
                                        isCenterSwipe = false
                                    }
                                )
                            }
                    ) {
                        // 詳細画面の左端から右へスワイプしてサイドパネルを開く
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(24.dp)
                                .fillMaxHeight()
                                .pointerInput(showFullPlayer) {
                                    var totalDrag = 0f

                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDrag += dragAmount
                                        },
                                        onDragEnd = {
                                            if (totalDrag > 80f) {
                                                openLeftPanel()
                                            }
                                            totalDrag = 0f
                                        },
                                        onDragCancel = {
                                            totalDrag = 0f
                                        }
                                    )
                                }
                        )

                        // 詳細画面の右端から左へスワイプして右サイドパネルを開く
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(24.dp)
                                .fillMaxHeight()
                                .pointerInput(showFullPlayer) {
                                    var totalDrag = 0f

                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDrag += dragAmount
                                        },
                                        onDragEnd = {
                                            if (totalDrag < -80f) {
                                                openRightPanel()
                                            }
                                            totalDrag = 0f
                                        },
                                        onDragCancel = {
                                            totalDrag = 0f
                                        }
                                    )
                                }
                        )

                        // ビジュアライザーの描画領域
                        // 現段階では背景を透明にし、既存の画面表示を維持する
                        VisualizerContent(
                            showVisualizer = showVisualizer,
                            visualizerWaveform = visualizerWaveform,
                            visualizerFft = visualizerFft,
                            visualizerSamplingRateHz = visualizerSamplingRateHz,
                            visualizerStyle = visualizerStyle
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                        // 上部：閉じるボタンと楽曲情報編集ボタン
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    showFullPlayer = false
                                }
                            ) {
                                Text("✕ 閉じる")
                            }

                            TextButton(
                                onClick = {
                                    currentSong?.let { song ->
                                        // 編集対象の曲をここで固定する
                                        editingSongId = song.id

                                        // 保存済みのジャケット写真を読み込む
                                        editCoverUri = context
                                            .getSharedPreferences(
                                                "custom_cover_data", 0
                                            )
                                            .getString(
                                                song.id.toString(),
                                                null
                                            )
                                            ?.let { Uri.parse(it) }

                                        editSongTitle = song.title
                                        editSongArtist = song.artist
                                        // BPM：分析値を3段階に分類
                                        editBpmText =
                                            context.getSharedPreferences(
                                                "manual_analysis_overrides", 0
                                            ).getString("${song.id}_bpm", "")
                                                ?.takeIf { it.isNotBlank() }
                                                ?: when (val bpm = bpmBySongId[song.id]) {
                                                    null -> ""
                                                    in 120..Int.MAX_VALUE -> "速め"
                                                    in Int.MIN_VALUE..85 -> "遅め"
                                                    else -> "普通"
                                                }

// 明るさ：2000 Hz、3500 Hzを境界に分類
                                        editBrightnessHzText =
                                            context.getSharedPreferences(
                                                "manual_analysis_overrides", 0
                                            ).getString("${song.id}_brightness", "")
                                                ?.takeIf { it.isNotBlank() }
                                                ?: when (val hz = brightnessBySongId[song.id]) {
                                                    null -> ""
                                                    in 0f..2000f -> "暗め"
                                                    in 2000.0001f..3499.9999f -> "普通"
                                                    else -> "明るめ"
                                                }

// 平均音量：既存の基準で分類
                                        editAverageVolumeText =
                                            context.getSharedPreferences(
                                                "manual_analysis_overrides", 0
                                            ).getString("${song.id}_averageVolume", "")
                                                ?.takeIf { it.isNotBlank() }
                                                ?: when (val volume = averageVolumeBySongId[song.id]) {
                                                    null -> ""
                                                    in 0f..0.18f -> "小さめ"
                                                    in 0.220001f..Float.MAX_VALUE -> "大きめ"
                                                    else -> "中"
                                                }

// 音量変化：既存の基準で分類
                                        editVolumeVariationText =
                                            context.getSharedPreferences(
                                                "manual_analysis_overrides", 0
                                            ).getString("${song.id}_volumeVariation", "")
                                                ?.takeIf { it.isNotBlank() }
                                                ?: when (val variation = volumeVariationBySongId[song.id]) {
                                                    null -> ""
                                                    in 0f..0.060f -> "小さめ"
                                                    in 0.075001f..Float.MAX_VALUE -> "大きめ"
                                                    else -> "中"
                                                }

                                        // 手動編集したキーがあれば優先し、なければ自動分析結果を使う
                                        editSongKey =
                                            context.getSharedPreferences("manual_key_overrides", 0)
                                                .getString(song.id.toString(), null)
                                                ?.takeIf { it.isNotBlank() }
                                                ?: keyBySongId[song.id]
                                                        ?: ""

// キー選択ボックスを閉じた状態にする
                                        editSongKeyMenuExpanded = false

                                        showQueuePanel = false
                                        showSongInfoEditor = true
                                    }
                                }
                            ) {
                                Text("✎ 編集")
                            }
                        }

                        // 中央：アルバムアートの表示領域と楽曲情報
                        Column(

                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {

                            FullPlayerArtworkContent(
                                currentSong = currentSong,
                                coverArtRefreshKey = coverArtRefreshKey,
                                isLandscape = isLandscape
                            )


// プレイリスト選択ダイアログ
                            PlaylistSelectionDialog(
                                songToAddToPlaylistId = songToAddToPlaylistId,
                                playlists = playlists,
                                onDismiss = {
                                    songToAddToPlaylistId = null
                                },
                                onCreatePlaylist = {
                                    songToCreatePlaylistWithId = songToAddToPlaylistId
                                    songToAddToPlaylistId = null
                                    playerPlaylistName = ""
                                    showCreatePlaylistFromPlayer = true
                                },
                                onSelectPlaylist = { playlist ->
                                    val targetSongId = songToAddToPlaylistId

                                    if (targetSongId != null) {
                                        val alreadyExists =
                                            targetSongId in playlist.songIds

                                        val updatedPlaylist =
                                            playlist.copy(
                                                songIds = (
                                                        playlist.songIds + targetSongId
                                                        ).distinct()
                                            )

                                        savePlaylists(
                                            playlists.map { existingPlaylist ->
                                                if (
                                                    existingPlaylist.name == playlist.name
                                                ) {
                                                    updatedPlaylist
                                                } else {
                                                    existingPlaylist
                                                }
                                            }
                                        )

                                        status =
                                            if (alreadyExists) {
                                                "この曲は登録済みです"
                                            } else {
                                                "プレイリストに追加しました"
                                            }
                                    }

                                    songToAddToPlaylistId = null
                                }
                            )
                        }

                            // 詳細プレイヤーからの新規プレイリスト作成ダイアログ
                            if (showCreatePlaylistFromPlayer) {
                                val trimmedName = playerPlaylistName.trim()

                                val isDuplicateName = playlists.any {
                                    it.name.equals(trimmedName, ignoreCase = true)
                                }

                                AlertDialog(
                                    onDismissRequest = {
                                        showCreatePlaylistFromPlayer = false
                                        songToCreatePlaylistWithId = null
                                        playerPlaylistName = ""
                                    },
                                    title = {
                                        Text("新しいプレイリストを作成")
                                    },
                                    text = {
                                        Column {
                                            OutlinedTextField(
                                                value = playerPlaylistName,
                                                onValueChange = {
                                                    playerPlaylistName = it
                                                },
                                                label = {
                                                    Text("プレイリスト名")
                                                },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            if (trimmedName.isNotEmpty() && isDuplicateName) {
                                                Spacer(
                                                    modifier = Modifier.height(8.dp)
                                                )

                                                Text(
                                                    text = "同じ名前のプレイリストが既にあります。",
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(
                                            enabled = trimmedName.isNotEmpty() &&
                                                    !isDuplicateName &&
                                                    songToCreatePlaylistWithId != null,
                                            onClick = {
                                                val name = playerPlaylistName.trim()
                                                val songId = songToCreatePlaylistWithId

                                                if (
                                                    name.isNotEmpty() &&
                                                    playlists.none {
                                                        it.name.equals(name, ignoreCase = true)
                                                    } &&
                                                    songId != null
                                                ) {
                                                    val newPlaylist = MusicPlaylist(
                                                        name = name,
                                                        songIds = listOf(songId)
                                                    )

                                                    savePlaylists(
                                                        playlists + newPlaylist
                                                    )

                                                    status =
                                                        "プレイリストを作成して曲を追加しました"

                                                    showCreatePlaylistFromPlayer = false
                                                    songToCreatePlaylistWithId = null
                                                    playerPlaylistName = ""
                                                }
                                            }
                                        ) {
                                            Text("作成")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = {
                                                showCreatePlaylistFromPlayer = false
                                                songToCreatePlaylistWithId = null
                                                playerPlaylistName = ""
                                            }
                                        ) {
                                            Text("キャンセル")
                                        }
                                    }
                                )
                            }

                        // 再生位置と曲の長さ
                            FullPlayerSeekBarContent(
                                currentPosition = currentPosition,
                                duration = duration,
                                currentPositionText = formatTime(currentPosition),
                                durationText = formatTime(duration),
                                isLandscape = isLandscape,
                                canSeek = currentSong != null,
                                onSeek = { newPosition ->
                                    currentPosition = newPosition
                                    player.seekTo(newPosition)
                                }
                            )

                            FullPlayerControlsContent(
                                currentSong = currentSong,
                                isPlaying = player.isPlaying,
                                playbackMode = playbackMode,
                                onShuffle = {
                                    shuffleFromCurrentSong()
                                },
                                onPrevious = {
                                    if (!permissionGranted) {
                                        permissionLauncher.launch(permission)
                                    } else {
                                        playPrevious()
                                    }
                                },
                                onTogglePlayback = {
                                    if (!permissionGranted) {
                                        permissionLauncher.launch(permission)
                                    } else if (player.isPlaying) {
                                        player.pause()
                                        status = "一時停止しました"
                                    } else if (currentSong != null) {
                                        player.play()
                                        status = "再生中：${currentSong!!.title}"
                                    } else {
                                        songs.firstOrNull()?.let {
                                            playSong(it)
                                        }
                                    }
                                },
                                onNext = {
                                    if (!permissionGranted) {
                                        permissionLauncher.launch(permission)
                                    } else {
                                        playNext()
                                    }
                                },
                                onPlaybackModeClick = {
                                    playbackMode = when (playbackMode) {
                                        "通常再生" -> "1曲リピート"
                                        "1曲リピート" -> "リピートなし"
                                        else -> "通常再生"
                                    }
                                    status = "再生モード：$playbackMode"
                                }
                            )

                            Spacer(
                                modifier = Modifier.height(if (isLandscape) 0.dp else 4.dp)
                            )

// お気に入り・プレイリスト追加ボタン
                            FullPlayerFavoriteContent(
                                currentSong = currentSong,
                                isFavorite = currentSong?.let { it.id in favoriteSongIds } == true,
                                onToggleFavorite = {
                                    currentSong?.let { song ->
                                        val songId = song.id
                                        val newIsFavorite = songId !in favoriteSongIds

                                        favoriteSongIds =
                                            if (newIsFavorite) {
                                                favoriteSongIds + songId
                                            } else {
                                                favoriteSongIds - songId
                                            }

                                        val preferences =
                                            context.getSharedPreferences(
                                                "favorite_data",
                                                0
                                            )

                                        preferences.edit().apply {
                                            if (newIsFavorite) {
                                                putBoolean(songId.toString(), true)
                                            } else {
                                                remove(songId.toString())
                                            }
                                            apply()
                                        }
                                    }
                                },
                                onAddToPlaylist = {
                                    currentSong?.let { song ->
                                        songToAddToPlaylistId = song.id
                                    }
                                }
                            )


                            Spacer(
                                modifier = Modifier.height(if (isLandscape) 0.dp else 8.dp)
                            )

                        // 最下部：タップまたは上スワイプで再生キューを開閉
                        OutlinedButton(
                            onClick = {
                                showQueuePanel = !showQueuePanel
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    var totalDrag = 0f

                                    detectVerticalDragGestures(
                                        onVerticalDrag = { _, dragAmount ->
                                            totalDrag += dragAmount
                                        },
                                        onDragEnd = {
                                            if (totalDrag < -60f) {
                                                showQueuePanel = true
                                            }
                                            totalDrag = 0f
                                        },
                                        onDragCancel = {
                                            totalDrag = 0f
                                        }
                                    )
                                }
                        ) {
                            Text("☷ 再生キュー（${playbackQueue.size}曲）")
                        }
                    }
                }
            }
        }

            val resetSongInfoEditor = {
                editingSongId?.let { songId ->
                    // 手動設定した分類だけを初期化する
                    val manualPreferences =
                        context.getSharedPreferences(
                            "manual_analysis_overrides", 0
                        )

                    manualPreferences.edit()
                        .remove("${songId}_bpm")
                        .remove("${songId}_brightness")
                        .remove("${songId}_averageVolume")
                        .remove("${songId}_volumeVariation")
                        .apply()

                    // 手動編集したキーも初期化する
                    context.getSharedPreferences(
                        "manual_key_overrides", 0
                    ).edit()
                        .remove(songId.toString())
                        .apply()

                    // アプリ内の手動編集データも初期化する
                    manualKeyOverrides =
                        manualKeyOverrides - songId
                }

                // 編集画面を閉じる
                showSongInfoEditor = false
            }

            val saveSongInfoEditor = {
                editingSongId?.let { songId ->

                    // 編集した曲名・アーティスト名を保存する
                    val songInfoPreferences =
                        context.getSharedPreferences(
                            "song_info_overrides", 0
                        )

                    songInfoPreferences.edit().apply {
                        putString("${songId}_title", editSongTitle)
                        putString("${songId}_artist", editSongArtist)
                    }.apply()

                    // ジャケット写真の保存・削除
                    val coverPreferences = context.getSharedPreferences(
                        "custom_cover_data", 0
                    )

                    if (editCoverRemoved) {
                        coverPreferences.edit()
                            .remove(songId.toString())
                            .apply()
                    } else {
                        editCoverUri?.let { coverUri ->
                            coverPreferences.edit()
                                .putString(songId.toString(), coverUri.toString())
                                .apply()
                        }
                    }

                    // 保存した曲情報をアプリ内の各データへ即時反映する
                    val updatedSong = songs
                        .firstOrNull { it.id == songId }
                        ?.copy(
                            title = editSongTitle,
                            artist = editSongArtist
                        )
                        ?: currentSong
                            ?.takeIf { it.id == songId }
                            ?.copy(
                                title = editSongTitle,
                                artist = editSongArtist
                            )

                    if (updatedSong != null) {
                        songs = songs.map { song ->
                            if (song.id == songId) updatedSong else song
                        }

                        if (currentSong?.id == songId) {
                            currentSong = updatedSong
                        }

                        playbackQueue = playbackQueue.map { song ->
                            if (song.id == songId) updatedSong else song
                        }

                        aiCandidateSongs = aiCandidateSongs?.map { song ->
                            if (song.id == songId) updatedSong else song
                        }

                        aiSelectedSongs = aiSelectedSongs.map { song ->
                            if (song.id == songId) updatedSong else song
                        }

                        // Media3側の再生キューのメタデータを更新する
// 現在再生中の曲も含めて更新する
                        for (index in 0 until player.mediaItemCount) {
                            val mediaItem = player.getMediaItemAt(index)

                            if (mediaItem.mediaId == updatedSong.id.toString()) {
                                player.replaceMediaItem(
                                    index,
                                    createQueueMediaItem(updatedSong)
                                )
                            }
                        }
                    }

                    // 手動で設定した分類を別途保存する
                    val manualPreferences =
                        context.getSharedPreferences(
                            "manual_analysis_overrides", 0
                        )

                    manualPreferences.edit().apply {
                        if (editBpmText.isNotBlank()) {
                            putString("${songId}_bpm", editBpmText)
                        }

                        if (editBrightnessHzText.isNotBlank()) {
                            putString("${songId}_brightness", editBrightnessHzText)
                        }

                        if (editAverageVolumeText.isNotBlank()) {
                            putString("${songId}_averageVolume", editAverageVolumeText)
                        }

                        if (editVolumeVariationText.isNotBlank()) {
                            putString("${songId}_volumeVariation", editVolumeVariationText)
                        }
                    }.apply()

                    // 手動編集したキーを自動分析結果とは別に保存する
                    val manualKeyPreferences =
                        context.getSharedPreferences(
                            "manual_key_overrides", 0
                        )

                    if (editSongKey.isNotBlank()) {
                        manualKeyPreferences.edit()
                            .putString(songId.toString(), editSongKey)
                            .apply()

                        manualKeyOverrides =
                            manualKeyOverrides + (songId to editSongKey)
                    } else {
                        manualKeyPreferences.edit()
                            .remove(songId.toString())
                            .apply()

                        manualKeyOverrides =
                            manualKeyOverrides - songId
                    }



                    // 詳細画面のジャケット写真を即時更新する
                    coverArtRefreshKey++

                    showSongInfoEditor = false
                    editCoverUri = null
                }
            }

            if (showFullPlayer && showSongInfoEditor) {
                SongInfoEditorDialog(
                    editCoverUri = editCoverUri,
                    onEditCoverUriChange = { editCoverUri = it },
                    editCoverRemoved = editCoverRemoved,
                    onEditCoverRemovedChange = { editCoverRemoved = it },

                    editSongTitle = editSongTitle,
                    onEditSongTitleChange = { editSongTitle = it },
                    editSongArtist = editSongArtist,
                    onEditSongArtistChange = { editSongArtist = it },

                    editBpmText = editBpmText,
                    onEditBpmTextChange = { editBpmText = it },
                    editBrightnessHzText = editBrightnessHzText,
                    onEditBrightnessHzTextChange = { editBrightnessHzText = it },
                    editAverageVolumeText = editAverageVolumeText,
                    onEditAverageVolumeTextChange = { editAverageVolumeText = it },
                    editVolumeVariationText = editVolumeVariationText,
                    onEditVolumeVariationTextChange = { editVolumeVariationText = it },

                    editSongKey = editSongKey,
                    onEditSongKeyChange = { editSongKey = it },
                    editSongKeyMenuExpanded = editSongKeyMenuExpanded,
                    onEditSongKeyMenuExpandedChange = {
                        editSongKeyMenuExpanded = it
                    },

                    onSelectCover = {
                        coverImagePicker.launch(arrayOf("image/*"))
                    },
                    onDismiss = {
                        editCoverUri = null
                        showSongInfoEditor = false
                    },
                    onReset = {
                        resetSongInfoEditor()
                    },
                    onSave = {
                        saveSongInfoEditor()
                    }
                )
            }

        // 詳細な再生画面内の再生キューパネル
        if (showFullPlayer && showQueuePanel) {
            Dialog(
                onDismissRequest = {
                    showQueuePanel = false
                },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.8f),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        DetailQueuePanelContent(
                            playbackQueue = playbackQueue,
                            currentSong = currentSong,
                            onClose = {
                                showQueuePanel = false
                            },
                            onShuffle = {
                                shuffleFromCurrentSong()
                            }
                        ) {
                            DetailQueueListContent(
                                detailQueueViewportBounds = detailQueueViewportBounds,
                                playbackQueue = playbackQueue,
                                currentSong = currentSong,
                                detailQueueListState = detailQueueListState,
                                modifier = Modifier.weight(1f),
                                detailQueueDraggingSongId = detailQueueDraggingSongId,
                                detailQueueDraggingCenterY = detailQueueDraggingCenterY,
                                detailQueueItemBounds = detailQueueItemBounds,
                                detailQueueOverlayBounds = detailQueueOverlayBounds,
                                onViewportBoundsChange = { bounds ->
                                    detailQueueViewportBounds = bounds
                                },
                                onOverlayBoundsChange = { bounds ->
                                    detailQueueOverlayBounds = bounds
                                },
                                onItemBoundsChange = { songId, bounds ->
                                    detailQueueItemBounds[songId] = bounds
                                },
                                onDragStart = { x, y ->
                                    val viewport = detailQueueViewportBounds

                                    if (viewport != null) {
                                        val rootPosition = Offset(
                                            x = viewport.left + x,
                                            y = viewport.top + y
                                        )

                                        val targetSong = latestDetailPlaybackQueue.firstOrNull { song ->
                                            detailQueueItemBounds[song.id]
                                                ?.contains(rootPosition) == true
                                        }

                                        if (targetSong != null) {
                                            detailQueueDraggingSongId = targetSong.id
                                            detailQueueDraggingCenterY = rootPosition.y
                                        }
                                    }
                                },
                                onDragMove = { y ->
                                    if (detailQueueDraggingSongId != null) {
                                        val viewport = detailQueueViewportBounds
                                        if (viewport != null) {
                                            detailQueueDraggingCenterY = viewport.top + y
                                            android.util.Log.d(
                                                "DetailQueue",
                                                "DragMove: y=$detailQueueDraggingCenterY"
                                            )
                                        }
                                    }
                                },
                                onDragEnd = {
                                    android.util.Log.d(
                                        "DetailQueue",
                                        "DragEnd: id=$detailQueueDraggingSongId, y=$detailQueueDraggingCenterY"
                                    )

                                    reorderDetailDraggedSongAtPosition()

                                    android.util.Log.d(
                                        "DetailQueue",
                                        "After reorder: ${playbackQueue.map { it.title }}"
                                    )

                                    detailQueueDraggingSongId = null
                                },
                                onDragCancel = {
                                    detailQueueDraggingSongId = null
                                },
                                onPlaySong = { song ->
                                    playSong(song)
                                    showQueuePanel = false
                                },
                                onRemoveSong = { queueIndex, song ->
                                    val newQueue = playbackQueue.filter {
                                        it.id != song.id
                                    }

                                    val playerQueueMatches =
                                        player.mediaItemCount == playbackQueue.size &&
                                                queueIndex in 0 until player.mediaItemCount &&
                                                player.getMediaItemAt(queueIndex).mediaId == song.id.toString()

                                    playbackQueue = newQueue

                                    if (playerQueueMatches) {
                                        player.removeMediaItem(queueIndex)
                                    } else {
                                        syncPlayerQueue(newQueue)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        }
        }


        // 個別BPM分析の処理
        val onAnalyzeBpm: () -> Unit = {
            val song = currentSong

            if (song == null) {
                bpmResult = "先に分析したい曲を選んでください"
            } else if (!isAnalyzing) {
                coroutineScope.launch {
                    isAnalyzing = true
                    bpmResult = "BPMを分析しています..."

                    try {
                        val result = analyzeSongBpm(song)

                        bpmResult = result.message

                        if (result.bpm != null) {
                            bpmBySongId =
                                bpmBySongId + (song.id to result.bpm)

                            context.getSharedPreferences(
                                "bpm_data",
                                0
                            ).edit()
                                .putInt(
                                    song.id.toString(),
                                    result.bpm
                                )
                                .apply()
                        }
                    } catch (e: Exception) {
                        bpmResult = "分析に失敗しました"
                    } finally {
                        isAnalyzing = false
                    }
                }
            }
        }

        // 全曲BPM分析の処理
        val onAnalyzeAllBpm: () -> Unit = {
            if (songs.isEmpty()) {
                batchBpmResult = "分析できる曲がありません"
            } else if (!isAnalyzing) {
                coroutineScope.launch {
                    isAnalyzing = true

                    var successCount = 0
                    var failedCount = 0

                    try {
                        val targets = songs.filter {
                            it.id !in bpmBySongId
                        }

                        if (targets.isEmpty()) {
                            batchBpmResult =
                                "すべての曲がBPM分析済みです"
                        } else {
                            for ((index, song) in targets.withIndex()) {
                                batchBpmResult =
                                    "全曲BPM分析中：${index + 1}/${targets.size}曲\n${song.title}"

                                try {
                                    val result = analyzeSongBpm(song)

                                    if (result.bpm != null) {
                                        bpmBySongId =
                                            bpmBySongId + (song.id to result.bpm)

                                        context.getSharedPreferences(
                                            "bpm_data",
                                            0
                                        ).edit()
                                            .putInt(
                                                song.id.toString(),
                                                result.bpm
                                            )
                                            .apply()

                                        successCount++
                                    } else {
                                        failedCount++
                                    }
                                } catch (e: Exception) {
                                    failedCount++
                                }
                            }

                            batchBpmResult =
                                "全曲BPM分析完了\n" +
                                        "成功：${successCount}曲\n" +
                                        "失敗：${failedCount}曲"
                        }
                    } catch (e: Exception) {
                        batchBpmResult =
                            "全曲BPM分析に失敗しました"
                    } finally {
                        isAnalyzing = false
                    }
                }
            }
        }

        // 個別音量分析の処理
        val onAnalyzeVolume: () -> Unit = {
            val song = currentSong

            if (song == null) {
                volumeResult = "先に分析したい曲を選んでください"
            } else if (!isVolumeAnalyzing) {
                coroutineScope.launch {
                    isVolumeAnalyzing = true
                    volumeResult = "音量を分析しています..."

                    try {
                        val result = analyzeSongVolume(song)

                        if (result == null) {
                            volumeResult = "音声を読み取れませんでした"
                        } else {
                            volumeResult = """
                        平均音量：${"%.4f".format(result.averageVolume)}
                        音量の変化：${"%.4f".format(result.volumeVariation)}
                    """.trimIndent()

                            // 画面上の状態を更新
                            averageVolumeBySongId =
                                averageVolumeBySongId +
                                        (song.id to result.averageVolume)

                            volumeVariationBySongId =
                                volumeVariationBySongId +
                                        (song.id to result.volumeVariation)

                            // 曲ごとの分析結果を保存
                            context.getSharedPreferences(
                                "volume_data",
                                0
                            ).edit()
                                .putFloat(
                                    "${song.id}_average",
                                    result.averageVolume
                                )
                                .putFloat(
                                    "${song.id}_variation",
                                    result.volumeVariation
                                )
                                .apply()
                        }
                    } catch (e: Exception) {
                        volumeResult = "音量分析に失敗しました"
                    } finally {
                        isVolumeAnalyzing = false
                    }
                }
            }
        }

        // 全曲音量分析の処理
        val onAnalyzeAllVolume: () -> Unit = {
            if (songs.isEmpty()) {
                batchVolumeResult = "分析できる曲がありません"
            } else if (!isVolumeAnalyzing) {
                coroutineScope.launch {
                    isVolumeAnalyzing = true

                    var successCount = 0
                    var failedCount = 0

                    try {
                        val targets = songs.filter {
                            it.id !in averageVolumeBySongId ||
                                    it.id !in volumeVariationBySongId
                        }

                        if (targets.isEmpty()) {
                            batchVolumeResult =
                                "すべての曲が音量分析済みです"
                        } else {
                            for ((index, song) in targets.withIndex()) {
                                batchVolumeResult =
                                    "全曲音量分析中：${index + 1}/${targets.size}曲\n${song.title}"

                                try {
                                    val result = analyzeSongVolume(song)

                                    if (result != null) {
                                        averageVolumeBySongId =
                                            averageVolumeBySongId +
                                                    (song.id to result.averageVolume)

                                        volumeVariationBySongId =
                                            volumeVariationBySongId +
                                                    (song.id to result.volumeVariation)

                                        context.getSharedPreferences(
                                            "volume_data",
                                            0
                                        ).edit()
                                            .putFloat(
                                                "${song.id}_average",
                                                result.averageVolume
                                            )
                                            .putFloat(
                                                "${song.id}_variation",
                                                result.volumeVariation
                                            )
                                            .apply()

                                        successCount++
                                    } else {
                                        failedCount++
                                    }
                                } catch (e: Exception) {
                                    failedCount++
                                }
                            }

                            batchVolumeResult =
                                "全曲音量分析完了\n" +
                                        "成功：${successCount}曲\n" +
                                        "失敗：${failedCount}曲"
                        }
                    } catch (e: Exception) {
                        batchVolumeResult =
                            "全曲音量分析に失敗しました"
                    } finally {
                        isVolumeAnalyzing = false
                    }
                }
            }
        }

        // 個別明るさ分析の処理
        val onAnalyzeBrightness: () -> Unit = {
            val song = currentSong

            if (song == null) {
                brightnessResult = "先に分析したい曲を選んでください"
            } else if (!isBrightnessAnalyzing) {
                coroutineScope.launch {
                    isBrightnessAnalyzing = true
                    brightnessResult = "明るさを分析しています..."

                    try {
                        val result = analyzeSongBrightness(song)

                        if (result == null) {
                            brightnessResult = "明るさを分析できませんでした"
                        } else {
                            brightnessResult =
                                "音の明るさ（スペクトル重心）：${"%.1f".format(result.spectralCentroidHz)} Hz"

                            // 画面上の状態を更新
                            brightnessBySongId =
                                brightnessBySongId +
                                        (song.id to result.spectralCentroidHz)

                            // 曲ごとの分析結果を保存
                            context.getSharedPreferences(
                                "brightness_data",
                                0
                            ).edit()
                                .putFloat(
                                    song.id.toString(),
                                    result.spectralCentroidHz
                                )
                                .apply()
                        }
                    } catch (e: Exception) {
                        brightnessResult = "明るさ分析に失敗しました"
                    } finally {
                        isBrightnessAnalyzing = false
                    }
                }
            }
        }

        // 全曲明るさ分析の処理
        val onAnalyzeAllBrightness: () -> Unit = {
            if (songs.isEmpty()) {
                batchBrightnessResult = "分析できる曲がありません"
            } else if (!isBrightnessAnalyzing) {
                coroutineScope.launch {
                    isBrightnessAnalyzing = true

                    var successCount = 0
                    var failedCount = 0

                    try {
                        val targets = songs.filter {
                            it.id !in brightnessBySongId
                        }

                        if (targets.isEmpty()) {
                            batchBrightnessResult =
                                "すべての曲が明るさ分析済みです"
                        } else {
                            for ((index, song) in targets.withIndex()) {
                                batchBrightnessResult =
                                    "全曲明るさ分析中：${index + 1}/${targets.size}曲\n${song.title}"

                                try {
                                    val result = analyzeSongBrightness(song)

                                    if (result != null) {
                                        brightnessBySongId =
                                            brightnessBySongId +
                                                    (song.id to result.spectralCentroidHz)

                                        context.getSharedPreferences(
                                            "brightness_data",
                                            0
                                        ).edit()
                                            .putFloat(
                                                song.id.toString(),
                                                result.spectralCentroidHz
                                            )
                                            .apply()

                                        successCount++
                                    } else {
                                        failedCount++
                                    }
                                } catch (e: Exception) {
                                    failedCount++
                                }
                            }

                            batchBrightnessResult =
                                "全曲明るさ分析完了\n" +
                                        "成功：${successCount}曲\n" +
                                        "失敗：${failedCount}曲"
                        }
                    } catch (e: Exception) {
                        batchBrightnessResult =
                            "全曲明るさ分析に失敗しました"
                    } finally {
                        isBrightnessAnalyzing = false
                    }
                }
            }
        }

        // 現在再生中の1曲だけをキー分析する処理
        val onAnalyzeCurrentKey: () -> Unit = {
            val song = currentSong

            if (song == null) {
                keyAnalysisStatus = "再生中の曲がありません"
            } else if (!isKeyAnalyzing) {
                coroutineScope.launch {
                    isKeyAnalyzing = true
                    keyAnalysisStatus =
                        "キー分析中：${song.title}"

                    try {
                        val result = analyzeSongKey(song)

                        if (
                            result != null &&
                            result.name.isNotBlank()
                        ) {
                            // 画面上の自動分析結果を更新
                            keyBySongId =
                                keyBySongId + (song.id to result.name)

                            // 自動分析結果を端末内に保存
                            context.getSharedPreferences(
                                "key_data",
                                0
                            ).edit()
                                .putString(
                                    song.id.toString(),
                                    result.name
                                )
                                .apply()

                            keyAnalysisStatus =
                                "キー分析完了：${song.title} / ${result.name}"
                        } else {
                            keyAnalysisStatus =
                                "キー分析に失敗しました：${song.title}"
                        }
                    } catch (e: Exception) {
                        keyAnalysisStatus =
                            "キー分析に失敗しました：${song.title}"
                    } finally {
                        isKeyAnalyzing = false
                    }
                }
            }
        }


        // 全曲キー分析の処理
        val onAnalyzeAllKeys: () -> Unit = {
            if (songs.isEmpty()) {
                keyAnalysisStatus = "分析できる曲がありません"
            } else if (!isKeyAnalyzing) {
                coroutineScope.launch {
                    isKeyAnalyzing = true

                    var successCount = 0
                    var failedCount = 0

                    try {
                        // キーが未分析の曲だけを対象にする
                        val targets = songs.filter {
                            keyBySongId[it.id].isNullOrBlank()
                        }

                        if (targets.isEmpty()) {
                            keyAnalysisStatus =
                                "すべての曲がキー分析済みです"
                        } else {
                            for ((index, song) in targets.withIndex()) {
                                keyAnalysisStatus =
                                    "全曲キー分析中：${index + 1}/${targets.size}曲\n${song.title}"

                                try {
                                    val result = analyzeSongKey(song)

                                    if (
                                        result != null &&
                                        result.name.isNotBlank()
                                    ) {
                                        // 画面上の状態を更新
                                        keyBySongId =
                                            keyBySongId + (song.id to result.name)

                                        // 分析結果を端末内に保存
                                        context.getSharedPreferences(
                                            "key_data",
                                            0
                                        ).edit()
                                            .putString(
                                                song.id.toString(),
                                                result.name
                                            )
                                            .apply()

                                        successCount++
                                    } else {
                                        failedCount++
                                    }
                                } catch (e: Exception) {
                                    failedCount++
                                }
                            }

                            keyAnalysisStatus =
                                "全曲キー分析完了\n" +
                                        "成功：${successCount}曲\n" +
                                        "失敗：${failedCount}曲"
                        }
                    } catch (e: Exception) {
                        keyAnalysisStatus =
                            "全曲キー分析に失敗しました"
                    } finally {
                        isKeyAnalyzing = false
                    }
                }
            }
        }

        @Composable
        fun LeftPanelFilterContent(
            showFilterSettings: Boolean
        ) {
            if (showFilterSettings) {
                if (showFilterSettings) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()

                    ) {
                        AiSelectionContent(
                            naturalLanguageRequest = naturalLanguageRequest,
                            onNaturalLanguageRequestChange = {
                                naturalLanguageRequest = it
                            },
                            onAiSelectionClick = {
                                coroutineScope.launch {
                                    bpmCandidateResponse =
                                        "AIが4つの選曲条件を判定しています..."

                                    try {
                                        val result = processAiSelection(
                                            request = naturalLanguageRequest,
                                            songs = songs,
                                            getEffectiveBpm = ::getEffectiveBpm,
                                            getEffectiveVolumeVariation = ::getEffectiveVolumeVariation,
                                            getEffectiveBrightness = ::getEffectiveBrightness,
                                            getEffectiveAverageVolume = ::getEffectiveAverageVolume
                                        )

                                        bpmCondition = result.bpmCondition
                                        volumeVariationCondition = result.volumeVariationCondition
                                        brightnessCondition = result.brightnessCondition
                                        averageVolumeCondition = result.averageVolumeCondition

                                        showFavoritesOnly = false

                                        aiCandidateSongs = result.candidates

                                        val displayedSongs = result.candidates.take(10)

                                        val songListText =
                                            if (displayedSongs.isEmpty()) {
                                                "該当する曲はありません。"
                                            } else {
                                                displayedSongs.mapIndexed { index, song ->
                                                    "${index + 1}. ${song.title}"
                                                }.joinToString(separator = "\n")
                                            }

                                        val inferredMoodText =
                                            if (result.inferredMoods.isEmpty()) {
                                                "該当する雰囲気なし"
                                            } else {
                                                result.inferredMoods.joinToString("、")
                                            }

                                        bpmCandidateResponse =
                                            "AIが推定した雰囲気：$inferredMoodText\n\n" +
                                                    "AIのBPM判定：${result.bpmCondition}\n" +
                                                    "AIの音量変化判定：${result.volumeVariationCondition}\n" +
                                                    "AIの音の明るさ判定：${result.brightnessCondition}\n" +
                                                    "AIの平均音量判定：${result.averageVolumeCondition}\n" +
                                                    "候補曲数：${result.candidates.size}曲\n\n"
                                                    "候補曲（最大10曲を表示）\n" +
                                                    songListText +
                                                    if (result.candidates.size > 10) {
                                                        "\n\nほかに${result.candidates.size - 10}曲あります。"
                                                    } else {
                                                        ""
                                                    }

                                    } catch (e: Exception) {
                                        bpmCandidateResponse =
                                            "候補曲の抽出に失敗しました：" +
                                                    (e.message ?: "原因不明")
                                    }
                                }
                            },
                            voiceInputStatus = voiceInputStatus,
                            onVoiceInputClick = {
                                try {
                                    val intent = Intent(
                                        RecognizerIntent.ACTION_RECOGNIZE_SPEECH
                                    ).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE,
                                            "ja-JP"
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_PROMPT,
                                            "聴きたい音楽について話してください"
                                        )
                                    }

                                    voiceInputStatus = "音声入力を開始します"
                                    speechRecognizerLauncher.launch(intent)

                                } catch (e: Exception) {
                                    voiceInputStatus =
                                        "音声入力を開始できませんでした：" +
                                                (e.message ?: "原因不明")
                                }
                            },
                            canRunAiSelection =
                                naturalLanguageRequest.isNotBlank() &&
                                        modelFileStatus == "AIエンジンの初期化に成功しました",

                            bpmCandidateResponse = bpmCandidateResponse,
                            volumeVariationConditionResponse = volumeVariationConditionResponse,
                            brightnessConditionResponse = brightnessConditionResponse,
                            averageVolumeConditionResponse = averageVolumeConditionResponse
                        )





                        Spacer(Modifier.height(20.dp))

                        MoodPresetSection(
                            moodPresetMenuExpanded = moodPresetMenuExpanded,
                            onMoodPresetMenuExpandedChange = {
                                moodPresetMenuExpanded = it
                            },
                            onBpmConditionChange = {
                                bpmCondition = it
                            },
                            onAverageVolumeConditionChange = {
                                averageVolumeCondition = it
                            },
                            onVolumeVariationConditionChange = {
                                volumeVariationCondition = it
                            },
                            onBrightnessConditionChange = {
                                brightnessCondition = it
                            }
                        )

                        ManualFilterContent(
                            bpmCondition = bpmCondition,
                            onBpmConditionChange = { bpmCondition = it },
                            bpmConditionMenuExpanded = bpmConditionMenuExpanded,
                            onBpmConditionMenuExpandedChange = {
                                bpmConditionMenuExpanded = it
                            },
                            minBpmText = minBpmText,
                            onMinBpmTextChange = { minBpmText = it },
                            maxBpmText = maxBpmText,
                            onMaxBpmTextChange = { maxBpmText = it },

                            volumeVariationCondition = volumeVariationCondition,
                            onVolumeVariationConditionChange = {
                                volumeVariationCondition = it
                            },
                            volumeVariationConditionMenuExpanded =
                                volumeVariationConditionMenuExpanded,
                            onVolumeVariationConditionMenuExpandedChange = {
                                volumeVariationConditionMenuExpanded = it
                            },
                            minVolumeVariationText = minVolumeVariationText,
                            onMinVolumeVariationTextChange = {
                                minVolumeVariationText = it
                            },
                            maxVolumeVariationText = maxVolumeVariationText,
                            onMaxVolumeVariationTextChange = {
                                maxVolumeVariationText = it
                            },

                            brightnessCondition = brightnessCondition,
                            onBrightnessConditionChange = { brightnessCondition = it },
                            brightnessConditionMenuExpanded = brightnessConditionMenuExpanded,
                            onBrightnessConditionMenuExpandedChange = {
                                brightnessConditionMenuExpanded = it
                            },
                            minBrightnessText = minBrightnessText,
                            onMinBrightnessTextChange = { minBrightnessText = it },
                            maxBrightnessText = maxBrightnessText,
                            onMaxBrightnessTextChange = { maxBrightnessText = it },

                            averageVolumeCondition = averageVolumeCondition,
                            onAverageVolumeConditionChange = {
                                averageVolumeCondition = it
                            },
                            averageVolumeConditionMenuExpanded =
                                averageVolumeConditionMenuExpanded,
                            onAverageVolumeConditionMenuExpandedChange = {
                                averageVolumeConditionMenuExpanded = it
                            },
                            minAverageVolumeText = minAverageVolumeText,
                            onMinAverageVolumeTextChange = {
                                minAverageVolumeText = it
                            },
                            maxAverageVolumeText = maxAverageVolumeText,
                            onMaxAverageVolumeTextChange = {
                                maxAverageVolumeText = it
                            },

                            sortMenuExpanded = sortMenuExpanded,
                            onSortMenuExpandedChange = { sortMenuExpanded = it },
                            bpmSort = bpmSort,
                            onBpmSortChange = { bpmSort = it },

                            showFavoritesOnly = showFavoritesOnly,
                            onShowFavoritesOnlyChange = {
                                showFavoritesOnly = it
                            }
                        )


                    }
                }
            }
        }

        // 左サイドパネル
        // 左サイドパネルの表示内容を共通化する
        val leftSidePanelContent: @Composable () -> Unit = {
            LeftSidePanel(
            isVisible = isLeftPanelOpen,
            progress = leftPanelProgress,

            // 設定画面を開く処理
            onOpenSettings = {
                showSettingsScreen = true
            },

            screenWidthPx = screenWidthPx,
            status = status,
                filteredSongCount = filteredSongs.size,
            showAiModelSettings = showAiModelSettings,
            onToggleAiModelSettings = {
                showAiModelSettings = !showAiModelSettings
            },
            modelFileStatus = modelFileStatus,
            onSelectModelFile = {
                modelFilePicker.launch(arrayOf("*/*"))
            },
            onInitializeAiEngine = {
                coroutineScope.launch {
                    modelFileStatus = "AIエンジンを初期化しています..."

                    try {
                        LocalAiModelManager.initializeEngine(context)
                        modelFileStatus = "AIエンジンの初期化に成功しました"
                    } catch (e: Exception) {
                        modelFileStatus =
                            "AI初期化エラー：${e.message ?: "原因不明"}"
                    }
                }
            },
            canInitializeAiEngine =
                LocalAiModelManager.hasCopiedModel(context),
            showAnalysisControls = showAnalysisControls,
            onToggleAnalysisControls = {
                showAnalysisControls = !showAnalysisControls
            },
            showFilterSettings = showFilterSettings,
            onToggleFilterSettings = {
                showFilterSettings = !showFilterSettings
            },
                filterContent = {
                    LeftPanelFilterContent(
                        showFilterSettings = showFilterSettings
                    )
                },
            showPlaybackControls = showPlaybackControls,
            onTogglePlaybackControls = {
                showPlaybackControls = !showPlaybackControls
            },
                onClosePanel = {
                    closeLeftPanel()
                },
                playbackContent = {
                    PlaybackContent(
                        showPlaybackControls = showPlaybackControls,
                        playbackQueue = playbackQueue,
                        onPlaybackQueueChange = { playbackQueue = it },
                        getPlaybackSongs = ::getPlaybackSongs,
                        getCurrentShuffleSongs = ::getCurrentShuffleSongs,
                        filteredSongs = filteredSongs,
                        allSongs = songs,
                        hiddenSongIds = hiddenSongIds,
                        effectiveKeyBySongId = effectiveKeyBySongId,
                        considerKeyCompatibilityForShuffle = considerKeyCompatibilityForShuffle,
                        coroutineScope = coroutineScope,
                        onPlaySong = ::playSong,
                        recommendationCountMode = recommendationCountMode,
                        onRecommendationCountModeChange = { recommendationCountMode = it },
                        recommendationCountText = recommendationCountText,
                        onRecommendationCountTextChange = { recommendationCountText = it },
                        recommendationPurposeMenuExpanded = recommendationPurposeMenuExpanded,
                        onRecommendationPurposeMenuExpandedChange = {
                            recommendationPurposeMenuExpanded = it
                        },
                        recommendationPurpose = recommendationPurpose,
                        onRecommendationPurposeChange = { recommendationPurpose = it },
                        favoriteSongIds = favoriteSongIds,
                        playCountBySongId = playCountBySongId,
                        getEffectiveBpm = ::getEffectiveBpm,
                        getEffectiveAverageVolume = ::getEffectiveAverageVolume,
                        getEffectiveVolumeVariation = ::getEffectiveVolumeVariation,
                        getEffectiveBrightness = ::getEffectiveBrightness,
                        naturalLanguageRequest = naturalLanguageRequest,
                        bpmBySongId = bpmBySongId,
                        averageVolumeBySongId = averageVolumeBySongId,
                        volumeVariationBySongId = volumeVariationBySongId,
                        brightnessBySongId = brightnessBySongId,
                        recommendationCount = recommendationCount,
                        discoveryConditionText = discoveryConditionText,
                        onDiscoveryConditionTextChange = {
                            discoveryConditionText = it
                        }
                    )
                },
            analysisContent = {
                AnalysisControls(

                    // BPM分析
                    isAnalyzing = isAnalyzing,
                    bpmResult = bpmResult,
                    batchBpmResult = batchBpmResult,
                    onAnalyzeBpm = onAnalyzeBpm,
                    onAnalyzeAllBpm = onAnalyzeAllBpm,

                    // 音量分析
                    isVolumeAnalyzing = isVolumeAnalyzing,
                    volumeResult = volumeResult,
                    batchVolumeResult = batchVolumeResult,
                    onAnalyzeVolume = onAnalyzeVolume,
                    onAnalyzeAllVolume = onAnalyzeAllVolume,

                    // 明るさ分析
                    isBrightnessAnalyzing = isBrightnessAnalyzing,
                    brightnessResult = brightnessResult,
                    batchBrightnessResult = batchBrightnessResult,
                    onAnalyzeBrightness = onAnalyzeBrightness,
                    onAnalyzeAllBrightness = onAnalyzeAllBrightness,

                    // キー分析
                    isKeyAnalyzing = isKeyAnalyzing,
                    keyAnalysisStatus = keyAnalysisStatus,
                    onAnalyzeCurrentKey = onAnalyzeCurrentKey,
                    onAnalyzeAllKeys = onAnalyzeAllKeys


                )
            }
        )
        }

        // 左サイドパネルの表示先を切り替える
        if (showFullPlayer) {
            if (isLeftPanelOpen || leftPanelProgress > 0f) {
                Dialog(
                    onDismissRequest = { closeLeftPanel() },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false
                    )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent
                    ) {
                        leftSidePanelContent()
                    }
                }
            }
        } else {
            leftSidePanelContent()
        }

        // 右サイドパネルの表示先を切り替える
        if (showFullPlayer) {
            if (isRightPanelOpen) {
                Dialog(
                    onDismissRequest = {
                        closeRightPanel()
                    },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false
                    )
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent
                    ) {
                        RightSidePanel(
                            isVisible = isRightPanelOpen,
                            progress = if (isRightPanelOpen) 1f else 0f,
                            screenWidthPx = screenWidthPx,
                            onClosePanel = {
                                closeRightPanel()
                            }
                        )
                    }
                }
            }
        } else {
            RightSidePanel(
                isVisible = isRightPanelOpen,
                progress = if (isRightPanelOpen) 1f else 0f,
                screenWidthPx = screenWidthPx,
                onClosePanel = {
                    closeRightPanel()
                }
            )
        }



        SettingsScreenContent(
            showSettingsScreen = showSettingsScreen,
            onShowSettingsScreenChange = { showSettingsScreen = it },
            considerKeyCompatibilityForShuffle = considerKeyCompatibilityForShuffle,
            onConsiderKeyCompatibilityChange = { considerKeyCompatibilityForShuffle = it },
            shuffleKeyPreferences = shuffleKeyPreferences,
            colorThemeMenuExpanded = colorThemeMenuExpanded,
            onColorThemeMenuExpandedChange = { colorThemeMenuExpanded = it },
            selectedColorTheme = selectedColorTheme,
            onColorThemeChange = onColorThemeChange,
            showSongBpm = showSongBpm,
            onShowSongBpmChange = { showSongBpm = it },
            showSongAverageVolume = showSongAverageVolume,
            onShowSongAverageVolumeChange = { showSongAverageVolume = it },
            showSongVolumeVariation = showSongVolumeVariation,
            onShowSongVolumeVariationChange = { showSongVolumeVariation = it },
            showSongBrightness = showSongBrightness,
            onShowSongBrightnessChange = { showSongBrightness = it },
            showSongKey = showSongKey,
            onShowSongKeyChange = { showSongKey = it },
            showSongMood = showSongMood,
            onShowSongMoodChange = { showSongMood = it },
            showSongPlayCount = showSongPlayCount,
            onShowSongPlayCountChange = { showSongPlayCount = it },
            songDisplayPreferences = songDisplayPreferences,
            libraryTabs = libraryTabs,
            libraryTabRowTops = libraryTabRowTops,
            libraryTabRowCenters = libraryTabRowCenters,
            draggedLibraryTab = draggedLibraryTab,
            onDraggedLibraryTabChange = { draggedLibraryTab = it },
            libraryTabDragPointerY = libraryTabDragPointerY,
            onLibraryTabDragPointerYChange = { libraryTabDragPointerY = it },
            libraryTabDragStartPointerY = libraryTabDragStartPointerY,
            onLibraryTabDragStartPointerYChange = { libraryTabDragStartPointerY = it },
            saveLibraryTabOrder = saveLibraryTabOrder,
            showVisualizer = showVisualizer,
            onShowVisualizerChange = { showVisualizer = it },
            visualizerPreferences = visualizerPreferences,
            audioCapturePermissionGranted = audioCapturePermissionGranted,
            visualizerPermissionLauncher = visualizerPermissionLauncher,
            visualizerStyle = visualizerStyle,
            onVisualizerStyleChange = { visualizerStyle = it }
        )
    }
}


