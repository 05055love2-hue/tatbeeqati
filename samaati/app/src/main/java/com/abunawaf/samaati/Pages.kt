package com.abunawaf.samaati

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun ago(at: Long): String {
    val m = (System.currentTimeMillis() - at) / 60_000
    return when { m < 1 -> "الآن"; m < 60 -> "قبل $m د"; m < 24 * 60 -> "قبل ${m / 60} س"; else -> "قبل ${m / 1440} يوم" }
}
fun Context.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
fun Context.nav(t: String, s: String, go: () -> Unit) = row {
    setPadding(dp(12), dp(11), dp(12), dp(11)); background = box(0, 18, true); contentDescription = t; setOnClickListener { go() }
    addView(col { addView(text(t, 16f, ink, true)); addView(text(s, 13f, soft)) }, lp(0, WC, 1f))
    addView(text("‹", 24f, soft).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO })
}
@SuppressLint("UseSwitchCompatOrMaterialCode")
fun Context.toggle(t: String, s: String, on: Boolean, f: (Switch, Boolean) -> Unit) = row {
    setPadding(0, dp(9), 0, dp(9))
    val sw = Switch(context).apply {
        contentDescription = t; isChecked = on; minWidth = dp(52); minHeight = dp(48)
        val st = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(st, intArrayOf(accent, 0xFFB4C0BC.toInt())); trackTintList = ColorStateList(st, intArrayOf(accent and 0x66FFFFFF, 0x66889994))
        setOnCheckedChangeListener { b, v -> f(b as Switch, v) }
    }
    addView(col { addView(text(t, 16f, ink, true)); addView(text(s, 13f, soft)) }, lp(0, WC, 1f))
    addView(sw, lp(WC, WC).apply { marginStart = dp(10) })
    setOnClickListener { sw.toggle() }
}

/** صفحة فيها عنوان وزر «تم» وتنزل لتحت */
abstract class Page(private val head: String) : Activity() {
    lateinit var body: LinearLayout
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = !night; isAppearanceLightNavigationBars = !night }
        body = col()
        val list = ScrollView(this).apply { addView(body); isVerticalScrollBarEnabled = false; clipToPadding = false }
        val page = col {
            addView(row { addView(text(head, 24f, ink, true), lp(0, WC, 1f)); addView(button("تم", false) { finish() }, lp(WC, WC)) }, gap(4, 10, 4, 10))
            addView(list, lp(MP, 0, 1f))
        }
        ViewCompat.setOnApplyWindowInsetsListener(page) { v, i ->
            val x = i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(x.left + dp(16), x.top, x.right + dp(16), 0); list.setPadding(0, 0, 0, x.bottom + dp(16)); i
        }
        setContentView(page); fill()
    }
    abstract fun fill()
    fun card(title: String?, f: LinearLayout.() -> Unit) = body.addView(col {
        background = box(card, 24); setPadding(dp(18), dp(14), dp(18), dp(14))
        if (title != null) addView(text(title, 14f, accent, true), gap(0, 0, 0, 4)); f()
    }, gap(0, 0, 0, 12))
}

