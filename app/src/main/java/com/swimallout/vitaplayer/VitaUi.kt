package com.swimallout.vitaplayer

import androidx.lifecycle.repeatOnLifecycle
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.animation.core.animate
import kotlin.math.abs
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.animateColorAsState
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.IconButton
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.ui.graphics.ShaderBrush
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
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

private val Lime = Color(0xFFC6F05A)

sealed interface Screen {
    data object Menu : Screen
    data object Artists : Screen
    data object Search : Screen
    data object Formats : Screen
    data object History : Screen
    data class SongList(val ids: List<Long>, val title: String) : Screen
    data class Albums(val artist: String?, val title: String, val byTrack: Boolean = false) : Screen
    data class Songs(val artist: String?, val albumId: Long?, val title: String, val byTrack: Boolean = false) : Screen
    data object Player : Screen
    data object Equalizer : Screen
    data object Settings : Screen
    data class SettingsSection(val id: String, val title: String) : Screen
    data object Playlists : Screen
    data object Queue : Screen
    data object Exclude : Screen
    data class TagEdit(val ids: List<Long>, val title: String) : Screen
    data class PlaylistSongs(val id: Long, val title: String) : Screen
}

private val LocalRowDelay = compositionLocalOf { 300 }
private val LocalSeenRows = compositionLocalOf { mutableSetOf<Int>() }

/** いまの音の出力先を、再生画面の下の真ん中に小さく表示する。DAC Directのときは押すと詳細が出る。 */
@Composable
private fun OutputLabel(modifier: Modifier) {
    val octx = LocalContext.current
    var route by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<String?>(null) }   // null: 閉じている
    DisposableEffect(octx) {
        val am = octx.getSystemService(android.media.AudioManager::class.java)
        fun upd() {
            val t = am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).map { it.type }
            route = when {
                t.any { it == android.media.AudioDeviceInfo.TYPE_USB_DEVICE || it == android.media.AudioDeviceInfo.TYPE_USB_HEADSET } -> "USB (Android標準の出力)"
                t.any { it == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET } -> "Bluetooth"
                t.any { it == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET } -> "有線イヤホン"
                else -> "本体スピーカー"
            }
        }
        upd()
        val cb = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(a: Array<out android.media.AudioDeviceInfo>) { upd() }
            override fun onAudioDevicesRemoved(r: Array<out android.media.AudioDeviceInfo>) { upd() }
        }
        am.registerAudioDeviceCallback(cb, null)
        onDispose { am.unregisterAudioDeviceCallback(cb) }
    }
    val direct = UsbDac.activeDesc.isNotEmpty()
    val text = when {
        direct -> "USB DAC Direct  ${UsbDac.activeDesc}"
        UiSettings.bitPerfect && BitPerfect.status.contains("出力中") ->
            "USB Bit-perfect  " + BitPerfect.status.substringAfter("(", "").substringBefore(")")
        UiSettings.usbDirect && UsbDac.status.isNotEmpty() -> "$route\nDAC Directできていません: ${UsbDac.status}"
        else -> route
    }
    if (text.isNotBlank()) {
        Text(
            text, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 3,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 8.dp)
                .then(if (direct || UsbDac.connected) Modifier.clickable { detail = if (direct) UsbDac.diag(UsbDac.activeHandle) else "" } else Modifier),
        )
    }
    detail?.let { d ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("出力") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (direct) {
                        Text("USB DAC Direct  ${UsbDac.activeDesc}", fontSize = 15.sp)
                        if (d.isNotBlank()) Text(d, fontSize = 12.sp, color = Color.Gray)
                    } else {
                        Text(if (text.isNotBlank()) text else route, fontSize = 15.sp)
                    }
                    if (UsbDac.connected) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("USB DAC Direct", fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = UiSettings.usbDirect,
                                onCheckedChange = { UsbDac.setDirect(octx, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Color.White, checkedBorderColor = Color.Transparent),
                            )
                        }
                        if (UiSettings.usbDirect) Text("オンにすると音量は自動でミュートになります。バーで上げてください。", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detail = null }) { Text("閉じる") } },
        )
    }
}

