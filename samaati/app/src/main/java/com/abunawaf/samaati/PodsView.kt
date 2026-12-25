package com.abunawaf.samaati

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.view.animation.DecelerateInterpolator

val Context.night get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
val Context.ink get() = if (night) 0xFFF1F6F4.toInt() else 0xFF14211D.toInt()
val Context.soft get() = if (night) 0xFF9DB0AA.toInt() else 0xFF5A6B65.toInt()
val Context.card get() = if (night) 0xFF1B2724.toInt() else Color.WHITE
val Context.accent get() = if (night) 0xFF35C48D.toInt() else 0xFF12805A.toInt()

/** رسمة العلبة والسماعتين: تنفتح العلبة وتطلع منها السماعات وتحت كل وحدة شحنها */
class PodsView(c: Context) : View(c) {
    var pods: Pods? = null
        set(v) { if (field != v) { field = v; contentDescription = v?.line() ?: "العلبة مقفلة"; invalidate() } }
    private var p = 0f
    /** رسمة بس، بدون أرقام الشحن */
    var bare = false
    /** شكل محدد لصور الاختيار، وإلا ناخذ اللي اختاره المستخدم */
    var look: Look? = null
    fun still() { p = 1f; invalidate() }
    fun replay() { anim?.cancel(); p = 0f; invalidate(); open(true, 700) }
    private var anim: ValueAnimator? = null
    private val f = Paint(Paint.ANTI_ALIAS_FLAG)
    private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f }
    private val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val r = RectF(); private val path = Path(); private val rad = FloatArray(8)
    private val heavy = Typeface.create("sans-serif-medium", Typeface.BOLD)

    fun open(on: Boolean, ms: Long = 850) {
        val to = if (on) 1f else 0f
        anim?.cancel()
        if (p == to) return
        anim = ValueAnimator.ofFloat(p, to).apply {
            duration = ms; interpolator = DecelerateInterpolator(1.7f)
            addUpdateListener { p = it.animatedValue as Float; invalidate() }; start()
        }
    }
    override fun onDetachedFromWindow() { anim?.end(); super.onDetachedFromWindow() }
    override fun onMeasure(w: Int, h: Int) { val x = MeasureSpec.getSize(w); setMeasuredDimension(x, x * (if (bare) 184 else 238) / 320) }

    private fun mix(a: Float, b: Float) = a + (b - a) * p
    private fun a(c: Int, k: Float) = Color.argb((Color.alpha(c) * k.coerceIn(0f, 1f)).toInt(), Color.red(c), Color.green(c), Color.blue(c))
    private fun box(c: Canvas, l: Float, tp: Float, rt: Float, b: Float, top: Float, bot: Float, c1: Int, c2: Int = c1, k: Float = 1f, line: Int = 0) {
        for (i in 0..3) { rad[i] = top; rad[i + 4] = bot }
        r.set(l, tp, rt, b); path.rewind(); path.addRoundRect(r, rad, Path.Direction.CW)
        f.color = Color.BLACK
        f.shader = LinearGradient(0f, tp, 0f, b, a(c1, k), a(c2, k), Shader.TileMode.CLAMP); c.drawPath(path, f); f.shader = null
        if (line != 0) { s.color = a(line, k); c.drawPath(path, s) }
    }
    private fun oval(c: Canvas, x: Float, y: Float, rx: Float, ry: Float, col: Int) { f.color = col; r.set(x - rx, y - ry, x + rx, y + ry); c.drawOval(r, f) }

    override fun onDraw(c: Canvas) {
        val dark = context.night
        val look = look ?: Look.now; val tint = Look.tint; val white = tint.id == "white"
        val w1 = if (!white) tint.c[0] else if (dark) 0xFFFDFEFE.toInt() else Color.WHITE
        val w2 = if (!white) tint.c[1] else if (dark) 0xFFC0CAC7.toInt() else 0xFFD0D9D6.toInt()
        val ln = if (!dark) 0x2614352B else if (white) 0 else 0x38FFFFFF
        val gr = tint.c[5]
        c.save(); val z = width / 320f; c.scale(z, z)
        oval(c, 160f, 171f, mix(50f, 56f), 5f, if (dark) 0x66000000 else 0x1C10302A)
        if (look.ops.isNotEmpty()) {
            look.draw(c, f, s, p, tint, dark) { m -> gone(m) }
            if (look.ledX > 0 && look.ledY < 200) oval(c, look.ledX, look.ledY, 3f, 3f, if (pods?.caseCharging == true) 0xFFF5A524.toInt() else gr)
        } else classic(c, w1, w2, ln, gr) { old, k -> if (white) old.toInt() else tint.c[k] }
        if (this.look == null && State.label.isNotBlank()) name(c, look, tint)
        if (!bare) pods?.let { d ->
            if (d.isSingle) level(c, 160f, "السماعة", d.single, false)
            else { level(c, 54f, "اليسار", d.left, d.leftCharging); level(c, 160f, "العلبة", d.case, d.caseCharging); level(c, 266f, "اليمين", d.right, d.rightCharging) }
        }
        c.restore()
    }

    /** اسم المستخدم على العلبة، يصغر عشان يدخل في مكانه */
    private fun name(c: Canvas, l: Look, tint: Tint) {
        val (y, w) = when (l.id) {
            "long" -> 148f to 60f; "bean" -> 129f to 84f; "disc" -> 140f to 27f; "blade" -> 143f to 88f; "clear" -> 149f to 72f; "sport" -> 124f to 100f
            "clip" -> 132f to 92f; "head" -> 132f to 46f; "gem" -> 128f to 62f; "cat" -> 159f to 62f; "heart" -> 123f to 78f; else -> 149f to 78f
        }
        val dark = tint.id == "black" && l.id != "head"
        t.typeface = heavy; t.textSize = if (l.id == "clear") 10f else 14f
        val m = t.measureText(State.label); if (m > w) t.textSize = t.textSize * w / m
        t.color = Look.fade(if (dark) Color.WHITE else if (l.id == "head") context.ink else tint.c[4], .8f)
        c.drawText(State.label, 160f, y, t)
    }

    private fun gone(m: Int) = pods?.let { !it.isSingle && !it.empty && (if (m < 0) it.left else it.right) == null } == true

    /** الشكل الأول «كلاسيك» */
    private fun classic(c: Canvas, w1: Int, w2: Int, ln: Int, gr: Int, t6: (Long, Int) -> Int) {
        val lt = mix(62f, 26f); val lb = mix(96f, 92f)
        box(c, 110f, lt, 210f, lb, 30f, mix(4f, 10f), w1, w2, 1f, ln)
        if (p > 0f) {
            box(c, 118f, lt + 8, 202f, lb + 4, 23f, 4f, t6(0xFFAEBAB7, 6), t6(0xFF8D9A97, 6), p)
            box(c, 128f, lt + 20, 156f, lb + 4, 14f, 0f, t6(0xFF7C8987, 7), k = p)
            box(c, 164f, lt + 20, 192f, lb + 4, 14f, 0f, t6(0xFF7C8987, 7), k = p)
        }
        box(c, 110f, mix(94f, 88f), 210f, 168f, mix(4f, 12f), 34f, w1, w2, 1f, ln)
        if (p > 0f) {
            box(c, 118f, 90f, 202f, 99f, 5f, 5f, t6(0xFF8D9A97, 6), k = p)
            oval(c, 142f, 95f, 15f, 3.4f, a(t6(0xFF56625F, 7), p)); oval(c, 178f, 95f, 15f, 3.4f, a(t6(0xFF56625F, 7), p))
        }
        oval(c, 160f, 124f, 3f, 3f, if (pods?.caseCharging == true) 0xFFF5A524.toInt() else gr)
        if (p > .02f) for (m in intArrayOf(-1, 1)) {
            c.save(); c.translate(mix(160f + m * 18, 160f + m * 106), 104f)
            val k = mix(.55f, 1.12f); c.scale(-m * k, k); val al = (p * 2.2f).coerceAtMost(1f) * if (gone(m)) .4f else 1f
            c.save(); c.translate(20f, -13f); c.rotate(24f)
            box(c, -9f, -12f, 11f, 12f, 10f, 10f, t6(0xFFB9C4C1, 2), t6(0xFF8F9C99, 3), al); oval(c, 10f, 0f, 3f, 6f, a(t6(0xFF6F7C79, 4), al)); c.restore()
            box(c, -21f, -20f, -1f, 38f, 10f, 10f, w1, w2, al, ln)
            box(c, -21f, 22f, -1f, 26f, 0f, 0f, gr, k = al)
            f.shader = LinearGradient(0f, -37f, 0f, 6f, a(w1, al), a(w2, al), Shader.TileMode.CLAMP); r.set(-23f, -37f, 21f, 5f); c.drawOval(r, f); f.shader = null
            if (ln != 0) { s.color = a(ln, al * .7f); c.drawOval(r, s) }
            oval(c, -8f, -18f, 3.2f, 3.2f, a(t6(0xFF2B3634, 4), al))
            c.restore()
        }
    }

    private fun level(c: Canvas, x: Float, name: String, v: Int?, charging: Boolean) {
        val k = ((p - .35f) / .65f).coerceIn(0f, 1f); if (k <= 0f) return
        t.typeface = heavy; t.textSize = 19f; t.color = a(if (v == null) context.soft else context.ink, k)
        val str = v?.let { "$it%" } ?: "—"
        val shift = if (charging && v != null) 7f else 0f
        c.drawText(str, x + shift, 200f, t)
        val low = v != null && v <= 20 && !charging
        val col = if (low) 0xFFE5484D.toInt() else 0xFF17B26A.toInt()
        if (shift > 0) {
            val bx = x + shift - t.measureText(str) / 2 - 13
            path.rewind(); path.moveTo(bx + 6, 185f); path.lineTo(bx, 194.5f); path.lineTo(bx + 4, 194.5f); path.lineTo(bx + 2.5f, 201.5f); path.lineTo(bx + 9, 191f); path.lineTo(bx + 5, 191f); path.close()
            f.color = a(col, k); c.drawPath(path, f)
        }
        box(c, x - 26, 206f, x + 26, 212f, 3f, 3f, if (context.night) 0xFF33433E.toInt() else 0xFFDFE7E4.toInt(), k = k)
        if (v != null && v > 0) box(c, x - 26, 206f, x - 26 + (52f * v / 100 * k).coerceAtLeast(6f), 212f, 3f, 3f, col, k = k)
        t.typeface = Typeface.DEFAULT; t.textSize = 13f; t.color = a(context.soft, k)
        c.drawText(name, x, 229f, t)
    }
}
