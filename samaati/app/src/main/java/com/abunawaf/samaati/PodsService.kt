package com.abunawaf.samaati

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelUuid
import android.os.PowerManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat

/** تشتغل في الخلفية وتنتظر السماعة تنفتح */
@SuppressLint("MissingPermission")
class PodsService : Service() {
    private val ui = Handler(Looper.getMainLooper())
    private val brain = Brain()
    private lateinit var popup: Popup
    private var scanning = false
    private var fast = false
    private var scanAt = 0L
    /** انفتحت والجوال مقفل: نطلعها أول ما يفتح الجوال */
    private var waitingAt = 0L
    private var lastShow = -60_000L
    private var device: BluetoothDevice? = null
    private var linked = false
    private val alerts = Alerts()
    private val watch = EarWatch()
    private val audio get() = getSystemService(AudioManager::class.java)

    private val adapter get() = getSystemService(BluetoothManager::class.java)?.adapter
    private val now get() = SystemClock.elapsedRealtime()

    private val cb = object : ScanCallback() {
        override fun onScanResult(type: Int, r: ScanResult) {
            val rec = r.scanRecord ?: return
            val p = Reader.apple(rec.getManufacturerSpecificData(APPLE)) ?: Reader.fast(rec.getServiceData(FAST)) ?: return
            ui.post { heard(p, r.rssi) }
        }
        override fun onScanFailed(e: Int) { ui.post { scanning = false; ui.removeCallbacks(retry); ui.postDelayed(retry, 35_000) } }
    }
    private val retry = Runnable { scan() }
    /** أندرويد يضعف البحث الطويل بعد نص ساعة، فنجدده */
    private val renew = Runnable { stopScan(); scan() }
    /** الشاشة مقفلة: نوقف البحث لتوفير البطارية، إلا والسماعة متصلة ونحتاج نعرف إذا شالها */
    private val sleep = Runnable { if (!(linked && State.on("ears", true) && State.pods?.ears != null)) stopScan() }