class FeaturesActivity : Page("المميزات") {
    private fun LinearLayout.pick(title: String, names: List<String>, now: () -> Int, set: (Int) -> Unit) {
        addView(text(title, 16f, ink, true), gap(0, 8, 0, 6))
        val all = ArrayList<TextView>()
        fun mark() = all.forEachIndexed { i, v ->
            val on = i == now(); v.isSelected = on
            v.setTextColor(if (!on) ink else if (night) 0xFF08251A.toInt() else -1); v.background = box(if (on) accent else if (night) 0xFF24352F.toInt() else 0xFFEDF3F0.toInt(), 14, true)
        }
        names.chunked(2).forEachIndexed { r, two ->
            addView(row {
                two.forEachIndexed { k, n ->
                    val i = r * 2 + k
                    val v = text(n, 15f, ink, true).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; minHeight = dp(48); contentDescription = "$title $n"; setOnClickListener { set(i); mark() } }
                    all += v; addView(v, lp(0, WC, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
                }
            }, lp(MP, WC))
        }
        mark()
    }
    private fun preview() { PodsService.live?.takeIf { Need.overlay(this) }?.demo() ?: toast("فعّل الخطوات في الصفحة الأولى عشان تشوف النافذة") }

    override fun fill() {
        card("التنبيهات") {
            addView(toggle("الشحن ضعيف", "إشعار إذا نزلت سماعة أو العلبة إلى 20%", State.on("low", true)) { _, v -> State.set("low", v) })
            addView(toggle("اكتمل الشحن", "إشعار إذا قرأنا السماعتين 100% وهي في العلبة", State.on("full", true)) { _, v -> State.set("full", v) })
        }
        card("مع السماعة") {
            addView(toggle("إيقاف الصوت إذا شلتها", "وترجعها لأذنك يكمل. لسماعات آبل، لأن أغلب السماعات الثانية ما تعرف إنك شلتها", State.on("ears", true)) { _, v -> State.set("ears", v) })
            worn = text("", 14f, accent, true).apply { background = box(if (night) 0xFF24352F.toInt() else 0xFFEDF3F0.toInt(), 14); setPadding(dp(14), dp(10), dp(14), dp(10)) }
            addView(worn, gap(0, 0, 0, 6))
            addView(toggle("يكمل إذا طلّعت السماعة", "ترجّعها في العلبة يوقف الصوت، وتطلّعها وتتصل يكمل. لكل السماعات", State.on("resume", true)) { _, v -> State.set("resume", v) })
            addView(toggle("نطق الشحن", "صوت يقول لك كم الشحن أول ما تتصل", State.on("voice", false)) { b, v ->
                State.set("voice", v)
                if (v) Sound.say(this@FeaturesActivity, "نطق الشحن يشتغل") { ok -> if (!ok) { State.set("voice", false); b.isChecked = false; toast("جوالك ما فيه صوت عربي. نزّله من إعدادات «تحويل النص إلى كلام» وجرّب مرة ثانية") } }
            })
        }
        card("النافذة") {
            pick("الشكل", Popup.styles, { State.style }) { State.style = it; preview() }
            pick("الحركة", Popup.motions, { State.motion }) { State.motion = it; preview() }
            pick("النغمة", Sound.names, { State.sound }) { State.sound = it; Sound.chime(this@FeaturesActivity) }
        }
        card("اسمك على العلبة") {
            val art = PodsView(context).apply { bare = true; still() }
            addView(art, lp(dp(230), WC).apply { gravity = Gravity.CENTER_HORIZONTAL })
            addView(EditText(context).apply {
                setText(State.label); hint = "اكتب اسمك"; textSize = 17f; setTextColor(ink); setHintTextColor(soft); setSingleLine(); filters = arrayOf(InputFilter.LengthFilter(14))
                imeOptions = EditorInfo.IME_ACTION_DONE; background = box(if (night) 0xFF24352F.toInt() else 0xFFEDF3F0.toInt(), 14); setPadding(dp(14), dp(12), dp(14), dp(12)); textAlignment = View.TEXT_ALIGNMENT_CENTER
                doAfterTextChanged { State.label = it.toString().trim(); art.invalidate() }
            }, gap(0, 8, 0, 0))
        }
        card("الويدجت") {
            addView(text("شحن السماعة على شاشتك الرئيسية، بنفس الشكل واللون اللي اخترته.", 14f, soft), gap(0, 0, 0, 10))
            addView(button("أضف الويدجت", true) { if (!BatteryWidget.pin(this@FeaturesActivity)) toast("اضغط مطوّل على شاشتك الرئيسية، ثم الويدجت، واختر «سماعتي»") })
        }
    }
    private lateinit var worn: TextView
    private val tick = object : Runnable { override fun run() { sense(); worn.postDelayed(this, 1000) } }
    /** يوضح له هل نحس بالسماعة في أذنه، عشان يعرف وش المشكلة لو ما وقف الصوت */
    private fun sense() {
        val now = android.os.SystemClock.elapsedRealtime(); val n = State.worn
        val s = when {
            State.linkedAt == 0L -> "وصّل سماعتك بجوالك، ونوضح لك هنا هل نحس فيها وهي في أذنك"
            n == null && now - State.linkedAt < 30_000 -> "ندوّر على إشارة سماعتك…"
            n == null -> "سماعتك ما ترسل لنا هل هي في أذنك، فهالميزة ما تشتغل معها. الميزة اللي تحتها تناسبها"
            now - State.wornAt > 60_000 -> "ما وصلنا شي من سماعتك من فترة. قرّب الجوال منها"
            n == 2 -> "نحس فيها: السماعتين في أذنك"
            n == 1 -> "نحس فيها: سماعة وحدة في أذنك"
            else -> "نحس إنها مو في أذنك. لو هي ملبوسة الحين، فنوعها ما يرسل هالمعلومة"
        }
        if (worn.text.toString() != s) worn.text = s
    }
    override fun onResume() { super.onResume(); PodsService.live?.speed(true); tick.run() }
    override fun onPause() { super.onPause(); worn.removeCallbacks(tick); PodsService.live?.speed(false); BatteryWidget.refresh(this) }
}

class LogActivity : Page("سجل الشحن") {
    private var days = 1
    private fun h(v: Double) = String.format(Locale.US, "%.1f", v).removeSuffix(".0")
    override fun fill() {
        body.removeAllViews()
        val all = Store.all(this).sortedBy { it.at }; val now = System.currentTimeMillis(); val day = 24 * 3600_000L
        val l = all.filter { it.at > now - days * day }
        card(null) {
            addView(row {
                listOf(1 to "اليوم", 7 to "أسبوع", 30 to "شهر").forEach { (d, n) ->
                    addView(text(n, 15f, if (d != days) ink else if (night) 0xFF08251A.toInt() else -1, true).apply {
                        gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; minHeight = dp(48); background = box(if (d == days) accent else 0, 14, true); isSelected = d == days
                        setOnClickListener { days = d; fill() }
                    }, lp(0, WC, 1f))
                }
            }, lp(MP, WC))
            if (l.size < 2) addView(text("ما فيه قراءات كافية للحين. السجل يتعبى من نفسه وأنت تستخدم السماعة.", 15f, soft).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; minHeight = dp(150) }, lp(MP, WC))
            else {
                addView(Chart(context, l, now - days * day, now, days), gap(0, 12, 0, 6, MP, dp(210)))
                addView(row {
                    gravity = Gravity.CENTER
                    Chart.names.forEachIndexed { i, n -> addView(View(context).apply { background = box(Chart.color(context, i), 5) }, gap(0, 0, 0, 0, dp(10), dp(10)).apply { marginStart = dp(12) }); addView(text(n, 13f, soft), lp(WC, WC).apply { marginStart = dp(5) }) }
                }, lp(MP, WC))
            }
        }
        val life = Stats.life(all.filter { it.at > now - 14 * day })
        val old = Stats.life(all.filter { it.at in now - 60 * day..now - 28 * day })
        card("كم تجلس معك") {
            addView(text(if (life == null) "—" else "حوالي ${h(life)} ساعة", 28f, ink, true))
            addView(text(if (life == null) "نحتاج تستخدمها كم مرة عشان نحسبها لك." else "من 100% إلى الصفر، محسوبة من استخدامك آخر أسبوعين.", 14f, soft))
        }
        card("صحة البطارية") {
            val r = if (life != null && old != null) life / old else null
            addView(text(when { r == null -> "نعرفها بعد شهر"; r >= .9 -> "ما تغيّرت"; r >= .75 -> "ضعفت شوي"; else -> "ضعفت بوضوح" }, 20f, ink, true))
            addView(text(if (r == null) "نقارن استخدامك الحين باستخدامك قبل شهر." else "قبل شهر كانت تجلس ${h(old!!)} ساعة، والحين ${h(life!!)}. الرقم تقديري ويتأثر بقوة الصوت.", 14f, soft))
        }
        if (all.isNotEmpty()) body.addView(button("امسح السجل", false) {
            AlertDialog.Builder(this).setMessage("تمسح كل القراءات المحفوظة؟ ما ترجع بعد المسح.").setPositiveButton("امسح") { _, _ -> Store.clear(this); fill() }.setNegativeButton("لا", null).show().window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
        }, lp(MP, WC))
    }
}

