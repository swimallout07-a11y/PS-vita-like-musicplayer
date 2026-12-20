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
import androidx.compose.animation.Crossfade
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
}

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
    val screen = stack.last()
    BackHandler(enabled = stack.size > 1) { stack.removeAt(stack.lastIndex) }

    val current = state.mediaId?.let { library?.byId?.get(it) }
    val songsLabel = stringResource(R.string.songs)
    val albumsLabel = stringResource(R.string.albums)

    Box(Modifier.fillMaxSize().background(VitaBrush)) {
        Decor()
        val lib = library
        Crossfade(targetState = screen, label = "screen") { s ->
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
                    else -> when (s) {
                        Screen.Menu -> MenuScreen(
                            onArtists = { stack.add(Screen.Artists) },
                            onAlbums = { stack.add(Screen.Albums(null, albumsLabel)) },
                            onSongs = { stack.add(Screen.Songs(null, null, songsLabel)) },
                            onShuffleAll = {
                                pc.playQueue(lib.allSongs, Random.nextInt(lib.allSongs.size), shuffle = true)
                                stack.add(Screen.Player)
                            },
                        )
                        Screen.Artists -> ArtistsScreen(lib) { a -> stack.add(Screen.Albums(a.name, a.name)) }
                        is Screen.Albums -> AlbumsScreen(lib, s) { al ->
                            stack.add(Screen.Songs(s.artist, al.albumId, al.name))
                        }
                        is Screen.Songs -> {
                            val list = remember(lib, s) { lib.songsOf(s.artist, s.albumId) }
                            SongsScreen(s.title, list, state.mediaId) { index ->
                                pc.playQueue(list, index)
                                stack.add(Screen.Player)
                            }
                        }
                        Screen.Player -> PlayerScreen(pc, state, current)
                    }
                }
            }
        }

        if (current != null && screen != Screen.Player) {
            // 再生中ジャケット (右下・反射つき)
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 10.dp)
                    .clickable { stack.add(Screen.Player) },
            ) {
                ArtWithReflection(current, side = 72.dp, px = 240, tilt = 14f)
            }
        }
        if (stack.size > 1) {
            BackButton(
                onClick = { stack.removeAt(stack.lastIndex) },
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding(),
            )
        }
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
        // 背景に薄く入る大きな音符
        val c = Color.White.copy(alpha = 0.045f)
        drawCircle(c, radius = size.minDimension * 0.26f, center = Offset(size.width * 0.93f, size.height * 0.60f))
        drawRoundRect(
            c,
            topLeft = Offset(size.width * 0.945f, size.height * 0.16f),
            size = Size(size.width * 0.045f, size.height * 0.44f),
            cornerRadius = CornerRadius(20f, 20f),
        )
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
    val bmp by produceState<Bitmap?>(null, song?.albumId, px) {
        value = if (song == null) null else ArtLoader.load(ctx, song, px)
    }
    return bmp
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

