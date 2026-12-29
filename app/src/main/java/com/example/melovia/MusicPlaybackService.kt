package xyz.amayadori.melovia

import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.core.app.NotificationCompat
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import com.google.common.collect.ImmutableList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.content.Intent
import android.media.MediaMetadataRetriever
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.app.PendingIntent

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    // ジャケット画像の取得処理
    private val artworkScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // 再生曲が変わったらジャケットを確認する
    private val embeddedArtworkListener = object : Player.Listener {

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int
        ) {
            loadEmbeddedArtwork(mediaItem)
        }
    }

    // 再生中の曲から埋め込みジャケットを取得する
    // 通知用のジャケット画像を取得する
    private fun loadEmbeddedArtwork(mediaItem: MediaItem?) {
        val item = mediaItem ?: return

        // 画像データがすでに設定されていれば再取得しない
        if (item.mediaMetadata.artworkData != null) {
            return
        }

        val sourceUri = item.localConfiguration?.uri ?: return
        val targetMediaId = item.mediaId



        artworkScope.launch {

            val artworkResult = withContext(Dispatchers.IO) {

                // 再生中の音楽ファイルからアルバムIDを直接取得する
                val albumId = try {
                    contentResolver.query(
                        sourceUri,
                        arrayOf(
                            android.provider.MediaStore.Audio.Media.ALBUM_ID
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->

                        val columnIndex = cursor.getColumnIndex(
                            android.provider.MediaStore.Audio.Media.ALBUM_ID
                        )

                        if (cursor.moveToFirst() && columnIndex >= 0) {
                            cursor.getLong(columnIndex)
                        } else {
                            -1L
                        }
                    } ?: -1L

                } catch (e: Exception) {
                    android.util.Log.w(
                        "MeloviaArtwork",
                        "アルバムID取得失敗: $targetMediaId",
                        e
                    )
                    -1L
                }

                android.util.Log.d(
                    "MeloviaArtwork",
                    "MediaStoreアルバムID: $targetMediaId -> $albumId"
                )

                // URIから実際に読み込める画像データを取得する
                fun readImageBytes(
                    uri: android.net.Uri?
                ): ByteArray? {
                    if (uri == null) return null

                    return try {
                        val bytes = contentResolver
                            .openInputStream(uri)
                            ?.use { it.readBytes() }
                            ?: return null

                        // 画像としてデコードできるか確認する
                        val bitmap =
                            android.graphics.BitmapFactory
                                .decodeByteArray(
                                    bytes,
                                    0,
                                    bytes.size
                                ) ?: return null

                        bitmap.recycle()
                        bytes

                    } catch (e: Exception) {
                        android.util.Log.w(
                            "MeloviaArtwork",
                            "画像URIの読み込み失敗: $uri",
                            e
                        )
                        null
                    }
                }

                // 1. カスタムジャケットを優先
                val customCoverUri = getSharedPreferences(
                    "custom_cover_data",
                    MODE_PRIVATE
                )
                    .getString(targetMediaId, null)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { android.net.Uri.parse(it) }

                val customBytes = readImageBytes(customCoverUri)

                if (customBytes != null) {

                    customBytes to "カスタムジャケット"

                } else {

                    // 2. MediaStoreのアルバム画像を取得
                    val albumArtUri =
                        if (albumId >= 0L) {
                            android.net.Uri.parse(
                                "content://media/external/audio/albumart/$albumId"
                            )
                        } else {
                            null
                        }

                    val albumBytes = readImageBytes(albumArtUri)

                    if (albumBytes != null) {

                        albumBytes to "MediaStoreアルバム画像"

                    } else {

                        // 3. 音声ファイル内の埋め込み画像を取得
                        val retriever = MediaMetadataRetriever()

                        val embeddedBytes = try {
                            retriever.setDataSource(
                                this@MusicPlaybackService,
                                sourceUri
                            )
                            retriever.embeddedPicture

                        } catch (e: Exception) {
                            android.util.Log.w(
                                "MeloviaArtwork",
                                "埋め込み画像の取得失敗: $targetMediaId",
                                e
                            )
                            null

                        } finally {
                            try {
                                retriever.release()
                            } catch (_: Exception) {
                            }
                        }

                        if (
                            embeddedBytes != null &&
                            embeddedBytes.isNotEmpty()
                        ) {
                            embeddedBytes to "音声ファイル内の画像"
                        } else {
                            null
                        }
                    }
                }
            }

            if (artworkResult == null) {
                android.util.Log.d(
                    "MeloviaArtwork",
                    "通知用ジャケットを取得できませんでした: $targetMediaId"
                )
                return@launch
            }

            val artworkBytes = artworkResult.first
            val artworkSource = artworkResult.second

            // 画像の取得中に別の曲へ移っていたら何もしない
            val currentPlayer = player ?: return@launch
            val currentItem = currentPlayer.currentMediaItem
                ?: return@launch
            val currentIndex = currentPlayer.currentMediaItemIndex

            if (
                currentItem.mediaId != targetMediaId ||
                currentIndex < 0
            ) {
                return@launch
            }

            // 現在の曲情報を維持し、画像データを追加
            val updatedMetadata = MediaMetadata.Builder()
                .populate(currentItem.mediaMetadata)
                .setArtworkUri(null)
                .setArtworkData(
                    artworkBytes,
                    MediaMetadata.PICTURE_TYPE_FRONT_COVER
                )
                .build()

            val updatedItem = currentItem.buildUpon()
                .setMediaMetadata(updatedMetadata)
                .build()

            currentPlayer.replaceMediaItem(
                currentIndex,
                updatedItem
            )

            android.util.Log.i(
                "MeloviaArtwork",
                "通知用ジャケット設定完了: " +
                        "$targetMediaId, source=$artworkSource, " +
                        "bytes=${artworkBytes.size}"
            )
        }
    }

    // ビジュアライザー用の設定保存先
    private val visualizerPreferences by lazy {
        getSharedPreferences(
            "visualizer_settings",
            MODE_PRIVATE
        )
    }

    // イコライザー用の設定保存先
    private val equalizerPreferences by lazy {
        getSharedPreferences(
            "equalizer_settings",
            MODE_PRIVATE
        )
    }

    private var equalizer: Equalizer? = null
    private var currentAudioSessionId = 0

    // 端末が対応している周波数情報を保存する
    private fun saveEqualizerCapabilities(
        effect: Equalizer
    ) {
        try {
            val bandCount = effect.numberOfBands.toInt()
            val levelRange = effect.bandLevelRange

            val editor = equalizerPreferences.edit()

            editor.putInt("band_count", bandCount)
            editor.putInt(
                "level_min",
                levelRange[0].toInt()
            )
            editor.putInt(
                "level_max",
                levelRange[1].toInt()
            )

            for (band in 0 until bandCount) {
                // getCenterFreq の単位はミリヘルツ
                val centerFrequencyHz =
                    effect.getCenterFreq(band.toShort()) / 1000

                editor.putInt(
                    "band_center_hz_$band",
                    centerFrequencyHz
                )
            }

            editor.apply()
        } catch (_: Exception) {
            // 端末が情報を取得できない場合は再生を継続する
        }
    }

    // 保存済み設定を音声処理に反映する
    private fun applyEqualizerSettings() {
        val effect = equalizer ?: return

        try {
            val bandCount = effect.numberOfBands.toInt()
            val levelRange = effect.bandLevelRange

            for (band in 0 until bandCount) {
                val level = equalizerPreferences.getInt(
                    "band_$band",
                    0
                ).coerceIn(
                    levelRange[0].toInt(),
                    levelRange[1].toInt()
                )

                effect.setBandLevel(
                    band.toShort(),
                    level.toShort()
                )
            }

            effect.enabled =
                equalizerPreferences.getBoolean(
                    "enabled",
                    true
                )
        } catch (_: Exception) {
            // イコライザーに問題があっても再生を継続する
        }
    }

    // 設定変更を監視する
    private val equalizerPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener {
                _, _ ->
            applyEqualizerSettings()
        }

    // 音声セッションIDの変化を監視する
    private val audioSessionListener =
        object : Player.Listener {

            override fun onAudioSessionIdChanged(
                audioSessionId: Int
            ) {
                visualizerPreferences.edit()
                    .putInt(
                        "audioSessionId",
                        audioSessionId
                    )
                    .apply()

                if (audioSessionId == currentAudioSessionId) {
                    return
                }

                // 古いイコライザーを解放する
                try {
                    equalizer?.release()
                } catch (_: Exception) {
                }

                equalizer = null
                currentAudioSessionId = audioSessionId

                if (audioSessionId != 0) {
                    try {
                        val newEqualizer = Equalizer(
                            0,
                            audioSessionId
                        )

                        equalizer = newEqualizer

                        // 対応バンド数・周波数・調整範囲を保存
                        saveEqualizerCapabilities(newEqualizer)

                        // 保存済みの音質設定を適用
                        applyEqualizerSettings()
                    } catch (_: Exception) {
                        try {
                            equalizer?.release()
                        } catch (_: Exception) {
                        }

                        equalizer = null
                    }
                }
            }
        }

    // ウィジェット表示の同期用リスナー
    private val widgetSyncListener = object : Player.Listener {

        override fun onMediaItemTransition(
            mediaItem: androidx.media3.common.MediaItem?,
            reason: Int
        ) {
            requestWidgetRefresh()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            requestWidgetRefresh()
        }

        override fun onPlayWhenReadyChanged(
            playWhenReady: Boolean,
            reason: Int
        ) {
            requestWidgetRefresh()
        }

        override fun onMediaMetadataChanged(
            mediaMetadata: androidx.media3.common.MediaMetadata
        ) {
            val currentPlayer = player
            val currentItem = currentPlayer?.currentMediaItem
            val activeMetadata = currentPlayer?.mediaMetadata
            val artworkUri = activeMetadata?.artworkUri

            val uriCheck = try {
                if (artworkUri == null) {
                    "URIなし"
                } else {
                    contentResolver.openFileDescriptor(
                        artworkUri,
                        "r"
                    )?.use {
                        "読み込み可能"
                    } ?: "ファイルを開けない"
                }
            } catch (e: Exception) {

                val permissionName =
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        android.Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        android.Manifest.permission.READ_EXTERNAL_STORAGE
                    }

                val permissionGranted =
                    checkSelfPermission(permissionName) ==
                            android.content.pm.PackageManager.PERMISSION_GRANTED

                "読み込み失敗:${e.javaClass.simpleName}" +
                        ", 詳細=${e.message}" +
                        ", Android=${android.os.Build.VERSION.SDK_INT}" +
                        ", 必要な権限=$permissionName" +
                        ", 権限許可=$permissionGranted"
            }

            android.util.Log.e(
                "MeloviaArtwork",
                """
        曲ID: ${currentItem?.mediaId}
        曲名: ${activeMetadata?.title}
        通知側URI: $artworkUri
        MediaItem側URI: ${currentItem?.mediaMetadata?.artworkUri}
        通知側画像データ: ${activeMetadata?.artworkData?.size ?: 0} bytes
        コールバック側URI: ${mediaMetadata.artworkUri}
        URI確認: $uriCheck
        """.trimIndent()
            )

            requestWidgetRefresh()
        }
    }

    // ウィジェットに表示更新を依頼する
    private fun requestWidgetRefresh() {
        val intent = Intent(
            this,
            MusicWidgetProvider::class.java
        ).setAction(MusicWidgetProvider.ACTION_REFRESH)

        sendBroadcast(intent)
    }

    override fun onCreate() {
        super.onCreate()

        setMediaNotificationProvider(
            PublicLockScreenNotificationProvider(this)
        )

        visualizerPreferences.edit()
            .putInt("audioSessionId", 0)
            .apply()

        equalizerPreferences
            .registerOnSharedPreferenceChangeListener(
                equalizerPreferenceListener
            )

        val audioAttributes =
            androidx.media3.common.AudioAttributes.Builder()
                .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                .setContentType(
                    androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC
                )
                .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .build()

        player = exoPlayer

        exoPlayer.addListener(audioSessionListener)
        exoPlayer.addListener(embeddedArtworkListener)
        exoPlayer.addListener(widgetSyncListener)

        val sessionActivityIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(
            this,
            exoPlayer
        )
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? {
        return mediaSession
    }

    @OptIn(androidx.media3.common.util.UnstableApi::class)
    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        android.util.Log.i(
            "MeloviaPlayback",
            "アプリ終了を検知：音楽を停止します"
        )

        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        equalizerPreferences
            .unregisterOnSharedPreferenceChangeListener(
                equalizerPreferenceListener
            )

        player?.removeListener(widgetSyncListener)

        player?.removeListener(embeddedArtworkListener)
        artworkScope.cancel()

        try {
            equalizer?.release()
        } catch (_: Exception) {
        }

        equalizer = null
        currentAudioSessionId = 0

        visualizerPreferences.edit()
            .putInt("audioSessionId", 0)
            .apply()

        mediaSession?.release()
        mediaSession = null

        player?.release()
        player = null

        super.onDestroy()
    }
}

