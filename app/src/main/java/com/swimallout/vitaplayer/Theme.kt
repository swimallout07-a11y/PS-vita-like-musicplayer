package com.swimallout.vitaplayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** メインカラー (と任意の2色目) から、背景・ガラスボタンなどの色を作る。 */
object Theme {
    private const val DEF = 0xFFA83DE0.toInt()

    private fun hsv(h: Float, s: Float, v: Float) = Color(
        android.graphics.Color.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    )

    private fun parts(c: Int): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) }

    /** システムがダークモードか (VitaRootが更新する) */
    var systemDark by mutableStateOf(true)

    /** 背景が白いとき true (文字を黒にする)。背景画像があるときは常に false。 */
    val lightBg: Boolean
        get() = !UiSettings.bgImageOn && when (UiSettings.bgMode) {
            1 -> !systemDark
            3 -> true
            else -> false
        }

    /** 背景の上に直接のる文字・線の色 */
    val ink: Color get() = if (lightBg) Color(0xFF1A1A1A) else Color.White

    /** 背景の上に重ねる薄い面 (白or黒の透明) */
    fun wash(alpha: Float): Color = (if (lightBg) Color.Black else Color.White).copy(alpha = alpha)

    /** 水のデザインを使っているか (背景が画像や単色のときは使わない) */
    val aquaOn: Boolean get() = UiSettings.aqua && UiSettings.bgMode == 0 && !UiSettings.bgImageOn

    private const val AQUA_DEF = 0xFF1C9DB5.toInt()

    val base: Int get() = UiSettings.themeColor.takeIf { it != 0 } ?: (if (aquaOn) AQUA_DEF else DEF)

    /** 水の色 (深い所・中間・浅い所)。テーマ色を選んでいればその色の水になる */
    fun aqua(): Triple<Color, Color, Color> {
        if (UiSettings.themeColor == 0) {
            return Triple(Color(0xFF021428), Color(0xFF065C80), Color(0xFF52CCCC))
        }
        val p = parts(base)
        return Triple(hsv(p[0], p[1], p[2] * 0.16f), hsv(p[0], p[1] * 0.9f, p[2] * 0.58f), hsv(p[0] + 8f, p[1] * 0.5f, minOf(1f, p[2] * 0.95f)))
    }
    val isDefault: Boolean get() = UiSettings.themeColor == 0 && UiSettings.themeColor2 == 0

    /** 背景の縦グラデーション (上=濃い → 下=明るい)。 */
    fun brush(): Brush {
        when (UiSettings.bgMode) {
            1 -> return androidx.compose.ui.graphics.SolidColor(if (systemDark) Color.Black else Color.White)
            2 -> return androidx.compose.ui.graphics.SolidColor(Color.Black)
            3 -> return androidx.compose.ui.graphics.SolidColor(Color.White)
        }
        if (isDefault) {
            return Brush.verticalGradient(
                0f to Color(0xFF6A2DD2), 0.5f to Color(0xFFA83DE0), 0.82f to Color(0xFFDC5BE0), 1f to Color(0xFFF08AEA),
            )
        }
        val (h, s, v) = parts(base).let { Triple(it[0], it[1], it[2]) }
        val top = hsv(h - 16f, s, v * 0.75f)
        val mid = hsv(h, s, v)
        var low = hsv(h + 14f, s * 0.8f, v)
        var bottom = hsv(h + 22f, s * 0.55f, v * 1.07f)
        if (UiSettings.themeColor2 != 0) {
            val p = parts(UiSettings.themeColor2)
            val c2 = hsv(p[0], p[1], p[2])
            low = androidx.compose.ui.graphics.lerp(mid, c2, 0.6f)
            bottom = hsv(p[0], p[1] * 0.6f, p[2] * 1.05f)
        }
        return Brush.verticalGradient(0f to top, 0.5f to mid, 0.82f to low, 1f to bottom)
    }

    /** 起動直後 (画面が描かれる前) の窓の色。設定の背景に合わせる。 */
    fun windowColor(ctx: Context): Int {
        val dark = (ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return when (UiSettings.bgMode) {
            1 -> if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            2 -> android.graphics.Color.BLACK
            3 -> android.graphics.Color.WHITE
            else -> {
                if (aquaOn && UiSettings.themeColor == 0) 0xFF021428.toInt() else if (isDefault) 0xFF6A2DD2.toInt() else {
                    val p = parts(base)
                    hsv(p[0] - 16f, p[1], p[2] * 0.75f).let { android.graphics.Color.argb(255, (it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt()) }
                }
            }
        }
    }

    /** ガラスボタン本体の3色 (上・中・下)。 */
    fun glass(): Triple<Color, Color, Color> {
        val p = parts(base)
        return Triple(
            hsv(p[0], p[1] * 0.87f, p[2] * 0.97f),
            hsv(p[0] - 3f, p[1] * 1.07f, p[2] * 0.85f),
            hsv(p[0] + 2f, p[1] * 0.74f, p[2] * 1.03f),
        )
    }

    fun glassCircle(): Triple<Color, Color, Color> {
        val p = parts(base)
        return Triple(
            hsv(p[0] - 1f, p[1] * 0.6f, p[2] * 1.05f),
            hsv(p[0] - 3f, p[1] * 0.9f, p[2] * 0.82f),
            hsv(p[0] + 1f, p[1] * 0.62f, p[2] * 1.05f),
        )
    }

    /** 暗めの深い色 (ファイル情報の裏面など)。 */
    fun deep(): Pair<Color, Color> {
        val p = parts(base)
        return hsv(p[0] - 4f, 0.85f, 0.38f) to hsv(p[0], 0.8f, 0.62f)
    }

    /** 明るい縁の色 (吹き出しの枠など)。 */
    fun rim(): Color {
        val p = parts(base)
        return hsv(p[0], 0.22f, 1f)
    }
}

/** 好きな画像を背景にする。選んだ画像は縮小してアプリ内に保存する。 */
object BgImage {
    private fun file(ctx: Context) = File(ctx.filesDir, "bg.jpg")

    fun import(ctx: Context, uri: Uri): Boolean = try {
        val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opt) }
        var sample = 1
        while (maxOf(opt.outWidth, opt.outHeight) / sample > 2400) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
        if (bmp == null) false else {
            file(ctx).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            UiSettings.bgImageVer++
            UiSettings.bgImageOn = true
            UiSettings.save()
            true
        }
    } catch (e: Exception) {
        false
    }

    fun load(ctx: Context): ImageBitmap? = try {
        file(ctx).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }
    } catch (e: Throwable) {
        null
    }

    fun exists(ctx: Context) = file(ctx).exists()

    fun clear(ctx: Context) {
        file(ctx).delete()
        UiSettings.bgImageOn = false
        UiSettings.bgImageVer++
        UiSettings.save()
    }
}

/** 背景画像 (ぼかし・明るさ・彩度・テーマ色のかぶせ)。オフのときは何も描かない。 */
@Composable
fun BackgroundImage() {
    if (!UiSettings.bgImageOn) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ver = UiSettings.bgImageVer
    var bmp by remember(ver) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(ver) { bmp = withContext(Dispatchers.IO) { BgImage.load(ctx) } }
    val img = bmp ?: return
    val b = UiSettings.bgImgBright
    val cm = ColorMatrix().apply { setToSaturation(UiSettings.bgImgSat) }
    cm.timesAssign(ColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    val blur = UiSettings.bgImgBlur
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Image(
            bitmap = img, contentDescription = null, contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(cm),
            modifier = Modifier.fillMaxSize()
                // ぼかしで縁が透けないよう、ぼかした分だけ少し拡大する
                .graphicsLayer { val k = 1f + blur * 0.012f; scaleX = k; scaleY = k }
                .then(if (blur > 0.5f) Modifier.blur(blur.dp) else Modifier),
        )
        if (UiSettings.bgImgTint > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color(Theme.base).copy(alpha = UiSettings.bgImgTint)))
        }
    }
}
