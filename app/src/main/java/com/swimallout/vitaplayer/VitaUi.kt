package com.swimallout.vitaplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animate
import kotlin.math.abs
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import android.graphics.BlurMaskFilter
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

private val VitaBrush = Brush.verticalGradient(
    0f to Color(0xFF6A2DD2),
    0.5f to Color(0xFFA83DE0),
    0.82f to Color(0xFFDC5BE0),
    1f to Color(0xFFF08AEA),
)
private val Lime = Color(0xFFC6F05A)

sealed interface Screen {
    data object Menu : Screen
    data object Artists : Screen
    data class Albums(val artist: String?, val title: String) : Screen
    data class Songs(val artist: String?, val albumId: Long?, val title: String) : Screen
    data object Player : Screen
    data object Equalizer : Screen
}

private val LocalRowDelay = compositionLocalOf { 300 }
private val LocalSeenRows = compositionLocalOf { mutableSetOf<Int>() }

@Composable
fun VitaApp(pc: PlayerController, resumeTick: Int) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Color.White)) {
        VitaRoot(pc, resumeTick)
    }
}

@Composable
private fun VitaRoot(pc: PlayerController, resumeTick: Int) {
    val ctx = LocalContext.current
    val audioPerm =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    fun hasPerm() = ContextCompat.checkSelfPermission(ctx, audioPerm) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPerm()) }
    val askPerms = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(audioPerm, Manifest.permission.POST_NOTIFICATIONS)
        else arrayOf(audioPerm)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasPerm()
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(askPerms) }
    LaunchedEffect(resumeTick) { granted = hasPerm() }

    var library by remember { mutableStateOf<Library?>(null) }
    LaunchedEffect(granted, resumeTick) {
        if (granted) {
            library = withContext(Dispatchers.IO) { Library(MusicRepository.load(ctx)) }
        }
    }

    val state by pc.state.collectAsState()
    val stack = remember { mutableStateListOf<Screen>(Screen.Menu) }
    var forward by remember { mutableStateOf(true) }
    var pushDelay by remember { mutableIntStateOf(420) }
    var popDelay by remember { mutableIntStateOf(0) }
    var exiting by remember { mutableStateOf(false) }
    var playerRect by remember { mutableStateOf<Rect?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val scope = rememberCoroutineScope()
    // 戻る途中は、消えていく画面をスタックに残したまま見せる (状態やスクロール位置を保つため)
    val topIdx = if (exiting) stack.lastIndex - 1 else stack.lastIndex
    val screen = stack[topIdx]
    fun push(s: Screen) {
        if (exiting) return
        forward = true
        pushDelay = if (stack.last() == Screen.Player) 650 else 420
        stack.add(s)
    }
    fun pop() {
        if (stack.size <= 1 || exiting) return
        forward = false
        val fromPlayer = stack.last() == Screen.Player
        popDelay = if (fromPlayer) 650 else 0
        exiting = true
        scope.launch {
            delay(if (fromPlayer) 700L else 500L)
            stack.removeAt(stack.lastIndex)
            exiting = false
        }
    }
    BackHandler(enabled = stack.size > 1 && !exiting) { pop() }

    val current = state.mediaId?.let { library?.byId?.get(it) }

    // カバーフローの状態。anchor は「slideVal=0 のとき正面にいる曲」の通し番号。
    // 曲が変わるとき slideVal を滑らかに動かし、終わったら anchor を付け替える (見た目は連続したまま)。
    var anchor by remember { mutableIntStateOf(0) }
    var anchorReady by remember { mutableStateOf(false) }
    var slideVal by remember { mutableFloatStateOf(0f) }
    var flipped by remember { mutableStateOf(false) }
    val entries = state.entries
    val frontV = anchor + slideVal.roundToInt()
    val frontSong = entries.firstOrNull { it.v == frontV }?.let { library?.byId?.get(it.id) } ?: current
    LaunchedEffect(state.mediaId, state.curV) {
        if (state.mediaId == null) return@LaunchedEffect
        if (!anchorReady) {
            anchor = state.curV
            slideVal = 0f
            anchorReady = true
            return@LaunchedEffect
        }
        if (anchor != state.curV) {
            val d = (state.curV - anchor).toFloat()
            if (screen == Screen.Player && abs(d) <= 2f) {
                animate(slideVal, d, animationSpec = tween(380, easing = FastOutSlowInEasing)) { v, _ -> slideVal = v }
            }
            anchor = state.curV
            slideVal = 0f
        }
    }
    LaunchedEffect(state.mediaId) { flipped = false }
    LaunchedEffect(screen) { if (screen != Screen.Player) flipped = false }
    val flipP by animateFloatAsState(if (flipped) 1f else 0f, tween(520, easing = FastOutSlowInEasing), label = "flip")
    val infoCache = remember { mutableStateMapOf<Long, List<Pair<String, String>>>() }
    LaunchedEffect(current?.id, flipped) {
        val f = current
        if (flipped && f != null && f.id !in infoCache) {
            infoCache[f.id] = withContext(Dispatchers.IO) { FileInfoLoader.load(ctx, f) }
        }
    }
    // 前後のジャケットを先に読み込んでおく (切り替え時の点滅防止)
    LaunchedEffect(entries) {
        for (e in entries) library?.byId?.get(e.id)?.let { ArtLoader.load(ctx, it, 480) }
    }
    val songsLabel = stringResource(R.string.songs)
    val albumsLabel = stringResource(R.string.albums)

    Box(Modifier.fillMaxSize().background(VitaBrush).onSizeChanged { rootSize = it }) {
        Decor()
        val lib = library
        // 下の画面は、奥へ約80°倒れたまま薄く残る。戻ると逆向きに回って起き上がる
        for (i in maxOf(0, topIdx - 1)..stack.lastIndex) {
            val scr = stack[i]
            key(i to scr) {
                ScreenLayer(
                    isTop = i >= topIdx,
                    leaving = exiting && i == stack.lastIndex,
                    ghostAlpha = if (screen == Screen.Player) 0f else 0.16f,
                    mountDelay = if (i == 0) -1 else pushDelay,
                    popDelay = popDelay,
                ) { progress ->
                    Box(Modifier.fillMaxSize().statusBarsPadding()) {
                        when {
                            !granted -> PermissionScreen(
                                onGrant = { launcher.launch(askPerms) },
                                onSettings = {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                                    )
                                },
                            )
                            lib == null -> CenterText(stringResource(R.string.scanning))
                            lib.songs.isEmpty() -> CenterText(stringResource(R.string.empty))
                            else -> when (scr) {
                                Screen.Menu -> MenuScreen(
                                    onArtists = { push(Screen.Artists) },
                                    onAlbums = { push(Screen.Albums(null, albumsLabel)) },
                                    onSongs = { push(Screen.Songs(null, null, songsLabel)) },
                                    onShuffleAll = {
                                        pc.playQueue(lib.allSongs, Random.nextInt(lib.allSongs.size), shuffle = true)
                                        push(Screen.Player)
                                    },
                                )
                                Screen.Artists -> ArtistsScreen(lib) { a -> push(Screen.Albums(a.name, a.name)) }
                                is Screen.Albums -> AlbumsScreen(
                                    lib, scr,
                                    onOpenAll = { push(Screen.Songs(scr.artist, null, scr.title)) },
                                    onOpen = { al -> push(Screen.Songs(scr.artist, al.albumId, al.name)) },
                                )
                                is Screen.Songs -> {
                                    val list = remember(lib, scr) { lib.songsOf(scr.artist, scr.albumId) }
                                    SongsScreen(scr.title, list, state.mediaId, numbered = false) { index ->
                                        pc.playQueue(list, index)
                                        push(Screen.Player)
                                    }
                                }
                                Screen.Player -> PlayerScreen(
                                    pc, state, current, frontSong, progress,
                                    onEqualizer = { push(Screen.Equalizer) },
                                    onArtSlot = { playerRect = it },
                                )
                                Screen.Equalizer -> EqualizerScreen()
                            }
                        }
                    }
                }
            }
        }

        // ジャケットは1つだけ。一覧では右下の小さな姿、再生画面では大きな姿に、途切れず移動する。
        // 再生画面では前後の曲のジャケットが左右に並び (カバーフロー)、最小化すると再生中の裏にまとまる。
        val density = LocalDensity.current
        val navB = WindowInsets.navigationBars.getBottom(density)
        if (current != null && granted && rootSize != IntSize.Zero) {
            val thumbW = with(density) { 72.dp.toPx() }
            val thumbH = thumbW * 1.3f
            val thumbX = rootSize.width - with(density) { 18.dp.toPx() } - thumbW
            val thumbY = rootSize.height - navB - with(density) { 10.dp.toPx() } - thumbH
            val toBig = screen == Screen.Player && playerRect != null
            val p by animateFloatAsState(
                targetValue = if (toBig) 1f else 0f,
                animationSpec = if (toBig) tween(650, 280, FastOutSlowInEasing) else tween(650, easing = FastOutSlowInEasing),
                label = "art",
            )
            val pr = playerRect ?: Rect(thumbX, thumbY, thumbX + thumbW, thumbY + thumbH)
            val portrait = rootSize.height > rootSize.width
            val spread = if (portrait) p else 0f
            val w = lerp(thumbW, pr.width, p)
            val cx = lerp(thumbX + thumbW / 2f, pr.center.x, p)
            val top = lerp(thumbY, pr.top, p)

            val lib2 = library
            val shown = entries.mapNotNull { e ->
                val sg = lib2?.byId?.get(e.id) ?: return@mapNotNull null
                val pos = (e.v - anchor) - slideVal
                if (abs(pos) < 3.2f) Triple(e, sg, pos) else null
            }
            for ((e, sg, pos) in shown) {
                key(e.v) {
                    val ap = abs(pos)
                    val sgn = if (pos < 0f) -1f else 1f
                    val near = ap.coerceAtMost(1f)
                    val sc = if (portrait) lerp(1f, 0.78f, near) else lerp(1f, 0.86f, near)
                    val sidePx = w * sc
                    val far = (ap - 1f).coerceAtLeast(0f)
                    val dx = if (portrait) sgn * (near * 0.55f + far * 0.2f) * w * spread else 0f
                    val dy = if (portrait) 0f else sgn * (near * 0.34f + far * 0.12f) * w * spread
                    // 正面 (pos=0) は画面と平行。左右に離れるほど奥へ傾く
                    val tilt = if (portrait) -pos.coerceIn(-1f, 1f) * 55f * spread else 0f
                    val fade = (3f - ap).coerceIn(0f, 1f)
                    val alpha = (1f - near) + near * spread * fade
                    val isCur = e.v == state.curV
                    ArtWithReflection(
                        sg,
                        side = with(density) { sidePx.toDp() },
                        px = 480,
                        tilt = tilt,
                        flip = if (isCur) flipP else 0f,
                        back = if (isCur) ({ FileInfoPanel(infoCache[sg.id]) }) else null,
                        modifier = Modifier
                            .zIndex(-ap)
                            .offset {
                                IntOffset(
                                    (cx + dx - sidePx / 2f).roundToInt(),
                                    (top + dy + (w - sidePx) / 2f).roundToInt(),
                                )
                            }
                            .graphicsLayer { this.alpha = alpha }
                            .then(
                                if (ap < 0.5f && screen != Screen.Player) Modifier.clickable { push(Screen.Player) }
                                else Modifier
                            ),
                    )
                }
            }

            // ジャケットの上でのスワイプ
            //  縦画面: 左右=曲送り / 下=最小化 / 上=裏返してファイル情報
            //  横画面: 上=次の曲 / 下=前の曲 / 右=ファイル情報 / 左=戻る
            if (screen == Screen.Player && !exiting && playerRect != null && p > 0.9f) {
                val stepPx by rememberUpdatedState(if (portrait) pr.width * 0.55f else pr.width * 0.5f)
                val slopThreshold = with(density) { 72.dp.toPx() }
                fun settle(to: Float, then: () -> Unit = {}) {
                    scope.launch {
                        animate(slideVal, to, animationSpec = tween(220, easing = FastOutSlowInEasing)) { v, _ -> slideVal = v }
                        then()
                    }
                }
                fun finish(axis: Int, tx: Float, ty: Float) {
                    val skipAxis = if (portrait) 1 else 2
                    if (axis == skipAxis) {
                        val v = slideVal
                        val dir = if (v > 0.3f && state.hasNext) 1 else if (v < -0.3f && state.hasPrevious) -1 else 0
                        if (dir != 0) {
                            settle(dir.toFloat()) {
                                if (dir > 0) pc.nextItem() else pc.previousItem()
                                scope.launch {
                                    delay(1500)
                                    if (state.curV == anchor && slideVal != 0f) settle(0f)
                                }
                            }
                        } else {
                            settle(0f)
                        }
                    } else if (axis != 0) {
                        if (portrait) {
                            if (ty > slopThreshold) {
                                if (flipped) flipped = false else pop()
                            } else if (ty < -slopThreshold) {
                                flipped = true
                            }
                        } else {
                            if (tx > slopThreshold) {
                                flipped = true
                            } else if (tx < -slopThreshold) {
                                if (flipped) flipped = false else pop()
                            }
                        }
                    }
                }
                Box(
                    Modifier
                        .offset { IntOffset(if (portrait) 0 else pr.left.roundToInt(), pr.top.roundToInt()) }
                        .size(
                            width = with(density) { (if (portrait) rootSize.width.toFloat() else pr.width).toDp() },
                            height = with(density) { pr.height.toDp() },
                        )
                        .pointerInput(Unit) { detectTapGestures { flipped = !flipped } }
                        .pointerInput(portrait) {
                            var tx = 0f
                            var ty = 0f
                            var axis = 0
                            val slop = viewConfiguration.touchSlop
                            detectDragGestures(
                                onDragStart = {
                                    tx = 0f
                                    ty = 0f
                                    axis = 0
                                },
                                onDragEnd = { finish(axis, tx, ty) },
                                onDragCancel = { finish(axis, tx, ty) },
                            ) { change, drag ->
                                tx += drag.x
                                ty += drag.y
                                if (axis == 0 && (abs(tx) > slop || abs(ty) > slop)) axis = if (abs(tx) > abs(ty)) 1 else 2
                                if (portrait && axis == 1) slideVal = (-tx / stepPx).coerceIn(-1.2f, 1.2f)
                                if (!portrait && axis == 2) slideVal = (-ty / stepPx).coerceIn(-1.2f, 1.2f)
                                if (axis != 0) change.consume()
                            }
                        }
                )
            }
        }
        if (stack.size > 1 && !(exiting && stack.size == 2)) {
            BackButton(
                onClick = { pop() },
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding(),
            )
        }
    }
}

