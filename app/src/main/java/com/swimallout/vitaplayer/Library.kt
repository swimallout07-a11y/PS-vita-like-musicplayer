package com.swimallout.vitaplayer

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNo: Int,
    val uri: Uri,
    val albumArtist: String = "",
    val folder: String = "",
    val modified: Long = 0,
    /** タグにある読み (タイトル/アーティスト/アルバム)。無ければ空。 */
    val sortTitle: String = "",
    val sortGroup: String = "",
    val sortAlbum: String = "",
    val sortArtist: String = "",
    val sortAlbumArtist: String = "",
    val genre: String = "",
    val year: Int = 0,
    val discNo: Int = 0,
    /** ファイル形式 (FLAC / MP3 / M4A ...)。 */
    val format: String = "",
) {
    /** アーティスト一覧で使う名前。アルバムアーティスト優先、なければ曲のアーティスト。 */
    val group: String get() = albumArtist.ifBlank { artist }
    val sortKey: String get() = sortTitle.ifBlank { title }
}

data class ArtistItem(val name: String, val albumCount: Int, val songCount: Int, val rep: Song, val sortKey: String = name)

data class AlbumItem(val albumId: Long, val name: String, val artist: String, val songCount: Int, val rep: Song, val sortKey: String = name)

/** 五十音順の並べ替え。カタカナはひらがなとして扱い、記号・英数字 → かな → 漢字の順になる。 */
object Gojuon {
    private val collator: Collator = Collator.getInstance(Locale.JAPAN).apply {
        strength = Collator.TERTIARY
    }

    private fun normalize(s: String): String {
        val n = Normalizer.normalize(s.trim(), Normalizer.Form.NFKC)
        val sb = StringBuilder(n.length)
        for (ch in n) {
            sb.append(if (ch in '\u30A1'..'\u30F6') (ch.code - 0x60).toChar() else ch)
        }
        return sb.toString()
    }

    /** 一覧の見出し文字: A〜Z / あ〜ん / 数字・記号は # / 読みの無い漢字などは 他 */
    fun head(s: String): String {
        val n = normalize(s)
        if (n.isEmpty()) return "#"
        val c = n[0]
        return when {
            c in 'a'..'z' || c in 'A'..'Z' -> c.uppercaseChar().toString()
            c.isDigit() -> "0-9"
            c in '\u3041'..'\u3096' -> {
                val base = Normalizer.normalize(c.toString(), Normalizer.Form.NFD)[0]
                val small = "ぁぃぅぇぉっゃゅょゎ"
                val big = "あいうえおつやゆよわ"
                val i = small.indexOf(base)
                (if (i >= 0) big[i] else base).toString()
            }
            c in '\u4E00'..'\u9FFF' || c in '\u3400'..'\u4DBF' -> "他"
            else -> "#"
        }
    }

    fun <T> sorted(items: Collection<T>, selector: (T) -> String): List<T> =
        items.map { collator.getCollationKey(normalize(selector(it))) to it }
            .sortedBy { it.first }
            .map { it.second }
}

object MusicRepository {
    fun formatOf(name: String): String = when (val e = name.substringAfterLast('.', "").lowercase()) {
        "flac" -> "FLAC"
        "mp3" -> "MP3"
        "m4a", "mp4", "m4b" -> "M4A (AAC / ALAC)"
        "aac" -> "AAC"
        "wav", "wave" -> "WAV"
        "aif", "aiff", "aifc" -> "AIFF"
        "ogg", "oga" -> "Ogg Vorbis"
        "opus" -> "Opus"
        "wma" -> "WMA"
        "ape" -> "APE"
        "dsf", "dff" -> "DSD"
        "" -> "その他"
        else -> e.uppercase()
    }

