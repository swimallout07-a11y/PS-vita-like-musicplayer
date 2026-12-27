package com.swimallout.vitaplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

/** 起動アニメーションの状態。アプリを起動し直すまで一度きり。 */
object Launch {
    var ready by mutableStateOf(false)        // 曲の読み込みが済んだ
    var finished by mutableStateOf(false)     // アニメーションが終わった
    var expand by mutableFloatStateOf(0f)     // 0 = カードの大きさ、1 = 全画面
}

private const val CARD = 0.80f   // 最初のカードの大きさ (画面に対する比率)

/** アプリ本体を、起動直後は小さなカードの中に収めて見せ、めくれたあとに全画面へ広げる。 */
@Composable
fun LaunchHost(content: @Composable () -> Unit) {
    val active = UiSettings.lockAnim && !Launch.finished
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = if (active) Launch.expand else 1f
                    val sc = CARD + (1f - CARD) * t
                    scaleX = sc
                    scaleY = sc
                    if (active && t < 1f) {
                        shape = RoundedCornerShape((28.dp.toPx() / CARD) * (1f - t))
                        clip = true
                    }
                },
        ) { content() }
        if (active) LaunchPeel()
    }
}

/** 画面の矩形 (l,t,w,h) を、角 (cx,cy) から法線 n の向きに距離 s の直線で切った多角形。 */
private fun clipRect(l: Float, t: Float, w: Float, h: Float, cx: Float, cy: Float, nx: Float, ny: Float, s: Float, keepFar: Boolean): List<Offset> {
    val pts = listOf(Offset(l, t), Offset(l + w, t), Offset(l + w, t + h), Offset(l, t + h))
    fun dist(p: Offset) = ((p.x - cx) * nx + (p.y - cy) * ny - s) * (if (keepFar) 1f else -1f)
    val out = ArrayList<Offset>()
    for (i in pts.indices) {
        val a = pts[i]
        val b = pts[(i + 1) % pts.size]
        val da = dist(a)
        val db = dist(b)
        if (da >= 0f) out += a
        if ((da >= 0f) != (db >= 0f)) {
            val k = da / (da - db)
            out += Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)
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
 * PS Vita の起動直後のように、黒い画面の真ん中のカードが、右上からめくれて中のホーム画面が現れ、全画面に広がる。
 * 読み込みが済めばすぐ自動でめくれる。隠し機能: めくれる前に5回タップすると自動でめくれなくなり、カードの右上の角をつまんで自分でめくれる。
 */
@Composable
fun LaunchPeel() {
    val peel = remember { Animatable(0f) }      // 0 = めくれていない、1 = 完全にめくれた
    var taps by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val readyNow by rememberUpdatedState(Launch.ready)
    var dragging by remember { mutableStateOf(false) }
    // 最初から、右上の角が小さくぺらぺらと揺れている (Vita のロック画面と同じ)
    val flutter by rememberInfiniteTransition(label = "flutter").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flutterT",
    )

    fun finish() {
        if (started) return
        started = true
        scope.launch {
            peel.stop()
            if (!dragging) peel.snapTo(0.06f + 0.035f * flutter)
            peel.animateTo(1f, tween(if (manual) 520 else 900, easing = CubicBezierEasing(0.5f, 0f, 0.85f, 0.6f)))
            // めくれたあと、中身が全画面へ広がる
            val a = Animatable(0f)
            a.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) { Launch.expand = value }
            Launch.finished = true
        }
    }

    // 自動: 準備が整ったらすぐめくる (最短待ち時間は設定。準備に時間がかかるときはそれより長い。最大でさらに6秒)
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
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        grabbed = manual && !started && o.x > w * 0.5f && o.y < h * 0.45f
                        dragging = grabbed
                    },
                    onDragEnd = {
                        if (grabbed) {
                            grabbed = false
                            dragging = false
                            if (peel.value > 0.28f) finish() else scope.launch { peel.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)); dragging = false }
                        }
                    },
                    onDragCancel = {
                        if (grabbed) { grabbed = false; dragging = false; scope.launch { peel.animateTo(0f) } }
                    },
                ) { change, _ ->
                    if (!grabbed) return@detectDragGestures
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val cw = w * CARD
                    val ch = h * CARD
                    val diag = hypot(cw, ch)
                    val nx = -cw / diag
                    val ny = ch / diag
                    val cx = (w + cw) / 2f
                    val cy = (h - ch) / 2f
                    // 指の位置が、折り目で裏返った角の位置になる
                    val s = (((change.position.x - cx) * nx + (change.position.y - cy) * ny) / 2f).coerceAtLeast(0f)
                    scope.launch { peel.snapTo((s / (diag * 1.02f)).coerceIn(0f, 1f)) }
                    change.consume()
                }
            }
            .drawWithContent {
                val w = size.width
                val h = size.height
                val cw = w * CARD
                val ch = h * CARD
                val cl = (w - cw) / 2f
                val ct = (h - ch) / 2f
                val rr = 28.dp.toPx()
                val diag = hypot(cw, ch)
                val nx = -cw / diag
                val ny = ch / diag
                val cx = cl + cw
                val cy = ct
                // めくり始める前は、角が小さくぺらぺら揺れる。つまんでいる間・めくっている間は、その動きに従う
                val pv = if (started || dragging || peel.value > 0.02f) peel.value else 0.06f + 0.035f * flutter
                val s = pv * diag * 1.02f
                if (Launch.expand > 0f || pv >= 1f) return@drawWithContent   // めくり終わったあとは何も描かない

                val cardPath = Path().apply { addRoundRect(RoundRect(cl, ct, cl + cw, ct + ch, CornerRadius(rr))) }
                val remain = clipRect(cl, ct, cw, ch, cx, cy, nx, ny, s, keepFar = true)
                if (remain.size >= 3) {
                    clipPath(cardPath) {
                        clipPath(poly(remain)) {
                            drawRect(
                                Brush.radialGradient(listOf(Color(0xFF1B1B22), Color(0xFF09090C)), center = Offset(w / 2f, h * 0.45f), radius = diag * 0.8f),
                                topLeft = Offset(cl, ct), size = Size(cw, ch),
                            )
                            drawRoundRect(
                                Color.White.copy(alpha = 0.16f), topLeft = Offset(cl + 0.5f, ct + 0.5f), size = Size(cw - 1f, ch - 1f),
                                cornerRadius = CornerRadius(rr), style = Stroke(width = 1.dp.toPx()),
                            )
                            this@drawWithContent.drawContent()
                        }
                    }
                }
                if (s <= 0.5f) return@drawWithContent
                val fx = cx + nx * s
                val fy = cy + ny * s
                // 折り目の影 (残ったページ側へ)
                if (remain.size >= 3) {
                    clipPath(cardPath) {
                        clipPath(poly(remain)) {
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color(0x77000000), Color.Transparent),
                                    start = Offset(fx, fy), end = Offset(fx + nx * 46f, fy + ny * 46f),
                                ),
                            )
                        }
                    }
                }
                // めくれた角は、折り目で裏返って重なる (ページの裏側)
                val peeled = clipRect(cl, ct, cw, ch, cx, cy, nx, ny, s, keepFar = false)
                if (peeled.size >= 3) {
                    val flap = peeled.map { p ->
                        val dd = (p.x - cx) * nx + (p.y - cy) * ny
                        val k = 2f * (s - dd)
                        Offset(p.x + k * nx, p.y + k * ny)
                    }
                    val fp = poly(flap)
                    clipPath(fp) {
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color(0xFFF2F2F5), Color(0xFFB9B9C4), Color(0xFFEDEDF2)),
                                start = Offset(fx - nx * 4f, fy - ny * 4f), end = Offset(fx - nx * 260f, fy - ny * 260f),
                            ),
                        )
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color(0x44000000), Color.Transparent),
                                start = Offset(fx, fy), end = Offset(fx - nx * 40f, fy - ny * 40f),
                            ),
                        )
                    }
                }
            },
    ) {
        LaunchCardContent()
    }
}

