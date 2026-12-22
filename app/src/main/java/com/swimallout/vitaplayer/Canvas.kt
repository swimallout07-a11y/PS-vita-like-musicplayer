package com.swimallout.vitaplayer

import android.content.Context
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import java.io.File

/**
 * 動くジャケット: 端末内の動画ファイルをアルバムごとに登録して、ジャケットの代わりにループ再生する。
 * (オンラインからの取得はしない。動画は選んだものをアプリ内にコピーして使う)
 */
object CanvasStore {
    /** 変更を画面に伝えるためのカウンタ */
    var version by mutableIntStateOf(0)
        private set

    private fun dir(ctx: Context) = File(ctx.filesDir, "canvas").apply { mkdirs() }
    private fun key(song: Song) = "a${song.albumId}.mp4"

    fun fileOf(ctx: Context, song: Song?): File? {
        if (song == null) return null
        @Suppress("UNUSED_EXPRESSION") version
        val f = File(dir(ctx), key(song))
        return f.takeIf { it.isFile && it.length() > 0 }
    }

    fun count(ctx: Context): Int {
        @Suppress("UNUSED_EXPRESSION") version
        return dir(ctx).listFiles()?.size ?: 0
    }

    fun set(ctx: Context, song: Song, uri: Uri): Boolean {
        return try {
        val tmp = File(dir(ctx), key(song) + ".tmp")
        ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            ?: return false
        val dst = File(dir(ctx), key(song))
        dst.delete()
        val ok = tmp.renameTo(dst)
        version++
        ok
        } catch (e: Exception) {
            false
        }
    }

    fun remove(ctx: Context, song: Song) {
        File(dir(ctx), key(song)).delete()
        version++
    }

    fun clear(ctx: Context) {
        dir(ctx).listFiles()?.forEach { it.delete() }
        version++
    }
}

/** 音なし・ループの動画。最初のフレームが出るまでは透明で、出たらふわっと表示する。 */
@Composable
fun CanvasVideo(file: File, playing: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var fg by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(owner) {
        val ob = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_START) fg = true
            if (e == Lifecycle.Event.ON_STOP) fg = false
        }
        owner.lifecycle.addObserver(ob)
        onDispose { owner.lifecycle.removeObserver(ob) }
    }
    var ready by remember(file) { mutableStateOf(false) }
    val exo = remember(file) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setMaxVideoFrameRate(30).setMaxVideoSize(1080, 1080).build()
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            playWhenReady = false
            prepare()
        }
    }
    DisposableEffect(exo) {
        val l = object : Player.Listener {
            override fun onRenderedFirstFrame() { ready = true }
        }
        exo.addListener(l)
        onDispose { exo.removeListener(l); exo.release() }
    }
    val go = playing && fg
    LaunchedEffect(go, exo) { exo.playWhenReady = go }
    val a by animateFloatAsState(if (ready) 1f else 0f, tween(500), label = "canvasAlpha")
    AndroidView(
        factory = { c ->
            AspectRatioFrameLayout(c).apply {
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                val tv = TextureView(c).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
                addView(tv)
                exo.setVideoTextureView(tv)
            }
        },
        modifier = modifier.graphicsLayer { alpha = a },
    )
}
