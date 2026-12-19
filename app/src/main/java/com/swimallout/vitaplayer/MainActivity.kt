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
        player = PlayerController(this)
        setContent {
            VitaApp(player, resumeTick.intValue)
        }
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