    private val events = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> { ui.removeCallbacks(sleep); ui.postDelayed(sleep, 15_000) }
                Intent.ACTION_SCREEN_ON -> { ui.removeCallbacks(sleep); scan() }
                Intent.ACTION_USER_PRESENT -> if (now - waitingAt < 25_000 && waitingAt > 0) { waitingAt = 0; show() }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    if (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0) == BluetoothAdapter.STATE_ON) scan() else scanning = false
                    State.tell()
                }
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val d = IntentCompat.getParcelableExtra(i, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
                    when (i.getIntExtra(BluetoothProfile.EXTRA_STATE, 0)) {
                        BluetoothProfile.STATE_CONNECTED -> if (earbuds(d)) { device = d; ui.postDelayed({ if (device == d) connected(label(d), level(d)) }, 2500) }
                        BluetoothProfile.STATE_DISCONNECTED -> if (d == device) {
                            device = null; State.name = null; linked = false; watch.reset(); Place.save(this@PodsService)
                            if (!getSystemService(PowerManager::class.java).isInteractive) stopScan()
                            if (State.pods?.isSingle == true) State.pods = null
                            changed()
                        }
                    }
                }
                BATTERY -> {
                    val d = IntentCompat.getParcelableExtra(i, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
                    val v = i.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                    if (d == device && v in 0..100 && State.pods?.isSingle == true) { State.pods = State.pods?.copy(single = v); State.seenAt = now; keep(); changed() }
                }
            }
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        live = this
        popup = Popup(this) { speed(false) }
        ContextCompat.registerReceiver(this, events, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED); addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED); addAction(BATTERY)
        }, ContextCompat.RECEIVER_EXPORTED)
        runCatching {
            adapter?.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(p: Int, x: BluetoothProfile) {
                    runCatching {
                        x.connectedDevices.firstOrNull { earbuds(it) }?.let { d ->
                            device = d; State.name = label(d); linked = true
                            if (State.pods == null) { State.pods = Pods(label(d), single = level(d), isSingle = true); State.seenAt = now }
                            changed()
                        }
                        adapter?.closeProfileProxy(p, x)
                    }
                }
                override fun onServiceDisconnected(p: Int) {}
            }, BluetoothProfile.A2DP)
        }
    }

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        try {
            ServiceCompat.startForeground(this, 1, note(), if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0)
        } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }
        if (getSystemService(PowerManager::class.java).isInteractive) scan()
        return START_STICKY
    }

    override fun onDestroy() {
        live = null; stopScan(); ui.removeCallbacksAndMessages(null); popup.close(true)
        runCatching { unregisterReceiver(events) }
        super.onDestroy()
    }

    // ---- البحث ----
    private fun scan() {
        if (scanning || !Need.bluetooth(this)) return
        val s = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner ?: return
        // أندرويد يوقف اللي يعيد البحث أكثر من 5 مرات في نص دقيقة
        val since = now - scanAt
        if (scanAt > 0 && since < 6500) { ui.removeCallbacks(retry); ui.postDelayed(retry, 6600 - since); return }
        runCatching {
            s.startScan(listOf(
                ScanFilter.Builder().setManufacturerData(APPLE, byteArrayOf(7), byteArrayOf(-1)).build(),
                ScanFilter.Builder().setServiceData(FAST, byteArrayOf(0), byteArrayOf(0)).build(),
            ), ScanSettings.Builder().setScanMode(if (fast) ScanSettings.SCAN_MODE_LOW_LATENCY else ScanSettings.SCAN_MODE_BALANCED).setReportDelay(0).build(), cb)
            scanning = true; scanAt = now
            ui.removeCallbacks(renew); ui.postDelayed(renew, 20 * 60_000L)
        }
    }
    private fun stopScan() {
        ui.removeCallbacks(renew); ui.removeCallbacks(retry)
        if (scanning) runCatching { adapter?.bluetoothLeScanner?.stopScan(cb) }
        scanning = false
    }
    /** بحث أسرع والتطبيق مفتوح قدامه */
    fun speed(on: Boolean) { if (fast != on) { fast = on; if (scanning) { stopScan(); scan() } } }

    // ---- السماعة ----
    fun heard(p: Pods, rssi: Int) {
        val a = brain.feed(p, rssi, now, popup.open, State.mine)
        if (a == Act.NONE) return
        State.pods = brain.last; State.seenAt = now
        keep(); changed()
        p.ears?.let { if (linked && State.on("ears", true)) ears(it) }
        when (a) {
            Act.SHOW -> show()
            Act.HIDE -> popup.closeSoon()
            else -> {}
        }
    }

    /** اتصلت سماعة: لو ما طلعت نافذتها قبل شوي، نطلعها الحين */
    fun connected(name: String, battery: Int?) {
        State.name = name; linked = true; watch.reset()
        if (brain.age(now) > 12_000) { State.pods = Pods(name, single = battery, isSingle = true); State.seenAt = now }
        keep(); changed()
        if (now - lastShow > 20_000) show()
        Place.save(this)
        if (State.on("voice", false)) State.pods?.let(Sound::words)?.let { Sound.say(this, it) }
    }

    /** نحفظ القراءة للسجل والويدجت، ونشوف هل تحتاج تنبيه */
    private fun keep() {
        val p = State.pods ?: return
        if (!p.empty) { Store.add(this, p); Store.save(p, State.name ?: p.model) }
        val m = alerts.feed(p, State.on("low", true), State.on("full", true)) ?: return
        runCatching {
            getSystemService(NotificationManager::class.java).notify(if (m.low) 2 else 3, Notification.Builder(this, "alerts").setSmallIcon(R.drawable.ic_note)
                .setContentTitle(if (m.low) "شحن السماعة ضعيف" else "اكتمل شحن السماعة").setContentText(m.text).setColor(0xFF12805A.toInt()).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build())
        }
    }
    private fun ears(n: Int) {
        val k = when (watch.feed(n, now, audio.isMusicActive)) {
            EarWatch.Do.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
            EarWatch.Do.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
            else -> return
        }
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k))
    }

    private fun show() {
        if (!State.popup || State.pods == null) return
        if (!getSystemService(PowerManager::class.java).isInteractive || getSystemService(KeyguardManager::class.java).isKeyguardLocked) { waitingAt = now; return }
        lastShow = now
        popup.show()
    }
    fun demo() { popup.show(Pods("سماعتي", 80, 90, 60, inCase = true, lid = true, leftCharging = true, rightCharging = true)) }

    private fun changed() {
        popup.refresh(); State.tell(); BatteryWidget.refresh(this)
        val t = text(); if (t != noted) runCatching { getSystemService(NotificationManager::class.java).notify(1, note()) }
    }

    private var noted = ""
    private fun text() = State.pods?.line() ?: "جاهز، افتح علبة السماعة قريب من الجوال"
    private fun note(): Notification {
        noted = text()
        return Notification.Builder(this, "live").setSmallIcon(R.drawable.ic_note)
            .setContentTitle(State.pods?.let { State.name ?: it.model } ?: "سماعتي").setContentText(noted)
            .setColor(0xFF12805A.toInt()).setOngoing(true).setShowWhen(false).setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
    }

    private fun label(d: BluetoothDevice) = runCatching { (if (Build.VERSION.SDK_INT >= 30) d.alias else null) ?: d.name }.getOrNull() ?: "سماعة"
    private fun level(d: BluetoothDevice) = runCatching { d.javaClass.getMethod("getBatteryLevel").invoke(d) as Int }.getOrNull()?.takeIf { it in 0..100 }
    /** سماعات الأذن بس، مو مسجل السيارة ولا مكبر الصوت */
    private fun earbuds(d: BluetoothDevice) = runCatching {
        when (d.bluetoothClass?.deviceClass) {
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET, BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES -> true
            else -> Regex("pods|buds|سماعة|earphone|headphone", RegexOption.IGNORE_CASE).containsMatchIn(label(d))
        }
    }.getOrDefault(false)

    companion object {
        const val APPLE = 0x004C
        val FAST: ParcelUuid = ParcelUuid.fromString("0000fe2c-0000-1000-8000-00805f9b34fb")
        const val BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        var live: PodsService? = null
        fun start(c: Context) {
            if (Need.bluetooth(c)) runCatching { ContextCompat.startForegroundService(c, Intent(c, PodsService::class.java)) }
        }
    }
}
