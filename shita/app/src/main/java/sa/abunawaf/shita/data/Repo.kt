package sa.abunawaf.shita.data

import org.json.JSONException

class Repo(private val store: Store) {
    /** يجيب بيانات جديدة، وما يحفظها إلا إذا كانت سليمة */
    suspend fun fetch(p: Place): Forecast {
        val raw = Net.get(OpenMeteo.forecastUrl(p))
        val now = System.currentTimeMillis()
        val f = try { WeatherParser.forecast(raw, p, now) } catch (e: JSONException) { throw WxError.Server() }
        runCatching { store.save(p, raw, now) }
        return f
    }

    suspend fun briefs(l: List<Place>): Map<String, NowBrief> {
        if (l.isEmpty()) return emptyMap()
        val r = try { WeatherParser.briefs(Net.get(OpenMeteo.briefUrl(l))) } catch (e: JSONException) { throw WxError.Server() }
        return l.zip(r).mapNotNull { (p, b) -> b?.let { p.id to it } }.toMap()
    }

    suspend fun searchOnline(q: String): List<Place> =
        try { WeatherParser.places(Net.get(OpenMeteo.searchUrl(q))) } catch (e: JSONException) { throw WxError.Server() }
}
