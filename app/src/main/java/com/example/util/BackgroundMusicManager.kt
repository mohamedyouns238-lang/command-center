package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.R
import com.example.data.AppPreferences

/**
 * BackgroundMusicManager manages playback of the official theme music
 * ("حين يعود الحنين يترك أثر الغياب") within the Command Center app.
 *
 * Strict Architectural Guarantees:
 * 1. Single MediaPlayer instance across all activities/screens (no duplication).
 * 2. Works completely offline via internal raw resource (R.raw.bg_music).
 * 3. Plays ONLY when the application is actively in the Foreground.
 * 4. Automatically pauses immediately when the app moves to background.
 * 5. Handles Audio Focus: ducks or pauses on incoming calls / other audio.
 * 6. Continuous seamless looping without restarting between screen transitions.
 * 7. Controlled calm volume level (0.35f - 0.40f).
 * 8. Zero Background/Foreground Services or notifications.
 * 9. Persistent mute/unmute state through AppPreferences.
 */
object BackgroundMusicManager {

    private const val TAG = "BackgroundMusicManager"
    private const val NORMAL_VOLUME = 0.38f
    private const val DUCK_VOLUME = 0.12f

    private var mediaPlayer: MediaPlayer? = null
    private var isForeground: Boolean = false
    private var isMuted: Boolean = false
    private var isPlaybackPrepared: Boolean = false
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus: Boolean = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                Log.d(TAG, "Audio focus lost permanently. Pausing.")
                hasAudioFocus = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                Log.d(TAG, "Audio focus lost transiently (e.g. phone call). Pausing.")
                hasAudioFocus = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                Log.d(TAG, "Audio focus loss transient duck. Lowering volume.")
                mediaPlayer?.setVolume(DUCK_VOLUME, DUCK_VOLUME)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                Log.d(TAG, "Audio focus regained.")
                hasAudioFocus = true
                if (isForeground && !isMuted) {
                    mediaPlayer?.setVolume(NORMAL_VOLUME, NORMAL_VOLUME)
                    playInternal()
                }
            }
        }
    }

    /**
     * Initializes manager with stored preferences.
     */
    fun init(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        isMuted = prefs.isBackgroundMusicMuted()
        audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    /**
     * Called when the app enters the foreground (e.g. Activity onStart/onResume).
     */
    fun onAppForeground(context: Context) {
        isForeground = true
        init(context)

        if (isMuted) {
            Log.d(TAG, "Music is muted by user preferences. Not starting.")
            return
        }

        requestAudioFocus()
        startOrResumePlayer(context)
    }

    /**
     * Called when the app moves to the background (e.g. Activity onStop).
     */
    fun onAppBackground() {
        isForeground = false
        pauseInternal()
        abandonAudioFocus()
    }

    /**
     * Toggles mute state, persists to preferences, and immediately pauses/resumes.
     */
    fun toggleMute(context: Context): Boolean {
        isMuted = !isMuted
        val prefs = AppPreferences(context.applicationContext)
        prefs.setBackgroundMusicMuted(isMuted)

        if (isMuted) {
            pauseInternal()
            abandonAudioFocus()
        } else {
            if (isForeground) {
                requestAudioFocus()
                startOrResumePlayer(context)
            }
        }
        return isMuted
    }

    fun isMuted(): Boolean = isMuted

    fun setMuted(context: Context, muted: Boolean) {
        if (isMuted != muted) {
            toggleMute(context)
        }
    }

    /**
     * Complete cleanup on Activity/Process destroy.
     */
    fun release() {
        isForeground = false
        abandonAudioFocus()
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.reset()
                player.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing MediaPlayer", e)
        } finally {
            mediaPlayer = null
            isPlaybackPrepared = false
        }
    }

    private fun startOrResumePlayer(context: Context) {
        try {
            if (mediaPlayer == null) {
                val player = MediaPlayer.create(context.applicationContext, R.raw.bg_music)
                if (player == null) {
                    Log.e(TAG, "Failed to create MediaPlayer from R.raw.bg_music")
                    return
                }

                player.isLooping = true
                player.setVolume(NORMAL_VOLUME, NORMAL_VOLUME)

                player.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error occurred: what=$what, extra=$extra. Safely resetting.")
                    release()
                    true
                }

                mediaPlayer = player
                isPlaybackPrepared = true
            }

            playInternal()
        } catch (t: Throwable) {
            Log.e(TAG, "Exception during startOrResumePlayer: ${t.message}", t)
            release()
        }
    }

    private fun playInternal() {
        if (!isForeground || isMuted) return
        try {
            mediaPlayer?.let { player ->
                if (!player.isPlaying) {
                    player.setVolume(NORMAL_VOLUME, NORMAL_VOLUME)
                    player.start()
                    Log.d(TAG, "Background music started/resumed successfully.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start/resume MediaPlayer", e)
        }
    }

    private fun pauseInternal() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                    Log.d(TAG, "Background music paused.")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error pausing MediaPlayer", e)
        }
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val playbackAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(playbackAttributes)
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()

                audioFocusRequest = request
                val res = am.requestAudioFocus(request)
                hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                hasAudioFocus
            } else {
                @Suppress("DEPRECATION")
                val res = am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
                hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
                hasAudioFocus
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to request audio focus", e)
            false
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
            hasAudioFocus = false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to abandon audio focus", e)
        }
    }
}