private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

/**
 * 画面1枚ぶんの層。
 * 一番上 (isTop) は正面向きで不透明。その下に積まれた画面は、左端を軸に約80°奥へ倒れ、うっすら残る。
 * 戻るときは、倒れていた画面が逆向きに回って起き上がり、上の画面は消えていく。
 */
@Composable
private fun ScreenLayer(
    isTop: Boolean,
    leaving: Boolean,
    ghostAlpha: Float,
    mountDelay: Int,
    popDelay: Int,
    content: @Composable (State<Float>) -> Unit,
) {
    val density = LocalDensity.current.density
    val enter = remember { Animatable(if (mountDelay < 0) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (enter.value < 1f) {
            delay(mountDelay.toLong())
            enter.animateTo(1f, tween(260))
        }
    }
    val fadeOutNow = leaving
    val rot by animateFloatAsState(
        targetValue = if (isTop) 0f else 80f,
        animationSpec = tween(480, delayMillis = if (isTop) popDelay else 0, easing = FastOutSlowInEasing),
        label = "rot",
    )
    val layerAlpha by animateFloatAsState(
        targetValue = when {
            fadeOutNow -> 0f
            isTop -> 1f
            else -> ghostAlpha
        },
        animationSpec = tween(
            durationMillis = if (fadeOutNow) 380 else 480,
            delayMillis = if (isTop && !fadeOutNow) popDelay else 0,
        ),
        label = "alpha",
    )
    val progress = animateFloatAsState(
        targetValue = if (isTop && !leaving) 1f else 0f,
        animationSpec = if (isTop && !leaving) tween(650, 280, FastOutSlowInEasing) else tween(650, easing = FastOutSlowInEasing),
        label = "progress",
    )
    val seen = remember { mutableSetOf<Int>() }
    CompositionLocalProvider(
        LocalRowDelay provides maxOf(mountDelay, 0),
        LocalSeenRows provides seen,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    rotationY = rot
                    cameraDistance = 24f * density
                    alpha = layerAlpha * enter.value
                }
                .then(if (!isTop || leaving) Modifier.blockTouches() else Modifier)
        ) { content(progress) }
    }
}

