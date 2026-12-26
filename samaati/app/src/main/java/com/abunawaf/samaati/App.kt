package com.abunawaf.samaati

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/** حالة التطبيق المشتركة بين الشاشة والخدمة */
object State {
    lateinit var prefs: SharedPreferences
    var pods: Pods? = null
    var name: String? = null
    var seenAt = 0L
    var ears: (() -> Unit)? = null
    fun tell() { ears?.invoke() }
    /** كم سماعة في أذنه الحين، ومتى عرفنا */
    var worn: Int? = null
    var wornAt = 0L
    /** متى اتصلت السماعة. 0: مو متصلة */
    var linkedAt = 0L

    var popup get() = prefs.getBoolean("popup", true); set(v) { prefs.edit().putBoolean("popup", v).apply() }
    var look: String get() = prefs.getString("look", null) ?: "classic"; set(v) { prefs.edit().putString("look", v).apply() }
    var tint: String get() = prefs.getString("tint", null) ?: "white"; set(v) { prefs.edit().putString("tint", v).apply() }
    fun on(k: String, d: Boolean) = prefs.getBoolean(k, d)
    fun set(k: String, v: Boolean) = prefs.edit().putBoolean(k, v).apply()
    var style: Int get() = prefs.getInt("style", 0); set(v) { prefs.edit().putInt("style", v).apply() }
    var motion: Int get() = prefs.getInt("motion", 0); set(v) { prefs.edit().putInt("motion", v).apply() }
    var sound: Int get() = prefs.getInt("sound", 1); set(v) { prefs.edit().putInt("sound", v).apply() }
    /** الاسم اللي ينكتب على العلبة */
    var label: String get() = prefs.getString("label", null) ?: ""; set(v) { prefs.edit().putString("label", v).apply() }
    /** سماعتي المحفوظة: ما تطلع النافذة لغيرها */
    var mine: String? get() = prefs.getString("mine", null); set(v) { prefs.edit().putString("mine", v).apply() }
}

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        State.prefs = getSharedPreferences("s", 0)
        Look.load(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("live", "شحن السماعة", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("alerts", "تنبيهات الشحن", NotificationManager.IMPORTANCE_HIGH))
    }
}

object Need {
    val perms: Array<String> = when {
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.POST_NOTIFICATIONS)
        Build.VERSION.SDK_INT >= 31 -> arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        Build.VERSION.SDK_INT == 29 -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        else -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    private fun has(c: Context, p: String) = ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED
    fun bluetooth(c: Context) = perms.filter { it != "android.permission.POST_NOTIFICATIONS" && it != "android.permission.ACCESS_BACKGROUND_LOCATION" }.all { has(c, it) }
    /** أندرويد 10 و11: يحتاج الموقع «طول الوقت» عشان يلقى السماعة والتطبيق مقفل */
    fun always(c: Context) = Build.VERSION.SDK_INT !in 29..30 || has(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    fun overlay(c: Context) = Settings.canDrawOverlays(c)
    fun battery(c: Context) = c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) PodsService.start(c)
    }
}

class TestReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val s = PodsService.live ?: return
        val d = i.getStringExtra("hex")?.chunked(2)?.map { it.toInt(16).toByte() }?.toByteArray()
        if (d != null) s.heard(Reader.apple(d) ?: Reader.fast(d) ?: return, i.getIntExtra("rssi", -50))
        i.getStringExtra("log")?.split(";")?.mapNotNull(Sample::of)?.forEach { Store.put(c, it) }
        if (i.getBooleanExtra("gone", false)) s.gone()
        i.getStringExtra("tone")?.let { TestTone.play(c, it == "key") }
        i.getStringExtra("connect")?.let { s.connected(it, i.getIntExtra("battery", -1).takeIf { b -> b >= 0 }) }
    }
}

/** صوت تجربة للمحاكي بس: واحد يوقف بأمر الوسائط، وواحد مثل التطبيقات اللي ما تفهمه */
object TestTone {
    private var t: android.media.AudioTrack? = null
    private var ses: android.media.session.MediaSession? = null
    private fun say(s: String) { android.util.Log.i("SamaatiTone", s) }
    fun play(c: Context, key: Boolean) {
        t?.release(); ses?.release(); ses = null
        val a = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val n = ShortArray(44100) { (Math.sin(it * .06) * 3000).toInt().toShort() }
        val x = android.media.AudioTrack(a, android.media.AudioFormat.Builder().setEncoding(2).setSampleRate(44100).setChannelMask(4).build(), n.size * 2, android.media.AudioTrack.MODE_STATIC, 0)
        x.write(n, 0, n.size); x.setLoopPoints(0, n.size, -1); t = x
        val am = c.getSystemService(android.media.AudioManager::class.java)
        am.requestAudioFocus(android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(a).setOnAudioFocusChangeListener { f ->
            if (!key && t === x) { if (f < 0) { x.pause(); say("focus-pause $f") } else { x.play(); say("focus-play") } }
        }.build())
        if (key) ses = android.media.session.MediaSession(c, "tone").apply {
            fun st(s: Int) = setPlaybackState(android.media.session.PlaybackState.Builder().setActions(6L or 512L).setState(s, 0, 1f).build())
            setCallback(object : android.media.session.MediaSession.Callback() {
                override fun onPause() { x.pause(); st(2); say("key-pause") }
                override fun onPlay() { x.play(); st(3); say("key-play") }
            }, android.os.Handler(android.os.Looper.getMainLooper())); st(3); isActive = true
        }
        x.play(); say("start")
    }
}
