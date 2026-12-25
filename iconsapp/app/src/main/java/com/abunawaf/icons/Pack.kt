package com.abunawaf.icons

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.caverock.androidsvg.SVG
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

/** قائمة حزمة الأيقونات: أي تطبيق ياخذ أي صورة */
class Filter {
    val items = LinkedHashMap<String, String>()
    val byPkg = HashMap<String, String>()
    val backs = ArrayList<String>()
    var mask: String? = null
    var upon: String? = null
    var scale = 1f

    fun read(p: XmlPullParser) {
        while (true) {
            val e = p.next()
            if (e == XmlPullParser.END_DOCUMENT) break
            if (e != XmlPullParser.START_TAG) continue
            fun a(n: String): String? = p.getAttributeValue(null, n)
            fun imgs() = (0 until p.attributeCount).map { p.getAttributeValue(it) }.filter { !it.isNullOrBlank() }
            when (p.name) {
                "item" -> {
                    val c = a("component") ?: continue
                    val d = a("drawable") ?: continue
                    val k = c.substringAfter('{', "").substringBefore('}')
                    val pkg = k.substringBefore('/')
                    if (pkg.isEmpty() || d.isBlank()) continue
                    var cls = k.substringAfter('/', "")
                    if (cls.startsWith(".")) cls = pkg + cls
                    items.putIfAbsent("$pkg/$cls", d)
                    byPkg.putIfAbsent(pkg, d)
                }
                "iconback" -> backs += imgs()
                "iconmask" -> mask = imgs().firstOrNull()
                "iconupon" -> upon = imgs().firstOrNull()
                "scale" -> a("factor")?.toFloatOrNull()?.let { if (it in .2f..1.5f) scale = it }
            }
        }
    }

    fun readSafely(p: XmlPullParser) { runCatching { read(p) } }
}

abstract class Pack(val id: String, val title: String, val installed: Boolean) {
    val filter = Filter()
    var names: List<String> = emptyList()
    abstract fun load(name: String, size: Int): Bitmap?
}

/** حزمة أيقونات APK: من ملف، أو مركّبة في الجوال */
class ResPack(id: String, title: String, installed: Boolean, private val res: Resources, private val pkg: String) : Pack(id, title, installed) {
    init {
        val x = res.getIdentifier("appfilter", "xml", pkg)
        if (x != 0) runCatching { res.getXml(x).use { filter.readSafely(it) } }
        if (filter.items.isEmpty()) {
            val raw = res.getIdentifier("appfilter", "raw", pkg)
            runCatching { (if (raw != 0) res.openRawResource(raw) else res.assets.open("appfilter.xml")).use { s ->
                filter.readSafely(Xml.newPullParser().apply { setInput(s, null) })
            } }
        }
        val out = LinkedHashSet(filter.items.values)
        val d = res.getIdentifier("drawable", "xml", pkg)
        if (d != 0) runCatching { res.getXml(d).use { p -> while (true) { val e = p.next(); if (e == XmlPullParser.END_DOCUMENT) break
            if (e == XmlPullParser.START_TAG && p.name == "item") p.getAttributeValue(null, "drawable")?.let { out += it } } } }
        names = out.toList()
    }

    override fun load(name: String, size: Int): Bitmap? = runCatching {
        var r = res.getIdentifier(name, "drawable", pkg)
        if (r == 0) r = res.getIdentifier(name, "mipmap", pkg)
        if (r == 0) return null
        @Suppress("DEPRECATION")
        val dr = res.getDrawableForDensity(r, 640, null) ?: return null
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val w = dr.intrinsicWidth; val h = dr.intrinsicHeight
        if (w > 0 && h > 0 && w != h) {
            val k = size.toFloat() / maxOf(w, h)
            val iw = (w * k).toInt(); val ih = (h * k).toInt()
            dr.setBounds((size - iw) / 2, (size - ih) / 2, (size + iw) / 2, (size + ih) / 2)
        } else dr.setBounds(0, 0, size, size)
        dr.draw(Canvas(b)); b
    }.getOrNull()
}