// ---------------------------------------------------------------- ガラス質感 (水滴風)

/**
 * 水滴風のガラスボタン。外枠は付けず、面のグラデーションだけで立体感を出す。
 * 深い紫の本体 → 上半分に柔らかい光の膜 → 下端に光の溜まり。
 */
private fun Modifier.glass(corner: Dp, pressed: Boolean = false): Modifier = drawBehind {
    val r = corner.toPx()
    val w = size.width
    val h = size.height
    val cr = CornerRadius(r, r)
    // 本体
    drawRoundRect(
        Brush.verticalGradient(
            0f to Color(0xFFA24FD8),
            0.5f to Color(0xFF7E2AC0),
            1f to Color(0xFFC06BE8),
        ),
        cornerRadius = cr,
    )
    // 下端の光の溜まり (内側に向かってぼやける)
    drawRoundRect(
        Brush.verticalGradient(
            0.55f to Color(0x00FFFFFF),
            1f to Color(0x59FFFFFF),
        ),
        cornerRadius = cr,
    )
    // 上半分の光の膜: 上は明るく、中央で消える。端まで届かせず面になじませる
    val top = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f, top = 0f, right = w, bottom = h * 0.52f,
                topLeftCornerRadius = cr, topRightCornerRadius = cr,
                bottomLeftCornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
                bottomRightCornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
            )
        )
    }
    drawPath(
        top,
        Brush.verticalGradient(
            0f to Color(0x66FFFFFF),
            1f to Color(0x0DFFFFFF),
            endY = h * 0.52f,
        ),
    )
    if (pressed) drawRoundRect(Color(0x40FFFFFF), cornerRadius = cr)
}

