package sa.abunawaf.shita

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import sa.abunawaf.shita.alerts.AlertEngine
import sa.abunawaf.shita.alerts.AlertKind
import sa.abunawaf.shita.data.AlertCfg
import sa.abunawaf.shita.data.Box
import sa.abunawaf.shita.data.CityDb
import sa.abunawaf.shita.data.Fmt
import sa.abunawaf.shita.data.Forecast
import sa.abunawaf.shita.data.Grid
import sa.abunawaf.shita.data.Layer
import sa.abunawaf.shita.data.OpenMeteo
import sa.abunawaf.shita.data.Place
import sa.abunawaf.shita.data.Ramp
import sa.abunawaf.shita.data.Settings
import sa.abunawaf.shita.data.TempUnit
import sa.abunawaf.shita.data.WeatherParser
import sa.abunawaf.shita.data.WindUnit
import java.io.File

/** الأرقام هنا للاختبار بس، وما تدخل التطبيق */
class CoreTest {
    private val riyadh = Place("الرياض", "", 24.69, 46.72)
    private val t0 = 1_798_059_600L // على رأس الساعة
    private val now = (t0 + 600) * 1000

    private fun json(pop: Int = 0, mm: Double = 0.0, temp: Double = 15.0, gust: Double = 20.0, code: Int = 0): String {
        val n = 48
        fun arr(v: Any?) = List(n) { v }.joinToString(",", "[", "]")
        val h = "\"time\":" + (0 until n).map { t0 + it * 3600 }.joinToString(",", "[", "]") + ",\"temperature_2m\":${arr(temp)},\"precipitation_probability\":${arr(pop)},\"precipitation\":${arr(mm)},\"wind_gusts_10m\":${arr(gust)},\"weather_code\":${arr(code)},\"uv_index\":${arr(null)},\"wind_direction_10m\":${arr(0)}"
        return """{"utc_offset_seconds":10800,"current":{"time":$t0,"temperature_2m":$temp,"weather_code":$code,"is_day":1,"wind_speed_10m":10},"hourly":{$h},
            "daily":{"time":[${t0 - 3600 * 5},${t0 + 3600 * 19}],"weather_code":[$code,null],"temperature_2m_max":[20,21],"temperature_2m_min":[8,9]}}"""
    }
    private fun f(raw: String, at: Long = now): Forecast = WeatherParser.forecast(raw, riyadh, at)
    private val fmt = Fmt(Settings(), 10800)

    @Test fun parsesAndKeepsMissingAsMissing() {
        val x = f(json())
        assertEquals(15.0, x.current.temp, 0.0)
        assertEquals(48, x.hours.size)
        assertEquals(2, x.days.size)
        assertTrue(x.hours[0].uv.isNaN())
        assertTrue(x.current.pressure.isNaN())
        assertEquals("—", fmt.hpa(x.current.pressure))
        assertEquals("—", fmt.temp(Double.NaN))
    }

    @Test fun rejectsBadAnswers() {
        for (bad in listOf("{}", "<html>", """{"error":true,"reason":"x"}""", json().replace("\"temperature_2m\":15.0,\"weather_code\"", "\"temperature_2m\":null,\"weather_code\"")))
            try { f(bad); fail(bad.take(30)) } catch (_: org.json.JSONException) {}
    }

    @Test fun hoursStartAtTheCurrentHour() {
        val x = f(json())
        assertEquals(t0, x.hoursFrom(t0 + 3599, 24)[0].time)
        assertEquals(t0 + 3600, x.hoursFrom(t0 + 3600, 24)[0].time)
        assertTrue(x.hoursFrom(t0 + 86400L * 9, 24).isEmpty())
    }

    @Test fun rainAlertNeedsBothChanceAndAmount() {
        val c = AlertCfg(rainOn = true, rainPop = 60)
        assertEquals(1, AlertEngine.evaluate(f(json(pop = 70, mm = 1.0)), c, fmt, now).size)
        assertTrue(AlertEngine.evaluate(f(json(pop = 70, mm = 0.0)), c, fmt, now).isEmpty())
        assertTrue(AlertEngine.evaluate(f(json(pop = 50, mm = 3.0)), c, fmt, now).isEmpty())
    }

    @Test fun coldAndWindAlerts() {
        val c = AlertCfg(coldOn = true, coldTemp = 5, windOn = true, windKmh = 45)
        assertEquals(listOf(AlertKind.COLD, AlertKind.WIND), AlertEngine.evaluate(f(json(temp = 5.0, gust = 45.0)), c, fmt, now).map { it.kind })
        assertTrue(AlertEngine.evaluate(f(json(temp = 5.1, gust = 44.9)), c, fmt, now).isEmpty())
    }

    @Test fun noAlertsWhenOffOrFromOldData() {
        val wild = json(pop = 100, mm = 9.0, temp = -9.0, gust = 120.0)
        assertTrue(AlertEngine.evaluate(f(wild), AlertCfg(), fmt, now).isEmpty())
        val all = AlertCfg(rainOn = true, coldOn = true, windOn = true)
        assertEquals(3, AlertEngine.evaluate(f(wild), all, fmt, now).size)
        assertTrue(AlertEngine.evaluate(f(wild, now - 91 * 60_000), all, fmt, now).isEmpty())
    }

