package com.swimallout.vitaplayer

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.charset.Charset

/** ライブラリから外すフォルダ・曲。ファイル自体は消さず、このアプリの一覧に出さないだけ。 */
object ExcludeStore {
    var version by mutableIntStateOf(0)
        private set
    private var prefs: android.content.SharedPreferences? = null
    private var folders: Set<String> = emptySet()
    private var songs: Set<Long> = emptySet()

    fun load(ctx: Context) {
        if (prefs != null) return
        val p = ctx.getSharedPreferences("exclude", Context.MODE_PRIVATE)
        prefs = p
        folders = p.getStringSet("folders", emptySet())?.toSet() ?: emptySet()
        songs = p.getStringSet("songs", emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
        version++
    }

    private fun save() {
        prefs?.edit()?.putStringSet("folders", folders)?.putStringSet("songs", songs.map { it.toString() }.toSet())?.apply()
        version++
    }

    fun isExcluded(s: Song) = s.id in songs || s.folder in folders
    fun folderExcluded(f: String): Boolean { @Suppress("UNUSED_EXPRESSION") version; return f in folders }
    fun songExcluded(id: Long): Boolean { @Suppress("UNUSED_EXPRESSION") version; return id in songs }
    fun excludedSongIds(): Set<Long> { @Suppress("UNUSED_EXPRESSION") version; return songs }

    fun setFolder(f: String, excluded: Boolean) {
        folders = if (excluded) folders + f else folders - f
        save()
    }

    fun setSongs(ids: Collection<Long>, excluded: Boolean) {
        songs = if (excluded) songs + ids else songs - ids.toSet()
        save()
    }
}

/**
 * ファイルのタグにある「読み」(タイトル/アーティスト/アルバムの並べ替え用タグ) を読む。
 * MP3(ID3: TSOT/TSOP/TSO2/TSOA)、FLAC(Vorbis: TITLESORT など)、M4A(sonm/soar/soaa/soal) に対応。
 */
object SortTags {
    private class Entry(val modified: Long, val title: String, val artist: String, val albumArtist: String, val album: String)

    private var cache: HashMap<Long, Entry>? = null

    private fun file(ctx: Context) = File(ctx.filesDir, "sorttags.tsv")

    @Synchronized
    private fun ensure(ctx: Context): HashMap<Long, Entry> {
        cache?.let { return it }
        val m = HashMap<Long, Entry>()
        try {
            val f = file(ctx)
            if (f.exists()) f.forEachLine { line ->
                val p = line.split('\t')
                if (p.size >= 6) {
                    val id = p[0].toLongOrNull() ?: return@forEachLine
                    m[id] = Entry(p[1].toLongOrNull() ?: 0L, p[2], p[3], p[4], p[5])
                }
            }
        } catch (_: Exception) {
        }
        cache = m
        return m
    }

    @Synchronized
    private fun save(ctx: Context) {
        val m = cache ?: return
        try {
            file(ctx).bufferedWriter().use { w ->
                for ((id, e) in m) w.write("$id\t${e.modified}\t${e.title}\t${e.artist}\t${e.albumArtist}\t${e.album}\n")
            }
        } catch (_: Exception) {
        }
    }

    /** 保存済みの読みを曲に当てはめる。 */
    fun applyCached(ctx: Context, songs: List<Song>): List<Song> {
        val m = ensure(ctx)
        return songs.map { s ->
            val e = m[s.id]
            if (e == null || e.modified != s.modified) s
            else {
                val g = if (s.albumArtist.isNotBlank()) e.albumArtist.ifBlank { e.artist } else e.artist.ifBlank { e.albumArtist }
                s.copy(sortTitle = e.title, sortGroup = g, sortAlbum = e.album, sortArtist = e.artist, sortAlbumArtist = e.albumArtist)
            }
        }
    }

    /** まだ読んでいない曲のタグを読む。新しく読んだ曲があれば true。 */
    fun fillMissing(ctx: Context, songs: List<Song>): Boolean {
        val m = ensure(ctx)
        var changed = false
        for (s in songs) {
            val e = m[s.id]
            if (e != null && e.modified == s.modified) continue
            val r = readOne(ctx, s)
            synchronized(this) { m[s.id] = Entry(s.modified, r[0], r[1], r[2], r[3]) }
            changed = true
        }
        if (changed) save(ctx)
        return changed
    }

