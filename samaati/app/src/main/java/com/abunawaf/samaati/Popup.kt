package com.abunawaf.samaati

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** النافذة اللي تطلع من تحت فوق أي تطبيق */
class Popup(private val c: Context, private val closed: () -> Unit) {
    private val wm = c.getSystemService(WindowManager::class.java)
    private val ui = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var body: View? = null
    private var view: PodsView? = null
    private var title: TextView? = null
    private var demo: Pods? = null
    private val hide = Runnable { close() }
    val open get() = root != null

    fun show(d: Pods? = null) {
        demo = d
        if (open) { refresh(); later(12_000); return }
        if (!Need.overlay(c)) return
        val v = PodsView(c).also { view = it }
        val t = c.text("", 23f, c.ink, true).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; title = this }
        val card = c.col {
            background = c.box(c.card, 34); setPadding(c.dp(16), c.dp(22), c.dp(16), c.dp(16)); isClickable = true
            addView(t, lp(MP, WC))
            addView(v, c.gap(0, 2, 0, 0))
            addView(c.button("تمام", true) { close() }, c.gap(0, 14, 0, 0))
            v.setOnClickListener { close(); runCatching { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        }
        val f = object : FrameLayout(c) {
            override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_OUTSIDE || e.action == MotionEvent.ACTION_DOWN) close(); return true }
        }
        f.setPadding(c.dp(10), c.dp(10), c.dp(10), c.dp(14))
        f.addView(card, FrameLayout.LayoutParams(MP, WC))
        val w = minOf(c.resources.displayMetrics.widthPixels, c.dp(440))
        val l = WindowManager.LayoutParams(w, WC, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT)
        l.gravity = Gravity.BOTTOM; l.dimAmount = .35f; l.title = "سماعتي"
        if (runCatching { wm.addView(f, l) }.isFailure) return
        root = f; body = card; refresh()
        card.translationY = c.dp(420).toFloat()
        card.animate().translationY(0f).setDuration(420).setInterpolator(DecelerateInterpolator(2.2f)).start()
        ui.postDelayed({ view?.open(true) }, 260)
        later(12_000)
    }
    private fun later(ms: Long) { ui.removeCallbacks(hide); ui.postDelayed(hide, ms) }

    fun refresh() {
        val d = demo ?: State.pods ?: return
        title?.text = if (demo != null) d.model else State.name ?: d.model
        view?.pods = d
    }
    /** تقفلت العلبة: تقفل الرسمة بعدها تنزل النافذة */
    fun closeSoon() { if (open && demo == null) { view?.open(false, 450); later(700) } }

    fun close(now: Boolean = false) {
        ui.removeCallbacks(hide)
        val f = root ?: return
        root = null; demo = null; view = null; title = null
        val end = { runCatching { wm.removeViewImmediate(f) }; closed() }
        if (now) { end(); return }
        body?.animate()?.translationY(c.dp(420).toFloat())?.setDuration(230)?.setInterpolator(AccelerateInterpolator())?.withEndAction { end() }?.start()
    }
}

// ---- أدوات الشكل ----
const val MP = -1
const val WC = -2
fun Context.dp(v: Number) = (v.toFloat() * resources.displayMetrics.density + .5f).toInt()
fun Context.box(color: Int, r: Number, press: Boolean = false) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
    .let { if (press) android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22888888), it, null) else it }
fun Context.text(s: CharSequence, size: Float, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
    text = s; textSize = size; setTextColor(color); textAlignment = View.TEXT_ALIGNMENT_VIEW_START; textDirection = View.TEXT_DIRECTION_RTL
    if (bold) typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
}
fun Context.button(s: String, main: Boolean, tap: () -> Unit) = text(s, 16f, if (!main) accent else if (night) 0xFF08251A.toInt() else -1, true).apply {
    gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_GRAVITY; minHeight = dp(50)
    background = box(if (main) accent else if (night) 0xFF24352F.toInt() else 0xFFDDEFE7.toInt(), 17, true)
    setPadding(dp(16), dp(10), dp(16), dp(10)); setOnClickListener { tap() }
}
fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
fun Context.gap(l: Int, t: Int, r: Int, b: Int, w: Int = MP, h: Int = WC) = LinearLayout.LayoutParams(w, h).apply { setMargins(dp(l), dp(t), dp(r), dp(b)) }
fun Context.col(b: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; b() }
fun Context.row(b: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; b() }