/** DAC Directのときの音量の表示。リキッドグラス風。触ると、バーが少し太くなる。つまみを動かして調整できる。 */
@Composable
private fun VolumeBar(modifier: Modifier = Modifier) {
    val p = UiSettings.appVolume
    var widthPx by remember { mutableIntStateOf(1) }
    var pressed by remember { mutableStateOf(false) }
    val thick by animateDpAsState(if (pressed) 16.dp else 7.dp, tween(160), label = "volThick")
    val grow by animateFloatAsState(if (pressed) 1.05f else 1f, tween(160), label = "volGrow")
    fun setFrom(x: Float) { UiSettings.appVolume = (x / widthPx).coerceIn(0f, 1f) }
    val bd = LocalBackdrop.current
    val capsule = RoundedCornerShape(50)
    val glassMod = if (bd != null) {
        Modifier.drawBackdrop(
            backdrop = bd,
            shape = { capsule },
            effects = {
                vibrancy()
                blur((1f + 7f * UiSettings.opacity).dp.toPx())
                lens((6f + 16f * UiSettings.refraction).dp.toPx(), (10f + 40f * UiSettings.refraction).dp.toPx())
            },
            highlight = if (UiSettings.border) ({ Highlight.Default }) else null,
            layerBlock = { scaleX = grow; scaleY = grow },
            onDrawSurface = {
                drawRect(UiSettings.tintColor.copy(alpha = 0.05f + 0.40f * UiSettings.opacity))
                drawRect(
                    Brush.verticalGradient(
                        listOf(UiSettings.glowColor.copy(alpha = (0.26f * UiSettings.reflection).coerceAtMost(1f)), Color.Transparent),
                        startY = 0f, endY = size.height * 0.6f,
                    ),
                )
            },
        )
    } else Modifier.glass(30.dp, pressed)
    Row(
        modifier.then(glassMod).padding(horizontal = 16.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            if (p <= 0.001f) Icons.Filled.VolumeOff else if (p < 0.6f) Icons.Filled.VolumeDown else Icons.Filled.VolumeUp,
            null, tint = Color.White, modifier = Modifier.size(22.dp),
        )
        Box(
            Modifier
                .width(190.dp).height(30.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        setFrom(down.position.x)
                        drag(down.id) { c -> setFrom(c.position.x); c.consume() }
                        pressed = false
                        UiSettings.save()
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(thick).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.28f)))
            Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).height(thick).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.95f)))
        }
        Text(UiSettings.volumeLabel(), color = Color.White, fontSize = 13.sp, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

/** 再生画面以外で、DAC Directの音量を変えたとき (音量ボタンなど) だけ、下に少しの間出す。 */
@Composable
private fun VolumeHud(onPlayer: Boolean, modifier: Modifier) {
    var show by remember { mutableStateOf(false) }
    var last by remember { mutableFloatStateOf(UiSettings.appVolume) }
    val v = UiSettings.appVolume
    LaunchedEffect(v) {
        if (kotlin.math.abs(v - last) > 1e-4f) {
            last = v
            if (UiSettings.usbDirect) { show = true; delay(1600); show = false }
        }
    }
    if (UiSettings.usbDirect && UsbDac.connected && show && !onPlayer) {
        VolumeBar(modifier.navigationBarsPadding().padding(bottom = 92.dp))
    }
}

@Composable
fun VitaApp(pc: PlayerController, resumeTick: Int) {
    val fctx = LocalContext.current
    remember(fctx) { AppFont.load(fctx); UsbDac.watchAttach(fctx); true }
    MaterialTheme(colorScheme = darkColorScheme(primary = Color.White)) {
        val fam = AppFont.family
        androidx.compose.material3.ProvideTextStyle(if (fam != null) androidx.compose.ui.text.TextStyle(fontFamily = fam) else androidx.compose.ui.text.TextStyle.Default) {
            LaunchHost { VitaRoot(pc, resumeTick) }
        }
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

    val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
    SideEffect { Theme.systemDark = sysDark }
    var rawSongs by remember { mutableStateOf<List<Song>?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    ExcludeStore.load(ctx)
    val exVer = ExcludeStore.version
    val library: Library? = remember(rawSongs, exVer) {
        rawSongs?.filter { !ExcludeStore.isExcluded(it) }?.let { Library(it) }
    }
    LaunchedEffect(granted, resumeTick, reloadTick) {
        if (granted) {
            val loaded = withContext(Dispatchers.IO) { SortTags.applyCached(ctx, MusicRepository.load(ctx)) }
            rawSongs = loaded
            // 読みのタグを裏で読み込み、新しく読めたら並べ直す
            val changed = withContext(Dispatchers.IO) { SortTags.fillMissing(ctx, loaded) }
            if (changed) rawSongs = withContext(Dispatchers.IO) { SortTags.applyCached(ctx, loaded) }
        }
    }

    UiSettings.load(ctx)
    PlaylistStore.load(ctx)
    val state by pc.state.collectAsState()
    var dialogContent by remember { mutableStateOf<(@Composable (() -> Unit) -> Unit)?>(null) }
    var lastTouch by remember { mutableStateOf(Offset.Zero) }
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
    // 戻るボタン長押し: 途中の画面の履歴を捨ててメニューまで一気に戻る
    fun goHome() {
        if (stack.size <= 1 || exiting) return
        while (stack.size > 2) stack.removeAt(stack.size - 2)
        pop()
    }
    BackHandler(enabled = stack.size > 1 && !exiting) { pop() }

    val current = state.mediaId?.let { library?.byId?.get(it) }

    // カバーフローの状態。anchor は「slideVal=0 のとき正面にいる曲」の通し番号。
    // 曲が変わるとき slideVal を滑らかに動かし、終わったら anchor を付け替える (見た目は連続したまま)。
    var anchor by remember { mutableIntStateOf(0) }
    var anchorReady by remember { mutableStateOf(false) }
    var slideVal by remember { mutableFloatStateOf(0f) }
    var flipped by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    val entries = state.entries
    val frontV = anchor + slideVal.roundToInt()
    val frontSong = entries.firstOrNull { it.v == frontV }?.let { library?.byId?.get(it.id) } ?: current
    // 指で動かしている間は true。離したあとは glideTarget (通し番号) へなめらかに寄せる。
    // 切り替えが重なっても、そのつど「今の位置」から目標へ動き直すので、瞬間移動しない。
    var dragging by remember { mutableStateOf(false) }
    var glideTarget by remember { mutableIntStateOf(0) }
    val dragA0 = remember { floatArrayOf(0f) }
    LaunchedEffect(state.mediaId, state.curV) {
        if (state.mediaId == null) return@LaunchedEffect
        if (!anchorReady) {
            anchor = state.curV
            slideVal = 0f
            glideTarget = state.curV
            anchorReady = true
            return@LaunchedEffect
        }
        glideTarget = state.curV
    }
    LaunchedEffect(glideTarget, dragging, anchorReady) {
        if (!anchorReady || dragging) return@LaunchedEffect
        val t = glideTarget
        val from = anchor + slideVal
        val dist = abs(t - from)
        if (screen == Screen.Player && dist > 0.001f) {
            animate(
                from, t.toFloat(),
                animationSpec = tween(minOf(1300, (260 + dist * 55).toInt()), easing = FastOutSlowInEasing),
            ) { v, _ -> slideVal = v - anchor }
        }
        anchor = t
        slideVal = 0f
    }
    LaunchedEffect(state.mediaId) { flipped = false; lyricsOpen = false }
    LaunchedEffect(screen) { if (screen != Screen.Player) { flipped = false; lyricsOpen = false } }
    // 歌詞を開いた/裏返した曲を覚えておく。曲が替わったら、新しいジャケットが途中の状態にならないよう、アニメーションなしで元に戻す
    var openedV by remember { mutableIntStateOf(Int.MIN_VALUE) }
    var flippedV by remember { mutableIntStateOf(Int.MIN_VALUE) }
    var openedSong by remember { mutableStateOf<Song?>(null) }
    // 曲が替わるとページ本体は外すが、そのままだと貼ってある中身も消える。外す前に、今のページを画像にして取っておき、閉じるあいだはそれを貼る
    val lyricsLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    var frozenPage by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(lyricsOpen) { if (lyricsOpen) { openedV = state.curV; openedSong = current; frozenPage = null } }
    // 裏返し中に歌詞を押したら、先に正面へ戻してから (戻りきる少し手前で) 開く
    var pendingLyrics by remember { mutableStateOf(false) }
    LaunchedEffect(pendingLyrics) {
        if (pendingLyrics) { delay(420); lyricsOpen = true; pendingLyrics = false }
    }
    LaunchedEffect(flipped) { if (flipped) flippedV = state.curV }
    val lyricsSame = openedV == state.curV
    LaunchedEffect(lyricsSame) {
        if (!lyricsSame && openedSong != null && lyricsLayer.size.width > 0) {
            frozenPage = try { lyricsLayer.toImageBitmap() } catch (_: Throwable) { null }
        }
    }
    val flipSame = flippedV == state.curV
    val lyricsP by animateFloatAsState(
        if (lyricsOpen && lyricsSame && screen == Screen.Player && !exiting) 1f else 0f,
        // 再生画面から出るときは、開閉のアニメーションを待たずに、すぐ閉じた状態に戻す (最小化のアニメーションと混ざらないように)
        if (screen == Screen.Player && !exiting) tween(850, easing = FastOutSlowInEasing) else androidx.compose.animation.core.snap(),
        label = "lyrics",
    )
    BackHandler(enabled = lyricsOpen && !exiting) { lyricsOpen = false }
    val sleepAtNow by pc.sleepAt.collectAsState()
    val flipP by animateFloatAsState(if (flipped && flipSame) 1f else 0f, if (flipSame) tween(520, easing = FastOutSlowInEasing) else androidx.compose.animation.core.snap(), label = "flip")
    val infoCache = remember { mutableStateMapOf<Long, List<Pair<String, String>>>() }
    LaunchedEffect(current?.id, flipped) {
        val f = current
        if (flipped && f != null && f.id !in infoCache) {
            infoCache[f.id] = withContext(Dispatchers.IO) { FileInfoLoader.load(ctx, f) }
        }
    }
    // 前後のジャケットを先に読み込んでおく (切り替え時の点滅防止)
    LaunchedEffect(library) {
        library?.let { ArtLoader.warmUp(ctx, it.allSongs, 480) }
    }
    LaunchedEffect(entries) {
        // 近い順に、3枚ずつ並行して先読み
        val near = entries.sortedBy { abs(it.v - state.curV) }.filter { abs(it.v - state.curV) <= 40 }
        for (chunk in near.chunked(3)) {
            coroutineScope {
                chunk.map { e -> async { library?.byId?.get(e.id)?.let { ArtLoader.load(ctx, it, 480) } } }.awaitAll()
            }
        }
    }
    val rootScope = rememberCoroutineScope()
    var saving by remember { mutableStateOf<String?>(null) }
    var pendingSave by remember { mutableStateOf<Pair<List<Song>, Map<String, String>>?>(null) }
    fun runSave(songs: List<Song>, ch: Map<String, String>) {
        rootScope.launch {
            saving = "0 / ${songs.size}"
            val res = withContext(Dispatchers.IO) { TagWriter.apply(ctx, songs, ch) { n -> saving = "$n / ${songs.size}" } }
            saving = null
            val msg = if (res.failed.isEmpty()) "${res.ok}曲のタグを保存しました"
            else {
                // 長いと途中で切れるので、詳細はクリップボードに入れる (貼り付けて送れる)
                try {
                    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("tag error", res.failed.joinToString("\n")))
                } catch (_: Throwable) {}
                "${res.ok}曲保存、${res.failed.size}曲失敗。エラー詳細をコピーしました (貼り付けて送れます)"
            }
            android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
            reloadTick++
        }
    }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        val p = pendingSave
        pendingSave = null
        if (r.resultCode == android.app.Activity.RESULT_OK && p != null) runSave(p.first, p.second)
        else android.widget.Toast.makeText(ctx, "保存をキャンセルしました", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun startSave(songs: List<Song>, ch: Map<String, String>) {
        if (Build.VERSION.SDK_INT >= 30) {
            pendingSave = songs to ch
            val pi = android.provider.MediaStore.createWriteRequest(ctx.contentResolver, songs.map { it.uri })
            writeLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build())
        } else runSave(songs, ch)
    }
    fun showPicker(title: String, options: List<String>, onPick: (String) -> Unit) {
        dialogContent = { d -> PickDialog(title, options, d, onPick) }
    }
    fun showMenu(opts: List<Pair<String, () -> Unit>>) {
        val at = lastTouch
        dialogContent = { dismiss -> VitaMenu(opts, at, dismiss) }
    }
    fun playNextToast(songs: List<Song>) {
        pc.playNext(songs)
        android.widget.Toast.makeText(ctx, "次に再生します", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun addToPlaylist(songs: List<Song>) {
        if (songs.isEmpty()) return
        val ids = songs.map { it.id }
        val opts = buildList<Pair<String, () -> Unit>> {
            add("新しいプレイリスト" to {
                dialogContent = { d ->
                    NameDialog("新しいプレイリスト", "", d) {
                        PlaylistStore.create(ctx, it, ids)
                        android.widget.Toast.makeText(ctx, "プレイリストに追加しました", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            })
            for (pl in PlaylistStore.lists) {
                add(pl.name to {
                    PlaylistStore.addAll(ctx, pl.id, ids)
                    android.widget.Toast.makeText(ctx, "「${pl.name}」に追加しました", android.widget.Toast.LENGTH_SHORT).show()
                })
            }
        }
        showMenu(opts)
    }
    fun excludeSongs(list: List<Song>) {
        ExcludeStore.setSongs(list.map { it.id }, true)
        android.widget.Toast.makeText(ctx, "ライブラリから外しました (設定で戻せます)", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun showAdd(song: Song) = showMenu(
        listOf<Pair<String, () -> Unit>>(
            "プレイリストに追加" to { addToPlaylist(listOf(song)) },
            "タグを編集" to { push(Screen.TagEdit(listOf(song.id), song.title)) },
        )
    )
    /**
     * 曲のアーティストを選ぶ。アルバムアーティストと曲のアーティストが違うときだけ、どちらにするか聞く。
     * 結果は (名前, 曲ごとのアーティストで探すか) で返す。
     */
    fun pickArtist(song: Song, onPicked: (String, Boolean) -> Unit) {
        val aa = song.albumArtist
        if (aa.isBlank() || aa == song.artist) {
            onPicked(song.group, false)
        } else {
            showMenu(
                listOf<Pair<String, () -> Unit>>(
                    "アルバムアーティスト: $aa" to { onPicked(aa, false) },
                    "楽曲のアーティスト: ${song.artist}" to { onPicked(song.artist, true) },
                )
            )
        }
    }
    fun openArtist(song: Song) = pickArtist(song) { name, byTrack -> push(Screen.Albums(name, name, byTrack)) }
    fun sleepMenu() {
        showMenu(listOf("オフ" to { pc.setSleepTimer(0) }) + listOf(15, 30, 60, 90).map { m -> "${m}分" to { pc.setSleepTimer(m) } })
    }
    fun openLyricsEditor(sg: Song) {
        rootScope.launch {
            val raw = Lyrics.rawFor(ctx, sg)
            dialogContent = { d ->
                LyricsEditor(
                    sg, pc, raw,
                    onSave = { t, emb ->
                        Lyrics.saveManual(ctx, sg, t)
                        if (emb && t.isNotBlank()) startSave(listOf(sg), mapOf("lyrics" to t))
                        d()
                    },
                    onClose = d,
                )
            }
        }
    }
    fun playerMenu() {
        val sg = current ?: return
        val at = pc.sleepAt.value
        val sl = if (at > 0L) " (" + java.text.SimpleDateFormat("HH:mm", Locale.JAPAN).format(java.util.Date(at)) + " に停止)" else ""
        showMenu(
            listOf<Pair<String, () -> Unit>>(
                "プレイリストに追加" to { addToPlaylist(listOf(sg)) },
                "タグを編集" to { push(Screen.TagEdit(listOf(sg.id), sg.title)) },
                "歌詞を編集" to { openLyricsEditor(sg) },
                "スリープタイマー$sl" to { sleepMenu() },
            )
        )
    }
    fun showSong(song: Song) = showMenu(
        listOf<Pair<String, () -> Unit>>(
            "次に再生" to { playNextToast(listOf(song)) },
            "プレイリストに追加" to { addToPlaylist(listOf(song)) },
            "アーティストを表示" to { openArtist(song) },
            "アルバムを表示" to { push(Screen.Songs(null, song.albumId, song.album)) },
            "タグを編集" to { push(Screen.TagEdit(listOf(song.id), song.title)) },
            "ライブラリから外す" to { excludeSongs(listOf(song)) },
        )
    )
    /** アーティスト・アルバム・プレイリストなど、まとまりを長押ししたときのメニュー。 */
    fun groupMenu(songs: List<Song>, extra: List<Pair<String, () -> Unit>> = emptyList()) {
        if (songs.isEmpty()) return
        showMenu(
            listOf<Pair<String, () -> Unit>>(
                "再生" to {
                    pc.playQueue(songs, 0, false)
                    push(Screen.Player)
                },
                "シャッフル再生" to {
                    pc.playQueue(songs, kotlin.random.Random.nextInt(songs.size), true)
                    push(Screen.Player)
                },
                "次に再生" to { playNextToast(songs) },
                "プレイリストに追加" to { addToPlaylist(songs) },
            ) + extra
        )
    }
    val rootView = LocalView.current
    SideEffect { rootView.keepScreenOn = UiSettings.keepOn && screen == Screen.Player }
    val songsLabel = stringResource(R.string.songs)
    val albumsLabel = stringResource(R.string.albums)

    val bgBackdrop = rememberLayerBackdrop()
    val fullBackdrop = rememberLayerBackdrop()
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        ev.changes.firstOrNull { it.pressed && !it.previousPressed }?.let { lastTouch = it.position }
                    }
                }
            }
    ) {
      // ガラスのボタンが透かして見る「背景」。ボタン自身は含めない。
      Box(Modifier.fillMaxSize().layerBackdrop(fullBackdrop)) {
        Box(Modifier.fillMaxSize().layerBackdrop(bgBackdrop).background(Theme.brush())) {
          if (Theme.aquaOn) AquaBackground()
          BackgroundImage()
          // 再生画面だけ: ジャケットの色がゆっくり動く背景 (Apple Music 風)
          ArtBackground(current, visible = screen == Screen.Player && !exiting && !(UiSettings.bgImageOn && UiSettings.bgImgPlayer))
        }
        CompositionLocalProvider(LocalBackdrop provides bgBackdrop) {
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
                                    onSearch = { push(Screen.Search) },
                                    onFormats = { push(Screen.Formats) },
                                    onHistory = { push(Screen.History) },
                                    onArtists = { push(Screen.Artists) },
                                    onAlbums = { push(Screen.Albums(null, albumsLabel)) },
                                    onSongs = { push(Screen.Songs(null, null, songsLabel)) },
                                    onPlaylists = { push(Screen.Playlists) },
                                    onShuffleAll = {
                                        pc.playQueue(lib.allSongs, Random.nextInt(lib.allSongs.size), shuffle = true)
                                        push(Screen.Player)
                                    },
                                )
                                Screen.Artists -> ArtistsScreen(
                                    lib,
                                    onLong = { a -> val ss = lib.songsOf(a.name, null); groupMenu(ss, listOf("曲を一覧表示" to { push(Screen.Songs(a.name, null, a.name)) }, "アーティスト画像を登録" to { dialogContent = { d -> ArtistPhotoDialog(a.name, d) } }, "タグを一括編集" to { push(Screen.TagEdit(ss.map { it.id }, "${ss.size}曲")) }, "ライブラリから外す" to { excludeSongs(ss) })) },
                                ) { a -> push(Screen.Albums(a.name, a.name)) }
                                is Screen.Albums -> AlbumsScreen(
                                    lib, scr,
                                    onLong = { al -> val ss = lib.songsOf(null, al.albumId); groupMenu(ss, listOf("タグを一括編集" to { push(Screen.TagEdit(ss.map { it.id }, "${ss.size}曲")) }, "ライブラリから外す" to { excludeSongs(ss) })) },
                                    onPlay = { al -> pc.playQueue(lib.songsOf(null, al.albumId), 0); push(Screen.Player) },
                                    onOpen = { al -> push(Screen.Songs(scr.artist, al.albumId, al.name)) },
                                )
                                Screen.Formats -> FormatsScreen(lib) { name, list -> push(Screen.SongList(list.map { it.id }, "$name (${list.size})")) }
                                Screen.History -> HistoryScreen(
                                    lib, state.mediaId,
                                    onPlay = { l, i -> pc.playQueue(l, i); push(Screen.Player) },
                                    onSongLong = { sg -> showSong(sg) },
                                    onArtist = { name -> push(Screen.Albums(name, name)) },
                                )
                                Screen.Search -> SearchScreen(
                                    lib, state.mediaId,
                                    onPlay = { l, i -> pc.playQueue(l, i); push(Screen.Player) },
                                    onSongLong = { sg -> showSong(sg) },
                                    onAllSongs = { l, t -> push(Screen.SongList(l.map { it.id }, t)) },
                                    onAlbum = { al -> push(Screen.Songs(null, al.albumId, al.name)) },
                                    onAlbumLong = { al -> val ss = lib.songsOf(null, al.albumId); groupMenu(ss, listOf("アルバムを表示" to { push(Screen.Songs(null, al.albumId, al.name)) })) },
                                    onArtist = { a -> push(Screen.Albums(a.name, a.name)) },
                                    onArtistLong = { a -> val ss = lib.songsOf(a.name, null); groupMenu(ss, listOf("曲を一覧表示" to { push(Screen.Songs(a.name, null, a.name)) }, "アーティスト画像を登録" to { dialogContent = { d -> ArtistPhotoDialog(a.name, d) } })) },
                                )
                                is Screen.SongList -> {
                                    val list = remember(lib, scr) { scr.ids.mapNotNull { lib.byId[it] } }
                                    SongsScreen(scr.title, list, state.mediaId, numbered = false, onLong = { idx -> showSong(list[idx]) }) { index ->
                                        pc.playQueue(list, index)
                                        push(Screen.Player)
                                    }
                                }
                                is Screen.Songs -> {
                                    val list = remember(lib, scr) { lib.songsOf(scr.artist, scr.albumId, scr.byTrack) }
                                    SongsScreen(scr.title, list, state.mediaId, numbered = false, sorted = scr.albumId == null, onLong = { idx -> showSong(list[idx]) }) { index ->
                                        pc.playQueue(list, index)
                                        push(Screen.Player)
                                    }
                                }
                                Screen.Player -> PlayerScreen(
                                    pc, state, current, frontSong, progress,
                                    onEqualizer = { push(Screen.Equalizer) },
                                    onArtSlot = { playerRect = it },
                                    onArtist = { sg -> openArtist(sg) },
                                    onAlbum = { sg -> push(Screen.Songs(null, sg.albumId, sg.album)) },
                                    onArtistLong = { sg ->
                                        pickArtist(sg) { name, byTrack ->
                                            val ss = lib.songsOf(name, null, byTrack)
                                            groupMenu(ss, listOf("曲を一覧表示" to { push(Screen.Songs(name, null, name, byTrack)) }, "アルバムを表示" to { push(Screen.Albums(name, name, byTrack)) }))
                                        }
                                    },
                                    onAlbumLong = { sg ->
                                        val ss = lib.songsOf(null, sg.albumId)
                                        groupMenu(ss, listOf("アルバムを表示" to { push(Screen.Songs(null, sg.albumId, sg.album)) }, "タグを一括編集" to { push(Screen.TagEdit(ss.map { it.id }, "${ss.size}曲")) }))
                                    },
                                    lyricsOpen = lyricsOpen,
                                    // 歌詞を開いたまま曲送りしたら、先にその場で閉じてから曲を替える
                                    onSkip = { act -> if (lyricsOpen) { lyricsOpen = false; scope.launch { delay(520); act() } } else act() },
                                    onLyrics = { if (lyricsOpen) lyricsOpen = false else if (flipped) { flipped = false; pendingLyrics = true } else lyricsOpen = true },
                                )
                                Screen.Equalizer -> EqualizerScreen()
                                Screen.Queue -> QueueScreen(pc, state, lib)
                                Screen.Settings -> SettingsScreen(pc, null, { id, t -> push(Screen.SettingsSection(id, t)) }, onExclude = { push(Screen.Exclude) })
                                is Screen.SettingsSection -> SettingsScreen(pc, scr.id, { _, _ -> }, onExclude = { push(Screen.Exclude) })
                                Screen.Exclude -> ExcludeScreen(rawSongs ?: emptyList()) { list ->
                                    push(Screen.TagEdit(list.map { it.id }, "${list.size}曲"))
                                }
                                is Screen.TagEdit -> {
                                    val all = rawSongs ?: emptyList()
                                    val idSet = scr.ids.toSet()
                                    val sel = remember(all, scr) { all.filter { it.id in idSet } }
                                    TagEditScreen(sel, all, ::showPicker) { ch -> startSave(sel, ch) }
                                }
                                Screen.Playlists -> PlaylistsScreen(
                                    lib,
                                    onOpen = { pl -> push(Screen.PlaylistSongs(pl.id, pl.name)) },
                                    onNew = {
                                        dialogContent = { dismiss ->
                                            NameDialog("新しいプレイリスト", "", dismiss) { PlaylistStore.create(ctx, it) }
                                        }
                                    },
                                    onLong = { pl ->
                                        groupMenu(
                                            pl.songIds.mapNotNull { lib.byId[it] },
                                            listOf(
                                                "名前を変更" to {
                                                    dialogContent = { d2 ->
                                                        NameDialog("名前を変更", pl.name, d2) { PlaylistStore.rename(ctx, pl.id, it) }
                                                    }
                                                },
                                                "削除" to { PlaylistStore.delete(ctx, pl.id) },
                                            ),
                                        )
                                    },
                                )
                                is Screen.PlaylistSongs -> {
                                    val pl = PlaylistStore.lists.firstOrNull { it.id == scr.id }
                                    val pairs = remember(pl, lib) {
                                        pl?.songIds?.mapIndexedNotNull { i, id -> lib.byId[id]?.let { i to it } } ?: emptyList()
                                    }
                                    SongsScreen(
                                        scr.title, pairs.map { it.second }, state.mediaId, numbered = false,
                                        onLong = { idx ->
                                            val (orig, sg) = pairs[idx]
                                            showMenu(
                                                listOf(
                                                    "次に再生" to { playNextToast(listOf(sg)) },
                                                    "プレイリストから外す" to { PlaylistStore.removeSong(ctx, scr.id, orig) },
                                                )
                                            )
                                        },
                                    ) { index ->
                                        pc.playQueue(pairs.map { it.second }, index)
                                        push(Screen.Player)
                                    }
                                }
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
        val lightIcons = Theme.lightBg && screen != Screen.Player
        SideEffect {
            (ctx as? android.app.Activity)?.window?.let { w ->
                val c = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                c.isAppearanceLightStatusBars = lightIcons
                c.isAppearanceLightNavigationBars = lightIcons
            }
        }
        if (current != null && granted && rootSize != IntSize.Zero) {
            val thumbW = with(density) { 72.dp.toPx() }
            val thumbH = thumbW * 1.3f
            val thumbX = rootSize.width - with(density) { 30.dp.toPx() } - thumbW + with(density) { UiSettings.thumbDx.dp.toPx() }
            val thumbY = rootSize.height - navB - with(density) { 10.dp.toPx() } - thumbH + with(density) { UiSettings.thumbDy.dp.toPx() }
            val toBig = screen == Screen.Player && playerRect != null
            val p by animateFloatAsState(
                targetValue = if (toBig) 1f else 0f,
                animationSpec = if (toBig) tween(650, 280, FastOutSlowInEasing) else tween(650, easing = FastOutSlowInEasing),
                label = "art",
            )
            val pr = playerRect ?: Rect(thumbX, thumbY, thumbX + thumbW, thumbY + thumbH)
            val portrait = rootSize.height > rootSize.width
            val spread = if (portrait) p else 0f
            val w = lerp(thumbW, pr.width * UiSettings.frontSize, p)
            val cx = lerp(thumbX + thumbW / 2f, pr.center.x, p)
            val top = lerp(thumbY, pr.top - (UiSettings.frontSize - 1f) * pr.width * 0.4f, p)

            // 再生中は、最小化したジャケットの色が周りに漏れてゆっくり揺れる。最小化へ向かう間もジャケットに付いてくる
            val playOn by animateFloatAsState(
                if (UiSettings.glowLeak && state.isPlaying) 1f else 0f, tween(900), label = "playOn",
            )
            // 停止中は、最小化したジャケットそのものも暗くする (再生画面へ広がるにつれて元の明るさに戻る)
            val stopped by animateFloatAsState(if (state.isPlaying) 0f else 1f, tween(900), label = "stopped")
            val pauseDim = stopped * 0.6f * (1f - p)
            // 停止中は、火を消したランタンのように暗くなる (完全には消えない)
            val glowOn = if (UiSettings.glowLeak) UiSettings.glowOff + (1f - UiSettings.glowOff) * playOn else 0f
            val glowAmt = glowOn * (1f - p)
            val neonAmt = if (UiSettings.neon) playOn * (1f - p) * UiSettings.neonStrength else 0f
            // 色を先に計算しておくため、オンのあいだは常に組み込む (描くのは光が出ているときだけ)
            // 水面は最小化したジャケットの足元に固定。ジャケットが水面に近づくほど、水面の光と映り込みが出てくる
            // ジャケットは水面から少し浮いている。水面との間に隙間があるので、映り込みは鏡写しで離れて見える
            val hoverPx = thumbW * 0.16f
            val waterY = thumbY + thumbW + hoverPx
            val gapPx = (waterY - (top + w)).coerceAtLeast(0f)
            val waterNear = (1f - (gapPx - hoverPx).coerceAtLeast(0f) / (thumbW * 3f)).coerceIn(0f, 1f)
            // 最小化したジャケットを横にスワイプ: 回転して裏から次/前の曲が出てくる
            val spinAnim = remember { androidx.compose.animation.core.Animatable(0f) }
            var spinPending by remember { mutableIntStateOf(0) }
            var spinOrigin by remember { mutableIntStateOf(Int.MIN_VALUE) }
            LaunchedEffect(state.curV) {
                if (spinPending != 0) { spinAnim.snapTo(0f); spinPending = 0 }
            }
            LaunchedEffect(spinPending) {
                if (spinPending != 0) { delay(1500); if (spinPending != 0) { spinAnim.snapTo(0f); spinPending = 0 } }
            }
            // 曲が切り替わった後は、回転の名残が新しいジャケットに掛からないようにする
            // イヤホンのボタンや曲の終わりなど、外から曲が替わったときも回転で切り替える。
            // 古いジャケットが裏面 (180°) から始まり、回って新しいジャケットが出てくる
            val seenV = remember { intArrayOf(state.curV) }
            val lastSong = remember { arrayOfNulls<Song>(1) }
            var extProg by remember { mutableFloatStateOf(1f) }
            var extToken by remember { mutableIntStateOf(0) }
            var extS0 by remember { mutableFloatStateOf(0f) }
            var extOld by remember { mutableStateOf<Song?>(null) }
            if (seenV[0] != state.curV) {
                val dv = state.curV - seenV[0]
                if (screen != Screen.Player && spinPending == 0 && lastSong[0] != null && abs(dv) <= 3) {
                    extS0 = if (dv > 0) 180f else -180f
                    extOld = lastSong[0]
                    extProg = 0f
                    extToken++
                }
                seenV[0] = state.curV
            }
            lastSong[0] = current
            LaunchedEffect(extToken) {
                if (extToken > 0) {
                    animate(0f, 1f, animationSpec = tween(520, easing = FastOutSlowInEasing)) { pv, _ -> extProg = pv }
                }
            }
            val extActive = extProg < 1f
            val gestureSpin = if (state.curV == spinOrigin) spinAnim.value else 0f
            val spinNow = if (extActive) extS0 * (1f - extProg) else gestureSpin
            val spinDir = if (gestureSpin < 0f) 1 else if (gestureSpin > 0f) -1 else 0
            val spinSongObj = if (extActive) extOld else if (spinDir == 0) null else {
                val vv = state.curV + spinDir
                entries.firstOrNull { it.v == vv }?.let { library?.byId?.get(it.id) }
            }
            val glowColors = rememberGlowColors(current)
            val glowArt = rememberArt(current, 480)
            val simOn = UiSettings.waterSim && UiSettings.glowFloor && android.os.Build.VERSION.SDK_INT >= 33
            if (UiSettings.glowLeak) {
                CoverGlow(
                    glowColors, glowArt, simOn, cx, top + w / 2f, w, glowAmt * UiSettings.glowLeakStrength,
                    floorX = thumbX + thumbW / 2f, floorY = waterY, floorSize = thumbW,
                    floorAmount = glowOn * UiSettings.floorStrength * waterNear * waterNear * (1f - flipP).coerceIn(0f, 1f) * (1f - lyricsP).coerceIn(0f, 1f),
                )
            }

            val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val openPlayer by rememberUpdatedState({ push(Screen.Player) })
            val toggleNow by rememberUpdatedState({
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                pc.togglePlay()
            })
            val lib2 = library
            val shown = entries.mapNotNull { e ->
                val sg = lib2?.byId?.get(e.id) ?: return@mapNotNull null
                // 最小化中は、曲が変わった瞬間に今の曲を正面にする (切り替えの途中で古いジャケットが見えないように)
                val flat = screen != Screen.Player && p <= 0.001f
                val pos = if (flat) (e.v - state.curV).toFloat() else (e.v - anchor) - slideVal
                if (abs(pos) < 2.5f) Triple(e, sg, pos) else null
            }
            for ((e, sg, pos) in shown) {
                key(e.v) {
                    val ap = abs(pos)
                    val sgn = if (pos < 0f) -1f else 1f
                    val near = ap.coerceAtMost(1f)
                    val sc = if (portrait) lerp(1f, 0.78f, near) else lerp(1f, 0.86f, near)
                    val sidePx = w * sc
                    val far = (ap - 1f).coerceAtLeast(0f)
                    // 入れ替わりで前後が逆転する付近 (中間) では、すでに左右に離れていて重なりが小さくなるようにする
                    val nearE = kotlin.math.sin(near * (Math.PI.toFloat() / 2f))
                    val dx = if (portrait) sgn * (nearE * 0.55f + far * 0.085f) * w * spread else 0f
                    val dy = if (portrait) 0f else sgn * (near * 0.34f + far * 0.10f) * w * spread
                    // 正面 (pos=0) は画面と平行。左右に離れるほど奥へ傾く
                    val tilt = if (portrait) -pos.coerceIn(-1f, 1f) * 55f * spread else 0f
                    val fade = (2.2f - ap).coerceIn(0f, 1f)
                    val isCur = e.v == state.curV
                    val alpha = ((1f - near) + near * spread * fade * (if (UiSettings.sides) 1f else 0f))
                    ArtWithReflection(
                        sg,
                        side = with(density) { sidePx.toDp() },
                        px = 480,
                        tilt = tilt + (if (isCur) UiSettings.thumbAngle * (1f - p) else 0f),
                        // 歌詞を開いたまま曲が替わったら、開いていた方のジャケットが閉じながら左へ動く (新しい曲は閉じたまま)
                        open = if (e.v == openedV) 150f * lyricsP else 0f,
                        pageLayer = if (e.v == openedV) lyricsLayer else null,
                        frozenPage = if (e.v == openedV && !lyricsSame) frozenPage else null,
                        // 最小化したときは、ジャケットの右端を回転の軸にする
                        pivotX = if (isCur || (e.v == openedV && lyricsP > 0.001f)) lerp(1f, 0.5f, p) else 0.5f,
                        rotZ = 0f,
                        reflection = if (UiSettings.reflect) 0.3f else 0f,
                        // 再生画面では今まで通り真下に映る。最小化へ向かうと、固定の水面に近づいたぶんだけ水面側の映り込みが現れる
                        attachedAlpha = if (isCur) ((p - 0.6f) / 0.4f).coerceIn(0f, 1f) else 1f,
                        waterGap = if (isCur) with(density) { (2f * gapPx).toDp() } else 0.dp,
                        // 奥のジャケットほど暗く沈ませて、奥行きを出す
                        dim = ((near * 0.35f + far * 0.10f).coerceAtMost(0.6f) * spread + if (isCur) pauseDim else 0f).coerceAtMost(0.75f),
                        neon = if (isCur) neonAmt else 0f,
                        neonColor = glowColors[0],
                        spinY = if (isCur) spinNow else 0f,
                        spinSong = if (isCur) spinSongObj else null,
                        waterAlpha = if (isCur && !simOn) (1f - pauseDim) * waterNear * waterNear * (1f - ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)) else 0f,
                        flip = if (isCur) flipP else 0f,
                        info = if (isCur) infoCache[sg.id] else null,
                        showInfo = isCur,
                        modifier = Modifier
                            .zIndex(10f - ap)
                            .offset {
                                IntOffset(
                                    (cx + dx - sidePx / 2f).roundToInt(),
                                    (top + dy + (w - sidePx) / 2f).roundToInt(),
                                )
                            }
                            .graphicsLayer {
                                this.alpha = alpha
                                // 別バッファを使うと、傾いて大きく映った角が切り取られるため
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            }
                            .then(
                                // タップで再生画面、長押しで再生/一時停止
                                if (ap < 0.5f && screen != Screen.Player) Modifier.pointerInput(Unit) {
                                    detectTapGestures(onTap = { openPlayer() }, onLongPress = { toggleNow() })
                                }
                                else Modifier
                            )
                            .then(
                                if (isCur && screen != Screen.Player && p < 0.05f) Modifier.pointerInput(state.curV, state.hasNext, state.hasPrevious) {
                                    val range = thumbW * 1.1f
                                    val hasN = state.hasNext
                                    val hasP = state.hasPrevious
                                    detectHorizontalDragGestures(
                                        onDragStart = { spinOrigin = state.curV },
                                        onDragEnd = {
                                            rootScope.launch {
                                                val a = spinAnim.value
                                                if (kotlin.math.abs(a) > 60f) {
                                                    val tgt = if (a < 0f) -180f else 180f
                                                    spinAnim.animateTo(tgt, tween(240, easing = FastOutSlowInEasing))
                                                    val k = if (tgt < 0f) 1 else -1
                                                    spinPending = k
                                                    pc.skipBy(k)
                                                } else spinAnim.animateTo(0f, tween(200))
                                            }
                                        },
                                        onDragCancel = { rootScope.launch { spinAnim.animateTo(0f, tween(200)) } },
                                    ) { _, dx ->
                                        if (spinPending == 0) rootScope.launch {
                                            val lo = if (hasN) -180f else 0f
                                            val hi = if (hasP) 180f else 0f
                                            spinAnim.snapTo((spinAnim.value + dx / range * 180f).coerceIn(lo, hi))
                                        }
                                    }
                                } else Modifier
                            ),
                    )
                }
            }

            // 歌詞のページ: 開いたジャケットの下 (右側) に現れる
            val lyricsSong = openedSong
            // 曲が替わったら、ページ本体は外す (最後に記録した姿のまま、ジャケットと一緒に閉じながら動く)
            if (lyricsP > 0.001f && lyricsSong != null && (lyricsSame || frozenPage == null)) {
                val hx0 = cx - w / 2f
                // 歌詞のページ本体。画面には直接描かず、レイヤーに記録して、開いた本の台紙に貼る (反射にも映る)。
                // 触っての操作 (スクロール・行タップ) は、この位置で受ける
                LyricsPage(
                    lyricsSong, pc,
                    { openLyricsEditor(lyricsSong) },
                    Modifier
                        .zIndex(9.5f)
                        .offset { IntOffset(hx0.roundToInt(), top.roundToInt()) }
                        .size(with(density) { w.toDp() })
                        .drawWithContent {
                            lyricsLayer.record(this, layoutDirection, IntSize(size.width.roundToInt(), size.height.roundToInt())) { this@drawWithContent.drawContent() }
                        },
                )
            }

            // ジャケットの上でのスワイプ
            //  縦画面: 左右=曲送り / 下=最小化 / 上=裏返してファイル情報
            //  横画面: 上=次の曲 / 下=前の曲 / 右=ファイル情報 / 左=戻る
            if (screen == Screen.Player && !exiting && playerRect != null && p > 0.9f && !lyricsOpen && lyricsP < 0.01f) {
                val stepPx by rememberUpdatedState(if (portrait) pr.width * 0.55f else pr.width * 0.5f)
                val slopThreshold = with(density) { 72.dp.toPx() }
                fun finish(axis: Int, tx: Float, ty: Float, vel: Float) {
                    val skipAxis = if (portrait) 1 else 2
                    if (axis == skipAxis) {
                        // ゆっくり動かしても何曲分でも進める。離した位置+勢いで、止まる曲を決める
                        val raw = anchor + slideVal + vel * UiSettings.fling / 900f
                        val t = raw.roundToInt().coerceIn(state.curV - state.beforeCount, state.curV + state.afterCount)
                        glideTarget = t
                        if (t != state.curV) pc.skipBy(t - state.curV)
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
                    dragging = false
                }
                Box(
                    Modifier
                        .offset { IntOffset(if (portrait) 0 else pr.left.roundToInt(), pr.top.roundToInt()) }
                        .size(
                            width = with(density) { (if (portrait) rootSize.width.toFloat() else pr.width).toDp() },
                            height = with(density) { pr.height.toDp() },
                        )
                        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { push(Screen.Queue) }, onTap = { flipped = !flipped }) }
                        .pointerInput(portrait) {
                            var tx = 0f
                            var ty = 0f
                            var axis = 0
                            val tracker = VelocityTracker()
                            fun endVel(): Float {
                                val vv = tracker.calculateVelocity()
                                return if (portrait) -vv.x else -vv.y
                            }
                            val slop = viewConfiguration.touchSlop
                            detectDragGestures(
                                onDragStart = {
                                    tx = 0f
                                    ty = 0f
                                    axis = 0
                                    tracker.resetTracking()
                                    dragA0[0] = anchor + slideVal
                                    dragging = true
                                },
                                onDragEnd = { finish(axis, tx, ty, endVel()) },
                                onDragCancel = { finish(axis, tx, ty, 0f) },
                            ) { change, drag ->
                                tracker.addPosition(change.uptimeMillis, change.position)
                                tx += drag.x
                                ty += drag.y
                                if (axis == 0 && (abs(tx) > slop || abs(ty) > slop)) axis = if (abs(tx) > abs(ty)) 1 else 2
                                if ((portrait && axis == 1) || (!portrait && axis == 2)) {
                                    val dd = if (portrait) tx else ty
                                    val aa = (dragA0[0] - dd / stepPx).coerceIn(
                                        (state.curV - state.beforeCount).toFloat(), (state.curV + state.afterCount).toFloat(),
                                    )
                                    slideVal = aa - anchor
                                }
                                if (axis != 0) change.consume()
                            }
                        }
                )
            }
        }
        }
      }
      CompositionLocalProvider(LocalBackdrop provides fullBackdrop) {
        if (screen == Screen.Player && !exiting && current != null) {
            PlayerMenuButton(onClick = { playerMenu() }, modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding())
        }
        VolumeHud(onPlayer = screen == Screen.Player, modifier = Modifier.align(Alignment.BottomCenter))
        if (stack.size > 1 && !(exiting && stack.size == 2)) {
            BackButton(
                onClick = { if (lyricsOpen) lyricsOpen = false else pop() },
                onLongClick = { goHome() },
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding(),
            )
        } else {
            SettingsButton(
                onClick = { push(Screen.Settings) },
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding(),
            )
        }
      }
        LaunchedEffect(rawSongs != null) { Launch.ready = rawSongs != null }
        // メニューの中から別のメニューを開いたとき、前の状態 (閉じかけ) を引き継がないよう、毎回作り直す
        dialogContent?.let { d -> key(d) { d { dialogContent = null } } }
        saving?.let { sv ->
            AlertDialog(onDismissRequest = {}, title = { Text("タグを保存中") }, text = { Text("$sv  (閉じずにお待ちください)") }, confirmButton = {})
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
    val gc = Theme.glass()
    drawRoundRect(
        Brush.verticalGradient(
            0f to gc.first,
            0.5f to gc.second,
            1f to gc.third,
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
    val cc = Theme.glassCircle()
    drawCircle(
        Brush.verticalGradient(
            0f to cc.first,
            0.55f to cc.second,
            1f to cc.third,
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
        Text(text, color = Theme.ink, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.perm_needed), color = Theme.ink, fontSize = 18.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onGrant) { Text(stringResource(R.string.grant)) }
        TextButton(onClick = onSettings) { Text(stringResource(R.string.open_settings), color = Theme.ink) }
    }
}

@Composable
private fun Header(title: String) {
    if (Theme.aquaOn) {
        Box(Modifier.fillMaxWidth().height(76.dp).padding(start = 24.dp, end = 64.dp), contentAlignment = Alignment.CenterStart) {
            Text(title, color = Theme.ink, fontSize = 30.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
        Text(title, color = Theme.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun rememberArtS(song: Song?, px: Int): Pair<Bitmap?, Boolean> {
    val ctx = LocalContext.current
    val lv = UiSettings.artBlurLevel
    var bmp by remember(song?.albumId, px, lv) { mutableStateOf(song?.let { ArtLoader.peek(it, px) }) }
    var done by remember(song?.albumId, px, lv) { mutableStateOf(bmp != null || song == null) }
    LaunchedEffect(song?.albumId, px, lv) {
        if (bmp == null && song != null) {
            bmp = ArtLoader.load(ctx, song, px)
            done = true
        }
    }
    return bmp to done
}

@Composable
private fun rememberArt(song: Song?, px: Int): Bitmap? = rememberArtS(song, px).first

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
    val (b, done) = rememberArtS(song, px)
    if (b != null) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else if (!done) {
        // 読み込み中は、音符を出さず薄い面だけ (ちらつき防止)
        Box(modifier.background(Color(0x40FFFFFF)))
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
            .background(Brush.verticalGradient(Theme.deep().let { listOf(it.first.copy(alpha = 0.95f), it.second.copy(alpha = 0.95f)) }))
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
 * すりガラス調のボタン。質感は設定画面で変えられる:
 * 透明度・屈折(光のにじみ)・反射光の強さと色・縁の光の有無・ボタンの色。
 */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Convx と同じ Kyant0 backdrop によるリキッドグラスのボタン。背面を実際にぼかし・屈折させる。 */
@Composable
private fun Modifier.liquidButton(backdrop: Backdrop, corner: Dp, enabled: Boolean, onLongClick: (() -> Unit)?, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val lit by rememberHold(src)
    val a by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 40 else 320), label = "liquid")
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { RoundedCornerShape(corner) },
            effects = {
                vibrancy()
                blur((1f + 7f * UiSettings.opacity).dp.toPx())
                lens(
                    (6f + 16f * UiSettings.refraction).dp.toPx(),
                    (10f + 40f * UiSettings.refraction).dp.toPx(),
                )
            },
            highlight = if (UiSettings.border) ({ Highlight.Default }) else null,
            layerBlock = {
                val sc = 1f + 0.05f * a
                scaleX = sc
                scaleY = sc
            },
            onDrawSurface = {
                val tint = UiSettings.tintColor
                val glow = UiSettings.glowColor
                drawRect(tint.copy(alpha = 0.05f + 0.45f * UiSettings.opacity))
                // 上面の反射: 形を作らず、縁からガラス全体へ自然に溶けるグラデーション
                drawRect(
                    Brush.verticalGradient(
                        listOf(glow.copy(alpha = (0.26f * UiSettings.reflection).coerceAtMost(1f)), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.6f,
                    ),
                )
                // 押している間は全体が光る
                if (a > 0.01f) drawRect(Color.White.copy(alpha = 0.38f * a))
            },
        )
        .combinedClickable(interactionSource = src, indication = null, enabled = enabled, onLongClick = onLongClick, onClick = onClick)
}

@Composable
private fun Modifier.dropButton(corner: Dp, enabled: Boolean = true, onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier {
    val bd = LocalBackdrop.current
    if (bd != null) return liquidButton(bd, corner, enabled, onLongClick, onClick)
    return classicDropButton(corner, enabled, onClick)
}

@Composable
private fun Modifier.classicDropButton(corner: Dp, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val lit by rememberHold(src)
    val a by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 40 else 320), label = "drop")
    return this
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
        .drawWithContent {
            val op = UiSettings.opacity
            val rf = UiSettings.refraction
            val rl = UiSettings.reflection
            val tint = UiSettings.tintColor
            val glow = UiSettings.glowColor
            val dp = 1.dp.toPx()
            val w = size.width
            val h = size.height
            val r = minOf(corner.toPx(), minOf(w, h) / 2f)
            val cr = CornerRadius(r, r)
            val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w, h, cr)) }
            // 柔らかく落ちる影
            blurRect(Color(0x552A0A55), 2f * dp, 7f * dp, w - 4f * dp, h - 2f * dp, r, 12f * dp)
            // ガラスの本体
            val ta = 0.06f + 0.55f * op
            val wa = 0.05f + 0.30f * op
            drawPath(
                shape,
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = wa * 1.4f),
                    0.5f to tint.copy(alpha = ta * 0.8f),
                    1f to tint.copy(alpha = ta * 1.1f),
                ),
            )
            clipPath(shape) {
                // 屈折: 内側に回り込んでにじむ光 (ぼかし)
                val bl = (6f + 10f * rf) * dp
                val ra = 0.3f + 0.9f * rf
                blurRect(glow.copy(alpha = (0.40f * ra).coerceAtMost(1f)), w * 0.12f, h * 0.05f, w * 0.76f, h * 0.30f, r * 0.8f, bl)
                blurRect(tint.copy(alpha = (0.55f * ra).coerceAtMost(1f)), w * 0.08f, h * 0.68f, w * 0.84f, h * 0.45f, r, bl * 1.2f)
                blurRect(Color(0xFF8FD8FF).copy(alpha = 0.22f * ra), -w * 0.1f, h * 0.55f, w * 0.35f, h * 0.7f, r, bl * 1.4f)
                blurRect(Color(0xFFFFB8E8).copy(alpha = 0.20f * ra), w * 0.78f, -h * 0.1f, w * 0.35f, h * 0.7f, r, bl * 1.4f)
                if (a > 0.01f) drawRect(Color.White.copy(alpha = 0.30f * a))
            }
            drawContent()
            clipPath(shape) {
                // 上面のなだらかな反射 (細い帯)
                val topBrush = Brush.verticalGradient(
                    listOf(glow.copy(alpha = (0.80f * rl + 0.2f * a).coerceAtMost(1f)), glow.copy(alpha = 0.03f)),
                    startY = h * 0.04f,
                    endY = h * 0.48f,
                )
                if (r >= minOf(w, h) * 0.45f) {
                    // 丸いボタン: 円の内側に収まる楕円にして、上が欠けないようにする
                    drawOval(topBrush, topLeft = Offset(w * 0.17f, h * 0.05f), size = Size(w * 0.66f, h * 0.40f))
                } else {
                    drawRoundRect(
                        topBrush,
                        topLeft = Offset(w * 0.05f, h * 0.05f),
                        size = Size(w * 0.90f, h * 0.43f),
                        cornerRadius = CornerRadius(r * 0.85f, r * 0.85f),
                    )
                }
                // 下側の細い反射
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, glow.copy(alpha = 0.35f * rl)),
                        startY = h * 0.72f,
                        endY = h * 0.97f,
                    ),
                    topLeft = Offset(w * 0.14f, h * 0.72f),
                    size = Size(w * 0.72f, h * 0.25f),
                    cornerRadius = CornerRadius(r * 0.6f, r * 0.6f),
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
            if (UiSettings.border) {
                // 縁の光: ぐるっと一周つながり、左上と右下がとくに明るい
                drawPath(
                    shape,
                    Brush.linearGradient(
                        0f to glow.copy(alpha = 0.95f),
                        0.5f to glow.copy(alpha = 0.50f),
                        1f to glow.copy(alpha = 0.85f),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                    style = Stroke(width = 1.4f * dp),
                )
            }
        }
}

/** 押している間、白いハイライトが全面に入る (離すとふわっと消える)。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.vitaPress(
    shape: Shape,
    strength: Float = 0.5f,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val src = remember { MutableInteractionSource() }
    val lit by rememberHold(src)
    val a by animateFloatAsState(if (lit) 1f else 0f, tween(if (lit) 30 else 300), label = "press")
    return this
        .combinedClickable(interactionSource = src, indication = null, enabled = enabled, onLongClick = onLongClick, onClick = onClick)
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

/**
 * ジャケット。正方形で薄い直方体 (本) として3Dで描く。
 *  表紙の表: ジャケット / 表紙の裏: 暗くしたジャケット / 開いた中 (台紙): 歌詞 / 裏表紙: 曲情報。
 * 左綴じ。表紙は左端を軸に open 度まで開く。足もとには、本全体の鏡像 (反射) が映る。
 */
@Composable
private fun ArtWithReflection(
    song: Song?,
    side: Dp,
    px: Int = 640,
    tilt: Float = 12f,
    pivotX: Float = 0.5f,
    rotZ: Float = 0f,
    reflection: Float = 0.3f,
    attachedAlpha: Float = 1f,
    waterGap: Dp = 0.dp,
    waterAlpha: Float = 0f,
    spinY: Float = 0f,
    spinSong: Song? = null,
    dim: Float = 0f,
    neon: Float = 0f,
    neonColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
    flip: Float = 0f,
    info: List<Pair<String, String>>? = null,
    showInfo: Boolean = false,
    open: Float = 0f,
    pageLayer: androidx.compose.ui.graphics.layer.GraphicsLayer? = null,
    frozenPage: androidx.compose.ui.graphics.ImageBitmap? = null,
    camScale: Float = 1f,
) {
    val bmp0 = rememberArt(song, px)
    val bmpSpin = rememberArt(spinSong, px)
    // 横にスワイプして回すとき、90°を超えたら裏面 (次/前の曲) に切り替える
    // 面が裏向きになる角度 (傾き込み) で入れ替える。そうしないと、回りきるまで裏面が見えてしまう
    val swapPos = spinY > 90f - tilt
    val swapNeg = spinY < -90f - tilt
    val showSpin = spinSong != null && (swapPos || swapNeg) && kotlin.math.abs(spinY) > 1f
    val artBmp = if (showSpin) bmpSpin else bmp0
    val yawSpin = if (showSpin) spinY - 180f * (if (swapPos) 1f else -1f) else spinY
    // 側面の色: ジャケットの左右のふちの色
    val edgeCols = remember(artBmp) {
        fun col(b: android.graphics.Bitmap, x: Int): Color = try {
            Color(android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createBitmap(b, x, 0, 1, b.height), 1, 1, true).getPixel(0, 0))
        } catch (_: Throwable) { Color(0xFF555555) }
        artBmp?.let { b -> col(b, 0) to col(b, b.width - 1) } ?: (Color(0xFF555555) to Color(0xFF555555))
    }
    val neonCol = neonColor.takeIf { it.alpha > 0f }
    // ネオンが出ていないカバーでは、脈打つアニメーションを回さない (省電力)
    val neonPulseState = if (neon > 0.01f) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "neon").animateFloat(
            0.93f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "neonP",
        )
    } else remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val sidePx = with(density) { side.roundToPx() }
    val deepCols = Theme.deep()
    // 歌詞・曲情報は中身が動くので、見えている間は毎フレーム描き直す
    var tick by remember { mutableIntStateOf(0) }
    val live = open > 0.5f || flip > 0.001f
    LaunchedEffect(live) { if (live) while (true) withFrameNanos { tick++ } }
    val camBase = 14f / (0.5f + UiSettings.perspective * 1.5f) * 0.69f * camScale

    Column(modifier) {
        Box(Modifier.size(side)) {
            Canvas(Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE") val tk = tick
                val S = size.width
                val t = S * 0.06f
                val d = S * camBase
                val pivX = pivotX * S
                val flipDeg = flip * 180f
                val light = floatArrayOf(-0.35f, -0.45f, 0.82f)

                // 本の中の点 (x,y,z) を、軸 (ちょうつがい・回転軸) まわりに回して、視点の座標 (ピボット基準) にする
                fun rot(x0: Float, y0: Float, z0: Float, front: Boolean, o: FloatArray) {
                    var x = x0
                    var y = y0
                    var z = z0 - t
                    if (front && open != 0f) {
                        val r = Math.toRadians(-open.toDouble())
                        val c = kotlin.math.cos(r).toFloat(); val sn = kotlin.math.sin(r).toFloat()
                        val nx = x * c + z * sn; val nz = -x * sn + z * c
                        x = nx; z = nz
                    }
                    x -= S / 2f
                    y -= S / 2f
                    if (yawSpin != 0f) {
                        val r = Math.toRadians(yawSpin.toDouble())
                        val c = kotlin.math.cos(r).toFloat(); val sn = kotlin.math.sin(r).toFloat()
                        val nx = x * c + z * sn; val nz = -x * sn + z * c
                        x = nx; z = nz
                    }
                    if (flipDeg != 0f) {
                        val r = Math.toRadians(flipDeg.toDouble())
                        val c = kotlin.math.cos(r).toFloat(); val sn = kotlin.math.sin(r).toFloat()
                        val ny = y * c - z * sn; val nz = y * sn + z * c
                        y = ny; z = nz
                    }
                    x += S / 2f - pivX
                    if (tilt != 0f) {
                        val r = Math.toRadians(tilt.toDouble())
                        val c = kotlin.math.cos(r).toFloat(); val sn = kotlin.math.sin(r).toFloat()
                        val nx = x * c + z * sn; val nz = -x * sn + z * c
                        x = nx; z = nz
                    }
                    o[0] = x; o[1] = y; o[2] = z
                }

                // 面の定義: 4つの角 (読む向きに 左上・右上・右下・左下) と外向きの法線、種類
                // 種類: 0=表紙の表(ジャケット) 1=表紙の裏(暗いジャケット) 2=台紙の中(歌詞) 3=裏表紙(曲情報) 4=縁
                class Face(val c: FloatArray, val n: FloatArray, val kind: Int, val front: Boolean, val col: Color)
                val lCol = edgeCols.first
                val rCol = edgeCols.second
                val tbCol = androidx.compose.ui.graphics.lerp(lCol, rCol, 0.5f)
                fun box(z0: Float, z1: Float, front: Boolean, outer: Face, inner: Face): List<Face> = listOf(
                    outer, inner,
                    Face(floatArrayOf(0f, 0f, z0, 0f, 0f, z1, 0f, S, z1, 0f, S, z0), floatArrayOf(-1f, 0f, 0f), 4, front, lCol),
                    Face(floatArrayOf(S, 0f, z0, S, 0f, z1, S, S, z1, S, S, z0), floatArrayOf(1f, 0f, 0f), 4, front, rCol),
                    Face(floatArrayOf(0f, 0f, z0, S, 0f, z0, S, 0f, z1, 0f, 0f, z1), floatArrayOf(0f, -1f, 0f), 4, front, tbCol),
                    Face(floatArrayOf(0f, S, z0, S, S, z0, S, S, z1, 0f, S, z1), floatArrayOf(0f, 1f, 0f), 4, front, tbCol),
                )
                val faces = box(t, 2f * t, true,
                    Face(floatArrayOf(0f, 0f, 2f * t, S, 0f, 2f * t, S, S, 2f * t, 0f, S, 2f * t), floatArrayOf(0f, 0f, 1f), 0, true, Color.Unspecified),
                    Face(floatArrayOf(0f, 0f, t, S, 0f, t, S, S, t, 0f, S, t), floatArrayOf(0f, 0f, -1f), 1, true, Color.Unspecified),
                ) + box(0f, t, false,
                    Face(floatArrayOf(0f, S, 0f, S, S, 0f, S, 0f, 0f, 0f, 0f, 0f), floatArrayOf(0f, 0f, -1f), 3, false, Color.Unspecified),
                    Face(floatArrayOf(0f, 0f, t, S, 0f, t, S, S, t, 0f, S, t), floatArrayOf(0f, 0f, 1f), 2, false, Color.Unspecified),
                )

                class Placed(val f: Face, val p: FloatArray, val z: Float, val shade: Float)

                fun place(mirror: Boolean, G: Float): List<Placed> {
                    val o = FloatArray(3)
                    val o2 = FloatArray(3)
                    val out = ArrayList<Placed>(12)
                    for (f in faces) {
                        if (f.kind == 2 && (open < 0.5f || pageLayer == null)) continue
                        if (f.kind == 3 && flip <= 0.001f) continue
                        // 映り込みでは、厚みの面 (縁・上下) は描かない。薄い線が透けて見えるため
                        if (mirror && f.kind == 4) continue
                        // 面の中心と法線を回す
                        var cx = 0f; var cy = 0f; var cz = 0f
                        for (i in 0 until 4) { cx += f.c[i * 3]; cy += f.c[i * 3 + 1]; cz += f.c[i * 3 + 2] }
                        cx /= 4f; cy /= 4f; cz /= 4f
                        rot(cx, cy, cz, f.front, o)
                        rot(cx + f.n[0], cy + f.n[1], cz + f.n[2], f.front, o2)
                        var nx = o2[0] - o[0]; var ny = o2[1] - o[1]; val nz = o2[2] - o[2]
                        var ccy = o[1]
                        if (mirror) { ny = -ny; ccy = 2f * G - S - ccy }
                        // カメラ (ピボットの真正面、距離 d) から見える向きの面だけ描く
                        val dot = nx * (0f - o[0]) + ny * (0f - ccy) + nz * (d - o[2])
                        if (dot <= 0f) continue
                        val pts = FloatArray(8)
                        var zs = 0f
                        for (i in 0 until 4) {
                            rot(f.c[i * 3], f.c[i * 3 + 1], f.c[i * 3 + 2], f.front, o)
                            var yy = o[1]
                            if (mirror) yy = 2f * G - S - yy
                            val sc = d / maxOf(d - o[2], d * 0.05f)
                            pts[i * 2] = pivX + o[0] * sc
                            pts[i * 2 + 1] = S / 2f + yy * sc
                            zs += o[2]
                        }
                        val shade = (0.45f + 0.55f * maxOf(0f, nx * light[0] + ny * light[1] + nz * light[2])).coerceIn(0f, 1f)
                        out += Placed(f, pts, zs / 4f, shade)
                    }
                    out.sortBy { it.z }
                    return out
                }

                fun texFace(p: FloatArray, w: Float, h: Float, content: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
                    val m = android.graphics.Matrix()
                    if (!m.setPolyToPoly(floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0, p, 0, 4)) return
                    val nc = drawContext.canvas.nativeCanvas
                    nc.save()
                    nc.concat(m)
                    content()
                    nc.restore()
                }

                fun neonPass() {
                    if (neon <= 0.01f || neonCol == null) return
                    // 厚みの中間の面に光を描く (表紙の面より奥なので、縁の外側だけが見える)
                    val o = FloatArray(3)
                    val cs = floatArrayOf(0f, 0f, S, 0f, S, S, 0f, S)
                    // 厚み全体 (0〜2t) に何枚も重ねて、奥行きのある光にする (奥から順に)
                    val slices = 5
                    for (sl in 0 until slices) {
                    val pts = FloatArray(8)
                    val zz = 2f * t * (sl / (slices - 1).toFloat())
                    for (i in 0 until 4) {
                        rot(cs[i * 2], cs[i * 2 + 1], zz, true, o)
                        val sc = d / maxOf(d - o[2], d * 0.05f)
                        pts[i * 2] = pivX + o[0] * sc
                        pts[i * 2 + 1] = S / 2f + o[1] * sc
                    }
                    texFace(pts, S, S) {
                                if (true) {
                                    val hot = androidx.compose.ui.graphics.lerp(neonCol, Color.White, 0.55f)
                                    val reach = S * 0.20f * UiSettings.neonSpread
                                    val layers = 9
                                    for (i in layers downTo 1) {
                                        val fr = i / layers.toFloat()
                                        val grow = reach * fr
                                        val al = ((0.50f * neon * neonPulseState.value * (1f - fr) * (1f - fr) + 0.02f * neon) * 0.42f).coerceIn(0f, 0.85f)
                                        drawRoundRect(
                                            color = androidx.compose.ui.graphics.lerp(neonCol, hot, 1f - fr).copy(alpha = al),
                                            topLeft = Offset(-grow, -grow),
                                            size = androidx.compose.ui.geometry.Size(S + grow * 2f, S + grow * 2f),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(grow + S * 0.02f),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = reach / layers * 2.2f),
                                        )
                                    }
                                    drawRoundRect(
                                        color = hot.copy(alpha = (0.9f * neon * neonPulseState.value).coerceIn(0f, 1f)),
                                        topLeft = Offset(-1.5f, -1.5f),
                                        size = androidx.compose.ui.geometry.Size(S + 3f, S + 3f),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(S * 0.02f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = S * 0.012f),
                                    )
                                }
                    }
                    }
                }

                fun drawBook(mirror: Boolean, G: Float) {
                    if (!mirror) neonPass()
                    for (pl in place(mirror, G)) {
                        val f = pl.f
                        when (f.kind) {
                            0 -> texFace(pl.p, S, S) {
                                val ab = artBmp
                                if (ab != null) drawImage(ab.asImageBitmap(), dstSize = IntSize(S.roundToInt(), S.roundToInt()))
                                else drawRect(Color(0x22FFFFFF), size = androidx.compose.ui.geometry.Size(S, S))
                                if (!mirror && neon > 0.01f) {
                                    drawRect(Color.White.copy(alpha = (0.14f * neon).coerceAtMost(0.35f)), size = androidx.compose.ui.geometry.Size(S, S), blendMode = BlendMode.Plus)
                                }
                                // 傾いた面は、奥側を暗く・手前側を明るくする
                                val ang = tilt + yawSpin
                                val k = (kotlin.math.abs(ang) / 60f).coerceIn(0f, 1f)
                                if (k > 0.01f) {
                                    val farRight = ang > 0f
                                    val dk = Color.Black.copy(alpha = 0.55f * k)
                                    val lt = Color.White.copy(alpha = 0.16f * k)
                                    drawRect(
                                        Brush.horizontalGradient(if (farRight) listOf(lt, Color.Transparent, dk) else listOf(dk, Color.Transparent, lt), startX = 0f, endX = S),
                                        size = androidx.compose.ui.geometry.Size(S, S),
                                    )
                                }
                                if (dim > 0.01f) drawRect(Color.Black.copy(alpha = dim), size = androidx.compose.ui.geometry.Size(S, S))
                                drawRect(Color.White.copy(alpha = 0.16f), size = androidx.compose.ui.geometry.Size(S, S), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
                            }
                            1 -> texFace(pl.p, S, S) {
                                // 表紙の裏: ジャケットを暗くしたもの
                                val ab = artBmp
                                if (ab != null) drawImage(ab.asImageBitmap(), dstSize = IntSize(S.roundToInt(), S.roundToInt()))
                                drawRect(Color.Black.copy(alpha = (0.62f + dim * 0.3f).coerceAtMost(0.95f)), size = androidx.compose.ui.geometry.Size(S, S))
                            }
                            2 -> pageLayer?.let { ly ->
                                if (ly.size.width > 0) texFace(pl.p, ly.size.width.toFloat(), ly.size.height.toFloat()) {
                                    if (frozenPage != null) drawImage(frozenPage) else drawLayer(ly)
                                    val lw = ly.size.width.toFloat(); val lh = ly.size.height.toFloat()
                                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), startY = 0f, endY = lh), size = androidx.compose.ui.geometry.Size(lw, lh))
                                    if (!mirror) drawRect(Color.White.copy(alpha = 0.45f), size = androidx.compose.ui.geometry.Size(lw, lh), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                                }
                            }
                            3 -> if (showInfo) texFace(pl.p, S, S) {
                                // 裏表紙: 曲の情報を、面に直接描く (記録して貼る方式は、うまく出なかった)
                                // 背景: 左右反転して暗くしたジャケット
                                val abi = artBmp
                                if (abi != null) withTransform({ scale(-1f, 1f, pivot = Offset(S / 2f, S / 2f)) }) { drawImage(abi.asImageBitmap(), dstSize = IntSize(S.roundToInt(), S.roundToInt())) }
                                else drawRect(deepCols.first, size = androidx.compose.ui.geometry.Size(S, S))
                                drawRect(Color.Black.copy(alpha = 0.7f), size = androidx.compose.ui.geometry.Size(S, S))
                                val nc = drawContext.canvas.nativeCanvas
                                val padX = 12.dp.toPx(); val padY = 8.dp.toPx()
                                val lp = android.text.TextPaint().apply { isAntiAlias = true; color = android.graphics.Color.argb(178, 255, 255, 255); textSize = 11.sp.toPx() }
                                val vp = android.text.TextPaint().apply { isAntiAlias = true; color = android.graphics.Color.WHITE; textSize = 12.sp.toPx(); textAlign = android.graphics.Paint.Align.RIGHT }
                                val rows = info
                                if (rows == null) {
                                    lp.color = android.graphics.Color.WHITE; lp.textSize = 14.sp.toPx(); lp.textAlign = android.graphics.Paint.Align.CENTER
                                    nc.drawText("読み込み中…", S / 2f, S / 2f, lp)
                                } else if (rows.isNotEmpty()) {
                                    val rh = (S - 2f * padY) / rows.size
                                    for ((i, r) in rows.withIndex()) {
                                        val by = padY + (i + 0.5f) * rh + vp.textSize * 0.35f
                                        nc.drawText(r.first, padX, by, lp)
                                        val avail = S - 2f * padX - lp.measureText(r.first) - 8.dp.toPx()
                                        val v = android.text.TextUtils.ellipsize(r.second, vp, avail.coerceAtLeast(10f), android.text.TextUtils.TruncateAt.END).toString()
                                        nc.drawText(v, S - padX, by, vp)
                                    }
                                }
                            }
                            else -> {
                                val base = f.col
                                var c = androidx.compose.ui.graphics.lerp(Color.Black, base, pl.shade * (1f - dim.coerceIn(0f, 0.9f)))
                                // ネオン中は側面そのものも光らせる
                                if (!mirror && neon > 0.01f && neonCol != null) {
                                    val hotE = androidx.compose.ui.graphics.lerp(neonCol, Color.White, 0.55f)
                                    c = androidx.compose.ui.graphics.lerp(c, hotE, (0.85f * neon * neonPulseState.value).coerceIn(0f, 0.9f))
                                }
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(pl.p[0], pl.p[1]); lineTo(pl.p[2], pl.p[3]); lineTo(pl.p[4], pl.p[5]); lineTo(pl.p[6], pl.p[7]); close()
                                }
                                drawPath(path, c)
                            }
                        }
                    }
                }

                fun mirrorPass(G: Float, alpha: Float, strength: Float, len: Float) {
                    if (alpha <= 0.005f || len <= 1f) return
                    val y0 = 2f * G - S
                    // 端の1行が、マスクに半端にしか覆われず、細い線になって残ることがあった。層もマスクも少し大きめにして、端をマスクの外へ出す
                    val bounds = androidx.compose.ui.geometry.Rect(-2f * S, y0, 3f * S, y0 + len + 4f)
                    drawContext.canvas.saveLayer(bounds, androidx.compose.ui.graphics.Paint().apply { this.alpha = alpha })
                    clipRect(bounds.left, bounds.top, bounds.right, bounds.bottom) { drawBook(true, G) }
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (strength > 0.5f) 0.78f else 0.3f), Color.Transparent),
                            startY = y0, endY = y0 + len,
                        ),
                        topLeft = Offset(bounds.left, y0 - 4f), size = androidx.compose.ui.geometry.Size(bounds.width, len + 12f),
                        blendMode = BlendMode.DstIn,
                    )
                    drawContext.canvas.restore()
                }

                drawBook(false, S)
                if (reflection > 0.001f) mirrorPass(S, attachedAlpha, 0.5f, S * reflection)
                if (waterAlpha > 0.01f) mirrorPass(S + waterGap.toPx() / 2f, waterAlpha, 0.62f, S * 0.62f)
            }
        }
        Spacer(Modifier.size(width = side, height = side * reflection))
    }
}

