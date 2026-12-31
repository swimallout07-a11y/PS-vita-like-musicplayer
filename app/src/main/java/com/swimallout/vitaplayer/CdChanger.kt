package com.swimallout.vitaplayer

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * CDチェンジャー風のアルバム一覧。
 * シャンパンゴールドの筐体、ドットのLCD、窓の中にディスクが縦に並ぶ回転式ラック。
 * 左右になぞるとディスクが入れ替わり、真ん中のディスクをタップするとそのアルバムを開く。
 */
private val GoldHi = Color(0xFFE6DAB9)
private val GoldMid = Color(0xFFCDBC93)
private val GoldLo = Color(0xFFB09C72)
private val Ink = Color(0xFF3A3122)

@Composable
fun CdChangerScreen(
    albums: List<AlbumItem>,
    onOpen: (AlbumItem) -> Unit,
    onLong: (AlbumItem) -> Unit,
    onPlay: (AlbumItem) -> Unit,
) {
    val n = albums.size
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pos = remember { Animatable(0f) }
    val ci by remember(n) { derivedStateOf { pos.value.roundToInt().coerceIn(0, max(0, n - 1)) } }
    val arts = remember(albums) { mutableStateMapOf<Int, Bitmap?>() }
    LaunchedEffect(ci, albums) {
        for (k in listOf(0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6, 7, -7, 8, -8)) {
            val i = ci + k
            if (i in 0 until n && !arts.containsKey(i)) arts[i] = ArtLoader.load(ctx, albums[i].rep, 360)
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(GoldHi, GoldMid, GoldLo)))
    ) {
        // 金属のヘアライン
        Canvas(Modifier.fillMaxSize()) {
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), 1f)
                y += 4f
            }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 104.dp)) {
            if (n == 0) {
                Lcd(Modifier.fillMaxWidth().height(110.dp)) { LcdText("NO DISC", 30) }
                return@Column
            }
            val al = albums[ci]
            Lcd(Modifier.fillMaxWidth().height(112.dp)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        LcdText("DISC", 10)
                        LcdText("%03d".format(ci + 1), 40)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        LcdText(al.name, 15, maxLines = 1)
                        LcdText(al.artist, 12, maxLines = 1, dim = true)
                        LcdText("TRACK %02d    ALL %03d".format(al.songCount, n), 11, dim = true)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // ディスクの窓
            BoxWithConstraints(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(6.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF050505), Color(0xFF1C1B19))))
                    .border(3.dp, Brush.verticalGradient(listOf(Color(0xFF7C705A), Color(0xFFEFE4C6))), RoundedCornerShape(6.dp))
            ) {
                val d = LocalDensity.current
                val wPx = with(d) { maxWidth.toPx() }
                val hPx = with(d) { maxHeight.toPx() }
                val diam = min(wPx * 0.58f, hPx * 0.86f)
                val unit = diam * 0.16f
                val drag = rememberDraggableState { dx ->
                    scope.launch { pos.snapTo((pos.value - dx / unit).coerceIn(0f, (n - 1).toFloat())) }
                }
                Canvas(
                    Modifier.fillMaxSize()
                        .draggable(drag, Orientation.Horizontal, onDragStopped = { v ->
                            val target = (pos.value - v / unit * 0.3f).roundToInt().coerceIn(0, n - 1)
                            scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) }
                        })
                        .pointerInput(n) {
                            detectTapGestures(
                                onTap = { o ->
                                    val dx = o.x - size.width / 2f
                                    if (abs(dx) < diam * 0.5f) onOpen(albums[ci])
                                    else scope.launch { pos.animateTo((ci + if (dx > 0) 1 else -1).coerceIn(0, n - 1).toFloat()) }
                                },
                                onLongPress = { onLong(albums[ci]) },
                            )
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f - diam * 0.02f
                    val r = diam / 2f
                    val p = pos.value
                    // ラックの土台
                    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2824), Color(0xFF0B0B0A))), Offset(0f, cy + r * 0.96f), androidx.compose.ui.geometry.Size(size.width, size.height))
                    drawLine(Color(0xFF8B8068), Offset(0f, cy + r * 0.96f), Offset(size.width, cy + r * 0.96f), 2f)
                    val lo = max(0, (p - 14f).toInt()); val hi = min(n - 1, (p + 14f).toInt() + 1)
                    // 奥 (端) から手前 (中央) の順に描く
                    val order = (lo..hi).sortedByDescending { abs(it - p) }
                    for (i in order) {
                        val dd = i - p
                        val a = abs(dd)
                        val s = if (dd < 0) -1f else 1f
                        val t = min(a, 1f)
                        val e = t * t * (3f - 2f * t)
                        val sx = 1f - 0.87f * e
                        val x = cx + s * (diam * 0.56f * e + max(a - 1f, 0f) * diam * 0.075f)
                        val bmp = arts[i]
                        translate(x, cy) {
                            scale(sx, 1f, pivot = Offset.Zero) {
                                val path = Path().apply { addOval(Rect(Offset.Zero, r)) }
                                clipPath(path) {
                                    if (bmp != null) drawImage(bmp.asImageBitmap(), dstOffset = IntOffset(-r.roundToInt(), -r.roundToInt()), dstSize = IntSize((r * 2).roundToInt(), (r * 2).roundToInt()))
                                    else drawCircle(Brush.radialGradient(listOf(Color(0xFF8A8A8A), Color(0xFF3C3C3C)), Offset.Zero, r), r)
                                    // 虹色の反射
                                    drawCircle(
                                        Brush.sweepGradient(
                                            listOf(Color(0x00FFFFFF), Color(0x55FF8AD8), Color(0x5580E0FF), Color(0x55FFF28A), Color(0x00FFFFFF), Color(0x5580FFB0), Color(0x00FFFFFF)),
                                            Offset.Zero,
                                        ), r,
                                    )
                                    // 奥のディスクは暗く
                                    if (e > 0f) drawCircle(Color.Black.copy(alpha = 0.5f * e), r)
                                }
                                // 内周の透明部分と穴
                                drawCircle(Color.White.copy(alpha = 0.22f), r * 0.30f)
                                drawCircle(Color(0xFF111111), r * 0.11f)
                                drawCircle(Color(0xFFD0D0D0), r * 0.11f, style = Stroke(r * 0.02f))
                                drawCircle(Color.White.copy(alpha = 0.55f), r, style = Stroke(3f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CdButton("◀ DISC", Modifier.weight(1f)) { scope.launch { pos.animateTo(max(0, ci - 1).toFloat()) } }
                CdButton("PLAY", Modifier.weight(1.2f)) { if (n > 0) onPlay(albums[ci]) }
                CdButton("DISC ▶", Modifier.weight(1f)) { scope.launch { pos.animateTo(min(n - 1, ci + 1).toFloat()) } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CdButton("RANDOM", Modifier.weight(1f)) { if (n > 0) scope.launch { pos.animateTo((0 until n).random().toFloat(), spring(stiffness = Spring.StiffnessVeryLow)) } }
                CdButton("OPEN", Modifier.weight(1f)) { if (n > 0) onOpen(albums[ci]) }
            }
        }
    }
}

/** 黒地のLCD。ドット表示風の格子をかぶせる */
@Composable
private fun Lcd(modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F12), Color(0xFF040607))))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFF6B604A), Color(0xFFF1E7CA))), RoundedCornerShape(4.dp))
    ) {
        content()
        Canvas(Modifier.matchParentSize()) {
            val step = 2.6.dp.toPx()
            val c = Color.Black.copy(alpha = 0.78f)
            var x = 0f
            while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), step * 0.3f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), step * 0.3f); y += step }
        }
    }
}

@Composable
private fun LcdText(s: String, size: Int, maxLines: Int = 1, dim: Boolean = false) {
    Text(
        s, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        color = Color(0xFFDFF6FF).copy(alpha = if (dim) 0.7f else 1f),
        fontSize = size.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
        style = TextStyle(shadow = Shadow(Color(0xFF7FD3FF), blurRadius = 10f)),
    )
}

@Composable
private fun CdButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(44.dp).clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF3EACF), Color(0xFFC2B185))))
            .border(1.dp, Color(0xFF7C705A), RoundedCornerShape(4.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
