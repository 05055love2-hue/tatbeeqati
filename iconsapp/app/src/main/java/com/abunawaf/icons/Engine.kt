package com.abunawaf.icons

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.Collator
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

const val S = 192

class IconsApp : Application() {
    override fun onCreate() { super.onCreate(); Engine.start(this) }
}

class App(val id: String, val label: String, val comp: ComponentName, val user: UserHandle, val info: LauncherActivityInfo) {
    val pkg: String get() = comp.packageName
}

object Shape {
    fun path(s: Int): Path = Path().apply {
        val c = s / 2f; val r = c - s * .01f
        for (i in 0..120) {
            val t = 2 * Math.PI * i / 120
            val x = c + r * abs(cos(t)).pow(2 / 5.0).toFloat() * sign(cos(t)).toFloat()
            val y = c + r * abs(sin(t)).pow(2 / 5.0).toFloat() * sign(sin(t)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    fun clip(b: Bitmap) {
        val m = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        Canvas(m).drawPath(path(b.width), Paint(Paint.ANTI_ALIAS_FLAG))
        Canvas(b).drawBitmap(m, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
    }
}

/** قلب التطبيق: يقرا التطبيقات، يطابقها مع ملف الأيقونات، ويرسم النتيجة */
object Engine {
    val main = Handler(Looper.getMainLooper())
    val work = Executors.newSingleThreadExecutor()
    lateinit var ctx: Context
    lateinit var prefs: SharedPreferences
    private lateinit var la: LauncherApps
    private lateinit var um: UserManager

    @Volatile var pack: Pack? = null
    var metas: List<Packs.Meta> = emptyList()
    var apps: List<App> = emptyList()
    val icons = HashMap<String, Bitmap>()
    var found: Set<String> = emptySet()
    var busy = false
    val listeners = LinkedHashSet<() -> Unit>()
    @Volatile private var gen = 0

    fun start(c: Context) {
        ctx = c.applicationContext
        prefs = c.getSharedPreferences("icons", 0)
        la = ctx.getSystemService(LauncherApps::class.java)
        um = ctx.getSystemService(UserManager::class.java)
        la.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(p: String, u: UserHandle) = rebuild()
            override fun onPackageAdded(p: String, u: UserHandle) = rebuild()
            override fun onPackageChanged(p: String, u: UserHandle) = rebuild()
            override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) = rebuild()
            override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) = rebuild()
        }, main)
        rebuild()
    }

    val active: String get() = prefs.getString("active", "")!!

    fun tell() { listeners.toList().forEach { it() } }

    fun setActive(id: String) { prefs.edit().putString("active", id).apply(); rebuild() }

    private fun overrides() = JSONObject(prefs.getString("own", "{}")!!)
    fun ownOf(id: String): String? = overrides().optString(id).ifEmpty { null }
    fun setOverride(id: String, v: String?) {
        val o = overrides(); if (v == null) o.remove(id) else o.put(id, v)
        prefs.edit().putString("own", o.toString()).apply(); rebuild()
    }

    fun ids(key: String): List<String> = JSONArray(prefs.getString(key, "[]")).let { a -> (0 until a.length()).map { a.getString(it) } }
    fun saveIds(key: String, l: List<String>) { prefs.edit().putString(key, JSONArray(l).toString()).apply() }

    private fun md5(s: String) = MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

    fun rebuild() {
        val g = ++gen
        busy = true
        work.execute { if (g == gen) runCatching { build(g) }.onFailure { android.util.Log.e("icons", "build", it); main.post { busy = false; tell() } } }
    }