/** رسمة الشحن مع الوقت: اليسار واليمين والعلبة. الوقت يمشي من اليسار لليمين */
@SuppressLint("ViewConstructor")
class Chart(c: Context, private val l: List<Sample>, private val from: Long, private val to: Long, private val days: Int) : View(c) {
    private val ln = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = c.dp(2.2f).toFloat(); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val g = Paint().apply { color = if (c.night) 0x24FFFFFF else 0x1A14352B; strokeWidth = 1f }
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = c.dp(11).toFloat(); color = c.soft; typeface = Typeface.DEFAULT }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = "رسمة الشحن مع الوقت، ${l.size} قراءة" }
    override fun onDraw(c: Canvas) {
        val x0 = context.dp(32).toFloat(); val x1 = width - context.dp(6).toFloat(); val y0 = context.dp(8).toFloat(); val y1 = height - context.dp(22).toFloat()
        fun x(a: Long): Float = x0 + (x1 - x0) * (a - from) / (to - from)
        fun y(v: Int): Float = y1 - (y1 - y0) * v / 100
        t.textAlign = Paint.Align.RIGHT
        for (v in 0..100 step 25) { c.drawLine(x0, y(v), x1, y(v), g); if (v % 50 == 0) c.drawText("$v%", x0 - context.dp(5), y(v) + t.textSize * .35f, t) }
        // خطوات الوقت على ساعات وأيام كاملة
        val f = SimpleDateFormat(if (days == 1) "h a" else "d/M", Locale("ar"))
        val cal = Calendar.getInstance().apply { timeInMillis = from; set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); if (days > 1) set(Calendar.HOUR_OF_DAY, 0) else set(Calendar.HOUR_OF_DAY, get(Calendar.HOUR_OF_DAY) / 6 * 6) }
        t.textAlign = Paint.Align.CENTER
        while (cal.timeInMillis < to) {
            val a = x(cal.timeInMillis)
            if (a >= x0 + context.dp(8) && a <= x1 - context.dp(8)) c.drawText(latin(f.format(Date(cal.timeInMillis))), a, height - context.dp(5).toFloat(), t)
            if (days == 1) cal.add(Calendar.HOUR_OF_DAY, 6) else cal.add(Calendar.DAY_OF_MONTH, if (days == 7) 2 else 7)
        }
        val hole = if (days == 1) 3 * 3600_000L else 14 * 3600_000L
        for (i in 2 downTo 0) {
            val p = Path(); var last = 0L; ln.color = color(context, i); dot.color = ln.color; ln.pathEffect = if (i == 2) DashPathEffect(floatArrayOf(context.dp(5).toFloat(), context.dp(4).toFloat()), 0f) else null
            var end: Pair<Float, Float>? = null
            l.forEach { s ->
                val v = when (i) { 0 -> s.left; 1 -> s.right; else -> s.case } ?: return@forEach
                if (last == 0L || s.at - last > hole) p.moveTo(x(s.at), y(v)) else p.lineTo(x(s.at), y(v))
                last = s.at; end = x(s.at) to y(v)
            }
            c.drawPath(p, ln); end?.let { c.drawCircle(it.first, it.second, context.dp(3.5f).toFloat(), dot) }
        }
    }
    companion object {
        val names = listOf("اليسار", "اليمين", "العلبة")
        fun color(c: Context, i: Int) = (if (c.night) longArrayOf(0xFF35C48D, 0xFF6EA8FF, 0xFFF0B04A) else longArrayOf(0xFF12805A, 0xFF2F6FED, 0xFFC97A0A))[i].toInt()
    }
}

