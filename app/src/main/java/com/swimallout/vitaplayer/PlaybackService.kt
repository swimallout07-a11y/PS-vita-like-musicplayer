package com.swimallout.vitaplayer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.collect.ImmutableList

class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private var usbSink: UsbAudioSink? = null

    override fun onCreate() {
        super.onCreate()
        EqState.load(this)
        UiSettings.load(this)

        // 端末のイコライザー効果は使わず、再生パイプライン内の自前EQを通す
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                val normal = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(EqProcessor()))
                    .build()
                return UsbAudioSink(applicationContext, normal).also { usbSink = it }
            }
        }

        val player = ExoPlayer.Builder(this, renderers)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.volume = 1f
        // Bit-perfect: 曲のサンプリングレートに合わせて USB 機器の出力形式を設定する
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onAudioInputFormatChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
            ) {
                BitPerfect.apply(applicationContext, format.sampleRate, format.pcmEncoding)
            }
        })
        BitPerfect.watchDevices(this)
        // DAC Directのあいだは、機器を確保した瞬間に Android が「イヤホンが抜けた」と判断して止めてしまうので、その自動停止を切る
        UsbDac.onClaimChanged = { claimed -> player.setHandleAudioBecomingNoisy(!claimed) }
        UsbDac.onLost = { player.pause(); UiSettings.usbDirect = false }

        HistoryRecorder(applicationContext, player)
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                // 再生できない形式のとき、無音のまま止まらないように知らせてスキップする
                Toast.makeText(applicationContext, getString(R.string.play_error), Toast.LENGTH_SHORT).show()
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
            }
        })

        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player).setSessionActivity(open).build()

        // Galaxy の Now Bar / ライブ通知に出るよう、メディア通知を整える
        val base = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.channel_playback)
            .build()
            .also { it.setSmallIcon(R.drawable.ic_stat_note) }
        setMediaNotificationProvider(
            object : MediaNotification.Provider {
                override fun createNotification(
                    mediaSession: MediaSession,
                    customLayout: ImmutableList<CommandButton>,
                    actionFactory: MediaNotification.ActionFactory,
                    onNotificationChangedCallback: MediaNotification.Provider.Callback,
                ): MediaNotification {
                    val n = base.createNotification(mediaSession, customLayout, actionFactory, onNotificationChangedCallback)
                    // Android 16 以降の「ライブ通知 (昇格された継続通知)」を要求
                    n.notification.extras.putBoolean("android.requestPromotedOngoing", true)
                    return n
                }

                override fun handleCustomCommand(
                    session: MediaSession,
                    action: String,
                    extras: android.os.Bundle,
                ): Boolean = base.handleCustomCommand(session, action, extras)
            }
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** アプリを履歴 (最近使ったアプリ) から消したら、音楽を止めて通知を消し、アプリのプロセスも終わらせる。次に開くときは新しく起動する。 */
    override fun onTaskRemoved(rootIntent: Intent?) {
        try {
            session?.player?.run {
                playWhenReady = false
                stop()
                clearMediaItems()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            (getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager).cancelAll()
            session?.run {
                player.release()
                release()
            }
            session = null
            usbSink?.closeNow()
        } catch (_: Exception) {
        }
        stopSelf()
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    override fun onDestroy() {
        usbSink?.closeNow()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