    fun countWithReading(songs: List<Song>) = songs.count { it.sortTitle.isNotBlank() || it.sortGroup.isNotBlank() }

    // ---- タグの読み取り ----
    private fun readOne(ctx: Context, s: Song): Array<String> {
        val out = arrayOf("", "", "", "") // title, artist, albumArtist, album
        try {
            ctx.contentResolver.openFileDescriptor(s.uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { fis -> parse(fis.channel, out) }
            }
        } catch (_: Throwable) {
        }
        return out.map { it.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim() }.toTypedArray()
    }

    private fun readAt(ch: FileChannel, pos: Long, len: Int): ByteArray? {
        if (len < 0 || pos < 0 || pos + len > ch.size()) return null
        val bb = ByteBuffer.allocate(len)
        var p = pos
        while (bb.hasRemaining()) {
            val n = ch.read(bb, p)
            if (n <= 0) return null
            p += n
        }
        return bb.array()
    }

    private fun be32(b: ByteArray, o: Int) =
        ((b[o].toInt() and 255) shl 24) or ((b[o + 1].toInt() and 255) shl 16) or ((b[o + 2].toInt() and 255) shl 8) or (b[o + 3].toInt() and 255)

    private fun syncsafe(b: ByteArray, o: Int) =
        ((b[o].toInt() and 0x7f) shl 21) or ((b[o + 1].toInt() and 0x7f) shl 14) or ((b[o + 2].toInt() and 0x7f) shl 7) or (b[o + 3].toInt() and 0x7f)

    private fun le32(b: ByteArray, o: Int) =
        (b[o].toInt() and 255) or ((b[o + 1].toInt() and 255) shl 8) or ((b[o + 2].toInt() and 255) shl 16) or ((b[o + 3].toInt() and 255) shl 24)

    private fun parse(ch: FileChannel, out: Array<String>) {
        val head = readAt(ch, 0, 10) ?: return
        var off = 0L
        if (head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte()) {
            parseId3(ch, head, out)
            off = 10L + syncsafe(head, 6)
        }
        val magic = readAt(ch, off, 8) ?: return
        if (magic[0] == 'f'.code.toByte() && magic[1] == 'L'.code.toByte() && magic[2] == 'a'.code.toByte() && magic[3] == 'C'.code.toByte()) {
            parseFlac(ch, off + 4, out)
        } else if (off == 0L && String(magic, 4, 4, Charsets.ISO_8859_1) == "ftyp") {
            parseMp4(ch, out)
        }
    }

    private fun decodeId3(b: ByteArray): String {
        if (b.isEmpty()) return ""
        val cs: Charset = when (b[0].toInt()) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        return String(b, 1, b.size - 1, cs).substringBefore('\u0000').trim()
    }

    private fun parseId3(ch: FileChannel, h: ByteArray, out: Array<String>) {
        val ver = h[3].toInt()
        val flags = h[5].toInt()
        val end = 10L + syncsafe(h, 6)
        var pos = 10L
        if (ver >= 3 && (flags and 0x40) != 0) {
            val eh = readAt(ch, pos, 4) ?: return
            pos += if (ver == 4) syncsafe(eh, 0).toLong() else 4L + be32(eh, 0)
        }
        val hdr = if (ver == 2) 6 else 10
        while (pos + hdr <= end) {
            val fh = readAt(ch, pos, hdr) ?: return
            if (fh[0].toInt() == 0) return
            val id = String(fh, 0, if (ver == 2) 3 else 4, Charsets.ISO_8859_1)
            val size = when (ver) {
                2 -> ((fh[3].toInt() and 255) shl 16) or ((fh[4].toInt() and 255) shl 8) or (fh[5].toInt() and 255)
                4 -> syncsafe(fh, 4)
                else -> be32(fh, 4)
            }
            if (size < 0 || pos + hdr + size > end) return
            val slot = when (id) {
                "TSOT", "TST" -> 0
                "TSOP", "TSP" -> 1
                "TSO2", "TS2" -> 2
                "TSOA", "TSA" -> 3
                else -> -1
            }
            if (slot >= 0 && size in 1..65536) {
                readAt(ch, pos + hdr, size)?.let { out[slot] = decodeId3(it) }
            }
            pos += hdr + size
        }
    }

