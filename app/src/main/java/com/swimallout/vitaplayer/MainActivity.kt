package com.swimallout.vitaplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf

class MainActivity : ComponentActivity() {

    private val resumeTick = mutableIntStateOf(0)
    private lateinit var player: PlayerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val crashFile = java.io.File(filesDir, "crash.txt")
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { crashFile.writeText(android.util.Log.getStackTraceString(e).take(3500)) } catch (_: Throwable) {}
            prev?.uncaughtException(t, e)
        }
        if (crashFile.exists()) {
            val txt = try { crashFile.readText() } catch (_: Throwable) { "" }
            crashFile.delete()
            if (txt.isNotBlank()) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("前回のエラー (スクリーンショットを送ってください)")
                    .setMessage(txt)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
        // 起動直後の窓の色を、設定した背景に合わせる (設定を読む前は紫が見えてしまうため)
        UiSettings.load(this)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Theme.windowColor(this)))
        player = PlayerController(this)
        setContent {
            VitaApp(player, resumeTick.intValue)
        }
    }

    /** Bit-perfect中は本体の音量ボタンが効かないので、アプリの音量を上げ下げする。 */
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (((UiSettings.bitPerfect && BitPerfect.status.contains("出力中")) || (UiSettings.usbDirect && UsbDac.status.contains("DAC Directで出力中"))) &&
            (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            val d = if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP) 0.03f else -0.03f
            UiSettings.appVolume = (UiSettings.appVolume + d).coerceIn(0f, 1f)
            UiSettings.save()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStart() {
        super.onStart()
        UsbDac.setForeground(true)
    }

    override fun onStop() {
        UsbDac.setForeground(false)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        // 戻ってきたときにライブラリを再スキャンする
        resumeTick.intValue++
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
