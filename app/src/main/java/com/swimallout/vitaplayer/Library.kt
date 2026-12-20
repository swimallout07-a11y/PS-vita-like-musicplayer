package com.swimallout.vitaplayer

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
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
)

data class ArtistItem(val name: String, val albumCount: Int, val songCount: Int, val rep: Song)

data class AlbumItem(val albumId: Long, val name: String, val artist: String, val songCount: Int, val rep: Song)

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

    fun <T> sorted(items: Collection<T>, selector: (T) -> String): List<T> =
        items.map { collator.getCollationKey(normalize(selector(it))) to it }
            .sortedBy { it.first }
            .map { it.second }
}

object MusicRepository {
    fun load(context: Context): List<Song> {
        val unknown = context.getString(R.string.unknown)
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
        )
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
                    uri = ContentUris.withAppendedId(collection, id),
                )
            }
        }
        return result
    }
}

class Library(val songs: List<Song>) {
    val byId: Map<Long, Song> = songs.associateBy { it.id }

    val allSongs: List<Song> = Gojuon.sorted(songs) { it.title }

    val artists: List<ArtistItem> = Gojuon.sorted(
        songs.groupBy { it.artist }.map { (name, list) ->
            ArtistItem(name, list.map { it.albumId }.distinct().size, list.size, list.first())
        }
    ) { it.name }

    val albums: List<AlbumItem> = Gojuon.sorted(
        songs.groupBy { it.albumId }.map { (id, list) ->
            AlbumItem(id, list.first().album, list.first().artist, list.size, list.first())
        }
    ) { it.name }

    fun albumsOf(artist: String): List<AlbumItem> {
        val ids = songs.filter { it.artist == artist }.map { it.albumId }.toSet()
        return albums.filter { it.albumId in ids }
    }

    fun songsOf(artist: String?, albumId: Long?): List<Song> {
        val base = songs.filter {
            (artist == null || it.artist == artist) && (albumId == null || it.albumId == albumId)
        }
        return if (albumId != null) {
            base.sortedWith(compareBy({ it.trackNo }, { it.title }))
        } else {
            Gojuon.sorted(base) { it.title }
        }
    }
}

object ArtLoader {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun load(context: Context, song: Song, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${song.albumId}_$px"
        cache.get(key)?.let { return@withContext it }
        val bmp = try {
            context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
        } catch (e: Exception) {
            null
        }
        if (bmp != null) cache.put(key, bmp)
        bmp
    }
}