/** カードの中身: 簡略化したアイコンの円盤を後ろに置き、その上に MUSIC VITA の文字 (ユニバーサルミュージックのロゴの雰囲気)。 */
@Composable
private fun LaunchCardContent() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * CARD * 0.36f
            val white = Color.White
            // 円盤: 外周を二重の細い輪で
            drawCircle(white.copy(alpha = 0.92f), radius = r, center = c, style = Stroke(width = 2.2.dp.toPx()))
            drawCircle(white.copy(alpha = 0.40f), radius = r * 0.93f, center = c, style = Stroke(width = 1.dp.toPx()))
            drawCircle(white.copy(alpha = 0.22f), radius = r * 0.60f, center = c, style = Stroke(width = 1.dp.toPx()))
            drawCircle(white.copy(alpha = 0.55f), radius = r * 0.10f, center = c, style = Stroke(width = 1.5.dp.toPx()))
            // 音符 (簡略化): 二つの玉と、桁でつないだ棒
            val nb = Color.White.copy(alpha = 0.16f)
            val u = r * 0.26f
            val lx = c.x - u * 1.5f
            val rx = c.x + u * 0.9f
            val by = c.y + u * 1.9f
            drawOval(nb, topLeft = Offset(lx - u * 0.9f, by - u * 0.55f), size = Size(u * 1.8f, u * 1.2f))
            drawOval(nb, topLeft = Offset(rx - u * 0.9f, by - u * 0.55f - u * 0.5f), size = Size(u * 1.8f, u * 1.2f))
            drawRect(nb, topLeft = Offset(lx + u * 0.75f, c.y - u * 1.8f), size = Size(u * 0.28f, by - (c.y - u * 1.8f)))
            drawRect(nb, topLeft = Offset(rx + u * 0.75f, c.y - u * 2.3f), size = Size(u * 0.28f, by - u * 0.5f - (c.y - u * 2.3f)))
            val beam = Path().apply {
                moveTo(lx + u * 0.75f, c.y - u * 1.8f); lineTo(rx + u * 1.03f, c.y - u * 2.3f)
                lineTo(rx + u * 1.03f, c.y - u * 1.6f); lineTo(lx + u * 0.75f, c.y - u * 1.1f); close()
            }
            drawPath(beam, nb)
        }
        Text(
            "MUSIC VITA",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 7.sp,
        )
    }
}
