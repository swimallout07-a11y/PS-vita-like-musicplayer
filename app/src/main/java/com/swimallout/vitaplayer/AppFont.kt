package com.swimallout.vitaplayer

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import java.io.File

/**
 * 好きなフォントファイル (ttf / otf) を選んで、アプリ全体の文字に使う。
 * フォントは端末の中 (アプリ専用の場所) にコピーするだけで、アプリには同梱しない。
 */
object AppFont {
    var family by mutableStateOf<FontFamily?>(null)
        private set
    var name by mutableStateOf("")
        private set

    private fun file(ctx: Context) = File(ctx.filesDir, "custom_font.ttf")
    private fun nameFile(ctx: Context) = File(ctx.filesDir, "custom_font.name")

    fun load(ctx: Context) {
        family = try {
            val f = file(ctx)
            if (f.exists() && looksLikeFont(f)) {
                name = try { nameFile(ctx).readText() } catch (e: Throwable) { "" }
                FontFamily(Typeface.createFromFile(f))
            } else null
        } catch (e: Throwable) { null }
        if (family == null) name = ""
    }

    /** 先頭4バイトで、フォントファイルかどうかを確かめる (ttf / otf / ttc)。 */
    private fun looksLikeFont(f: File): Boolean = try {
        f.inputStream().use { s ->
            val b = ByteArray(4)
            if (s.read(b) != 4) false else {
                val t = String(b, Charsets.ISO_8859_1)
                (b[0].toInt() == 0 && b[1].toInt() == 1 && b[2].toInt() == 0 && b[3].toInt() == 0) ||
                    t == "OTTO" || t == "true" || t == "ttcf"
            }
        }
    } catch (e: Throwable) { false }

    fun import(ctx: Context, uri: Uri, displayName: String): Boolean {
        return try {
            val tmp = File(ctx.filesDir, "custom_font.tmp")
            ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } } ?: return false
            if (!looksLikeFont(tmp)) { tmp.delete(); return false }
            val dst = file(ctx)
            dst.delete()
            if (!tmp.renameTo(dst)) { tmp.delete(); return false }
            nameFile(ctx).writeText(displayName)
            load(ctx)
            family != null
        } catch (e: Throwable) { false }
    }

    fun clear(ctx: Context) {
        file(ctx).delete(); nameFile(ctx).delete()
        family = null; name = ""
    }
}
