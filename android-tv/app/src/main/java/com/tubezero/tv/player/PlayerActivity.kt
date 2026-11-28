package com.tubezero.tv.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.annotation.OptIn
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.tubezero.tv.data.Http
import com.tubezero.tv.data.Segment
import com.tubezero.tv.data.SponsorBlock
import com.tubezero.tv.data.YouTubeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {

    private lateinit var playerView: PlayerView
    private lateinit var status: TextView
    private var player: ExoPlayer? = null
    private var segments: List<Segment> = emptyList()
    private val skipped = mutableSetOf<Segment>()
    private var skipJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        playerView = PlayerView(this).apply {
            setShowNextButton(false)
            setShowPreviousButton(false)
            controllerShowTimeoutMs = 4000
            setKeepContentOnPlayerReset(true)
        }
        status = TextView(this).apply {
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            text = intent.getStringExtra(EXTRA_TITLE) ?: "Loading…"
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(0xFF000000.toInt())
                addView(playerView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(status, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            },
        )

        val url = intent.getStringExtra(EXTRA_URL) ?: return finish()
        load(url)
    }

    private fun load(url: String) {
        val dataSourceFactory = OkHttpDataSource.Factory(Http.streamClient).setUserAgent(Http.USER_AGENT)
        val exo = ExoPlayer.Builder(this).build().also { player = it }
        playerView.player = exo
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) status.visibility = View.GONE
                if (state == Player.STATE_ENDED) finish()
            }

            override fun onPlayerError(error: PlaybackException) {
                status.visibility = View.VISIBLE
                status.text = "Playback failed: ${error.errorCodeName}"
            }
        })

        lifecycleScope.launch {
            try {
                val info = YouTubeRepository.stream(url)
                status.text = info.name
                val maxHeight = resources.displayMetrics.heightPixels.coerceIn(720, 1080)
                exo.setMediaSource(StreamSelector(dataSourceFactory).build(info, maxHeight))
                exo.prepare()
                exo.playWhenReady = true
                segments = SponsorBlock.segments(info.id)
                if (segments.isNotEmpty()) startSkipLoop(exo)
            } catch (e: Exception) {
                status.text = "Couldn't load this video.\n${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    private fun startSkipLoop(exo: ExoPlayer) {
        skipJob?.cancel()
        skipJob = lifecycleScope.launch {
            while (isActive) {
                val pos = exo.currentPosition
                segments.firstOrNull { it !in skipped && pos >= it.startMs && pos < it.endMs - 500 }?.let { seg ->
                    skipped += seg
                    exo.seekTo(seg.endMs)
                    Toast.makeText(this@PlayerActivity, "Skipped ${SponsorBlock.label(seg.category)}", Toast.LENGTH_SHORT).show()
                }
                delay(500)
            }
        }
    }

    // Lint false positive: the restriction is on AndroidX's internal KeyEventDispatcher, not on
    // apps overriding Activity.dispatchKeyEvent.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val exo = player
        // With the controls hidden, Left/Right skip 10 seconds like the YouTube TV app.
        if (exo != null && event.action == KeyEvent.ACTION_DOWN && !playerView.isControllerFullyVisible) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { exo.seekTo((exo.currentPosition - 10_000).coerceAtLeast(0)); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { exo.seekTo(exo.currentPosition + 10_000); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    exo.playWhenReady = !exo.playWhenReady
                    playerView.showController()
                    return true
                }
            }
        }
        return playerView.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        skipJob?.cancel()
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_TITLE = "title"

        fun intent(context: Context, url: String, title: String) =
            Intent(context, PlayerActivity::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_TITLE, title)
    }
}
