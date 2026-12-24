package sa.abunawaf.shita.data

import org.json.JSONException
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.tan

enum class Layer(val label: String, val unit: String) {
    RAIN("أمطار", "ملم/ساعة"), CLOUD("سحب", "٪"), WIND("رياح", "كم/س"), TEMP("حرارة", "°م")
}

data class Box(val south: Double, val west: Double, val north: Double, val east: Double) {
    val w get() = east - west
    val h get() = north - south
    fun contains(o: Box) = o.south >= south && o.north <= north && o.west >= west && o.east <= east
}

/** قيم حقيقية من نموذج التوقعات على شبكة نقاط تغطي الخريطة الظاهرة */
class Grid(val box: Box, val cols: Int, val rows: Int, val times: LongArray, private val v: Map<Layer, Array<FloatArray>>, private val dir: Array<FloatArray>, val fetchedAt: Long) {
    private val yN = mercY(box.north)
    private val yS = mercY(box.south)

    /** u من الغرب للشرق، w من الشمال للجنوب (0..1)، والصفوف متساوية على إسقاط الخريطة */
    fun at(layer: Layer, t: Int, u: Double, w: Double): Float = lerp(v.getValue(layer)[t], u, w)

    /** سرعة الرياح عند النقطة، واتجاه هبوبها (من وين جاية) */
    fun windAt(t: Int, u: Double, w: Double): Pair<Float, Float> {
        val s = v.getValue(Layer.WIND)[t]
        var x = 0.0; var y = 0.0; var sum = 0.0
        corners(u, w) { i, k ->
            if (!s[i].isNaN() && !dir[t][i].isNaN()) {
                val a = Math.toRadians(dir[t][i].toDouble())
                x += sin(a) * k; y += cos(a) * k; sum += k
            }
        }
        val d = if (sum > 0 && hypot(x, y) > 1e-6) ((Math.toDegrees(atan2(x, y)) + 360) % 360).toFloat() else Float.NaN
        return lerp(s, u, w) to d
    }

    fun uv(lat: Double, lon: Double): Pair<Double, Double>? {
        val u = (lon - box.west) / box.w
        val w = (yN - mercY(lat)) / (yN - yS)
        return if (u in 0.0..1.0 && w in 0.0..1.0) u to w else null
    }

    private inline fun corners(u: Double, w: Double, f: (Int, Double) -> Unit) {
        val x = (u.coerceIn(0.0, 1.0) * (cols - 1)); val y = (w.coerceIn(0.0, 1.0) * (rows - 1))
        val x0 = x.toInt().coerceAtMost(cols - 2); val y0 = y.toInt().coerceAtMost(rows - 2)
        val fx = x - x0; val fy = y - y0
        f(y0 * cols + x0, (1 - fx) * (1 - fy)); f(y0 * cols + x0 + 1, fx * (1 - fy))
        f((y0 + 1) * cols + x0, (1 - fx) * fy); f((y0 + 1) * cols + x0 + 1, fx * fy)
    }

    private fun lerp(a: FloatArray, u: Double, w: Double): Float {
        var s = 0.0; var k = 0.0
        corners(u, w) { i, c -> if (!a[i].isNaN()) { s += a[i] * c; k += c } }
        return if (k < 0.5) Float.NaN else (s / k).toFloat()
    }

