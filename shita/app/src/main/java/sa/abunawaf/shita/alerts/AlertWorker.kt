package sa.abunawaf.shita.alerts

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import sa.abunawaf.shita.MainActivity
import sa.abunawaf.shita.R
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.Repo
import sa.abunawaf.shita.data.Store
import sa.abunawaf.shita.data.WxError
import java.util.concurrent.TimeUnit

object Notifier {
    fun allowed(c: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(c).areNotificationsEnabled()

    private fun channels(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java)
        AlertKind.entries.forEach { nm.createNotificationChannel(NotificationChannel(it.channel, it.title, NotificationManager.IMPORTANCE_DEFAULT)) }
        nm.createNotificationChannel(NotificationChannel("test", "إشعار تجريبي", NotificationManager.IMPORTANCE_DEFAULT))
    }

    @SuppressLint("MissingPermission")
    fun post(c: Context, id: Int, channel: String, title: String, body: String): Boolean {
        if (!allowed(c)) return false
        channels(c)
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, channel).setSmallIcon(R.drawable.ic_notif).setColor(0xFF2E5585.toInt())
            .setContentTitle(title).setContentText(body).setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open).setAutoCancel(true).build()
        return runCatching { NotificationManagerCompat.from(c).notify(id, n) }.isSuccess
    }

    /** يرسل التنبيهات الجديدة بس، وما يكرر نفس التنبيه لنفس اليوم */
    fun send(c: Context, store: Store, f: Forecast, nowMs: Long): Int {
        if (!allowed(c)) return 0
        val sent = store.sent
        val fresh = AlertEngine.evaluate(f, store.alerts, Fmt(store.settings, f.offset), nowMs).filter { it.key !in sent }
        val ok = fresh.filter { post(c, 100 + it.kind.ordinal, it.kind.channel, it.title, it.body) }
        if (ok.isNotEmpty()) store.sent = (sent + ok.map { it.key }).sortedBy { it.substringAfterLast('|') }.takeLast(60).toSet()
        return ok.size
    }
}

class AlertWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        val place = store.place
        if (!store.alerts.any || place == null || !Notifier.allowed(applicationContext)) return Result.success()
        return try {
            Notifier.send(applicationContext, store, Repo(store).fetch(place), System.currentTimeMillis())
            Result.success()
        } catch (e: WxError) {
            // ما نرسل شي بدون بيانات مؤكدة. نعيد المحاولة مرتين ثم ننتظر الموعد الجاي
            if (runAttemptCount < 2) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val NAME = "wx-alerts"

        /** فحص كل 3 ساعات إذا فيه تنبيه مفعّل، وإلا نوقفه تمامًا توفيرًا للبطارية */
        fun sync(c: Context, on: Boolean) {
            val wm = WorkManager.getInstance(c)
            if (!on) { wm.cancelUniqueWork(NAME); return }
            val r = PeriodicWorkRequestBuilder<AlertWorker>(3, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, r)
        }
    }
}
