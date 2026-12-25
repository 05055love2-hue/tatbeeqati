package com.abunawaf.samaati

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

@SuppressLint("BatteryLife", "MissingPermission", "UseSwitchCompatOrMaterialCode")
class MainActivity : Activity() {
    private lateinit var art: PodsView
    private lateinit var name: TextView
    private lateinit var status: TextView
    private lateinit var steps: LinearLayout
    private lateinit var tryIt: TextView
    private lateinit var tryNote: TextView
    private lateinit var mine: Switch
    private lateinit var update: TextView
    private var drawn = ""
    private val tick = object : Runnable { override fun run() { draw(); art.postDelayed(this, 5000) } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !night; isAppearanceLightNavigationBars = !night }
        val page = col {
            addView(text("سماعتي", 30f, ink, true), gap(4, 14, 4, 14))
            addView(col {
                background = box(card, 28); setPadding(dp(16), dp(20), dp(16), dp(18))
                name = text("", 21f, ink, true).center(); addView(name)
                status = text("", 15f, soft).center(); addView(status, gap(0, 3, 0, 4))
                art = PodsView(context); addView(art, lp(MP, WC))
                addView(button("غيّر الشكل واللون", false) { startActivity(Intent(context, LooksActivity::class.java)) }, gap(0, 14, 0, 0))
            }, lp(MP, WC))
            steps = col(); addView(steps, lp(MP, WC))
            addView(col {
                background = box(card, 24); setPadding(dp(18), dp(6), dp(18), dp(6))
                addView(switch("النافذة تطلع إذا انفتحت العلبة", State.popup) { State.popup = it })
                mine = switch("سماعتي بس، وتجاهل سماعات غيري", State.mine != null) { on ->
                    if (!on) State.mine = null else if (State.mine == null) State.mine = State.pods?.takeIf { !it.isSingle }?.model
                }
                addView(mine)
            }, gap(0, 14, 0, 0))
            tryIt = button("جرّب النافذة", true) { PodsService.live?.demo() }
            addView(col {
                background = box(card, 24); setPadding(dp(6), dp(6), dp(6), dp(6))
                addView(nav("المميزات", "التنبيهات، الصوت، شكل النافذة، والويدجت") { startActivity(Intent(context, FeaturesActivity::class.java)) })
                addView(nav("سجل الشحن", "كم تجلس معك السماعة، وهل بطاريتها تضعف") { startActivity(Intent(context, LogActivity::class.java)) })
                addView(nav("وين سماعتي؟", "آخر مكان لها، وصوت يدلك عليها") { startActivity(Intent(context, FindActivity::class.java)) })
            }, gap(0, 14, 0, 0))
            addView(tryIt, gap(0, 14, 0, 0))
            tryNote = text("هذي أرقام للتجربة. الأرقام الحقيقية تطلع إذا فتحت علبة سماعتك.", 13f, soft).center(); addView(tryNote, gap(8, 7, 8, 0))
            update = text("", 14f, accent, true).center().apply { minHeight = dp(48); gravity = Gravity.CENTER; setOnClickListener { Updater.check(this@MainActivity, false) } }
            addView(update, gap(0, 14, 0, 0))
            addView(text("برمجة أبو نواف • الإصدار ${BuildConfig.VERSION_NAME}", 13f, soft).center(), gap(0, 0, 0, 10))
        }
        val s = ScrollView(this).apply { addView(page); isVerticalScrollBarEnabled = false; clipToPadding = false; isFillViewport = true }
        ViewCompat.setOnApplyWindowInsetsListener(s) { v, i ->
            val x = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(x.left + dp(16), x.top, x.right + dp(16), x.bottom); i
        }
        setContentView(s)
    }
    private fun TextView.center() = apply { textAlignment = View.TEXT_ALIGNMENT_CENTER }
    private fun switch(s: String, on: Boolean, f: (Boolean) -> Unit) = Switch(this).apply {
        text = s; textSize = 16f; setTextColor(ink); isChecked = on; minHeight = dp(54); layoutDirection = View.LAYOUT_DIRECTION_RTL; textDirection = View.TEXT_DIRECTION_RTL
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(accent, 0xFFB4C0BC.toInt())); trackTintList = ColorStateList(st, intArrayOf(accent and 0x66FFFFFF, 0x66889994))
        setOnCheckedChangeListener { _, v -> f(v) }
    }

    override fun onResume() {
        super.onResume()
        State.ears = { runOnUiThread { draw() } }; art.invalidate(); BatteryWidget.refresh(this)
        PodsService.start(this); PodsService.live?.speed(true)
        drawn = ""; tick.run(); art.postDelayed({ PodsService.live?.speed(true); draw() }, 600)
        Updater.auto(this)
    }
    override fun onPause() { State.ears = null; art.removeCallbacks(tick); PodsService.live?.speed(false); super.onPause() }

    private data class Step(val title: String, val why: String, val go: () -> Unit)
    private fun missing(): List<Step> = buildList {
        if (!Need.bluetooth(this@MainActivity)) add(Step(if (Build.VERSION.SDK_INT >= 31) "السماح بالبلوتوث" else "السماح بالموقع", if (Build.VERSION.SDK_INT >= 31) "عشان يلقى سماعتك ويقرأ شحنها" else "أندرويد يطلبه عشان البحث بالبلوتوث، والتطبيق ما يستخدم موقعك") { ask() })
        else {
            if (getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled != true) add(Step("تشغيل البلوتوث", "مقفل الحين، وما نقدر نلقى السماعة بدونه") { runCatching { startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) } })
            if (!Need.always(this@MainActivity)) add(Step("الموقع طول الوقت", "عشان تطلع النافذة والتطبيق مقفل") { requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 2) })
        }
        if (!Need.overlay(this@MainActivity)) add(Step("الظهور فوق التطبيقات", "عشان تطلع النافذة قدامك وين ما كنت") { go(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, me)) })
        if (!Need.battery(this@MainActivity)) add(Step("الشغل في الخلفية", "عشان الجوال ما يقفل التطبيق") { go(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, me)) })
        val honor = Build.MANUFACTURER.lowercase().let { it == "honor" || it == "huawei" }
        if (isEmpty() && honor && !State.prefs.getBoolean("honor", false)) add(Step("التشغيل التلقائي في هونر", "طفّ «الإدارة تلقائيًا» لسماعتي وخل الخيارات الثلاثة شغالة") {
            State.prefs.edit().putBoolean("honor", true).apply()
            val l = listOf("com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity", "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
            if (l.none { (p, a) -> runCatching { startActivity(Intent().setComponent(ComponentName(p, a))) }.isSuccess }) go(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me))
        })
    }
    private val me get() = Uri.parse("package:$packageName")
    private fun go(i: Intent) { runCatching { startActivity(i) }.onFailure { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me)) } } }
    private fun ask() { requestPermissions(Need.perms, 1) }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (Need.bluetooth(this)) { PodsService.start(this); drawn = ""; draw() }
        // رفضها مرتين: أندرويد ما عاد يسأل، فنفتح له الإعدادات
        else if (code == 1 && r.isNotEmpty() && Need.perms.none { shouldShowRequestPermissionRationale(it) }) go(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, me))
    }

    private fun draw() {
        val p = State.pods; val ago = (SystemClock.elapsedRealtime() - State.seenAt) / 60_000
        name.text = if (p == null) "ما فيه سماعة قريبة" else State.name ?: p.model
        status.text = when {
            p == null -> "افتح علبة السماعة جنب الجوال"
            ago < 1 -> if (p.isSingle && p.single == null) "متصلة، بس السماعة ما ترسل شحنها" else "محدّث الآن"
            ago < 60 -> "آخر قراءة قبل $ago د"
            else -> "آخر قراءة قبل ${ago / 60} س"
        }
        // ما فيه سماعة الحين: نعرض آخر قراءة محفوظة بوقتها
        val old = if (p == null) Store.last() else null
        if (old != null) { name.text = old.model; status.text = "آخر قراءة " + ago(Store.lastAt) }
        art.pods = p ?: old; art.open(p != null || old != null)
        mine.isEnabled = State.mine != null || p?.isSingle == false
        mine.text = "سماعتي بس، وتجاهل سماعات غيري" + (State.mine?.let { "\n\u200F$it" } ?: "")
        val m = missing(); val key = m.joinToString { it.title }
        if (key != drawn || (m.isEmpty() && steps.childCount > 0)) {
            drawn = key; steps.removeAllViews()
            if (m.isNotEmpty()) steps.addView(col {
                background = box(card, 24); setPadding(dp(18), dp(16), dp(18), dp(8))
                addView(text(if (m.size == 1) "باقي خطوة وحدة" else "باقي ${m.size} خطوات عشان يشتغل", 17f, ink, true), gap(0, 0, 0, 4))
                m.forEach { s ->
                    addView(row {
                        addView(col { addView(text(s.title, 16f, ink, true)); addView(text(s.why, 14f, soft)) }, lp(0, WC, 1f))
                        addView(button("فعّل", false) { s.go() }.apply { contentDescription = "فعّل ${s.title}" }, gap(0, 0, 0, 0, WC).apply { marginStart = dp(12) })
                    }, gap(0, 9, 0, 9))
                }
            }, gap(0, 14, 0, 0))
        }
        val ready = Need.overlay(this) && Need.bluetooth(this)
        tryIt.visibility = if (ready) View.VISIBLE else View.GONE; tryNote.visibility = tryIt.visibility
        update.text = when (Updater.state) {
            "checking" -> "يشوف التحديث…"; "none" -> "عندك آخر نسخة"; "fail" -> "ما قدرنا نشوف التحديث، جرّب مرة ثانية"
            "loading" -> "ينزّل التحديث ${Updater.percent}%"; "ready" -> "التحديث جاهز، اضغط للتركيب"; else -> "تحديث التطبيق"
        }
    }
}
