package com.swimallout.vitaplayer

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** イコライザーの設定。UI と再生処理 (同じプロセス) で共有する。 */
object EqState {
    const val PREFS = "eq5"
    const val MAX_DB = 12f
    val freqs = floatArrayOf(60f, 230f, 910f, 3600f, 14000f)
    const val PRESET_CUSTOM = 5

    // オフ / ヘビー / ポップス / ジャズ / ユニーク
    private val presets = arrayOf(
        floatArrayOf(0f, 0f, 0f, 0f, 0f),
        floatArrayOf(6f, 4f, -1f, 2f, 4f),
        floatArrayOf(-1f, 2f, 4f, 2f, -1f),
        floatArrayOf(3f, 2f, -2f, 2f, 4f),
        floatArrayOf(5f, -2f, -4f, 3f, 6f),
    )

    @Volatile
    var preset = 0
        private set

    @Volatile
    var gains = FloatArray(freqs.size)
        private set
    val version = AtomicInteger(0)
    private var loaded = false

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        gains = FloatArray(freqs.size) { p.getFloat("g$it", 0f).coerceIn(-MAX_DB, MAX_DB) }
        preset = p.getInt("preset", if (gains.any { it != 0f }) PRESET_CUSTOM else 0)
        loaded = true
        version.incrementAndGet()
    }

    fun applyPreset(context: Context, index: Int) {
        gains = presets[index].copyOf()
        preset = index
        version.incrementAndGet()
        save(context)
    }

    fun set(index: Int, db: Float) {
        val g = gains.copyOf()
        g[index] = db.coerceIn(-MAX_DB, MAX_DB)
        gains = g
        preset = PRESET_CUSTOM
        version.incrementAndGet()
    }

    fun save(context: Context) {
        val e = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        gains.forEachIndexed { i, v -> e.putFloat("g$i", v) }
        e.putInt("preset", preset)
        e.apply()
    }

    fun reset(context: Context) = applyPreset(context, 0)
}

/**
 * 5バンドのピーキングEQ (RBJ biquad)。ExoPlayer の音声処理の途中で動くので、
 * 端末のオーディオエフェクトを使わず、無音になる問題を起こさない。
 * 16bit / float 以外の形式は何もせず素通しする。
 */
class EqProcessor : BaseAudioProcessor() {

    private var channels = 0
    private var sampleRate = 0
    private var encoding = C.ENCODING_INVALID
    private var appliedVersion = -1

    // 係数 [band][b0,b1,b2,a1,a2] と、チャンネルごとの状態 [ch][band][z1,z2]
    private var coef = Array(EqState.freqs.size) { DoubleArray(5) }
    private var active = BooleanArray(EqState.freqs.size)
    private var state = emptyArray<Array<DoubleArray>>()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        channels = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        encoding = inputAudioFormat.encoding
        appliedVersion = -1
        return inputAudioFormat
    }

    override fun onFlush() {
        state = Array(channels) { Array(EqState.freqs.size) { DoubleArray(2) } }
        appliedVersion = -1
    }

    private fun recompute() {
        val v = EqState.version.get()
        val g = EqState.gains
        for (i in EqState.freqs.indices) {
            val db = g[i].toDouble()
            val f = EqState.freqs[i].toDouble()
            if (kotlin.math.abs(db) < 0.05 || f >= sampleRate / 2.0) {
                active[i] = false
                continue
            }
            val a = 10.0.pow(db / 40.0)
            val w0 = 2.0 * PI * f / sampleRate
            val alpha = sin(w0) / (2.0 * 1.0)
            val c = cos(w0)
            val a0 = 1.0 + alpha / a
            coef[i][0] = (1.0 + alpha * a) / a0
            coef[i][1] = (-2.0 * c) / a0
            coef[i][2] = (1.0 - alpha * a) / a0
            coef[i][3] = (-2.0 * c) / a0
            coef[i][4] = (1.0 - alpha / a) / a0
            active[i] = true
        }
        appliedVersion = v
    }

    private fun process(x0: Double, ch: Int): Double {
        var x = x0
        val st = state[ch]
        for (b in coef.indices) {
            if (!active[b]) continue
            val k = coef[b]
            val s = st[b]
            val y = k[0] * x + s[0]
            s[0] = k[1] * x - k[3] * y + s[1]
            s[1] = k[2] * x - k[4] * y
            x = y
        }
        return x
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        if (state.size != channels) onFlush()
        if (appliedVersion != EqState.version.get()) recompute()
        val out = replaceOutputBuffer(size)
        // Bit-perfectのときは EQ を通さない。音量だけ、アプリ内の音量 (100%未満のとき) をかける
        val vol = if (UiSettings.bitPerfect) UiSettings.volumeGain() else 1f
        val anyActive = !UiSettings.bitPerfect && active.any { it }
        if (!anyActive && vol >= 0.999f) {
            out.put(inputBuffer)
        } else if (encoding == C.ENCODING_PCM_16BIT) {
            var ch = 0
            while (inputBuffer.remaining() >= 2) {
                val s = inputBuffer.short.toDouble()
                val y = (if (anyActive) process(s, ch) else s).times(vol).coerceIn(-32768.0, 32767.0)
                out.putShort(y.toInt().toShort())
                ch = (ch + 1) % channels
            }
        } else {
            var ch = 0
            while (inputBuffer.remaining() >= 4) {
                val s = inputBuffer.float.toDouble()
                val y = (if (anyActive) process(s, ch) else s).times(vol).coerceIn(-1.0, 1.0)
                out.putFloat(y.toFloat())
                ch = (ch + 1) % channels
            }
        }
        out.flip()
    }
}
