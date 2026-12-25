package com.abunawaf.icons

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.content.ContentValues
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * هونر وهواوي: تطبيق «السمات» يقبل ملف سمة فيه أيقونات بس، فتتغير الأيقونات والشاشة تبقى مثل ما هي.
 * ترتيب الملف مأخوذ من توثيق مشروع Glaze المفتوح (رخصة MIT، ‏© 2026 Duane).
 */
object Honor {
    private const val HN = "com.hihonor.android.thememanager"
    private const val HW = "com.huawei.android.thememanager"
    private val sd: File get() = @Suppress("DEPRECATION") Environment.getExternalStorageDirectory()
    private fun has(c: Context, p: String) = runCatching { c.packageManager.getPackageInfo(p, 0) }.isSuccess

    /** null لو الجوال مو هونر ولا هواوي */
    private fun kind(c: Context): String? {
        val m = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        return when {
            has(c, HN) || "honor" in m && !has(c, HW) || File(sd, "Honor/Themes").isDirectory -> "hnt"
            has(c, HW) || "huawei" in m -> "hwt"
            else -> null
        }
    }

    fun here(c: Context) = kind(c) != null

    fun allowed(c: Context) = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else c.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun askAll(c: Context) = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + c.packageName))

    /** يفتح السمات على صفحة الأيقونات المنزّلة */
    fun openThemes(c: Context): Boolean {
        val hn = kind(c) == "hnt"
        val p = if (hn) HN else HW
        val l = listOfNotNull(
            if (hn) Intent(Intent.ACTION_VIEW, Uri.parse("hnt://www.honor.com/theme?remoteType=1006&resType=91")).setPackage(p) else null,
            c.packageManager.getLaunchIntentForPackage(p))
        return l.any { i -> runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
    }

    private fun png(b: Bitmap) = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    /** 192 بكسل، والرسمة ما تتعدى 176 عشان تطلع بنفس حجم أيقونات الجوال */
    private fun fit(b: Bitmap): Bitmap {
        val px = IntArray(S * S); b.getPixels(px, 0, S, 0, 0, S, S)
        var l = S; var t = S; var r = -1; var d = -1
        for (y in 0 until S) for (x in 0 until S) if (px[y * S + x] ushr 24 > 24) {
            if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > d) d = y
        }
        val m = maxOf(r - l, d - t) + 1
        if (m <= 176) return b
        val k = 176f / m; val s = S * k; val o = (S - s) / 2
        return Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(b, null, RectF(o, o, o + s, o + s), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
    }

    private fun ZipOutputStream.raw(n: String, d: ByteArray) {
        putNextEntry(ZipEntry(n).apply { method = ZipEntry.STORED; size = d.size.toLong(); compressedSize = size; crc = CRC32().also { it.update(d) }.value })
        write(d); closeEntry()
    }
    private fun ZipOutputStream.dir(n: String) { putNextEntry(ZipEntry(n)); closeEntry() }
    private fun ZipOutputStream.add(n: String, d: ByteArray) { putNextEntry(ZipEntry(n)); write(d); closeEntry() }
    private fun zip(f: ZipOutputStream.() -> Unit) = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { it.f() } }.toByteArray()

    private fun preview(l: List<Pair<App, Bitmap>>): ByteArray {
        val w = 720; val h = 1560
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF2540E0.toInt(), 0xFF0E1A5C.toInt(), Shader.TileMode.CLAMP) })
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        l.take(24).forEachIndexed { i, (_, ic) ->
            val x = 40f + (3 - i % 4) * 166; val y = 150f + (i / 4) * 210
            c.drawBitmap(ic, null, RectF(x, y, x + 142, y + 142), p)
        }
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
    }

    /** يكتب ملف السمة ويرجّع اسمها. يشتغل في الخلفية */
    fun write(c: Context, apps: List<App>, icons: Map<String, Bitmap>, use: Set<String>): String {
        val ext = kind(c) ?: "hnt"
        // كل التطبيقات تدخل الملف: اللي ما له بديل يبقى بأيقونته بس بزوايا دائرية مثل الباقي
        val l = apps.sortedBy { if (it.id in use) 0 else 1 }.mapNotNull { a -> icons[a.id]?.let { a to fit(it) } }
        if (l.none { it.first.id in use }) throw ImportError("ما فيه أيقونات متغيّرة. أضف ملف أيقونات أول")
        // نكمل من أعلى رقم موجود، حتى لو انحذف التطبيق وتركّب من جديد، عشان ما يتكرر الاسم في السمات
        val tree = treeUri(c)
        val canDir = tree != null || allowed(c)
        val names = if (tree != null) listed(c, tree, ext).map { it.second } else if (allowed(c)) File(sd, dirRel(ext)).list()?.toList().orEmpty() else emptyList()
        val old = names.mapNotNull { Regex("Ayqunati_(\\d+)\\..*").matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0
        val n = maxOf(old, Engine.prefs.getInt("theme", 0)) + 1
        val title = "أيقوناتي $n"
        val clear = png(Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888))
        val done = HashSet<String>()
        var calendar = false
        val inner = zip {
            fun put(name: String, d: ByteArray) { if (done.add(name)) raw(name, d) }
            // القالب: أي تطبيق تركّبه بعدين يدوّر هونر زواياه لحاله
            put("icon_mask.png", png(Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888).also { m ->
                Canvas(m).apply { translate(8f, 8f); drawPath(Shape.path(176), Paint(Paint.ANTI_ALIAS_FLAG)) } }))
            val many = l.groupingBy { it.first.pkg }.eachCount()
            for ((a, b) in l) {
                // الساعة والتقويم متحركة: ما نلمسها إلا إذا لها بديل
                if (a.id !in use && (a.pkg.endsWith("clock") || a.pkg.endsWith("clockpackage") || a.pkg.endsWith(".calendar"))) continue
                val d = png(b)
                put(a.pkg + ".png", d)
                // تطبيق له أكثر من أيقونة (مثل الهاتف والأسماء): كل وحدة باسمها
                val own = runCatching { c.packageManager.getActivityInfo(a.comp, 0).let { it.icon != 0 && it.icon != it.applicationInfo.icon } }.getOrDefault(false)
                if (own || many[a.pkg]!! > 1) put(a.comp.className + ".png", d)
                // الساعة والتقويم أيقوناتهم متحركة في هونر: نخلي أيقونتك هي الخلفية ونخفي العقارب والتاريخ
                if (a.pkg.endsWith(".deskclock")) {
                    if (done.add("dyn")) dir("dynamic_icons/")
                    val p = "dynamic_icons/${a.pkg}/"
                    if (done.add(p)) {
                        dir(p); raw(p + "ic_deskclock_background.png", d)
                        for (x in listOf("dial", "hour", "minute", "second")) raw(p + "ic_deskclock_$x.png", clear)
                    }
                }
                if (a.pkg in listOf("com.hihonor.calendar", "com.huawei.calendar", "com.android.calendar")) {
                    calendar = true
                    if (done.add("dyn")) dir("dynamic_icons/")
                    val p = "dynamic_icons/com.android.calendar/"
                    if (done.add(p)) { dir(p); raw(p + "ic_calendar_background.png", d) }
                    put("ic_calendar_background.png", d)
                }
            }
        }
        val pic = preview(l)
        val about = """<?xml version="1.0" encoding="UTF-8"?><HwTheme>
<title>$title</title>
<title-cn>$title</title-cn>
<author>Abu Nawaf</author>
<designer>Abu Nawaf</designer>
<version>12</version>
<font>Default</font>
<font-cn>Default</font-cn>
</HwTheme>
"""
        val out = zip {
            dir("preview/")
            add("description.xml", about.toByteArray())
            for (x in listOf("preview_icons_0", "icon_small", "cover", "preview_unlock_0")) add("preview/$x.jpg", pic)
            raw("icons", inner)
            if (calendar) {
                val x = """<?xml version="1.0" encoding="UTF-8"?><resources>
    <color name="calendar_dynamic_date">#00000000</color>
    <color name="calendar_dynamic">#00000000</color>
    <color name="calendar_dynamic_shadow">#00000000</color>
</resources>
""".toByteArray()
                add(if (ext == "hnt") "com.hihonor.android.launcher" else "com.huawei.android.launcher", zip { add("theme.xml", x); dir("night/"); add("night/theme.xml", x) })
            }
        }
        val file = "Ayqunati_$n.$ext"
        if (tree != null) safSave(c, tree, ext, file, out)
        else if (!canDir) saveDownloads(c, file, out)
        else {
            val dir = File(sd, dirRel(ext)).apply { mkdirs() }
            val tmp = File(dir, ".ayqunati.tmp")
            tmp.writeBytes(out)
            val f = File(dir, file)
            if (!tmp.renameTo(f)) { tmp.copyTo(f, true); tmp.delete() }
            // نخلي آخر نسختين بس، عشان ما تتكدّس عندك
            dir.listFiles()?.forEach { x -> Regex("Ayqunati_(\\d+)\\.$ext").matchEntire(x.name)?.let { if (it.groupValues[1].toInt() < n - 1) x.delete() } }
        }
        Engine.prefs.edit().putInt("theme", n).apply()
        return title
    }

    /** ما عندنا إذن للمجلد؟ نحفظ الملف في التنزيلات، وما يحتاج إذن */
    private fun saveDownloads(c: Context, name: String, data: ByteArray) {
        val cr = c.contentResolver
        val v = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw ImportError("ما قدرت أحفظ ملف السمة في التنزيلات")
        cr.openOutputStream(uri)?.use { it.write(data) } ?: throw ImportError("ما قدرت أحفظ ملف السمة في التنزيلات")
        cr.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
    }

    private fun dirRel(ext: String) = if (ext == "hnt") "Honor/Themes" else "Huawei/Themes"

    /** المجلد اللي اختاره المستخدم من الجوال (بدون إذن الوصول لكل الملفات) */
    fun treeUri(c: Context): Uri? {
        val s = c.getSharedPreferences("honor", 0).getString("tree", null) ?: return null
        val u = Uri.parse(s)
        return u.takeIf { x -> c.contentResolver.persistedUriPermissions.any { it.uri == x && it.isWritePermission } }
    }

    /** نقدر نكتب؟ إما إذن كامل أو مجلد مختار */
    fun ready(c: Context) = allowed(c) || treeUri(c) != null

    /** نافذة اختيار المجلد */
    fun pickIntent() = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)

    fun saveTree(c: Context, u: Uri) {
        c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        c.getSharedPreferences("honor", 0).edit().putString("tree", u.toString()).apply()
    }

    private fun children(c: Context, tree: Uri, parent: String): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        c.contentResolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent),
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            while (it.moveToNext()) out += it.getString(0) to it.getString(1)
        }
        return out
    }

    /** ملفات مجلد السمات: (معرّف، اسم) */
    private fun listed(c: Context, tree: Uri, ext: String): List<Pair<String, String>> {
        val id = docDir(c, tree, ext, false) ?: return emptyList()
        return children(c, tree, id)
    }

    /** يرجّع معرّف مجلد السمات، ويعمله لو ما هو موجود إذا طلبنا */
    private fun docDir(c: Context, tree: Uri, ext: String, create: Boolean): String? {
        var id = DocumentsContract.getTreeDocumentId(tree)
        for (part in dirRel(ext).split("/")) {
            id = children(c, tree, id).firstOrNull { it.second == part }?.first ?: run {
                if (!create) return null
                DocumentsContract.createDocument(c.contentResolver, DocumentsContract.buildDocumentUriUsingTree(tree, id),
                    DocumentsContract.Document.MIME_TYPE_DIR, part)?.let { DocumentsContract.getDocumentId(it) } ?: return null
            }
        }
        return id
    }

    private fun safSave(c: Context, tree: Uri, ext: String, file: String, data: ByteArray) {
        val cr = c.contentResolver
        val dir = docDir(c, tree, ext, true) ?: throw ImportError("ما قدرت أفتح مجلد السمات. اختر الذاكرة الداخلية من جديد")
        val doc = DocumentsContract.createDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, dir), "application/octet-stream", file)
            ?: throw ImportError("ما قدرت أكتب ملف السمة")
        cr.openOutputStream(doc)?.use { it.write(data) } ?: throw ImportError("ما قدرت أكتب ملف السمة")
        val n = Regex("Ayqunati_(\\d+)\\.$ext").matchEntire(file)?.groupValues?.get(1)?.toIntOrNull() ?: return
        // نخلي آخر نسختين بس
        children(c, tree, dir).forEach { (id, name) ->
            Regex("Ayqunati_(\\d+)\\.$ext").matchEntire(name)?.let {
                if (it.groupValues[1].toInt() < n - 1) DocumentsContract.deleteDocument(cr, DocumentsContract.buildDocumentUriUsingTree(tree, id))
            }
        }
    }
}
