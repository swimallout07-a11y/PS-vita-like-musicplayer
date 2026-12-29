package com.swimallout.vitaplayer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C

/**
 * Bit-perfect出力 (Android 14 以降 / USB の DAC・イヤホン変換アダプタ向け)。
 * システムのミキサーによる音量変更・サンプリングレート変換・エフェクトを通さずに、曲のデータをそのまま USB 機器へ送る。
 * 端末や USB 機器が対応していないときは、何もせず今までどおり再生する。
 */
object BitPerfect {
    var status by mutableStateOf("")
        private set

    private var lastRate = 0
    private var lastEnc = C.ENCODING_INVALID
    private var applied: AudioDeviceInfo? = null

    private val usage: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()

    private fun usbDevice(am: AudioManager): AudioDeviceInfo? =
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }

    private fun androidEncoding(pcm: Int): Int = when (pcm) {
        C.ENCODING_PCM_24BIT -> AudioFormat.ENCODING_PCM_24BIT_PACKED
        C.ENCODING_PCM_32BIT -> AudioFormat.ENCODING_PCM_32BIT
        C.ENCODING_PCM_FLOAT -> AudioFormat.ENCODING_PCM_FLOAT
        else -> AudioFormat.ENCODING_PCM_16BIT
    }

    /** 曲が変わったとき (サンプリングレートが変わるとき) などに呼ぶ。 */
    fun apply(ctx: Context, sampleRate: Int, pcmEncoding: Int) {
        if (sampleRate > 0) { lastRate = sampleRate; lastEnc = pcmEncoding }
        reapply(ctx)
    }

    fun reapply(ctx: Context) {
        val app = ctx.applicationContext
        try {
            if (Build.VERSION.SDK_INT < 34) {
                status = if (UiSettings.bitPerfect) "Android 14 以降が必要です" else ""
                return
            }
            val am = app.getSystemService(AudioManager::class.java) ?: return
            val dev = usbDevice(am)
            // 前に設定していたものは、いったん解除する
            applied?.let { old -> try { am.clearPreferredMixerAttributes(usage, old) } catch (_: Throwable) {} }
            applied = null
            if (!UiSettings.bitPerfect) { status = ""; return }
            if (dev == null) { status = "USB 機器 (DAC やイヤホン変換アダプタ) がつながっていません"; return }
            val name = dev.productName?.toString().orEmpty()
            val supported = am.getSupportedMixerAttributes(dev).filter { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
            if (supported.isEmpty()) { status = "$name は、Bit-perfectに対応していません"; return }
            if (lastRate <= 0) { status = "$name: Bit-perfectに対応。曲を再生すると有効になります"; return }
            val enc = androidEncoding(lastEnc)
            val pick = supported.firstOrNull { it.format.sampleRate == lastRate && it.format.encoding == enc }
                ?: supported.firstOrNull { it.format.sampleRate == lastRate && it.format.encoding == AudioFormat.ENCODING_PCM_16BIT }
            if (pick == null) { status = "$name: この曲 (${lastRate}Hz) の形式には対応していません (通常の出力になります)"; return }
            val ok = am.setPreferredMixerAttributes(usage, dev, pick)
            if (ok) { applied = dev }
            status = if (ok) "$name: Bit-perfectで出力中 (${pick.format.sampleRate}Hz / ${bits(pick.format.encoding)})"
            else "$name: Bit-perfectにできませんでした (ほかのアプリが音を出していると失敗することがあります)"
        } catch (e: Throwable) {
            status = "Bit-perfectにできませんでした"
        }
    }

    private fun bits(e: Int) = when (e) {
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> "24bit"
        AudioFormat.ENCODING_PCM_32BIT -> "32bit"
        AudioFormat.ENCODING_PCM_FLOAT -> "float"
        else -> "16bit"
    }

    /** USB 機器の抜き差しがあったときにも設定し直す。 */
    fun watchDevices(ctx: Context) {
        val app = ctx.applicationContext
        val am = app.getSystemService(AudioManager::class.java) ?: return
        am.registerAudioDeviceCallback(object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) { reapply(app) }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) { reapply(app) }
        }, null)
    }
}
