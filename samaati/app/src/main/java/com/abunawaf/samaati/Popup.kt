package com.abunawaf.samaati

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** النافذة اللي تطلع فوق أي تطبيق، بأربع أشكال وأربع حركات */
class Popup(private val c: Context, private val closed: () -> Unit) {
    private val wm = c.getSystemService(WindowManager::class.java)
    private val ui = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var body: View? = null
    private var view: PodsView? = null
    private var title: TextView? = null
    private var small: TextView? = null
    private var demo: Pods? = null
    private var style = 0
    private val hide = Runnable { close() }
    val open get() = root != null

    fun show(d: Pods? = null) {
        if (open && d != null) close(true)      // تجربة جديدة: نبدأ من أول
        demo = d
        if (open) { refresh(); later(12_000); return }
        if (!Need.overlay(c)) return
        style = State.style
        val v = PodsView(c).also { view = it }
        val t = c.text("", 23f, c.ink, true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; title = this }
        val blur = style == GLASS && Build.VERSION.SDK_INT >= 31 && wm.isCrossWindowBlurEnabled
        v.setOnClickListener { close(); runCatching { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        val card = if (style == SMALL) c.row {
            background = c.box(c.card, 26); setPadding(c.dp(10), c.dp(8), c.dp(18), c.dp(8)); isClickable = true
            v.bare = true; addView(v, lp(c.dp(112), WC))
            addView(c.col {
                t.textSize = 17f; addView(t)
                addView(c.text("", 14f, c.soft).apply { small = this })
            }, c.gap(0, 0, 0, 0, 0, WC).apply { weight = 1f; marginStart = c.dp(8) })
        } else c.col {
            background = when (style) {
                GLASS -> GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    if (c.night) intArrayOf(if (blur) 0x8C2A3A35.toInt() else 0xFA2A3A35.toInt(), if (blur) 0x66131C19 else 0xFA131C19.toInt())
                    else intArrayOf(if (blur) 0xC4FFFFFF.toInt() else 0xFAFFFFFF.toInt(), if (blur) 0x8CFFFFFF.toInt() else 0xF6F3FAF7.toInt())).apply { cornerRadius = c.dp(34).toFloat(); setStroke(c.dp(1), if (c.night) 0x40FFFFFF else 0xCCFFFFFF.toInt()) }
                FULL -> GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, if (c.night) intArrayOf(0xFF22332D.toInt(), 0xFF0C1311.toInt()) else intArrayOf(-1, 0xFFDCE9E3.toInt()))
                else -> c.box(c.card, 34)
            }
            isClickable = true
            setPadding(c.dp(16), c.dp(22), c.dp(16), c.dp(16))
            t.gravity = Gravity.CENTER; t.textAlignment = View.TEXT_ALIGNMENT_GRAVITY
            if (style == FULL) { gravity = Gravity.CENTER; t.textSize = 30f; setPadding(c.dp(20), c.dp(48), c.dp(20), c.dp(48)) }
            addView(t, lp(MP, WC))
            addView(v, c.gap(0, if (style == FULL) 24 else 2, 0, 0))
            addView(c.button("تمام", true) { close() }, c.gap(0, if (style == FULL) 36 else 14, 0, 0))
        }
        val f = object : FrameLayout(c) {
            override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_OUTSIDE || e.action == MotionEvent.ACTION_DOWN) close(); return true }
        }
        if (style != FULL) f.setPadding(c.dp(10), c.dp(10), c.dp(10), c.dp(14))
        f.addView(card, FrameLayout.LayoutParams(MP, if (style == FULL) MP else WC))
        val w = if (style == FULL) MP else minOf(c.resources.displayMetrics.widthPixels, c.dp(440))
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        if (style == SHEET || style == GLASS) flags = flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
        val l = WindowManager.LayoutParams(w, if (style == FULL) MP else WC, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT)
        if (blur && Build.VERSION.SDK_INT >= 31) { l.flags = l.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND; l.blurBehindRadius = c.dp(22) }
        l.gravity = if (style == SMALL) Gravity.TOP else Gravity.BOTTOM; l.dimAmount = if (style == GLASS) .2f else .35f; l.title = "سماعتي"
        if (style == FULL) {
            l.flags = l.flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            if (Build.VERSION.SDK_INT >= 28) l.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            if (Build.VERSION.SDK_INT >= 30) l.fitInsetsTypes = 0
            // نغطي الشاشة كلها مع شريط الأزرار
            val z = android.graphics.Point(); @Suppress("DEPRECATION") wm.defaultDisplay.getRealSize(z); l.width = z.x; l.height = z.y; l.gravity = Gravity.TOP or Gravity.LEFT
        }
        if (runCatching { wm.addView(f, l) }.isFailure) return
        root = f; body = card; refresh(); enter(card)
        ui.postDelayed({ view?.open(true) }, 260)
        Sound.chime(c)
        later(if (style == SMALL) 7_000 else 12_000)
    }
    private val away get() = c.dp(if (style == SMALL) -180 else if (style == FULL) 900 else 420).toFloat()
    private fun enter(v: View) {
        val a = v.animate()
        when (State.motion) {
            1 -> { v.scaleX = .55f; v.scaleY = .55f; v.alpha = 0f; a.scaleX(1f).scaleY(1f).alpha(1f).setDuration(380).setInterpolator(DecelerateInterpolator(2f)) }
            2 -> { v.translationY = away; a.translationY(0f).setDuration(760).setInterpolator(BounceInterpolator()) }
            3 -> { v.alpha = 0f; a.alpha(1f).setDuration(520) }
            else -> { v.translationY = away; a.translationY(0f).setDuration(420).setInterpolator(DecelerateInterpolator(2.2f)) }
        }
        a.start()
    }
    private fun later(ms: Long) { ui.removeCallbacks(hide); ui.postDelayed(hide, ms) }

    fun refresh() {
        val d = demo ?: State.pods ?: return
        title?.text = if (demo != null) d.model else State.name ?: d.model
        small?.text = d.line()
        view?.pods = d
    }
    /** تقفلت العلبة: تقفل الرسمة بعدها تنزل النافذة */
    fun closeSoon() { if (open && demo == null) { view?.open(false, 450); later(700) } }

    fun close(now: Boolean = false) {
        ui.removeCallbacks(hide)
        val f = root ?: return
        root = null; demo = null; view = null; title = null; small = null
        val end = { runCatching { wm.removeViewImmediate(f) }; closed() }
        if (now) { end(); return }
        val a = body?.animate()?.setDuration(230)?.setInterpolator(AccelerateInterpolator())
        if (State.motion == 1) a?.scaleX(.7f)?.scaleY(.7f)?.alpha(0f) else if (State.motion == 3) a?.alpha(0f) else a?.translationY(away)
        a?.withEndAction { end() }?.start()
    }
    companion object {
        const val SHEET = 0; const val GLASS = 1; const val SMALL = 2; const val FULL = 3
        val styles = listOf("من تحت", "زجاجية", "صغيرة فوق", "ملء الشاشة")
        val motions = listOf("انزلاق", "تكبير", "ارتداد", "ظهور")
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
