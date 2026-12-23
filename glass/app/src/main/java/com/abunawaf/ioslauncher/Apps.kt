package com.abunawaf.ioslauncher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.View
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.text.Collator
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

class App(val id: String, val label: String, val comp: ComponentName, val user: UserHandle, val kind: String?, val system: Boolean)

/** تطبيقات الجوال الحقيقية وأيقوناتها */
object Apps {
    var list by mutableStateOf<List<App>>(emptyList())
    var byId by mutableStateOf<Map<String, App>>(emptyMap())
    class Art(val img: ImageBitmap, val glass: Boolean, val style: String)
    val icons = mutableStateMapOf<String, Art>()

    private const val S = 216
    private val main = Handler(Looper.getMainLooper())
    private val work = Handler(HandlerThread("apps").apply { start() }.looper)
    private var started = false
    private lateinit var ctx: Context
    private lateinit var la: LauncherApps
    private lateinit var um: UserManager

    fun start(c: Context) {
        if (started) return
        started = true
        ctx = c.applicationContext
        la = ctx.getSystemService(LauncherApps::class.java)
        um = ctx.getSystemService(UserManager::class.java)
        la.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(p: String, u: UserHandle) = reload(p)
            override fun onPackageAdded(p: String, u: UserHandle) = reload(p)
            override fun onPackageChanged(p: String, u: UserHandle) = reload(p)
            override fun onPackagesAvailable(p: Array<out String>, u: UserHandle, r: Boolean) = reload(null)
            override fun onPackagesUnavailable(p: Array<out String>, u: UserHandle, r: Boolean) = reload(null)
        }, main)
        reload(null)
    }

    /** تغيّر شكل الأيقونات: نعيد رسمها */
    fun restyle() { work.removeCallbacksAndMessages(null); reload(null) }

    private fun reload(changed: String?) {
        work.post {
            var style = Prefs.iconStyle
            val pack = if (style == "pack") IconPack.load(ctx, Prefs.pack) else null
            if (style == "pack" && pack == null) { // الحزمة انحذفت: نرجع للأيقونات الحقيقية
                style = "own"
                main.post { if (Prefs.iconStyle == "pack") { Prefs.iconStyle = "own"; Prefs.save() } }
            }
            val roles = Kinds(ctx)
            val infos = ArrayList<Pair<App, android.content.pm.LauncherActivityInfo>>()
            for (u in la.profiles) runCatching {
                val n = um.getSerialNumberForUser(u)
                for (i in la.getActivityList(null, u)) {
                    if (i.componentName.packageName == ctx.packageName) continue
                    val sys = i.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
                    infos += App("${i.componentName.flattenToString()}#$n", i.label.toString(), i.componentName, u, roles.of(i.componentName), sys) to i
                }
            }
            val col = Collator.getInstance()
            infos.sortWith { a, b -> col.compare(a.first.label, b.first.label) }
            val l = infos.map { it.first }
            main.post {
                if (l.isNotEmpty()) {
                    list = l
                    byId = l.associateBy { it.id }
                    if (!Prefs.ready) firstLayout(l)
                }
            }
            val first = Prefs.dock.toList() + Prefs.home.toList()
            for ((a, i) in infos.sortedBy { if (it.first.id in first) 0 else 1 }) {
                val mine = customFile(a.id).takeIf { it.exists() }
                val key = if (mine != null) "mine:${mine.lastModified()}" else pack?.key ?: style
                if (icons[a.id]?.style == key && a.comp.packageName != changed) continue
                runCatching {
                    val own = mine?.let { BitmapFactory.decodeFile(it.path) }
                    val fromPack = if (own == null) pack?.icon(a.comp, roles.same(a.kind))?.let { packed(it) } else null
                    val b = own ?: fromPack ?: render(a, i.getIcon(480), if (pack != null) "own" else style)
                    val art = Art(b.asImageBitmap().also { it.prepareToDraw() }, own == null && style == "glass", key)
                    main.post { if (Prefs.iconStyle == style) icons[a.id] = art }
                }
            }
        }
    }

    // ---------- أيقونة يختارها المستخدم لتطبيق معيّن ----------
    private fun customFile(id: String) = File(File(ctx.filesDir, "icons"), id.replace(Regex("[^A-Za-z0-9.]"), "_") + ".png")

    fun hasCustom(a: App) = icons[a.id]?.style?.startsWith("mine:") == true

    fun setCustom(a: App, u: Uri) {
        work.post {
            val ok = runCatching {
                val raw = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, u)) { d, info, _ ->
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val k = minOf(info.size.width, info.size.height) / RAW.toFloat()
                    if (k > 1) d.setTargetSize((info.size.width / k).toInt().coerceIn(1, 8 * RAW), (info.size.height / k).toInt().coerceIn(1, 8 * RAW))
                }
                // نوسّط الصورة في مربّع: الشعار الشفاف كامل، والصورة العادية نقصّها من النص
                val sq = Bitmap.createBitmap(RAW, RAW, Bitmap.Config.ARGB_8888)
                val k = if (raw.hasAlpha()) RAW / maxOf(raw.width, raw.height).toFloat() else RAW / minOf(raw.width, raw.height).toFloat()
                val w = raw.width * k; val h = raw.height * k
                Canvas(sq).drawBitmap(raw, null, android.graphics.RectF((RAW - w) / 2, (RAW - h) / 2, (RAW + w) / 2, (RAW + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
                val f = customFile(a.id); f.parentFile!!.mkdirs()
                val t = File(f.path + ".tmp")
                t.outputStream().use { fit(sq)!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
                check(t.renameTo(f))
            }.isSuccess
            main.post { if (ok) reload(null) else Toast.makeText(ctx, R.string.bad_image, Toast.LENGTH_LONG).show() }
        }
    }

    fun clearCustom(a: App) { work.post { customFile(a.id).delete(); main.post { reload(null) } } }

    /** أول ترتيب للشاشة الرئيسية من تطبيقات الجوال نفسه */
    private fun firstLayout(l: List<App>) {
        fun kind(k: String) = l.firstOrNull { it.kind == k }
        fun pkg(p: String) = l.firstOrNull { it.comp.packageName == p }
        val dock = listOf("phone", "msg", "web", "cam").mapNotNull { kind(it) }
        val out = LinkedHashSet<App>()
        listOf("photos", "cal", "clock", "set").forEach { k -> kind(k)?.let { out += it } }
        listOf(
            "com.whatsapp", "com.whatsapp.w4b", "com.snapchat.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
            "com.google.android.youtube", "com.instagram.android", "com.twitter.android", "org.telegram.messenger", "com.facebook.katana"
        ).forEach { p -> pkg(p)?.let { out += it } }
        listOf("maps", "store", "files", "note", "calc", "mail", "music", "cont", "rec", "salati", "taq", "pdf", "wid", "fahs", "clean")
            .forEach { k -> kind(k)?.let { out += it } }
        l.filter { !it.system }.forEach { out += it }
        out.removeAll(dock.toSet())
        Prefs.dock.clear(); Prefs.dock.addAll(dock.map { it.id })
        Prefs.home.clear(); Prefs.home.addAll(out.take(PAGE1 + PAGE).map { it.id })
        Prefs.ready = true
        Prefs.save()
    }

    fun open(a: App, v: View, r: Rect?) {
        try {
            val o = if (r != null) ActivityOptions.makeScaleUpAnimation(v, r.left, r.top, r.width(), r.height()) else null
            la.startMainActivity(a.comp, a.user, r, o?.toBundle())
            Prefs.opened(a.id)
        } catch (e: Exception) {
            Toast.makeText(ctx, R.string.cant_open, Toast.LENGTH_SHORT).show()
        }
    }

    fun info(a: App) { runCatching { la.startAppDetailsActivity(a.comp, a.user, null, null) } }

    fun uninstall(c: Context, a: App) {
        runCatching {
            c.startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.comp.packageName, null)).putExtra(Intent.EXTRA_USER, a.user))
        }
    }

    // ---------- رسم الأيقونة ----------
    private val shape: Path = Path().apply {
        val c = S / 2f
        val r = c - 1.5f
        for (i in 0..120) {
            val t = 2 * Math.PI * i / 120
            val x = c + r * abs(cos(t)).pow(2 / 5.0).toFloat() * sign(cos(t)).toFloat()
            val y = c + r * abs(sin(t)).pow(2 / 5.0).toFloat() * sign(sin(t)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun asset(n: String): Bitmap? = runCatching { ctx.assets.open("icons/$n.webp").use { BitmapFactory.decodeStream(it) } }.getOrNull()

    private fun render(a: App, d: Drawable, style: String): Bitmap {
        val glass = style == "glass"
        if (style != "own") a.kind?.let { k -> asset(if (glass) "$k-g" else k)?.let { return it } }
        val out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        if (glass) {
            if (d is AdaptiveIconDrawable) {
                val e = S * 5 / 24
                val mono = if (Build.VERSION.SDK_INT >= 33) d.monochrome else null
                val f = (mono ?: d.foreground)?.mutate()
                if (mono != null) f?.setTint(-1)
                f?.setBounds(-e, -e, S + e, S + e)
                f?.draw(cv)
            } else place(cv, d, S * 17 / 100)
            return out
        }
        if (d is AdaptiveIconDrawable) {
            cv.drawColor(-1)
            val e = S / 4
            listOf(d.background, d.foreground).forEach { it?.setBounds(-e, -e, S + e, S + e); it?.draw(cv) }
        } else old(cv, d)
        // قصّة وحدة لكل الأيقونات، بحافة نظيفة وبدون لمعة تغيّر ألوان التطبيق
        val mask = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        Canvas(mask).drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG))
        cv.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        val s = S.toFloat()
        cv.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE; strokeWidth = 2f
            shader = LinearGradient(0f, 0f, s * .5f, s, 0x8CFFFFFF.toInt(), 0x1FFFFFFF, Shader.TileMode.CLAMP)
        })
        return out
    }

    private const val RAW = 324

    private fun packed(d: Drawable): Bitmap? {
        val raw = Bitmap.createBitmap(RAW, RAW, Bitmap.Config.ARGB_8888)
        val e = if (d is AdaptiveIconDrawable) RAW / 4 else 0
        val cv = Canvas(raw)
        if (d is AdaptiveIconDrawable) listOf(d.background, d.foreground).forEach { it?.setBounds(-e, -e, RAW + e, RAW + e); it?.draw(cv) }
        else { d.setBounds(0, 0, RAW, RAW); d.draw(cv) }
        return fit(raw)
    }

    /** نوحّد الحجم: نشيل الفراغ الشفاف حول الأيقونة، ولو كانت مربّع كامل نقصّها بنفس قصّة باقي الأيقونات */
    private fun fit(raw: Bitmap): Bitmap? {
        val px = IntArray(RAW * RAW); raw.getPixels(px, 0, RAW, 0, 0, RAW, RAW)
        var l = RAW; var t = RAW; var r = -1; var b = -1; var n = 0
        for (y in 0 until RAW) for (x in 0 until RAW) if (px[y * RAW + x] ushr 24 > 200) {
            n++; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y
        }
        if (r < 0) return null
        val w = r - l + 1; val h = b - t + 1
        val box = w > RAW * .6f && w / h.toFloat() in .92f..1.08f
        val out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        cv.drawBitmap(raw, if (box) Rect(l, t, r + 1, b + 1) else null, android.graphics.RectF(1f, 1f, S - 1f, S - 1f), p)
        if (box && n > w * h * .985f) {
            val mask = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
            Canvas(mask).drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG))
            cv.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        }
        return out
    }

    /** الأيقونات القديمة: لو هي مربّع جاهز نعبّي فيه القصّة كاملة، ولو شعار نوسّطه على أبيض بحجم ثابت */
    private fun old(cv: Canvas, d: Drawable) {
        val raw = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, S, S); d.draw(Canvas(raw))
        val px = IntArray(S * S); raw.getPixels(px, 0, S, 0, 0, S, S)
        var l = S; var t = S; var r = -1; var b = -1; var n = 0
        for (y in 0 until S) for (x in 0 until S) if (px[y * S + x] ushr 24 > 200) {
            n++; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y
        }
        val w = r - l + 1; val h = b - t + 1
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        if (r < 0) { cv.drawColor(-1); return }
        if (w > S * .6f && w / h.toFloat() in .92f..1.08f && n > w * h * .86f) {
            cv.drawColor(px[(t + h / 20 + 1) * S + l + w / 2] or (255 shl 24))
            val o = S * 3 / 100
            cv.drawBitmap(raw, Rect(l, t, r + 1, b + 1), Rect(-o, -o, S + o, S + o), p)
        } else {
            cv.drawColor(-1)
            val k = S * .7f / maxOf(w, h)
            val x = (S - w * k) / 2; val y = (S - h * k) / 2
            cv.drawBitmap(raw, Rect(l, t, r + 1, b + 1), android.graphics.RectF(x, y, x + w * k, y + h * k), p)
        }
    }

    private fun place(cv: Canvas, d: Drawable, m: Int) { d.setBounds(m, m, S - m, S - m); d.draw(cv) }
}

