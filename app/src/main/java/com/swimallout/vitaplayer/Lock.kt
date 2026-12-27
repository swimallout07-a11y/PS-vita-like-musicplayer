package com.swimallout.vitaplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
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
private fun roundedPoly(l: Float, t: Float, w: Float, h: Float, r: Float, seg: Int = 10): List<Offset> {
    val out = ArrayList<Offset>()
    fun arc(cx: Float, cy: Float, a0: Float) {
        for (i in 0..seg) {
            val a = Math.toRadians((a0 + 90.0 * i / seg)).let { it }
            out += Offset(cx + r * kotlin.math.cos(a).toFloat(), cy + r * kotlin.math.sin(a).toFloat())
        }
    }
    arc(l + r, t + r, 180f)
    arc(l + w - r, t + r, 270f)
    arc(l + w - r, t + h - r, 0f)
    arc(l + r, t + h - r, 90f)
    return out
}

/** 角の丸いカードを、角 (cx,cy) から法線 n の向きに距離 s の直線で切った多角形。 */
private fun clipRect(l: Float, t: Float, w: Float, h: Float, r: Float, cx: Float, cy: Float, nx: Float, ny: Float, s: Float, keepFar: Boolean): List<Offset> {
    val pts = roundedPoly(l, t, w, h, r)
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

private fun aEndFor(nx: Float, ny: Float, cw: Float, ch: Float) = (cw * kotlin.math.abs(nx) + ch * ny) * 2.1f

/**
 * PS Vita の起動直後のように、黒い画面の真ん中のカードが、右上からめくれて中のホーム画面が現れ、全画面に広がる。
 * 読み込みが済めばすぐ自動でめくれる。隠し機能: めくれる前に5回タップすると自動でめくれなくなり、右上のめくれをつまんで自分でめくれる。
 * めくれた角は、紙のように丸く巻いて、指の位置に付いてくる。
 */
@Composable
fun LaunchPeel() {
    val peel = remember { Animatable(0f) }        // 0 = めくれていない、1 = 完全にめくれた (折り目の位置 / 最終位置)
    val phi = remember { Animatable(45f) }        // 折り目の向き (角度)。指を動かすと、角が指の方を向く
    var taps by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val readyNow by rememberUpdatedState(Launch.ready)
    val dims = remember { FloatArray(2) }         // カードの幅・高さ (描画のときに決まる)

    fun nOf(): Pair<Float, Float> {
        val r = Math.toRadians(phi.value.toDouble())
        return (-kotlin.math.cos(r)).toFloat() to kotlin.math.sin(r).toFloat()
    }

    fun finish() {
        if (started) return
        started = true
        scope.launch {
            peel.stop()
            val (nx, ny) = nOf()
            val idleA = dims[0] * IDLE_CURL
            val aE = aEndFor(nx, ny, dims[0], dims[1]).coerceAtLeast(1f)
            if (!dragging) peel.snapTo(maxOf(peel.value, idleA / aE))
            peel.animateTo(1f, tween(if (manual) 560 else 1000, easing = CubicBezierEasing(0.45f, 0f, 0.8f, 0.7f)))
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
                        manual = true      // 自動でめくれなくなる。ここからは自分でめくれをつまんでめくる
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                })
            }
            .pointerInput(Unit) {
                var grabbed = false
                var offX = 0f
                var offY = 0f
                detectDragGestures(
                    onDragStart = { o ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val cw = w * CARD
                        val ch = h * CARD
                        val cx = (w + cw) / 2f
                        val cy = (h - ch) / 2f
                        grabbed = manual && !started && hypot(o.x - cx, o.y - cy) < cw * 0.42f
                        dragging = grabbed
                        if (grabbed) {
                            // 今のめくれの先端と、指の位置のずれを覚えておく (つかんだ瞬間に飛ばないように)
                            val (nx, ny) = nOf()
                            val a = maxOf(peel.value * aEndFor(nx, ny, cw, ch), cw * IDLE_CURL)
                            offX = (cx + 2f * a * nx) - o.x
                            offY = (cy + 2f * a * ny) - o.y
                        }
                    },
                    onDragEnd = {
                        if (grabbed) {
                            grabbed = false
                            dragging = false
                            if (peel.value > 0.12f) finish() else scope.launch {
                                launch { phi.animateTo(45f, tween(380)) }
                                peel.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
                            }
                        }
                    },
                    onDragCancel = {
                        if (grabbed) { grabbed = false; dragging = false; scope.launch { phi.animateTo(45f); peel.animateTo(0f) } }
                    },
                ) { change, _ ->
                    if (!grabbed) return@detectDragGestures
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val cw = w * CARD
                    val ch = h * CARD
                    val cx = (w + cw) / 2f
                    val cy = (h - ch) / 2f
                    // 先端が指の位置に来るように、折り目の向きと位置を決める
                    val dx = change.position.x + offX - cx
                    val dy = change.position.y + offY - cy
                    val len = hypot(dx, dy)
                    if (len > 6f) {
                        val ang = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), (-dx).toDouble())).toFloat().coerceIn(12f, 78f)
                        scope.launch { phi.snapTo(ang) }
                    }
                    val r = Math.toRadians(phi.value.toDouble())
                    val nx = (-kotlin.math.cos(r)).toFloat()
                    val ny = kotlin.math.sin(r).toFloat()
                    val a = len / 2f
                    scope.launch { peel.snapTo((a / aEndFor(nx, ny, cw, ch)).coerceIn(0f, 1f)) }
                    change.consume()
                }
            }
            .drawWithContent {
                val w = size.width
                val h = size.height
                val cw = w * CARD
                val ch = h * CARD
                dims[0] = cw
                dims[1] = ch
                val cl = (w - cw) / 2f
                val ct = (h - ch) / 2f
                val rr = 28.dp.toPx()
                val diag = hypot(cw, ch)
                val cx = cl + cw
                val cy = ct
                val rad = Math.toRadians(phi.value.toDouble())
                val nx = (-kotlin.math.cos(rad)).toFloat()
                val ny = kotlin.math.sin(rad).toFloat()
                val aEnd = aEndFor(nx, ny, cw, ch)
                // めくり始める前は、右上の角が小さくめくれたまま固定。つまんでいる間・めくっている間は、その動きに従う
                var a = peel.value * aEnd
                if (!started && !dragging) a = maxOf(a, cw * IDLE_CURL)
                if (Launch.expand > 0f || peel.value >= 1f) return@drawWithContent   // めくり終わったあとは何も描かない

                val cardPath = Path().apply { addRoundRect(RoundRect(cl, ct, cl + cw, ct + ch, CornerRadius(rr))) }
                val remain = clipRect(cl, ct, cw, ch, rr, cx, cy, nx, ny, a, keepFar = true)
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
                if (a <= 0.5f) return@drawWithContent
                val fx = cx + nx * a
                val fy = cy + ny * a
                // 折り目のきわの影 (残ったページ側へ)
                if (remain.size >= 3) {
                    clipPath(cardPath) {
                        clipPath(poly(remain)) {
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color(0x66000000), Color.Transparent),
                                    start = Offset(fx, fy), end = Offset(fx + nx * 56f, fy + ny * 56f),
                                ),
                            )
                        }
                    }
                }
                // めくれた部分は、折り目で円筒のように丸く巻いてから、残ったページの上に折り返される (ページの裏側)
                val peeled = clipRect(cl, ct, cw, ch, rr, cx, cy, nx, ny, a, keepFar = false)
                if (peeled.size >= 3) {
                    val roll = minOf(6.dp.toPx(), a / (Math.PI.toFloat() * 2.6f))   // 巻きの半径
                    val tx = -ny
                    val ty = nx
                    // 点 (u, v) → 画面。u は角から折り目の向き、v はそれに直交
                    fun mapX(u: Float): Float {
                        val l = a - u                      // 折り目からの紙の長さ
                        val th = l / roll
                        return if (th < Math.PI.toFloat()) a - roll * kotlin.math.sin(th) else a + (l - roll * Math.PI.toFloat())
                    }
                    // めくれの下に落ちる影 (ページに浮いて見えるように)。先端側にずらして薄く重ねる
                    run {
                        val outline = peeled.map { p ->
                            val u = (p.x - cx) * nx + (p.y - cy) * ny
                            val v = (p.x - cx) * tx + (p.y - cy) * ty
                            val x = mapX(u.coerceIn(0f, a))
                            Offset(cx + x * nx + v * tx, cy + x * ny + v * ty)
                        }
                        if (remain.size >= 3) clipPath(cardPath) {
                            clipPath(poly(remain)) {
                                for ((k, al) in listOf(10f to 0.10f, 6f to 0.14f, 3f to 0.18f)) {
                                    drawPath(poly(outline.map { Offset(it.x + nx * k * 0.7f - tx * 0f, it.y + ny * k * 0.7f + 2f * k * 0.15f) }), Color.Black.copy(alpha = al))
                                }
                            }
                        }
                    }
                    val step = 3f
                    var l1 = 0f
                    while (l1 < a) {
                        val l2 = minOf(l1 + step, a)
                        val uHi = a - l1
                        val uLo = a - l2 - 0.8f          // すき間が出ないよう、少し重ねる
                        var part = clipRect2(peeled, cx, cy, nx, ny, uLo, keepFar = true)
                        part = clipRect2(part, cx, cy, nx, ny, uHi, keepFar = false)
                        if (part.size >= 3) {
                            val mapped = part.map { p ->
                                val u = (p.x - cx) * nx + (p.y - cy) * ny
                                val v = (p.x - cx) * tx + (p.y - cy) * ty
                                val x = mapX(u.coerceIn(0f, a))
                                Offset(cx + x * nx + v * tx, cy + x * ny + v * ty)
                            }
                            val th = ((l1 + l2) / 2f) / roll
                            val b = if (th >= Math.PI.toFloat()) 0.97f else (0.90f - 0.42f * kotlin.math.cos(th)).coerceIn(0.50f, 1.0f)
                            drawPath(poly(mapped), Color(0.93f * b, 0.93f * b, 0.95f * b))
                        }
                        l1 = l2
                    }
                }
            },
    ) {
        LaunchCardContent()
    }
}

