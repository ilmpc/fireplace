package xyz.ilmpc.fireplace

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.annotation.RawRes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.core.content.edit

class PlaybackController(
    private val context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var videoPlayer: ExoPlayer? = null
    private var audioPlayer: ExoPlayer? = null
    private var playerView: PlayerView? = null

    private var currentIndex = 0
    private val playlist: List<MediaItem> =
        listOf(
            mediaItemForRawRes(R.raw.fire_free),
            mediaItemForRawRes(R.raw.fire_fobos),
        )

    private val sharedAudio: MediaItem = mediaItemForRawRes(R.raw.audio)

    private var isMuted = prefs.getBoolean(KEY_MUTED, false)

    fun isMuted(): Boolean = isMuted

    fun attachPlayerView(view: PlayerView) {
        playerView = view
        videoPlayer?.let { view.player = it }
    }

    fun start() {
        if (videoPlayer == null) {
            videoPlayer = ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        // If a device can't decode one file, try the other.
                        nextVideo()
                    }
                })
            }
            // Video is expected to be silent (audio was split into audio.m4a).
            // Keep video volume at 0 in case the container still has an audio track.
            videoPlayer?.volume = 0f

            playerView?.player = videoPlayer
        }

        if (audioPlayer == null) {
            audioPlayer = ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    /* handleAudioFocus= */ true,
                )
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        // Try to restart audio if a transient error occurs.
                        setMediaItem(sharedAudio, /* startPositionMs= */ 0L)
                        prepare()
                        playWhenReady = true
                    }
                })
            }
        }

        val vp = videoPlayer ?: return
        if (vp.mediaItemCount == 0) setVideoIndex(currentIndex)
        vp.prepare()
        vp.playWhenReady = true

        val ap = audioPlayer ?: return
        if (ap.mediaItemCount == 0) {
            ap.setMediaItem(sharedAudio, /* startPositionMs= */ 0L)
        }
        ap.prepare()
        ap.playWhenReady = true

        // Apply current mute state.
        applyMute()
    }

    fun release() {
        playerView?.player = null
        videoPlayer?.release()
        audioPlayer?.release()
        videoPlayer = null
        audioPlayer = null
    }

    fun nextVideo() {
        setVideoIndex((currentIndex + 1) % playlist.size)
    }

    fun previousVideo() {
        setVideoIndex((currentIndex - 1 + playlist.size) % playlist.size)
    }

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        prefs.edit { putBoolean(KEY_MUTED, isMuted) }
        applyMute()
        return isMuted
    }

    private fun applyMute() {
        val ap = audioPlayer ?: return
        ap.volume = if (isMuted) 0f else 1f
        // Keep audio playback running; muting is handled via volume.
        ap.playWhenReady = true
    }

    private fun setVideoIndex(index: Int) {
        val p = videoPlayer ?: return
        currentIndex = index.coerceIn(0, playlist.lastIndex)
        p.setMediaItem(playlist[currentIndex], /* startPositionMs= */ 0L)
        p.prepare()
        p.playWhenReady = true
    }

    private fun mediaItemForRawRes(@RawRes resId: Int): MediaItem {
        val uri =
            Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .path(resId.toString())
                .build()
        return MediaItem.fromUri(uri)
    }

    private companion object {
        private const val PREFS_NAME = "playback_controller"
        private const val KEY_MUTED = "muted"
    }
}


