package com.swimallout.vitaplayer

import android.content.Intent
import android.media.audiofx.Equalizer
import android.widget.Toast
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private var exo: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.volume = 1f
        exo = player
        instance = this

        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // 再生できない形式のとき、無音のまま止まらないように知らせてスキップする
                Toast.makeText(applicationContext, getString(R.string.play_error), Toast.LENGTH_SHORT).show()
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                // イコライザーを使っていた場合のみ、新しいセッションに付け直す
                if (equalizer != null) attachEqualizer()
            }
        })

        session = MediaSession.Builder(this, player).build()
    }

    /** イコライザーは設定画面を開いたときだけ作る (常時接続すると端末によって無音になることがあるため)。 */
    private fun attachEqualizer(): Equalizer? {
        val p = exo ?: return null
        val id = p.audioSessionId
        if (id == C.AUDIO_SESSION_ID_UNSET || id == 0) return null
        equalizer?.let {
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
        equalizer = try {
            Equalizer(0, id).apply {
                val prefs = getSharedPreferences(EQ_PREFS, MODE_PRIVATE)
                val range = bandLevelRange
                for (b in 0 until numberOfBands) {
                    val level = prefs.getInt("band$b", 0).coerceIn(range[0].toInt(), range[1].toInt())
                    setBandLevel(b.toShort(), level.toShort())
                }
                enabled = true
            }
        } catch (e: Exception) {
            null
        }
        return equalizer
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        instance = null
        session?.run {
            player.release()
            release()
        }
        session = null
        exo = null
        super.onDestroy()
    }

    companion object {
        const val EQ_PREFS = "eq"

        @Volatile
        var equalizer: Equalizer? = null

        @Volatile
        private var instance: PlaybackService? = null

        /** 設定画面から呼ぶ。サービスが動いていない/対応していない場合は null。 */
        fun ensureEqualizer(): Equalizer? {
            equalizer?.let { return it }
            return instance?.attachEqualizer()
        }
    }
}