@Composable
private fun ReflectionLayer(bmp: Bitmap?, side: Dp, height: Dp, alpha: Float, modifier: Modifier, strength: Float = 0.5f, wave: Boolean = false) {
    if (alpha <= 0.005f) return
    val waveT = if (wave) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "wave").animateFloat(
            0f, (2 * Math.PI).toFloat(),
            androidx.compose.animation.core.infiniteRepeatable(tween(5200, easing = androidx.compose.animation.core.LinearEasing)),
            label = "waveT",
        ).value
    } else 0f
    Canvas(
        modifier
            .size(width = side, height = height)
            .clipToBounds()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                this.alpha = alpha
            }
    ) {
        val s = size.width
        if (bmp != null && wave) {
            // 波に揺られて、横に細かくちぎれた映り込み。遠い (下の) ほど大きく揺れる
            val img = bmp.asImageBitmap()
            val n = 44
            val hh = size.height
            val sh = hh / n
            val bw = img.width
            val bh = img.height
            for (i in 0 until n) {
                val y0 = i * sh
                val d = (y0 + sh / 2f) / hh
                val amp = s * 0.035f * (0.25f + d * 1.6f)
                val dx = (kotlin.math.sin(waveT * 1.0f + i * 0.9f) * 0.65f + kotlin.math.sin(waveT * 1.7f + i * 2.3f) * 0.35f) * amp
                val srcH = (sh / s * bh).coerceAtLeast(1f)
                val srcY = (bh - (y0 + sh) / s * bh).coerceIn(0f, (bh - 1).toFloat())
                withTransform({ scale(1f, -1f, Offset(s / 2f, y0 + sh / 2f)) }) {
                    drawImage(
                        img,
                        srcOffset = IntOffset(0, srcY.toInt()), srcSize = IntSize(bw, srcH.toInt().coerceAtLeast(1)),
                        dstOffset = IntOffset(dx.toInt(), y0.toInt()), dstSize = IntSize(s.toInt(), kotlin.math.ceil(sh).toInt() + 1),
                    )
                }
            }
        } else if (bmp != null) {
            withTransform({ scale(1f, -1f, Offset(s / 2f, s / 2f)) }) {
                drawImage(bmp.asImageBitmap(), dstSize = IntSize(s.toInt(), s.toInt()))
            }
        } else {
            drawRect(Color(0x22FFFFFF))
        }
        drawRect(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = if (strength > 0.5f) 0.78f else 0.5f), Color.Transparent)),
            blendMode = BlendMode.DstIn,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VitaRow(
    title: String,
    subtitle: String?,
    highlighted: Boolean = false,
    index: Int = 99,
    leadingSize: Dp = 56.dp,
    onLongClick: (() -> Unit)? = null,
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
    val aqua = Theme.aquaOn
    Column(
        Modifier.graphicsLayer {
            alpha = appear.value
            translationY = (1f - appear.value) * 16.dp.toPx()
        }
    ) {
        Row(
            (if (aqua) Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).height(68.dp)
                .aquaGlass(20.dp, maxOf(pressAlpha, if (highlighted) 1f else 0f))
             else Modifier
                .fillMaxWidth()
                .height(72.dp)
                .drawBehind {
                    val a = maxOf(pressAlpha, if (highlighted) 1f else 0f)
                    if (a > 0.01f) {
                        drawRect(
                            Brush.verticalGradient(listOf(Theme.wash(0.50f), Theme.wash(0.15f), Theme.wash(0.30f))),
                            alpha = a,
                        )
                    }
                })
                .combinedClickable(interactionSource = interaction, indication = null, onLongClick = onLongClick, onClick = onClick)
                .padding(horizontal = if (aqua) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(if (aqua) minOf(leadingSize, 52.dp) else leadingSize), contentAlignment = Alignment.Center) { leading() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Theme.ink, fontSize = if (aqua) 17.sp else 18.sp, fontWeight = if (aqua) FontWeight.Normal else FontWeight.Medium, letterSpacing = if (aqua) 0.2.sp else 0.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, color = Theme.ink.copy(alpha = if (aqua) 0.7f else 0.85f), fontSize = if (aqua) 12.5.sp else 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!aqua) HorizontalDivider(color = Theme.wash(0.15f))
    }
}

