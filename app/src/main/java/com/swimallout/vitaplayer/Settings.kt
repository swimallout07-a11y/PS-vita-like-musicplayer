package com.swimallout.vitaplayer

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/** 見た目・再生まわりの設定 (SharedPreferences に保存)。 */
object UiSettings {
    private var prefs: SharedPreferences? = null

    // ガラス
    var opacity by mutableFloatStateOf(0.4f)      // 透明度 (大きいほど濃い)
    var refraction by mutableFloatStateOf(0.55f)  // 屈折 (光のにじみ)
    var reflection by mutableFloatStateOf(0.6f)   // 反射光の強さ
    var border by mutableStateOf(true)            // 縁の光 (枠)
    var tint by mutableIntStateOf(0xFFC890F8.toInt())
    var glow by mutableIntStateOf(0xFFFFFFFF.toInt())

    // 再生
    var aqua by mutableStateOf(true)                // 水のデザイン (オフで従来の見た目)
    var designCd by mutableStateOf(false)           // CDチェンジャー風デザイン
    var keepOn by mutableStateOf(false)
    var reflect by mutableStateOf(true)
    var sides by mutableStateOf(true)
    var fling by mutableFloatStateOf(1f)
    var restartOnPrev by mutableStateOf(true)
    var thumbAngle by mutableFloatStateOf(25f)
    var frontSize by mutableFloatStateOf(1.15f)
    var controlsY by mutableFloatStateOf(0f)
    var thumbDx by mutableFloatStateOf(0f)
    var thumbDy by mutableFloatStateOf(0f)

    // 動く背景
    var bgAnim by mutableStateOf(true)
    var bgSpeed by mutableFloatStateOf(1f)
    var bgBright by mutableFloatStateOf(1f)
    var indexBubble by mutableStateOf(true)

    // テーマカラー (0 = 初期の紫ピンク)
    var themeColor by mutableIntStateOf(0)
    var themeColor2 by mutableIntStateOf(0)
    // 背景画像
    var bgImageOn by mutableStateOf(false)
    var bgImageVer by mutableIntStateOf(0)
    var bgImgBlur by mutableFloatStateOf(8f)
    var bgImgBright by mutableFloatStateOf(0.8f)
    var bgImgSat by mutableFloatStateOf(1f)
    var bgImgTint by mutableFloatStateOf(0.15f)
    var bgImgPlayer by mutableStateOf(true)
    var bgMode by mutableIntStateOf(0)            // 0=テーマ色 1=システムに合わせて白/黒 2=黒 3=白
    var glowLeak by mutableStateOf(true)          // 最小化ジャケットから色が漏れる
    var glowLeakStrength by mutableFloatStateOf(1f)
    var glowSpread by mutableFloatStateOf(1f)
    var artBlurLevel by mutableIntStateOf(7)       // 縦長ジャケットの余白のぼかし (0〜10)
    var perspective by mutableFloatStateOf(1f)    // 遠近感の強さ
    var glowSpeed by mutableFloatStateOf(1f)
    var glowFloor by mutableStateOf(true)
    var floorStrength by mutableFloatStateOf(1f)    // 水面側の光の強さ
    var floorSpread by mutableFloatStateOf(1f)      // 水面側の光の広がり
    var waterSim by mutableStateOf(true)            // 水面を波のシミュレーションで描く (オフで従来の軽い描き方)
    var lyricsScale by mutableFloatStateOf(1f)      // 歌詞の文字の大きさ
    var waveAmp by mutableFloatStateOf(1f)          // 波の高さ
    var waveSpeed by mutableFloatStateOf(1f)        // 波の速さ
    var waveScale by mutableFloatStateOf(1f)        // 波の細かさ (大きいほど細かい波)
    var smoothGlow by mutableStateOf(false)         // 光・水面を60fpsで描く (既定は省電力の30fps)
    var lockAnim by mutableStateOf(true)            // 起動時に Vita 風のめくるロック画面を出す
    var bitPerfect by mutableStateOf(false)            // USB DAC へBit-perfect出力
    var usbDirect by mutableStateOf(false)             // USB DAC へDAC Direct (Android のオーディオを通さない)
    // アプリ内の音量 (USB DAC Direct・Bit-perfectのとき、本体の音量が効かないので、ここで調整する)。0〜1 の位置。-70dB〜0dB に割り当てる。
    var appVolume by mutableFloatStateOf(0.5f)
    var lockWait by mutableFloatStateOf(0.5f)         // 自動でめくれるまでの時間 (秒)
    var glowOff by mutableFloatStateOf(0.10f)       // 停止中の明るさ (消したランタン)
    var neon by mutableStateOf(true)                // 再生中、ジャケット自体を発光させる
    var neonStrength by mutableFloatStateOf(1f)
    var neonSpread by mutableFloatStateOf(1f)

