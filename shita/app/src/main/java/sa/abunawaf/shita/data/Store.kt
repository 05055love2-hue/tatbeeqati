package sa.abunawaf.shita.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class TempUnit(val label: String) { C("مئوية °م"), F("فهرنهايت °ف") }
enum class WindUnit(val label: String, val short: String, val k: Double) {
    KMH("كم/ساعة", "كم/س", 1.0), MS("متر/ثانية", "م/ث", 1 / 3.6), MPH("ميل/ساعة", "ميل/س", 0.621371)
}
enum class ThemeMode(val label: String) { SYSTEM("حسب الجوال"), LIGHT("نهاري"), DARK("ليلي") }

data class Settings(
    val temp: TempUnit = TempUnit.C,
    val wind: WindUnit = WindUnit.KMH,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val refreshMin: Int = 60,
    val effects: Boolean = true,
    val autoUpdate: Boolean = true,
)

data class AlertCfg(
    val rainOn: Boolean = false, val rainPop: Int = 60,
    val coldOn: Boolean = false, val coldTemp: Int = 5,
    val windOn: Boolean = false, val windKmh: Int = 45,
) {
    val any get() = rainOn || coldOn || windOn
}

/** كل اللي ينحفظ في الجوال: الإعدادات والمدن وآخر بيانات صحيحة لكل مدينة */
class Store(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("shita", Context.MODE_PRIVATE)
    private val dir = File(ctx.filesDir, "wx")

    private inline fun <reified E : Enum<E>> en(k: String, d: E): E = enumValues<E>().firstOrNull { it.name == sp.getString(k, null) } ?: d

    var settings: Settings
        get() = Settings(en("tu", TempUnit.C), en("wu", WindUnit.KMH), en("th", ThemeMode.SYSTEM), sp.getInt("rf", 60), sp.getBoolean("fx", true), sp.getBoolean("au", true))
        set(s) = sp.edit {
            putString("tu", s.temp.name); putString("wu", s.wind.name); putString("th", s.theme.name)
            putInt("rf", s.refreshMin); putBoolean("fx", s.effects); putBoolean("au", s.autoUpdate)
        }

    var alerts: AlertCfg
        get() = AlertCfg(sp.getBoolean("aR", false), sp.getInt("aRv", 60), sp.getBoolean("aC", false), sp.getInt("aCv", 5), sp.getBoolean("aW", false), sp.getInt("aWv", 45))
        set(a) = sp.edit {
            putBoolean("aR", a.rainOn); putInt("aRv", a.rainPop); putBoolean("aC", a.coldOn)
            putInt("aCv", a.coldTemp); putBoolean("aW", a.windOn); putInt("aWv", a.windKmh)
        }

    /** التنبيهات اللي انرسلت، عشان ما نكررها */
    var sent: Set<String>
        get() = sp.getStringSet("sent", emptySet())!!.toSet()
        set(v) = sp.edit { putStringSet("sent", v) }

    var place: Place?
        get() = sp.getString("place", null)?.let { runCatching { read(JSONObject(it)) }.getOrNull() }
        set(p) = sp.edit { putString("place", p?.let { write(it).toString() }) }

    var favorites: List<Place>
        get() = runCatching {
            val a = JSONArray(sp.getString("favs", "[]"))
            (0 until a.length()).map { read(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())
        set(l) = sp.edit { putString("favs", JSONArray(l.map(::write)).toString()) }

    private fun write(p: Place) = JSONObject().put("n", p.name).put("r", p.region).put("la", p.lat).put("lo", p.lon).put("c", p.isCurrent)
    private fun read(o: JSONObject) = Place(o.getString("n"), o.optString("r"), o.getDouble("la"), o.getDouble("lo"), o.optBoolean("c"))

    private fun file(p: Place) = File(dir, p.id.replace(',', '_') + ".json")

    fun save(p: Place, raw: String, at: Long) {
        dir.mkdirs()
        val f = file(p)
        val tmp = File(f.path + ".tmp")
        tmp.writeText("$at\n$raw")
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        // نحتفظ بآخر 25 مدينة بس
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(25)?.forEach { it.delete() }
    }

    fun load(p: Place): Forecast? = runCatching {
        val s = file(p).takeIf { it.exists() }?.readText() ?: return null
        val i = s.indexOf('\n')
        WeatherParser.forecast(s.substring(i + 1), p, s.substring(0, i).toLong())
    }.getOrNull()

    fun cacheBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0
    fun clearCache() { dir.listFiles()?.forEach { it.delete() } }
}
