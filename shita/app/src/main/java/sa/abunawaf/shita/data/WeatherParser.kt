package sa.abunawaf.shita.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** يحوّل رد Open-Meteo إلى بيانات التطبيق. ما فيه أي اعتماد على أندرويد، عشان ينفحص بالاختبارات. */
object WeatherParser {
    private fun JSONObject.num(k: String): Double = if (isNull(k)) Double.NaN else optDouble(k, Double.NaN)

    private class Cols(private val o: JSONObject) {
        val time: JSONArray = o.getJSONArray("time")
        fun d(k: String, i: Int): Double {
            val a = o.optJSONArray(k) ?: return Double.NaN
            return if (i >= a.length() || a.isNull(i)) Double.NaN else a.optDouble(i, Double.NaN)
        }
        fun l(k: String, i: Int): Long = d(k, i).let { if (it.isNaN()) 0L else it.toLong() }
        fun code(i: Int): Int = d("weather_code", i).let { if (it.isNaN()) -1 else it.toInt() }
    }

    fun forecast(raw: String, place: Place, fetchedAt: Long): Forecast {
        val o = JSONObject(raw)
        if (o.optBoolean("error")) throw JSONException(o.optString("reason", "error"))
        val c = o.getJSONObject("current")
        val cur = Current(
            time = c.getLong("time"), temp = c.num("temperature_2m"), feels = c.num("apparent_temperature"),
            humidity = c.num("relative_humidity_2m"), precip = c.num("precipitation"),
            code = c.num("weather_code").let { if (it.isNaN()) -1 else it.toInt() },
            cloud = c.num("cloud_cover"), pressure = c.num("pressure_msl"), wind = c.num("wind_speed_10m"),
            windDir = c.num("wind_direction_10m"), gust = c.num("wind_gusts_10m"), isDay = c.num("is_day") != 0.0,
        )
        // رد بدون حرارة حالية ما ينفع نعرضه ولا نحفظه
        if (cur.temp.isNaN()) throw JSONException("no temperature")
        val h = Cols(o.getJSONObject("hourly"))
        val hours = (0 until h.time.length()).map { i ->
            Hour(
                h.time.getLong(i), h.d("temperature_2m", i), h.d("apparent_temperature", i),
                h.d("relative_humidity_2m", i), h.d("dew_point_2m", i), h.d("precipitation_probability", i),
                h.d("precipitation", i), h.d("snowfall", i), h.code(i), h.d("cloud_cover", i),
                h.d("visibility", i), h.d("wind_speed_10m", i), h.d("wind_direction_10m", i),
                h.d("wind_gusts_10m", i), h.d("uv_index", i), h.d("is_day", i) != 0.0,
            )
        }.filter { !it.temp.isNaN() }
        val y = Cols(o.getJSONObject("daily"))
        val days = (0 until y.time.length()).map { i ->
            Day(
                y.time.getLong(i), y.code(i), y.d("temperature_2m_max", i), y.d("temperature_2m_min", i),
                y.d("apparent_temperature_max", i), y.d("apparent_temperature_min", i),
                y.l("sunrise", i), y.l("sunset", i), y.d("uv_index_max", i), y.d("precipitation_sum", i),
                y.d("snowfall_sum", i), y.d("precipitation_probability_max", i), y.d("wind_speed_10m_max", i),
                y.d("wind_gusts_10m_max", i), y.d("wind_direction_10m_dominant", i),
            )
        }.filter { !it.max.isNaN() && !it.min.isNaN() }
        if (hours.isEmpty() || days.isEmpty()) throw JSONException("empty forecast")
        return Forecast(place, fetchedAt, o.optInt("utc_offset_seconds", 0), cur, hours, days)
    }

    /** رد عدة مدن: قائمة، أو كائن واحد إذا كانت المدينة وحدة */
    fun many(raw: String): List<JSONObject> {
        val t = raw.trimStart()
        if (!t.startsWith("[")) return listOf(JSONObject(t))
        val a = JSONArray(t)
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    fun briefs(raw: String): List<NowBrief?> = many(raw).map { o ->
        val c = o.optJSONObject("current") ?: return@map null
        val t = c.num("temperature_2m")
        if (t.isNaN()) null else NowBrief(t, c.optInt("weather_code", -1), c.num("is_day") != 0.0)
    }

    fun places(raw: String): List<Place> {
        val a = JSONObject(raw).optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val region = listOf(o.optString("admin1"), o.optString("country")).filter { it.isNotBlank() }.distinct()
            Place(o.getString("name"), region.joinToString("، "), o.getDouble("latitude"), o.getDouble("longitude"))
        }
    }
}