/** صور من ملف مضغوط أو صور مفردة */
class ImgPack(id: String, title: String, private val dir: File) : Pack(id, title, false) {
    init {
        names = (dir.list() ?: emptyArray()).filter { it.endsWith(".img") }.map { it.removeSuffix(".img") }.sorted()
        val f = File(dir, "appfilter.xml")
        if (f.exists()) runCatching { f.inputStream().use { s -> filter.readSafely(Xml.newPullParser().apply { setInput(s, null) }) } }
        // نخلي أسماء القائمة تطابق أسماء الملفات
        val low = names.associateBy { it.lowercase() }
        fun fix(n: String?) = n?.let { low[it.lowercase()] }
        for (m in listOf(filter.items, filter.byPkg)) {
            val it = m.entries.iterator()
            while (it.hasNext()) { val e = it.next(); val v = fix(e.value); if (v == null) it.remove() else e.setValue(v) }
        }
        val b = filter.backs.mapNotNull { fix(it) }; filter.backs.clear(); filter.backs += b
        filter.mask = fix(filter.mask); filter.upon = fix(filter.upon)
    }

    override fun load(name: String, size: Int) = Pics.decode(File(dir, "$name.img"), size)
}

object Pics {
    fun isSvg(h: ByteArray): Boolean { val s = String(h, Charsets.UTF_8); return "<svg" in s }

    fun decode(f: File, size: Int): Bitmap? = runCatching {
        val head = ByteArray(2048).let { b -> f.inputStream().use { i -> val n = i.read(b); b.copyOf(maxOf(n, 0)) } }
        if (head.isEmpty()) return null
        if (head[0] == '<'.code.toByte() || isSvg(head)) return svg(f, size)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        if (o.outWidth <= 0) return null
        var s = 1
        while (minOf(o.outWidth, o.outHeight) / (s * 2) >= size) s *= 2
        val raw = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val w = raw.width; val h = raw.height
        val cv = Canvas(out)
        if (solid(raw)) {
            // صورة مربعة أو مستطيلة بدون شفافية: نقص الوسط ونعطيها شكل أيقونة
            val m = minOf(w, h); val l = (w - m) / 2; val t = (h - m) / 2
            cv.drawBitmap(raw, Rect(l, t, l + m, t + m), Rect(0, 0, size, size), p)
            Shape.clip(out)
        } else {
            val k = size.toFloat() / maxOf(w, h)
            val x = (size - w * k) / 2; val y = (size - h * k) / 2
            cv.drawBitmap(raw, null, RectF(x, y, x + w * k, y + h * k), p)
        }
        out
    }.getOrNull()

    private fun solid(b: Bitmap): Boolean {
        val r = b.width - 1; val d = b.height - 1
        return listOf(0 to 0, r to 0, 0 to d, r to d).all { (x, y) -> b.getPixel(x, y) ushr 24 > 240 }
    }

    private fun svg(f: File, size: Int): Bitmap? {
        val s = f.inputStream().use { SVG.getFromInputStream(it) }
        if (s.documentViewBox == null) {
            val w = s.documentWidth; val h = s.documentHeight
            if (w > 0 && h > 0) s.setDocumentViewBox(0f, 0f, w, h)
        }
        s.setDocumentWidth("100%"); s.setDocumentHeight("100%")
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        s.renderToCanvas(Canvas(b), RectF(0f, 0f, size.toFloat(), size.toFloat()))
        return b
    }
}

class ImportError(val say: String) : Exception(say)

object Packs {
    private fun root(c: Context) = File(c.filesDir, "packs").apply { mkdirs() }

    fun apkRes(c: Context, f: File): Triple<Resources, String, String>? = runCatching {
        val pm = c.packageManager
        val i = pm.getPackageArchiveInfo(f.path, 0) ?: return null
        val ai = i.applicationInfo ?: return null
        ai.sourceDir = f.path; ai.publicSourceDir = f.path
        Triple(pm.getResourcesForApplication(ai), i.packageName, ai.loadLabel(pm).toString())
    }.getOrNull()

