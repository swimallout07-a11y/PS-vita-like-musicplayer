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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
        NoteDecor()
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

        if (stack.size > 1) {
            BackButton(
                onClick = { stack.removeAt(stack.lastIndex) },
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding(),
            )
        }
        if (current != null && screen != Screen.Player) {
            Art(
                song = current,
                px = 240,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(76.dp)
                    .graphicsLayer {
                        rotationY = 14f
                        cameraDistance = 12f * density
                    }
                    .border(1.dp, Color.White.copy(alpha = 0.6f))
                    .clickable { stack.add(Screen.Player) },
            )
        }
    }
}

// ---------------------------------------------------------------- 共通パーツ

@Composable
private fun NoteDecor() {
    Canvas(Modifier.fillMaxSize()) {
        val c = Color.White.copy(alpha = 0.07f)
        drawCircle(c, radius = size.minDimension * 0.28f, center = Offset(size.width * 0.88f, size.height * 0.62f))
        drawRoundRect(
            c,
            topLeft = Offset(size.width * 0.90f, size.height * 0.18f),
            size = Size(size.width * 0.05f, size.height * 0.44f),
            cornerRadius = CornerRadius(20f, 20f),
        )
        drawCircle(c, radius = size.minDimension * 0.14f, center = Offset(size.width * 0.55f, size.height * 0.78f))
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
fun Art(song: Song?, px: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, song?.albumId, px) {
        value = if (song == null) null else ArtLoader.load(ctx, song, px)
    }
    val b = bmp
    if (b != null) {
        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxSize(0.5f))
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
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(if (highlighted) Color(0x33FFFFFF) else Color.Transparent)
                .clickable(onClick = onClick)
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
        HorizontalDivider(color = Color(0x22FFFFFF))
    }
}

@Composable
private fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = (-24).dp, y = 16.dp)
            .size(92.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFDD6AF0), Color(0xFFB040D6))))
            .clickable(onClick = onClick),
    ) {
        Canvas(Modifier.align(Alignment.Center).offset(x = 12.dp, y = (-8).dp).size(36.dp)) {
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(54.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE0A0F4), Color(0xFFB45AE0), Color(0xFF9A3FCB), Color(0xFFB765E2))
                )
            )
            .border(1.dp, Color(0x88FFFFFF), shape)
            .clickable(onClick = onClick),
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
            Slider(
                value = shown.toFloat().coerceIn(0f, duration.toFloat()),
                onValueChange = {
                    dragging = true
                    dragValue = it
                },
                onValueChangeFinished = {
                    pc.seekTo(dragValue.toLong())
                    pos = dragValue.toLong()
                    dragging = false
                },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Lime,
                    activeTrackColor = Color(0xFFE9F7B0),
                    inactiveTrackColor = Color(0x55FFFFFF),
                ),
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
            val artSize = minOf(maxHeight - 24.dp, maxWidth * 0.42f)
            Row(
                Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                TiltedArt(song, artSize)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    info()
                    seek()
                    controls()
                    extras()
                }
            }
        } else {
            val artSize = minOf(maxWidth * 0.7f, maxHeight * 0.38f)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 110.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TiltedArt(song, artSize)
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
private fun TiltedArt(song: Song, size: androidx.compose.ui.unit.Dp) {
    Art(
        song = song,
        px = 640,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationY = 12f
                cameraDistance = 14f * density
            },
    )
}

@Composable
private fun EqualizerDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val eq = PlaybackService.equalizer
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
