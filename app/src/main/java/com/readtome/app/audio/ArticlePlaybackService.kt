package com.readtome.app.audio

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import com.readtome.app.ReadToMeApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Keeps a user-started article audible while its source app is in the foreground. */
internal class ArticlePlaybackService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observer: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = ReadToMeApp.instance
        startForeground(MediaSessionManager.NOTIFICATION_ID,
            app.mediaSessionManager.playbackNotification("Preparing audio…", ongoing = true),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        observer?.cancel()
        val speech = pending
        pending = null
        if (speech != null) {
            app.ttsEngine.speak(speech.text, speech.speed)
            speech.onStarted(app.ttsEngine.playbackState.value)
        }
        observer = scope.launch {
            app.ttsEngine.playbackState.first { it is PlaybackState.Idle || it is PlaybackState.Error }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private data class Request(val text: String, val speed: Float, val onStarted: (PlaybackState) -> Unit)

    companion object {
        private var pending: Request? = null

        fun start(context: Context, text: String, speed: Float, onStarted: (PlaybackState) -> Unit): Boolean {
            pending = Request(text, speed, onStarted)
            return try {
                context.startForegroundService(Intent(context, ArticlePlaybackService::class.java))
                true
            } catch (_: IllegalStateException) {
                pending = null
                false
            } catch (_: SecurityException) {
                pending = null
                false
            }
        }
    }
}
