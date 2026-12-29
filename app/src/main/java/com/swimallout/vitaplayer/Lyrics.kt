package com.swimallout.vitaplayer

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

/**
 * 歌詞。ファイルに埋め込まれた歌詞 (ID3 USLT / FLAC LYRICS / M4A ©lyr) を最優先にし、
 * 無いときだけ LRCLIB (https://lrclib.net、無料・キー不要の公開API) から取得する。
 * タイムスタンプ付き (LRC形式) なら、再生位置に合わせて歌詞が進む。
 */
object Lyrics {
    class Line(val ms: Long, val text: String)
    class Result(val lines: List<Line>, val synced: Boolean, val source: String)

    private fun dir(ctx: Context) = File(ctx.filesDir, "lyrics").apply { mkdirs() }

    private val stamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String, source: String): Result? {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (text.isBlank()) return null
        val synced = ArrayList<Line>()
        for (l in text.split('\n')) {
            val ms = stamp.findAll(l).toList()
            if (ms.isEmpty()) continue
            val body = l.substring(ms.last().range.last + 1).trim()
            for (m in ms) {
                val mm = m.groupValues[1].toLong()
                val ss = m.groupValues[2].toLong()
                val fr = m.groupValues[3].let { if (it.isEmpty()) 0L else (it.padEnd(3, '0').take(3).toLong()) }
                synced += Line(mm * 60_000 + ss * 1000 + fr, body)
            }
        }
        // [ar:...] [ti:...] などのメタ情報だけの行は、上で除外される (時刻の形ではないため)
        if (synced.size >= 3) return Result(synced.sortedBy { it.ms }, true, source)
        val plain = text.split('\n').filterNot { it.trim().matches(Regex("""\[[a-zA-Z]+:.*]""")) }.map { Line(-1, it.trimEnd()) }
        return Result(plain, false, source)
    }

    /** 埋め込み歌詞を読む。ファイルの全体はコピーせず、/proc/self/fd 経由で読む (だめならコピー)。 */
    private fun readEmbedded(ctx: Context, s: Song): String? {
        java.util.logging.Logger.getLogger("org.jaudiotagger").level = java.util.logging.Level.OFF
        var name = "a.mp3"
        ctx.contentResolver.query(s.uri, arrayOf(android.provider.MediaStore.Audio.Media.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        val ext = name.substringAfterLast('.', "mp3")
        val cache = File(ctx.cacheDir, "lyr").apply { mkdirs() }
        val link = File(cache, "${s.id}.$ext")
        fun fromFile(f: File): String? {
            val af = org.jaudiotagger.audio.AudioFileIO.read(f)
            val tag = af.tag ?: return null
            var t = try { tag.getFirst(org.jaudiotagger.tag.FieldKey.LYRICS) } catch (_: Exception) { "" }
            if (t.isNullOrBlank()) t = try { tag.getFirst("UNSYNCEDLYRICS") } catch (_: Exception) { "" }
            if (t.isNullOrBlank()) t = try { tag.getFirst("SYNCEDLYRICS") } catch (_: Exception) { "" }
            return t?.takeIf { it.isNotBlank() }
        }
        try {
            ctx.contentResolver.openFileDescriptor(s.uri, "r")?.use { pfd ->
                link.delete()
                android.system.Os.symlink("/proc/self/fd/${pfd.fd}", link.path)
                try { return fromFile(link) } finally { link.delete() }
            }
        } catch (_: Throwable) { link.delete() }
        // 予備: コピーして読む
        return try {
            val tmp = File(cache, "${s.id}c.$ext")
            try {
                ctx.contentResolver.openInputStream(s.uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                fromFile(tmp)
            } finally { tmp.delete() }
        } catch (_: Throwable) { null }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun fromLrclib(s: Song): String? {
        val dur = (s.durationMs / 1000).toInt()
        val base = "https://lrclib.net/api"
        fun pick(o: JSONObject): String? {
            if (o.optBoolean("instrumental")) return null
            return o.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                ?: o.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        }
        try {
            val get = "$base/get?artist_name=${enc(s.artist)}&track_name=${enc(s.title)}&album_name=${enc(s.album)}&duration=$dur"
            ArtistPhotos.download(get, 2 * 1024 * 1024)?.let { pick(JSONObject(String(it))) }?.let { return it }
        } catch (_: Throwable) {}
        try {
            val sr = "$base/search?track_name=${enc(s.title)}&artist_name=${enc(s.artist)}"
            val arr = ArtistPhotos.download(sr, 4 * 1024 * 1024)?.let { JSONArray(String(it)) } ?: return null
            var best: JSONObject? = null
            var bestD = Int.MAX_VALUE
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (pick(o) == null) continue
                val d = kotlin.math.abs(o.optInt("duration") - dur)
                if (d < bestD) { bestD = d; best = o }
            }
            if (best != null && bestD <= 5) return pick(best)
        } catch (_: Throwable) {}
        return null
    }

    /** 歌詞を読み込む。結果は端末内に保存して、次からは通信しない。見つからないときは null。 */
    suspend fun load(ctx: Context, s: Song, retryNet: Boolean = false): Result? = withContext(Dispatchers.IO) {
        val d = dir(ctx)
        val f = File(d, "${s.id}.txt")
        val none = File(d, "${s.id}.none")
        if (!retryNet && f.exists()) {
            val t = f.readText()
            val src = t.substringBefore('\n')
            return@withContext parse(t.substringAfter('\n', ""), src)
        }
        // 1. 埋め込み
        val emb = try { readEmbedded(ctx, s) } catch (_: Throwable) { null }
        if (emb != null) {
            f.writeText("埋め込み\n$emb")
            return@withContext parse(emb, "埋め込み")
        }
        // 2. LRCLIB (前に見つからなかった曲は、7日たつまで探し直さない)
        if (!retryNet && none.exists() && System.currentTimeMillis() - none.lastModified() < 7 * 24 * 3600_000L) return@withContext null
        val net = fromLrclib(s)
        if (net != null) {
            f.writeText("LRCLIB\n$net")
            none.delete()
            return@withContext parse(net, "LRCLIB")
        }
        none.writeText("x")
        null
    }

    /** 埋め込みでない保存済みの歌詞を消して、次回また探す。 */
    fun forget(ctx: Context, s: Song) {
        File(dir(ctx), "${s.id}.txt").delete()
        File(dir(ctx), "${s.id}.none").delete()
    }
}
