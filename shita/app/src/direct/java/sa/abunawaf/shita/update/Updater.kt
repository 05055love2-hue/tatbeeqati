package sa.abunawaf.shita.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import sa.abunawaf.shita.BuildConfig
import sa.abunawaf.shita.data.Net
import sa.abunawaf.shita.data.WxError
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** التحديث من داخل التطبيق. أندرويد نفسه يرفض أي ملف مو موقّع بنفس مفتاحنا. */
object Updater {
    const val ENABLED = true
    private const val BASE = "https://raw.githubusercontent.com/05055love2-hue/tatbeeqati/shita-apk/"
    private const val EVERY = 6 * 3600_000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state
    private var sha = ""
    private var size = 0L
    private var lastTry = 0L

    private fun busy() = _state.value.let { it is UpdateState.Checking || it is UpdateState.Downloading || it is UpdateState.Installing }

    fun check(c: Context, manual: Boolean) {
        if (busy()) return
        val sp = c.getSharedPreferences("upd", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!manual && (now - sp.getLong("at", 0) < EVERY || now - lastTry < 30 * 60_000L || _state.value is UpdateState.Available)) return
        lastTry = now
        if (manual) _state.value = UpdateState.Checking
        scope.launch {
            val r = try {
                val o = JSONObject(Net.get(BASE + "version.json", 100_000))
                sp.edit().putLong("at", now).apply()
                if (o.getInt("code") > BuildConfig.VERSION_CODE) {
                    sha = o.getString("sha256"); size = o.getLong("size")
                    UpdateState.Available(o.getString("version"), o.optString("notes"))
                } else if (manual) UpdateState.Latest else UpdateState.Idle
            } catch (e: Exception) {
                if (!manual) UpdateState.Idle
                else UpdateState.Failed(if (e is WxError.Offline) e.message!! else "ما قدرت أتحقق من التحديث الحين")
            }
            // الفحص التلقائي ما يمسح نتيجة فحص طلبه المستخدم بنفسه
            if (manual || r is UpdateState.Available || _state.value is UpdateState.Idle) _state.value = r
        }
    }

    fun install(ctx: Context) {
        val c = ctx.applicationContext
        if (busy() || _state.value !is UpdateState.Available) return
        if (Build.VERSION.SDK_INT >= 26 && !c.packageManager.canRequestPackageInstalls()) {
            runCatching {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { _state.value = UpdateState.Failed("اسمح للشتاء بتثبيت التطبيقات من إعدادات الجوال") }
            return
        }
        _state.value = UpdateState.Downloading(0)
        scope.launch {
            val f = File(c.cacheDir, "update.apk")
            try {
                download(f)
                _state.value = UpdateState.Installing
                commit(c, f)
            } catch (e: Exception) {
                _state.value = UpdateState.Failed("ما اكتمل التحديث، جرّب مرة ثانية")
            } finally {
                f.delete()
            }
        }
    }

    private fun download(f: File) {
        val h = URL(BASE + "shita.apk").openConnection() as HttpURLConnection
        h.connectTimeout = 15_000; h.readTimeout = 60_000
        try {
            check(h.responseCode == 200)
            val md = MessageDigest.getInstance("SHA-256")
            var got = 0L
            h.inputStream.use { i -> f.outputStream().use { o ->
                val b = ByteArray(65_536)
                while (true) {
                    val n = i.read(b); if (n < 0) break
                    o.write(b, 0, n); md.update(b, 0, n); got += n
                    _state.value = UpdateState.Downloading(if (size > 0) (got * 100 / size).toInt().coerceIn(0, 100) else 0)
                }
            } }
            check(md.digest().joinToString("") { "%02x".format(it) } == sha)
        } finally { h.disconnect() }
    }

    private fun commit(c: Context, f: File) {
        val pi = c.packageManager.packageInstaller
        val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(c.packageName)
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = pi.createSession(p)
        pi.openSession(id).use { s ->
            s.openWrite("shita", 0, f.length()).use { o -> f.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            val fl = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            s.commit(PendingIntent.getBroadcast(c, id, Intent(c, InstallReceiver::class.java), fl).intentSender)
        }
    }

    fun failed(why: String) { _state.value = UpdateState.Failed(why) }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java)?.let { runCatching { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED -> Updater.failed("تراجعت عن التثبيت")
            else -> Updater.failed("ما قدر الجوال يركّب التحديث")
        }
    }
}