@Composable
private fun BackButton(onClick: () -> Unit, onLongClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = (-26).dp, y = 20.dp)
            .size(92.dp)
            .dropButton(46.dp, true, onLongClick, onClick),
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
private fun MenuScreen(onSearch: () -> Unit, onSongs: () -> Unit, onArtists: () -> Unit, onAlbums: () -> Unit, onFormats: () -> Unit, onHistory: () -> Unit, onPlaylists: () -> Unit, onShuffleAll: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        val vctx = androidx.compose.ui.platform.LocalContext.current
        val ver = remember { try { "ver." + vctx.packageManager.getPackageInfo(vctx.packageName, 0).versionName } catch (e: Throwable) { "" } }
        Box(Modifier.fillMaxWidth()) {
            Header(ver)
            if (UsbDac.connected) {
                Row(
                    (if (Theme.aquaOn) Modifier.align(Alignment.CenterEnd).padding(end = 60.dp) else Modifier.align(Alignment.CenterStart).padding(start = 14.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("DAC Direct", color = Theme.ink, fontSize = 13.sp)
                    Switch(
                        checked = UiSettings.usbDirect,
                        onCheckedChange = { UsbDac.setDirect(vctx, it) },
                        modifier = Modifier.scale(0.78f),
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = Lime, checkedThumbColor = Color.White, checkedBorderColor = Color.Transparent,
                            uncheckedTrackColor = Theme.wash(0.20f), uncheckedThumbColor = Color.White.copy(alpha = 0.8f), uncheckedBorderColor = Color.White.copy(alpha = 0.35f),
                        ),
                    )
                }
            }
            IconButton(onClick = onSearch, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) {
                Icon(Icons.Filled.Search, "検索", tint = Theme.ink, modifier = Modifier.size(28.dp))
            }
        }
        VitaRow(stringResource(R.string.songs), null, index = 0, onClick = onSongs) { MenuIcon(Icons.Filled.MusicNote) }
        VitaRow(stringResource(R.string.artists), null, index = 1, onClick = onArtists) { MenuIcon(Icons.Filled.Person) }
        VitaRow(stringResource(R.string.albums), null, index = 2, onClick = onAlbums) { MenuIcon(Icons.Filled.Album) }
        VitaRow("フォーマット別", null, index = 3, onClick = onFormats) { MenuIcon(Icons.Filled.Audiotrack) }
        VitaRow("履歴", null, index = 4, onClick = onHistory) { MenuIcon(Icons.Filled.History) }
        VitaRow("プレイリスト", null, index = 5, onClick = onPlaylists) { MenuIcon(Icons.Filled.QueueMusic) }
        VitaRow(stringResource(R.string.shuffle_all), null, index = 6, onClick = onShuffleAll) { MenuIcon(Icons.Filled.Shuffle) }
    }
}

@Composable
private fun MenuIcon(icon: ImageVector) {
    if (Theme.aquaOn) {
        Box(
            Modifier.size(46.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.08f))))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f))), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
        return
    }
    Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
}

