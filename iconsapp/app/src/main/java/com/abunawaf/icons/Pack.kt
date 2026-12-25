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

    /** مكان الأيقونة الحقيقية داخل الصورة، لو كل صور الحزمة لها نفس الخلفية المربعة (نسبة من المقاس) */
    private val tile: RectF? by lazy { runCatching { findTile() }.getOrNull() }

    private fun findTile() = Pics.group(names.asSequence().take(60).mapNotNull { raw(it, 96) })

    override fun load(name: String, size: Int): Bitmap? {
        if (name in filter.backs || name == filter.mask || name == filter.upon) return raw(name, size)
        val b = raw(name, size) ?: return null
        if (!Pics.boxed(b)) return b
        val t = tile ?: Pics.inner(raw(name, 96) ?: b)
        val out = if (t == null) b else {
            val big = raw(name, size * 5 / 4) ?: b; val k = big.width
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
                Canvas(it).drawBitmap(big, Rect((t.left * k).toInt(), (t.top * k).toInt(), (t.right * k).toInt(), (t.bottom * k).toInt()), Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        Shape.clip(out)
        return out
    }

    private fun raw(name: String, size: Int): Bitmap? = runCatching {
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
    class Info(val names: List<String>, val dark: Boolean, val best: Boolean, val file: String)
    /** من ملف محفوظ قبل: ممكن ما يكون له فهرس */
    val info = HashMap<String, Info>()

    init {
        runCatching {
            val j = JSONObject(File(dir, "index.json").readText())
            for (k in j.keys()) j.getJSONObject(k).let { info[k] = Info(it.getString("k").split("|").filter { x -> x.isNotEmpty() }, it.getBoolean("d"), it.getBoolean("b"), it.getString("f")) }
        }
        names = (dir.list() ?: emptyArray()).filter { it.endsWith(".img") }.map { it.removeSuffix(".img") }.sorted()
        val f = File(dir, "appfilter.xml")
        if (f.exists()) runCatching { f.inputStream().use { s -> filter.readSafely(Xml.newPullParser().apply { setInput(s, null) }) } }
        // نخلي أسماء القائمة تطابق أسماء الملفات
        val low = HashMap<String, String>()
        for (n in names.sortedBy { if (info[it]?.best == false) 0 else 1 }) { info[n]?.let { low[it.file.lowercase()] = n }; low[n.lowercase()] = n }
        fun fix(n: String?) = n?.let { low[it.lowercase()] }
        for (m in listOf(filter.items, filter.byPkg)) {
            val it = m.entries.iterator()
            while (it.hasNext()) { val e = it.next(); val v = fix(e.value); if (v == null) it.remove() else e.setValue(v) }
        }
        val b = filter.backs.mapNotNull { fix(it) }; filter.backs.clear(); filter.backs += b
        filter.mask = fix(filter.mask); filter.upon = fix(filter.upon)
    }

    private val tile: RectF? by lazy {
        runCatching { Pics.group(names.asSequence().take(60).mapNotNull { Pics.open(File(dir, "$it.img"), 96) }.filter { it.width == it.height }.map { Bitmap.createScaledBitmap(it, 96, 96, true) }) }.getOrNull()
    }

    override fun load(name: String, size: Int): Bitmap? = runCatching { Pics.open(File(dir, "$name.img"), size)?.let { Pics.tidy(it, size, tile) } }.getOrNull()
}

object Pics {
    fun isSvg(h: ByteArray): Boolean { val s = String(h, Charsets.UTF_8); return "<svg" in s }

    fun decode(f: File, size: Int): Bitmap? = runCatching { open(f, size)?.let { tidy(it, size, null) } }.getOrNull()

    /** الصورة مثل ما هي، بمقاس قريب من المطلوب أو أكبر */
    fun open(f: File, size: Int): Bitmap? = runCatching {
        val head = ByteArray(2048).let { b -> f.inputStream().use { i -> val n = i.read(b); b.copyOf(maxOf(n, 0)) } }
        if (head.isEmpty()) return null
        if (head[0] == '<'.code.toByte() || isSvg(head)) return svg(f, size * 2)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        if (o.outWidth <= 0) return null
        var s = 1
        while (minOf(o.outWidth, o.outHeight) / (s * 2) >= size) s *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    }.getOrNull()

    /** نقص الإطار والخلفية وندوّر الزوايا، لأي نوع صورة */
    fun tidy(raw: Bitmap, size: Int, tile: RectF?): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val w = raw.width; val h = raw.height
        val cv = Canvas(out)
        if (solid(raw)) {
            // صورة مربعة أو مستطيلة بدون شفافية: نقص الوسط ونعطيها شكل أيقونة
            val m = minOf(w, h); val l = (w - m) / 2; val t = (h - m) / 2
            val i = if (w == h) tile ?: inner(Bitmap.createScaledBitmap(raw, 96, 96, true)) else null
            cv.drawBitmap(raw, if (i == null) Rect(l, t, l + m, t + m) else Rect((i.left * w).toInt(), (i.top * h).toInt(), (i.right * w).toInt(), (i.bottom * h).toInt()), Rect(0, 0, size, size), p)
            Shape.clip(out)
            return out
        }
        // نشيل الفراغ والظل والخلفية نص الشفافة اللي حول الأيقونة، مثل لانشراتي
        val corner = listOf(0 to 0, w - 1 to 0, 0 to h - 1, w - 1 to h - 1).map { (x, y) -> raw.getPixel(x, y) ushr 24 }
        val veil = corner.all { it > 24 }
        val least = if (veil) maxOf(200, minOf(250, corner.max() + 12)) else 200
        val px = IntArray(w * h); raw.getPixels(px, 0, w, 0, 0, w, h)
        var l = w; var t = h; var r = -1; var b = -1
        for (y in 0 until h) for (x in 0 until w) if (px[y * w + x] ushr 24 > least) {
            if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y
        }
        val bw = r - l + 1; val bh = b - t + 1
        if (r >= 0 && bw > w * .6f && bw / bh.toFloat() in .92f..1.08f) {
            cv.drawBitmap(raw, Rect(l, t, r + 1, b + 1), Rect(1, 1, size - 1, size - 1), p)
            if (veil) Shape.clip(out)
        } else {
            val k = size.toFloat() / maxOf(w, h)
            val x = (size - w * k) / 2; val y = (size - h * k) / 2
            cv.drawBitmap(raw, null, RectF(x, y, x + w * k, y + h * k), p)
            if (veil) Shape.clip(out)
        }
        return out
    }

    /** صور الآيفون الأصلية مضغوطة بطريقة خاصة ما يقراها أندرويد (منقولة من لانشراتي) */
    fun apple(b: ByteArray): Bitmap? {
        fun i32(o: Int) = java.nio.ByteBuffer.wrap(b, o, 4).int
        var p = 8; var w = 0; var h = 0; val z = java.io.ByteArrayOutputStream()
        while (p + 8 <= b.size) {
            val n = i32(p); val t = String(b, p + 4, 4, Charsets.US_ASCII); val d = p + 8
            if (n < 0 || d + n > b.size) break
            if (t == "IHDR") { w = i32(d); h = i32(d + 4); if (b[d + 8].toInt() != 8 || b[d + 9].toInt() != 6 || b[d + 12].toInt() != 0) return null }
            else if (t == "IDAT") z.write(b, d, n) else if (t == "IEND") break
            p = d + n + 4
        }
        if (w !in 1..4096 || h !in 1..4096) return null
        val row = w * 4 + 1; val r = ByteArray(row * h)
        val f = java.util.zip.Inflater(true); f.setInput(z.toByteArray())
        try { var o = 0; while (o < r.size) { val n = f.inflate(r, o, r.size - o); if (n <= 0) break; o += n } } finally { f.end() }
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val s = y * row; val ft = r[s].toInt()
            for (i in 1 until row) {
                val a = if (i > 4) r[s + i - 4].toInt() and 255 else 0
                val u = if (y > 0) r[s + i - row].toInt() and 255 else 0
                val c = if (i > 4 && y > 0) r[s + i - row - 4].toInt() and 255 else 0
                val v = when (ft) { 1 -> a; 2 -> u; 3 -> (a + u) / 2
                    4 -> { val q = a + u - c; val x = kotlin.math.abs(q - a); val e = kotlin.math.abs(q - u); val g = kotlin.math.abs(q - c); if (x <= e && x <= g) a else if (e <= g) u else c }
                    else -> 0 }
                r[s + i] = (r[s + i] + v).toByte()
            }
            for (x in 0 until w) {
                val i = s + 1 + x * 4; val a = r[i + 3].toInt() and 255; if (a == 0) continue
                fun ch(k: Int) = minOf(255, (r[i + k].toInt() and 255) * 255 / a)
                px[y * w + x] = (a shl 24) or (ch(2) shl 16) or (ch(1) shl 8) or ch(0)
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    /** زواياها كلها فيها لون (كامل أو نص شفاف): يعني مربعة وتحتاج تدوير */
    fun boxed(b: Bitmap): Boolean {
        val r = b.width - 1; val d = b.height - 1
        return listOf(0 to 0, r to 0, 0 to d, r to d).all { (x, y) -> b.getPixel(x, y) ushr 24 > 24 }
    }

    /** كل صور المجموعة لها نفس الخلفية المربعة؟ نقارنها ببعض ونلقى مكان الأيقونة. الصور 96 في 96 */
    fun group(all: Sequence<Bitmap>): RectF? {
        val n = 96
        val l = all.filter { boxed(it) }.take(10).map { b -> IntArray(n * n).also { b.getPixels(it, 0, n, 0, 0, n, n) } }.toList()
        if (l.size < 4) return null
        fun same(i: Int): Boolean {
            for (sh in intArrayOf(0, 8, 16)) {
                var lo = 255; var hi = 0
                for (p in l) { val v = p[i] shr sh and 255; if (v < lo) lo = v; if (v > hi) hi = v }
                if (hi - lo > 14) return false
            }
            return true
        }
        if (!listOf(0, n - 1, n * (n - 1), n * n - 1).all { same(it) }) return null
        var a = n; var t = n; var r = -1; var d = -1
        for (y in 0 until n) for (x in 0 until n) if (!same(y * n + x)) { if (x < a) a = x; if (x > r) r = x; if (y < t) t = y; if (y > d) d = y }
        // إطار رفيع بس: لو أكبر من كذا فهي رسمة على خلفية موحدة، وما نقصّ منها شي
        val m = n * 12 / 100
        if (r < 0 || a > m || t > m || n - 1 - r > m || n - 1 - d > m || a + t + (n - 1 - r) + (n - 1 - d) == 0) return null
        return RectF(a / n.toFloat(), t / n.toFloat(), (r + 1) / n.toFloat(), (d + 1) / n.toFloat())
    }

    /** أيقونة لها إطار مربع حولها: نمشي من الحافة لين نوصل حد الأيقونة نفسها. null لو ما لها إطار رفيع */
    fun inner(b: Bitmap): RectF? {
        val w = b.width; val h = b.height
        val p = IntArray(w * h); b.getPixels(p, 0, w, 0, 0, w, h)
        val out = BooleanArray(w * h); val q = IntArray(w * h); var n = 0
        fun add(i: Int) { if (!out[i]) { out[i] = true; q[n++] = i } }
        for (x in 0 until w) { add(x); add((h - 1) * w + x) }
        for (y in 0 until h) { add(y * w); add(y * w + w - 1) }
        fun near(a: Int, c: Int): Boolean { for (s in intArrayOf(0, 8, 16, 24)) if (kotlin.math.abs((a ushr s and 255) - (c ushr s and 255)) > 9) return false; return true }
        var k = 0
        while (k < n) {
            val i = q[k++]; val x = i % w; val y = i / w
            if (x > 0 && near(p[i], p[i - 1])) add(i - 1)
            if (x < w - 1 && near(p[i], p[i + 1])) add(i + 1)
            if (y > 0 && near(p[i], p[i - w])) add(i - w)
            if (y < h - 1 && near(p[i], p[i + w])) add(i + w)
        }
        // نتجاهل النقاط المتفرقة: الصف أو العمود لازم ربعه على الأقل من الأيقونة
        fun rowIn(y: Int): Boolean { var c = 0; for (x in 0 until w) if (!out[y * w + x]) c++; return c > w / 4 }
        fun colIn(x: Int): Boolean { var c = 0; for (y in 0 until h) if (!out[y * w + x]) c++; return c > h / 4 }
        val t = (0 until h).firstOrNull { rowIn(it) } ?: return null; val d = (0 until h).last { rowIn(it) }
        val l = (0 until w).firstOrNull { colIn(it) } ?: return null; val r = (0 until w).last { colIn(it) }
        val e = listOf(l, t, w - 1 - r, h - 1 - d)
        if (e.any { it < 1 || it > w * 12 / 100 } || e.max() - e.min() > w * 5 / 100) return null
        return RectF(l / w.toFloat(), t / h.toFloat(), (r + 1) / w.toFloat(), (d + 1) / h.toFloat())
    }

    fun solid(b: Bitmap): Boolean {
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
            if (uris.isEmpty()) { first = "جاهزة"; val f = File(tmp, "in"); c.assets.open("ready.zip").use { w.copy(it, f) }; w.eat(f, "ready.zip", 0); f.delete() }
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
            if (!apk.exists()) styles(c, dir, w.index, title, uris.isEmpty())?.let { return it }
            File(dir, "index.json").writeText(w.index.toString())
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

    /** محفوظة بنسخة قديمة كانت تخلط الأشكال */
    fun old(c: Context, id: String): Boolean {
        val d = File(root(c), id.drop(2)); if (File(d, "pack.apk").exists()) return false
        return runCatching { "\"p\":" !in File(d, "index.json").readText() }.getOrDefault(true)
    }

    /** المجموعات الجاهزة داخل التطبيق */
    fun ready(c: Context): String = add(c, emptyList())

    /** ملف فيه كم شكل لنفس الأيقونات (كلاسيكي، زجاجي...): كل شكل يصير مجموعة لحاله بدل ما تنخلط */
    private fun styles(c: Context, dir: File, ix: JSONObject, title: String, ready: Boolean): String? {
        val by = ix.keys().asSequence().toList().groupBy { ix.getJSONObject(it).getString("p") }
        fun keys(p: String) = by[p]!!.map { ix.getJSONObject(it).getString("k").substringBefore('|') }.toSet()
        val big = by.keys.filter { keys(it).size >= 8 }.sorted()
        val st = if (File(dir, "appfilter.xml").exists()) emptyList() else big.filter { a -> big.any { b -> a != b && keys(a).count { it in keys(b) } >= .6 * minOf(keys(a).size, keys(b).size) } }
        if (st.size < 2) {
            // شكل واحد: لو تكررت الأيقونة بين المجلدات تكفي الأكبر، والباقي للاختيار اليدوي
            by.values.flatten().groupBy { ix.getJSONObject(it).let { o -> o.getString("k").substringBefore('|') + o.getBoolean("d") } }.values.forEach { l ->
                if (l.size < 2 || ix.getJSONObject(l[0]).getString("k").isEmpty()) return@forEach
                val s = l.sortedWith(compareBy({ -ix.getJSONObject(it).getInt("w") }, { if (ix.getJSONObject(it).getBoolean("b")) 0 else 1 }))
                val top = ix.getJSONObject(s[0]); val seen = hashSetOf(top.getLong("l")); top.put("b", true)
                for (n in s.drop(1)) { val o = ix.getJSONObject(n); if (o.getInt("w") < top.getInt("w") || !seen.add(o.getLong("l"))) { File(dir, "$n.img").delete(); ix.remove(n) } else o.put("b", false) }
            }
            return null
        }
        val base = if (ready) 1000L else dir.name.toLong()
        var first = ""
        (if (ready) st.sortedBy { listOf("كلاسيكي", "زجاجي", "داكن").indexOf(it.substringAfterLast('/')) } else st).forEachIndexed { i, p ->
            val d = File(root(c), "tmp$i").apply { deleteRecursively(); mkdirs() }; val out = JSONObject()
            for (n in by[p]!!) {
                val o = ix.getJSONObject(n); var m = n.replace(Regex(" ~\\d+$"), "")
                if (out.has(m)) m = n
                File(dir, "$n.img").renameTo(File(d, "$m.img")); out.put(m, o)
            }
            val t = p.substringAfterLast('/').replace(Regex("^\\d+[-_. ]+"), "").replace('_', ' ').trim().ifEmpty { "$title ${i + 1}" }
            File(d, "index.json").writeText(out.toString()); File(d, "meta.json").writeText(JSONObject().put("title", t.take(40)).toString())
            val to = File(root(c), (base + st.size - i).toString()).apply { deleteRecursively() }
            d.renameTo(to); if (i == 0) first = "f:" + to.name
        }
        dir.deleteRecursively()
        return first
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
            val base = name.substringAfterLast('/')
            val h = ByteArray(1024).let { b -> f.inputStream().use { val n = it.read(b); b.copyOf(maxOf(n, 0)) } }
            if (h.size < 4) return
            fun at(i: Int) = h[i].toInt() and 255
            fun tag(o: Int, s: String) = h.size >= o + s.length && s.indices.all { h[o + it] == s[it].code.toByte() }
            when {
                tag(0, "PK") -> if (depth < 4) zip(f, depth, if (depth > 0 && !base.lowercase().endsWith(".zip") && '.' in base) base + "/" else "")
                tag(0, "Rar!") || (tag(0, "7z") && at(2) == 0xBC) -> locked = true
                base.lowercase() == "appfilter.xml" -> if (Pics.isSvg(h).not() && h.any { it == '<'.code.toByte() }) f.copyTo(File(dir, "appfilter.xml"), true)
                tag(0, "icns") -> icns(f, name)
                tag(1, "PNG") || (at(0) == 0xFF && at(1) == 0xD8) || (tag(0, "RIFF") && tag(8, "WEBP")) || tag(0, "GIF8") || tag(0, "BM") ||
                    (at(0) == 0 && at(1) == 0 && at(2) == 1 && at(3) == 0) || tag(4, "ftypheic") || tag(4, "ftypmif1") || tag(4, "ftypavif") ||
                    Pics.isSvg(h) || (name.lowercase().endsWith(".svg") && h.any { it == '<'.code.toByte() }) -> img(f, name)
            }
        }

        private class Got(val key: String, val w: Int, val len: Long)
        private val best = HashMap<String, Got>()
        val index = JSONObject()

        private fun img(src: File, path: String) {
            val n = path.substringAfterLast('/').lowercase()
            if (n.startsWith("._") || n.endsWith(".9.png")) return
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(src.path, o)
            var f = src; var w = o.outWidth; var h = o.outHeight
            // صور الآيفون الأصلية: نفكها ونحفظها صورة عادية
            val head = ByteArray(40).also { b -> src.inputStream().use { it.read(b) } }
            if (String(head, 12, 4, Charsets.ISO_8859_1) == "CgBI") {
                val b = runCatching { Pics.apple(src.readBytes()) }.getOrNull() ?: return
                w = b.width; h = b.height
                f = File(tmp, "apple").also { t -> t.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            }
            // معاينات وخلفيات داخل الملف: مو أيقونات
            if (!single && w > 0 && (w < 24 || w > h * 1.4f || h > w * 1.4f)) return
            if (w <= 0) w = 190     // SVG: لو معها PNG واضحة ناخذها هي
            val names = PicNames.of(path); val dark = PicNames.dark(path)
            // كل مجلد نحسبه لحاله، لأن المجلدات ممكن تكون أشكال مختلفة لنفس الأيقونات
            val home = if (PicNames.byFile(path)) path.substringBeforeLast('/', "").let { if (PicNames.plain(it.substringAfterLast('/'))) "" else it } else ""
            val id = home + "/" + (names.firstOrNull() ?: path.lowercase()) + if (dark) "|d" else ""
            val old = best[id]
            if (old != null && (old.w > w || old.w == w && old.len == f.length())) return
            var show = PicNames.show(path).replace(Regex("[/\\\\:*?\"<>|\\u0000]"), "_").trim().take(70).ifEmpty { "icon" }
            if (old != null && old.w < w) { File(dir, old.key + ".img").delete(); index.remove(old.key); count-- }   // نفس الصورة بمقاس أصغر
            val first = old == null || old.w < w
            if (File(dir, "$show.img").exists()) { val b = show; var k = 2; do show = "$b ~${k++}" while (File(dir, "$show.img").exists()) }
            f.copyTo(File(dir, "$show.img"), true); count++
            index.put(show, JSONObject().put("k", names.joinToString("|")).put("d", dark).put("b", first).put("f", path.substringAfterLast('/').substringBeforeLast('.'))
                .put("p", home).put("w", w).put("l", f.length()))
            if (first) best[id] = Got(show, w, f.length())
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

        private fun zip(f: File, depth: Int, base: String) {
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
                        eat(t, base + e.name.replace('\\', '/'), depth + 1)
                    } finally { t.delete() }
                }
            }
        }
    }
}
