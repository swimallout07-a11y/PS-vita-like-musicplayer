package com.swimallout.vitaplayer

import android.content.ComponentName
import android.content.ContentUris
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun Song.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(
                    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
                )
                .build()
        )
        .build()

/** 再生サービス (PlaybackService) を操作するためのラッパー。 */
class PlayerController(context: Context) {

    /** 再生リスト(窓)に入っている1曲。v は並びの通し番号で、同じ曲が重複しても区別できる。 */
    data class Entry(val v: Int, val id: Long)

    data class State(
        val mediaId: Long? = null,
        val isPlaying: Boolean = false,
        val shuffle: Boolean = false,
        val repeat: Int = Player.REPEAT_MODE_OFF,
        val durationMs: Long = 0L,
        val hasNext: Boolean = false,
        val hasPrevious: Boolean = false,
        val curV: Int = 0,
        val beforeCount: Int = 0,
        val afterCount: Int = 0,
        /** 現在の曲の前後 (カバーフロー用)。 */
        val entries: List<Entry> = emptyList(),
    )

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var controller: MediaController? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()
    private val future: ListenableFuture<MediaController>

    // 再生リストには前後合計 MAX_TOTAL 曲まで (メタ情報だけ。音声データは再生時に読む)。元の並びは source に持つ。
    private var original: List<Song> = emptyList()
    private var source: List<Song> = emptyList()
    private var shuffleOn = false
    private var shift = 0      // 通し番号 v → source の位置: v + shift
    private var floorV = 0     // これより前の曲は入れない (最初の曲から始める)

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let { rebalance(it) }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            publish()
        }
    }

    init {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                pending.forEach { it(c) }
                pending.clear()
                publish()
            } catch (e: Exception) {
                // サービスに接続できなかった場合は何もしない
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    private fun virt(item: MediaItem): Int = item.mediaMetadata.extras?.getInt(KEY_V, 0) ?: 0

    private fun itemAt(v: Int): MediaItem {
        val song = source[Math.floorMod(v + shift, source.size)]
        val base = song.toMediaItem()
        val md = base.mediaMetadata.buildUpon().setExtras(Bundle().apply { putInt(KEY_V, v) }).build()
        return base.buildUpon().setMediaMetadata(md).build()
    }

    /** 現在の曲より後ろに入れる最後の通し番号。前後の合計が MAX_TOTAL 曲を超えないようにする。 */
    private fun hiOf(cur: Int, repeatAll: Boolean): Int {
        val before = cur - maxOf(floorV, cur - MAX_BEFORE)
        val room = MAX_TOTAL - before
        return if (repeatAll) cur + room else minOf(source.size - 1 - shift, cur + room)
    }

    /** 現在の曲を中心に、前は最大 MAX_BEFORE 曲・前後合計 MAX_TOTAL 曲までに再生リストを整える。 */
    private fun rebalance(c: MediaController, repeatAll: Boolean = c.repeatMode == Player.REPEAT_MODE_ALL) {
        val cnt = c.mediaItemCount
        val ci = c.currentMediaItemIndex
        if (cnt == 0 || source.isEmpty() || ci < 0 || ci >= cnt) return
        val first = virt(c.getMediaItemAt(0))
        val last = virt(c.getMediaItemAt(cnt - 1))
        val cur = virt(c.getMediaItemAt(ci))
        val lo = maxOf(floorV, cur - MAX_BEFORE)
        val hi = hiOf(cur, repeatAll)
        if (hi < last) c.removeMediaItems(cnt - (last - hi), cnt)
        else if (hi > last) c.addMediaItems((last + 1..hi).map { itemAt(it) })
        if (lo > first) c.removeMediaItems(0, lo - first)
        else if (lo < first) c.addMediaItems(0, (lo until first).map { itemAt(it) })
    }

    private var holdUntil = 0L
    private val pubRunnable = Runnable { publish() }

    private fun publish() {
        val c = controller ?: return
        val now = SystemClock.uptimeMillis()
        if (now < holdUntil) {
            handler.removeCallbacks(pubRunnable)
            handler.postDelayed(pubRunnable, holdUntil - now + 5)
            return
        }
        val cnt = c.mediaItemCount
        val ci = c.currentMediaItemIndex
        val list = ArrayList<Entry>()
        if (cnt > 0 && ci in 0 until cnt) {
            for (i in 0 until cnt) {
                val it = c.getMediaItemAt(i)
                val id = it.mediaId.toLongOrNull() ?: continue
                list += Entry(virt(it), id)
            }
        }
        _state.value = State(
            mediaId = c.currentMediaItem?.mediaId?.toLongOrNull(),
            isPlaying = c.isPlaying,
            shuffle = shuffleOn,
            repeat = c.repeatMode,
            durationMs = c.duration.takeIf { it != C.TIME_UNSET } ?: 0L,
            hasNext = c.hasNextMediaItem(),
            hasPrevious = c.hasPreviousMediaItem(),
            curV = c.currentMediaItem?.let { virt(it) } ?: 0,
            beforeCount = ci.coerceAtLeast(0),
            afterCount = (cnt - 1 - ci).coerceAtLeast(0),
            entries = list,
        )
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else pending += block
    }

    fun playQueue(songs: List<Song>, index: Int, shuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        val idx = index.coerceIn(0, songs.lastIndex)
        original = songs
        if (shuffle != null) shuffleOn = shuffle
        source = if (shuffleOn) listOf(songs[idx]) + spreadDuplicates(songs.filterIndexed { i, _ -> i != idx }.shuffled(), songs[idx]) else songs
        val cur = if (shuffleOn) 0 else idx
        shift = 0
        floorV = cur
        withController { c ->
            c.shuffleModeEnabled = false
            // 最初の曲: 前0曲・後ろは上限まで
            val hi = hiOf(cur, c.repeatMode == Player.REPEAT_MODE_ALL)
            c.setMediaItems((cur..hi).map { itemAt(it) }, 0, 0L)
            c.prepare()
            c.play()
        }
    }

    fun togglePlay() = withController { c ->
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition(0)
            c.play()
        }
    }

    fun next() = withController { it.seekToNext() }

    fun previous() = withController { it.seekToPrevious() }

    /** ジャケットのスワイプ用: 常に前/次の曲へ移る (曲の頭に戻らない)。 */
    fun nextItem() = withController { it.seekToNextMediaItem() }

    fun previousItem() = withController { it.seekToPreviousMediaItem() }

    /** 勢いよくスワイプしたとき: k 曲まとめて移動 (負なら戻る)。 */
    fun skipBy(k: Int) = withController { c ->
        val t = (c.currentMediaItemIndex + k).coerceIn(0, maxOf(0, c.mediaItemCount - 1))
        c.seekTo(t, 0L)
    }

    private val handler = Handler(Looper.getMainLooper())
    private val _sleepAt = MutableStateFlow(0L)
    val sleepAt: StateFlow<Long> = _sleepAt.asStateFlow()

    /** スリープタイマー: 指定分後に再生を止める (0 で解除)。 */
    fun setSleepTimer(minutes: Int) {
        handler.removeCallbacksAndMessages(null)
        if (minutes <= 0) {
            _sleepAt.value = 0L
            return
        }
        _sleepAt.value = System.currentTimeMillis() + minutes * 60_000L
        handler.postDelayed({
            controller?.pause()
            _sleepAt.value = 0L
        }, minutes * 60_000L)
    }

    fun seekTo(ms: Long) = withController { it.seekTo(ms) }

    fun toggleShuffle() = withController { c ->
        val cnt = c.mediaItemCount
        val ci = c.currentMediaItemIndex
        if (cnt == 0 || source.isEmpty() || ci !in 0 until cnt) {
            shuffleOn = !shuffleOn
            publish()
            return@withController
        }
        val vc = virt(c.getMediaItemAt(ci))
        val curSong = source[Math.floorMod(vc + shift, source.size)]
        shuffleOn = !shuffleOn
        source = if (shuffleOn) listOf(curSong) + spreadDuplicates(original.filter { it.id != curSong.id }.shuffled(), curSong) else original
        val pos = if (shuffleOn) 0 else original.indexOfFirst { it.id == curSong.id }.coerceAtLeast(0)
        shift = pos - vc
        floorV = vc
        if (ci + 1 < cnt) c.removeMediaItems(ci + 1, cnt)
        if (ci > 0) c.removeMediaItems(0, ci)
        val hi = hiOf(vc, c.repeatMode == Player.REPEAT_MODE_ALL)
        if (hi > vc) c.addMediaItems((vc + 1..hi).map { itemAt(it) })
        publish()
    }

    fun cycleRepeat() = withController { c ->
        val m = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        c.repeatMode = m
        rebalance(c, repeatAll = m == Player.REPEAT_MODE_ALL)
    }

    fun position(): Long = controller?.currentPosition ?: 0L

    // ---- 再生リストの編集 ----

    /** 現在の曲を動かさずに、前後の曲だけを差し替える (途中経過を画面に出さないよう、少しのあいだ通知を保留する)。 */
    private fun refill(c: MediaController) {
        val cnt = c.mediaItemCount
        val ci = c.currentMediaItemIndex
        if (cnt == 0 || ci !in 0 until cnt || source.isEmpty()) return
        val vc = virt(c.getMediaItemAt(ci))
        val lo = maxOf(floorV, vc - MAX_BEFORE)
        val hi = hiOf(vc, c.repeatMode == Player.REPEAT_MODE_ALL)
        holdUntil = SystemClock.uptimeMillis() + 200
        val after = if (hi > vc) (vc + 1..hi).map { itemAt(it) } else emptyList()
        c.replaceMediaItems(ci + 1, cnt, after)
        val before = if (lo < vc) (lo until vc).map { itemAt(it) } else emptyList()
        c.replaceMediaItems(0, ci, before)
        publish()
    }

    private fun srcPos(v: Int) = Math.floorMod(v + shift, source.size)

    /** 通し番号 v の曲を再生リストから外す (再生中の曲は外せない)。 */
    fun removeEntry(v: Int) = withController { c ->
        val ci = c.currentMediaItemIndex
        if (c.mediaItemCount == 0 || ci < 0 || source.size <= 1) return@withController
        val vc = virt(c.getMediaItemAt(ci))
        if (v == vc) return@withController
        val cp = srcPos(vc)
        val p = srcPos(v)
        val song = source[p]
        val list = source.toMutableList()
        list.removeAt(p)
        val cp2 = if (p < cp) cp - 1 else cp
        source = list
        if (shuffleOn) {
            val o = original.toMutableList()
            val oi = o.indexOfFirst { it.id == song.id }
            if (oi >= 0) o.removeAt(oi)
            original = o
        } else {
            original = list
        }
        shift = cp2 - vc
        if (v < vc) floorV += 1
        refill(c)
    }

    /** 通し番号 fromV の曲を、toV の位置へ移す。 */
    fun moveEntry(fromV: Int, toV: Int) = withController { c ->
        val ci = c.currentMediaItemIndex
        if (c.mediaItemCount == 0 || ci < 0 || fromV == toV || source.size <= 1) return@withController
        val vc = virt(c.getMediaItemAt(ci))
        if (fromV == vc) return@withController   // 再生中の曲は動かさない
        val cp = srcPos(vc)
        val pf = srcPos(fromV)
        val pt = srcPos(toV)
        val list = source.toMutableList()
        val song = list.removeAt(pf)
        list.add(pt, song)
        var cp2 = if (pf < cp) cp - 1 else cp
        if (pt <= cp2) cp2 += 1
        source = list
        if (!shuffleOn) original = list
        shift = cp2 - vc
        val fromBefore = fromV < vc
        val toBefore = if (fromV < vc) toV < vc else toV <= vc
        if (fromBefore && !toBefore) floorV += 1
        if (!fromBefore && toBefore) floorV -= 1
        refill(c)
    }

    /** 現在の曲の次に差し込む (「次に再生」)。 */
    fun playNext(songs: List<Song>) {
        if (songs.isEmpty()) return
        val c = controller
        if (c == null || c.mediaItemCount == 0 || source.isEmpty()) {
            playQueue(songs, 0)
            return
        }
        val ci = c.currentMediaItemIndex
        val vc = virt(c.getMediaItemAt(ci))
        val cp = srcPos(vc)
        val curSong = source[cp]
        val list = source.toMutableList()
        list.addAll(cp + 1, songs)
        source = list
        if (shuffleOn) {
            val o = original.toMutableList()
            val oi = o.indexOfFirst { it.id == curSong.id }
            o.addAll(if (oi >= 0) oi + 1 else o.size, songs)
            original = o
        } else {
            original = list
        }
        shift = cp - vc
        refill(c)
    }

    fun release() {
        controller?.removeListener(listener)
        MediaController.releaseFuture(future)
        controller = null
    }

    /** 同じ曲 (曲名とアーティストが同じで、アルバムだけ違うもの) がシャッフルで連続しないように、離して並べ直す。 */
    private fun spreadDuplicates(list: List<Song>, first: Song?): List<Song> {
        fun key(s: Song) = s.title.trim().lowercase() + "\u0000" + s.artist.trim().lowercase()
        val out = list.toMutableList()
        var prev = first?.let { key(it) }
        for (i in out.indices) {
            if (key(out[i]) == prev) {
                val dup = key(out[i])
                // 後ろから、直前の曲とも違い、入れ替えた先の両隣とも重ならないものを探す
                for (j in i + 1 until out.size) {
                    val kj = key(out[j])
                    if (kj == prev) continue
                    val l = if (j - 1 == i) null else key(out[j - 1])
                    val r = if (j + 1 < out.size) key(out[j + 1]) else null
                    if (l == dup || r == dup) continue
                    val t = out[i]; out[i] = out[j]; out[j] = t
                    break
                }
            }
            prev = key(out[i])
        }
        return out
    }

    private companion object {
        const val MAX_BEFORE = 100   // 現在の曲より前に残す最大曲数
        const val MAX_TOTAL = 200    // 前後の合計の上限
        const val KEY_V = "v"
    }
}