/** وش وظيفة كل تطبيق، عشان ياخذ أيقونته من الطقم */
private class Kinds(c: Context) {
    private val m = LinkedHashMap<String, String>()

    init {
        fun put(k: String, vararg p: String) = p.forEach { m[it] = k }
        put("photos", "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery", "com.huawei.photos", "com.android.gallery3d", "com.coloros.gallery3d", "com.oneplus.gallery", "com.vivo.gallery", "com.hihonor.photos")
        put("maps", "com.google.android.apps.maps")
        put("cal", "com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar", "com.huawei.calendar", "com.xiaomi.calendar", "com.hihonor.calendar", "com.coloros.calendar")
        put("clock", "com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock", "com.huawei.deskclock", "com.coloros.alarmclock", "com.hihonor.deskclock", "com.oneplus.deskclock")
        put("files", "com.google.android.apps.nbu.files", "com.sec.android.app.myfiles", "com.google.android.documentsui", "com.android.documentsui", "com.mi.android.globalFileexplorer", "com.huawei.filemanager", "com.huawei.hidisk", "com.coloros.filemanager", "com.hihonor.filemanager", "com.android.fileexplorer")
        put("set", "com.android.settings")
        put("calc", "com.google.android.calculator", "com.sec.android.app.popupcalculator", "com.miui.calculator", "com.android.calculator2", "com.huawei.calculator", "com.coloros.calculator", "com.hihonor.calculator")
        put("note", "com.google.android.keep", "com.samsung.android.app.notes", "com.miui.notes", "com.huawei.notepad", "com.example.android.notepad", "com.coloros.note", "com.hihonor.notepad")
        put("music", "com.sec.android.app.music", "com.miui.player", "com.huawei.music", "com.android.mediacenter", "com.hihonor.music")
        put("mail", "com.google.android.gm", "com.samsung.android.email.provider", "com.android.email", "com.huawei.email")
        put("store", "com.android.vending", "com.sec.android.app.samsungapps", "com.huawei.appmarket", "com.xiaomi.mipicks", "com.hihonor.appmarket")
        put("cont", "com.google.android.contacts", "com.samsung.android.app.contacts", "com.android.contacts", "com.huawei.contacts", "com.hihonor.contacts")
        put("rec", "com.google.android.apps.recorder", "com.sec.android.app.voicenote", "com.android.soundrecorder", "com.huawei.soundrecorder", "com.coloros.soundrecorder")
        put("phone", "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer")
        put("msg", "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.android.messaging")
        put("cam", "com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera", "com.android.camera2", "com.huawei.camera", "com.oplus.camera", "com.hihonor.camera")
        put("salati", "sa.abunawaf.salati", "com.abunawaf.salati"); put("taq", "sa.abunawaf.taqweemi"); put("pdf", "sa.abunawaf.pdf")
        put("wid", "sa.abunawaf.widgety"); put("fahs", "sa.abunawaf.fahs"); put("clean", "sa.abunawaf.monadhif")
        val pm = c.packageManager
        fun def(k: String, p: String?) { if (p != null && p != "android" && m[p] == null) m[p] = k }
        runCatching { def("phone", c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage) }
        runCatching { def("msg", Telephony.Sms.getDefaultSmsPackage(c)) }
        runCatching { def("web", pm.resolveActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE), 0x10000)?.activityInfo?.packageName) }
        runCatching { def("cam", pm.resolveActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), 0x10000)?.activityInfo?.packageName) }
        runCatching { def("set", pm.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName) }
        if (m.values.none { it == "web" }) m["com.android.chrome"] = "web"
    }

    /** تطبيقات بنفس الوظيفة، للحزم اللي ما ذكرت تطبيق جوالك بالاسم */
    fun same(k: String?): List<String> = if (k !in listOf("phone", "msg", "cam", "cal", "clock", "set", "calc", "cont", "rec")) emptyList() else m.filterValues { it == k }.keys.toList()

    fun of(c: ComponentName): String? {
        val k = m[c.packageName] ?: return null
        val n = c.className.lowercase()
        if ((k == "cont" || k == "phone") && ("dial" in n || "twelvekey" in n)) return "phone"
        if (k == "phone" && ("people" in n || "contacts.activities" in n)) return "cont"
        return k
    }
}