@Composable
private fun ArtistsScreen(lib: Library, onLong: (ArtistItem) -> Unit, onOpen: (ArtistItem) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.artists))
        VitaList(heads = remember(lib) { lib.artists.map { Gojuon.head(it.sortKey) } }) {
            itemsIndexed(lib.artists, key = { _, it -> it.name }) { i, a ->
                VitaRow(
                    index = i,
                    title = a.name,
                    subtitle = stringResource(R.string.count_album_song, a.albumCount, a.songCount),
                    onLongClick = { onLong(a) },
                    onClick = { onOpen(a) },
                ) { ArtistArt(a, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun AlbumsScreen(lib: Library, screen: Screen.Albums, onLong: (AlbumItem) -> Unit, onPlay: (AlbumItem) -> Unit, onOpen: (AlbumItem) -> Unit) {
    val albums = remember(lib, screen) {
        if (screen.artist == null) lib.albums else lib.albumsOf(screen.artist, screen.byTrack)
    }
    if (UiSettings.designCd) { CdChangerScreen(albums, onOpen, onLong, onPlay); return }
    Column(Modifier.fillMaxSize()) {
        Header(screen.title)
        VitaList(heads = remember(albums) { albums.map { Gojuon.head(it.sortKey) } }) {
            itemsIndexed(albums, key = { _, it -> it.albumId }) { i, al ->
                VitaRow(
                    index = i,
                    title = al.name,
                    subtitle = al.artist + "  " + stringResource(R.string.count_song, al.songCount),
                    onLongClick = { onLong(al) },
                    onClick = { onOpen(al) },
                ) { Art(al.rep, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun SongsScreen(title: String, songs: List<Song>, playingId: Long?, numbered: Boolean, sorted: Boolean = false, onLong: ((Int) -> Unit)? = null, onPlay: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(title)
        VitaList(heads = if (sorted) remember(songs) { songs.map { Gojuon.head(it.sortKey) } } else null) {
            itemsIndexed(songs, key = { i, s -> "$i-${s.id}" }) { index, s ->
                VitaRow(
                    index = index,
                    title = s.title,
                    subtitle = s.artist + (if (numbered) "" else " / " + s.album),
                    highlighted = s.id == playingId,
                    onLongClick = onLong?.let { f -> { f(index) } },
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
            .dropButton(18.dp, enabled, null, onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun ExtraButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) Lime else Color.White
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(260), label = "extraGlow")
    Column(
        Modifier
            .vitaPress(RoundedCornerShape(10.dp), 0.4f, onClick = onClick)
            .drawBehind {
                if (glow > 0.01f) {
                    // シークバーの玉と同じ、黄緑のやわらかい発光
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Lime.copy(alpha = 0.55f * glow), Lime.copy(alpha = 0.18f * glow), Color.Transparent),
                            center = Offset(size.width / 2f, 21.dp.toPx()),
                            radius = 36.dp.toPx(),
                        ),
                        radius = 36.dp.toPx(),
                        center = Offset(size.width / 2f, 21.dp.toPx()),
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(30.dp))
        Text(
            label, color = tint, fontSize = 12.sp, fontFamily = AppFont.family,
            style = androidx.compose.ui.text.TextStyle(
                shadow = if (active) androidx.compose.ui.graphics.Shadow(Lime.copy(alpha = 0.9f), blurRadius = 14f) else null,
            ),
        )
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
        val trackH = 3.dp.toPx()
        val cy = size.height / 2f
        val top = cy - trackH / 2f
        val x = r + fraction.coerceIn(0f, 1f) * (size.width - 2f * r)
        val pill = CornerRadius(trackH / 2f)
        val limeC = Color(0xFFD2F66A)

        // 未再生トラック (すりガラス風の溝)
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0x55280A50), Color(0x44FFFFFF)), startY = top, endY = top + trackH),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackH),
            cornerRadius = pill,
        )
        if (x > 1f) {
            // 再生済みトラックのにじむ光
            blurRect(limeC.copy(alpha = 0.55f), 0f, cy - 4.dp.toPx(), x, 8.dp.toPx(), 4.dp.toPx(), 9.dp.toPx())
            blurRect(Color(0xFFF6FFC0).copy(alpha = 0.45f), 0f, cy - 1.5.dp.toPx(), x, 3.dp.toPx(), 2.dp.toPx(), 3.dp.toPx())
            // 再生済みトラック本体
            drawRoundRect(
                Brush.horizontalGradient(listOf(Color(0xFF9BCB2E), Color(0xFFF2FFB0)), startX = 0f, endX = x),
                topLeft = Offset(0f, top),
                size = Size(x, trackH),
                cornerRadius = pill,
            )
        }
        // つまみのまわりの大きなぼんやりした光
        drawCircle(
            Brush.radialGradient(
                listOf(limeC.copy(alpha = 0.85f), limeC.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(x, cy),
                radius = r * 3.4f,
            ),
            radius = r * 3.4f,
            center = Offset(x, cy),
        )
        // 玉
        drawCircle(Color(0x44000000), radius = r + 0.5.dp.toPx(), center = Offset(x, cy + 1.2.dp.toPx()))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFFAFFD0), Color(0xFFC4EC54), Color(0xFF7FAE22)),
                center = Offset(x - r * 0.3f, cy - r * 0.35f),
                radius = r * 1.5f,
            ),
            radius = r,
            center = Offset(x, cy),
        )
        drawCircle(Color.White.copy(alpha = 0.85f), radius = r, center = Offset(x, cy), style = Stroke(1.dp.toPx()))
        drawOval(
            Color.White.copy(alpha = 0.7f),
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
    onArtist: (Song) -> Unit,
    onAlbum: (Song) -> Unit,
    onArtistLong: (Song) -> Unit,
    onAlbumLong: (Song) -> Unit,
    lyricsOpen: Boolean,
    onSkip: (() -> Unit) -> Unit,
    onLyrics: () -> Unit,
) {
    var pos by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val lifeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifeOwner) {
        // 省電力: 画面が消えている間・アプリが裏にいる間は再生位置の更新を止める
        lifeOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                if (!dragging) pos = pc.position()
                delay(250)
            }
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
            Text(
                face.artist, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.vitaPress(RoundedCornerShape(6.dp), 0.35f, onLongClick = { onArtistLong(face) }, onClick = { onArtist(face) }),
            )
            Text(
                face.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1500, velocity = 40.dp),
            )
            Text(
                face.album, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.vitaPress(RoundedCornerShape(6.dp), 0.35f, onLongClick = { onAlbumLong(face) }, onClick = { onAlbum(face) }),
            )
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
            GlossButton(Modifier.weight(1f), enabled = state.hasPrevious, onClick = { onSkip { if (UiSettings.restartOnPrev) pc.previous() else pc.previousItem() } }) { TransportIcon(Transport.Prev) }
            GlossButton(Modifier.weight(1f), onClick = { pc.togglePlay() }) {
                TransportIcon(if (state.isPlaying) Transport.Pause else Transport.Play)
            }
            GlossButton(Modifier.weight(1f), enabled = state.hasNext, onClick = { onSkip { pc.next() } }) { TransportIcon(Transport.Next) }
        }
    }

    val extras: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ExtraButton(Icons.Filled.GraphicEq, stringResource(R.string.equalizer), false) { onEqualizer() }
            ExtraButton(Icons.Filled.Shuffle, stringResource(R.string.shuffle), state.shuffle) { pc.toggleShuffle() }
            ExtraButton(
                if (state.repeat == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                stringResource(R.string.repeat),
                state.repeat != Player.REPEAT_MODE_OFF,
            ) { pc.cycleRepeat() }
            ExtraButton(Icons.Filled.Lyrics, "歌詞", lyricsOpen) { onLyrics() }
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
        // alpha をかけるとき、別バッファを使うと中身が切れるので、描画ごとにかける方式にする
        val fadeMod = Modifier.graphicsLayer {
            alpha = ((progress.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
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
                    Modifier.weight(1f).fillMaxHeight().offset(y = UiSettings.controlsY.dp).then(fadeMod),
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
                Column(Modifier.offset(y = UiSettings.controlsY.dp).then(fadeMod), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    info()
                    seek()
                    controls()
                    extras()
                }
            }
        }
        OutputLabel(Modifier.align(Alignment.BottomCenter).then(fadeMod))
        if (UiSettings.usbDirect && UsbDac.connected) {
            VolumeBar(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (landscape) 50.dp else 128.dp).then(fadeMod))
        }
    }
}

/** 再生リスト: ダブルタップで開く。右端の ≡ を押したまま動かして並べ替え、× で外す。 */
@Composable
private fun QueueScreen(pc: PlayerController, state: PlayerController.State, lib: Library) {
    val entries = state.entries
    val order = remember { mutableStateListOf<PlayerController.Entry>() }
    var dragV by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragFromV by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { 72.dp.toPx() }
    LaunchedEffect(entries) {
        if (dragV == null) {
            order.clear()
            order.addAll(entries)
        }
    }
    LaunchedEffect(Unit) {
        val i = entries.indexOfFirst { it.v == state.curV }
        if (i > 1) listState.scrollToItem(i - 1)
    }
    // 行の識別は「曲」で行う (並べ替えのあと番号が振り直されても、行が飛ばないように)
    val keys = run {
        val seen = HashMap<Long, Int>()
        order.map { e -> "${e.id}:${seen.merge(e.id, 1, Int::plus)}" }
    }
    Column(Modifier.fillMaxSize()) {
        Header("再生リスト  ${entries.size}曲")
        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 130.dp)) {
                itemsIndexed(order, key = { i, _ -> keys.getOrNull(i) ?: i }) { idx, e ->
                    val sg = lib.byId[e.id]
                    val isCur = e.v == state.curV
                    val isDrag = dragV == e.v
                    Column(
                        (if (isDrag) Modifier.zIndex(5f).graphicsLayer { translationY = dragOffset } else Modifier.animateItem())
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .background(
                                    when {
                                        isDrag -> androidx.compose.ui.graphics.SolidColor(Theme.wash(0.40f))
                                        isCur -> Brush.verticalGradient(listOf(Theme.wash(0.50f), Theme.wash(0.15f), Theme.wash(0.30f)))
                                        else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .clickable { pc.skipBy(idx - order.indexOfFirst { it.v == state.curV }) }
                                .padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Art(sg, 160, Modifier.size(56.dp))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sg?.title ?: "", color = Theme.ink, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text((sg?.artist ?: "") + " / " + (sg?.album ?: ""), color = Theme.ink.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!isCur) {
                                Box(
                                    Modifier.size(48.dp).clickable { pc.removeEntry(e.v) },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.Close, "外す", tint = Theme.ink, modifier = Modifier.size(24.dp)) }
                                Box(
                                    Modifier
                                        .size(width = 52.dp, height = 72.dp)
                                        .pointerInput(e.v) {
                                            fun finish() {
                                                val dv = dragV
                                                if (dv != null) {
                                                    val to = order.indexOfFirst { it.v == dv }
                                                    if (to in entries.indices && entries[to].v != dragFromV) pc.moveEntry(dragFromV, entries[to].v)
                                                }
                                                dragV = null
                                                dragOffset = 0f
                                            }
                                            detectDragGestures(
                                                onDragStart = {
                                                    dragFromV = e.v
                                                    dragV = e.v
                                                    dragOffset = 0f
                                                },
                                                onDragEnd = { finish() },
                                                onDragCancel = { finish() },
                                            ) { change, d ->
                                                change.consume()
                                                dragOffset += d.y
                                                val cur = order.indexOfFirst { it.v == dragV }
                                                if (cur < 0) return@detectDragGestures
                                                if (dragOffset > rowPx / 2 && cur < order.lastIndex) {
                                                    java.util.Collections.swap(order, cur, cur + 1)
                                                    dragOffset -= rowPx
                                                } else if (dragOffset < -rowPx / 2 && cur > 0) {
                                                    java.util.Collections.swap(order, cur, cur - 1)
                                                    dragOffset += rowPx
                                                }
                                                // 端に近づいたら自動でスクロール
                                                val info = listState.layoutInfo
                                                val row = info.visibleItemsInfo.firstOrNull { x -> x.key == dragV }
                                                if (row != null) {
                                                    val y = row.offset + dragOffset + rowPx / 2f
                                                    val h = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                                                    val step = when {
                                                        y < rowPx * 0.8f -> -24f
                                                        y > h - rowPx * 1.2f -> 24f
                                                        else -> 0f
                                                    }
                                                    if (step != 0f) {
                                                        // 実際に動いた分だけ指に合わせる (端で止まったときに行が飛ばないように)
                                                        val moved = listState.dispatchRawDelta(step)
                                                        dragOffset += moved
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.DragHandle, "並べ替え", tint = Theme.ink, modifier = Modifier.size(28.dp)) }
                            } else {
                                Spacer(Modifier.width(100.dp))
                            }
                        }
                        HorizontalDivider(color = Theme.wash(0.15f))
                    }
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
                if (i == selected) Text("✓", color = Theme.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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


// ---------------------------------------------------------------- 一覧のスライダー / 設定 / プレイリスト

/** スクロールバー代わりのスライダー付きリスト。右端のつまみを動かして一気に移動できる。 */
@Composable
private fun VitaList(heads: List<String>? = null, content: LazyListScope.() -> Unit) {
    val state = rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 130.dp), content = content)
        ListSlider(state, heads, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun ListSlider(state: androidx.compose.foundation.lazy.LazyListState, heads: List<String>?, modifier: Modifier = Modifier) {
    val info = state.layoutInfo
    val items = info.visibleItemsInfo
    val total = info.totalItemsCount
    if (items.isEmpty() || total == 0) return
    // ピクセル単位で位置を出すので、項目が少なくてもバーが滑らかに動く
    val avg = items.sumOf { it.size }.toFloat() / items.size
    val viewH = (info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding).toFloat()
    val maxScroll = total * avg - viewH
    if (maxScroll <= 1f) return
    val scrolled = state.firstVisibleItemIndex * avg + state.firstVisibleItemScrollOffset
    val curScrolled by rememberUpdatedState(scrolled)
    val curMax by rememberUpdatedState(maxScroll)

    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    val active = dragging || state.isScrollInProgress
    val alpha by animateFloatAsState(if (active) 1f else 0.35f, tween(250), label = "sliderA")
    val frac = if (dragging) dragFrac else (scrolled / maxScroll).coerceIn(0f, 1f)

    fun moveTo(y: Float, h: Float, start: Boolean) {
        val f = (y / h).coerceIn(0f, 1f)
        dragFrac = f
        if (start) dragPos = curScrolled
        val target = f * curMax
        val consumed = state.dispatchRawDelta(target - dragPos)
        dragPos += consumed
    }

    val headIdx = if (dragging) (frac * (total - 1)).roundToInt() else state.firstVisibleItemIndex
    val head = if (!UiSettings.indexBubble) null else heads?.getOrNull(headIdx.coerceIn(0, (heads.size - 1).coerceAtLeast(0)))
    val bubbleA by animateFloatAsState(if (dragging && head != null) 1f else 0f, tween(200), label = "bubbleA")
    Box(
        modifier
            .fillMaxHeight()
            .width(30.dp)
            .padding(vertical = 10.dp)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    dragging = true
                    moveTo(o.y, size.height.toFloat(), true)
                    dragging = false
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o ->
                        dragging = true
                        moveTo(o.y, size.height.toFloat(), true)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { c, _ ->
                    c.consume()
                    moveTo(c.position.y, size.height.toFloat(), false)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }) {
            val tw = if (active) 8.dp.toPx() else 5.dp.toPx()
            val th = 46.dp.toPx()
            val cx = size.width - 8.dp.toPx()
            // 細い溝
            drawRoundRect(
                Color(0x33FFFFFF),
                topLeft = Offset(cx - 1.dp.toPx(), 0f),
                size = Size(2.dp.toPx(), size.height),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
            val ty = frac * (size.height - th)
            blurRect(Color(0x88FFFFFF), cx - tw / 2f, ty, tw, th, tw / 2f, 6.dp.toPx())
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xF2FFFFFF), Color(0xAAE6C8FF)), startY = ty, endY = ty + th),
                topLeft = Offset(cx - tw / 2f, ty),
                size = Size(tw, th),
                cornerRadius = CornerRadius(tw / 2f),
            )
        }
    }
    if (head != null && bubbleA > 0.01f) {
        // つまみの左に、いまの見出し文字 (A〜Z / あ〜ん) を大きく出す
        BoxWithConstraints(modifier.fillMaxHeight().width(30.dp).padding(vertical = 10.dp)) {
            val th = 46.dp
            val y = (maxHeight - th) * frac
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .requiredSize(60.dp)
                    .offset(x = (-44).dp, y = y + (th - 60.dp) / 2)
                    .graphicsLayer { this.alpha = bubbleA }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(Theme.glass().let { listOf(it.first.copy(alpha = 0.9f), it.second.copy(alpha = 0.9f)) }))
                    .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(head, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExcludeScreen(raw: List<Song>, onEdit: (List<Song>) -> Unit) {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val ver = ExcludeStore.version
    val folders = remember(raw) { raw.groupBy { it.folder }.toSortedMap() }
    val excludedIds = ExcludeStore.excludedSongIds()
    val songs = remember(raw, excludedIds) { raw.filter { it.id in excludedIds } }
    Column(Modifier.fillMaxSize()) {
        Header("ライブラリから外す")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("オフにしたフォルダの曲は、一覧に出なくなります (ファイルは消えません)", color = Theme.ink.copy(alpha = 0.75f), fontSize = 13.sp)
            SectionTitle("フォルダ")
            for ((f, list) in folders) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SettingSwitch("${f.ifBlank { "(ルート)" }}  ${list.size}曲", !ExcludeStore.folderExcluded(f)) { on ->
                            ExcludeStore.setFolder(f, !on)
                        }
                    }
                    Text("編集", color = Lime, fontSize = 15.sp, modifier = Modifier.clickable { onEdit(list) }.padding(10.dp))
                }
            }
            SectionTitle("個別に外した曲")
            if (songs.isEmpty()) {
                Text("なし (曲を長押し → ライブラリから外す)", color = Theme.ink.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
            }
            for (s in songs) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, color = Theme.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(s.artist, color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("戻す", color = Lime, fontSize = 15.sp, modifier = Modifier.clickable { ExcludeStore.setSongs(listOf(s.id), false) }.padding(10.dp))
                }
            }
        }
    }
}

@Composable
private fun PickDialog(title: String, options: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var q by remember { mutableStateOf("") }
    val shown = remember(q, options) { if (q.isBlank()) options else options.filter { it.contains(q, ignoreCase = true) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true, placeholder = { Text("絞り込み") })
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it }) { o ->
                        Text(
                            o, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().clickable { onPick(o); onDismiss() }.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}

@Composable
private fun TagField(
    label: String, value: String, placeholder: String,
    buttons: List<Pair<String, () -> Unit>> = emptyList(), onChange: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(label, color = Theme.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        androidx.compose.material3.TextField(
            value = value, onValueChange = onChange, singleLine = true,
            placeholder = { Text(placeholder) },
            shape = RoundedCornerShape(14.dp),
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = Theme.ink, unfocusedContainerColor = Theme.ink,
                focusedTextColor = Color.Black, unfocusedTextColor = Color.Black,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                cursorColor = Color(0xFF5A22A8),
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        if (buttons.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                for ((t, f) in buttons) {
                    Text(
                        t, color = Theme.ink, fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Theme.wash(0.40f)).clickable { f() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/** タグ編集。複数の曲を選んだときは、値が揃っている項目だけ初期表示し、書き換えた項目だけ全曲に反映する。 */
@Composable
private fun TagEditScreen(
    songs: List<Song>, all: List<Song>,
    picker: (String, List<String>, (String) -> Unit) -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val single = songs.size == 1
    fun common(f: (Song) -> String): String = songs.map(f).distinct().let { if (it.size == 1) it[0] else "" }
    val init = remember(songs) {
        mapOf(
            "title" to common { it.title }, "artist" to common { it.artist }, "album" to common { it.album },
            "albumArtist" to common { it.albumArtist }, "genre" to common { it.genre },
            "year" to common { if (it.year > 0) it.year.toString() else "" },
            "track" to common { if (it.trackNo > 0) it.trackNo.toString() else "" },
            "disc" to common { if (it.discNo > 0) it.discNo.toString() else "" },
            "titleSort" to common { it.sortTitle }, "artistSort" to common { it.sortArtist },
            "albumArtistSort" to common { it.sortAlbumArtist }, "albumSort" to common { it.sortAlbum },
            "cover" to "",
        )
    }
    val tctx = LocalContext.current
    val tscope = rememberCoroutineScope()
    var coverStamp by remember { mutableIntStateOf(0) }
    var coverNet by remember { mutableStateOf(false) }
    val vals = remember(songs) { mutableStateMapOf<String, String>().apply { putAll(init) } }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) tscope.launch {
            val f = ArtistPhotos.coverFromUri(tctx, uri)
            if (f != null) { vals["cover"] = f.path; coverStamp++ }
            else android.widget.Toast.makeText(tctx, "画像を読み込めませんでした", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    if (coverNet) {
        CoverNetDialog(
            query = songs.first().let { it.album + " " + it.group },
            onDismiss = { coverNet = false },
        ) { url ->
            tscope.launch {
                val f = ArtistPhotos.coverFromUrl(tctx, url)
                if (f != null) { vals["cover"] = f.path; coverStamp++ }
                else android.widget.Toast.makeText(tctx, "画像を取得できませんでした", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    val singleOnly = setOf("title", "track", "titleSort")
    val changes = init.keys.filter { (single || it !in singleOnly) && vals[it] != init[it] }
        .associateWith { vals[it].orEmpty() }
    val ph = if (single) "" else "(変更しない / 複数の値)"
    Column(Modifier.fillMaxSize()) {
        Header(if (single) "タグ編集" else "タグ一括編集 (${songs.size}曲)")
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.Center) {
            Text(
                if (changes.isEmpty()) "保存" else "保存 (${changes.size}項目)",
                color = if (changes.isEmpty()) Theme.ink.copy(alpha = 0.4f) else Theme.ink,
                fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (changes.isEmpty()) Theme.wash(0.13f) else Color(0xAA7A44C8))
                    .clickable(enabled = changes.isNotEmpty()) { onSave(changes) }
                    .padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 130.dp),
        ) {
            Text("保存すると音楽ファイルのタグを書き換えます (大事なファイルはバックアップを)", color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            SectionTitle("ジャケット")
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val picked = vals["cover"].orEmpty()
                val pbmp = remember(picked, coverStamp) { if (picked.isBlank()) null else android.graphics.BitmapFactory.decodeFile(picked) }
                if (pbmp != null) {
                    Image(bitmap = pbmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp).clip(RoundedCornerShape(6.dp)))
                } else {
                    Art(songs.first(), 300, Modifier.size(96.dp).clip(RoundedCornerShape(6.dp)))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((label, act) in listOf<Pair<String, () -> Unit>>(
                        "端末の画像から選ぶ" to { coverPicker.launch(arrayOf("image/*")) },
                        "ネットで探す" to { coverNet = true },
                    )) {
                        Text(label, color = Theme.ink, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(50)).background(Theme.wash(0.20f)).clickable { act() }.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                    if (picked.isNotBlank()) Text("選び直しをやめる", color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.clickable { vals["cover"] = "" }.padding(4.dp))
                }
            }
            if (!single) Text("複数の曲を選んでいるので、すべての曲のジャケットが置き換わります", color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp)
            if (single) TagField("タイトル", vals["title"].orEmpty(), ph) { vals["title"] = it }
            TagField(
                "アーティスト", vals["artist"].orEmpty(), ph,
                listOf("リスト" to {
                    picker("アーティスト", all.map { it.artist }.distinct().sorted()) { n ->
                        vals["artist"] = n
                        all.firstOrNull { it.artist == n && it.sortArtist.isNotBlank() }?.let { vals["artistSort"] = it.sortArtist }
                    }
                }),
            ) { vals["artist"] = it }
            TagField(
                "アルバム", vals["album"].orEmpty(), ph,
                (if (single) listOf("曲名セット" to { vals["album"] = vals["title"].orEmpty() }) else emptyList()) +
                    listOf("リスト" to {
                        picker("アルバム (選ぶとアルバムアーティストなども引き継ぎます)", all.map { it.album }.distinct().sorted()) { n ->
                            vals["album"] = n
                            all.firstOrNull { it.album == n }?.let { r ->
                                vals["albumArtist"] = r.albumArtist
                                vals["albumSort"] = r.sortAlbum
                                vals["albumArtistSort"] = r.sortAlbumArtist
                                if (r.year > 0) vals["year"] = r.year.toString()
                                if (r.genre.isNotBlank()) vals["genre"] = r.genre
                            }
                        }
                    }),
            ) { vals["album"] = it }
            TagField(
                "アルバムアーティスト", vals["albumArtist"].orEmpty(), ph,
                listOf(
                    "同名セット" to { vals["albumArtist"] = vals["artist"].orEmpty() },
                    "リスト" to {
                        picker("アルバムアーティスト", all.map { it.albumArtist }.filter { it.isNotBlank() }.distinct().sorted()) { n ->
                            vals["albumArtist"] = n
                            all.firstOrNull { it.albumArtist == n && it.sortAlbumArtist.isNotBlank() }?.let { vals["albumArtistSort"] = it.sortAlbumArtist }
                        }
                    },
                ),
            ) { vals["albumArtist"] = it }
            TagField(
                "ジャンル", vals["genre"].orEmpty(), ph,
                listOf("リスト" to { picker("ジャンル", all.map { it.genre }.filter { it.isNotBlank() }.distinct().sorted()) { vals["genre"] = it } }),
            ) { vals["genre"] = it }
            TagField("年", vals["year"].orEmpty(), ph) { vals["year"] = it.filter(Char::isDigit).take(4) }
            if (single) TagField("トラック番号", vals["track"].orEmpty(), ph) { vals["track"] = it.filter(Char::isDigit).take(3) }
            TagField("ディスク番号", vals["disc"].orEmpty(), ph) { vals["disc"] = it.filter(Char::isDigit).take(2) }
            SectionTitle("読み (並び順に使う。カタカナ推奨)")
            if (single) TagField("タイトルの読み", vals["titleSort"].orEmpty(), ph) { vals["titleSort"] = it }
            TagField("アーティストの読み", vals["artistSort"].orEmpty(), ph) { vals["artistSort"] = it }
            TagField("アルバムアーティストの読み", vals["albumArtistSort"].orEmpty(), ph) { vals["albumArtistSort"] = it }
            TagField("アルバムの読み", vals["albumSort"].orEmpty(), ph) { vals["albumSort"] = it }
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = (-26).dp, y = 20.dp)
            .size(92.dp)
            .dropButton(46.dp, true, null, onClick),
    ) {
        Icon(
            Icons.Filled.Settings, null, tint = Color.White,
            modifier = Modifier.align(Alignment.Center).offset(x = 13.dp, y = (-9).dp).size(32.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Theme.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 2.dp))
    HorizontalDivider(color = Theme.wash(0.25f))
}

/** 「名前 (説明)」の形の文字を、名前と説明に分ける。説明は i マークのポップアップに出す。 */
private val InfoSplit = Regex("^(.*?)\\s*[（(](.+)[）)]\\s*$")
private fun splitInfo(label: String): Pair<String, String?> =
    InfoSplit.find(label)?.let { it.groupValues[1] to it.groupValues[2] } ?: (label to null)

@Composable
private fun InfoIcon(title: String, text: String) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier
            .padding(start = 8.dp)
            .size(22.dp)
            .clip(CircleShape)
            .border(1.dp, Theme.ink.copy(alpha = 0.55f), CircleShape)
            .clickable { open = true },
        contentAlignment = Alignment.Center,
    ) { Text("i", color = Theme.ink.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Bold) }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title, fontSize = 17.sp) },
            text = { Text(text, fontSize = 15.sp) },
            confirmButton = { TextButton(onClick = { open = false }) { Text("閉じる") } },
        )
    }
}

/** 名前のあとに、説明がある場合だけ i マークを付ける。 */
@Composable
private fun LabelWithInfo(raw: String, modifier: Modifier = Modifier, info: String? = null) {
    val (name, paren) = splitInfo(raw)
    val tip = info ?: paren
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = Theme.ink, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
        if (tip != null) InfoIcon(name, tip)
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, text: String, info: String? = null, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            LabelWithInfo(label, Modifier.weight(1f), info)
            Spacer(Modifier.width(12.dp))
            Text(text, color = Theme.ink.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 1, softWrap = false)
        }
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Lime, activeTrackColor = Lime, inactiveTrackColor = Theme.wash(0.27f),
            ),
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, info: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        LabelWithInfo(label, Modifier.weight(1f), info)
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Theme.ink),
        )
    }
}

@Composable
private fun SwatchRow(label: String, colors: List<Pair<String, Int>>, selected: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Theme.ink, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((_, c) in colors) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(if (c == selected) 3.dp else 1.dp, if (c == selected) Theme.ink else Theme.wash(0.40f), CircleShape)
                        .clickable { onPick(c) }
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text, color = Theme.ink.copy(alpha = 0.65f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 20.dp, bottom = 2.dp),
    )
}

@Composable
private fun CategoryRow(title: String, sub: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp)) {
        Text(title + "  >", color = Theme.ink, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Text(sub, color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Theme.wash(0.19f))
    }
}

private val ThemePresets = listOf(
    "パープル" to 0xFFA83DE0.toInt(), "ブルー" to 0xFF3D7BE0.toInt(), "スカイ" to 0xFF3DB8E0.toInt(),
    "ティール" to 0xFF2EC4B6.toInt(), "グリーン" to 0xFF4CC25A.toInt(), "ライム" to 0xFF9BCB2E.toInt(),
    "イエロー" to 0xFFE0C23D.toInt(), "オレンジ" to 0xFFE08A3D.toInt(), "レッド" to 0xFFE0453D.toInt(),
    "ピンク" to 0xFFE03D9B.toInt(), "ローズ" to 0xFFD05A7A.toInt(), "グレー" to 0xFF808090.toInt(),
)

@Composable
private fun ColorPickerBlock(title: String, color: Int, noneLabel: String, onChange: (Int) -> Unit) {
    val hsv = remember(color) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(if (color == 0) 0xFFA83DE0.toInt() else color, it) }
    }
    fun set(h: Float, s: Float, v: Float) = onChange(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
    run {
        val (nm, tip) = splitInfo(title)
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nm, color = Theme.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (tip != null) InfoIcon(nm, tip)
        }
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(if (color == 0) Lime else Theme.wash(0.20f))
                .clickable { onChange(0) }.padding(horizontal = 14.dp, vertical = 8.dp)
        ) { Text(noneLabel, color = if (color == 0) Color(0xFF2A1060) else Theme.ink, fontSize = 14.sp) }
        for ((_, c) in ThemePresets) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                    .border(if (color == c) 3.dp else 1.dp, if (color == c) Theme.ink else Theme.wash(0.40f), CircleShape)
                    .clickable { onChange(c) }
            )
        }
    }
    SettingSlider("色相", hsv[0], 0f..360f, "${hsv[0].roundToInt()}°") { set(it, hsv[1], hsv[2]) }
    SettingSlider("鮮やかさ", hsv[1], 0.15f..1f, "${(hsv[1] * 100).roundToInt()}%") { set(hsv[0], it, hsv[2]) }
    SettingSlider("明るさ", hsv[2], 0.35f..1f, "${(hsv[2] * 100).roundToInt()}%") { set(hsv[0], hsv[1], it) }
}

