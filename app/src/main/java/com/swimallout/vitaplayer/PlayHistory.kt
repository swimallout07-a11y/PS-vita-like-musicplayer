package com.swimallout.vitaplayer

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** 再生履歴。「曲ID<TAB>時刻(ms)」を filesDir/history.tsv に追記していく。 */
object PlayHistory {
    class Play(val songId: Long, val at: Long)

    var version by mutableIntStateOf(0)
        private set
    private var loaded = false
    private val plays = ArrayList<Play>()

    private fun file(ctx: Context) = File(ctx.filesDir, "history.tsv")

    @Synchronized
    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        try {
            val f = file(ctx)
            if (f.exists()) f.forEachLine { l ->
                val p = l.split('\t')
                val id = p.getOrNull(0)?.toLongOrNull() ?: return@forEachLine
                val t = p.getOrNull(1)?.toLongOrNull() ?: return@forEachLine
                plays += Play(id, t)
            }
        } catch (_: Exception) {}
        version++
    }

    @Synchronized
    fun add(ctx: Context, songId: Long) {
        load(ctx)
        val now = System.currentTimeMillis()
        plays += Play(songId, now)
        try { file(ctx).appendText("$songId\t$now\n") } catch (_: Exception) {}
        version++
    }

    @Synchronized
    fun clear(ctx: Context) {
        plays.clear()
        try { file(ctx).delete() } catch (_: Exception) {}
        version++
    }

    @Synchronized
    fun all(): List<Play> { @Suppress("UNUSED_EXPRESSION") version; return plays.toList() }
}

/** 一定時間 (30秒か曲の半分の短いほう) 聴いたら、1回の再生として記録する。サービス側で動くので、画面が閉じていても記録される。 */
class HistoryRecorder(private val ctx: Context, private val player: androidx.media3.common.Player) {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var accMs = 0L
    private var recorded = false
    private var curId: String? = null
    private val tick = object : Runnable {
        override fun run() {
            if (player.isPlaying) {
                val id = player.currentMediaItem?.mediaId
                if (id != curId) { curId = id; accMs = 0; recorded = false }
                accMs += 1000
                val dur = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
                val need = minOf(30_000L, dur / 2).coerceAtLeast(4_000L)
                if (!recorded && accMs >= need) {
                    recorded = true
                    id?.toLongOrNull()?.let { PlayHistory.add(ctx, it) }
                }
                handler.postDelayed(this, 1000)
            }
        }
    }

    init {
        PlayHistory.load(ctx)
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                curId = mediaItem?.mediaId; accMs = 0; recorded = false
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                handler.removeCallbacks(tick)
                if (isPlaying) handler.postDelayed(tick, 1000)
            }
            override fun onPositionDiscontinuity(
                oldPosition: androidx.media3.common.Player.PositionInfo,
                newPosition: androidx.media3.common.Player.PositionInfo,
                reason: Int,
            ) {
                // 頭に戻って聴き直したときは、また1回として数える
                if (reason == androidx.media3.common.Player.DISCONTINUITY_REASON_SEEK && newPosition.positionMs < 2000L && oldPosition.positionMs > 10_000L) {
                    accMs = 0; recorded = false
                }
            }
        })
    }
}