    @Test fun units() {
        assertTrue(Fmt(Settings(temp = TempUnit.F), 0).temp(0.0).contains("32"))
        assertEquals("10 م/ث", Fmt(Settings(wind = WindUnit.MS), 0).wind(36.0))
        assertTrue(fmt.temp(-0.3).contains("0°") && !fmt.temp(-0.3).contains("-"))
        assertEquals("شمالية", Fmt.dir(350.0)); assertEquals("شرقية", Fmt.dir(90.0)); assertEquals("جنوبية غربية", Fmt.dir(225.0))
        assertEquals("قبل دقيقتين", Fmt.ago(2)); assertEquals("قبل 3 ساعات", Fmt.ago(185))
    }

    @Test fun timesFollowTheCityNotThePhone() {
        assertEquals("12 ص", Fmt(Settings(), 0).hour(0)); assertEquals("3 ص", fmt.hour(0)); assertEquals("12 م", Fmt(Settings(), 0).hour(43200))
        assertEquals("اليوم", fmt.day(t0, t0)); assertEquals("بكرة", fmt.day(t0 + 86400, t0))
    }

    private val cities by lazy { File("src/main/assets/cities.tsv").readLines().mapNotNull(CityDb::parse) }

    @Test fun cityDataIsSane() {
        assertTrue(cities.size > 30_000)
        assertTrue(cities.all { it.lat in -90.0..90.0 && it.lon in -180.0..180.0 && it.cc.length == 2 })
    }

    @Test fun arabicSearchForgivesSpelling() {
        fun top(q: String) = CityDb.find(cities, q, 10).first().let { it.ar + it.cc }
        assertEquals("الرياضSA", top("الرياض")); assertEquals("الرياضSA", top("رياض")); assertEquals("المدينة المنورةSA", top("المدينه المنوره"))
        assertEquals("أبهاSA", top("ابها")); assertEquals("جدةSA", top("جده")); assertEquals("لندنGB", top("london")); assertEquals("القاهرةEG", top("القاهره"))
        assertTrue(CityDb.find(cities, "ا", 10).isEmpty()); assertTrue(CityDb.find(cities, "زقزقزقز", 10).isEmpty())
    }

    @Test fun nearestCity() {
        assertEquals("المدينة المنورة", CityDb.near(cities, 24.47, 39.61, 60.0)!!.ar)
        assertNull(CityDb.near(cities, 0.0, -30.0, 60.0))
    }

    @Test fun mapLabelsDoNotCrowd() {
        val b = Box(20.0, 34.0, 32.0, 46.0)
        val l = CityDb.spread(cities, b, 26)
        assertTrue(l.any { it.ar == "جدة" }); assertTrue(l.size in 8..26)
        for (i in l.indices) for (k in 0 until i) assertTrue(kotlin.math.abs(l[i].lon - l[k].lon) >= 12 * .2 || kotlin.math.abs(l[i].lat - l[k].lat) >= 12 * .05)
    }

    private fun grid(): Grid {
        val b = Box(20.0, 40.0, 30.0, 50.0)
        val (la, lo) = Grid.points(b, 2, 2)
        assertEquals(30.0, la[0], 1e-6); assertEquals(40.0, lo[0], 1e-6); assertEquals(20.0, la[3], 1e-6); assertEquals(50.0, lo[3], 1e-6)
        fun one(t: Int, d: Int, r: String) = """{"hourly":{"time":[$t0],"temperature_2m":[$t],"precipitation":[$r],"cloud_cover":[50],"wind_speed_10m":[10],"wind_direction_10m":[$d]}}"""
        return Grid.parse("[${one(10, 350, "0")},${one(20, 10, "2")},${one(30, 350, "null")},${one(40, 10, "2")}]", b, 0, 2, 2)
    }

    @Test fun gridInterpolatesRealValuesOnly() {
        val g = grid()
        assertEquals(10f, g.at(Layer.TEMP, 0, 0.0, 0.0), 1e-4f); assertEquals(40f, g.at(Layer.TEMP, 0, 1.0, 1.0), 1e-4f); assertEquals(25f, g.at(Layer.TEMP, 0, 0.5, 0.5), 1e-4f)
        // ما نخترع مطر مكان قيمة ناقصة
        assertTrue(g.at(Layer.RAIN, 0, 0.0, 1.0).isNaN())
        // متوسط 350 و 10 لازم يكون شمال، مو جنوب
        val d = g.windAt(0, 0.5, 0.5).second
        assertTrue("$d", d < 1f || d > 359f)
        assertNull(g.uv(50.0, 45.0))
        val (u, w) = g.uv(20.0, 50.0)!!; assertEquals(1.0, u, 1e-9); assertEquals(1.0, w, 1e-9)
    }

    @Test fun colors() {
        for (l in Layer.entries) {
            val s = Ramp.stops(l)
            assertEquals(s.map { it.first }.sorted(), s.map { it.first })
            assertEquals(s[0].second.toInt(), Ramp.color(l, -999f)); assertEquals(s.last().second.toInt(), Ramp.color(l, 999f))
            assertEquals(0, Ramp.color(l, Float.NaN))
        }
        assertEquals("ما فيه مطر = شفاف", 0, Ramp.color(Layer.RAIN, 0f) ushr 24)
    }

    @Test fun locationIsRounded() {
        val u = OpenMeteo.forecastUrl(Place("", "", 24.468617, 39.614189))
        assertTrue(u, u.contains("latitude=24.47&longitude=39.61&")); assertFalse(u.contains("24.4686"))
    }
}