/** 円形版 (戻るボタン用)。 */
private fun Modifier.glassCircle(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    drawCircle(
        Brush.verticalGradient(
            0f to Color(0xFFD27CF2),
            0.55f to Color(0xFFA33FD6),
            1f to Color(0xFFD283F0),
        )
    )
    drawCircle(
        Brush.verticalGradient(0.6f to Color(0x00FFFFFF), 1f to Color(0x4DFFFFFF)),
    )
    drawOval(
        Brush.verticalGradient(
            listOf(Color(0x80FFFFFF), Color(0x0DFFFFFF)),
            startY = 0f,
            endY = h * 0.5f,
        ),
        topLeft = Offset(w * 0.16f, h * 0.04f),
        size = Size(w * 0.68f, h * 0.46f),
    )
}

// ---------------------------------------------------------------- 共通パーツ

@Composable
private fun Decor() {
    Canvas(Modifier.fillMaxSize()) {
        // 背景に薄く入る、8分音符が2つ連なった形 (♫)
        fun beamedNotes(cx: Float, cy: Float, u: Float, alpha: Float) {
            val col = Color.Black.copy(alpha = alpha)
            val gap = u * 2.0f           // 2つの音符の間隔
            val stemH = u * 3.6f
            val headW = u * 1.25f
            val headH = u * 0.95f
            val stemW = u * 0.20f
            for (i in 0..1) {
                val hx = cx + i * gap
                withTransform({ rotate(-22f, Offset(hx, cy)) }) {
                    drawOval(col, Offset(hx - headW / 2f, cy - headH / 2f), Size(headW, headH))
                }
                drawRect(col, Offset(hx + headW * 0.42f, cy - stemH), Size(stemW, stemH))
            }
            // 2本の符幹をつなぐ太い旗(ビーム)
            drawPath(
                Path().apply {
                    moveTo(cx + headW * 0.42f, cy - stemH)
                    lineTo(cx + gap + headW * 0.42f + stemW, cy - stemH - u * 0.55f)
                    lineTo(cx + gap + headW * 0.42f + stemW, cy - stemH + u * 0.35f)
                    lineTo(cx + headW * 0.42f, cy - stemH + u * 0.95f)
                    close()
                },
                col,
            )
        }
        val big = size.minDimension * 0.17f
        beamedNotes(size.width * 0.86f, size.height * 0.62f, big, 0.20f)
        beamedNotes(size.width * 0.56f, size.height * 0.20f, big * 0.42f, 0.17f)
        // 右下に流れる光の筋
        for (i in 0 until 3) {
            val x0 = size.width * (0.66f + i * 0.08f)
            drawPath(
                Path().apply {
                    moveTo(x0, size.height)
                    lineTo(x0 + size.width * 0.04f, size.height)
                    lineTo(x0 + size.width * 0.20f, size.height * 0.80f)
                    lineTo(x0 + size.width * 0.16f, size.height * 0.80f)
                    close()
                },
                Color.White.copy(alpha = 0.05f),
            )
        }
    }
}

@Composable
private fun CenterText(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.perm_needed), color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onGrant) { Text(stringResource(R.string.grant)) }
        TextButton(onClick = onSettings) { Text(stringResource(R.string.open_settings), color = Color.White) }
    }
}

@Composable
private fun Header(title: String) {
    Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
        Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun rememberArt(song: Song?, px: Int): Bitmap? {
    val ctx = LocalContext.current
    var bmp by remember(song?.albumId, px) { mutableStateOf(song?.let { ArtLoader.peek(it, px) }) }
    LaunchedEffect(song?.albumId, px) {
        if (bmp == null && song != null) bmp = ArtLoader.load(ctx, song, px)
    }
    return bmp
}

/** 押した瞬間に点灯し、指を離しても最低 hold ミリ秒は点灯を保つ (一瞬のタップでも必ず見える)。 */
@Composable
private fun rememberHold(src: MutableInteractionSource, hold: Long = 170L): State<Boolean> {
    val lit = remember { mutableStateOf(false) }
    LaunchedEffect(src) {
        coroutineScope {
            var off: Job? = null
            src.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        off?.cancel()
                        lit.value = true
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        off?.cancel()
                        off = launch {
                            delay(hold)
                            lit.value = false
                        }
                    }
                }
            }
        }
    }
    return lit
}

