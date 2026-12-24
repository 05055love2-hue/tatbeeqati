package sa.abunawaf.shita.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.cos

/** أكثر من 35 ألف مدينة داخل التطبيق (GeoNames)، فالبحث بالعربي يشتغل حتى بدون نت */
class CityDb(private val ctx: Context) {
    class City(val ar: String, val en: String, val cc: String, val lat: Double, val lon: Double, val keys: List<String>)

    private var list: List<City>? = null
    private val lock = Mutex()

    private suspend fun all(): List<City> = lock.withLock {
        list ?: withContext(Dispatchers.IO) {
            ctx.assets.open("cities.tsv").bufferedReader().useLines { it.mapNotNull(::parse).toList() }
        }.also { list = it }
    }

    /** نجهّز القائمة أول ما تنفتح صفحة البحث */
    suspend fun warm() { all() }

    suspend fun search(q: String, max: Int = 25): List<Place> {
        val l = all()
        return withContext(Dispatchers.Default) { find(l, q, max).map { it.place() } }
    }

    /** أكبر المدن في المنطقة الظاهرة، متباعدة عشان أسماؤها ما تتداخل على الخريطة */
    suspend fun labels(b: Box, max: Int = 22): List<City> {
        val l = all()
        return withContext(Dispatchers.Default) { spread(l, b, max) }
    }

    /** أقرب مدينة معروفة للإحداثيات: نعرف اسم مكانك من داخل الجوال بدون ما نرسل موقعك لأحد */
    suspend fun nearest(lat: Double, lon: Double, maxKm: Double = 60.0): City? {
        val l = all()
        return withContext(Dispatchers.Default) { near(l, lat, lon, maxKm) }
    }

    companion object {
        fun parse(line: String): City? {
            val f = line.split('\t')
            if (f.size < 7) return null
            val lat = f[3].toDoubleOrNull() ?: return null
            val lon = f[4].toDoubleOrNull() ?: return null
            val keys = (listOf(f[0], f[1]) + f[6].split('|')).map(::norm).filter { it.isNotEmpty() }.distinct()
            return City(f[0], f[1], f[2], lat, lon, keys)
        }

        /** نوحّد الكتابة: أ إ آ ← ا، ة ← ه، ى ← ي، وبدون تشكيل ولا علامات. مكتوبة يدويًا عشان تجهز القائمة بسرعة */
        fun norm(s: String): String {
            // الحروف اللاتينية اللي عليها علامات بس تحتاج التفكيك
            val t = if (s.any { it in '\u00C0'..'\u024F' || it in '\u1E00'..'\u1EFF' }) java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD) else s
            val o = StringBuilder(t.length)
            for (c in t) when (c) {
                'أ', 'إ', 'آ' -> o.append('ا')
                'ة' -> o.append('ه')
                'ى' -> o.append('ي')
                'ؤ' -> o.append('و')
                'ئ' -> o.append('ي')
                'ı' -> o.append('i')
                in '\u064B'..'\u065F', in '\u0300'..'\u036F', '\u0670', '\u0640', '\u200E', '\u200F', '\'', '’', '‘', '`', '-' -> Unit
                else -> if (c.isWhitespace()) { if (o.isNotEmpty() && o.last() != ' ') o.append(' ') } else o.append(c.lowercaseChar())
            }
            return o.toString().trim()
        }

        fun find(l: List<City>, q: String, max: Int): List<City> {
            val k = norm(q)
            if (k.length < 2) return emptyList()
            fun rank(c: City): Int = c.keys.minOf { n ->
                when {
                    n == k || n == "ال$k" -> 0
                    n.startsWith(k) || n.startsWith("ال$k") -> 1
                    n.contains(" $k") -> 2
                    k.length >= 3 && n.contains(k) -> 3
                    else -> 9
                }
            }
            // القائمة مرتبة أصلًا بعدد السكان، والترتيب ثابت
            return l.asSequence().map { it to (if (it.keys.isEmpty()) 9 else rank(it)) }.filter { it.second < 9 }
                .sortedBy { it.second }.take(max).map { it.first }.toList()
        }

        fun spread(l: List<City>, b: Box, max: Int): List<City> {
            val out = ArrayList<City>()
            for (c in l) { // مرتبة من الأكبر للأصغر
                if (c.ar.isEmpty() || c.lat !in b.south..b.north || c.lon !in b.west..b.east) continue
                if (out.any { kotlin.math.abs(it.lon - c.lon) < b.w * .2 && kotlin.math.abs(it.lat - c.lat) < b.h * .05 }) continue
                out += c
                if (out.size >= max) break
            }
            return out
        }

        fun near(l: List<City>, lat: Double, lon: Double, maxKm: Double): City? {
            val kx = 111.32 * cos(Math.toRadians(lat))
            var best: City? = null
            var bd = maxKm * maxKm
            for (c in l) {
                val dy = (c.lat - lat) * 110.57
                if (dy > maxKm || dy < -maxKm) continue
                val dx = (c.lon - lon) * kx
                val d = dx * dx + dy * dy
                if (d < bd) { bd = d; best = c }
            }
            return best
        }

        private val AR = Locale.forLanguageTag("ar")
        fun country(cc: String): String = runCatching { Locale.Builder().setRegion(cc).build().getDisplayCountry(AR) }.getOrDefault("").ifBlank { cc }
    }
}

fun CityDb.City.place() = Place(ar.ifEmpty { en }, CityDb.country(cc), lat, lon)