    private fun parseFlac(ch: FileChannel, start: Long, out: Array<String>) {
        var pos = start
        while (true) {
            val h = readAt(ch, pos, 4) ?: return
            val last = (h[0].toInt() and 0x80) != 0
            val type = h[0].toInt() and 0x7f
            val len = ((h[1].toInt() and 255) shl 16) or ((h[2].toInt() and 255) shl 8) or (h[3].toInt() and 255)
            if (type == 4 && len in 8..2_000_000) {
                readAt(ch, pos + 4, len)?.let { parseVorbis(it, out) }
            }
            if (last) return
            pos += 4L + len
        }
    }

    private fun parseVorbis(b: ByteArray, out: Array<String>) {
        var o = 0
        if (b.size < 8) return
        o += 4 + le32(b, 0)
        if (o + 4 > b.size) return
        val n = le32(b, o); o += 4
        repeat(n) {
            if (o + 4 > b.size) return
            val l = le32(b, o); o += 4
            if (l < 0 || o + l > b.size) return
            val kv = String(b, o, l, Charsets.UTF_8)
            o += l
            val eq = kv.indexOf('=')
            if (eq > 0) {
                val v = kv.substring(eq + 1)
                when (kv.substring(0, eq).uppercase()) {
                    "TITLESORT" -> out[0] = v
                    "ARTISTSORT" -> out[1] = v
                    "ALBUMARTISTSORT" -> out[2] = v
                    "ALBUMSORT" -> out[3] = v
                }
            }
        }
    }

    private fun parseMp4(ch: FileChannel, out: Array<String>) {
        var pos = 0L
        val total = ch.size()
        while (pos + 8 <= total) {
            val h = readAt(ch, pos, 16.coerceAtMost((total - pos).toInt())) ?: return
            var size = be32(h, 0).toLong() and 0xffffffffL
            val type = String(h, 4, 4, Charsets.ISO_8859_1)
            var hl = 8
            if (size == 1L && h.size >= 16) {
                size = (be32(h, 8).toLong() shl 32) or (be32(h, 12).toLong() and 0xffffffffL)
                hl = 16
            } else if (size == 0L) size = total - pos
            if (size < hl) return
            if (type == "moov") {
                val len = size - hl
                if (len in 1..16_000_000) readAt(ch, pos + hl, len.toInt())?.let { walkMp4(it, 0, it.size, out) }
                return
            }
            pos += size
        }
    }

    private fun walkMp4(d: ByteArray, s: Int, e: Int, out: Array<String>) {
        var i = s
        while (i + 8 <= e) {
            val size = be32(d, i)
            if (size < 8 || i + size > e) return
            when (String(d, i + 4, 4, Charsets.ISO_8859_1)) {
                "udta" -> walkMp4(d, i + 8, i + size, out)
                "meta" -> walkMp4(d, i + 12, i + size, out)
                "ilst" -> ilst(d, i + 8, i + size, out)
            }
            i += size
        }
    }

    private fun ilst(d: ByteArray, s: Int, e: Int, out: Array<String>) {
        var i = s
        while (i + 8 <= e) {
            val size = be32(d, i)
            if (size < 8 || i + size > e) return
            val slot = when (String(d, i + 4, 4, Charsets.ISO_8859_1)) {
                "sonm" -> 0
                "soar" -> 1
                "soaa" -> 2
                "soal" -> 3
                else -> -1
            }
            if (slot >= 0) {
                var j = i + 8
                while (j + 16 <= i + size) {
                    val ds = be32(d, j)
                    if (ds < 16 || j + ds > i + size) break
                    if (String(d, j + 4, 4, Charsets.ISO_8859_1) == "data") {
                        out[slot] = String(d, j + 16, ds - 16, Charsets.UTF_8)
                        break
                    }
                    j += ds
                }
            }
            i += size
        }
    }
}


/** ファイルのタグを書き換える (jaudiotagger)。元ファイルは一度コピーして編集し、成功したら書き戻す。 */
object TagWriter {
    class Result(val ok: Int, val failed: List<String>)