@Composable
private fun SettingsScreen(pc: PlayerController, section: String?, onOpen: (String, String) -> Unit, onExclude: () -> Unit) {
    val sleepAt by pc.sleepAt.collectAsState()
    var sleepSel by remember { mutableIntStateOf(0) }
    val sctx = LocalContext.current
    val sscope = rememberCoroutineScope()
    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) sscope.launch {
            val ok = withContext(Dispatchers.IO) { BgImage.import(sctx, uri) }
            android.widget.Toast.makeText(sctx, if (ok) "背景画像を設定しました" else "画像を読み込めませんでした", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) sscope.launch {
            val nm = try {
                sctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            } catch (e: Throwable) { null } ?: "選んだフォント"
            val ok = withContext(Dispatchers.IO) { AppFont.import(sctx, uri, nm) }
            android.widget.Toast.makeText(sctx, if (ok) "フォントを設定しました" else "フォントを読み込めませんでした (ttf / otf を選んでください)", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(section) { if (section == "usb") UsbDac.refreshStatus(sctx) }
    val titles = mapOf(
        "usb" to "USB出力 (DAC Direct・Bit-perfect)", "font" to "フォント", "theme" to "テーマカラー", "bgimage" to "背景画像", "glass" to "ガラスの質感", "player" to "再生画面の動作",
        "playerbg" to "再生画面の背景", "lamp" to "ジャケットの光", "neon" to "ネオン", "water" to "水面と波", "layout" to "ジャケットの配置", "sleep" to "スリープタイマー", "library" to "ライブラリ",
        "update" to "アップデート", "launch" to "起動アニメーション",
    )
    Column(Modifier.fillMaxSize()) {
        Header(if (section == null) "設定" else titles[section] ?: "設定")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (section) {
                null -> {
                    GroupHeader("見た目")
                    CategoryRow("テーマカラー", "メインカラー・背景の色") { onOpen("theme", "テーマカラー") }
                    CategoryRow("背景画像", "好きな画像を背景に") { onOpen("bgimage", "背景画像") }
                    CategoryRow("ガラスの質感", "ボタンの透明度・屈折・色") { onOpen("glass", "ガラスの質感") }
                    CategoryRow("フォント", if (AppFont.family != null) "使用中: ${AppFont.name}" else "好きなフォントファイルを選んで使う") { onOpen("font", "フォント") }
                    GroupHeader("再生画面")
                    CategoryRow("再生画面の動作", "画面の点灯・曲送りなど") { onOpen("player", "再生画面の動作") }
                    CategoryRow("ジャケットの配置", "大きさ・位置・角度・奥行き") { onOpen("layout", "ジャケットの配置") }
                    CategoryRow("再生画面の背景", "ジャケットの色が動く背景") { onOpen("playerbg", "再生画面の背景") }
                    GroupHeader("最小化したジャケットの演出")
                    CategoryRow("ジャケットの光", "再生中の発光・停止中の明るさ") { onOpen("lamp", "ジャケットの光") }
                    CategoryRow("ネオン", "ジャケットのふちの発光") { onOpen("neon", "ネオン") }
                    CategoryRow("水面と波", "海のような水面・波・映り込み") { onOpen("water", "水面と波") }
                    GroupHeader("ライブラリ・便利機能")
                    CategoryRow("ライブラリ", "外すフォルダ・曲、見出し文字") { onOpen("library", "ライブラリ") }
                    CategoryRow("スリープタイマー", "決めた時間で再生を止める") { onOpen("sleep", "スリープタイマー") }
                    GroupHeader("音")
                    CategoryRow("USB出力 (DAC Direct・Bit-perfect)", if (UiSettings.usbDirect) "DAC Direct: オン" else if (UiSettings.bitPerfect) "オン" else "USB DACへ音をそのまま送る") { onOpen("usb", "USB出力 (DAC Direct・Bit-perfect)") }
                    GroupHeader("アプリ")
                    CategoryRow("起動アニメーション", "起動時のめくる画面") { onOpen("launch", "起動アニメーション") }
                    CategoryRow("アップデート", "新しいバージョンを確認して入れる") { onOpen("update", "アップデート") }
                }
                "theme" -> {
                    Text("背景の色", color = Theme.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((label, m) in listOf("テーマカラー" to 0, "システムに合わせる (白/黒)" to 1, "常に黒" to 2, "常に白" to 3)) {
                            val sel = UiSettings.bgMode == m
                            Box(
                                Modifier.clip(RoundedCornerShape(50))
                                    .background(if (sel) Lime else Theme.wash(0.2f))
                                    .clickable { UiSettings.bgMode = m; UiSettings.save() }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) { Text(label, color = if (sel) Color(0xFF2A1060) else Theme.ink, fontSize = 14.sp) }
                        }
                    }
                    Text("白・黒にすると、テーマカラーのグラデーションは使いません (ボタンなどの色はテーマカラーのまま)。", color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp)
                    Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(Theme.brush()).border(1.dp, Theme.wash(0.40f), RoundedCornerShape(16.dp)))
                    ColorPickerBlock("メインカラー", UiSettings.themeColor, "初期") { UiSettings.themeColor = it; UiSettings.save() }
                    ColorPickerBlock("2色目 (下側のグラデーション。なければ自動)", UiSettings.themeColor2, "自動") { UiSettings.themeColor2 = it; UiSettings.save() }
                    Text("ボタンの本体やメニューの色もメインカラーに合わせて変わります。", color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                "bgimage" -> {
                    SettingSwitch("背景画像を使う", UiSettings.bgImageOn) {
                        if (it && !BgImage.exists(sctx)) imgPicker.launch(arrayOf("image/*"))
                        else { UiSettings.bgImageOn = it; UiSettings.save() }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "画像を選ぶ", color = Theme.ink, fontSize = 15.sp,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Theme.wash(0.27f))
                                .clickable { imgPicker.launch(arrayOf("image/*")) }.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                        if (BgImage.exists(sctx)) Text(
                            "画像を削除", color = Color(0xFFFFB0A8), fontSize = 15.sp,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Theme.wash(0.20f))
                                .clickable { BgImage.clear(sctx) }.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                    SettingSlider("ぼかし", UiSettings.bgImgBlur, 0f..40f, "${UiSettings.bgImgBlur.roundToInt()}") { UiSettings.bgImgBlur = it; UiSettings.save() }
                    SettingSlider("明るさ", UiSettings.bgImgBright, 0.2f..1.6f, "${(UiSettings.bgImgBright * 100).roundToInt()}%") { UiSettings.bgImgBright = it; UiSettings.save() }
                    SettingSlider("鮮やかさ", UiSettings.bgImgSat, 0f..2f, "${(UiSettings.bgImgSat * 100).roundToInt()}%") { UiSettings.bgImgSat = it; UiSettings.save() }
                    SettingSlider("テーマ色のかぶせ", UiSettings.bgImgTint, 0f..0.8f, "${(UiSettings.bgImgTint * 100).roundToInt()}%") { UiSettings.bgImgTint = it; UiSettings.save() }
                    SettingSwitch("再生画面でもこの画像を使う (オフならジャケット色の動く背景)", UiSettings.bgImgPlayer) { UiSettings.bgImgPlayer = it; UiSettings.save() }
                }
                "update" -> {
                    Text("今のバージョン: ver.${Updater.currentVersion(sctx)} (ビルド ${Updater.currentBuild(sctx)})", color = Theme.ink, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
                    val label = if (Updater.newBuild > 0) "ダウンロードしてインストール" else "更新を確認"
                    Text(
                        label, color = Theme.ink.copy(alpha = if (Updater.busy) 0.4f else 1f), fontSize = 15.sp,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Theme.wash(0.27f))
                            .clickable(enabled = !Updater.busy) {
                                if (Updater.newBuild > 0) Updater.downloadAndInstall(sctx) else Updater.check(sctx)
                            }.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                    Text(Updater.message, color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
                "library" -> {
            Text(
                "ライブラリから外すフォルダ・曲を選ぶ >",
                color = Theme.ink, fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth().clickable { onExclude() }.padding(vertical = 12.dp),
            )
            SettingSwitch("スクロールバーを触ったとき、見出し文字 (A〜Z・あ〜ん) を出す", UiSettings.indexBubble) { UiSettings.indexBubble = it; UiSettings.save() }
                }
                "glass" -> {
            SectionTitle("ガラスの質感")
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlossButton(Modifier.weight(1f), onClick = {}) { TransportIcon(Transport.Prev) }
                GlossButton(Modifier.weight(1f), onClick = {}) { TransportIcon(Transport.Play) }
                GlossButton(Modifier.weight(1f), onClick = {}) { TransportIcon(Transport.Next) }
            }
            SettingSlider("透明度 (大きいほど濃い)", UiSettings.opacity, 0f..1f, "${(UiSettings.opacity * 100).roundToInt()}%") {
                UiSettings.opacity = it; UiSettings.save()
            }
            SettingSlider("屈折 (光のにじみ)", UiSettings.refraction, 0f..1f, "${(UiSettings.refraction * 100).roundToInt()}%") {
                UiSettings.refraction = it; UiSettings.save()
            }
            SettingSlider("反射光の強さ", UiSettings.reflection, 0f..1f, "${(UiSettings.reflection * 100).roundToInt()}%") {
                UiSettings.reflection = it; UiSettings.save()
            }
            SettingSwitch("縁の光 (枠)", UiSettings.border) { UiSettings.border = it; UiSettings.save() }
            SwatchRow(
                "ボタンの色",
                listOf(
                    "パープル" to 0xFFC890F8.toInt(), "ブルー" to 0xFF78AEFF.toInt(), "ピンク" to 0xFFFF88CC.toInt(),
                    "グリーン" to 0xFF78E4A8.toInt(), "オレンジ" to 0xFFFFB868.toInt(), "ホワイト" to 0xFFFFFFFF.toInt(),
                ),
                UiSettings.tint,
            ) { UiSettings.tint = it; UiSettings.save() }
            SwatchRow(
                "反射光の色",
                listOf(
                    "ホワイト" to 0xFFFFFFFF.toInt(), "ブルー" to 0xFFB8E4FF.toInt(), "ピンク" to 0xFFFFC0EC.toInt(),
                    "ゴールド" to 0xFFFFE9A0.toInt(), "ミント" to 0xFFC0FFE0.toInt(),
                ),
                UiSettings.glow,
            ) { UiSettings.glow = it; UiSettings.save() }
            TextButton(onClick = { UiSettings.resetGlass() }) { Text("ガラスの設定を初期値に戻す", color = Lime) }

                }
                "player" -> {
            SectionTitle("デザイン")
            SettingSwitch("水のデザイン (オフで従来のVita風)", UiSettings.aqua) { UiSettings.aqua = it; UiSettings.save() }
            SectionTitle("再生画面")
            SettingSwitch("画面をつけたままにする", UiSettings.keepOn) { UiSettings.keepOn = it; UiSettings.save() }
            SettingSwitch("ジャケットの反射", UiSettings.reflect) { UiSettings.reflect = it; UiSettings.save() }
            SettingSwitch("前後のジャケットを表示", UiSettings.sides) { UiSettings.sides = it; UiSettings.save() }
            SettingSwitch("「前へ」で3秒以降は曲の頭に戻る", UiSettings.restartOnPrev) { UiSettings.restartOnPrev = it; UiSettings.save() }
            SettingSlider("スワイプ曲送りの勢い", UiSettings.fling, 0.3f..3f, String.format(Locale.US, "x%.1f", UiSettings.fling)) {
                UiSettings.fling = it; UiSettings.save()
            }
            SectionTitle("歌詞")
            SettingSlider("歌詞の文字の大きさ", UiSettings.lyricsScale, 0.7f..1.8f, "${(UiSettings.lyricsScale * 100).roundToInt()}%") {
                UiSettings.lyricsScale = it; UiSettings.save()
            }
                }
                "layout" -> {
            SectionTitle("ジャケットの配置")
            SettingSlider("正面のジャケットの大きさ", UiSettings.frontSize, 0.7f..1.5f, String.format(Locale.US, "x%.2f", UiSettings.frontSize)) {
                UiSettings.frontSize = it; UiSettings.save()
            }
            SettingSlider("シークバー・ボタンの縦位置 (プラスで下へ)", UiSettings.controlsY, -80f..160f, "${UiSettings.controlsY.roundToInt()}dp") {
                UiSettings.controlsY = it; UiSettings.save()
            }
            SettingSlider("最小化したジャケットの位置 左右 (プラスで右へ)", UiSettings.thumbDx, -250f..60f, "${UiSettings.thumbDx.roundToInt()}dp") {
                UiSettings.thumbDx = it; UiSettings.save()
            }
            SettingSlider("最小化したジャケットの位置 上下 (プラスで下へ)", UiSettings.thumbDy, -400f..60f, "${UiSettings.thumbDy.roundToInt()}dp") {
                UiSettings.thumbDy = it; UiSettings.save()
            }
            SettingSlider("遠近感の強さ (大きいほど奥行きが強い)", UiSettings.perspective, 0.3f..3f, String.format(Locale.US, "x%.1f", UiSettings.perspective)) {
                UiSettings.perspective = it; UiSettings.save()
            }
            SettingSlider("縦長・横長ジャケットの余白のぼかし (大きいほど強い)", UiSettings.artBlurLevel.toFloat(), 0f..10f, "${UiSettings.artBlurLevel}") {
                UiSettings.artBlurLevel = it.roundToInt(); UiSettings.save()
            }
            SettingSlider("最小化したジャケットの角度 (Y軸まわり・マイナスで逆向き)", UiSettings.thumbAngle, -45f..45f, "${UiSettings.thumbAngle.roundToInt()}°") {
                UiSettings.thumbAngle = it; UiSettings.save()
            }
                }
                "lamp" -> {
                    SettingSwitch("再生中、最小化したジャケットから光を漏らす", UiSettings.glowLeak) { UiSettings.glowLeak = it; UiSettings.save() }
                    SettingSlider("光の強さ", UiSettings.glowLeakStrength, 0.2f..2f, "${(UiSettings.glowLeakStrength * 100).roundToInt()}%", info = "ジャケットの周りに漏れる光の強さです。波のシミュレーションがオンのときは、ジャケット自身が光るので、この光は出ません。") {
                        UiSettings.glowLeakStrength = it; UiSettings.save()
                    }
                    SettingSlider("光の広がり", UiSettings.glowSpread, 0.5f..2.5f, "x${String.format(Locale.US, "%.1f", UiSettings.glowSpread)}") {
                        UiSettings.glowSpread = it; UiSettings.save()
                    }
                    SettingSlider("停止中の明るさ (0%で完全に消灯)", UiSettings.glowOff, 0f..0.5f, "${(UiSettings.glowOff * 100).roundToInt()}%") {
                        UiSettings.glowOff = it; UiSettings.save()
                    }
                    SettingSlider("揺れの速さ", UiSettings.glowSpeed, 0.2f..2.5f, "x${String.format(Locale.US, "%.1f", UiSettings.glowSpeed)}") {
                        UiSettings.glowSpeed = it; UiSettings.save()
                    }
                    SettingSwitch("なめらか優先 (60fps。オフで30fpsにして省電力)", UiSettings.smoothGlow) { UiSettings.smoothGlow = it; UiSettings.save() }
                }
                "neon" -> {
                    SettingSwitch("再生中、ジャケットのふちをネオンのように光らせる", UiSettings.neon) { UiSettings.neon = it; UiSettings.save() }
                    SettingSlider("ネオンの強さ", UiSettings.neonStrength, 0.2f..2f, "${(UiSettings.neonStrength * 100).roundToInt()}%") {
                        UiSettings.neonStrength = it; UiSettings.save()
                    }
                    SettingSlider("ネオンの広がり", UiSettings.neonSpread, 0.3f..2.5f, "x${String.format(Locale.US, "%.1f", UiSettings.neonSpread)}") {
                        UiSettings.neonSpread = it; UiSettings.save()
                    }
                }
                "water" -> {
                    SettingSwitch("水面を描く (ウユニ塩湖風の光だまりと映り込み)", UiSettings.glowFloor) { UiSettings.glowFloor = it; UiSettings.save() }
                    SettingSwitch("波のシミュレーションで描く (Android 13以上。重い端末はオフ)", UiSettings.waterSim) { UiSettings.waterSim = it; UiSettings.save() }
                    SectionTitle("波")
                    SettingSlider("波の高さ", UiSettings.waveAmp, 0f..3f, "x${String.format(Locale.US, "%.1f", UiSettings.waveAmp)}") {
                        UiSettings.waveAmp = it; UiSettings.save()
                    }
                    SettingSlider("波の速さ", UiSettings.waveSpeed, 0.1f..3f, "x${String.format(Locale.US, "%.1f", UiSettings.waveSpeed)}") {
                        UiSettings.waveSpeed = it; UiSettings.save()
                    }
                    SettingSlider("波の細かさ (大きいほど細かい)", UiSettings.waveScale, 0.4f..10f, "x${String.format(Locale.US, "%.1f", UiSettings.waveScale)}") {
                        UiSettings.waveScale = it; UiSettings.save()
                    }
                    SectionTitle("反射した地面側の光")
                    SettingSlider("光の強さ", UiSettings.floorStrength, 0.2f..2f, "${(UiSettings.floorStrength * 100).roundToInt()}%") {
                        UiSettings.floorStrength = it; UiSettings.save()
                    }
                    SettingSlider("光の広がり", UiSettings.floorSpread, 0.5f..2.5f, "x${String.format(Locale.US, "%.1f", UiSettings.floorSpread)}") {
                        UiSettings.floorSpread = it; UiSettings.save()
                    }
                }
                "playerbg" -> {
            SectionTitle("再生画面の背景")
            SettingSwitch("ジャケットの色がゆっくり動く背景", UiSettings.bgAnim) { UiSettings.bgAnim = it; UiSettings.save() }
            SettingSlider("動きの速さ", UiSettings.bgSpeed, 0.2f..3f, String.format(Locale.US, "x%.1f", UiSettings.bgSpeed)) {
                UiSettings.bgSpeed = it; UiSettings.save()
            }
            SettingSlider("背景の明るさ", UiSettings.bgBright, 0.5f..1.5f, "${(UiSettings.bgBright * 100).roundToInt()}%") {
                UiSettings.bgBright = it; UiSettings.save()
            }

                }
                "usb" -> {
                    SettingSwitch("USB DAC Direct (Android のオーディオを通さず、DAC・イヤホン変換アダプタへ音を直接送ります。音量変更やレート変換が一切入りません。使っている間は、ほかのアプリの音は USB 機器から鳴りません)", UiSettings.usbDirect) {
                        UsbDac.setDirect(sctx, it)
                    }
                    if (UiSettings.usbDirect) {
                        if (UsbDac.status.isNotEmpty()) Text(UsbDac.status, color = Theme.ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(Lime)
                                .clickable { UsbDac.requestPermission(sctx) }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) { Text("許可を求める / 状態を更新", color = Color(0xFF2A1060), fontSize = 14.sp) }
                        Text("DAC Directのあいだは、イコライザーは効きません。アプリが前面になく止まっているときは、約5秒で機器を Android に返します (戻ると自動で再接続します)。", color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
                    }
                    SettingSwitch("Bit-perfect出力 (USB DAC・イヤホン変換アダプタにつないだときだけ有効。Android 14 以降。音量やレート変換などの処理をせず、曲のデータをそのまま送ります。この間はイコライザーは効きません)", UiSettings.bitPerfect) {
                        UiSettings.bitPerfect = it; UiSettings.save(); BitPerfect.reapply(sctx)
                    }
                    if (BitPerfect.status.isNotEmpty()) Text(BitPerfect.status, color = Theme.ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
                    SettingSlider("アプリの音量 (USB DAC Direct・Bit-perfectのときは、本体の音量が効かないので、ここで調整します。0dB が最大で、そのまま DAC へ送ります。小さくするほど、データを小さく計算して送ります。最初は小さめにして、少しずつ上げてください)", UiSettings.appVolume, 0f..1f, UiSettings.volumeLabel()) {
                        UiSettings.appVolume = it; UiSettings.save()
                    }
                    Text("ほかのアプリの音は、Bit-perfectの間、USB 機器からは鳴らないことがあります。通知音なども同じです。", color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                "font" -> {
                    Text(if (AppFont.family != null) "使用中のフォント: ${AppFont.name}" else "今は標準のフォントです。", color = Theme.ink, fontSize = 15.sp)
                    Text("春夏秋冬 あいうえお ABC abc 123 ♪", color = Theme.ink, fontSize = 22.sp, modifier = Modifier.padding(vertical = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(Lime)
                                .clickable { fontPicker.launch(arrayOf("*/*")) }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) { Text("フォントファイルを選ぶ", color = Color(0xFF2A1060), fontSize = 14.sp) }
                        if (AppFont.family != null) {
                            Box(
                                Modifier.clip(RoundedCornerShape(50)).background(Theme.wash(0.20f))
                                    .clickable { AppFont.clear(sctx) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) { Text("標準に戻す", color = Theme.ink, fontSize = 14.sp) }
                        }
                    }
                    Text("端末にある ttf / otf のフォントを選べます。選んだフォントは、このアプリの中にコピーして使います (アプリには同梱しません)。", color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
                "launch" -> {
                    SettingSwitch("起動時に、右上からめくるロック画面を出す", UiSettings.lockAnim) { UiSettings.lockAnim = it; UiSettings.save() }
                    SettingSlider("自動でめくれるまでの最短時間 (準備が遅いときは、それ以上かかります)", UiSettings.lockWait, 0f..5f, "${String.format(Locale.US, "%.1f", UiSettings.lockWait)}秒") {
                        UiSettings.lockWait = it; UiSettings.save()
                    }
                    Text("隠し機能: めくれる前に画面を5回タップすると、自動でめくれなくなり、右上の角をつまんで自分でめくれます。", color = Theme.ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                "sleep" -> {
            SectionTitle("スリープタイマー")
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, min) in listOf("オフ" to 0, "15分" to 15, "30分" to 30, "60分" to 60, "90分" to 90)) {
                    val sel = sleepSel == min
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) Lime else Theme.wash(0.20f))
                            .clickable {
                                sleepSel = min
                                pc.setSleepTimer(min)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) { Text(label, color = if (sel) Color(0xFF2A1060) else Theme.ink, fontSize = 14.sp) }
                }
            }
            if (sleepAt > 0L) {
                val fmtT = java.text.SimpleDateFormat("HH:mm", Locale.JAPAN).format(java.util.Date(sleepAt))
                Text("$fmtT に再生を止めます", color = Theme.ink.copy(alpha = 0.85f), fontSize = 13.sp)
            }
                }
            }
        }
    }
}

@Composable
private fun PlaylistsScreen(lib: Library, onOpen: (Playlist) -> Unit, onNew: () -> Unit, onLong: (Playlist) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header("プレイリスト")
        VitaList {
            item(key = "new") {
                VitaRow("新しいプレイリスト", null, index = 0, onClick = onNew) { MenuIcon(Icons.Filled.PlaylistAdd) }
            }
            itemsIndexed(PlaylistStore.lists, key = { _, p -> p.id }) { i, p ->
                val first = p.songIds.firstNotNullOfOrNull { lib.byId[it] }
                VitaRow(
                    p.name, "${p.songIds.count { it in lib.byId }} 曲", index = i + 1,
                    onLongClick = { onLong(p) }, onClick = { onOpen(p) },
                ) {
                    if (first != null) Art(first, 160, Modifier.size(56.dp)) else MenuIcon(Icons.Filled.QueueMusic)
                }
            }
        }
    }
}

@Composable
private fun ChoiceDialog(title: String, options: List<Pair<String, () -> Unit>>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for ((label, action) in options) {
                    TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                        Text(label, modifier = Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
    )
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onOk(text); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
    )
}

// ---------------------------------------------------------------- 再生画面の動く背景

private val DefaultPalette = listOf(
    Color(0xFF4A1A8C), Color(0xFF7A2AA8), Color(0xFF5A2A9C), Color(0xFF8A3AB0), Color(0xFF3A1470),
)

/** ジャケットから、目立つ色を4色と土台の暗い色を取り出す (色相ごとに集計して、鮮やかな色を優先)。 */
private fun artPalette(b: Bitmap): List<Color> {
    val sm = Bitmap.createScaledBitmap(b, 24, 24, true)
    val hsv = FloatArray(3)
    val w = FloatArray(13)
    val rs = FloatArray(13)
    val gs = FloatArray(13)
    val bs = FloatArray(13)
    var tr = 0f; var tg = 0f; var tb = 0f
    for (y in 0 until 24) for (x in 0 until 24) {
        val px = sm.getPixel(x, y)
        android.graphics.Color.colorToHSV(px, hsv)
        val r = android.graphics.Color.red(px) / 255f
        val g = android.graphics.Color.green(px) / 255f
        val bl = android.graphics.Color.blue(px) / 255f
        tr += r; tg += g; tb += bl
        val bin = if (hsv[1] < 0.15f) 12 else ((hsv[0] / 30f).toInt() % 12)
        val wt = (0.25f + hsv[1]) * (0.3f + hsv[2])
        w[bin] += wt; rs[bin] += r * wt; gs[bin] += g * wt; bs[bin] += bl * wt
    }
    val order = (0 until 13).filter { w[it] > 0f }.sortedByDescending { w[it] }
    fun tone(r: Float, g: Float, bl: Float, neutral: Boolean): Color {
        android.graphics.Color.colorToHSV(android.graphics.Color.rgb((r * 255).toInt(), (g * 255).toInt(), (bl * 255).toInt()), hsv)
        if (!neutral) hsv[1] = (hsv[1] * 1.1f).coerceIn(0.35f, 0.95f)
        hsv[2] = (hsv[2] * 0.85f).coerceIn(0.30f, 0.75f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
    val cols = order.take(4).map { tone(rs[it] / w[it], gs[it] / w[it], bs[it] / w[it], it == 12) }.toMutableList()
    val n = 24f * 24f
    android.graphics.Color.colorToHSV(android.graphics.Color.rgb((tr / n * 255).toInt(), (tg / n * 255).toInt(), (tb / n * 255).toInt()), hsv)
    hsv[2] = (hsv[2] * 0.40f).coerceIn(0.10f, 0.35f)
    val base = Color(android.graphics.Color.HSVToColor(hsv))
    while (cols.size < 4) cols += (cols.lastOrNull() ?: base)
    return cols + base
}

private fun Color.scaled(k: Float) = Color((red * k).coerceIn(0f, 1f), (green * k).coerceIn(0f, 1f), (blue * k).coerceIn(0f, 1f), alpha)

/** 曲ごとの代表色の記憶。先に計算しておけば、最小化の瞬間に別の色が出ない。 */
private object PaletteCache {
    private val map = HashMap<Long, List<Color>>()
    @Synchronized fun get(id: Long?): List<Color>? = if (id == null) null else map[id]
    @Synchronized fun put(id: Long, c: List<Color>) { map[id] = c }
}

/** 波の高さから映り込みと光のきらめきを計算する水面 (AGSL シェーダー。Android 13 以上)。 */
private class WaterSim {
    private val shader = android.graphics.RuntimeShader(
        """
        uniform shader img;
        uniform shader img2;
        uniform float mixT;
        uniform float avail;
        uniform float horizonY;
        uniform float2 imgSize;
        uniform float time;
        uniform float2 origin;
        uniform float side;
        uniform float amp;
        uniform float scl;
        uniform float strength;
        uniform float spread;
        uniform float3 c0;

        float hash(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float noise(float2 p) {
            float2 i = floor(p);
            float2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
                       mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x), f.y);
        }

        // 大きなうねり (水面の起伏そのもの)。x = 高さ (-1〜1), yz = 傾き
        float3 swell(float dx, float z) {
            float2 q = float2(dx * z * 6.0, z * 30.0) * 0.6;
            float2 k0 = float2(0.5, 1.2);  float a0 = 1.00;
            float2 k1 = float2(-1.1, 1.9); float a1 = 0.60;
            float2 k2 = float2(1.8, 2.9);  float a2 = 0.35;
            float2 k3 = float2(-2.6, 4.6); float a3 = 0.18;
            float p0 = dot(k0, q) - time * 1.25;
            float p1 = dot(k1, q) - time * 1.63 + 1.7;
            float p2 = dot(k2, q) - time * 2.03 + 3.1;
            float p3 = dot(k3, q) - time * 2.53 + 4.4;
            float h = (a0 * sin(p0) + a1 * sin(p1) + a2 * sin(p2) + a3 * sin(p3)) / 2.13;
            float2 g = a0 * k0 * cos(p0) + a1 * k1 * cos(p1) + a2 * k2 * cos(p2) + a3 * k3 * cos(p3);
            return float3(h, g);
        }

        half4 main(float2 fc) {
            // 水面はジャケットより上から始まる。ジャケットが海に浮かんでいて、足元 (origin.y) が水に触れている
            float dh = fc.y - horizonY;
            if (dh < 0.0) return half4(0.0);
            float drc = fc.y - origin.y;
            float dr = max(drc, 0.0);
            // 画面の下までの余白が狭いときは、海の奥行きをその余白に収まるよう縦に縮めて見せる
            float kv = clamp(side * 1.5 / max(avail, 1.0), 1.0, 5.0);
            float d = dr * kv;
            float lift = smoothstep(-side * 0.5, 0.0, drc);
            float dx = (fc.x - origin.x) / side;
            float hover = side * 0.16;

            // 立体の水面: 波の高さのぶんだけ面が持ち上がり、手前の波が奥を隠す。
            // 見ている画素に最初に重なる点を、手前から奥へ順に探す
            float e = min(0.06 * amp, 0.2);
            float pd = dh + side * 0.15;
            float nearD = pd / (1.0 - e);
            float farD = pd / (1.0 + e);
            float prevD = nearD;
            float hitD = farD;
            for (int i = 1; i <= 32; i++) {
                float cur = mix(nearD, farD, float(i) / 32.0);
                if (cur * (1.0 - e * swell(dx, side / cur).x) <= pd) { hitD = cur; break; }
                prevD = cur;
            }
            for (int i = 0; i < 5; i++) {
                float mid = (prevD + hitD) * 0.5;
                if (mid * (1.0 - e * swell(dx, side / mid).x) <= pd) { hitD = mid; } else { prevD = mid; }
            }
            float z = side / hitD;
            float3 big = swell(dx, z);
            // うねりの上に乗る細かいさざ波
            float2 q = float2(dx * z * 3.5, z * 30.0) * scl;
            // 網目のような規則模様にならないように、波の並びをゆらがせる
            q += float2(sin(q.y * 0.23 + q.x * 0.31 + time * 0.3) * 1.7 + sin(q.y * 0.61 - time * 0.2),
                        sin(q.x * 0.47 - time * 0.25) * 1.3 + sin(q.x * 1.13 + q.y * 0.17) * 0.7);
            // 1画素あたりの位相の進み。画素より細かい波はちらつくので弱める
            float fpx = 30.0 * scl * z * z / side;

            // 向きと長さの違うたくさんの波
            float2 k0 = float2(0.6, 1.4);  float a0 = 0.60;
            float2 k1 = float2(-0.9, 2.4); float a1 = 0.42;
            float2 k2 = float2(2.5, 3.2);  float a2 = 0.28;
            float2 k3 = float2(-3.2, 5.0); float a3 = 0.20;
            float2 k4 = float2(4.5, 7.0);  float a4 = 0.13;
            float2 k5 = float2(-5.5, 10.5); float a5 = 0.08;
            a0 *= smoothstep(3.1, 1.8, k0.y * fpx);
            a1 *= smoothstep(3.1, 1.8, k1.y * fpx);
            a2 *= smoothstep(3.1, 1.8, k2.y * fpx);
            a3 *= smoothstep(3.1, 1.8, k3.y * fpx);
            a4 *= smoothstep(3.1, 1.8, k4.y * fpx);
            a5 *= smoothstep(3.1, 1.8, k5.y * fpx);
            float p0 = dot(k0, q) - time * sqrt(length(k0)) * 1.1;
            float p1 = dot(k1, q) - time * sqrt(length(k1)) * 1.1 + 1.7;
            float p2 = dot(k2, q) - time * sqrt(length(k2)) * 1.1 + 3.1;
            float p3 = dot(k3, q) - time * sqrt(length(k3)) * 1.1 + 4.4;
            float p4 = dot(k4, q) - time * sqrt(length(k4)) * 1.1 + 5.9;
            float p5 = dot(k5, q) - time * sqrt(length(k5)) * 1.1 + 0.6;
            float2 g = a0 * k0 * cos(p0) + a1 * k1 * cos(p1) + a2 * k2 * cos(p2)
                     + a3 * k3 * cos(p3) + a4 * k4 * cos(p4) + a5 * k5 * cos(p5);
            // 反射は波の面の向きだけで決まる (波の高さを変えても、光る範囲は変わらない)
            float spec = smoothstep(0.15, 0.95, (g.y * 0.75 + big.z * 0.45) * 0.28);
            // 波の山は明るく、谷は暗くして立体感を出す
            float relief = clamp(1.0 + big.x * min(amp, 2.0) * 0.18, 0.6, 1.4);

            // 反射: 波の曲面には沿わせず、横に短くちぎれた光にする。2層の揺らぎが重なった所だけが光り、動きに合わせて瞬く
            float gz = side / mix(pd, hitD, 0.25);
            float2 gp = float2(dx * gz * 9.0 * scl, gz * 80.0 * sqrt(scl));
            float t = time;
            float n1 = noise(gp + float2(t * 0.7, t * 1.6));
            float n2 = noise(gp * float2(1.7, 1.3) + float2(31.7 - t * 1.1, 17.3 - t * 1.2));
            float v2 = n1 + n2 + (spec - 0.3) * 0.25;
            // 画素より細かくなる遠くでは、ちらつかないように平均の明るさに近づける
            float fine = smoothstep(2.2, 1.0, 80.0 * sqrt(scl) * gz * gz / side);
            float glitter = mix(0.08, smoothstep(1.18, 1.50, v2), fine);
            float sparkle = smoothstep(1.48, 1.68, v2) * fine;
            g = (g + big.yz * 0.5) * 0.05;

            // ジャケットの映り込み: 夜の海なので柄は分からない、にじんだ色の面
            float hs = d + g.y * side * 1.3;
            float v = 1.0 - (hs - hover) / side;
            float u = (fc.x + g.x * side * 1.4 - (origin.x - side * 0.5)) / side;
            half3 col = half3(0.0);
            for (int i = 0; i < 10; i++) {
                float fi = float(i);
                float ang = fi * 2.399;
                float r = sqrt((fi + 0.5) / 10.0);
                float uu = clamp(u + cos(ang) * r * 0.16, 0.002, 0.998);
                float vv = clamp(v + sin(ang) * r * 0.30 + 0.05 * d / side, 0.002, 0.998);
                float2 pp = float2(uu * imgSize.x, vv * imgSize.y);
                col += mix(img2.eval(pp).rgb, img.eval(pp).rgb, mixT);
            }
            col /= 10.0;
            col = mix(col, half3(c0) * 0.8, 0.25);
            float inside = smoothstep(-0.10, 0.12, u) * smoothstep(-0.10, 0.12, 1.0 - u) * smoothstep(-0.05, 0.15, v) * smoothstep(-0.05, 0.10, 1.0 - v);
            float refl = 0.38 * exp(-d / (side * 0.8 * spread)) * inside * lift;

            // 光の道: ジャケットの真下がいちばん明るい
            float wid = side * (0.34 + 0.30 * clamp(d / side, 0.0, 2.0)) * spread;
            float xr = (fc.x - origin.x) / wid - g.x * 5.0;
            float glint = exp(-xr * xr) * glitter * exp(-d / (side * 1.9 * spread)) * lift;

            // 光の届く範囲: 周りと奥へなだらかに弱まる
            float lx = (fc.x - origin.x) / (side * 1.7 * spread) + g.x * 0.8;
            float ly = drc / (side * (drc < 0.0 ? 0.9 : 2.0) * spread);
            float lit = exp(-(lx * lx + ly * ly));

            half3 hot = mix(half3(c0), half3(1.0), 0.45);
            // 映り込みは足元からなだらかに始め、波で切れ切れにする
            half3 rgb = col * refl * (0.55 + 0.8 * glitter) * smoothstep(0.0, side * 0.12, dr) + hot * glint * 0.8;
            rgb *= smoothstep(side * 3.2, side * 2.0, d);
            rgb += mix(half3(c0), half3(1.0), 0.3) * (glitter * 0.55 + 0.015) * lit;
            rgb += mix(half3(c0), half3(1.0), 0.8) * sparkle * lit * 1.8;
            rgb *= relief;
            // いちばん奥は線を出さず、少しずつ現れる
            half3 rgb2 = rgb * strength * smoothstep(0.0, side * 0.7, dh);

            float a = clamp(max(max(rgb2.r, rgb2.g), rgb2.b), 0.0, 1.0);
            return half4(min(rgb2, half3(a)), a);
        }
        """.trimIndent()
    )
    private var bmpA: Bitmap? = null
    private var bmpB: Bitmap? = null

    private fun bs(b: Bitmap) = android.graphics.BitmapShader(b, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)

    fun draw(
        scope: androidx.compose.ui.graphics.drawscope.DrawScope, prev: Bitmap, art: Bitmap, mixT: Float, time: Float,
        fx: Float, fy: Float, size: Float, amount: Float, spread: Float, cs: List<Color>,
    ) {
        if (bmpA !== art) { shader.setInputShader("img", bs(art)); bmpA = art }
        if (bmpB !== prev) { shader.setInputShader("img2", bs(prev)); bmpB = prev }
        shader.setFloatUniform("mixT", mixT)
        shader.setFloatUniform("avail", scope.size.height - fy)
        shader.setFloatUniform("horizonY", fy - size * 1.45f)
        shader.setFloatUniform("imgSize", art.width.toFloat(), art.height.toFloat())
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("origin", fx, fy)
        shader.setFloatUniform("side", size)
        shader.setFloatUniform("amp", UiSettings.waveAmp)
        shader.setFloatUniform("scl", UiSettings.waveScale)
        shader.setFloatUniform("strength", amount)
        shader.setFloatUniform("spread", spread)
        shader.setFloatUniform("c0", cs[0].red, cs[0].green, cs[0].blue)
        with(scope) {
            drawRect(
                ShaderBrush(shader),
                topLeft = Offset(0f, fy - size * 1.45f),
                size = androidx.compose.ui.geometry.Size(scope.size.width, scope.size.height - fy + size * 1.45f),
            )
        }
    }
}

/** 光とネオンが同じ色・同じタイミングで変わるように、色を1か所で作る。曲が変わると約1.2秒でゆっくり次の色へ。 */
@Composable
private fun rememberGlowColors(song: Song?): List<Color> {
    val ctx = LocalContext.current
    val pal by produceState(PaletteCache.get(song?.albumId), song?.albumId) {
        val sg = song ?: return@produceState
        PaletteCache.get(sg.albumId)?.let { value = it; return@produceState }
        val bmp = ArtLoader.load(ctx, sg, 480) ?: return@produceState
        val c = withContext(Dispatchers.Default) { artPalette(bmp) }
        PaletteCache.put(sg.albumId, c)
        value = c
    }
    var lastPal by remember { mutableStateOf<List<Color>?>(null) }
    pal?.let { lastPal = it }
    val colors = pal ?: lastPal
    val fb = Color.Transparent
    val c0 by animateColorAsState(colors?.get(1) ?: fb, tween(1200), label = "g0")
    val c1 by animateColorAsState(colors?.get(2) ?: fb, tween(1200), label = "g1")
    val c2 by animateColorAsState(colors?.get(3) ?: fb, tween(1200), label = "g2")
    return listOf(c0, c1, c2)
}

/**
 * ウユニ塩湖の上に、ジャケットでできたランプが立っているような光。
 * ジャケットの周りのやわらかい光、水面に広がる光だまり、ゆっくり広がるさざ波、足元に伸びる光の映り込み。
 */
@Composable
private fun CoverGlow(
    gc: List<Color>, art: Bitmap?, sim: Boolean, cx: Float, cy: Float, size: Float, amount: Float,
    floorX: Float, floorY: Float, floorSize: Float, floorAmount: Float,
) {
    val c0 = gc[0]
    val c1 = gc[1]
    val c2 = gc[2]
    val active = (amount > 0.01f || floorAmount > 0.01f) && c0.alpha > 0f
    var time by remember { mutableFloatStateOf(0f) }
    var waveT by remember { mutableFloatStateOf(0f) }
    // 曲が変わったら、映り込みも光や色と同じ約1.2秒で、前のジャケットから次のジャケットへ溶け合う
    var shownArt by remember { mutableStateOf<Bitmap?>(null) }
    var prevArt by remember { mutableStateOf<Bitmap?>(null) }
    val fade = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(art) {
        val n = art ?: return@LaunchedEffect
        if (shownArt == null) { shownArt = n; prevArt = n; return@LaunchedEffect }
        if (n !== shownArt) {
            prevArt = shownArt
            shownArt = n
            fade.snapTo(0f)
            fade.animateTo(1f, tween(1200))
        }
    }
    val water = remember(sim) { if (sim && android.os.Build.VERSION.SDK_INT >= 33) { try { WaterSim() } catch (e: Throwable) { null } } else null }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { n ->
                // 省電力: 既定では約30fps で更新する (設定で60fpsにもできる)
                val minStep = if (UiSettings.smoothGlow) 0L else 30_000_000L
                if (last == 0L) { last = n }
                else if (n - last >= minStep) {
                    time += (n - last) / 1e9f * UiSettings.glowSpeed
                    waveT += (n - last) / 1e9f * UiSettings.waveSpeed
                    last = n
                }
            }
        }
    }
    Canvas(Modifier.fillMaxSize().zIndex(1f)) {
        if (!active) return@Canvas
        val t = time
        val ph = t * (2f * Math.PI.toFloat() / 11f)
        val s = UiSettings.glowSpread
        val fs = UiSettings.floorSpread
        val cs = listOf(c0, c1, c2)
        // 水面は固定。光源 (ジャケット) が近づくほど、水面の光が強くなる
        if (UiSettings.glowFloor && floorAmount > 0.01f) {
            val fa = floorAmount
            val ctr = Offset(floorX + kotlin.math.sin(ph) * floorSize * 0.06f, floorY)
            val rx = floorSize * 3.8f * fs
            val useSim = water != null && art != null && shownArt != null
            // 水面のつや: 水面の高さから下へ、ほんのり明るい面 (地面と水面を分ける)
            if (!useSim) {
            val sc = Offset(floorX, floorY + floorSize * 0.45f)
            withTransform({ scale(1f, 0.28f, pivot = sc) }) {
                val sr = floorSize * 5.0f * fs
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f * fa), Color.White.copy(alpha = 0.03f * fa), Color.Transparent), center = sc, radius = sr),
                    radius = sr, center = sc,
                )
            }
            withTransform({ scale(1f, 0.20f, pivot = ctr) }) {
                for (k in 0 until 2) {
                    val col = cs[k]
                    val al = (0.50f * fa * (0.88f + 0.12f * kotlin.math.sin(ph * 1.4f + k * 2f))).coerceIn(0f, 0.85f)
                    drawCircle(
                        Brush.radialGradient(listOf(col.copy(alpha = al), col.copy(alpha = al * 0.3f), Color.Transparent), center = ctr, radius = rx * (1f - k * 0.35f)),
                        radius = rx * (1f - k * 0.35f), center = ctr,
                    )
                }
            }
            }
            // 波のシミュレーション: 波の高さから、映り込みのゆがみと光のきらめきをその場で計算する
            if (useSim) {
                water.draw(this, prevArt ?: art!!, shownArt ?: art!!, fade.value, waveT, floorX, floorY, floorSize, fa, fs, cs)
            } else {
            // 水面に映るランプの光の柱 (光源の真下。水のゆらぎで少し揺れる)
            val col = cs[0]
            val sway = kotlin.math.sin(ph * 2f) * floorSize * 0.03f
            val rc = Offset(cx + sway, floorY + floorSize * 0.9f * fs)
            withTransform({ scale(0.42f, 1.0f, pivot = rc) }) {
                val rr = floorSize * 1.9f * fs
                drawCircle(
                    Brush.radialGradient(listOf(col.copy(alpha = 0.45f * fa), col.copy(alpha = 0.12f * fa), Color.Transparent), center = rc, radius = rr),
                    radius = rr, center = rc,
                )
            }
            }
        }
        // ランプの周りのやわらかい光 (波のシミュレーション中は、ジャケット自身が光るので出さない)
        if (amount > 0.01f && !(water != null && art != null && shownArt != null)) for (k in 0 until 3) {
            val a = ph + k * 2.1f
            val center = Offset(cx + kotlin.math.cos(a) * size * 0.14f, cy + kotlin.math.sin(a * 0.8f) * size * 0.14f)
            val r = size * (1.15f + 0.10f * kotlin.math.sin(ph * 1.3f + k * 1.7f)) * s
            val al = (0.50f * amount * (0.86f + 0.14f * kotlin.math.sin(ph * 1.7f + k))).coerceIn(0f, 0.9f)
            drawCircle(
                Brush.radialGradient(listOf(cs[k].copy(alpha = al), cs[k].copy(alpha = al * 0.35f), Color.Transparent), center = center, radius = r),
                radius = r, center = center,
            )
        }
    }
}

@Composable
private fun ArtBackground(song: Song?, visible: Boolean) {
    val ctx = LocalContext.current
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(700), label = "artBgA")
    val colors by produceState(PaletteCache.get(song?.albumId) ?: DefaultPalette, song?.albumId) {
        val sg = song ?: return@produceState
        PaletteCache.get(sg.albumId)?.let { value = it; return@produceState }
        val bmp = ArtLoader.load(ctx, sg, 480) ?: return@produceState
        val c = withContext(Dispatchers.Default) { artPalette(bmp) }
        PaletteCache.put(sg.albumId, c)
        value = c
    }
    // 曲が変わると、色が約1.2秒かけて溶け合うように変わる
    val k = UiSettings.bgBright
    val c0 by animateColorAsState(colors[0].scaled(k), tween(1200), label = "c0")
    val c1 by animateColorAsState(colors[1].scaled(k), tween(1200), label = "c1")
    val c2 by animateColorAsState(colors[2].scaled(k), tween(1200), label = "c2")
    val c3 by animateColorAsState(colors[3].scaled(k), tween(1200), label = "c3")
    val c4 by animateColorAsState(colors[4].scaled(k), tween(1200), label = "c4")
    if (a < 0.003f) return
    val period = (60000f / UiSettings.bgSpeed.coerceAtLeast(0.1f)).toInt()
    val tAnim by rememberInfiniteTransition(label = "artBg").animateFloat(
        0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(period, easing = LinearEasing), RepeatMode.Restart),
        label = "artBgT",
    )
    val t = if (UiSettings.bgAnim) tAnim else 0.8f
    Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = a }) {
        val w = size.width
        val h = size.height
        val r = maxOf(w, h) * 0.78f
        drawRect(c4)
        // 大きなぼかし色が、整数倍の周期でゆっくり回る (つなぎ目なしでループ)
        fun blob(c: Color, n: Int, phase: Float, ax: Float, ay: Float, bx: Float, by: Float) {
            val cx = w * (bx + ax * cos(n * t + phase))
            val cy = h * (by + ay * sin(n * t * 1f + phase * 1.3f))
            drawCircle(
                Brush.radialGradient(
                    0f to c.copy(alpha = 0.95f),
                    0.55f to c.copy(alpha = 0.45f),
                    1f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
        }
        blob(c0, 1, 0f, 0.28f, 0.16f, 0.25f, 0.22f)
        blob(c1, 2, 1.7f, 0.25f, 0.14f, 0.78f, 0.30f)
        blob(c2, 1, 3.4f, 0.30f, 0.12f, 0.30f, 0.78f)
        blob(c3, 2, 5.0f, 0.22f, 0.16f, 0.80f, 0.82f)
        // 下側を少し暗くして、操作ボタンと文字を読みやすく
        drawRect(Brush.verticalGradient(listOf(Color(0x0A000000), Color(0x40000000))))
    }
}


/** Vita のポップアップメニュー風: 押した場所を指す吹き出し。 */
@Composable
private fun VitaMenu(options: List<Pair<String, () -> Unit>>, anchor: Offset, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(if (shown) 1f else 0f, tween(170, easing = FastOutSlowInEasing), label = "menu")
    val openedAt = remember { System.currentTimeMillis() }
    val mctx = androidx.compose.ui.platform.LocalContext.current
    fun close(after: (() -> Unit)? = null, outside: Boolean = false) {
        val el = System.currentTimeMillis() - openedAt
        if (!shown) return
        shown = false
        scope.launch {
            delay(180)
            onDismiss()
            after?.invoke()
        }
    }
    val dens = LocalDensity.current
    val tail = with(dens) { 11.dp.toPx() }
    val margin = with(dens) { 12.dp.toPx() }
    val gap = with(dens) { 10.dp.toPx() }
    val radius = with(dens) { 14.dp.toPx() }
    val stroke = with(dens) { 2.dp.toPx() }
    val topLimit = WindowInsets.statusBars.getTop(dens) + margin
    var sz by remember { mutableStateOf(IntSize.Zero) }
    val win = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val sw = win.width.toFloat()
    val sh = win.height.toFloat()
    fun pxOf(w: Int): Float = (anchor.x - w / 2f).coerceIn(margin, maxOf(margin, sw - w - margin))
    fun aboveOf(h: Int): Boolean = anchor.y - gap - h + tail >= topLimit
    fun pyOf(h: Int): Float =
        if (aboveOf(h)) anchor.y - gap - h + tail
        else minOf(anchor.y + gap - tail, maxOf(0f, sh - h - margin))
    val provider = remember(anchor, sw, sh) {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: IntSize,
            ): IntOffset = IntOffset(pxOf(popupContentSize.width).toInt(), pyOf(popupContentSize.height).toInt())
        }
    }
    androidx.compose.ui.window.Popup(
        popupPositionProvider = provider,
        onDismissRequest = { close(outside = true) },
        properties = androidx.compose.ui.window.PopupProperties(focusable = true),
    ) {
        fun px(): Float = pxOf(sz.width)
        fun above(): Boolean = aboveOf(sz.height)
        Box(
            Modifier
                .onSizeChanged { sz = it }
                .graphicsLayer {
                    alpha = p
                    scaleX = 0.8f + 0.2f * p
                    scaleY = 0.8f + 0.2f * p
                    transformOrigin = TransformOrigin(
                        ((anchor.x - px()) / maxOf(1f, sz.width.toFloat())).coerceIn(0f, 1f),
                        if (above()) 1f else 0f,
                    )
                }
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val top = tail
                    val bottom = h - tail
                    val down = above()
                    val tipX = (anchor.x - px()).coerceIn(radius, w - radius)
                    val tx = tipX.coerceIn(radius + tail, w - radius - tail)
                    val r = radius
                    val path = Path().apply {
                        moveTo(r, top)
                        if (!down) { lineTo(tx - tail, top); lineTo(tipX, 0f); lineTo(tx + tail, top) }
                        lineTo(w - r, top)
                        arcTo(Rect(w - 2 * r, top, w, top + 2 * r), -90f, 90f, false)
                        lineTo(w, bottom - r)
                        arcTo(Rect(w - 2 * r, bottom - 2 * r, w, bottom), 0f, 90f, false)
                        if (down) { lineTo(tx + tail, bottom); lineTo(tipX, h); lineTo(tx - tail, bottom) }
                        lineTo(r, bottom)
                        arcTo(Rect(0f, bottom - 2 * r, 2 * r, bottom), 90f, 90f, false)
                        lineTo(0f, top + r)
                        arcTo(Rect(0f, top, 2 * r, top + 2 * r), 180f, 90f, false)
                        this.close()
                    }
                    drawPath(path, Color(0xF014101C))
                    drawPath(path, Theme.rim().copy(alpha = 0.7f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                }
                .padding(vertical = 11.dp)
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            Column(
                Modifier
                    .widthIn(min = 170.dp, max = 330.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                options.forEachIndexed { i, (label, action) ->
                    if (i > 0) HorizontalDivider(color = Color(0x33FFFFFF))
                    val src = remember { MutableInteractionSource() }
                    val lit by rememberHold(src)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(if (lit) Color(0x55FFFFFF) else Color.Transparent)
                            .clickable(interactionSource = src, indication = null) { close(action) }
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                    ) { Text(label, color = Color.White, fontSize = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 検索・アーティスト画像

/** 検索用に正規化 (全角半角・大文字小文字・カタカナ/ひらがなをそろえる)。 */
private fun normQ(s: String): String {
    val n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC).lowercase()
    val sb = StringBuilder(n.length)
    for (c in n) sb.append(if (c in '\u30A1'..'\u30F6') (c.code - 0x60).toChar() else c)
    return sb.toString()
}

/** アーティスト一覧用。アーティスト画像があればそれ、無ければ代表アルバムのジャケット。 */
@Composable
private fun ArtistArt(a: ArtistItem, px: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val ver = ArtistPhotos.version
    val bmp by produceState<Bitmap?>(null, a.name, ver) {
        value = withContext(Dispatchers.IO) {
            val f = ArtistPhotos.file(ctx, a.name)
            if (!f.exists()) null else try {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(f.path, o)
                var s = 1
                while (o.outWidth / (s * 2) >= px) s *= 2
                android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })
            } catch (e: Throwable) { null }
        }
    }
    val b = bmp
    if (b != null && ArtistPhotos.has(ctx, a.name)) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Art(a.rep, px, modifier)
    }
}

private val netThumbCache = object : android.util.LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

@Composable
private fun NetThumb(url: String, modifier: Modifier = Modifier) {
    val bmp by produceState<Bitmap?>(netThumbCache.get(url), url) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                try {
                    ArtistPhotos.download(url, 3 * 1024 * 1024)?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
                        ?.also { netThumbCache.put(url, it) }
                } catch (e: Throwable) { null }
            }
        }
    }
    val b = bmp
    if (b != null) Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    else Box(modifier.background(Color(0x40FFFFFF)))
}

