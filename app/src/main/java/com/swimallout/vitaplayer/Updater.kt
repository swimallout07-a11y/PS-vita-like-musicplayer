package com.swimallout.vitaplayer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** GitHub の最新リリース (タグは build-番号) を調べて、APK をダウンロードしてインストールする。 */
object Updater {
    private const val LATEST = "https://api.github.com/repos/swimallout07-a11y/PS-vita-like-musicplayer/releases/latest"

    var message by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var newBuild by mutableStateOf(0)
        private set
    private var apkUrl = ""
    private var apkSize = 0L
    // 画面を移動してもダウンロードが続くように、画面とは別の場所で動かす
    private val scope = MainScope()

    fun currentVersion(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""

    fun currentBuild(ctx: Context): Int =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode.toInt()

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 30000
        setRequestProperty("User-Agent", "MusicVita")
        if (responseCode != 200) {
            val c = responseCode
            disconnect()
            throw java.io.IOException("HTTP $c")
        }
    }

    fun check(ctx: Context) {
        if (busy) return
        busy = true
        message = "確認中…"
        val cur = currentBuild(ctx)
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) { JSONObject(open(LATEST).inputStream.bufferedReader().use { it.readText() }) }
                val build = json.getString("tag_name").removePrefix("build-").toInt()
                val assets = json.getJSONArray("assets")
                val apk = (0 until assets.length()).map { assets.getJSONObject(it) }.first { it.getString("name").endsWith(".apk") }
                apkUrl = apk.getString("browser_download_url")
                apkSize = apk.getLong("size")
                newBuild = if (build > cur) build else 0
                val label = json.optString("name").ifBlank { "ビルド $build" }
                message = if (build > cur) "新しいバージョン ($label) があります" else "最新版です"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "確認できませんでした (通信を確認してください: ${e.message})"
            }
            busy = false
        }
    }

    fun downloadAndInstall(context: Context) {
        val ctx = context.applicationContext
        if (busy || newBuild == 0) return
        // 初回は「この提供元のアプリを許可」が必要
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            message = "表示された設定で許可をオンにして、戻ってからもう一度押してください"
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        busy = true
        message = "ダウンロード中… 0%"
        val dir = File(ctx.cacheDir, "update")
        val file = File(dir, "update-$newBuild.apk")
        val url = apkUrl
        val size = apkSize
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (file.length() != size) {
                        dir.deleteRecursively()
                        dir.mkdirs()
                        val part = File(dir, "part")
                        var done = 0L
                        var shown = 0
                        open(url).inputStream.use { input ->
                            part.outputStream().use { out ->
                                val buf = ByteArray(65536)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    done += n
                                    val pct = (done * 100 / size.coerceAtLeast(1)).toInt()
                                    if (pct != shown) { shown = pct; message = "ダウンロード中… $pct%" }
                                }
                            }
                        }
                        if (done != size || !part.renameTo(file)) throw java.io.IOException("途中で切れました")
                    }
                }
                message = "インストール画面を開きます (もう一度押すと再表示)"
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.update", file)
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "更新できませんでした: ${e.message}"
            }
            busy = false
        }
    }
}