    private fun key(k: String): org.jaudiotagger.tag.FieldKey? = when (k) {
        "title" -> org.jaudiotagger.tag.FieldKey.TITLE
        "artist" -> org.jaudiotagger.tag.FieldKey.ARTIST
        "album" -> org.jaudiotagger.tag.FieldKey.ALBUM
        "albumArtist" -> org.jaudiotagger.tag.FieldKey.ALBUM_ARTIST
        "genre" -> org.jaudiotagger.tag.FieldKey.GENRE
        "year" -> org.jaudiotagger.tag.FieldKey.YEAR
        "track" -> org.jaudiotagger.tag.FieldKey.TRACK
        "disc" -> org.jaudiotagger.tag.FieldKey.DISC_NO
        "titleSort" -> org.jaudiotagger.tag.FieldKey.TITLE_SORT
        "artistSort" -> org.jaudiotagger.tag.FieldKey.ARTIST_SORT
        "albumArtistSort" -> org.jaudiotagger.tag.FieldKey.ALBUM_ARTIST_SORT
        "albumSort" -> org.jaudiotagger.tag.FieldKey.ALBUM_SORT
        "lyrics" -> org.jaudiotagger.tag.FieldKey.LYRICS
        else -> null
    }

    fun apply(ctx: Context, songs: List<Song>, changes: Map<String, String>, onProgress: (Int) -> Unit): Result {
        java.util.logging.Logger.getLogger("org.jaudiotagger").level = java.util.logging.Level.OFF
        val failed = ArrayList<String>()
        val paths = ArrayList<String>()
        val dir = File(ctx.cacheDir, "tagedit").apply { mkdirs() }
        var done = 0
        for (s in songs) {
            var tmp: File? = null
            try {
                var name = "a.mp3"
                ctx.contentResolver.query(s.uri, arrayOf(android.provider.MediaStore.Audio.Media.DISPLAY_NAME, android.provider.MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        name = c.getString(0) ?: name
                        c.getString(1)?.let { paths += it }
                    }
                }
                val ext = name.substringAfterLast('.', "mp3")
                tmp = File(dir, "${s.id}.$ext")
                ctx.contentResolver.openInputStream(s.uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                val isMp4 = ext.lowercase() in setOf("m4a", "mp4", "m4b")
                try {
                    val af = org.jaudiotagger.audio.AudioFileIO.read(tmp)
                    val tag = af.tagOrCreateAndSetDefault
                    for ((k, v) in changes) {
                        if (k == "cover") {
                            // ジャケット: v は画像ファイルのパス。いまの埋め込み画像を置き換える
                            val img = File(v)
                            if (img.exists()) {
                                val art = org.jaudiotagger.tag.images.ArtworkFactory.createArtworkFromFile(img)
                                try { tag.deleteArtworkField() } catch (_: Exception) {}
                                tag.setField(art)
                            }
                            continue
                        }
                        val fk = key(k) ?: continue
                        if (v.isBlank()) {
                            if (k != "title") try { tag.deleteField(fk) } catch (_: Exception) {}
                        } else tag.setField(fk, v.trim())
                    }
                    af.commit()
                } catch (e: Throwable) {
                    // M4A/MP4 は jaudiotagger で扱えないファイルがある (読むとき/書くときに内部で落ちる)。自前の書き換えでやり直す
                    if (!isMp4) throw e
                    ctx.contentResolver.openInputStream(s.uri)!!.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                    tmp.writeBytes(Mp4TagFallback.rewrite(tmp.readBytes(), changes))
                }
                ctx.contentResolver.openOutputStream(s.uri, "wt")!!.use { o -> tmp.inputStream().use { it.copyTo(o) } }
            } catch (e: Throwable) {
                // どこで失敗したかが分かるように、先頭の数フレームも付ける (jaudiotagger の中か、アプリ側か)
                val where = e.stackTrace.take(3).joinToString(" < ") { it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber }
                failed += "${s.title}: ${e.javaClass.simpleName} ${e.message ?: ""} @ $where".take(300)
            } finally {
                tmp?.delete()
            }
            done++
            onProgress(done)
        }
        // メディアストアに変更を知らせる
        if (paths.isNotEmpty()) {
            val latch = java.util.concurrent.CountDownLatch(paths.size)
            android.media.MediaScannerConnection.scanFile(ctx, paths.toTypedArray(), null) { _, _ -> latch.countDown() }
            try { latch.await(30, java.util.concurrent.TimeUnit.SECONDS) } catch (_: Exception) {}
        }
        ArtLoader.clear()
        return Result(songs.size - failed.size, failed)
    }
}

/**
 * M4A/MP4 のタグを自前で書き換える (jaudiotagger が読めない/書けないファイルの予備)。
 * moov の中の ilst だけを作り直し、moov が mdat より前にあるときは chunk offset (stco/co64) をずらす。音声データは触らない。
 */
object Mp4TagFallback {
    private fun be32(d: ByteArray, o: Int) = ((d[o].toInt() and 255) shl 24) or ((d[o + 1].toInt() and 255) shl 16) or ((d[o + 2].toInt() and 255) shl 8) or (d[o + 3].toInt() and 255)
    private fun be64(d: ByteArray, o: Int): Long = (be32(d, o).toLong() shl 32) or (be32(d, o + 4).toLong() and 0xFFFFFFFFL)
    private fun put32(d: ByteArray, o: Int, v: Int) { d[o] = (v ushr 24).toByte(); d[o + 1] = (v ushr 16).toByte(); d[o + 2] = (v ushr 8).toByte(); d[o + 3] = v.toByte() }
    private fun put64(d: ByteArray, o: Int, v: Long) { put32(d, o, (v ushr 32).toInt()); put32(d, o + 4, v.toInt()) }
    private fun i32(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())
    private fun i16(v: Int) = byteArrayOf((v ushr 8).toByte(), v.toByte())
    private fun cc(s: String) = ByteArray(4) { s[it].code.toByte() }
    private fun box(t: ByteArray, payload: ByteArray): ByteArray = i32(8 + payload.size) + t + payload
    private fun tag(s: String) = if (s.length == 4) cc(s) else error("bad fourcc")

