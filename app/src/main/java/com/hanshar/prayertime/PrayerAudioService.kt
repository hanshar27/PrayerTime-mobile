package com.hanshar.prayertime

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PrayerAudioService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prayer = intent?.getStringExtra(PrayerScheduler.EXTRA_PRAYER) ?: return START_NOT_STICKY
        val tree = intent.getStringExtra(EXTRA_TREE_URI)?.let(Uri::parse) ?: return START_NOT_STICKY
        val language = intent.getStringExtra(EXTRA_LANGUAGE) ?: "en"
        val uiContext = withAppLocale(language)
        PrayerAlarmReceiver.ensureChannel(this, language)
        val foreground = android.app.Notification.Builder(uiContext, PrayerAlarmReceiver.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle(uiContext.getString(R.string.playing_prayer_audio, prayer))
            .build()
        startForeground(AUDIO_NOTIFICATION_ID, foreground)

        serviceScope.launch {
            val settings = withContext(Dispatchers.IO) { SettingsStore(this@PrayerAudioService).read() }
            if (!settings.audioEnabled || settings.muted) {
                stopSelf(startId)
                return@launch
            }
            val audio = withContext(Dispatchers.IO) {
                DocumentFile.fromTreeUri(this@PrayerAudioService, tree)?.listFiles()?.firstOrNull {
                    val fileName = it.name?.lowercase() ?: return@firstOrNull false
                    fileName == "${prayer.lowercase()}.wav" || fileName == "${prayer.lowercase()}.mp3"
                }
            }
            if (audio == null) {
                stopSelf(startId)
                Toast.makeText(uiContext, R.string.audio_file_missing, Toast.LENGTH_LONG).show()
                return@launch
            }

            player?.release()
            player = ExoPlayer.Builder(this@PrayerAudioService).build().also { exo ->
                exo.setMediaItem(MediaItem.fromUri(audio.uri))
                exo.volume = settings.volume / 100f
                exo.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) stopSelf(startId)
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Toast.makeText(uiContext, R.string.audio_playback_failed, Toast.LENGTH_LONG).show()
                        stopSelf(startId)
                    }
                })
                exo.prepare()
                exo.play()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        player?.release()
        player = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_TREE_URI = "audio_tree_uri"
        const val EXTRA_LANGUAGE = "audio_language"
        const val AUDIO_NOTIFICATION_ID = 8701
    }
}