    /** アプリ内音量の位置 (0〜1) を、掛ける倍率にする。0 はミュート、1 は 0dB。 */
    fun volumeGain(pos: Float = appVolume): Float = if (pos <= 0.001f) 0f else Math.pow(10.0, ((pos.coerceIn(0f, 1f) - 1f) * 70.0) / 20.0).toFloat()
    fun volumeLabel(pos: Float = appVolume): String = if (pos <= 0.001f) "ミュート" else "${Math.round((pos.coerceIn(0f, 1f) - 1f) * 70f)} dB"

    val tintColor get() = Color(tint)
    val glowColor get() = Color(glow)

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE)
        if (prefs != null) return
        prefs = p
        opacity = p.getFloat("opacity", opacity)
        refraction = p.getFloat("refraction", refraction)
        reflection = p.getFloat("reflection", reflection)
        border = p.getBoolean("border", border)
        tint = p.getInt("tint", tint)
        glow = p.getInt("glow", glow)
        aqua = p.getBoolean("aqua", aqua)
        designCd = p.getBoolean("designCd", designCd)
        keepOn = p.getBoolean("keepOn", keepOn)
        reflect = p.getBoolean("reflect", reflect)
        sides = p.getBoolean("sides", sides)
        fling = p.getFloat("fling", fling)
        restartOnPrev = p.getBoolean("restartOnPrev", restartOnPrev)
        thumbAngle = p.getFloat("thumbAngle", thumbAngle)
        frontSize = p.getFloat("frontSize", frontSize)
        controlsY = p.getFloat("controlsY", controlsY)
        thumbDx = p.getFloat("thumbDx", thumbDx)
        thumbDy = p.getFloat("thumbDy", thumbDy)
        bgAnim = p.getBoolean("bgAnim", bgAnim)
        bgSpeed = p.getFloat("bgSpeed", bgSpeed)
        bgBright = p.getFloat("bgBright", bgBright)
        indexBubble = p.getBoolean("indexBubble", indexBubble)
        themeColor = p.getInt("themeColor", themeColor)
        themeColor2 = p.getInt("themeColor2", themeColor2)
        bgImageOn = p.getBoolean("bgImageOn", bgImageOn)
        bgImageVer = p.getInt("bgImageVer", bgImageVer)
        bgImgBlur = p.getFloat("bgImgBlur", bgImgBlur)
        bgImgBright = p.getFloat("bgImgBright", bgImgBright)
        bgImgSat = p.getFloat("bgImgSat", bgImgSat)
        bgImgTint = p.getFloat("bgImgTint", bgImgTint)
        bgImgPlayer = p.getBoolean("bgImgPlayer", bgImgPlayer)
        bgMode = p.getInt("bgMode", bgMode)
        glowLeak = p.getBoolean("glowLeak", glowLeak)
        glowLeakStrength = p.getFloat("glowLeakStrength", glowLeakStrength)
        glowSpread = p.getFloat("glowSpread", glowSpread)
        perspective = p.getFloat("perspective", perspective)
        artBlurLevel = p.getInt("artBlurLevel", artBlurLevel)
        glowSpeed = p.getFloat("glowSpeed", glowSpeed)
        glowFloor = p.getBoolean("glowFloor", glowFloor)
        floorStrength = p.getFloat("floorStrength", floorStrength)
        floorSpread = p.getFloat("floorSpread", floorSpread)
        glowOff = p.getFloat("glowOff", glowOff)
        lockAnim = p.getBoolean("lockAnim", lockAnim)
        smoothGlow = p.getBoolean("smoothGlow", smoothGlow)
        lockWait = p.getFloat("lockWait", lockWait)
        bitPerfect = p.getBoolean("bitPerfect", bitPerfect)
        appVolume = p.getFloat("appVol2", appVolume)
        waterSim = p.getBoolean("waterSim", waterSim)
        lyricsScale = p.getFloat("lyricsScale", lyricsScale)
        waveAmp = p.getFloat("waveAmp", waveAmp)
        waveSpeed = p.getFloat("waveSpeed", waveSpeed)
        waveScale = p.getFloat("waveScale", waveScale)
        neon = p.getBoolean("neon", neon)
        neonStrength = p.getFloat("neonStrength", neonStrength)
        neonSpread = p.getFloat("neonSpread", neonSpread)
    }

    fun save() {
        prefs?.edit()
            ?.putFloat("opacity", opacity)?.putFloat("refraction", refraction)?.putFloat("reflection", reflection)
            ?.putBoolean("border", border)?.putInt("tint", tint)?.putInt("glow", glow)
            ?.putBoolean("aqua", aqua)?.putBoolean("designCd", designCd)?.putBoolean("keepOn", keepOn)?.putBoolean("reflect", reflect)?.putBoolean("sides", sides)
            ?.putFloat("fling", fling)?.putBoolean("restartOnPrev", restartOnPrev)?.putFloat("thumbAngle", thumbAngle)?.putFloat("frontSize", frontSize)?.putFloat("controlsY", controlsY)?.putFloat("thumbDx", thumbDx)?.putFloat("thumbDy", thumbDy)
            ?.putBoolean("bgAnim", bgAnim)?.putFloat("bgSpeed", bgSpeed)?.putFloat("bgBright", bgBright)?.putBoolean("indexBubble", indexBubble)
            ?.putInt("themeColor", themeColor)?.putInt("themeColor2", themeColor2)
            ?.putBoolean("bgImageOn", bgImageOn)?.putInt("bgImageVer", bgImageVer)
            ?.putFloat("bgImgBlur", bgImgBlur)?.putFloat("bgImgBright", bgImgBright)
            ?.putBoolean("bgImgPlayer", bgImgPlayer)?.putInt("bgMode", bgMode)?.putBoolean("glowLeak", glowLeak)?.putFloat("glowLeakStrength", glowLeakStrength)?.putFloat("glowSpread", glowSpread)?.putFloat("perspective", perspective)?.putInt("artBlurLevel", artBlurLevel)?.putFloat("glowSpeed", glowSpeed)?.putBoolean("glowFloor", glowFloor)?.putFloat("floorStrength", floorStrength)?.putFloat("floorSpread", floorSpread)?.putFloat("glowOff", glowOff)?.putBoolean("lockAnim", lockAnim)?.putBoolean("smoothGlow", smoothGlow)?.putFloat("lockWait", lockWait)?.putBoolean("waterSim", waterSim)?.putFloat("lyricsScale", lyricsScale)?.putFloat("waveAmp", waveAmp)?.putFloat("waveSpeed", waveSpeed)?.putFloat("waveScale", waveScale)?.putBoolean("neon", neon)?.putFloat("neonStrength", neonStrength)?.putFloat("neonSpread", neonSpread)?.putFloat("bgImgSat", bgImgSat)?.putFloat("bgImgTint", bgImgTint)?.putBoolean("bitPerfect", bitPerfect)?.putFloat("appVol2", appVolume)?.putBoolean("usbDirect", usbDirect)
            ?.apply()
    }

    fun resetGlass() {
        opacity = 0.4f; refraction = 0.55f; reflection = 0.6f; border = true
        tint = 0xFFC890F8.toInt(); glow = 0xFFFFFFFF.toInt()
        save()
    }
}