@Composable
fun Art(song: Song?, px: Int, modifier: Modifier = Modifier) {
    val b = rememberArt(song, px)
    if (b != null) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

/** ジャケットの裏面: ファイルの情報。 */
@Composable
private fun FileInfoPanel(info: List<Pair<String, String>>?) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xF22A1066), Color(0xF25A22A8))))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (info == null) {
            Text(stringResource(R.string.scanning), color = Color.White, fontSize = 14.sp, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                for ((label, value) in info) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, maxLines = 1)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            value, color = Color.White, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.End,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** ぼかした角丸矩形 (光のにじみ・影用)。 */
private fun DrawScope.blurRect(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float, blur: Float) {
    if (blur <= 0.5f) return
    drawIntoCanvas { c ->
        val p = android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        c.nativeCanvas.drawRoundRect(x, y, x + w, y + h, r, r, p)
    }
}

/**
 * すりガラス調のボタン。ぼかした半透明の本体、縁に回り込む光、
 * 上面のなだらかな反射、下側のにじむ屈折光からなる。押すと全体が明るく光る。
 */
@Composable
private fun Modifier.dropButton(corner: Dp, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val lit by rememberHold(src)
    val a by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 40 else 320), label = "drop")
    return this
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
        .drawWithContent {
            val dp = 1.dp.toPx()
            val w = size.width
            val h = size.height
            val r = minOf(corner.toPx(), minOf(w, h) / 2f)
            val cr = CornerRadius(r, r)
            val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w, h, cr)) }
            // 柔らかく落ちる影
            blurRect(Color(0x552A0A55), 2f * dp, 7f * dp, w - 4f * dp, h - 2f * dp, r, 12f * dp)
            // ガラスの本体
            drawPath(
                shape,
                Brush.verticalGradient(
                    0f to Color(0x4DFFFFFF),
                    0.5f to Color(0x24E8CFFF),
                    1f to Color(0x3DFFFFFF),
                ),
            )
            clipPath(shape) {
                // 内側のにじんだ光 (ぼかし)
                blurRect(Color(0x66FFFFFF), w * 0.12f, h * 0.06f, w * 0.76f, h * 0.30f, r * 0.8f, 9f * dp)
                blurRect(Color(0x55FFB8F0), w * 0.08f, h * 0.70f, w * 0.84f, h * 0.45f, r, 11f * dp)
                blurRect(Color(0x338FD8FF), -w * 0.1f, h * 0.55f, w * 0.35f, h * 0.7f, r, 14f * dp)
                if (a > 0.01f) drawRect(Color.White.copy(alpha = 0.30f * a))
            }
            drawContent()
            clipPath(shape) {
                // 上面のなだらかな反射 (細い帯)
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.55f + 0.2f * a), Color.White.copy(alpha = 0.04f)),
                        startY = h * 0.04f,
                        endY = h * 0.48f,
                    ),
                    topLeft = Offset(w * 0.05f, h * 0.05f),
                    size = Size(w * 0.90f, h * 0.43f),
                    cornerRadius = CornerRadius(r * 0.85f, r * 0.85f),
                )
                if (a > 0.01f) {
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.55f * a), Color.Transparent),
                            center = Offset(w / 2f, h * 0.5f),
                            radius = maxOf(w, h) * 0.65f,
                        )
                    )
                }
            }
            // 縁に回り込む光: 左上と右下が明るく、他は薄い
            drawPath(
                shape,
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.95f),
                    0.35f to Color.White.copy(alpha = 0.18f),
                    0.65f to Color.White.copy(alpha = 0.18f),
                    1f to Color.White.copy(alpha = 0.75f),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
                style = Stroke(width = 1.3f * dp),
            )
        }
}

/** 押している間、白いハイライトが全面に入る (離すとふわっと消える)。 */
@Composable
private fun Modifier.vitaPress(
    shape: Shape,
    strength: Float = 0.5f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val src = remember { MutableInteractionSource() }
    val lit by rememberHold(src)
    val a by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 30 else 300), label = "press")
    return this
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
        .drawWithContent {
            drawContent()
            if (a > 0.01f) {
                val o = shape.createOutline(size, layoutDirection, this)
                if (o is Outline.Rounded) {
                    drawPath(
                        Path().apply { addRoundRect(o.roundRect) },
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = strength * a), Color.White.copy(alpha = strength * 0.5f * a))
                        ),
                    )
                }
            }
        }
}

/** 傾けたジャケット + 下にぼんやり消えていく反射 (本家の再生画面と同じ見た目)。 */
@Composable
private fun ArtWithReflection(
    song: Song?,
    side: Dp,
    px: Int = 640,
    tilt: Float = 12f,
    reflection: Float = 0.3f,
    modifier: Modifier = Modifier,
    flip: Float = 0f,
    back: (@Composable () -> Unit)? = null,
) {
    val bmp = rememberArt(song, px)
    Column(
        modifier.graphicsLayer {
            rotationY = tilt
            cameraDistance = 14f * density
        }
    ) {
        if (flip <= 0.001f || back == null) {
            Art(song, px, Modifier.size(side))
        } else {
            // クルっと回って裏面 (ファイル情報) を見せる
            Box(
                Modifier
                    .size(side)
                    .graphicsLayer {
                        rotationX = flip * 180f
                        cameraDistance = 16f * density
                    }
            ) {
                if (flip < 0.5f) {
                    Art(song, px, Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationX = 180f }) { back() }
                }
            }
        }
        Canvas(
            Modifier
                .size(width = side, height = side * reflection)
                .clipToBounds()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    alpha = (1f - flip * 2f).coerceIn(0f, 1f)
                }
        ) {
            val s = size.width
            if (bmp != null) {
                withTransform({ scale(1f, -1f, Offset(s / 2f, s / 2f)) }) {
                    drawImage(bmp.asImageBitmap(), dstSize = IntSize(s.toInt(), s.toInt()))
                }
            } else {
                drawRect(Color(0x22FFFFFF))
            }
            drawRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent)),
                blendMode = BlendMode.DstIn,
            )
        }
    }
}