@OptIn(UnstableApi::class)
private class PublicLockScreenNotificationProvider(
    private val context: android.content.Context
) : DefaultMediaNotificationProvider(context) {

    override fun addNotificationActions(
        mediaSession: MediaSession,
        mediaButtons: ImmutableList<CommandButton>,
        builder: NotificationCompat.Builder,
        actionFactory: MediaNotification.ActionFactory
    ): IntArray {

        // ロック画面でも通知を表示する
        builder.setVisibility(
            NotificationCompat.VISIBILITY_PUBLIC
        )

        // 現在の曲に設定されているジャケット情報を確認する
        val metadata = mediaSession.player.mediaMetadata

        // ジャケット情報がない場合だけ代替画像を設定する
        if (
            metadata.artworkData == null &&
            metadata.artworkUri == null
        ) {
            val drawable = context.getDrawable(
                R.drawable.notification_fallback
            )

            if (drawable != null) {
                val bitmap = Bitmap.createBitmap(
                    512,
                    512,
                    Bitmap.Config.ARGB_8888
                )

                val canvas = Canvas(bitmap)

                drawable.setBounds(
                    0,
                    0,
                    canvas.width,
                    canvas.height
                )

                drawable.draw(canvas)

                builder.setLargeIcon(bitmap)
            }
        }

        return super.addNotificationActions(
            mediaSession,
            mediaButtons,
            builder,
            actionFactory
        )
    }
}