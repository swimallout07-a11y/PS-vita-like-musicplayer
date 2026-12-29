package com.swimallout.vitaplayer

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 曲ごとの音声情報 (サンプルレート・ビット深度・ビットレート)。フォーマット別の分類に使う。
 * ファイルのヘッダだけを読み、結果は filesDir/audioinfo.tsv に保存する (2回目からは読み直さない)。
 */
object AudioInfoStore {
    class Info(val sr: Int, val bits: Int, val kbps: Int, val lossless: Boolean)

    var version by mutableIntStateOf(0)
        private set
    var progress by mutableStateOf("")
        private set
    private val map = HashMap<Long, Info>()
    private var loaded = false
    private var scanning = false

    private fun file(ctx: Context) = File(ctx.filesDir, "audioinfo.tsv")

    @Synchronized
    private fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        try {
            file(ctx).forEachLine { l ->
                val p = l.split('\t')
                if (p.size >= 5) map[p[0].toLong()] = Info(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4] == "1")
            }
        } catch (_: Exception) {}
    }

    fun get(id: Long): Info? = synchronized(this) { map[id] }

    private fun bucket(k: Int) = when {
        k <= 0 -> ""
        k <= 128 -> " 128kbps以下"
        k <= 256 -> " 129〜256kbps"
        else -> " 257kbps以上"
    }

    /** フォーマット別の分類名。ハイレゾ (16bitを超える or 48kHzを超える) とロスレスを分け、MP3/AACはビットレートで3段階に分ける。 */
    fun label(s: Song): String {
        @Suppress("UNUSED_VARIABLE") val v = version
        val f = s.format.ifBlank { "その他" }
        val i = get(s.id)
        fun lossless(name: String) = if (i == null || i.sr <= 0) name else name + if (i.bits > 16 || i.sr > 48000) " ハイレゾ" else " ロスレス"
        return when {
            f == "FLAC" || f == "WAV" || f == "AIFF" -> lossless(f)
            f.startsWith("M4A") -> when {
                i == null || i.sr <= 0 -> "M4A"
                i.lossless -> lossless("ALAC")
                else -> "AAC" + bucket(i.kbps)
            }
            f == "MP3" -> if (i == null || i.sr <= 0) "MP3" else "MP3" + bucket(i.kbps)
            f == "AAC" -> if (i == null || i.sr <= 0) "AAC" else "AAC" + bucket(i.kbps)
            else -> f
        }
    }

    private val order = listOf("FLAC ハイレゾ", "FLAC ロスレス", "ALAC ハイレゾ", "ALAC ロスレス", "WAV ハイレゾ", "WAV ロスレス", "AIFF ハイレゾ", "AIFF ロスレス",
        "MP3 257", "MP3 129", "MP3 128", "AAC 257", "AAC 129", "AAC 128")

    fun rank(label: String): Int = order.indexOfFirst { label.startsWith(it) }.let { if (it < 0) 100 else it }

    private fun needs(s: Song) = s.format.let { it == "FLAC" || it == "WAV" || it == "AIFF" || it == "MP3" || it == "AAC" || it.startsWith("M4A") }

    private fun read(ctx: Context, s: Song): Info {
        java.util.logging.Logger.getLogger("org.jaudiotagger").level = java.util.logging.Level.OFF
        val ext = when (s.format) { "FLAC" -> "flac"; "WAV" -> "wav"; "AIFF" -> "aiff"; "MP3" -> "mp3"; "AAC" -> "aac"; else -> "m4a" }
        val cache = File(ctx.cacheDir, "ainfo").apply { mkdirs() }
        val link = File(cache, "${s.id}.$ext")
        fun hdr(f: File): Info {
            val h = org.jaudiotagger.audio.AudioFileIO.read(f).audioHeader
            return Info(h.sampleRateAsNumber, h.bitsPerSample, (h.bitRateAsNumber).toInt(), h.isLossless)
        }
        try {
            ctx.contentResolver.openFileDescriptor(s.uri, "r")?.use { pfd ->
                link.delete()
                android.system.Os.symlink("/proc/self/fd/${pfd.fd}", link.path)
                try { return hdr(link) } finally { link.delete() }
            }
        } catch (_: Throwable) { link.delete() }
        return Info(0, 0, 0, false)
    }

    /** まだ調べていない曲を、バックグラウンドで順番に調べる。 */
    suspend fun scan(ctx: Context, songs: List<Song>) {
        if (scanning) return
        scanning = true
        try {
            withContext(Dispatchers.IO) {
                load(ctx)
                val todo = songs.filter { needs(it) && get(it.id) == null }
                if (todo.isEmpty()) return@withContext
                val out = file(ctx)
                var n = 0
                val sb = StringBuilder()
                for (s in todo) {
                    val i = try { read(ctx, s) } catch (_: Throwable) { Info(0, 0, 0, false) }
                    synchronized(this@AudioInfoStore) { map[s.id] = i }
                    sb.append("${s.id}\t${i.sr}\t${i.bits}\t${i.kbps}\t${if (i.lossless) 1 else 0}\n")
                    n++
                    if (n % 50 == 0) {
                        try { out.appendText(sb.toString()) } catch (_: Exception) {}
                        sb.setLength(0)
                        progress = "音声情報を調べています… $n / ${todo.size}"
                        version++
                    }
                }
                try { out.appendText(sb.toString()) } catch (_: Exception) {}
                progress = ""
                version++
            }
        } finally { scanning = false }
    }

    fun ensureLoaded(ctx: Context) { load(ctx); version++ }
}
