package xyz.ilmpc.fireplace

import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.PlayerView
import xyz.ilmpc.fireplace.overlay.FireOverlayGLSurfaceView

class MainActivity : ComponentActivity() {
    private lateinit var playbackController: PlaybackController
    private var overlayView: FireOverlayGLSurfaceView? = null
    private var muteIcon: ImageView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        volumeControlStream = AudioManager.STREAM_MUSIC

        setContentView(R.layout.activity_main)

        val playerView = findViewById<PlayerView>(R.id.playerView).apply {
            useController = false
        }
        overlayView = findViewById(R.id.overlayView)
        muteIcon = findViewById(R.id.muteIcon)

        playbackController = PlaybackController(this)
        playbackController.attachPlayerView(playerView)
        syncMuteIcon()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finish()
                }
            },
        )
    }

    override fun onStart() {
        super.onStart()
        playbackController.start()
        syncMuteIcon()
    }

    override fun onResume() {
        super.onResume()
        overlayView?.onResume()
        hideSystemUi()
    }

    override fun onPause() {
        overlayView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        playbackController.release()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                val muted = playbackController.toggleMute()
                muteIcon?.visibility = if (muted) View.VISIBLE else View.GONE
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT -> {
                playbackController.previousVideo()
                return true
            }

            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                playbackController.nextVideo()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun hideSystemUi() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun syncMuteIcon() {
        muteIcon?.visibility = if (playbackController.isMuted()) View.VISIBLE else View.GONE
    }
}