    private fun build(g: Int) {
        if (prefs.getInt("ready", 0) < 1) runCatching {
            val id = Packs.ready(ctx)
            prefs.edit().putInt("ready", 1).apply()
            // مجموعة قديمة انحفظت مخلوطة: نبدأ من الجاهزة
            if (active.isEmpty() || active.startsWith("f:") && Packs.old(ctx, active)) prefs.edit().putString("active", id).commit()
        }.onFailure { android.util.Log.e("icons", "ready", it) }
        val metas = Packs.list(ctx)
        val want = active
        val p = if (want.isEmpty()) null else pack?.takeIf { it.id == want && !it.installed } ?: Packs.open(ctx, want)
        val l = ArrayList<App>()
        for (u in la.profiles) runCatching {
            val n = um.getSerialNumberForUser(u)
            for (i in la.getActivityList(null, u))
                l += App("${i.componentName.flattenToString()}#$n", i.label.toString(), i.componentName, u, i)
        }
        val col = Collator.getInstance(Locale("ar"))
        l.sortWith { a, b -> col.compare(a.label, b.label) }
        val m = if (p == null) emptyMap() else match(p, l)
        val own = overrides()
        val hit = l.filter { m.containsKey(it.id) || own.optString(it.id).let { v -> v.isNotEmpty() && v != "O" } }.map { it.id }.toSet()
        main.post { if (g == gen) { this.metas = metas; pack = p; apps = l; found = hit; tell() } }

        val dir = File(ctx.filesDir, "out").apply { mkdirs() }
        val used = HashSet<String>()
        var n = 0
        for (a in l) {
            if (g != gen) return
            val o = own.optString(a.id)
            val time = runCatching { File(a.info.applicationInfo.sourceDir).lastModified() }.getOrDefault(0)
            val key = md5("8|${a.id}|$o|${if (o.isEmpty()) want + "|" + (m[a.id] ?: "") else ""}|$time") + ".png"
            used += key
            val f = File(dir, key)
            val b = (if (f.exists()) BitmapFactory.decodeFile(f.path) else null) ?: render(a, p, m[a.id], o).also { r ->
                runCatching { f.outputStream().use { r.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            }
            val last = ++n
            main.post { if (g == gen) { icons[a.id] = b; if (last % 16 == 0) tell() } }
        }
        dir.listFiles()?.forEach { if (it.name !in used) it.delete() }
        main.post { if (g == gen) { busy = false; tell() } }
    }

    /** أي أيقونة لأي تطبيق: القائمة أول، بعدين اسم الحزمة، بعدين الاسم */
    fun match(p: Pack, l: List<App>): Map<String, String> {
        val r = HashMap<String, String>()
        val fl = p.filter
        for (a in l) (fl.items["${a.pkg}/${a.comp.className}"] ?: fl.byPkg[a.pkg])?.let { r[a.id] = it }
        // تطبيقات هونر غالباً مو مكتوبة في الحزم: ناخذ أيقونة نفس التطبيق من هواوي أو قوقل أو سامسونج
        for (a in l) if (a.id !in r) Names.twins(a.pkg, a.comp.className).firstNotNullOfOrNull { fl.byPkg[it] }?.let { r[a.id] = it }
        if (p.names.size > 12000) return r
        val low = HashMap<String, String>()
        fun flat(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), "_")
        for (n in p.names) low.putIfAbsent(flat(n), n)
        for (a in l) if (a.id !in r) {
            val k = flat(a.pkg)
            (low[k + "_" + flat(a.comp.className)] ?: low[k] ?: low["ic_$k"])?.let { r[a.id] = it }
        }
        // المطابقة بالاسم: كل صورة لتطبيق واحد، والأقرب أول
        class C(val s: Int, val a: String, val n: String)
        val taken = r.values.toHashSet()
        val left = l.filter { it.id !in r }.map { it to Names.of(it.pkg, it.label, it.comp.className) }
        val c = ArrayList<C>()
        for (n in p.names) {
            if (n in taken || n in fl.backs || n == fl.mask || n == fl.upon) continue
            val inf = (p as? ImgPack)?.info?.get(n)
            val w = Names.words(n)
            // النسخة العادية قبل الغامقة والملوّنة، والأساسية قبل المكررة
            val less = if (inf == null) 0 else (if (inf.dark) 12 else 0) + (if (inf.best) 0 else 5)
            for ((a, names) in left) {
                val i = if (inf == null) -1 else names.indexOfFirst { it in inf.names }
                val s = (if (i >= 0) 100 - minOf(i, 9) else Names.score(w, names)) - less
                if (s > 0) c += C(s, a.id, n)
            }
        }
        c.sortByDescending { it.s }
        for (x in c) if (x.a !in r && (taken.add(x.n) || x.s >= 83)) r[x.a] = x.n
        return r
    }

    private fun render(a: App, p: Pack?, name: String?, own: String): Bitmap {
        if (own == "O") return original(a)
        if (own.startsWith("C:")) Pics.decode(File(ctx.filesDir, "custom/" + own.drop(2)), S)?.let { return it }
        if (own.startsWith("P:")) {
            val (id, n) = own.drop(2).split("|", limit = 2)
            (if (p?.id == id) p else Packs.open(ctx, id))?.load(n, S)?.let { return it }
        }
        if (p != null && name != null) p.load(name, S)?.let { return it }
        if (p != null && p.filter.backs.isNotEmpty()) dress(a, p)?.let { return it }
        return original(a)
    }

    /** تطبيق ما له أيقونة في الحزمة: نلبّسه خلفية الحزمة نفسها */
    private fun dress(a: App, p: Pack): Bitmap? {
        val f = p.filter
        val back = p.load(f.backs[Math.floorMod(a.pkg.hashCode(), f.backs.size)], S) ?: return null
        val out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val pt = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        cv.save(); cv.scale(f.scale, f.scale, S / 2f, S / 2f); cv.drawBitmap(original(a), 0f, 0f, pt); cv.restore()
        f.mask?.let { p.load(it, S) }?.let { cv.drawBitmap(it, 0f, 0f, Paint(pt).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }) }
        cv.drawBitmap(back, 0f, 0f, Paint(pt).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OVER) })
        f.upon?.let { p.load(it, S) }?.let { cv.drawBitmap(it, 0f, 0f, pt) }
        return out
    }

    /** نحفظ الأصلية أول مرة، لأن بعد تركيب السمة النظام يعطينا الأيقونة الجديدة بدلها */
    fun original(a: App): Bitmap {
        val f = File(File(ctx.filesDir, "orig").apply { mkdirs() }, md5(a.id) + ".png")
        if (f.exists()) BitmapFactory.decodeFile(f.path)?.copy(Bitmap.Config.ARGB_8888, true)?.let { if (Pics.boxed(it)) Shape.clip(it); return it }
        return draw(a).also { b -> runCatching { f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    }

    private fun draw(a: App): Bitmap {
        val b = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val d: Drawable = runCatching { a.info.getIcon(640) }.getOrNull() ?: ctx.packageManager.defaultActivityIcon
        val cv = Canvas(b)
        if (d is AdaptiveIconDrawable) {
            val e = S / 4
            listOf(d.background, d.foreground).forEach { it?.setBounds(-e, -e, S + e, S + e); it?.draw(cv) }
            Shape.clip(b)
        } else { d.setBounds(0, 0, S, S); d.draw(cv); if (Pics.boxed(b)) Shape.clip(b) }
        return b
    }

    /** صورة من الجوال لتطبيق واحد */
    fun custom(a: App, u: Uri, done: (String?) -> Unit) = work.execute {
        val err = runCatching {
            val d = File(ctx.filesDir, "custom").apply { mkdirs() }
            val f = File(d, md5(a.id + System.nanoTime()))
            ctx.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } }
            if (Pics.decode(f, S) == null) { f.delete(); "هذا الملف مو صورة" } else {
                main.post {
                    ownOf(a.id)?.takeIf { it.startsWith("C:") }?.let { File(d, it.drop(2)).delete() }
                    setOverride(a.id, "C:" + f.name)
                }
                null
            }
        }.getOrElse { "ما قدرت أفتح الصورة" }
        main.post { done(err) }
    }

    fun open(a: App) {
        runCatching { la.startMainActivity(a.comp, a.user, null, null) }
            .onFailure { Toast.makeText(ctx, "ما قدرت أفتح التطبيق", Toast.LENGTH_SHORT).show() }
    }

    fun info(a: App) { runCatching { la.startAppDetailsActivity(a.comp, a.user, null, null) } }

    /** نسخة من التطبيق بالأيقونة الجديدة على الشاشة الرئيسية الحالية */
    fun pin(a: App): Boolean {
        val sm = ctx.getSystemService(ShortcutManager::class.java)
        val b = icons[a.id]
        if (!sm.isRequestPinShortcutSupported || b == null) return false
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.comp)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val s = ShortcutInfo.Builder(ctx, md5(a.id + System.currentTimeMillis())).setShortLabel(a.label.ifBlank { a.pkg }).setIcon(shortcutIcon(b)).setIntent(i).build()
        return runCatching { sm.requestPinShortcut(s, null) }.getOrDefault(false)
    }

    /** الأيقونة المعبّية ناخذ لون حافتها ونمدّه، عشان ما يطلع حولها إطار أبيض */
    private fun shortcutIcon(b: Bitmap): Icon {
        val m = S / 16; val c = S / 2
        val e = listOf(b.getPixel(m, c), b.getPixel(S - 1 - m, c), b.getPixel(c, m), b.getPixel(c, S - 1 - m))
        if (e.any { it ushr 24 < 250 }) return Icon.createWithBitmap(b)
        val full = S * 3 / 2
        val o = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        Canvas(o).apply { drawColor(e[2]); val q = (full - S) / 2f; drawBitmap(b, q, q, null) }
        return Icon.createWithAdaptiveBitmap(o)
    }
}