data class Playlist(val id: Long, val name: String, val songIds: List<Long>)

/** プレイリスト (端末内に JSON で保存)。 */
object PlaylistStore {
    val lists = mutableStateListOf<Playlist>()
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.getSharedPreferences("playlists", Context.MODE_PRIVATE).getString("json", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ids = o.getJSONArray("songs")
                lists += Playlist(o.getLong("id"), o.getString("name"), (0 until ids.length()).map { ids.getLong(it) })
            }
        } catch (_: Exception) {
        }
    }

    private fun save(ctx: Context) {
        val arr = JSONArray()
        for (p in lists) {
            arr.put(
                JSONObject().put("id", p.id).put("name", p.name)
                    .put("songs", JSONArray().apply { p.songIds.forEach { put(it) } })
            )
        }
        ctx.getSharedPreferences("playlists", Context.MODE_PRIVATE).edit().putString("json", arr.toString()).apply()
    }

    fun create(ctx: Context, name: String, songIds: List<Long> = emptyList()): Playlist {
        val p = Playlist(System.currentTimeMillis(), name.trim().ifBlank { "プレイリスト" }, songIds)
        lists += p
        save(ctx)
        return p
    }

    private fun update(ctx: Context, id: Long, f: (Playlist) -> Playlist) {
        val i = lists.indexOfFirst { it.id == id }
        if (i >= 0) {
            lists[i] = f(lists[i])
            save(ctx)
        }
    }

    fun rename(ctx: Context, id: Long, name: String) = update(ctx, id) { it.copy(name = name.trim().ifBlank { it.name }) }
    fun addAll(ctx: Context, id: Long, ids: List<Long>) = update(ctx, id) { it.copy(songIds = it.songIds + ids) }
    fun removeSong(ctx: Context, id: Long, index: Int) = update(ctx, id) {
        it.copy(songIds = it.songIds.filterIndexed { i, _ -> i != index })
    }

    fun delete(ctx: Context, id: Long) {
        lists.removeAll { it.id == id }
        save(ctx)
    }
}
