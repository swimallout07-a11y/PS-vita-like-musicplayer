package com.swimallout.vitaplayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/** ネット検索の候補 (サムネイルと、保存するときの大きい画像)。 */
data class PhotoCandidate(val thumb: String, val full: String, val label: String)

/**
 * アーティスト写真 (アーティスト画像)。アーティスト名ごとに filesDir/artist_photos/<hash>.jpg に保存する。
 * 登録方法は、端末の画像から選ぶ・ネットで探す の2つ。
 * ネット検索は Convx の「ネットで探して端末に保存」と同じ作りで、公開API (Deezer / iTunes Search) だけを使う。
 */
object ArtistPhotos {
    /** 登録・削除のたびに増やして、画面を更新させる。 */
    var version by mutableIntStateOf(0)
        private set

    private const val MAX = 800

    private fun dir(ctx: Context) = File(ctx.filesDir, "artist_photos").apply { mkdirs() }

    private fun key(name: String): String =
        MessageDigest.getInstance("SHA-1").digest(name.toByteArray()).joinToString("") { "%02x".format(it) }.take(24)

    fun file(ctx: Context, name: String) = File(dir(ctx), key(name) + ".jpg")

    fun has(ctx: Context, name: String): Boolean {
        @Suppress("UNUSED_VARIABLE") val v = version
        return file(ctx, name).exists()
    }

    fun remove(ctx: Context, name: String) {
        file(ctx, name).delete()
        version++
    }

    /** 正方形に中央を切り抜いて保存。 */
    private fun saveBitmap(ctx: Context, name: String, src: Bitmap) {
        val side = minOf(src.width, src.height)
        val sq = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val out = if (side > MAX) Bitmap.createScaledBitmap(sq, MAX, MAX, true) else sq
        val f = file(ctx, name)
        val tmp = File(f.parentFile, f.name + ".part")
        tmp.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        tmp.renameTo(f)
        version++
    }

    private fun decodeBytes(bytes: ByteArray): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        var s = 1
        while (o.outWidth / s > MAX * 2 || o.outHeight / s > MAX * 2) s *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s })
    }

    /** 端末の画像から登録。 */
    suspend fun saveFromUri(ctx: Context, name: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext false
            val bmp = decodeBytes(bytes) ?: return@withContext false
            saveBitmap(ctx, name, bmp)
            true
        } catch (e: Throwable) { false }
    }

    /** ネットの画像を保存。 */
    suspend fun saveFromUrl(ctx: Context, name: String, url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val bytes = download(url) ?: return@withContext false
            val bmp = decodeBytes(bytes) ?: return@withContext false
            saveBitmap(ctx, name, bmp)
            true
        } catch (e: Throwable) { false }
    }

    fun download(url: String, limit: Int = 12 * 1024 * 1024): ByteArray? {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 12000
        c.setRequestProperty("User-Agent", "MusicVita")
        return try {
            if (c.responseCode !in 200..299) null else {
                val bo = ByteArrayOutputStream()
                c.inputStream.use { ins ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        bo.write(buf, 0, n)
                        if (bo.size() > limit) return null
                    }
                }
                bo.toByteArray()
            }
        } finally { c.disconnect() }
    }

    private fun getJson(url: String): JSONObject? = try {
        download(url)?.let { JSONObject(String(it)) }
    } catch (e: Throwable) { null }

    /** ネットで候補を探す。Deezer のアーティスト写真を先に、iTunes のアルバム画像を後ろに。 */
    suspend fun searchNet(query: String): List<PhotoCandidate> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query, "UTF-8")
        val out = ArrayList<PhotoCandidate>()
        getJson("https://api.deezer.com/search/artist?q=$q&limit=12")?.optJSONArray("data")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val big = o.optString("picture_xl")
                val med = o.optString("picture_medium")
                // 写真が無いアーティストは、共通のダミー画像が返る (URLに「/artist//」)
                if (big.isBlank() || big.contains("/artist//")) continue
                out += PhotoCandidate(med.ifBlank { big }, big, "Deezer: " + o.optString("name"))
            }
        }
        getJson("https://itunes.apple.com/search?term=$q&entity=album&limit=12&country=JP")?.optJSONArray("results")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val a = o.optString("artworkUrl100")
                if (a.isBlank()) continue
                out += PhotoCandidate(
                    a.replace("100x100bb", "300x300bb"),
                    a.replace("100x100bb", "1200x1200bb"),
                    "iTunes: " + o.optString("artistName") + " / " + o.optString("collectionName"),
                )
            }
        }
        out
    }

    /** アルバムのジャケット候補 (iTunes Search API)。 */
    suspend fun searchCovers(query: String): List<PhotoCandidate> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query, "UTF-8")
        val out = ArrayList<PhotoCandidate>()
        getJson("https://itunes.apple.com/search?term=$q&entity=album&limit=24&country=JP")?.optJSONArray("results")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val a = o.optString("artworkUrl100")
                if (a.isBlank()) continue
                out += PhotoCandidate(
                    a.replace("100x100bb", "300x300bb"), a.replace("100x100bb", "1200x1200bb"),
                    o.optString("artistName") + " / " + o.optString("collectionName"),
                )
            }
        }
        out
    }

    private fun tagCoverFile(ctx: Context) = File(ctx.cacheDir, "tagcover.jpg")

    private fun saveCover(ctx: Context, bmp: Bitmap): File {
        val maxSide = 1200
        val sc = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
        val out = if (sc < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * sc).toInt(), (bmp.height * sc).toInt(), true) else bmp
        val f = tagCoverFile(ctx)
        f.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return f
    }

    /** タグ編集で使うジャケット画像を、端末の画像から用意する。 */
    suspend fun coverFromUri(ctx: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            decodeBytes(bytes)?.let { saveCover(ctx, it) }
        } catch (e: Throwable) { null }
    }

    /** ネットの画像から用意する。 */
    suspend fun coverFromUrl(ctx: Context, url: String): File? = withContext(Dispatchers.IO) {
        try {
            val bytes = download(url) ?: return@withContext null
            decodeBytes(bytes)?.let { saveCover(ctx, it) }
        } catch (e: Throwable) { null }
    }
}