    private class Atom(val type: String, val start: Int, val size: Int, val hdr: Int)

    private fun children(d: ByteArray, s: Int, e: Int): List<Atom> {
        val out = ArrayList<Atom>()
        var i = s
        while (i + 8 <= e) {
            var sz = be32(d, i).toLong() and 0xFFFFFFFFL
            val t = String(d, i + 4, 4, Charsets.ISO_8859_1)
            var hl = 8
            if (sz == 1L) { if (i + 16 > e) break; sz = be64(d, i + 8); hl = 16 } else if (sz == 0L) sz = (e - i).toLong()
            if (sz < hl || i + sz > e) break
            out += Atom(t, i, sz.toInt(), hl)
            i += sz.toInt()
        }
        return out
    }

    private val names = mapOf(
        "title" to "\u00A9nam", "artist" to "\u00A9ART", "album" to "\u00A9alb", "albumArtist" to "aART", "genre" to "\u00A9gen", "year" to "\u00A9day",
        "titleSort" to "sonm", "artistSort" to "soar", "albumArtistSort" to "soaa", "albumSort" to "soal", "track" to "trkn", "disc" to "disk", "cover" to "covr", "lyrics" to "\u00A9lyr",
    )
    private fun dataBox(flag: Int, payload: ByteArray) = box(cc("data"), i32(flag) + i32(0) + payload)

    private fun makeItem(k: String, v: String, img: ByteArray?): ByteArray? {
        val t = tag(names[k] ?: return null)
        return when (k) {
            "cover" -> { val im = img ?: return null; val fl = if (im.size > 4 && im[0] == 0x89.toByte() && im[1] == 'P'.code.toByte()) 14 else 13; box(t, dataBox(fl, im)) }
            "track" -> { val a = v.substringBefore('/').trim().toIntOrNull() ?: 0; val b = v.substringAfter('/', "").trim().toIntOrNull() ?: 0; box(t, dataBox(0, i16(0) + i16(a) + i16(b) + i16(0))) }
            "disc" -> { val a = v.substringBefore('/').trim().toIntOrNull() ?: 0; val b = v.substringAfter('/', "").trim().toIntOrNull() ?: 0; box(t, dataBox(0, i16(0) + i16(a) + i16(b))) }
            else -> box(t, dataBox(1, v.trim().toByteArray(Charsets.UTF_8)))
        }
    }

