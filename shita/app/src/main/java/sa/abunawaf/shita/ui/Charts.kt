package sa.abunawaf.shita.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Hour
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Metric(val label: String) { TEMP("الحرارة"), RAIN("المطر"), WIND("الرياح"), HUM("الرطوبة") }

private fun Metric.v(h: Hour) = when (this) { Metric.TEMP -> h.temp; Metric.RAIN -> h.pop; Metric.WIND -> h.wind; Metric.HUM -> h.humidity }

/** شريط الساعات: منحنى متصل تنسحب معه، من اليمين (الحين) إلى اليسار */
@Composable
fun HourRibbon(hours: List<Hour>, fmt: Fmt, nowSec: Long, metric: Metric = Metric.TEMP, modifier: Modifier = Modifier) {
    if (hours.isEmpty()) return
    val p = LocalPal.current
    val w = 60.dp
    val plot = 74.dp
    val vals = hours.map { metric.v(it) }
    val good = vals.filter { !it.isNaN() }
    val pct = metric == Metric.RAIN || metric == Metric.HUM
    val lo = if (pct) 0.0 else if (metric == Metric.WIND) 0.0 else good.minOrNull() ?: 0.0
    val hi = if (pct) 100.0 else maxOf(good.maxOrNull() ?: 1.0, lo + if (metric == Metric.WIND) 20.0 else 4.0)
    fun y(v: Double): Float = (1f - ((v - lo) / (hi - lo)).toFloat()).coerceIn(0f, 1f)
    val color = when (metric) { Metric.TEMP -> p.heat; else -> p.ice }
    // الارتفاعات تكبر مع خط الجوال عشان الأرقام ما تركب على المنحنى
    val (timeH, numH) = with(LocalDensity.current) { 18.sp.toDp() to 20.sp.toDp() }
    val head = numH + 20.dp
    Box(modifier.horizontalScroll(rememberScrollState()).padding(vertical = 14.dp)) {
        Canvas(Modifier.padding(top = timeH + 34.dp + head).width(w * hours.size).height(plot)) {
            val cw = w.toPx()
            fun pt(i: Int) = Offset(size.width - (i + .5f) * cw, y(vals[i]) * size.height)
            val line = Path(); val fill = Path()
            var open = false; var lastX = 0f
            for (i in vals.indices) {
                if (vals[i].isNaN()) { if (open) { fill.lineTo(lastX, size.height); fill.close() }; open = false; continue }
                val a = pt(i)
                if (!open) { line.moveTo(a.x, a.y); fill.moveTo(a.x, size.height); fill.lineTo(a.x, a.y); open = true }
                else { val b = pt(i - 1); val m = (a.x + b.x) / 2; line.cubicTo(m, b.y, m, a.y, a.x, a.y); fill.cubicTo(m, b.y, m, a.y, a.x, a.y) }
                lastX = a.x
            }
            if (open) { fill.lineTo(lastX, size.height); fill.close() }
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = .3f), color.copy(alpha = 0f))))
            drawPath(line, color, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            if (!vals[0].isNaN()) { drawCircle(p.ink, 4.6.dp.toPx(), pt(0)); drawCircle(color, 2.8.dp.toPx(), pt(0)) }
        }
        Row {
            hours.forEachIndexed { i, h ->
                Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                    val now = h.time <= nowSec
                    Text(if (now) "الحين" else fmt.hour(h.time), fontSize = 12.sp, lineHeight = 18.sp, color = if (now) p.ink else p.dim, fontWeight = if (now) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    Box(Modifier.height(34.dp), Alignment.Center) { if (metric == Metric.WIND) WindArrow(h.windDir, 20.dp) else WxIcon(h.code, h.isDay, 27.dp) }
                    // الرقم يجلس فوق نقطته على المنحنى
                    Box(Modifier.height(head + plot)) {
                        val v = vals[i]
                        Text(when (metric) { Metric.TEMP -> fmt.temp(v); Metric.WIND -> fmt.windNum(v); else -> fmt.pct(v) }, Modifier.offset(y = 12.dp + plot * (if (v.isNaN()) 0f else y(v))), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                    val foot = when (metric) { Metric.RAIN -> if (h.precip > 0) fmt.mm(h.precip) else ""; Metric.WIND -> fmt.s.wind.short; Metric.TEMP -> if (h.pop >= 10) fmt.pct(h.pop) else ""; Metric.HUM -> "" }
                    Text(foot, fontSize = 11.sp, lineHeight = 16.sp, color = p.ice, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** السهم يشير لوين رايحة الرياح */
@Composable
fun WindArrow(from: Double, size: Dp, color: Color = LocalPal.current.ice) {
    val d = "رياح ${Fmt.dir(from)}"
    Canvas(Modifier.width(size).height(size).semantics { contentDescription = d }) {
        if (from.isNaN()) return@Canvas
        rotate((from + 180).toFloat()) {
            val w = this.size.width
            drawPath(Path().apply { moveTo(w / 2, w * .04f); lineTo(w * .84f, w * .92f); lineTo(w / 2, w * .72f); lineTo(w * .16f, w * .92f); close() }, color)
        }
    }
}

/** بوصلة الرياح */
@Composable
fun Compass(from: Double, center: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val d = "بوصلة الرياح: ${Fmt.dir(from)}"
    Box(modifier.aspectRatio(1f).semantics { contentDescription = d }, Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val r = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2)
            for (i in 0 until 72) {
                val a = i * PI / 36; val big = i % 18 == 0; val mid = i % 9 == 0
                val r1 = r * .8f; val r0 = r1 - (if (big) 14 else if (mid) 10 else 6).dp.toPx()
                val s = sin(a).toFloat(); val k = cos(a).toFloat()
                drawLine(p.ink.copy(alpha = if (big) .95f else if (mid) .6f else .28f), Offset(c.x + s * r0, c.y - k * r0), Offset(c.x + s * r1, c.y - k * r1), (if (big) 2.2f else 1.2f).dp.toPx(), StrokeCap.Round)
            }
            if (!from.isNaN()) rotate((from + 180).toFloat(), c) {
                val q = r * .62f
                drawPath(Path().apply { moveTo(c.x, c.y - q); lineTo(c.x + 11.dp.toPx(), c.y - q + 22.dp.toPx()); lineTo(c.x, c.y - q + 16.dp.toPx()); lineTo(c.x - 11.dp.toPx(), c.y - q + 22.dp.toPx()); close() }, p.warm)
                drawLine(p.warm, Offset(c.x, c.y + q * .72f), Offset(c.x, c.y + q), 3.dp.toPx(), StrokeCap.Round)
            }
        }
        val f = 13.sp
        Text("شمال", Modifier.align(Alignment.TopCenter), fontSize = f, fontWeight = FontWeight.SemiBold)
        Text("جنوب", Modifier.align(Alignment.BottomCenter), fontSize = f)
        // الشاشة يمين لليسار، والشرق لازم يكون على يمين البوصلة
        Text("شرق", Modifier.align(Alignment.CenterStart), fontSize = f)
        Text("غرب", Modifier.align(Alignment.CenterEnd), fontSize = f)
        center()
    }
}

/** مدى حرارة اليوم بالنسبة لكل الأيام */
@Composable
fun RangeBar(min: Double, max: Double, lo: Double, hi: Double, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Canvas(modifier.height(6.dp)) {
        val span = (hi - lo).coerceAtLeast(1.0)
        val a = ((min - lo) / span).toFloat(); val b = ((max - lo) / span).toFloat()
        val r = CornerRadius(size.height / 2)
        drawRoundRect(p.ink.copy(alpha = .14f), cornerRadius = r)
        val x0 = size.width * (1 - b); val x1 = size.width * (1 - a)
        drawRoundRect(Brush.horizontalGradient(listOf(p.heat, p.ice), x0, x1), Offset(x0, 0f), Size((x1 - x0).coerceAtLeast(size.height), size.height), r)
    }
}

/** قوس الشمس من الشروق للغروب */
@Composable
fun SunArc(rise: Long, set: Long, now: Long, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        val m = 14.dp.toPx(); val base = size.height - 6.dp.toPx()
        // الشرق (الشروق) يمين
        fun at(f: Float) = Offset(size.width - m - (size.width - 2 * m) * f, base - sin(f * PI).toFloat() * (base - m))
        val arc = Path().apply { for (i in 0..60) at(i / 60f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        drawPath(arc, p.ink.copy(alpha = .25f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        drawLine(p.line, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        if (set > rise && now in rise..set) {
            val f = (now - rise).toFloat() / (set - rise)
            val done = Path().apply { for (i in 0..60) at(f * i / 60f).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
            drawPath(done, p.warm, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(p.warm.copy(alpha = .25f), 13.dp.toPx(), at(f)); drawCircle(p.warm, 7.dp.toPx(), at(f))
        }
    }
}

/** مقياس الأشعة من 0 إلى 11+ */
@Composable
fun UvBar(v: Double) {
    val p = LocalPal.current
    val cs = listOf(Color(0xFF4FAE6A), Color(0xFFE3C13A), Color(0xFFEE8B33), Color(0xFFD9483F), Color(0xFF8E57C2))
    Canvas(Modifier.fillMaxWidth().height(14.dp)) {
        val h = 8.dp.toPx(); val y = (size.height - h) / 2
        drawRoundRect(Brush.horizontalGradient(cs.reversed()), Offset(0f, y), Size(size.width, h), CornerRadius(h / 2))
        if (!v.isNaN()) { val x = size.width * (1 - (v / 12).toFloat().coerceIn(0f, 1f)); val r = size.height / 2; val cx = x.coerceIn(r, size.width - r); drawCircle(Color.White, r, Offset(cx, r)); drawCircle(p.top, r * .55f, Offset(cx, r)) }
    }
}

@Composable fun Gap(h: Int) = Spacer(Modifier.height(h.dp))