/** アーティスト画像の登録。端末の画像から選ぶ / ネットで探す / 削除。 */
@Composable
private fun ArtistPhotoDialog(name: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("top") }
    var query by remember { mutableStateOf(name) }
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PhotoCandidate>?>(null) }
    fun toast(s: String) = android.widget.Toast.makeText(ctx, s, android.widget.Toast.LENGTH_SHORT).show()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val ok = ArtistPhotos.saveFromUri(ctx, name, uri)
            busy = false
            toast(if (ok) "アーティスト画像を登録しました" else "画像を読み込めませんでした")
            if (ok) onDismiss()
        }
    }
    fun doSearch() {
        scope.launch {
            busy = true
            results = ArtistPhotos.searchNet(query.trim())
            busy = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("アーティスト画像: $name", maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            if (mode == "top") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ArtistPhotos.has(ctx, name)) {
                        Image(
                            bitmap = remember(ArtistPhotos.version) { android.graphics.BitmapFactory.decodeFile(ArtistPhotos.file(ctx, name).path) }
                                .asImageBitmap(),
                            contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(140.dp).clip(CircleShape).align(Alignment.CenterHorizontally),
                        )
                    }
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }, enabled = !busy) { Text("端末の画像から選ぶ") }
                    TextButton(onClick = { mode = "net"; if (results == null) doSearch() }) { Text("ネットで探す") }
                    if (ArtistPhotos.has(ctx, name)) {
                        TextButton(onClick = { ArtistPhotos.remove(ctx, name); onDismiss() }) { Text("アーティスト画像を削除") }
                    }
                    Text("ネット検索はDeezerとiTunesの公開APIを使います。写真の権利は各権利者にあります。個人利用の範囲でお使いください。", fontSize = 11.sp, color = Color.Gray)
                }
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.weight(1f),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { doSearch() }),
                        )
                        TextButton(onClick = { doSearch() }, enabled = !busy) { Text("検索") }
                    }
                    Spacer(Modifier.height(8.dp))
                    val r = results
                    when {
                        busy -> Text("読み込み中…", fontSize = 13.sp)
                        r == null -> {}
                        r.isEmpty() -> Text("見つかりませんでした。名前を変えて検索してください。", fontSize = 13.sp)
                        else -> androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                            modifier = Modifier.height(300.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(r.size) { i ->
                                val c = r[i]
                                NetThumb(
                                    c.thumb,
                                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).clickable(enabled = !busy) {
                                        scope.launch {
                                            busy = true
                                            val ok = ArtistPhotos.saveFromUrl(ctx, name, c.full)
                                            busy = false
                                            toast(if (ok) "アーティスト画像を登録しました" else "保存できませんでした")
                                            if (ok) onDismiss()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { if (mode == "net") TextButton(onClick = { mode = "top" }) { Text("戻る") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}

@Composable
private fun SearchSection(title: String, onMore: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (onMore != null) Modifier.clickable { onMore() } else Modifier).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = Theme.ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (onMore != null) Icon(Icons.Filled.ChevronRight, null, tint = Theme.ink.copy(alpha = 0.7f))
    }
}

@Composable
private fun SearchCard(title: String, sub: String, round: Boolean, onLong: () -> Unit, onClick: () -> Unit, art: @Composable (Modifier) -> Unit) {
    val shape = if (round) CircleShape else RoundedCornerShape(8.dp)
    Column(
        Modifier.width(112.dp).vitaPress(RoundedCornerShape(8.dp), 0.25f, onLongClick = onLong, onClick = onClick).padding(2.dp),
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        art(Modifier.size(108.dp).clip(shape))
        Spacer(Modifier.height(4.dp))
        Text(title, color = Theme.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub.isNotBlank()) Text(sub, color = Theme.ink.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private class SongIdx(val song: Song, val title: String, val all: String)

@Composable
private fun SearchScreen(
    lib: Library,
    playingId: Long?,
    onPlay: (List<Song>, Int) -> Unit,
    onSongLong: (Song) -> Unit,
    onAllSongs: (List<Song>, String) -> Unit,
    onAlbum: (AlbumItem) -> Unit,
    onAlbumLong: (AlbumItem) -> Unit,
    onArtist: (ArtistItem) -> Unit,
    onArtistLong: (ArtistItem) -> Unit,
) {
    var q by rememberSaveable { mutableStateOf("") }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { try { focus.requestFocus() } catch (e: Throwable) { } }
    val songIdx = remember(lib) {
        lib.allSongs.map { s ->
            SongIdx(
                s, normQ(s.title + " " + s.sortTitle),
                normQ(listOf(s.title, s.sortTitle, s.artist, s.albumArtist, s.album, s.sortArtist, s.sortAlbumArtist, s.sortAlbum, s.sortGroup).joinToString(" ")),
            )
        }
    }
    val albumIdx = remember(lib) { lib.albums.map { it to normQ(it.name + " " + it.sortKey + " " + it.artist) } }
    val artistIdx = remember(lib) {
        val trackArtists = lib.songs.groupBy { it.group }.mapValues { (_, l) -> l.map { it.artist }.distinct().joinToString(" ") }
        lib.artists.map { it to normQ(it.name + " " + it.sortKey + " " + (trackArtists[it.name] ?: "")) }
    }
    val tokens = remember(q) { normQ(q).split(' ', '\u3000').filter { it.isNotBlank() } }
    val songs = remember(tokens, songIdx) {
        if (tokens.isEmpty()) emptyList() else {
            val hit = songIdx.filter { x -> tokens.all { x.all.contains(it) } }
            (hit.filter { x -> tokens.all { x.title.contains(it) } } + hit.filter { x -> !tokens.all { x.title.contains(it) } }).map { it.song }
        }
    }
    val albums = remember(tokens, albumIdx) { if (tokens.isEmpty()) emptyList() else albumIdx.filter { (_, h) -> tokens.all { h.contains(it) } }.map { it.first } }
    val artists = remember(tokens, artistIdx) { if (tokens.isEmpty()) emptyList() else artistIdx.filter { (_, h) -> tokens.all { h.contains(it) } }.map { it.first } }

    Column(Modifier.fillMaxSize()) {
        Header("検索")
        OutlinedTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            placeholder = { Text("曲・アルバム・アーティスト", color = Theme.ink.copy(alpha = 0.5f)) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = Theme.ink) },
            trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { q = "" }) { Icon(Icons.Filled.Close, null, tint = Theme.ink) } },
            textStyle = TextStyle(color = Theme.ink, fontSize = 16.sp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedTextColor = Theme.ink, unfocusedTextColor = Theme.ink, cursorColor = Theme.ink,
                focusedBorderColor = Theme.ink.copy(alpha = 0.8f), unfocusedBorderColor = Theme.wash(0.35f),
                focusedContainerColor = Theme.wash(0.10f), unfocusedContainerColor = Theme.wash(0.10f),
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).focusRequester(focus),
        )
        VitaList {
            if (tokens.isEmpty()) {
                item { Text("曲名・アルバム名・アーティスト名で検索できます (ひらがな/カタカナ/読みもOK)", color = Theme.ink.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(20.dp)) }
            } else if (songs.isEmpty() && albums.isEmpty() && artists.isEmpty()) {
                item { Text("見つかりませんでした", color = Theme.ink.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(20.dp)) }
            }
            if (songs.isNotEmpty()) {
                item(key = "hs") {
                    SearchSection("トップソング", if (songs.size > 5) ({ onAllSongs(songs, "「${q.trim()}」の曲 (${songs.size})") }) else null)
                }
                itemsIndexed(songs.take(5), key = { i, s -> "s$i-${s.id}" }) { i, s ->
                    VitaRow(
                        index = i, title = s.title, subtitle = s.artist + " / " + s.album, highlighted = s.id == playingId,
                        onLongClick = { onSongLong(s) }, onClick = { onPlay(songs, i) },
                    ) { Art(s, 160, Modifier.size(56.dp)) }
                }
                if (songs.size > 5) item(key = "sm") {
                    Text(
                        "すべての曲を見る (${songs.size})", color = Theme.ink, fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().clickable { onAllSongs(songs, "「${q.trim()}」の曲 (${songs.size})") }.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
            if (albums.isNotEmpty()) {
                item(key = "ha") { SearchSection("アルバム") }
                item(key = "la") {
                    androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(albums.take(30), key = { it.albumId }) { al ->
                            SearchCard(al.name, al.artist, false, { onAlbumLong(al) }, { onAlbum(al) }) { m -> Art(al.rep, 300, m) }
                        }
                    }
                }
            }
            if (artists.isNotEmpty()) {
                item(key = "hr") { SearchSection("アーティスト") }
                item(key = "lr") {
                    androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(artists.take(30), key = { it.name }) { a ->
                            SearchCard(a.name, stringResource(R.string.count_song, a.songCount), true, { onArtistLong(a) }, { onArtist(a) }) { m -> ArtistArt(a, 300, m) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- フォーマット別・履歴

@Composable
private fun FormatsScreen(lib: Library, onOpen: (String, List<Song>) -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(lib) {
        AudioInfoStore.ensureLoaded(ctx)
        AudioInfoStore.scan(ctx, lib.songs)
    }
    val ver = AudioInfoStore.version
    val groups = remember(lib, ver) {
        lib.songs.groupBy { AudioInfoStore.label(it) }.entries
            .sortedWith(compareBy<Map.Entry<String, List<Song>>> { AudioInfoStore.rank(it.key) }.thenByDescending { it.value.size })
    }
    Column(Modifier.fillMaxSize()) {
        Header("フォーマット別")
        if (AudioInfoStore.progress.isNotEmpty()) {
            Text(AudioInfoStore.progress, color = Theme.ink.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp))
        }
        VitaList {
            itemsIndexed(groups, key = { _, g -> g.key }) { i, g ->
                VitaRow(
                    index = i, title = g.key, subtitle = "${g.value.size}曲",
                    onClick = { onOpen(g.key, Gojuon.sorted(g.value) { it.sortTitle.ifBlank { it.title } }) },
                ) { MenuIcon(Icons.Filled.Audiotrack) }
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    lib: Library,
    playingId: Long?,
    onPlay: (List<Song>, Int) -> Unit,
    onSongLong: (Song) -> Unit,
    onArtist: (String) -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { PlayHistory.load(ctx) }
    val plays = PlayHistory.all()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val recent = remember(plays, lib) { plays.asReversed().mapNotNull { p -> lib.byId[p.songId]?.let { it to p.at } } }
    val songRank = remember(plays, lib) {
        plays.groupingBy { it.songId }.eachCount().entries
            .mapNotNull { (id, n) -> lib.byId[id]?.let { it to n } }
            .sortedWith(compareByDescending<Pair<Song, Int>> { it.second }.thenBy { it.first.title })
    }
    val artistRank = remember(plays, lib) {
        val m = HashMap<String, Int>()
        for (p in plays) lib.byId[p.songId]?.let { m[it.group] = (m[it.group] ?: 0) + 1 }
        m.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    }
    val repOf = remember(lib) { lib.artists.associateBy { it.name } }
    val fmt = remember { java.text.SimpleDateFormat("M/d HH:mm", Locale.JAPAN) }
    Column(Modifier.fillMaxSize()) {
        Header("履歴")
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, label) in listOf("履歴順", "再生回数順", "アーティスト").withIndex()) {
                val sel = mode == i
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (sel) Lime else Theme.wash(0.20f))
                        .clickable { mode = i }.padding(horizontal = 14.dp, vertical = 8.dp)
                ) { Text(label, color = if (sel) Color(0xFF2A1060) else Theme.ink, fontSize = 14.sp) }
            }
        }
        val empty = when (mode) { 0 -> recent.isEmpty(); 1 -> songRank.isEmpty(); else -> artistRank.isEmpty() }
        if (empty) {
            Text("まだ再生履歴がありません。曲を30秒ほど聴くと記録されます。", color = Theme.ink.copy(alpha = 0.7f), fontSize = 14.sp, modifier = Modifier.padding(20.dp))
        }
        VitaList {
            when (mode) {
                0 -> {
                    val list = recent.map { it.first }
                    itemsIndexed(recent.take(500), key = { i, r -> "h$i-${r.first.id}-${r.second}" }) { i, (s, at) ->
                        VitaRow(
                            index = i, title = s.title, subtitle = fmt.format(java.util.Date(at)) + "  " + s.artist,
                            highlighted = s.id == playingId, onLongClick = { onSongLong(s) }, onClick = { onPlay(list, i) },
                        ) { Art(s, 160, Modifier.size(56.dp)) }
                    }
                }
                1 -> {
                    val list = songRank.map { it.first }
                    itemsIndexed(songRank.take(500), key = { _, r -> "c${r.first.id}" }) { i, (s, n) ->
                        VitaRow(
                            index = i, title = "${i + 1}. ${s.title}", subtitle = "${n}回  " + s.artist,
                            highlighted = s.id == playingId, onLongClick = { onSongLong(s) }, onClick = { onPlay(list, i) },
                        ) { Art(s, 160, Modifier.size(56.dp)) }
                    }
                }
                else -> itemsIndexed(artistRank.take(500), key = { _, r -> "a${r.key}" }) { i, r ->
                    VitaRow(
                        index = i, title = "${i + 1}. ${r.key}", subtitle = "${r.value}回再生",
                        onClick = { onArtist(r.key) },
                    ) {
                        val a = repOf[r.key]
                        if (a != null) ArtistArt(a, 160, Modifier.size(56.dp)) else NumberBadge(i + 1)
                    }
                }
            }
        }
    }
}


@Composable
private fun CoverNetDialog(query: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf(query.trim()) }
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PhotoCandidate>?>(null) }
    fun doSearch() { scope.launch { busy = true; results = ArtistPhotos.searchCovers(q.trim()); busy = false } }
    LaunchedEffect(Unit) { doSearch() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ジャケットをネットで探す") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = q, onValueChange = { q = it }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { doSearch() }),
                    )
                    TextButton(onClick = { doSearch() }, enabled = !busy) { Text("検索") }
                }
                Spacer(Modifier.height(8.dp))
                val r = results
                when {
                    busy -> Text("読み込み中…", fontSize = 13.sp)
                    r == null -> {}
                    r.isEmpty() -> Text("見つかりませんでした。検索ワードを変えてください。", fontSize = 13.sp)
                    else -> androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                        modifier = Modifier.height(300.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(r.size) { i ->
                            NetThumb(r[i].thumb, Modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).clickable { onPick(r[i].full); onDismiss() })
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}


// ---------------------------------------------------------------- ジャケットの厚み・裏面・歌詞

/** 再生画面の右下のメニューボタン (戻るボタンと同じ形)。 */
@Composable
private fun PlayerMenuButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = 26.dp, y = 20.dp)
            .size(92.dp)
            .dropButton(46.dp, true, null, onClick),
    ) {
        Icon(Icons.Filled.Menu, "メニュー", tint = Color.White, modifier = Modifier.align(Alignment.Center).offset(x = (-13).dp, y = (-9).dp).size(32.dp))
    }
}

@Composable
private fun LyricsPage(song: Song, pc: PlayerController, onEdit: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    var retry by remember(song.id) { mutableIntStateOf(0) }
    val rev = Lyrics.revState.intValue
    val loaded by produceState<Pair<Boolean, Lyrics.Result?>>(false to null, song.id, retry, rev) {
        value = false to null
        value = true to Lyrics.load(ctx, song, retryNet = retry > 0)
    }
    val colors = rememberGlowColors(song)
    val (paper, ink) = remember(colors) { lyricsColors(colors.firstOrNull() ?: Color(0xFF555555)) }
    Box(
        modifier.clip(RoundedCornerShape(2.dp)).background(paper)
    ) {
        val res = loaded.second
        when {
            !loaded.first -> Text("歌詞を探しています…", color = ink.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            res == null -> Column(Modifier.align(Alignment.Center).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("歌詞が見つかりませんでした", color = ink.copy(alpha = 0.85f), fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "ネットで再検索", color = ink, fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.18f)).clickable { retry++ }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    Text(
                        "歌詞を追加", color = ink, fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.18f)).clickable { onEdit() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            else -> {
                val ls = rememberLazyListState()
                val pos by produceState(0L, res) { while (res.synced) { value = pc.position(); delay(250) } }
                val idx = if (res.synced) res.lines.indexOfLast { it.ms <= pos + 250 } else -1
                var vh by remember { mutableIntStateOf(0) }
                val sc = UiSettings.lyricsScale
                val dens = androidx.compose.ui.platform.LocalDensity.current
                // 再生中の行を、いつも枠の真ん中に置く (上下に半分の高さの余白を入れてあるので、最初と最後の行も中央に来る)
                LaunchedEffect(idx, vh, sc) {
                    if (idx < 0 || vh <= 0) return@LaunchedEffect
                    val item = idx + 1
                    if (ls.layoutInfo.visibleItemsInfo.none { it.index == item }) ls.scrollToItem(item)
                    val info = ls.layoutInfo.visibleItemsInfo.firstOrNull { it.index == item } ?: return@LaunchedEffect
                    val d = info.offset + info.size / 2f - vh / 2f
                    if (kotlin.math.abs(d) > 1f) ls.animateScrollBy(d)
                }
                val pad = if (res.synced && vh > 0) with(dens) { (vh / 2).toDp() } else 14.dp
                LazyColumn(
                    Modifier.fillMaxSize().onSizeChanged { vh = it.height },
                    state = ls, contentPadding = PaddingValues(start = 28.dp, end = 14.dp),
                ) {
                    item { Spacer(Modifier.height(pad)) }
                    itemsIndexed(res.lines) { i, l ->
                        val cur = i == idx
                        Text(
                            l.text.ifBlank { " " },
                            color = ink.copy(alpha = if (!res.synced || cur) 1f else 0.55f),
                            fontSize = ((if (cur) 15f else 13f) * sc).sp,
                            fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.fillMaxWidth().then(if (res.synced) Modifier.clickable { pc.seekTo(l.ms) } else Modifier).padding(vertical = 3.dp),
                        )
                    }
                    item {
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("歌詞: ${res.source}", color = ink.copy(alpha = 0.5f), fontSize = 10.sp)
                            Text(
                                "編集", color = ink, fontSize = 11.sp,
                                modifier = Modifier.padding(start = 10.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.18f)).clickable { onEdit() }.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(pad)) }
                }
            }
        }
    }
}


/** 歌詞の編集。文章を直す画面と、曲を聴きながらボタンで行ごとに時刻を打つ画面がある。保存すると端末内に残り、希望すれば曲のファイルにも埋め込む */
@Composable
private fun LyricsEditor(song: Song, pc: PlayerController, initial: String, onSave: (String, Boolean) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(initial) }
    var stampMode by remember { mutableStateOf(false) }
    var embed by remember { mutableStateOf(true) }
    var lines by remember { mutableStateOf(listOf<String>()) }
    val stamps = remember { androidx.compose.runtime.mutableStateListOf<Long?>() }
    var ptr by remember { mutableIntStateOf(0) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val t = try { ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes().take(1_000_000).toByteArray(), Charsets.UTF_8) } } catch (_: Throwable) { null }
            if (!t.isNullOrBlank()) text = t
        }
    }
    val bg = Color(0xFF1B1B1B)
    val fg = Color.White
    fun pill(label: String, on: Boolean = false, click: () -> Unit): @Composable () -> Unit = {
        Text(
            label, color = if (on) Color.Black else fg, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Color(0xFFA5D63F) else Color.White.copy(alpha = 0.16f)).clickable { click() }.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
    fun startStamp() {
        val r = Lyrics.parse(text, "") ?: return
        val ls = r.lines.filter { it.text.isNotBlank() }
        lines = ls.map { it.text.trim() }
        stamps.clear(); stamps.addAll(ls.map { if (it.ms >= 0) it.ms else null })
        ptr = stamps.indexOfFirst { it == null }.let { if (it < 0) stamps.size else it }
        stampMode = true
    }
    fun result(): String {
        if (!stampMode) return text
        var last = 0L
        return lines.indices.joinToString("\n") { i ->
            val ms = stamps[i] ?: last
            last = ms
            Lyrics.msToLrc(ms) + lines[i]
        }
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding().imePadding().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("閉じる", color = fg.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
                Text(
                    if (stampMode) "タイミングを打つ" else "歌詞を編集", color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1,
                )
                Text("保存", color = Color(0xFFA5D63F), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onSave(result(), embed) }.padding(8.dp))
            }
            Text(song.title, color = fg.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
            Spacer(Modifier.height(6.dp))
            if (!stampMode) {
                androidx.compose.material3.OutlinedTextField(
                    text, { text = it }, modifier = Modifier.fillMaxWidth().weight(1f),
                    placeholder = { Text("歌詞を貼り付けたり、直したりできます。\n1行ずつ区切って入れてください。") },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = fg, unfocusedTextColor = fg, cursorColor = Color(0xFFA5D63F),
                        focusedBorderColor = Color(0xFFA5D63F), unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedPlaceholderColor = fg.copy(alpha = 0.4f), unfocusedPlaceholderColor = fg.copy(alpha = 0.4f),
                    ),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    pill("ファイルから") { pick.launch(arrayOf("*/*")) }()
                    pill("聴きながらタイミングを打つ") { if (text.isNotBlank()) startStamp() }()
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(embed, { embed = it })
                    Text(
                        "曲のファイルにも埋め込む (他の端末に移しても使える。保存時に書き込みの許可を聞かれ、ファイルが書き換わります)",
                        color = fg.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp),
                    )
                }
            } else {
                val ls = rememberLazyListState()
                val pos by produceState(0L) { while (true) { value = pc.position(); delay(100) } }
                LaunchedEffect(ptr) { if (lines.isNotEmpty()) ls.animateScrollToItem((ptr - 2).coerceIn(0, lines.size - 1)) }
                Text(
                    "曲を再生して、歌い出しに合わせて「ここ！」を押すと、次の行へ進みます。行をタップすると、その行から打ち直せます。(反応の遅れ分は少し戻して記録します)",
                    color = fg.copy(alpha = 0.6f), fontSize = 11.sp, modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(Modifier.fillMaxWidth().weight(1f), state = ls) {
                    itemsIndexed(lines) { i, l ->
                        val cur = i == ptr
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (cur) Color(0xFFA5D63F).copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { ptr = i }.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stamps[i]?.let { Lyrics.msToLrc(it).trim('[', ']') } ?: "--:--.--",
                                color = if (stamps[i] != null) Color(0xFFA5D63F) else fg.copy(alpha = 0.35f), fontSize = 11.sp, modifier = Modifier.width(66.dp),
                            )
                            Text(l, color = fg.copy(alpha = if (cur) 1f else 0.75f), fontSize = 14.sp, fontWeight = if (cur) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "再生位置 ${Lyrics.msToLrc(pos).trim('[', ']')}    ${minOf(ptr, lines.size)} / ${lines.size} 行",
                    color = fg.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pill("再生/一時停止") { pc.togglePlay() }()
                    pill("5秒戻る") { pc.seekTo((pc.position() - 5000).coerceAtLeast(0)) }()
                    pill("1行戻す") { if (ptr > 0) { ptr--; stamps[ptr] = null } }()
                    pill("文章に戻る") { text = result(); stampMode = false }()
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(24.dp))
                        .background(if (ptr < lines.size) Color(0xFFA5D63F) else Color.White.copy(alpha = 0.2f))
                        .pointerInput(lines) {
                            // 指が触れた瞬間に記録する (離すのを待たない)
                            detectTapGestures(onPress = {
                                if (ptr < lines.size) {
                                    stamps[ptr] = (pc.position() - 200).coerceAtLeast(0)
                                    ptr++
                                }
                            })
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (ptr < lines.size) "ここ！" else "最後まで打ちました。保存できます", color = if (ptr < lines.size) Color.Black else fg, fontSize = if (ptr < lines.size) 30.sp else 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(embed, { embed = it })
                    Text("曲のファイルにも埋め込む", color = fg.copy(alpha = 0.75f), fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}


private fun lum(c: Color): Float {
    fun f(v: Float) = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * f(c.red) + 0.7152f * f(c.green) + 0.0722f * f(c.blue)
}

private fun contrast(a: Color, b: Color): Float {
    val l1 = lum(a); val l2 = lum(b)
    return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
}

/** ジャケットの色に合わせた歌詞の紙の色と、文字色。文字が読めるコントラスト (4.5以上) を必ず確保する。 */
private fun lyricsColors(base: Color): Pair<Color, Color> {
    val white = Color.White
    val black = Color(0xFF111111)
    // 明るい色なら明るい紙に黒い文字、暗い色なら暗い紙に白い文字
    if (lum(base) > 0.35f) {
        var p = androidx.compose.ui.graphics.lerp(base, white, 0.30f)
        var k = 0
        while (contrast(p, black) < 7f && k++ < 10) p = androidx.compose.ui.graphics.lerp(p, white, 0.15f)
        return p to black
    }
    var p = androidx.compose.ui.graphics.lerp(base, black, 0.15f)
    var k = 0
    while (contrast(p, white) < 6f && k++ < 12) p = androidx.compose.ui.graphics.lerp(p, black, 0.12f)
    return p to white
}
