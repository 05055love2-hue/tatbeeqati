package com.abunawaf.ioslauncher

import android.app.AlarmManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telephony.TelephonyManager
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.Date
import java.util.Locale

/** لانشر الزجاج • برمجة أبو نواف */
class MainActivity : ComponentActivity() {
    private val st = Status

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        Prefs.load(this)
        Apps.start(this)
        immersive()
        setContent { Launcher() }
    }

    private fun immersive() = WindowInsetsControllerCompat(window, window.decorView).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.statusBars())
        isAppearanceLightNavigationBars = false
    }

    override fun onWindowFocusChanged(has: Boolean) { super.onWindowFocusChanged(has); if (has) immersive() }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        if (i.hasCategory(Intent.CATEGORY_HOME)) Nav.goHome()
    }

    override fun onStart() { super.onStart(); st.start(this) }
    override fun onResume() { super.onResume(); st.isHome = isDefault(this); Updater.auto(this) }
    override fun onStop() { super.onStop(); st.stop(this) }

    companion object {
        fun isDefault(c: Context): Boolean =
            if (Build.VERSION.SDK_INT >= 29) c.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
            else c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0x10000)?.activityInfo?.packageName == c.packageName

        fun askDefault(a: ComponentActivity) {
            runCatching {
                val i = if (Build.VERSION.SDK_INT >= 29) a.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_HOME)
                else Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
                @Suppress("DEPRECATION") a.startActivityForResult(i, 7)
            }.onFailure { runCatching { a.startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) } }
        }
    }
}

/** التنقل بين الشاشات */
object Nav {
    var screen by mutableStateOf("home") // home, drawer, tune, menu, packs
    var menu by mutableStateOf<App?>(null)
    var homeTick by mutableStateOf(0)
    fun goHome() { screen = "home"; menu = null; homeTick++ }
}

/** حالة الجوال الحقيقية: الوقت والبطارية والشبكة والمنبّه */
object Status {
    var time by mutableStateOf("")
    var date by mutableStateOf("")
    var battery by mutableStateOf(100)
    var charging by mutableStateOf(false)
    var saver by mutableStateOf(false)
    var wifi by mutableStateOf(-1)
    var cell by mutableStateOf(-1)
    var alarm by mutableStateOf<String?>(null)
    var alarmDay by mutableStateOf("")
    var isHome by mutableStateOf(true)
    private val ui = Handler(Looper.getMainLooper())
    private var on = false

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_BATTERY_CHANGED) {
                val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) * 100 / s
                charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            } else tick(c)
        }
    }

    private val net = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, k: NetworkCapabilities) {
            val w = if (k.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val r = if (Build.VERSION.SDK_INT >= 29) k.signalStrength else -55
                @Suppress("DEPRECATION")
                if (r < -200) 3 else WifiManager.calculateSignalLevel(r, 4)
            } else -1
            ui.post { wifi = w }
        }
        override fun onLost(n: Network) { ui.post { wifi = -1 } }
    }

    fun start(c: Context) {
        if (on) return
        on = true
        tick(c)
        c.registerReceiver(rx, IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        })
        runCatching { c.getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(net) }
    }

    fun stop(c: Context) {
        if (!on) return
        on = false
        runCatching { c.unregisterReceiver(rx) }
        runCatching { c.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(net) }
    }

    private fun tick(c: Context) {
        val now = Date()
        val h24 = android.text.format.DateFormat.is24HourFormat(c)
        val pat = if (h24) "H:mm" else "h:mm"
        time = java.text.SimpleDateFormat(pat, Locale.ENGLISH).format(now)
        val lang = c.resources.configuration.locales[0].language
        val ar = lang == "ar"
        date = runCatching {
            val g = SimpleDateFormat("EEEE d MMMM", ULocale("$lang@numbers=latn")).format(now)
            val h = SimpleDateFormat("d MMMM", ULocale("$lang@calendar=islamic-umalqura;numbers=latn")).format(now)
            "$g · $h"
        }.getOrDefault("")
        saver = c.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        cell = runCatching {
            val t = c.getSystemService(TelephonyManager::class.java)
            if (t == null || t.simState != TelephonyManager.SIM_STATE_READY) -1 else t.signalStrength?.level ?: -1
        }.getOrDefault(-1)
        val a = runCatching { c.getSystemService(AlarmManager::class.java).nextAlarmClock }.getOrNull()
        alarm = a?.let { java.text.SimpleDateFormat(pat, Locale.ENGLISH).format(Date(it.triggerTime)) }
        alarmDay = a?.let {
            val d = java.text.SimpleDateFormat("EEEE", Locale(lang)).format(Date(it.triggerTime))
            val p = if (h24) "" else java.text.SimpleDateFormat("a", if (ar) Locale("ar") else Locale.ENGLISH).format(Date(it.triggerTime))
            "$d $p".trim()
        } ?: ""
    }

    fun expand(v: View, quick: Boolean) {
        runCatching {
            val s = v.context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod(if (quick) "expandSettingsPanel" else "expandNotificationsPanel").invoke(s)
        }
    }
}