@Composable
private fun VitaRow(
    title: String,
    subtitle: String?,
    highlighted: Boolean = false,
    index: Int = 99,
    leadingSize: Dp = 56.dp,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by rememberHold(interaction)
    val pressAlpha by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 30 else 320), label = "rowPress")
    // 画面が開くとき、行が上から順に少しずつ現れる (スクロールで再表示されたときは出さない)
    val baseDelay = LocalRowDelay.current
    val seen = LocalSeenRows.current
    val firstTime = remember { index < 12 && seen.add(index) }
    val appear = remember { Animatable(if (firstTime) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            delay(baseDelay + index * 45L)
            appear.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
    }
    Column(
        Modifier.graphicsLayer {
            alpha = appear.value
            translationY = (1f - appear.value) * 16.dp.toPx()
        }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .drawBehind {
                    val a = maxOf(pressAlpha, if (highlighted) 1f else 0f)
                    if (a > 0.01f) {
                        drawRect(
                            Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x26FFFFFF), Color(0x4DFFFFFF))),
                            alpha = a,
                        )
                    }
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(leadingSize), contentAlignment = Alignment.Center) { leading() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = Color(0x26FFFFFF))
    }
}

@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = (-26).dp, y = 20.dp)
            .size(92.dp)
            .dropButton(46.dp, true, onClick),
    ) {
        Canvas(Modifier.align(Alignment.Center).offset(x = 13.dp, y = (-9).dp).size(34.dp)) {
            val w = size.width
            val h = size.height
            val curve = Path().apply {
                moveTo(w * 0.88f, h * 0.80f)
                cubicTo(w * 0.88f, h * 0.45f, w * 0.65f, h * 0.38f, w * 0.30f, h * 0.38f)
            }
            drawPath(curve, Color.White, style = Stroke(width = w * 0.13f, cap = StrokeCap.Round))
            val head = Path().apply {
                moveTo(w * 0.06f, h * 0.38f)
                lineTo(w * 0.42f, h * 0.10f)
                lineTo(w * 0.42f, h * 0.66f)
                close()
            }
            drawPath(head, Color.White)
        }
    }
}

// ---------------------------------------------------------------- 一覧画面

@Composable
private fun MenuScreen(onArtists: () -> Unit, onAlbums: () -> Unit, onSongs: () -> Unit, onShuffleAll: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.music))
        VitaRow(stringResource(R.string.artists), null, index = 0, onClick = onArtists) { MenuIcon(Icons.Filled.Person) }
        VitaRow(stringResource(R.string.albums), null, index = 1, onClick = onAlbums) { MenuIcon(Icons.Filled.Album) }
        VitaRow(stringResource(R.string.songs), null, index = 2, onClick = onSongs) { MenuIcon(Icons.Filled.MusicNote) }
        VitaRow(stringResource(R.string.shuffle_all), null, index = 3, onClick = onShuffleAll) { MenuIcon(Icons.Filled.Shuffle) }
    }
}

@Composable
private fun MenuIcon(icon: ImageVector) {
    Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
}

