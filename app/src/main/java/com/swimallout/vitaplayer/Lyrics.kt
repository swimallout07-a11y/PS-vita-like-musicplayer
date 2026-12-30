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

    /** 歌詞を保存・削除したら増やす。表示側がこれを見て読み込み直す */
    val revState = androidx.compose.runtime.mutableIntStateOf(0)

    /** 編集用に、いま使われている歌詞の元の文章を返す (手入力 → 保存済み → 埋め込み の順。なければ空) */
    suspend fun rawFor(ctx: Context, s: Song): String = withContext(Dispatchers.IO) {
        val d = dir(ctx)
        val man = File(d, "${s.id}.manual.txt")
        if (man.exists()) return@withContext runCatching { man.readText() }.getOrDefault("")
        val f = File(d, "${s.id}.txt")
        if (f.exists()) return@withContext runCatching { f.readText().substringAfter('\n', "") }.getOrDefault("")
        runCatching { readEmbedded(ctx, s) }.getOrNull() ?: ""
    }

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

    // 確認用: 探した結果の記録 (見つからなかったとき、画面に出す)
    private val dbg = StringBuilder()
    @Volatile var debug: String = ""
    private fun note(s: String) { synchronized(dbg) { dbg.append(s).append('\n') } }
    private fun host(u: String) = runCatching { java.net.URL(u).host }.getOrDefault(u.take(30))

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

    // ---- 以下の2つは Lyrica (https://github.com/Wilooper/Lyrica, MIT License, (c) 2026 Wilooper & thinkely) の取得先と手順を参考にした ----
    private fun httpGet(url: String): String? {
        val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection)
        return try {
            c.connectTimeout = 8000; c.readTimeout = 12000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; SM-S911B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
            c.setRequestProperty("Accept", "application/json, text/plain, */*")
            val rc = c.responseCode
            if (rc != 200) { val eb = runCatching { c.errorStream?.use { String(it.readBytes().take(120).toByteArray()) } }.getOrNull().orEmpty().replace("\n", " "); note("${host(url)}: HTTP $rc $eb"); null } else c.inputStream.use { String(it.readBytes().let { b -> if (b.size > 2_000_000) ByteArray(0) else b }) }
        } catch (e: Throwable) { note("${host(url)}: ${e.javaClass.simpleName} ${e.message ?: ""}".take(90)); null } finally { c.disconnect() }
    }

    fun msToLrc(ms: Long): String {
        val cs = (ms / 10) % 100; val s = (ms / 1000) % 60; val m = ms / 60000
        return "[%02d:%02d.%02d]".format(m, s, cs)
    }

    /** lrcmux (Musixmatch の集約API、キー不要)。行ごとの同期つき */
    private fun fromLrcmux(s: Song): String? {
        try {
            val a0 = enc(s.artist); val t0 = enc(s.title)
            // 取得元の指定 (sources=musixmatch) は、いまは受け付けられない ("invalid source")。指定しないで探す
            val body = httpGet("https://api.lrcmux.dev/get?artist=$a0&title=$t0&format=json&level=line")
                ?: httpGet("https://api.lrcmux.dev/get?artist=$a0&title=$t0") ?: return null
            val o = JSONObject(body)
            val lines = o.optJSONArray("lines") ?: run { note("lrcmux: 歌詞なし (${body.take(60)})"); return null }
            val d = o.optJSONObject("track")?.optLong("duration") ?: 0L
            // 長さが分かるときは、違う曲を除くために照合する (秒/ミリ秒どちらでも来うる)
            if (d > 0) { val sec = if (d > 10000) d / 1000 else d; if (kotlin.math.abs(sec - s.durationMs / 1000) > 8) { note("lrcmux: 長さが違う ($sec 秒)"); return null } }
            val sb = StringBuilder()
            var timed = 0
            for (i in 0 until lines.length()) {
                val ln = lines.optJSONObject(i) ?: continue
                val text = ln.optString("text")
                if (ln.has("start") && !ln.isNull("start")) { sb.append(msToLrc(ln.optLong("start"))); timed++ }
                sb.append(text).append('\n')
            }
            return if (sb.isBlank() || sb.length < 20) null else sb.toString()
        } catch (_: Throwable) { return null }
    }

    /** SimpMusic の公開API (YouTube Music の曲ID経由) */
    private fun fromSimpMusic(s: Song): String? {
        try {
            val sb = httpGet("https://api-lyrics.simpmusic.org/v1/search?q=${enc(s.title + " " + s.artist)}") ?: return null
            val root = JSONObject(sb)
            val arr = root.optJSONArray("data") ?: run { note("simpmusic: データなし (${sb.take(60)})"); return null }
            if (arr.length() == 0) { note("simpmusic: 0件"); return null }
            fun norm(x: String) = x.lowercase().filter { it.isLetterOrDigit() }
            val tn = norm(s.title)
            for (i in 0 until minOf(arr.length(), 5)) {
                val f = arr.optJSONObject(i) ?: continue
                val nm = norm(f.optString("title", f.optString("songTitle")))
                if (tn.isEmpty() || !(nm.contains(tn) || tn.contains(nm))) continue
                val dur = f.optLong("durationSeconds", f.optLong("duration", 0L))
                if (dur > 0 && kotlin.math.abs(dur - s.durationMs / 1000) > 8) continue
                // 検索結果にそのまま歌詞が入っているものと、曲IDで取り直すものがある
                var d: JSONObject? = f
                if (!f.has("syncedLyrics") && !f.has("plainLyrics")) {
                    val id = f.optString("videoId", f.optString("id"))
                    if (id.isBlank()) continue
                    val r = httpGet("https://api-lyrics.simpmusic.org/v1/$id") ?: continue
                    val dd = JSONObject(r).opt("data")
                    d = when (dd) { is JSONObject -> dd; is org.json.JSONArray -> dd.optJSONObject(0); else -> null }
                }
                val synced = d?.optString("syncedLyrics").orEmpty().ifBlank { d?.optString("lrc").orEmpty() }
                val plain = d?.optString("plainLyrics").orEmpty().ifBlank { d?.optString("lyrics").orEmpty() }
                val out = synced.ifBlank { plain }
                if (out.length >= 20) return out
            }
            return null
        } catch (_: Throwable) { return null }
    }

    /**
     * NetEase Cloud Music の公開API (キー不要) から探す。日本語の曲にも強い。
     * 曲名が合い、長さが近いものだけを採用する (別の曲の歌詞が出ないように)。
     */
    private fun fromNetEase(s: Song): String? {
        fun norm(x: String) = x.lowercase().filter { it.isLetterOrDigit() }
        fun call(url: String, post: String?): String? {
            val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection)
            return try {
                c.connectTimeout = 8000; c.readTimeout = 10000
                c.setRequestProperty("Referer", "https://music.163.com")
                c.setRequestProperty("Cookie", "appver=2.0.2")
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                if (post != null) {
                    c.requestMethod = "POST"; c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    c.outputStream.use { it.write(post.toByteArray()) }
                }
                val rc = c.responseCode
                if (rc != 200) { note("${host(url)}: HTTP $rc"); null } else c.inputStream.use { String(it.readBytes().let { b -> if (b.size > 2_000_000) ByteArray(0) else b }) }
            } catch (e: Throwable) { note("${host(url)}: ${e.javaClass.simpleName} ${e.message ?: ""}".take(90)); null } finally { c.disconnect() }
        }
        try {
            val dur = s.durationMs / 1000
            // 短い曲名 (「光」など) は、曲名+アーティストだけだと別の曲ばかり返るので、曲名だけの検索も重ねる
            val songs = org.json.JSONArray()
            val seen = HashSet<Long>()
            for (q in listOf("${s.title} ${s.artist}".trim(), s.title.trim())) {
                val body = call("https://music.163.com/api/search/get", "s=${enc(q)}&type=1&limit=20&offset=0") ?: continue
                val arr = JSONObject(body).optJSONObject("result")?.optJSONArray("songs") ?: continue
                for (i in 0 until arr.length()) { val o = arr.optJSONObject(i) ?: continue; if (seen.add(o.optLong("id"))) songs.put(o) }
            }
            if (songs.length() == 0) { note("NetEase: 検索結果なし"); return null }
            val tn = norm(s.title)
            var bestId = -1L
            val cand = ArrayList<String>()
            var bestScore = Int.MAX_VALUE
            for (i in 0 until songs.length()) {
                val o = songs.optJSONObject(i) ?: continue
                val name = norm(o.optString("name"))
                if (tn.isEmpty() || !(name.contains(tn) || tn.contains(name))) { cand += "x:${o.optString("name")}"; continue }
                val d = kotlin.math.abs(o.optLong("duration") / 1000 - dur)
                if (d > 10) { cand += "${o.optString("name")}(${o.optLong("duration") / 1000}s)"; continue }
                val ar = o.optJSONArray("artists")
                var artistOk = 0
                if (ar != null) for (j in 0 until ar.length()) {
                    val an = norm(ar.optJSONObject(j)?.optString("name") ?: "")
                    val sa = norm(s.artist)
                    if (an.isNotEmpty() && sa.isNotEmpty() && (sa.contains(an) || an.contains(sa))) artistOk = 1
                }
                val score = d.toInt() * 2 + (1 - artistOk) * 5
                if (score < bestScore) { bestScore = score; bestId = o.optLong("id") }
            }
            if (bestId < 0) { note("NetEase: 候補なし 自分=${s.title} ${dur}s / ${cand.take(8).joinToString(" | ")}".take(300)); return null }
            val lj = call("https://music.163.com/api/song/lyric?id=$bestId&lv=-1&kv=-1&tv=-1", null) ?: return null
            val lrc = JSONObject(lj).optJSONObject("lrc")?.optString("lyric")?.trim().orEmpty()
            if (lrc.isBlank() || lrc.length < 20 || lrc.contains("纯音乐")) return null
            return lrc
        } catch (_: Throwable) { return null }
    }

    private const val NONE_VER = "v2-netease-lrcmux-simpmusic"

    /** 歌詞を読み込む。結果は端末内に保存して、次からは通信しない。見つからないときは null。 */
    suspend fun load(ctx: Context, s: Song, retryNet: Boolean = false): Result? = withContext(Dispatchers.IO) {
        val d = dir(ctx)
        val f = File(d, "${s.id}.txt")
        val none = File(d, "${s.id}.none")
        // 自分で貼り付けた/選んだ歌詞は、いつでも最優先 (ネットの再検索では消えない)
        val man = File(d, "${s.id}.manual.txt")
        if (man.exists()) { parse(man.readText(), "手入力")?.let { return@withContext it } }
        if (!retryNet && f.exists()) {
            val t = f.readText()
            val src = t.substringBefore('\n')
            return@withContext parse(t.substringAfter('\n', ""), src)
        }
        synchronized(dbg) { dbg.setLength(0) }
        // 1. 埋め込み
        val emb = try { readEmbedded(ctx, s) } catch (_: Throwable) { null }
        if (emb != null) {
            f.writeText("埋め込み\n$emb")
            return@withContext parse(emb, "埋め込み")
        }
        // 2. LRCLIB (前に見つからなかった曲は、7日たつまで探し直さない)
        // 探す先を増やしたときに、前の版で見つからなかった曲も探し直せるよう、印に探した版を書いておく (版が違えば無視する)
        if (!retryNet && none.exists() && runCatching { none.readText() }.getOrNull() == NONE_VER && System.currentTimeMillis() - none.lastModified() < 7 * 24 * 3600_000L) return@withContext null
        val net = fromLrclib(s)
        if (net != null) {
            f.writeText("LRCLIB\n$net")
            none.delete()
            return@withContext parse(net, "LRCLIB")
        }
        note("LRCLIB: 見つからず")
        val ne = fromNetEase(s)
        if (ne != null) {
            f.writeText("NetEase\n$ne")
            none.delete()
            return@withContext parse(ne, "NetEase")
        }
        for ((name, fn) in listOf<Pair<String, (Song) -> String?>>("lrcmux" to ::fromLrcmux)) {
            val r = fn(s)
            if (r != null) {
                f.writeText("$name\n$r")
                none.delete()
                return@withContext parse(r, name)
            }
        }
        none.writeText(NONE_VER)
        debug = synchronized(dbg) { dbg.toString() }
        null
    }

    /** 手で入れた歌詞 (LRC でも普通の文章でもよい) を保存する。空なら削除。 */
    fun saveManual(ctx: Context, s: Song, text: String) {
        val m = File(dir(ctx), "${s.id}.manual.txt")
        if (text.isBlank()) m.delete() else m.writeText(text.trim() + "\n")
        revState.intValue++
    }

    /** 埋め込みでない保存済みの歌詞を消して、次回また探す。 */
    fun forget(ctx: Context, s: Song) {
        File(dir(ctx), "${s.id}.txt").delete()
        File(dir(ctx), "${s.id}.none").delete()
        File(dir(ctx), "${s.id}.manual.txt").delete()
    }
}