class FindActivity : Page("وين سماعتي؟") {
    override fun fill() {
        body.removeAllViews()
        val on = State.on("place", false)
        card("آخر مكان لها") {
            val s = Place.spot
            addView(text(if (s == null) "ما فيه مكان محفوظ" else ago(Place.at), 22f, ink, true))
            addView(text(if (s == null) (if (on) "ينحفظ أول ما تتصل السماعة أو تنفصل عن جوالك." else "شغّل الحفظ، وكل ما انفصلت السماعة نحفظ لك مكانها.") else "هنا كان جوالك آخر مرة اتصلت فيه السماعة أو انفصلت.", 14f, soft))
            if (s != null) addView(button("افتحه في الخريطة", true) {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$s?q=$s"))) }.onFailure { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$s"))) } }
            }, gap(0, 12, 0, 0))
            addView(toggle("احفظ مكانها", "المكان ينحفظ في جوالك بس", on) { _, v -> State.set("place", v); if (v && !Place.fine(context)) requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 5) else { if (v) Place.save(context); fill() } }, gap(0, 6, 0, 0))
            if (on && !Place.always(context)) {
                addView(text("عشان يحفظ والتطبيق مقفل، اختر «السماح طوال الوقت».", 14f, soft), gap(0, 4, 0, 8))
                addView(button("اسمح طوال الوقت", false) {
                    if (Build.VERSION.SDK_INT >= 29 && Place.fine(context)) requestPermissions(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), 6) else settings()
                })
            }
        }
        card("شغّل صوت فيها") {
            addView(text("صوت يعلى شوي شوي لمدة 12 ثانية. لازم تكون السماعة متصلة بجوالك وبرا العلبة.", 14f, soft), gap(0, 0, 0, 10))
            addView(button(if (Sound.isRinging) "وقّف الصوت" else "شغّل الصوت", true) { ring() })
        }
    }
    private fun ring() {
        if (Sound.isRinging) { Sound.stopRing(); fill(); return }
        if ((State.pods?.ears ?: 0) > 0) { toast("السماعة في الأذن الحين. شيلها أول عشان ما يأذيك الصوت"); return }
        AlertDialog.Builder(this).setTitle("السماعة مو في أذن أحد؟").setMessage("الصوت عالي ويأذي الأذن. تأكد إنها مو ملبوسة.")
            .setPositiveButton("مو ملبوسة، شغّل") { _, _ -> if (!Sound.ring(this) { if (!isDestroyed) fill() }) toast("السماعة مو متصلة بجوالك الحين"); fill() }.setNegativeButton("لا", null).show().window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    private fun settings() { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) } }
    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (code == 5) { if (Place.fine(this)) Place.save(this) else { State.set("place", false); if (r.isNotEmpty() && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) settings() } }
        if (code == 6 && r.isNotEmpty() && !Place.always(this) && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) settings()
        fill()
    }
    override fun onResume() { super.onResume(); State.ears = { runOnUiThread { if (!Sound.isRinging) fill() } }; fill() }
    override fun onPause() { State.ears = null; Sound.stopRing(); super.onPause() }
}
