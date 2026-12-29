package xyz.amayadori.melovia

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import java.util.concurrent.ExecutionException
import android.graphics.Bitmap
import android.graphics.BitmapFactory

class MusicWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val ACTION_PREVIOUS =
            "xyz.amayadori.melovia.WIDGET_PREVIOUS"
        private const val ACTION_PLAY_PAUSE =
            "xyz.amayadori.melovia.WIDGET_PLAY_PAUSE"
        private const val ACTION_NEXT =
            "xyz.amayadori.melovia.WIDGET_NEXT"

        const val ACTION_REFRESH = "xyz.amayadori.melovia.WIDGET_REFRESH"

        private fun createViews(
            context: Context,
            appWidgetId: Int
        ): RemoteViews {
            val views = RemoteViews(
                context.packageName,
                R.layout.music_widget
            )

            // ウィジェット本体をタップしたらアプリを開く
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context,
                    appWidgetId * 10 + 4,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or
                            PendingIntent.FLAG_IMMUTABLE
                )
            )

            views.setOnClickPendingIntent(
                R.id.widget_previous,
                createPendingIntent(
                    context, appWidgetId, ACTION_PREVIOUS, 1
                )
            )

            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                createPendingIntent(
                    context, appWidgetId, ACTION_PLAY_PAUSE, 2
                )
            )

            views.setOnClickPendingIntent(
                R.id.widget_next,
                createPendingIntent(
                    context, appWidgetId, ACTION_NEXT, 3
                )
            )

            return views
        }

        private fun createPendingIntent(
            context: Context,
            appWidgetId: Int,
            action: String,
            requestCodeOffset: Int
        ): PendingIntent {
            val intent = Intent(context, MusicWidgetProvider::class.java)
                .setAction(action)

            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + requestCodeOffset,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)

        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(
                appWidgetId,
                createViews(context, appWidgetId)
            )
        }

        updateFromPlayer(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        // サービスからの更新通知を受け取った場合
        if (intent?.action == ACTION_REFRESH) {
            updateFromPlayer(context)
            return
        }

// 再生ボタン以外の通知は、ここでは処理しない
        if (
            intent?.action != ACTION_PREVIOUS &&
            intent?.action != ACTION_PLAY_PAUSE &&
            intent?.action != ACTION_NEXT
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        val controllerFuture = MediaController.Builder(
            appContext,
            SessionToken(
                appContext,
                ComponentName(
                    appContext,
                    MusicPlaybackService::class.java
                )
            )
        ).buildAsync()

        controllerFuture.addListener(
            {
                try {
                    val controller = controllerFuture.get()

                    when (intent.action) {
                        ACTION_PREVIOUS ->
                            controller.seekToPreviousMediaItem()

                        ACTION_PLAY_PAUSE -> {
                            if (
                                controller.isPlaying ||
                                controller.playWhenReady
                            ) {
                                controller.pause()
                            } else {
                                controller.play()
                            }
                        }

                        ACTION_NEXT ->
                            controller.seekToNextMediaItem()
                    }

                    updateFromPlayer(appContext)
                    MediaController.releaseFuture(controllerFuture)
                } catch (_: ExecutionException) {
                    MediaController.releaseFuture(controllerFuture)
                } catch (_: Exception) {
                    MediaController.releaseFuture(controllerFuture)
                } finally {
                    pendingResult.finish()
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun updateFromPlayer(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(
            appContext,
            MusicWidgetProvider::class.java
        )
        val widgetIds = manager.getAppWidgetIds(component)

        if (widgetIds.isEmpty()) return

        val controllerFuture = MediaController.Builder(
            appContext,
            SessionToken(
                appContext,
                ComponentName(
                    appContext,
                    MusicPlaybackService::class.java
                )
            )
        ).buildAsync()

        controllerFuture.addListener(
            {
                try {
                    val controller = controllerFuture.get()
                    val metadata = controller.mediaMetadata

                    val title = metadata.title
                        ?.toString()
                        ?.takeIf { it.isNotBlank() }
                        ?: "再生していません"

                    val artist = metadata.artist
                        ?.toString()
                        ?.takeIf { it.isNotBlank() }
                        ?: "アーティスト名"

                    val artworkBitmap = loadArtworkBitmap(
                        appContext,
                        metadata
                    )

                    for (appWidgetId in widgetIds) {
                        val views = createViews(appContext, appWidgetId)

                        views.setTextViewText(
                            R.id.widget_song_title,
                            title
                        )

                        views.setTextViewText(
                            R.id.widget_song_artist,
                            artist
                        )

                        views.setImageViewResource(
                            R.id.widget_play_pause,
                            if (
                                controller.isPlaying ||
                                controller.playWhenReady
                            ) {
                                android.R.drawable.ic_media_pause
                            } else {
                                android.R.drawable.ic_media_play
                            }
                        )

                        if (artworkBitmap != null) {
                            views.setImageViewBitmap(
                                R.id.widget_album_art,
                                artworkBitmap
                            )
                        } else {
                            views.setImageViewResource(
                                R.id.widget_album_art,
                                R.drawable.notification_fallback
                            )
                        }

                        manager.updateAppWidget(
                            appWidgetId,
                            views
                        )
                    }
                } catch (_: Exception) {
                    // 取得に失敗した場合は、現在の表示を維持する
                } finally {
                    MediaController.releaseFuture(controllerFuture)
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun loadArtworkBitmap(
        context: Context,
        metadata: MediaMetadata
    ): Bitmap? {

        // 1. カスタム画像など、指定された画像URIを優先する
        val uriBitmap = try {
            metadata.artworkUri?.let { uri ->
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (_: Exception) {
            null
        }

        // 2. URIから取得できなければ、埋め込みジャケット画像を使う
        val embeddedBitmap = if (uriBitmap == null) {
            metadata.artworkData?.let { data ->
                BitmapFactory.decodeByteArray(
                    data,
                    0,
                    data.size
                )
            }
        } else {
            null
        }

        // 3. どちらもなければ、アプリ既存の代替ジャケットを使う
        val originalBitmap = uriBitmap
            ?: embeddedBitmap
            ?: BitmapFactory.decodeResource(
                context.resources,
                R.drawable.notification_fallback
            )
            ?: return null

        // ウィジェット表示用に最大256×256ピクセルへ縮小する
        val maxSize = 256

        if (
            originalBitmap.width <= maxSize &&
            originalBitmap.height <= maxSize
        ) {
            return originalBitmap
        }

        val scale = minOf(
            maxSize.toFloat() / originalBitmap.width,
            maxSize.toFloat() / originalBitmap.height
        )

        val targetWidth = (originalBitmap.width * scale)
            .toInt()
            .coerceAtLeast(1)

        val targetHeight = (originalBitmap.height * scale)
            .toInt()
            .coerceAtLeast(1)

        return Bitmap.createScaledBitmap(
            originalBitmap,
            targetWidth,
            targetHeight,
            true
        )
    }
}