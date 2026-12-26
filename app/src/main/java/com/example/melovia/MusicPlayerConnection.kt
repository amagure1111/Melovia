package xyz.amayadori.melovia

import android.content.ComponentName
import android.content.Context
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

class MusicPlayerConnection(context: Context) {

    private val appContext = context.applicationContext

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

    fun release() {
        MediaController.releaseFuture(controllerFuture)
    }
}