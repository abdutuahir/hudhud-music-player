package com.example.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.audio.AudioCacheManager
import com.example.MainActivity

class PlaybackService : MediaSessionService() {

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                playerInstance?.pause()
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        // Ensure shared instances are instantiated
        getSharedSession(this)

        try {
            registerReceiver(
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return getSharedSession(this)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(becomingNoisyReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
    }

    companion object {
        private var playerInstance: ExoPlayer? = null
        private var sessionInstance: MediaSession? = null

        @OptIn(UnstableApi::class)
        fun getSharedPlayer(context: Context): ExoPlayer {
            if (playerInstance == null) {
                val appContext = context.applicationContext
                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build()

                val cacheFactory = AudioCacheManager.createCacheDataSourceFactory(appContext)
                val mediaSourceFactory = DefaultMediaSourceFactory(cacheFactory)

                playerInstance = ExoPlayer.Builder(appContext)
                    .setMediaSourceFactory(mediaSourceFactory)
                    .setAudioAttributes(audioAttributes, true)
                    .setHandleAudioBecomingNoisy(true)
                    .setWakeMode(C.WAKE_MODE_LOCAL)
                    .build()
            }
            return playerInstance!!
        }

        @OptIn(UnstableApi::class)
        fun getSharedSession(context: Context): MediaSession {
            if (sessionInstance == null) {
                val appContext = context.applicationContext
                val p = getSharedPlayer(appContext)
                val sessionActivityIntent = Intent(appContext, MainActivity::class.java)
                val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
                val pendingIntent = PendingIntent.getActivity(appContext, 0, sessionActivityIntent, pendingIntentFlags)

                sessionInstance = MediaSession.Builder(appContext, p)
                    .setSessionActivity(pendingIntent)
                    .build()
            }
            return sessionInstance!!
        }
    }
}
