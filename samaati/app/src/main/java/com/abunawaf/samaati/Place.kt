package com.abunawaf.samaati

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/** آخر مكان انفصلت فيه السماعة. ينحفظ في الجوال بس وما يطلع منه */
@SuppressLint("MissingPermission")
object Place {
    private fun has(c: Context, p: String) = ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED
    fun fine(c: Context) = has(c, Manifest.permission.ACCESS_FINE_LOCATION) || has(c, Manifest.permission.ACCESS_COARSE_LOCATION)
    fun always(c: Context) = fine(c) && (Build.VERSION.SDK_INT < 29 || has(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION))

    fun save(c: Context) {
        if (!State.on("place", false) || !fine(c)) return
        val lm = c.getSystemService(LocationManager::class.java)
        val on = runCatching { lm.getProviders(true) }.getOrDefault(emptyList()).filter { it != LocationManager.PASSIVE_PROVIDER }
        val old = (on + LocationManager.PASSIVE_PROVIDER).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (old != null && System.currentTimeMillis() - old.time < 10 * 60_000) keep(old)
        // نطلب مكان جديد من كل المصادر، وأول واحد يرد ناخذه، والأدق بعده يحل مكانه
        var got: Location? = null
        fun take(l: Location?) { if (l != null && (got == null || l.accuracy < got!!.accuracy)) { got = l; keep(l) } }
        val h = Handler(Looper.getMainLooper())
        on.forEach { p ->
            runCatching {
                if (Build.VERSION.SDK_INT >= 30) {
                    val stop = CancellationSignal(); h.postDelayed({ stop.cancel() }, 30_000)
                    lm.getCurrentLocation(p, stop, c.mainExecutor) { take(it) }
                } else @Suppress("DEPRECATION") {
                    val x = object : android.location.LocationListener {
                        override fun onLocationChanged(l: Location) = take(l)
                        override fun onProviderEnabled(p: String) {}
                        override fun onProviderDisabled(p: String) {}
                        @Deprecated("") override fun onStatusChanged(p: String?, s: Int, e: android.os.Bundle?) {}
                    }
                    lm.requestSingleUpdate(p, x, Looper.getMainLooper()); h.postDelayed({ lm.removeUpdates(x) }, 30_000)
                }
            }
        }
    }
    private fun keep(l: Location) {
        State.prefs.edit().putString("spot", "${l.latitude},${l.longitude}").putLong("spotAt", System.currentTimeMillis()).apply(); State.tell()
    }
    val spot get() = State.prefs.getString("spot", null)
    val at get() = State.prefs.getLong("spotAt", 0)
}
