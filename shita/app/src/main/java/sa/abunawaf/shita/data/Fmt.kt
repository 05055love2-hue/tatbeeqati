package sa.abunawaf.shita.data

import java.util.Calendar
import java.util.Locale
import java.util.SimpleTimeZone
import kotlin.math.roundToInt

/** كل تنسيق الأرقام والأوقات في مكان واحد */
class Fmt(val s: Settings, val offset: Int) {
    /** علامة خفية تثبّت مكان السالب والدرجة وسط الكلام العربي */
    private fun ltr(x: String) = "\u200E$x\u200E"

    fun tempValue(c: Double): Double = if (s.temp == TempUnit.F) c * 9 / 5 + 32 else c
    fun temp(c: Double): String = if (c.isNaN()) NONE else ltr("${tempValue(c).roundToInt()}°")
    fun windNum(k: Double): String = if (k.isNaN()) NONE else "${(k * s.wind.k).roundToInt()}"
    fun wind(k: Double): String = if (k.isNaN()) NONE else "${windNum(k)} ${s.wind.short}"
    fun pct(p: Double): String = if (p.isNaN()) NONE else ltr("${p.roundToInt()}%")
    fun mm(v: Double): String = when {
        v.isNaN() -> NONE
        v == 0.0 -> "0 ملم"
        v < 0.1 -> "أقل من 0.1 ملم"
        v < 10 -> String.format(Locale.US, "%.1f ملم", v)
        else -> "${v.roundToInt()} ملم"
    }
    fun cm(v: Double): String = if (v.isNaN()) NONE else String.format(Locale.US, "%.1f سم", v)
    fun km(m: Double): String = when {
        m.isNaN() -> NONE
        m < 1000 -> "${m.roundToInt()} م"
        else -> "${(m / 1000).roundToInt()} كم"
    }
    fun hpa(p: Double): String = if (p.isNaN()) NONE else "${p.roundToInt()} هكتوباسكال"
    fun num(v: Double): String = if (v.isNaN()) NONE else "${v.roundToInt()}"

    private fun cal(sec: Long) = Calendar.getInstance(SimpleTimeZone(offset * 1000, "city"), Locale.US).apply { timeInMillis = sec * 1000 }

    fun hour(sec: Long): String = cal(sec).let { c ->
        val h = c.get(Calendar.HOUR_OF_DAY)
        "${if (h % 12 == 0) 12 else h % 12} ${if (h < 12) "ص" else "م"}"
    }
    fun clock(sec: Long): String = if (sec <= 0) NONE else cal(sec).let { c ->
        val h = c.get(Calendar.HOUR_OF_DAY)
        String.format(Locale.US, "%d:%02d %s", if (h % 12 == 0) 12 else h % 12, c.get(Calendar.MINUTE), if (h < 12) "ص" else "م")
    }
    fun dayKey(sec: Long): Int = cal(sec).let { it.get(Calendar.YEAR) * 1000 + it.get(Calendar.DAY_OF_YEAR) }
    fun day(sec: Long, now: Long): String = when (dayKey(sec)) {
        dayKey(now) -> "اليوم"
        dayKey(now + 86400) -> "بكرة"
        else -> DAYS[cal(sec).get(Calendar.DAY_OF_WEEK) - 1]
    }
    fun date(sec: Long): String = cal(sec).let { "${it.get(Calendar.DAY_OF_MONTH)} ${MONTHS[it.get(Calendar.MONTH)]}" }

    companion object {
        const val NONE = "—"
        private val DAYS = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        private val MONTHS = arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
        private val DIRS = arrayOf("شمالية", "شمالية شرقية", "شرقية", "جنوبية شرقية", "جنوبية", "جنوبية غربية", "غربية", "شمالية غربية")

        fun dir(d: Double): String = if (d.isNaN()) NONE else DIRS[(((d % 360 + 360) % 360) / 45).roundToInt() % 8]

        fun ago(min: Long): String = when {
            min < 1 -> "الآن"
            min == 1L -> "قبل دقيقة"
            min == 2L -> "قبل دقيقتين"
            min in 3..10 -> "قبل $min دقائق"
            min < 60 -> "قبل $min دقيقة"
            min < 120 -> "قبل ساعة"
            min < 180 -> "قبل ساعتين"
            min < 660 -> "قبل ${min / 60} ساعات"
            min < 1440 -> "قبل ${min / 60} ساعة"
            min < 2880 -> "قبل يوم"
            min < 4320 -> "قبل يومين"
            min < 15840 -> "قبل ${min / 1440} أيام"
            else -> "قبل ${min / 1440} يوم"
        }

        fun uv(v: Double): String = when {
            v.isNaN() -> NONE
            v < 3 -> "منخفض"
            v < 6 -> "متوسط"
            v < 8 -> "مرتفع"
            v < 11 -> "مرتفع جدًا"
            else -> "شديد الخطورة"
        }

        fun beaufort(k: Double): String = when {
            k.isNaN() -> NONE
            k < 2 -> "ساكنة"
            k < 12 -> "خفيفة"
            k < 29 -> "معتدلة"
            k < 50 -> "نشطة"
            k < 75 -> "شديدة"
            else -> "عاصفة"
        }

        fun humidity(h: Double): String = when {
            h.isNaN() -> NONE
            h < 30 -> "جو جاف"
            h < 60 -> "مريحة"
            h < 80 -> "رطوبة عالية"
            else -> "رطوبة عالية جدًا"
        }
    }
}