/** 既に切り出した多角形 pts を、さらに u = s の直線で切る。 */
private fun clipRect2(pts: List<Offset>, cx: Float, cy: Float, nx: Float, ny: Float, s: Float, keepFar: Boolean): List<Offset> {
    fun dist(p: Offset) = ((p.x - cx) * nx + (p.y - cy) * ny - s) * (if (keepFar) 1f else -1f)
    val out = ArrayList<Offset>()
    for (i in pts.indices) {
        val p = pts[i]
        val q = pts[(i + 1) % pts.size]
        val dp = dist(p)
        val dq = dist(q)
        if (dp >= 0f) out += p
        if ((dp >= 0f) != (dq >= 0f)) {
            val k = dp / (dp - dq)
            out += Offset(p.x + (q.x - p.x) * k, p.y + (q.y - p.y) * k)
        }
    }
    return out
}

private const val IDLE_CURL = 0.115f   // めくり始める前の、角のめくれの大きさ (カードの幅に対する比率)

/** カードの中身: 用意したロゴの画像 (透過の白いロゴ) を真ん中に置く。 */
@Composable
private fun LaunchCardContent() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.launch_logo),
            contentDescription = null,
            modifier = Modifier.width(288.dp),   // 起動直後の OS スプラッシュのロゴと同じ大きさ (切り替わりが分からないように)
        )
    }
}