    fun load(context: Context): List<Song> {
        val unknown = context.getString(R.string.unknown)
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val hasAA = android.os.Build.VERSION.SDK_INT >= 30
        val projection = listOfNotNull(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.YEAR,
            if (android.os.Build.VERSION.SDK_INT >= 30) MediaStore.Audio.Media.GENRE else null,
            MediaStore.Audio.Media.DATE_MODIFIED,
            if (hasAA) MediaStore.Audio.Media.ALBUM_ARTIST else null,
            if (android.os.Build.VERSION.SDK_INT >= 30) MediaStore.Audio.Media.DISC_NUMBER else null,
        ).toTypedArray()
        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR " +
            "(${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 " +
            "AND ${MediaStore.Audio.Media.IS_ALARM} = 0)) AND ${MediaStore.Audio.Media.DURATION} > 0"
        val result = ArrayList<Song>()
        context.contentResolver.query(collection, projection, selection, null, null)?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iDuration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iTrack = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val iYear = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val iGenre = if (android.os.Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
            val iRel = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val iName = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val iMod = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val iAA = if (hasAA) c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST) else -1
            val iDisc = if (android.os.Build.VERSION.SDK_INT >= 30) c.getColumnIndex(MediaStore.Audio.Media.DISC_NUMBER) else -1
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                fun clean(s: String?): String =
                    if (s.isNullOrBlank() || s == MediaStore.UNKNOWN_STRING) unknown else s
                result += Song(
                    id = id,
                    title = c.getString(iTitle).orEmpty().ifBlank { unknown },
                    artist = clean(c.getString(iArtist)),
                    album = clean(c.getString(iAlbum)),
                    albumId = c.getLong(iAlbumId),
                    durationMs = c.getLong(iDuration),
                    trackNo = c.getInt(iTrack) % 1000,
                    // ディスク番号: タグの DISCNUMBER ("1" や "1/2") を優先。なければトラック番号の 1000 の位 (1001 = ディスク1の1曲目)
                    discNo = (if (iDisc >= 0) c.getString(iDisc)?.trim()?.substringBefore('/')?.toIntOrNull() else null)
                        ?.takeIf { it > 0 } ?: (c.getInt(iTrack) / 1000),
                    year = c.getInt(iYear),
                    genre = if (iGenre >= 0) c.getString(iGenre).orEmpty() else "",
                    uri = ContentUris.withAppendedId(collection, id),
                    folder = c.getString(iRel).orEmpty(),
                    modified = c.getLong(iMod),
                    format = formatOf(if (iName >= 0) c.getString(iName).orEmpty() else ""),
                    albumArtist = if (iAA >= 0) c.getString(iAA).orEmpty().let { if (it == MediaStore.UNKNOWN_STRING) "" else it.trim() } else "",
                )
            }
        }
        return result
    }
}

class Library(val songs: List<Song>) {
    val byId: Map<Long, Song> = songs.associateBy { it.id }

    val allSongs: List<Song> = Gojuon.sorted(songs) { it.sortTitle.ifBlank { it.title } }

    val artists: List<ArtistItem> = Gojuon.sorted(
        songs.groupBy { it.group }.map { (name, list) ->
            ArtistItem(
                name, list.map { it.albumId }.distinct().size, list.size, list.first(),
                list.firstNotNullOfOrNull { it.sortGroup.takeIf { r -> r.isNotBlank() } } ?: name,
            )
        }
    ) { it.sortKey }

    val albums: List<AlbumItem> = Gojuon.sorted(
        songs.groupBy { it.albumId }.map { (id, list) ->
            AlbumItem(
                id, list.first().album, list.first().group, list.size, list.first(),
                list.firstNotNullOfOrNull { it.sortAlbum.takeIf { r -> r.isNotBlank() } } ?: list.first().album,
            )
        }
    ) { it.sortKey }

    /** byTrack = true のときは、アルバムアーティストではなく、曲ごとのアーティストで探す。 */
    fun albumsOf(artist: String, byTrack: Boolean = false): List<AlbumItem> {
        val ids = songs.filter { (if (byTrack) it.artist else it.group) == artist }.map { it.albumId }.toSet()
        return albums.filter { it.albumId in ids }
    }

    fun songsOf(artist: String?, albumId: Long?, byTrack: Boolean = false): List<Song> {
        val base = songs.filter {
            (artist == null || (if (byTrack) it.artist else it.group) == artist) && (albumId == null || it.albumId == albumId)
        }
        return if (albumId != null) {
            // ディスク番号 → トラック番号 の順
            base.sortedWith(compareBy({ it.discNo }, { it.trackNo }, { it.title }))
        } else {
            Gojuon.sorted(base) { it.sortTitle.ifBlank { it.title } }
        }
    }
}

object ArtLoader {
    private val cache = object : LruCache<String, Bitmap>(128 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun keyOf(albumId: Long, px: Int) = "v3_${UiSettings.artBlurLevel}_${albumId}_$px"

    fun peek(song: Song, px: Int): Bitmap? = cache.get(keyOf(song.albumId, px))

    /** ジャケットを書き換えたあとなど、読み込み済みの画像を捨てる。 */
    fun clear() { cache.evictAll() }

    /** 埋め込みの元画像 (正方形に切られていないもの) を読む。無ければ MediaStore のサムネイル。 */
    private fun fetch(context: Context, song: Song, px: Int): Bitmap? {
        var raw: Bitmap? = null
        try {
            val r = android.media.MediaMetadataRetriever()
            try {
                r.setDataSource(context, song.uri)
                val pic = r.embeddedPicture
                if (pic != null) {
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.size, o)
                    var ss = 1
                    while (maxOf(o.outWidth, o.outHeight) / (ss * 2) >= px) ss *= 2
                    val o2 = android.graphics.BitmapFactory.Options().apply { inSampleSize = ss }
                    raw = android.graphics.BitmapFactory.decodeByteArray(pic, 0, pic.size, o2)
                }
            } finally {
                try { r.release() } catch (_: Exception) {}
            }
        } catch (_: Exception) {
        }
        if (raw == null) {
            raw = try { context.contentResolver.loadThumbnail(song.uri, Size(px, px), null) } catch (e: Exception) { null }
        }
        return raw?.let { squareFit(it, px) }
    }

