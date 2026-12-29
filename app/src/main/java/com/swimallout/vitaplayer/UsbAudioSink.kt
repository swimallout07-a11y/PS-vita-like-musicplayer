package com.swimallout.vitaplayer

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 曲の音 (PCM) を、Android のオーディオ機能ではなく、USB の DAC へ直接送る出力。
 * 設定がオフ・機器が使えないときは、そのまま普通の出力 (delegate) を使う。
 */
class UsbAudioSink(private val ctx: Context, private val delegate: AudioSink) : ForwardingAudioSink(delegate) {

    private var out: UsbDac.Out? = null
    private var usb = false
    private var inFormat: Format? = null
    private var started = false
    private var startUs = 0L
    private var resumeBaseUs = -1L
    private var inputEnded = false
    private val handler = Handler(Looper.getMainLooper())
    private val idleClose = Runnable { closeForIdle() }
    private var scratch = ByteArray(0)
    private var playing = false
    private var wishDirect = false
    private var lastFormat: Format? = null
    private var rampFrames = 0L

    init {
        UsbDac.onForeground = { fg ->
            if (usb) {
                if (fg) {
                    handler.removeCallbacks(idleClose)
                    if (out == null && ensureOpen()) out?.let { UsbNative.nPaused(it.handle, !playing) }
                } else if (!playing) scheduleIdle(3_000)
            }
        }
    }

    /** 前面にいないときだけ、止めてしばらくしたら機器を返す。 */
    private fun scheduleIdle(ms: Long) {
        handler.removeCallbacks(idleClose)
        if (!UsbDac.foreground) handler.postDelayed(idleClose, ms)
    }

    private fun inBytes(enc: Int) = when (enc) {
        C.ENCODING_PCM_16BIT -> 2
        C.ENCODING_PCM_24BIT -> 3
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
        else -> 0
    }

    private fun wantBits(enc: Int) = if (enc == C.ENCODING_PCM_16BIT) 16 else 24

    override fun configure(inputFormat: Format, specifiedBufferSize: Int, outputChannels: IntArray?) {
        handler.removeCallbacks(idleClose)
        wishDirect = UiSettings.usbDirect
        lastFormat = inputFormat
        val ok = UiSettings.usbDirect &&
            inputFormat.sampleMimeType == MimeTypes.AUDIO_RAW &&
            inBytes(inputFormat.pcmEncoding) > 0 &&
            inputFormat.channelCount in 1..2 && outputChannels == null
        if (ok) {
            val o = out
            if (o != null && o.rate == inputFormat.sampleRate && !UsbNative.nDead(o.handle)) {
                UsbNative.nFlush(o.handle)
            } else {
                closeOut()
                out = UsbDac.open(ctx, inputFormat.sampleRate, wantBits(inputFormat.pcmEncoding))
            }
            if (out != null) {
                if (!usb) { try { delegate.reset() } catch (_: Throwable) {} }
                usb = true
                this.inFormat = inputFormat
                started = false; inputEnded = false; resumeBaseUs = -1L
                return
            }
        }
        // 使えないときは、いつもの出力にする
        if (usb) { closeOut(); usb = false }
        else if (out != null) closeOut()
        super.configure(inputFormat, specifiedBufferSize, outputChannels)
    }

    private fun closeOut() {
        out?.close()
        out = null
    }

    private fun positionUs(): Long {
        val o = out ?: return C.TIME_UNSET
        return startUs + UsbNative.nPlayed(o.handle) * 1_000_000L / o.rate
    }

    /** 止めたまま長く置いたら、機器を Android に返す (ほかのアプリの音が出せるように)。 */
    private fun closeForIdle() {
        val o = out ?: return
        if (!usb || UsbDac.foreground) return
        val pos = if (started) positionUs() else C.TIME_UNSET
        val lostFrames = UsbNative.nBuffered(o.handle) / (o.subslot * 2)
        resumeBaseUs = if (pos != C.TIME_UNSET) pos + lostFrames * 1_000_000L / o.rate else -1L
        closeOut()
        UsbDac.postStatus("使っていないので、USB 機器を Android に返しました (再生で自動的に戻ります)")
    }

    private fun ensureOpen(): Boolean {
        if (out != null) return true
        val f = inFormat ?: return false
        val o = UsbDac.open(ctx, f.sampleRate, wantBits(f.pcmEncoding)) ?: return false
        out = o
        if (resumeBaseUs >= 0) { startUs = resumeBaseUs; started = true; resumeBaseUs = -1L }
        return true
    }

    override fun play() {
        playing = true
        if (!usb) { super.play(); return }
        handler.removeCallbacks(idleClose)
        if (ensureOpen()) UsbNative.nPaused(out!!.handle, false)
    }

    override fun pause() {
        playing = false
        if (!usb) { super.pause(); return }
        out?.let { UsbNative.nPaused(it.handle, true) }
        scheduleIdle(5_000)
    }

    override fun flush() {
        if (!usb) { super.flush(); return }
        out?.let { UsbNative.nFlush(it.handle) }
        started = false; inputEnded = false; resumeBaseUs = -1L; rampFrames = 0
    }

    override fun reset() {
        if (!usb) { super.reset(); return }
        out?.let { UsbNative.nFlush(it.handle) }
        started = false; inputEnded = false; rampFrames = 0
        scheduleIdle(10_000)
    }

