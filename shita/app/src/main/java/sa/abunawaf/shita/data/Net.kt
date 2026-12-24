package sa.abunawaf.shita.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import sa.abunawaf.shita.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** أخطاء مفهومة نقدر نشرحها للمستخدم */
sealed class WxError(message: String) : Exception(message) {
    class Offline : WxError("ما فيه اتصال بالإنترنت")
    class Busy : WxError("خدمة الطقس مشغولة الحين، جرّب بعد دقيقة")
    class Server : WxError("خدمة الطقس ما ردّت بشكل صحيح")
}

object Net {
    /** يجيب نص من الرابط، ويعيد المحاولة مرة وحدة إذا انقطع الاتصال */
    suspend fun get(url: String, limit: Int = 8_000_000): String = withContext(Dispatchers.IO) {
        try {
            once(url, limit)
        } catch (e: IOException) {
            delay(900)
            try {
                once(url, limit)
            } catch (e2: IOException) {
                throw WxError.Offline()
            }
        }
    }

    private fun once(url: String, limit: Int): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 12_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", "Shita/${BuildConfig.VERSION_NAME} (Android; Abu Nawaf)")
            val code = c.responseCode
            if (code == 429) throw WxError.Busy()
            if (code !in 200..299) throw WxError.Server()
            c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16_384)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > limit) throw WxError.Server()
                }
                return out.toString("UTF-8")
            }
        } finally {
            c.disconnect()
        }
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun co(v: Double): String = String.format(Locale.US, "%.2f", v)
}

/** Open-Meteo: بدون مفتاح، ومجاني للاستخدام غير التجاري */
object OpenMeteo {
    private const val API = "https://api.open-meteo.com/v1/forecast"
    private const val GEO = "https://geocoding-api.open-meteo.com/v1/search"
    const val DAYS = 10

    fun forecastUrl(p: Place) = "$API?latitude=${Net.co(p.lat)}&longitude=${Net.co(p.lon)}" +
        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
        "&hourly=temperature_2m,relative_humidity_2m,dew_point_2m,apparent_temperature,precipitation_probability,precipitation,snowfall,weather_code,cloud_cover,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,is_day" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,apparent_temperature_min,sunrise,sunset,uv_index_max,precipitation_sum,snowfall_sum,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant" +
        "&timezone=auto&timeformat=unixtime&forecast_days=$DAYS"

    fun briefUrl(l: List<Place>) = "$API?latitude=${l.joinToString(",") { Net.co(it.lat) }}" +
        "&longitude=${l.joinToString(",") { Net.co(it.lon) }}&current=temperature_2m,weather_code,is_day&timeformat=unixtime"

    fun searchUrl(q: String) = "$GEO?name=${Net.enc(q)}&count=20&language=ar&format=json"

    fun gridUrl(lats: List<Double>, lons: List<Double>, hours: Int) =
        "$API?latitude=${lats.joinToString(",") { Net.co(it) }}&longitude=${lons.joinToString(",") { Net.co(it) }}" +
            "&hourly=temperature_2m,precipitation,cloud_cover,wind_speed_10m,wind_direction_10m" +
            "&timeformat=unixtime&timezone=GMT&forecast_hours=$hours"
}