    private fun boxBlur(bmp: Bitmap, r: Int) {
        val w = bmp.width
        val h = bmp.height
        var a = IntArray(w * h)
        bmp.getPixels(a, 0, w, 0, 0, w, h)
        var b = IntArray(w * h)
        repeat(3) {
            // 横
            for (y in 0 until h) {
                var sr = 0; var sg = 0; var sb = 0
                val row = y * w
                for (i in -r..r) {
                    val px = a[row + i.coerceIn(0, w - 1)]
                    sr += (px shr 16) and 255; sg += (px shr 8) and 255; sb += px and 255
                }
                val n = 2 * r + 1
                for (x in 0 until w) {
                    b[row + x] = (0xFF shl 24) or ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
                    val o = a[row + (x - r).coerceIn(0, w - 1)]
                    val ad = a[row + (x + r + 1).coerceIn(0, w - 1)]
                    sr += ((ad shr 16) and 255) - ((o shr 16) and 255)
                    sg += ((ad shr 8) and 255) - ((o shr 8) and 255)
                    sb += (ad and 255) - (o and 255)
                }
            }
            // 縦
            for (x in 0 until w) {
                var sr = 0; var sg = 0; var sb = 0
                for (i in -r..r) {
                    val px = b[i.coerceIn(0, h - 1) * w + x]
                    sr += (px shr 16) and 255; sg += (px shr 8) and 255; sb += px and 255
                }
                val n = 2 * r + 1
                for (y in 0 until h) {
                    a[y * w + x] = (0xFF shl 24) or ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
                    val o = b[(y - r).coerceIn(0, h - 1) * w + x]
                    val ad = b[(y + r + 1).coerceIn(0, h - 1) * w + x]
                    sr += ((ad shr 16) and 255) - ((o shr 16) and 255)
                    sg += ((ad shr 8) and 255) - ((o shr 8) and 255)
                    sb += (ad and 255) - (o and 255)
                }
            }
        }
        bmp.setPixels(a, 0, w, 0, 0, w, h)
    }

    /** 縦長・横長の画像は、全体を収めた正方形にし、余白は同じ画像をぼかして埋める。 */
    private fun squareFit(src: Bitmap, px: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        val ratio = w.toFloat() / h
        if (ratio in 0.98f..1.02f) {
            return if (w == px) src else Bitmap.createScaledBitmap(src, px, px, true)
        }
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        // 背景: 全面に拡大 → 小さい画像でしっかりぼかす → 滑らかに引き伸ばす
        val bs = 96
        val small = Bitmap.createBitmap(bs, bs, Bitmap.Config.ARGB_8888)
        val sc = android.graphics.Canvas(small)
        val k = maxOf(bs.toFloat() / w, bs.toFloat() / h)
        val m = android.graphics.Matrix().apply {
            postScale(k, k); postTranslate((bs - w * k) / 2f, (bs - h * k) / 2f)
        }
        val p = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
        sc.drawBitmap(src, m, p)
        val radius = 1 + UiSettings.artBlurLevel * 14 / 10
        boxBlur(small, radius)
        c.drawBitmap(small, null, android.graphics.Rect(0, 0, px, px), p)
        c.drawColor(0x33000000)
        // 前面: 全体が収まるように
        val f = minOf(px.toFloat() / w, px.toFloat() / h)
        val dw = (w * f).toInt()
        val dh = (h * f).toInt()
        val l = (px - dw) / 2
        val t = (px - dh) / 2
        c.drawBitmap(src, null, android.graphics.Rect(l, t, l + dw, t + dh), p)
        small.recycle()
        return out
    }

    private fun diskFile(context: Context, key: String) = java.io.File(context.cacheDir, "art/$key.jpg")