    /** サービスを終えるときなど、すぐに機器を返す。 */
    fun closeNow() {
        handler.removeCallbacks(idleClose)
        closeOut()
        usb = false
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long {
        if (!usb) return super.getCurrentPositionUs(sourceEnded)
        if (!started || out == null) return AudioSink.CURRENT_POSITION_NOT_SET
        return positionUs()
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        // 再生の途中でDAC Directをオン・オフしたら、いったん出力を作り直す (再生位置はそのまま)
        if (UiSettings.usbDirect != wishDirect) {
            wishDirect = UiSettings.usbDirect
            throw AudioSink.WriteException(PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED, lastFormat ?: Format.Builder().build(), true)
        }
        if (!usb) return super.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
        val f = inFormat!!
        if (!ensureOpen()) {
            closeOut()
            throw AudioSink.WriteException(PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED, f, true)
        }
        if (UsbNative.nDead(out!!.handle)) {
            // 通信が切れた (機器が外れたなど)。スピーカーから急に鳴らないよう、再生を止める
            val d = UsbDac.diag(out!!.handle)
            closeOut()
            UsbDac.postStatus("USB 機器との通信が切れました ($d)")
            UsbDac.notifyLost()
            return false
        }
        val o = out!!
        inputEnded = false
        // 再生中なのに止まったままになるのを防ぐ (形式が変わった直後など、play() がもう一度呼ばれないことがある)
        UsbNative.nPaused(o.handle, !playing)
        if (!started) { startUs = presentationTimeUs; started = true }
        val ib = inBytes(f.pcmEncoding)
        val inCh = f.channelCount
        val inFrame = ib * inCh
        val outFrame = o.subslot * 2
        val framesIn = buffer.remaining() / inFrame
        if (framesIn <= 0) { buffer.position(buffer.limit()); return true }
        val framesOut = UsbNative.nFree(o.handle) / outFrame
        val n = minOf(framesIn, framesOut)
        if (n <= 0) return false
        if (scratch.size < n * outFrame) scratch = ByteArray(n * outFrame)
        convert(buffer, n, f.pcmEncoding, inCh, o.subslot, o.bitRes)
        val w = UsbNative.nWrite(o.handle, scratch, 0, n * outFrame)
        val framesDone = w / outFrame
        buffer.position(buffer.position() + framesDone * inFrame)
        return !buffer.hasRemaining()
    }

    private fun convert(src: ByteBuffer, frames: Int, enc: Int, inCh: Int, subslot: Int, bitRes: Int) {
        val b = src.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var pos = b.position()
        val baseGain = UiSettings.volumeGain()
        val rampLen = (out?.rate ?: 44100) * 3L / 100   // 曲の頭の 30ms で音量を上げる (プツッという音を防ぐ)
        val rampStart = rampFrames
        rampFrames += frames
        val gain = baseGain
        val useGain = true
        var o = 0
        val dst = scratch
        for (fr in 0 until frames) {
            var l = 0L; var r = 0L
            for (c in 0 until 2) {
                val srcCh = if (c < inCh) c else 0
                val v: Long = when (enc) {
                    C.ENCODING_PCM_16BIT -> (b.getShort(pos + srcCh * 2).toLong()) shl 16
                    C.ENCODING_PCM_24BIT -> {
                        val p = pos + srcCh * 3
                        val x = (b.get(p).toInt() and 0xFF) or ((b.get(p + 1).toInt() and 0xFF) shl 8) or (b.get(p + 2).toInt() shl 16)
                        x.toLong() shl 8
                    }
                    C.ENCODING_PCM_32BIT -> b.getInt(pos + srcCh * 4).toLong()
                    else -> {
                        val fl = b.getFloat(pos + srcCh * 4).coerceIn(-1f, 1f)
                        Math.round(fl.toDouble() * 2147483647.0)
                    }
                }
                val rf = if (rampStart + fr < rampLen) (rampStart + fr).toDouble() / rampLen else 1.0
                val g = if (useGain) Math.round(v * gain.toDouble() * rf) else v
                if (c == 0) l = g else r = g
            }
            pos += inCh * when (enc) { C.ENCODING_PCM_16BIT -> 2; C.ENCODING_PCM_24BIT -> 3; else -> 4 }
            for (v in longArrayOf(l, r)) {
                when (subslot) {
                    2 -> {
                        val x = ((v + 0x8000L) shr 16).coerceIn(-32768L, 32767L).toInt()
                        dst[o++] = x.toByte(); dst[o++] = (x shr 8).toByte()
                    }
                    3 -> {
                        val x = ((v + 0x80L) shr 8).coerceIn(-8388608L, 8388607L).toInt()
                        dst[o++] = x.toByte(); dst[o++] = (x shr 8).toByte(); dst[o++] = (x shr 16).toByte()
                    }
                    else -> {
                        val x = if (bitRes >= 32) v.coerceIn(-2147483648L, 2147483647L).toInt()
                        else (((v + 0x80L) shr 8).coerceIn(-8388608L, 8388607L).toInt() shl 8)
                        dst[o++] = x.toByte(); dst[o++] = (x shr 8).toByte(); dst[o++] = (x shr 16).toByte(); dst[o++] = (x shr 24).toByte()
                    }
                }
            }
        }
    }

    override fun playToEndOfStream() {
        if (!usb) { super.playToEndOfStream(); return }
        inputEnded = true
    }

    override fun isEnded(): Boolean {
        if (!usb) return super.isEnded()
        val o = out ?: return inputEnded
        return inputEnded && UsbNative.nBuffered(o.handle) == 0
    }

    override fun hasPendingData(): Boolean {
        if (!usb) return super.hasPendingData()
        val o = out ?: return false
        return UsbNative.nBuffered(o.handle) > 0
    }

    override fun handleDiscontinuity() {
        if (!usb) super.handleDiscontinuity()
    }
}
