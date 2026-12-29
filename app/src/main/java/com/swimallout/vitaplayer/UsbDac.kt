package com.swimallout.vitaplayer

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** USB オーディオ機器 (DAC・イヤホン変換アダプタなど) を、Android のオーディオ機能を通さず直接使うための準備。 */
object UsbDac {
    var status by mutableStateOf("")
        private set

    /** いまDAC Directで出力しているときの説明 (例: 44100Hz / 16bit)。していなければ空。 */
    var activeDesc by mutableStateOf("")
        private set
    @Volatile var activeHandle: Long = 0L
    @Volatile var activeInfo: String = ""

    /** DAC Directで機器を確保 / 返したときに呼ぶ (自動停止の切り替え用)。メインスレッドで動く。 */
    var onClaimChanged: ((Boolean) -> Unit)? = null
    /** 機器が外れたなど、通信が切れたときに呼ぶ (再生を止める用)。 */
    var onLost: (() -> Unit)? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    fun notifyClaim(on: Boolean) { main.post { onClaimChanged?.invoke(on) } }
    /** アプリが前面にあるか。背景で止まっているときは、USB機器を Android に返す。 */
    @Volatile var foreground = false
        private set
    var onForeground: ((Boolean) -> Unit)? = null
    fun setForeground(on: Boolean) { foreground = on; main.post { onForeground?.invoke(on) } }
    fun notifyLost() { main.post { onLost?.invoke() } }

    /** いまの状態 (診断用): 速度, 1秒あたりのパケット数, 乱れ, 誤り など */
    fun diag(h: Long): String = try {
        val v = UsbNative.nStats(h)
        "速度${v[0]} ${v[1]}pps Underruns ${v[3]} 転送エラー${v[4]}(${v[5]}) errno${v[6]}\n$activeInfo"
    } catch (_: Throwable) { "" }

    private const val ACTION_PERMISSION = "com.swimallout.vitaplayer.USB_PERMISSION"

    class Alt(
        val ifNum: Int, val alt: Int, val channels: Int, val subslot: Int, val bitRes: Int,
        val rates: List<Int>, val rangeMin: Int, val rangeMax: Int,
        val epAddr: Int, val maxPacket: Int, val interval: Int, val uac2: Boolean, val termLink: Int = -1,
    ) {
        fun supportsRate(r: Int): Boolean =
            if (rates.isNotEmpty()) r in rates else if (rangeMax > 0) r in rangeMin..rangeMax else true // UAC2 は設定してみて確かめる
    }

    class Parsed(
        val alts: List<Alt>, val acIf: Int, val clockId: Int, val uac2: Boolean,
        val inTermClock: Map<Int, Int> = emptyMap(), val selectors: Map<Int, List<Int>> = emptyMap(), val sources: List<Int> = emptyList(),
    )

    fun findDevice(ctx: Context): UsbDevice? {
        val um = ctx.getSystemService(Context.USB_SERVICE) as UsbManager
        return um.deviceList.values.firstOrNull { d ->
            (0 until d.interfaceCount).any { i -> val f = d.getInterface(i); f.interfaceClass == UsbConstants.USB_CLASS_AUDIO && f.interfaceSubclass == 2 }
        }
    }

    fun hasPermission(ctx: Context): Boolean {
        val d = findDevice(ctx) ?: return false
        return (ctx.getSystemService(Context.USB_SERVICE) as UsbManager).hasPermission(d)
    }