    /** メモリ → ディスクキャッシュ → MediaStore の順に探す。2回目以降はディスクから素早く読める。 */
    suspend fun load(context: Context, song: Song, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = keyOf(song.albumId, px)
        cache.get(key)?.let { return@withContext it }
        val f = diskFile(context, key)
        if (f.exists()) {
            val d = android.graphics.BitmapFactory.decodeFile(f.path)
            if (d != null) {
                cache.put(key, d)
                return@withContext d
            }
        }
        val bmp = fetch(context, song, px)
        if (bmp != null) {
            cache.put(key, bmp)
            try {
                f.parentFile?.mkdirs()
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            } catch (_: Exception) {
            }
        }
        bmp
    }

    /** 起動後に裏で、全アルバムのジャケットをディスクキャッシュへ作っておく (曲送りでの読み込み待ちを無くす)。 */
    suspend fun warmUp(context: Context, songs: List<Song>, px: Int) = withContext(Dispatchers.IO) {
        for (s in songs.distinctBy { it.albumId }) {
            val key = keyOf(s.albumId, px)
            if (diskFile(context, key).exists()) continue
            try {
                val bmp = fetch(context, s, px) ?: continue
                val f = diskFile(context, key)
                f.parentFile?.mkdirs()
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                bmp.recycle()
            } catch (_: Exception) {
            }
            kotlinx.coroutines.yield()
        }
    }
}


/** ジャケットの裏に出す、ファイルの情報。 */
object FileInfoLoader {
    private fun codecName(mime: String?): String = when (mime) {
        "audio/mpeg" -> "MP3"
        "audio/mp4a-latm" -> "AAC"
        "audio/flac" -> "FLAC"
        "audio/raw" -> "PCM (WAV など)"
        "audio/vorbis" -> "Vorbis"
        "audio/opus" -> "Opus"
        "audio/alac" -> "ALAC"
        "audio/x-ms-wma", "audio/wma" -> "WMA"
        "audio/amr-wb", "audio/3gpp" -> "AMR"
        null -> "不明"
        else -> mime.removePrefix("audio/")
    }

    fun load(context: Context, song: Song): List<Pair<String, String>> {
        val rows = ArrayList<Pair<String, String>>()
        var name: String? = null
        var size = 0L
        var storeMime: String? = null
        var relPath: String? = null
        try {
            context.contentResolver.query(
                song.uri,
                arrayOf(
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.RELATIVE_PATH,
                ),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0)
                    size = c.getLong(1)
                    storeMime = c.getString(2)
                    relPath = c.getString(3)
                }
            }
        } catch (_: Exception) {
        }

        var trackMime: String? = null
        var sampleRate = 0
        var channels = 0
        var bitrate = 0
        var pcmBits = 0
        val ex = MediaExtractor()
        try {
            ex.setDataSource(context, song.uri, null)
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val m = f.getString(MediaFormat.KEY_MIME)
                if (m != null && m.startsWith("audio/")) {
                    trackMime = m
                    if (f.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    if (f.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (f.containsKey(MediaFormat.KEY_BIT_RATE)) bitrate = f.getInteger(MediaFormat.KEY_BIT_RATE)
                    if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        pcmBits = when (f.getInteger(MediaFormat.KEY_PCM_ENCODING)) {
                            3 -> 8
                            2 -> 16
                            21 -> 24
                            22 -> 32
                            4 -> 32
                            else -> 0
                        }
                    }
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                ex.release()
            } catch (_: Exception) {
            }
        }

        val ext = name?.substringAfterLast('.', "")?.uppercase(Locale.ROOT).orEmpty()
        rows += "形式" to (ext.ifBlank { "不明" } + (storeMime?.let { "  ($it)" } ?: ""))
        rows += "コーデック" to codecName(trackMime)
        val sec = song.durationMs / 1000.0
        val total = song.durationMs / 1000
        rows += "長さ" to String.format(Locale.US, "%d:%02d  (%.1f 秒)", total / 60, total % 60, sec)
        val kbps = when {
            bitrate > 0 -> bitrate / 1000
            size > 0 && sec > 0 -> (size * 8 / sec / 1000).toInt()
            else -> 0
        }
        if (kbps > 0) rows += "ビットレート" to "$kbps kbps"
        if (sampleRate > 0) rows += "サンプリング周波数" to String.format(Locale.US, "%.1f kHz", sampleRate / 1000f)
        if (channels > 0) {
            rows += "チャンネル" to when (channels) {
                1 -> "モノラル"
                2 -> "ステレオ"
                else -> "$channels ch"
            }
        }
        if (pcmBits > 0) rows += "ビット深度" to "$pcmBits bit"
        if (size > 0) rows += "ファイルサイズ" to String.format(Locale.US, "%.2f MB", size / 1024.0 / 1024.0)
        relPath?.takeIf { it.isNotBlank() }?.let { rows += "場所" to it.trimEnd('/') }
        return rows
    }
}