@Composable
private fun ArtistsScreen(lib: Library, onOpen: (ArtistItem) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.artists))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
            itemsIndexed(lib.artists, key = { _, it -> it.name }) { i, a ->
                VitaRow(
                    index = i,
                    title = a.name,
                    subtitle = stringResource(R.string.count_album_song, a.albumCount, a.songCount),
                    onClick = { onOpen(a) },
                ) { Art(a.rep, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun AlbumsScreen(lib: Library, screen: Screen.Albums, onOpenAll: () -> Unit, onOpen: (AlbumItem) -> Unit) {
    val albums = remember(lib, screen) {
        if (screen.artist == null) lib.albums else lib.albumsOf(screen.artist)
    }
    Column(Modifier.fillMaxSize()) {
        Header(screen.title)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
            if (screen.artist != null) {
                item(key = "all") {
                    VitaRow(
                        index = 0,
                        title = stringResource(R.string.all),
                        subtitle = null,
                        onClick = onOpenAll,
                    ) { LeafPlaceholder() }
                }
            }
            itemsIndexed(albums, key = { _, it -> it.albumId }) { i, al ->
                VitaRow(
                    index = i + 1,
                    title = al.name,
                    subtitle = al.artist + "  " + stringResource(R.string.count_song, al.songCount),
                    onClick = { onOpen(al) },
                ) { Art(al.rep, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun SongsScreen(title: String, songs: List<Song>, playingId: Long?, numbered: Boolean, onPlay: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(title)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, s ->
                VitaRow(
                    index = index,
                    title = s.title,
                    subtitle = s.artist + (if (numbered) "" else " / " + s.album),
                    highlighted = s.id == playingId,
                    onClick = { onPlay(index) },
                ) {
                    if (numbered) NumberBadge(if (s.trackNo > 0) s.trackNo else index + 1)
                    else Art(s, 160, Modifier.size(56.dp))
                }
            }
        }
    }
}

/** 曲一覧の丸い番号 (本家と同じ、ぼんやり光る円)。 */
@Composable
private fun NumberBadge(n: Int) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x26FFFFFF)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(n.toString(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

/** ジャケットが無いときの、白い半透明の音符シルエット。 */
@Composable
private fun LeafPlaceholder() {
    Canvas(Modifier.size(44.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.0f)
            lineTo(w * 0.52f, h * 0.0f)
            cubicTo(w * 0.52f, h * 0.30f, w * 0.80f, h * 0.38f, w * 0.94f, h * 0.46f)
            lineTo(w * 0.94f, h * 0.60f)
            cubicTo(w * 0.80f, h * 0.55f, w * 0.52f, h * 0.50f, w * 0.52f, h * 0.76f)
            cubicTo(w * 0.52f, h * 0.98f, w * 0.30f, h * 1.0f, w * 0.14f, h * 0.90f)
            cubicTo(w * 0.0f, h * 0.80f, w * 0.06f, h * 0.55f, w * 0.28f, h * 0.55f)
            close()
        }
        drawPath(path, Color(0x66FFFFFF))
    }
}

// ---------------------------------------------------------------- 再生画面

private enum class Transport { Prev, Play, Pause, Next }

@Composable
private fun TransportIcon(kind: Transport) {
    Canvas(Modifier.size(width = 40.dp, height = 28.dp)) {
        val w = size.width
        val h = size.height
        fun tri(base: Float, tip: Float) {
            drawPath(
                Path().apply {
                    moveTo(base, 0f)
                    lineTo(tip, h / 2f)
                    lineTo(base, h)
                    close()
                },
                Color.White,
            )
        }
        when (kind) {
            Transport.Prev -> {
                drawRect(Color.White, Offset(0f, 0f), Size(w * 0.1f, h))
                tri(w * 0.55f, w * 0.1f)
                tri(w, w * 0.55f)
            }
            Transport.Next -> {
                tri(0f, w * 0.45f)
                tri(w * 0.45f, w * 0.9f)
                drawRect(Color.White, Offset(w * 0.9f, 0f), Size(w * 0.1f, h))
            }
            Transport.Play -> tri(w * 0.25f, w * 0.78f)
            Transport.Pause -> {
                drawRect(Color.White, Offset(w * 0.27f, 0f), Size(w * 0.16f, h))
                drawRect(Color.White, Offset(w * 0.57f, 0f), Size(w * 0.16f, h))
            }
        }
    }
}

@Composable
private fun GlossButton(
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .height(54.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f } // 押せないときは暗くする
            .dropButton(18.dp, enabled, onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun ExtraButton(icon: ImageVector, labelRes: Int, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) Lime else Color.White
    Column(
        Modifier.vitaPress(RoundedCornerShape(10.dp), 0.4f, onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(30.dp))
        Text(stringResource(labelRes), color = tint, fontSize = 12.sp)
    }
}

/** 本家風のシークバー: 細いトラック + 光る黄緑の玉。 */
@Composable
private fun VitaSeekBar(
    fraction: Float,
    onChange: (Float) -> Unit,
    onFinish: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val f = (o.x / size.width).coerceIn(0f, 1f)
                    change(f)
                    finish(f)
                }
            }
            .pointerInput(Unit) {
                var last = 0f
                detectDragGestures(
                    onDragStart = { o ->
                        last = (o.x / size.width).coerceIn(0f, 1f)
                        change(last)
                    },
                    onDragEnd = { finish(last) },
                    onDragCancel = { finish(last) },
                ) { c, _ ->
                    c.consume()
                    last = (c.position.x / size.width).coerceIn(0f, 1f)
                    change(last)
                }
            }
    ) {
        val r = 7.dp.toPx()
        val trackH = 2.5.dp.toPx()
        val cy = size.height / 2f
        val top = cy - trackH / 2f
        val x = r + fraction.coerceIn(0f, 1f) * (size.width - 2f * r)
        val pill = CornerRadius(trackH / 2f)

        // 未再生トラック (暗い半透明)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0x66401078), Color(0x44FFFFFF)), startY = top, endY = top + trackH),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackH),
            cornerRadius = pill,
        )
        // 再生済みトラック (明るい黄緑)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFFF6FFD0), Color(0xFFB4DE46)), startY = top, endY = top + trackH),
            topLeft = Offset(0f, top),
            size = Size(x, trackH),
            cornerRadius = pill,
        )
        // つまみ (光る玉)
        // つまみのまわりの淡い光
        drawCircle(Color(0x55D8FF70), radius = r * 1.7f, center = Offset(x, cy))
        drawCircle(Color(0x44000000), radius = r + 0.5.dp.toPx(), center = Offset(x, cy + 1.dp.toPx()))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFF4FFB4), Color(0xFFB6E23C), Color(0xFF6E9E1C)),
                center = Offset(x - r * 0.3f, cy - r * 0.35f),
                radius = r * 1.4f,
            ),
            radius = r,
            center = Offset(x, cy),
        )
        drawCircle(Color.White.copy(alpha = 0.75f), radius = r, center = Offset(x, cy), style = Stroke(1.dp.toPx()))
        drawOval(
            Color.White.copy(alpha = 0.6f),
            topLeft = Offset(x - r * 0.55f, cy - r * 0.82f),
            size = Size(r * 1.1f, r * 0.7f),
        )
    }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayerScreen(
    pc: PlayerController,
    state: PlayerController.State,
    song: Song?,
    infoSong: Song?,
    progress: State<Float>,
    onEqualizer: () -> Unit,
    onArtSlot: (Rect) -> Unit,
) {
    var pos by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            if (!dragging) pos = pc.position()
            delay(250)
        }
    }

    if (song == null) {
        CenterText(stringResource(R.string.no_song))
        return
    }

    val face = infoSong ?: song
    val duration = maxOf(state.durationMs, song.durationMs).coerceAtLeast(1L)
    val shown = if (dragging) dragValue.toLong() else pos

    val info: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Text(face.artist, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                face.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500, velocity = 40.dp),
            )
            Text(face.album, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    val seek: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (face.trackNo > 0) face.trackNo.toString() else "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text("${fmt(shown)} / ${fmt(duration)}", color = Color.White, fontSize = 15.sp)
            }
            VitaSeekBar(
                fraction = shown.toFloat() / duration.toFloat(),
                onChange = { f ->
                    dragging = true
                    dragValue = f * duration
                },
                onFinish = { f ->
                    val target = (f * duration).toLong()
                    pc.seekTo(target)
                    pos = target
                    dragging = false
                },
            )
        }
    }

    val controls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlossButton(Modifier.weight(1f), enabled = state.hasPrevious, onClick = { pc.previous() }) { TransportIcon(Transport.Prev) }
            GlossButton(Modifier.weight(1f), onClick = { pc.togglePlay() }) {
                TransportIcon(if (state.isPlaying) Transport.Pause else Transport.Play)
            }
            GlossButton(Modifier.weight(1f), enabled = state.hasNext, onClick = { pc.next() }) { TransportIcon(Transport.Next) }
        }
    }

    val extras: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ExtraButton(Icons.Filled.GraphicEq, R.string.equalizer, false) { onEqualizer() }
            ExtraButton(Icons.Filled.Shuffle, R.string.shuffle, state.shuffle) { pc.toggleShuffle() }
            ExtraButton(
                if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                R.string.repeat,
                state.repeat != Player.REPEAT_MODE_OFF,
            ) { pc.cycleRepeat() }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val topPad = 12.dp
        val artSize = if (landscape) {
            // ジャケットの下端が戻るボタン (左下) に重ならないよう、下に 76dp の余白を残す
            maxOf(120.dp, minOf(maxHeight - topPad - 76.dp, maxWidth * 0.40f))
        } else {
            minOf(maxWidth * 0.58f, maxHeight * 0.30f)
        }
        // ジャケット本体は画面の外側 (VitaRoot) が描く。ここでは置き場所だけ確保して位置を伝える
        val slot = Modifier
            .size(artSize, artSize * (if (landscape) 1.3f else 1.2f))
            .onGloballyPositioned { onArtSlot(it.boundsInRoot()) }
        val fadeMod = Modifier.graphicsLayer {
            alpha = ((progress.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
        }

        if (landscape) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 28.dp, end = 28.dp, top = topPad),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Spacer(slot)
                Column(
                    Modifier.weight(1f).fillMaxHeight().then(fadeMod),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    info()
                    seek()
                    controls()
                    extras()
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 30.dp, bottom = 110.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(slot)
                Column(fadeMod, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    info()
                    seek()
                    controls()
                    extras()
                }
            }
        }
    }
}

