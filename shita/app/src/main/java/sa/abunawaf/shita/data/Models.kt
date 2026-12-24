package sa.abunawaf.shita.data

import java.util.Locale

/** مكان محفوظ أو مختار. الإحداثيات مقرّبة لخانتين (حوالي كيلو) لحماية الخصوصية. */
data class Place(
    val name: String,
    val region: String,
    val lat: Double,
    val lon: Double,
    val isCurrent: Boolean = false,
) {
    val id: String get() = String.format(Locale.US, "%.2f,%.2f", lat, lon)
}

/** القيم الناقصة من المصدر تكون NaN وتنعرض «—»، وما نخترع بدالها شي. */
data class Current(
    val time: Long, val temp: Double, val feels: Double, val humidity: Double, val precip: Double,
    val code: Int, val cloud: Double, val pressure: Double, val wind: Double, val windDir: Double,
    val gust: Double, val isDay: Boolean,
)

data class Hour(
    val time: Long, val temp: Double, val feels: Double, val humidity: Double, val dew: Double,
    val pop: Double, val precip: Double, val snow: Double, val code: Int, val cloud: Double,
    val visibility: Double, val wind: Double, val windDir: Double, val gust: Double,
    val uv: Double, val isDay: Boolean,
)

data class Day(
    val time: Long, val code: Int, val max: Double, val min: Double, val feelsMax: Double,
    val feelsMin: Double, val sunrise: Long, val sunset: Long, val uv: Double, val precip: Double,
    val snow: Double, val pop: Double, val wind: Double, val gust: Double, val windDir: Double,
)

data class Forecast(
    val place: Place,
    val fetchedAt: Long,
    /** فرق توقيت المدينة عن غرينتش بالثواني */
    val offset: Int,
    val current: Current,
    val hours: List<Hour>,
    val days: List<Day>,
) {
    /** الساعات من الساعة الحالية وبعدها */
    fun hoursFrom(nowSec: Long, count: Int): List<Hour> = hours.filter { it.time + 3600 > nowSec }.take(count)

    /** الأيام من اليوم وبعده (مهم إذا كانت البيانات محفوظة من أمس) */
    fun daysFrom(nowSec: Long): List<Day> = days.filter { it.time + 86400 > nowSec }

    fun ageMinutes(nowMs: Long): Long = (nowMs - fetchedAt).coerceAtLeast(0) / 60_000
}

data class NowBrief(val temp: Double, val code: Int, val isDay: Boolean)

enum class Sky { CLEAR, PARTLY, CLOUDY, FOG, RAIN, SNOW, THUNDER }

/** أكواد منظمة الأرصاد العالمية (WMO) اللي يرجعها المصدر */
object Wmo {
    fun sky(code: Int): Sky = when (code) {
        0, 1 -> Sky.CLEAR
        2 -> Sky.PARTLY
        3 -> Sky.CLOUDY
        45, 48 -> Sky.FOG
        in 51..67, in 80..82 -> Sky.RAIN
        in 71..77, 85, 86 -> Sky.SNOW
        95, 96, 99 -> Sky.THUNDER
        else -> Sky.CLOUDY
    }

    fun text(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "مشمس وصافي" else "سماء صافية"
        1 -> "صافي غالبًا"
        2 -> "غائم جزئيًا"
        3 -> "غائم"
        45 -> "ضباب"
        48 -> "ضباب متجمّد"
        51 -> "رذاذ خفيف"
        53 -> "رذاذ"
        55 -> "رذاذ كثيف"
        56, 57 -> "رذاذ متجمّد"
        61 -> "مطر خفيف"
        63 -> "مطر"
        65 -> "مطر غزير"
        66, 67 -> "مطر متجمّد"
        71 -> "ثلج خفيف"
        73 -> "ثلوج"
        75 -> "ثلوج كثيفة"
        77 -> "حبيبات ثلج"
        80 -> "زخات مطر خفيفة"
        81 -> "زخات مطر"
        82 -> "زخات مطر عنيفة"
        85 -> "زخات ثلج"
        86 -> "زخات ثلج كثيفة"
        95 -> "عاصفة رعدية"
        96, 99 -> "عاصفة رعدية مع برد"
        else -> "غير معروف"
    }
}