/** 傾けたジャケット + 下にぼんやり消えていく反射 (本家の再生画面と同じ見た目)。 */
@Composable
private fun ArtWithReflection(
    song: Song?,
    side: Dp,
    px: Int = 640,
    tilt: Float = 12f,
    reflection: Float = 0.3f,
) {
    val bmp = rememberArt(song, px)
    Column(
        Modifier.graphicsLayer {
            rotationY = tilt
            cameraDistance = 14f * density
        }
    ) {
        Art(song, px, Modifier.size(side))
        Canvas(
            Modifier
                .size(width = side, height = side * reflection)
                .clipToBounds()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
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
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lit = highlighted || pressed
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .then(
                    if (lit) Modifier.background(
                        Brush.verticalGradient(listOf(Color(0x70FFFFFF), Color(0x1AFFFFFF), Color(0x3CFFFFFF)))
                    ) else Modifier
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { leading() }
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
            .glassCircle()
            .clip(CircleShape)
            .clickable(onClick = onClick),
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
        VitaRow(stringResource(R.string.artists), null, onClick = onArtists) { MenuIcon(Icons.Filled.Person) }
        VitaRow(stringResource(R.string.albums), null, onClick = onAlbums) { MenuIcon(Icons.Filled.Album) }
        VitaRow(stringResource(R.string.songs), null, onClick = onSongs) { MenuIcon(Icons.Filled.MusicNote) }
        VitaRow(stringResource(R.string.shuffle_all), null, onClick = onShuffleAll) { MenuIcon(Icons.Filled.Shuffle) }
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
            items(lib.artists, key = { it.name }) { a ->
                VitaRow(
                    title = a.name,
                    subtitle = stringResource(R.string.count_album_song, a.albumCount, a.songCount),
                    onClick = { onOpen(a) },
                ) { Art(a.rep, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun AlbumsScreen(lib: Library, screen: Screen.Albums, onOpen: (AlbumItem) -> Unit) {
    val albums = remember(lib, screen) {
        if (screen.artist == null) lib.albums else lib.albumsOf(screen.artist)
    }
    Column(Modifier.fillMaxSize()) {
        Header(screen.title)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
            items(albums, key = { it.albumId }) { al ->
                VitaRow(
                    title = al.name,
                    subtitle = al.artist + "  " + stringResource(R.string.count_song, al.songCount),
                    onClick = { onOpen(al) },
                ) { Art(al.rep, 160, Modifier.size(56.dp)) }
            }
        }
    }
}

@Composable
private fun SongsScreen(title: String, songs: List<Song>, playingId: Long?, onPlay: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Header(title)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, s ->
                VitaRow(
                    title = s.title,
                    subtitle = s.artist + " / " + s.album,
                    highlighted = s.id == playingId,
                    onClick = { onPlay(index) },
                ) { Art(s, 160, Modifier.size(56.dp)) }
            }
        }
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
private fun GlossButton(modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .height(54.dp)
            .glass(13.dp, pressed)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun ExtraButton(icon: ImageVector, labelRes: Int, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) Lime else Color.White
    Column(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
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
        val r = 11.dp.toPx()
        val trackH = 6.dp.toPx()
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
        drawCircle(Color(0x55000000), radius = r + 1.dp.toPx(), center = Offset(x, cy + 1.5.dp.toPx()))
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

@Composable
private fun PlayerScreen(pc: PlayerController, state: PlayerController.State, song: Song?) {
    var pos by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var showEq by remember { mutableStateOf(false) }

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

    val duration = maxOf(state.durationMs, song.durationMs).coerceAtLeast(1L)
    val shown = if (dragging) dragValue.toLong() else pos

    val info: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Text(song.artist, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(song.album, color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    val seek: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (song.trackNo > 0) song.trackNo.toString() else "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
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
            GlossButton(Modifier.weight(1f), onClick = { pc.previous() }) { TransportIcon(Transport.Prev) }
            GlossButton(Modifier.weight(1f), onClick = { pc.togglePlay() }) {
                TransportIcon(if (state.isPlaying) Transport.Pause else Transport.Play)
            }
            GlossButton(Modifier.weight(1f), onClick = { pc.next() }) { TransportIcon(Transport.Next) }
        }
    }

    val extras: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ExtraButton(Icons.Filled.GraphicEq, R.string.equalizer, false) { showEq = true }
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
        if (landscape) {
            // ジャケットの下端が戻るボタン (左下) に重ならないよう、下に 76dp の余白を残す
            val topPad = 12.dp
            val artSize = maxOf(120.dp, minOf(maxHeight - topPad - 76.dp, maxWidth * 0.40f))
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 28.dp, end = 28.dp, top = topPad),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                ArtWithReflection(song, artSize)
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                ) {
                    info()
                    seek()
                    controls()
                    extras()
                }
            }
        } else {
            val artSize = minOf(maxWidth * 0.68f, maxHeight * 0.32f)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 110.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ArtWithReflection(song, artSize)
                info()
                seek()
                controls()
                extras()
            }
        }
    }

    if (showEq) EqualizerDialog(onDismiss = { showEq = false })
}

@Composable
private fun EqualizerDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val eq = remember { PlaybackService.ensureEqualizer() }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.equalizer)) },
        text = {
            if (eq == null) {
                Text(stringResource(R.string.eq_unavailable))
            } else {
                val range = eq.bandLevelRange
                val min = range[0].toFloat()
                val max = range[1].toFloat()
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for (b in 0 until eq.numberOfBands.toInt()) {
                        val band = b.toShort()
                        var level by remember(b) { mutableFloatStateOf(eq.getBandLevel(band).toFloat()) }
                        val hz = eq.getCenterFreq(band) / 1000
                        val label = if (hz >= 1000) String.format(Locale.US, "%.1f kHz", hz / 1000f) else "$hz Hz"
                        Text(label, fontSize = 13.sp)
                        Slider(
                            value = level,
                            onValueChange = {
                                level = it
                                try {
                                    eq.setBandLevel(band, it.toInt().toShort())
                                } catch (e: Exception) {
                                }
                            },
                            onValueChangeFinished = {
                                ctx.getSharedPreferences(PlaybackService.EQ_PREFS, android.content.Context.MODE_PRIVATE)
                                    .edit().putInt("band$b", level.toInt()).apply()
                            },
                            valueRange = min..max,
                        )
                    }
                }
            }
        },
    )
}