    class Meta(val id: String, val title: String, val installed: Boolean)

    fun list(c: Context): List<Meta> {
        val mine = (root(c).listFiles() ?: emptyArray()).sortedByDescending { it.name }.mapNotNull { d ->
            runCatching { Meta("f:" + d.name, JSONObject(File(d, "meta.json").readText()).getString("title"), false) }.getOrNull()
        }
        val pm = c.packageManager
        val ins = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME").flatMap { a -> runCatching { pm.queryIntentActivities(Intent(a), 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.applicationInfo }.distinctBy { it.packageName }
            .map { Meta("p:" + it.packageName, it.loadLabel(pm).toString(), true) }
        return mine + ins
    }

    fun open(c: Context, id: String): Pack? = runCatching {
        if (id.startsWith("p:")) {
            val p = id.drop(2)
            val pm = c.packageManager
            return ResPack(id, pm.getApplicationInfo(p, 0).loadLabel(pm).toString(), true, pm.getResourcesForApplication(p), p)
        }
        val d = File(root(c), id.drop(2))
        val title = JSONObject(File(d, "meta.json").readText()).getString("title")
        val apk = File(d, "pack.apk")
        if (apk.exists()) apkRes(c, apk)?.let { (r, p, _) -> ResPack(id, title, false, r, p) } else ImgPack(id, title, d)
    }.getOrNull()

    fun delete(c: Context, id: String) { if (id.startsWith("f:")) File(root(c), id.drop(2)).deleteRecursively() }

    // ---------- إضافة ملف ----------
    fun add(c: Context, uris: List<Uri>): String {
        val tmp = File(c.cacheDir, "imp").apply { deleteRecursively(); mkdirs() }
        val dir = File(root(c), System.currentTimeMillis().toString()).apply { mkdirs() }
        try {
            val w = Walk(dir, tmp)
            var first = ""
            for (u in uris) {
                val n = nameOf(c, u)
                if (first.isEmpty()) first = n
                val f = File(tmp, "in")
                val s = c.contentResolver.openInputStream(u) ?: throw ImportError("ما قدرت أفتح الملف. جرّب تختاره مرة ثانية")
                s.use { w.copy(it, f) }
                w.eat(f, n, 0)
                f.delete()
            }
            val apk = File(dir, "pack.apk")
            var title = first.substringBeforeLast('.')
            if (apk.exists()) {
                val r = apkRes(c, apk) ?: throw ImportError("ملف الـ APK خربان أو ناقص")
                if (ResPack("t", "", false, r.first, r.second).names.isEmpty())
                    throw ImportError("هذا تطبيق عادي، مو حزمة أيقونات")
                title = r.third
            } else if (w.count == 0) throw ImportError(when {
                w.locked -> "الملف مضغوط بصيغة RAR أو 7z. حوّله ZIP وأضفه مرة ثانية"
                else -> "ما لقيت أي أيقونات داخل الملف"
            }) else if (uris.size > 1 || w.single) title = if (w.count == 1) title else "صوري (${w.count})"
            File(dir, "meta.json").writeText(JSONObject().put("title", title.take(40)).toString())
            return "f:" + dir.name
        } catch (e: Throwable) {
            dir.deleteRecursively()
            throw when (e) {
                is ImportError -> e
                is OutOfMemoryError -> ImportError("الملف كبير على ذاكرة الجوال")
                else -> ImportError("ما قدرت أقرا الملف. يمكن إنه خربان أو عليه كلمة سر")
            }
        } finally { tmp.deleteRecursively() }
    }

