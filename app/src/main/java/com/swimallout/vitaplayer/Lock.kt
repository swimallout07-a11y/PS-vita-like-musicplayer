package com.swimallout.vitaplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

/** 画面のふちの内側 (矩形) を、法線 n・位置 s の直線で切った多角形。keepFar=true なら角から遠い側を残す。 */
private fun clipRect(w: Float, h: Float, cx: Float, cy: Float, nx: Float, ny: Float, s: Float, keepFar: Boolean): List<Offset> {
    val pts = listOf(Offset(0f, 0f), Offset(w, 0f), Offset(w, h), Offset(0f, h))
    fun dist(p: Offset) = ((p.x - cx) * nx + (p.y - cy) * ny - s) * (if (keepFar) 1f else -1f)
    val out = ArrayList<Offset>()
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        val da = dist(a)
        val db = dist(b)
        if (da >= 0f) out += a
        if ((da >= 0f) != (db >= 0f)) {
            val t = da / (da - db)
            out += Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        }
    }
    return out
}

private fun poly(pts: List<Offset>): Path = Path().apply {
    if (pts.isEmpty()) return@apply
    moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    close()
}

/**
 * PS Vita の起動直後のように、右上からページがめくれて、中のホーム画面が現れる。
 * 読み込みが済めばすぐ自動でめくれる。隠し機能: 待っている間に5回タップすると自動でめくれなくなり、右上の角を自分でつまんでめくれる。
 */
@Composable
fun LaunchPeel(ready: Boolean) {
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return
    val readyNow by androidx.compose.runtime.rememberUpdatedState(ready)
    val peel = remember { Animatable(0f) }      // 0 = めくれていない、1 = 完全にめくれた
    var taps by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun finish() {
        if (started) return
        started = true
        scope.launch {
            peel.stop()
            peel.animateTo(1f, tween(if (manual) 520 else 1000, easing = CubicBezierEasing(0.5f, 0f, 0.85f, 0.6f)))
            done = true
        }
    }

    // 自動: 準備が整ったらすぐめくる (待ち時間は設定。準備に時間がかかるときはそれより長くなる。最大でさらに6秒)
    LaunchedEffect(Unit) {
        delay((UiSettings.lockWait * 1000f).toLong())
        var extra = 0L
        while (!manual && !started && !readyNow && extra < 6000L) { delay(50); extra += 50 }
        if (!manual) finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    if (started || manual) return@detectTapGestures
                    taps++
                    if (taps >= 5) {
                        manual = true      // 自動でめくれなくなる。ここからは自分で角をつまんでめくる
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                })
            }
            .pointerInput(Unit) {
                var grabbed = false
                detectDragGestures(
                    onDragStart = { o ->
                        grabbed = manual && !started && o.x > size.width * 0.5f && o.y < size.height * 0.45f
                    },
                    onDragEnd = {
                        if (grabbed) {
                            grabbed = false
                            if (peel.value > 0.28f) finish() else scope.launch { peel.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) }
                        }
                    },
                    onDragCancel = {
                        if (grabbed) { grabbed = false; scope.launch { peel.animateTo(0f) } }
                    },
                ) { change, _ ->
                    if (!grabbed) return@detectDragGestures
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val diag = hypot(w, h)
                    val nx = -w / diag
                    val ny = h / diag
                    // 指の位置が、折り目で裏返った角の位置になる
                    val s = (((change.position.x - w) * nx + change.position.y * ny) / 2f).coerceAtLeast(0f)
                    scope.launch { peel.snapTo((s / (diag * 1.02f)).coerceIn(0f, 1f)) }
                    change.consume()
                }
            }
            .drawWithContent {
                val w = size.width
                val h = size.height
                val diag = hypot(w, h)
                // 角 (右上) から左下へ向かう向き
                val nx = -w / diag
                val ny = h / diag
                val s = peel.value * diag * 1.02f
                if (s <= 0.5f) {
                    drawContent()
                    return@drawWithContent
                }
                val remain = clipRect(w, h, w, 0f, nx, ny, s, keepFar = true)
                if (remain.size >= 3) {
                    clipPath(poly(remain)) { this@drawWithContent.drawContent() }
                }
                // 折り目の影 (残ったページ側から、めくれた側へ落ちる)
                val fx = w + nx * s
                val fy = ny * s
                val tangent = Offset(-ny, nx)
                val shadow = Brush.linearGradient(
                    listOf(Color(0x66000000), Color.Transparent),
                    start = Offset(fx, fy), end = Offset(fx + nx * 46f, fy + ny * 46f),
                )
                if (remain.size >= 3) clipPath(poly(remain)) { drawRect(shadow) }
                // めくれた角は、折り目で裏返って重なる (ページの裏側)
                val peeled = clipRect(w, h, w, 0f, nx, ny, s, keepFar = false)
                if (peeled.size >= 3) {
                    val flap = peeled.map { p ->
                        val dd = (p.x - w) * nx + p.y * ny
                        val k = 2f * (s - dd)
                        Offset(p.x + k * nx, p.y + k * ny)
                    }
                    val fp = poly(flap)
                    val back = Brush.linearGradient(
                        listOf(Color(0xFFEFE6FA), Color(0xFFCDBBEA), Color(0xFFF8F3FF)),
                        start = Offset(fx - nx * 4f, fy - ny * 4f), end = Offset(fx - nx * 260f, fy - ny * 260f),
                    )
                    clipPath(fp) { drawRect(back) }
                    // 折り目のきわを、わずかに暗く
                    clipPath(fp) {
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color(0x33000000), Color.Transparent),
                                start = Offset(fx, fy), end = Offset(fx - nx * 40f, fy - ny * 40f),
                            ),
                        )
                    }
                    // 裏返った角の下に落ちる影
                    val _t = tangent
                }
            },
    ) {
        // めくる前のページ (Vita のロック画面のような表示)
        LockPage()
    }
}

@Composable
private fun LockPage() {
    Box(Modifier.fillMaxSize().background(Theme.brush()), contentAlignment = Alignment.Center) {
        Text(
            "MUSIC VITA",
            color = Theme.ink,
            fontSize = 40.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 8.sp,
        )
    }
}