/** 本家のイコライザー: プリセットの一覧 (選択中にチェック)。 */
@Composable
private fun EqualizerScreen() {
    val ctx = LocalContext.current
    remember { EqState.load(ctx) }
    var selected by remember { mutableIntStateOf(EqState.preset) }
    var showCustom by remember { mutableStateOf(false) }
    val names = listOf(
        R.string.eq_off, R.string.eq_heavy, R.string.eq_pops, R.string.eq_jazz, R.string.eq_unique, R.string.eq_custom,
    )
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.equalizer))
        names.forEachIndexed { i, res ->
            VitaRow(
                index = i,
                leadingSize = 28.dp,
                title = stringResource(res),
                subtitle = null,
                highlighted = i == selected,
                onClick = {
                    if (i == EqState.PRESET_CUSTOM) {
                        showCustom = true
                    } else {
                        EqState.applyPreset(ctx, i)
                        selected = i
                    }
                },
            ) {
                if (i == selected) Text("✓", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showCustom) {
        EqualizerDialog(onDismiss = {
            showCustom = false
            selected = EqState.preset
        })
    }
}

@Composable
private fun EqualizerDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    remember { EqState.load(ctx) }
    val levels = remember { mutableStateListOf<Float>().apply { addAll(EqState.gains.toList()) } }
    AlertDialog(
        onDismissRequest = {
            EqState.save(ctx)
            onDismiss()
        },
        confirmButton = {
            TextButton(onClick = {
                EqState.save(ctx)
                onDismiss()
            }) { Text(stringResource(R.string.close)) }
        },
        dismissButton = {
            TextButton(onClick = {
                EqState.reset(ctx)
                for (k in levels.indices) levels[k] = 0f
            }) { Text(stringResource(R.string.reset)) }
        },
        title = { Text(stringResource(R.string.equalizer)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                EqState.freqs.forEachIndexed { b, f ->
                    val label = if (f >= 1000) String.format(Locale.US, "%.1f kHz", f / 1000f) else "${f.toInt()} Hz"
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 13.sp)
                        Spacer(Modifier.weight(1f))
                        Text(String.format(Locale.US, "%+.0f dB", levels[b]), fontSize = 13.sp)
                    }
                    Slider(
                        value = levels[b],
                        onValueChange = {
                            levels[b] = it
                            EqState.set(b, it)
                        },
                        onValueChangeFinished = { EqState.save(ctx) },
                        valueRange = -EqState.MAX_DB..EqState.MAX_DB,
                    )
                }
            }
        },
    )
}
