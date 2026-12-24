package sa.abunawaf.shita.alerts

import sa.abunawaf.shita.data.AlertCfg
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.Hour

enum class AlertKind(val channel: String, val title: String) {
    RAIN("rain", "تنبيهات المطر"), COLD("cold", "تنبيهات البرودة"), WIND("wind", "تنبيهات الرياح")
}

data class WxAlert(val kind: AlertKind, val key: String, val title: String, val body: String)

/** يقرر وش يستاهل تنبيه. ما يعتمد إلا على توقعات حديثة وقيم موجودة فعلًا. */
object AlertEngine {
    const val AHEAD_HOURS = 12
    /** بيانات أقدم من كذا ما نبني عليها تنبيه */
    const val MAX_AGE_MIN = 90L
    /** أقل كمية مطر نعتبرها مطر فعلي */
    const val MIN_RAIN_MM = 0.2

    fun evaluate(f: Forecast, c: AlertCfg, fmt: Fmt, nowMs: Long): List<WxAlert> {
        if (f.ageMinutes(nowMs) > MAX_AGE_MIN) return emptyList()
        val now = nowMs / 1000
        val h = f.hoursFrom(now, AHEAD_HOURS)
        fun at(x: Hour) = if (x.time <= now) "الحين" else "الساعة ${fmt.hour(x.time)}"
        fun key(k: AlertKind, x: Hour) = "${k.name}|${f.place.id}|${fmt.dayKey(x.time)}"
        val out = ArrayList<WxAlert>()
        if (c.rainOn) {
            // لازم الاثنين مع بعض: احتمال عالي وكمية فعلية
            val r = h.filter { it.pop >= c.rainPop && it.precip >= MIN_RAIN_MM }
            r.firstOrNull()?.let { x ->
                val sum = r.sumOf { it.precip }
                out += WxAlert(AlertKind.RAIN, key(AlertKind.RAIN, x), "مطر متوقع في ${f.place.name}",
                    "يبدأ ${at(x)} باحتمال ${fmt.pct(x.pop)}، والكمية المتوقعة ${fmt.mm(sum)}")
            }
        }
        if (c.coldOn) h.filter { it.temp <= c.coldTemp }.minByOrNull { it.temp }?.let { x ->
            out += WxAlert(AlertKind.COLD, key(AlertKind.COLD, x), "برودة متوقعة في ${f.place.name}",
                "تنزل الحرارة إلى ${fmt.temp(x.temp)} ${at(x)}، والمحسوسة ${fmt.temp(x.feels)}")
        }
        if (c.windOn) h.filter { it.gust >= c.windKmh }.maxByOrNull { it.gust }?.let { x ->
            out += WxAlert(AlertKind.WIND, key(AlertKind.WIND, x), "رياح قوية متوقعة في ${f.place.name}",
                "هبات توصل ${fmt.wind(x.gust)} ${at(x)}، واتجاهها ${Fmt.dir(x.windDir)}")
        }
        return out
    }
}