    fun nameOf(c: Context, u: Uri): String = runCatching {
        c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "ملف"

    private class Walk(val dir: File, val tmp: File) {
        var count = 0; var locked = false; var single = true
        private var total = 0L; private var files = 0; private var seq = 0

        fun copy(i: InputStream, f: File) = f.outputStream().use { o ->
            val b = ByteArray(65536)
            while (true) {
                val n = i.read(b); if (n < 0) break
                total += n
                if (total > 900_000_000L) throw ImportError("الملف كبير مرة. جرّب ملف أصغر")
                o.write(b, 0, n)
            }
        }

        fun eat(f: File, name: String, depth: Int) {
            val h = ByteArray(1024).let { b -> f.inputStream().use { val n = it.read(b); b.copyOf(maxOf(n, 0)) } }
            if (h.size < 4) return
            fun at(i: Int) = h[i].toInt() and 255
            fun tag(o: Int, s: String) = h.size >= o + s.length && s.indices.all { h[o + it] == s[it].code.toByte() }
            when {
                tag(0, "PK") -> if (depth < 4) zip(f, depth)
                tag(0, "Rar!") || (tag(0, "7z") && at(2) == 0xBC) -> locked = true
                name.lowercase() == "appfilter.xml" -> if (Pics.isSvg(h).not() && h.any { it == '<'.code.toByte() }) f.copyTo(File(dir, "appfilter.xml"), true)
                tag(0, "icns") -> icns(f, name)
                tag(1, "PNG") || (at(0) == 0xFF && at(1) == 0xD8) || (tag(0, "RIFF") && tag(8, "WEBP")) || tag(0, "GIF8") || tag(0, "BM") ||
                    (at(0) == 0 && at(1) == 0 && at(2) == 1 && at(3) == 0) || tag(4, "ftypheic") || tag(4, "ftypmif1") || tag(4, "ftypavif") ||
                    Pics.isSvg(h) || (name.lowercase().endsWith(".svg") && h.any { it == '<'.code.toByte() }) -> img(f, name)
            }
        }

        private fun img(f: File, name: String) {
            val n = name.lowercase()
            if (n.startsWith("._") || n.endsWith(".9.png")) return
            val key = name.substringBeforeLast('.', name).replace(Regex("[/\\\\:*?\"<>|\\u0000]"), "_").trim().take(90).ifEmpty { "icon" }
            val t = File(dir, "$key.img")
            if (t.exists()) { if (t.length() >= f.length()) return } else count++   // نفس الأيقونة بمقاسات: ناخذ الأكبر
            f.copyTo(t, true)
        }

        /** أيقونات الماك: ناخذ أكبر صورة داخلها */
        private fun icns(f: File, name: String) {
            val b = f.readBytes(); var p = 8; var best: ByteArray? = null
            fun i32(o: Int) = ((b[o].toInt() and 255) shl 24) or ((b[o + 1].toInt() and 255) shl 16) or ((b[o + 2].toInt() and 255) shl 8) or (b[o + 3].toInt() and 255)
            while (p + 12 < b.size) {
                val l = i32(p + 4); if (l < 8 || p + l > b.size) break
                if (b[p + 9] == 'P'.code.toByte() && b[p + 10] == 'N'.code.toByte() && l > (best?.size ?: 0)) best = b.copyOfRange(p + 8, p + l)
                p += l
            }
            best?.let { val t = File(tmp, "icns"); t.writeBytes(it); img(t, name); t.delete() }
        }

        private fun zip(f: File, depth: Int) {
            single = false
            val z = runCatching { ZipFile(f) }.getOrElse { ZipFile(f, Charsets.ISO_8859_1) }
            z.use {
                if (z.getEntry("AndroidManifest.xml") != null && z.getEntry("resources.arsc") != null) {
                    val t = File(dir, "pack.apk")
                    if (!t.exists() || t.length() < f.length()) f.copyTo(t, true)
                    return
                }
                for (e in z.entries()) {
                    if (e.isDirectory || "__MACOSX" in e.name) continue
                    if (++files > 30000) break
                    val t = File(tmp, "e${seq++}")
                    try {
                        z.getInputStream(e).use { copy(it, t) }
                        eat(t, e.name.substringAfterLast('/').substringAfterLast('\\'), depth + 1)
                    } finally { t.delete() }
                }
            }
        }
    }
}