    private fun patchOffsets(m: ByteArray, delta: Int) {
        fun walk(s: Int, e: Int) {
            for (a in children(m, s, e)) {
                when (a.type) {
                    "trak", "mdia", "minf", "stbl" -> walk(a.start + a.hdr, a.start + a.size)
                    "stco" -> { val n = be32(m, a.start + a.hdr + 4); for (j in 0 until n) { val o = a.start + a.hdr + 8 + 4 * j; if (o + 4 > a.start + a.size) break; put32(m, o, be32(m, o) + delta) } }
                    "co64" -> { val n = be32(m, a.start + a.hdr + 4); for (j in 0 until n) { val o = a.start + a.hdr + 8 + 8 * j; if (o + 8 > a.start + a.size) break; put64(m, o, be64(m, o) + delta) } }
                }
            }
        }
        walk(8, m.size)
    }

    /** d: ファイル全体。changes: apply() と同じキー。cover の値は画像ファイルのパス。戻り値は書き換え後のファイル全体 */
    fun rewrite(d: ByteArray, changes: Map<String, String>): ByteArray {
        val top = children(d, 0, d.size)
        val mo = top.firstOrNull { it.type == "moov" } ?: error("moov なし")
        val moov = d.copyOfRange(mo.start, mo.start + mo.size)
        val kids = children(moov, mo.hdr, moov.size)
        val udta = kids.firstOrNull { it.type == "udta" }
        val oldItems = ArrayList<Pair<String, ByteArray>>()
        var metaOther = ByteArray(0)
        var udtaOther = ByteArray(0)
        if (udta != null) {
            for (u in children(moov, udta.start + udta.hdr, udta.start + udta.size)) {
                if (u.type != "meta") { udtaOther += moov.copyOfRange(u.start, u.start + u.size); continue }
                for (c in children(moov, u.start + u.hdr + 4, u.start + u.size)) {
                    if (c.type == "ilst") {
                        for (it in children(moov, c.start + c.hdr, c.start + c.size)) oldItems += it.type to moov.copyOfRange(it.start, it.start + it.size)
                    } else if (c.type != "free") metaOther += moov.copyOfRange(c.start, c.start + c.size)
                }
            }
        }
        if (metaOther.isEmpty()) metaOther = box(cc("hdlr"), i32(0) + i32(0) + cc("mdir") + cc("appl") + ByteArray(8) + byteArrayOf(0))
        val drop = changes.keys.mapNotNull { names[it] }.toSet()
        var ilstBody = ByteArray(0)
        for ((t, b) in oldItems) if (t !in drop) ilstBody += b
        for ((k, v) in changes) {
            if (k == "cover") {
                val f = java.io.File(v)
                if (f.exists()) makeItem(k, "", f.readBytes())?.let { ilstBody += it }
            } else if (v.isNotBlank()) makeItem(k, v, null)?.let { ilstBody += it }
        }
        val meta = box(cc("meta"), i32(0) + metaOther + box(cc("ilst"), ilstBody))
        val newUdta = box(cc("udta"), udtaOther + meta)
        var body = ByteArray(0)
        for (k in kids) if (k.type != "udta") body += moov.copyOfRange(k.start, k.start + k.size)
        val newMoov = box(cc("moov"), body + newUdta)
        val delta = newMoov.size - mo.size
        val mdat = top.firstOrNull { it.type == "mdat" }
        if (delta != 0 && mdat != null && mo.start < mdat.start) patchOffsets(newMoov, delta)
        val out = java.io.ByteArrayOutputStream(d.size + maxOf(delta, 0))
        out.write(d, 0, mo.start); out.write(newMoov); out.write(d, mo.start + mo.size, d.size - mo.start - mo.size)
        return out.toByteArray()
    }
}