    companion object {
        const val COLS = 8
        const val ROWS = 9
        const val HOURS = 24
        fun mercY(lat: Double): Double = ln(tan(PI / 4 + Math.toRadians(lat.coerceIn(-85.0, 85.0)) / 2))
        fun mercLat(y: Double): Double = Math.toDegrees(2 * atan(exp(y)) - PI / 2)
        fun wrapLon(l: Double): Double = ((l + 180) % 360 + 360) % 360 - 180

        /** النقاط بالترتيب: صف صف من الشمال، ومن الغرب للشرق */
        fun points(b: Box, cols: Int = COLS, rows: Int = ROWS): Pair<List<Double>, List<Double>> {
            val yN = mercY(b.north); val yS = mercY(b.south)
            val la = ArrayList<Double>(); val lo = ArrayList<Double>()
            for (r in 0 until rows) for (c in 0 until cols) {
                la += mercLat(yN + (yS - yN) * r / (rows - 1))
                lo += wrapLon(b.west + b.w * c / (cols - 1))
            }
            return la to lo
        }

        fun parse(raw: String, b: Box, now: Long, cols: Int = COLS, rows: Int = ROWS): Grid {
            val l = WeatherParser.many(raw)
            if (l.size != cols * rows) throw JSONException("grid size ${l.size}")
            val t0 = l[0].getJSONObject("hourly").getJSONArray("time")
            val n = t0.length()
            if (n == 0) throw JSONException("empty grid")
            fun col(key: String) = Array(n) { FloatArray(l.size) { Float.NaN } }.also { out ->
                l.forEachIndexed { i, o ->
                    val a = o.getJSONObject("hourly").optJSONArray(key)
                    if (a != null) for (t in 0 until minOf(n, a.length())) if (!a.isNull(t)) out[t][i] = a.getDouble(t).toFloat()
                }
            }
            return Grid(
                b, cols, rows, LongArray(n) { t0.getLong(it) },
                mapOf(Layer.TEMP to col("temperature_2m"), Layer.RAIN to col("precipitation"), Layer.CLOUD to col("cloud_cover"), Layer.WIND to col("wind_speed_10m")),
                col("wind_direction_10m"), now,
            )
        }

        suspend fun load(b: Box): Grid {
            val (la, lo) = points(b)
            val raw = Net.get(OpenMeteo.gridUrl(la, lo, HOURS))
            return try { parse(raw, b, System.currentTimeMillis()) } catch (e: JSONException) { throw WxError.Server() }
        }
    }
}

/** ألوان الطبقات، ونفسها تطلع في مفتاح الألوان */
object Ramp {
    /** القيمة ← لون ARGB */
    fun stops(l: Layer): List<Pair<Float, Long>> = when (l) {
        Layer.RAIN -> listOf(0f to 0x0066B8FFL, 0.1f to 0x5566B8FFL, 0.5f to 0xAA3D8BFFL, 2f to 0xC82456D6L, 5f to 0xD87A3FE0L, 10f to 0xE6D63FB0L, 20f to 0xF0FF5A5AL)
        Layer.CLOUD -> listOf(0f to 0x00FFFFFFL, 20f to 0x1EDCE6F0L, 50f to 0x78D5E0ECL, 80f to 0x96C3D0DEL, 100f to 0xB4AEBDCEL)
        Layer.WIND -> listOf(0f to 0x3C5FA8D3L, 15f to 0x8C5FC7C0L, 30f to 0xAA8BCB5AL, 45f to 0xBEF0B63CL, 60f to 0xCDF0743CL, 90f to 0xDCD03A6EL)
        Layer.TEMP -> listOf(-20f to 0xB45A3FA8L, -5f to 0xAA3D6BE0L, 5f to 0xA04CB4F0L, 15f to 0x966FD3B0L, 25f to 0xA0E8D35AL, 35f to 0xAAF08C3CL, 45f to 0xB9D03434L)
    }

    fun color(l: Layer, x: Float): Int = color(stops(l), x)

    fun color(s: List<Pair<Float, Long>>, x: Float): Int {
        if (x.isNaN()) return 0
        if (x <= s.first().first) return s.first().second.toInt()
        for (i in 1 until s.size) if (x <= s[i].first) {
            val f = (x - s[i - 1].first) / (s[i].first - s[i - 1].first)
            var out = 0
            for (sh in intArrayOf(24, 16, 8, 0)) {
                val a = (s[i - 1].second shr sh and 0xFF).toFloat(); val b = (s[i].second shr sh and 0xFF).toFloat()
                out = out or ((a + (b - a) * f + 0.5f).toInt() shl sh)
            }
            return out
        }
        return s.last().second.toInt()
    }
}
