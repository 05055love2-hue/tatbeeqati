package com.abunawaf.icons

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** التحديث التلقائي: يشوف آخر نسخة، ينزّلها، ويفتح التركيب */
object Updater {
    private const val BASE = "https://raw.githubusercontent.com/05055love2-hue/tatbeeqati/test-apk-icons-app/"
    /** idle, checking, none, fail, loading, ready */
    var state = "idle"; set(v) { field = v; Engine.tell() }
    var percent = 0; set(v) { field = v; Engine.tell() }
    private var file: File? = null
    private val ui = Handler(Looper.getMainLooper())

    private fun conn(u: String) = (URL(u).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000; readTimeout = 20000; useCaches = false
        if (responseCode != 200) throw java.io.IOException("http $responseCode")
    }

    fun auto(c: Context) {
        if (System.currentTimeMillis() - Engine.prefs.getLong("check", 0) < 12 * 3600_000L || state == "loading" || state == "ready") return
        check(c, true)
    }

    fun check(c: Context, quiet: Boolean) {
        if (state == "checking" || state == "loading") return
        if (state == "ready") { install(c); return }
        val app = c.applicationContext
        state = if (quiet) "idle" else "checking"
        thread {
            try {
                val j = JSONObject(conn(BASE + "version.json?t=" + System.currentTimeMillis()).inputStream.bufferedReader().readText())
                Engine.prefs.edit().putLong("check", System.currentTimeMillis()).apply()
                if (j.getInt("code") <= BuildConfig.VERSION_CODE) { ui.post { if (!quiet) state = "none" }; return@thread }
                ui.post { percent = 0; state = "loading" }
                val dir = File(app.cacheDir, "up").apply { deleteRecursively(); mkdirs() }
                val f = File(dir, "icons-${j.getInt("code")}.apk")
                val h = conn(BASE + j.getString("apk") + "?v=" + j.getInt("code"))
                val total = h.contentLength.coerceAtLeast(1)
                h.inputStream.use { i ->
                    f.outputStream().use { o ->
                        val b = ByteArray(65536); var got = 0
                        while (true) {
                            val n = i.read(b); if (n < 0) break
                            o.write(b, 0, n); got += n
                            val p = (got * 100L / total).toInt().coerceIn(0, 100)
                            if (p != percent) ui.post { percent = p }
                        }
                    }
                }
                if (f.length() != j.getLong("size")) throw java.io.IOException("size")
                file = f
                ui.post { state = "ready"; if (!quiet) install(c) }
            } catch (e: Exception) {
                ui.post { state = if (quiet) "idle" else "fail" }
            }
        }
    }

    fun install(c: Context) {
        val f = file ?: return
        runCatching {
            c.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(FileProvider.getUriForFile(c, c.packageName + ".files", f), "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { state = "fail" }
    }
}
