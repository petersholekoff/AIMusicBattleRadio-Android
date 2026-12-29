package top.aimusicbattle.radio.player

import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import top.aimusicbattle.radio.MainActivity
import top.aimusicbattle.radio.data.RadioApi

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val playTracker = PlayReportTracker()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val api = RadioApi.create(applicationContext)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            // Pause or duck for calls, navigation and other media apps.
            .setAudioAttributes(audioAttributes, true)
            // Pause when headphones are unplugged.
            .setHandleAudioBecomingNoisy(true)
            // Keep CPU and Wi-Fi awake while streaming with the screen off.
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            // One broken track shouldn't stop the radio. Network errors are left alone
            // so ExoPlayer can retry and the app can show a meaningful message.
            override fun onPlayerError(error: PlaybackException) {
                if (isTrackSpecificPlaybackError(error.errorCode) && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                playTracker.onMediaItemTransition(mediaItem?.mediaId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playTracker.onPlaybackEnded()
            }

            // Called after the specific callbacks above, including on media item transitions
            // where isPlaying stays true, so every new track gets reported exactly once.
            override fun onEvents(player: Player, events: Player.Events) {
                val mediaId = player.currentMediaItem?.mediaId
                if (playTracker.shouldReport(mediaId, player.isPlaying) && mediaId != null) {
                    serviceScope.launch(Dispatchers.IO) {
                        runCatching { api.reportPlay(mediaId) }
                            .onFailure { Log.w(TAG, "Play report failed for $mediaId", it) }
                    }
                }
            }
        })

        // Tapping the media notification opens the app.
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_EXIT) {
            mediaSession?.player?.run {
                stop()
                clearMediaItems()
            }
            stopSelf()
            return START_NOT_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        /** Sent by MainActivity when the user taps Exit in the app. */
        const val ACTION_EXIT = "top.aimusicbattle.radio.action.EXIT"
        private const val TAG = "PlaybackService"
    }
}
