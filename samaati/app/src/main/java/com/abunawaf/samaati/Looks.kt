package com.abunawaf.samaati

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.PathParser

/** ألوان السماعة: فاتح، غامق، طرف السماعة، ظلها، التفاصيل، اللمسة، داخل العلبة، عمق العلبة */
class Tint(val id: String, val name: String, vararg val c: Int)

/** أشكال السماعات. ترسمها art/make.py وتنحفظ في looks.txt، والشكل «كلاسيك» مرسوم في PodsView */
class Look(val id: String, val name: String, private val hinge: Float = 0f, private val grow: Float = 1f, val ledX: Float = -99f, val ledY: Float = 0f) {
    class Op(val group: Char, val c1: Char, val c2: Char, val alpha: Float, val line: Boolean, val path: Path) {
        val box = RectF().also { path.computeBounds(it, true) }
    }
    val ops = ArrayList<Op>()

    fun draw(c: Canvas, f: Paint, s: Paint, p: Float, tint: Tint, dark: Boolean, gone: (Int) -> Boolean) {
        fun mix(a: Float, b: Float) = a + (b - a) * p
        fun part(g: String, k: Float) = ops.forEach { if (it.group in g) one(c, f, s, it, if (it.group == 'N' || it.group == 'M') k * p else k, tint, dark) }
        c.save(); c.scale(1f, mix(1f, grow), 0f, hinge); part("LN", 1f); c.restore()
        part("CM", 1f); part("H", 1f)
        if (p > .02f) for (m in intArrayOf(-1, 1)) {
            c.save(); c.translate(mix(160f + m * 18, 160f + m * 106), 104f)
            val k = mix(.55f, 1.12f); c.scale(-m * k, k)
            part("U", (p * 2.2f).coerceAtMost(1f) * if (gone(m)) .4f else 1f); c.restore()
        }
    }
    private fun one(c: Canvas, f: Paint, s: Paint, o: Op, k: Float, t: Tint, dark: Boolean) {
        val a = k * o.alpha; if (a <= 0f) return
        f.color = Color.BLACK
        f.shader = LinearGradient(0f, o.box.top, 0f, o.box.bottom + .1f, fade(pick(t, o.c1), a), fade(pick(t, o.c2), a), Shader.TileMode.CLAMP)
        c.drawPath(o.path, f); f.shader = null
        if (o.line) { s.color = fade(if (dark) 0x38FFFFFF else 0x2614352B, k); c.drawPath(o.path, s) }
    }

    companion object {
        private const val KEYS = "ABTSKGIJ"
        fun pick(t: Tint, k: Char) = if (k == 'W') Color.WHITE else t.c[KEYS.indexOf(k)]
        fun fade(c: Int, k: Float) = Color.argb((Color.alpha(c) * k.coerceIn(0f, 1f)).toInt(), Color.red(c), Color.green(c), Color.blue(c))
        private fun h(s: String) = s.split(" ").map { (0xFF000000 or it.toLong(16)).toInt() }.toIntArray()
        val tints = listOf(
            Tint("white", "أبيض", *h("FFFFFF D0D9D6 B9C4C1 8F9C99 2B3634 17B26A 9DAAA7 64726E")),
            Tint("black", "أسود", *h("4A5250 1A1F1E 6B7573 3C4442 050706 35C48D 2A312F 0C100F")),
            Tint("gold", "ذهبي", *h("F8E3B0 C99B45 A98546 7D5F2C 3B2A0E FFFFFF 9C7737 5E4418")),
            Tint("pink", "وردي", *h("FFD9E4 EE8FAE D07A97 A95673 4F1B2E FFFFFF C0688A 7F3450")),
            Tint("blue", "أزرق", *h("A9CBFF 3E73D8 6288C8 37599A 0D1F42 FFFFFF 3A5FA8 1B3160")),
            Tint("green", "أخضر", *h("A8E6C8 2E9A6C 5DAE8A 2F7657 0B2E20 FFFFFF 2F8460 16503A")),
            Tint("purple", "بنفسجي", *h("DCCBFF 8A5FD6 9F82D2 6A4CA0 26134A FFFFFF 7450B4 412870")),
            Tint("red", "أحمر", *h("FF9C94 C92F33 C2605F 8A2D30 3A0B0D FFFFFF 9E3034 5A1518")),
            Tint("orange", "برتقالي", *h("FFD2A1 EE7F2B D08A54 9A5A28 40200A FFFFFF BE6A2C 743B12")),
            Tint("silver", "فضّي", *h("F1F4F7 98A3AF A6B0BA 6E7985 252C34 2F6FED 7F8B97 4A545F")),
        )
        lateinit var all: List<Look>; private set
        fun load(c: Context) {
            val l = arrayListOf(Look("classic", "كلاسيك"))
            c.assets.open("looks.txt").bufferedReader().forEachLine {
                val a = it.split("|")
                if (a[0] == "look") l += Look(a[1], a[2], a[3].toFloat(), a[4].toFloat(), a[5].toFloat(), a[6].toFloat())
                else if (a.size == 6) l.last().ops += Op(a[0][0], a[1][0], a[2][0], a[3].toFloat(), a[4] == "1", PathParser.createPathFromPathData(a[5]))
            }
            all = l
        }
        val now get() = all.firstOrNull { it.id == State.look } ?: all[0]
        val tint get() = tints.firstOrNull { it.id == State.tint } ?: tints[0]
    }
}