    /** 使ってよいかを、システムの確認画面で聞く (アプリを開いているときに呼ぶ)。 */
    fun requestPermission(ctx: Context) {
        val app = ctx.applicationContext
        val um = app.getSystemService(Context.USB_SERVICE) as UsbManager
        val d = findDevice(app)
        if (d == null) { refreshStatus(app); return }
        if (um.hasPermission(d)) { refreshStatus(app); return }
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                try { app.unregisterReceiver(this) } catch (_: Throwable) {}
                refreshStatus(app)
            }
        }
        val f = IntentFilter(ACTION_PERMISSION)
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED) else app.registerReceiver(r, f)
        val pi = PendingIntent.getBroadcast(app, 0, Intent(ACTION_PERMISSION).setPackage(app.packageName), PendingIntent.FLAG_MUTABLE)
        um.requestPermission(d, pi)
    }

    /** USB オーディオ機器がつながっているか (ホームのDAC Directスイッチの表示用)。 */
    var connected by mutableStateOf(false)
        private set

    fun refreshConnected(ctx: Context) {
        connected = findDevice(ctx.applicationContext) != null
        if (!connected && UiSettings.usbDirect) UiSettings.usbDirect = false
    }

    private var watching = false
    fun watchAttach(ctx: Context) {
        if (watching) return
        watching = true
        val app = ctx.applicationContext
        val f = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                refreshConnected(app)
                // イヤホンを外したら、DAC Directはオフにする (次に使うときは、手動でオンにする)
                if (!connected && UiSettings.usbDirect) { UiSettings.usbDirect = false; UiSettings.save() }
                refreshStatus(app)
            }
        }
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED) else app.registerReceiver(r, f)
        refreshConnected(app)
    }

    /** DAC Directのオン・オフ。オンにするときは、いきなり大きな音が出ないよう、音量を 0 (ミュート) にする。 */
    fun setDirect(ctx: Context, on: Boolean) {
        if (on && !UiSettings.usbDirect) UiSettings.appVolume = 0f
        UiSettings.usbDirect = on
        UiSettings.save()
        if (on) requestPermission(ctx) else refreshStatus(ctx)
    }

    fun refreshStatus(ctx: Context) {
        status = when {
            !UiSettings.usbDirect -> ""
            !UsbNative.ensureLoaded() -> "この端末では USB DAC Directを使えません"
            else -> {
                val d = findDevice(ctx)
                if (d == null) "USB オーディオ機器がつながっていません"
                else if (!hasPermission(ctx)) "${d.productName ?: "USB機器"}: 使う許可が必要です (「許可を求める」を押してください)"
                else "${d.productName ?: "USB機器"}: 使えます。曲を再生すると、DAC Directで出力します"
            }
        }
    }

    fun postStatus(s: String) { status = s }

    // ---- 記述子の読み取り ----
    fun parse(raw: ByteArray): Parsed {
        val alts = ArrayList<Alt>()
        var i = 0
        var curIf = -1; var curAlt = 0; var curSub = -1
        var uac2 = false; var acIf = -1; var clockId = -1
        var numEp = 0
        // 作りかけの alt
        var ch = 0; var subslot = 0; var bitRes = 0
        var rates = ArrayList<Int>(); var rMin = 0; var rMax = 0
        var ep = -1; var mps = 0; var iv = 1; var havePcm = true; var tl = -1
        val inTermClock = HashMap<Int, Int>(); val selectors = HashMap<Int, List<Int>>(); val sources = ArrayList<Int>()
        fun flush() {
            if (curSub == 2 && curAlt > 0 && ep >= 0 && subslot > 0 && ch > 0 && havePcm) {
                alts += Alt(curIf, curAlt, ch, subslot, bitRes, rates.toList(), rMin, rMax, ep, mps, iv, uac2, tl)
            }
            tl = -1
            ch = 0; subslot = 0; bitRes = 0; rates = ArrayList(); rMin = 0; rMax = 0; ep = -1; mps = 0; iv = 1; havePcm = true
        }
        fun u8(k: Int) = raw[k].toInt() and 0xFF
        while (i + 2 <= raw.size) {
            val len = u8(i)
            if (len < 2 || i + len > raw.size) break
            when (u8(i + 1)) {
                4 -> {
                    flush()
                    curIf = u8(i + 2); curAlt = u8(i + 3)
                    numEp = u8(i + 4)
                    val cls = u8(i + 5); val sub = u8(i + 6)
                    curSub = if (cls == 1) sub else -1
                    if (cls == 1 && sub == 1) acIf = curIf
                }
                0x24 -> if (len >= 4) {
                    val st = u8(i + 2)
                    if (curSub == 1) {
                        if (st == 1 && len >= 5) uac2 = (u8(i + 3) or (u8(i + 4) shl 8)) >= 0x0200
                        if (st == 0x0A) { sources += u8(i + 3); if (clockId < 0) clockId = u8(i + 3) }
                        if (st == 0x02 && uac2 && len >= 8) inTermClock[u8(i + 3)] = u8(i + 7)
                        if (st == 0x0B && uac2 && len >= 6) {
                            val n = u8(i + 4)
                            selectors[u8(i + 3)] = (0 until n).mapNotNull { k -> if (i + 5 + k < raw.size) u8(i + 5 + k) else null }
                        }
                    } else if (curSub == 2) {
                        if (st == 1) {
                            tl = u8(i + 3)
                            if (uac2) { if (len >= 11) { ch = u8(i + 10); havePcm = (u8(i + 6) and 1) != 0 } }
                            else { if (len >= 7) havePcm = (u8(i + 5) or (u8(i + 6) shl 8)) == 1 }
                        } else if (st == 2) {
                            if (uac2) { if (len >= 6) { subslot = u8(i + 4); bitRes = u8(i + 5) } }
                            else if (len >= 8) {
                                ch = u8(i + 4); subslot = u8(i + 5); bitRes = u8(i + 6)
                                val n = u8(i + 7)
                                if (n == 0 && len >= 14) {
                                    rMin = u8(i + 8) or (u8(i + 9) shl 8) or (u8(i + 10) shl 16)
                                    rMax = u8(i + 11) or (u8(i + 12) shl 8) or (u8(i + 13) shl 16)
                                } else for (k in 0 until n) {
                                    val o = i + 8 + k * 3
                                    if (o + 2 < raw.size) rates += u8(o) or (u8(o + 1) shl 8) or (u8(o + 2) shl 16)
                                }
                            }
                        }
                    }
                }
                5 -> if (curSub == 2 && len >= 7) {
                    val addr = u8(i + 2); val attr = u8(i + 3)
                    if ((addr and 0x80) == 0 && (attr and 3) == 1 && ep < 0) {
                        ep = addr
                        val w = u8(i + 4) or (u8(i + 5) shl 8)
                        mps = (w and 0x7FF) * (1 + ((w shr 11) and 3))
                        iv = u8(i + 6)
                    }
                }
            }
            i += len
        }
        flush()
        return Parsed(alts, acIf, clockId, uac2, inTermClock, selectors, sources)
    }

    /** 開いて、曲の形式に合う設定で出力する準備をする。使えないときは null。 */
    class Out(
        val conn: UsbDeviceConnection, val intf: UsbInterface, val zero: UsbInterface?, val ac: UsbInterface?, val handle: Long,
        val subslot: Int, val bitRes: Int, val rate: Int, val channels: Int, val description: String,
    ) {
        fun close() {
            activeDesc = ""
            activeHandle = 0L
            notifyClaim(false)
            try { UsbNative.nClose(handle) } catch (_: Throwable) {}
            try { zero?.let { conn.setInterface(it) } } catch (_: Throwable) {}
            try { conn.releaseInterface(intf) } catch (_: Throwable) {}
            try { ac?.let { conn.releaseInterface(it) } } catch (_: Throwable) {}
            try { conn.close() } catch (_: Throwable) {}
        }
    }

    fun open(ctx: Context, rate: Int, wantBits: Int): Out? {
        if (!UsbNative.ensureLoaded()) { status = "この端末では USB DAC Directを使えません"; return null }
        val app = ctx.applicationContext
        val um = app.getSystemService(Context.USB_SERVICE) as UsbManager
        val dev = findDevice(app) ?: run { status = "USB オーディオ機器がつながっていません"; return null }
        if (!um.hasPermission(dev)) { status = "使う許可がありません (設定で「許可を求める」を押してください)"; return null }
        val conn = um.openDevice(dev) ?: run { status = "USB 機器を開けませんでした"; return null }
        try {
            val parsed = parse(conn.rawDescriptors)
            val name = dev.productName ?: "USB機器"
            val cands = parsed.alts.filter { it.channels == 2 && it.supportsRate(rate) }
            if (cands.isEmpty()) { status = "$name: この曲の形式 (${rate}Hz) に対応する設定が見つかりません"; conn.close(); return null }
            val ordered = cands.sortedWith(compareBy({ if (it.bitRes == wantBits) 0 else if (it.bitRes > wantBits) 1 else 2 }, { kotlin.math.abs(it.bitRes - wantBits) }))
            var last = ""
            var acIntf: UsbInterface? = null
            var curRate = 0; var clockUsed = -1
            for (a in ordered) {
                val intf = (0 until dev.interfaceCount).map { dev.getInterface(it) }.firstOrNull { it.id == a.ifNum && it.alternateSetting == a.alt } ?: continue
                // 先にサンプリングレートを設定する (UAC2)
                if (a.uac2) {
                    if (parsed.clockId < 0 || parsed.acIf < 0) { last = "クロックが見つかりません"; continue }
                    // 制御用のインターフェースを先に確保しないと、レートの設定が断られる (システムのドライバを外して確保する)
                    if (acIntf == null) {
                        val ai = (0 until dev.interfaceCount).map { dev.getInterface(it) }.firstOrNull { it.id == parsed.acIf }
                        if (ai != null && conn.claimInterface(ai, true)) acIntf = ai
                    }
                    val data = byteArrayOf(rate.toByte(), (rate shr 8).toByte(), (rate shr 16).toByte(), (rate shr 24).toByte())
                    // この入力端子が使うクロック (切り替えがあるときは、いま選ばれているもの)
                    var clk = parsed.inTermClock[a.termLink] ?: parsed.clockId
                    val sel = parsed.selectors[clk]
                    if (sel != null && sel.isNotEmpty()) {
                        val pin = ByteArray(1)
                        if (conn.controlTransfer(0xA1, 0x01, 0x0100, (clk shl 8) or parsed.acIf, pin, 1, 1000) == 1) {
                            val k = (pin[0].toInt() and 0xFF) - 1
                            if (k in sel.indices) clk = sel[k]
                        } else clk = sel[0]
                    }
                    val wIndex = (clk shl 8) or parsed.acIf
                    val r = conn.controlTransfer(0x21, 0x01, 0x0100, wIndex, data, 4, 1000)
                    if (r < 0) { last = "レートを設定できません"; continue }
                    val got = ByteArray(4)
                    val g = conn.controlTransfer(0xA1, 0x01, 0x0100, wIndex, got, 4, 1000)
                    if (g == 4) {
                        val cur = (got[0].toInt() and 0xFF) or ((got[1].toInt() and 0xFF) shl 8) or ((got[2].toInt() and 0xFF) shl 16) or ((got[3].toInt() and 0xFF) shl 24)
                        curRate = cur
                        if (cur != rate) { last = "${rate}Hz に対応していません (機器は ${cur}Hz のまま)"; continue }
                    } else curRate = -1
                    clockUsed = clk
                }
                if (!conn.claimInterface(intf, true)) { last = "インターフェースを確保できません"; continue }
                if (!conn.setInterface(intf)) { conn.releaseInterface(intf); last = "設定を切り替えられません"; continue }
                if (!a.uac2) {
                    // UAC1: レートはエンドポイントに設定する
                    val data = byteArrayOf(rate.toByte(), (rate shr 8).toByte(), (rate shr 16).toByte())
                    conn.controlTransfer(0x22, 0x01, 0x0100, a.epAddr, data, 3, 1000)
                }
                val frameBytes = a.subslot * 2
                val h = UsbNative.nOpen(conn.fileDescriptor, a.epAddr, a.maxPacket, a.interval, rate, frameBytes, 400)
                if (h == 0L) { conn.releaseInterface(intf); last = "出力を開始できません"; continue }
                val desc = "$name: DAC Directで出力中 (${rate}Hz / ${a.bitRes}bit)"
                status = desc
                activeDesc = "${rate}Hz / ${a.bitRes}bit"
                activeInfo = "alt${a.alt} スロット${a.subslot}B/${a.bitRes}bit 最大${a.maxPacket}B 間隔${a.interval} クロック${clockUsed} 機器のレート${if (curRate > 0) curRate.toString() else "不明"} 端子${a.termLink} UAC${if (a.uac2) 2 else 1}"
                activeHandle = h
                notifyClaim(true)
                val zero = (0 until dev.interfaceCount).map { dev.getInterface(it) }.firstOrNull { it.id == a.ifNum && it.alternateSetting == 0 }
                return Out(conn, intf, zero, acIntf, h, a.subslot, a.bitRes, rate, 2, desc)
            }
            try { acIntf?.let { conn.releaseInterface(it) } } catch (_: Throwable) {}
            status = "$name: DAC Directにできませんでした ($last)"
        } catch (e: Throwable) {
            status = "USB DAC Directにできませんでした"
        }
        try { conn.close() } catch (_: Throwable) {}
        return null
    }
}
