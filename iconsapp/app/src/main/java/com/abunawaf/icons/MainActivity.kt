package com.abunawaf.icons

import android.app.Activity
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** الشاشة الرئيسية للتطبيق: أضف ملف، شوف النتيجة، ركّبها */
class MainActivity : Activity() {
    private lateinit var packs: LinearLayout
    private lateinit var strip: HorizontalScrollView
    private var shown = "-"
    private lateinit var state: TextView
    private lateinit var apply: TextView
    private lateinit var update: TextView
    private lateinit var hintBox: View
    private lateinit var pinBar: View
    private lateinit var spin: View
    private var pinning = false
    private var adding = false
    private var target: String? = null
    private var waitAllow = false
    private lateinit var grid: Grid<App>
    private val tell = { show() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        target = b?.getString("target")
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply { isAppearanceLightStatusBars = true; isAppearanceLightNavigationBars = true }
        packs = row()
        state = text("", 14f, SOFT)
        spin = ProgressBar(this)
        update = text("", 13f, BLUE, true).apply { setPadding(0, dp(4), 0, dp(4)); setOnClickListener { Updater.check(this@MainActivity, false) } }

        val head = col {
            setPadding(dp(18), dp(12), dp(18), 0)
            addView(row {
                addView(text("أيقوناتي", 28f, INK, true), lp(0, WC, 1f))
                addView(spin, lp(dp(24), dp(24)))
            })
            addView(row {
                addView(text("برمجة أبو نواف • نسخة ${BuildConfig.VERSION_NAME}", 13f, SOFT), lp(0, WC, 1f))
                addView(update)
            })
            hintBox = text("أضف ملف أيقونات من جوالك: ZIP، أو حزمة APK، أو صور. نوزّعها على تطبيقاتك لحالنا.", 15f, INK).apply {
                background = box(Color.WHITE, 18); setPadding(dp(16), dp(14), dp(16), dp(14))
            }
            addView(hintBox, gap(0, 14, 0, 0))
            addView(button("+ أضف ملف أيقونات", true) { pick() }, gap(0, 14, 0, 0))
            strip = HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; layoutDirection = View.LAYOUT_DIRECTION_RTL; addView(packs) }
            addView(strip, gap(0, 12, 0, 0))
            addView(state, gap(0, 12, 0, 4))
        }
        grid = Grid({ Cell(this, 58, INK) }) { v, a ->
            v as Cell
            v.name.text = a.label
            v.img.setImageBitmap(Engine.icons[a.id])
            v.img.contentDescription = a.label
            // اللي ما لقينا له أيقونة يبان أخف
            val on = Engine.pack == null || a.id in Engine.found || Engine.pack?.filter?.backs?.isNotEmpty() == true
            v.img.alpha = if (on) 1f else .45f
            v.setOnClickListener { if (pinning) pin(a) else edit(a) }
        }
        val list = grid(4, grid)
        val headA = object : RecyclerView.Adapter<Holder>() {
            override fun getItemCount() = 1
            override fun onCreateViewHolder(p: android.view.ViewGroup, t: Int) = Holder(head.apply { layoutParams = RecyclerView.LayoutParams(MP, WC) })
            override fun onBindViewHolder(h: Holder, i: Int) { h.setIsRecyclable(false) }
        }
        list.adapter = ConcatAdapter(headA, grid)
        list.setPadding(0, 0, 0, dp(110))
        (list.layoutManager as GridLayoutManager).spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(p: Int) = if (p == 0) 4 else 1
        }

        apply = button("ركّبها على جوالي", true) { how() }
        pinBar = row {
            background = box(INK, 18); setPadding(dp(16), dp(10), dp(8), dp(10))
            addView(text("اضغط أي تطبيق وينحط على شاشتك", 15f, Color.WHITE, true), lp(0, WC, 1f))
            addView(button("خلصت", true) { pinning = false; show() }.apply { minHeight = dp(40); setPadding(dp(18), dp(8), dp(18), dp(8)) })
        }
        val root = android.widget.FrameLayout(this).apply {
            setBackgroundColor(GROUND)
            addView(list, android.widget.FrameLayout.LayoutParams(MP, MP))
            for (v in listOf(apply, pinBar)) addView(v, android.widget.FrameLayout.LayoutParams(MP, WC, Gravity.BOTTOM).apply { setMargins(dp(18), 0, dp(18), dp(16)) })
        }
        apply.elevation = dp(6).toFloat(); pinBar.elevation = dp(6).toFloat()
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, i ->
            val s = i.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(0, s.top, 0, s.bottom); i
        }
        setContentView(root)
        Engine.listeners += tell
        show()
        if (b == null) shared(intent)
        Updater.auto(this)
    }

    override fun onDestroy() { Engine.listeners -= tell; super.onDestroy() }
    override fun onSaveInstanceState(b: Bundle) { super.onSaveInstanceState(b); b.putString("target", target) }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); shared(i) }
    override fun onResume() {
        super.onResume(); show()
        if (waitAllow) { waitAllow = false; if (Honor.allowed(this)) onlyIcons() }
    }

    private fun homeOn() = packageManager.getComponentEnabledSetting(ComponentName(this, HomeActivity::class.java)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    private fun isHome() = packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName

    private fun show() {
        val e = Engine
        spin.visibility = if (e.busy || adding) View.VISIBLE else View.INVISIBLE
        hintBox.visibility = if (e.metas.isEmpty()) View.VISIBLE else View.GONE
        packs.removeAllViews()
        if (e.metas.isNotEmpty()) (listOf(Packs.Meta("", "الأصلية", true)) + e.metas).forEach { m ->
            val on = m.id == e.active
            packs.addView(text(m.title, 14f, if (on) Color.WHITE else INK, true).apply {
                background = box(if (on) INK else Color.WHITE, 14, true); maxWidth = dp(190); maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnClickListener { e.setActive(m.id) }
                if (!m.installed) setOnLongClickListener { remove(m); true }
            }, gap(0, 0, 0, 0, WC).apply { marginEnd = dp(8) })
        }
        // المجموعة المختارة تكون ظاهرة دايم
        val at = e.metas.indexOfFirst { it.id == e.active } + 1
        if (e.active != shown && (at > 0 || e.active.isEmpty()) && packs.childCount > at) {
            shown = e.active
            strip.postDelayed({ packs.getChildAt(at)?.let { strip.smoothScrollTo(it.left - (strip.width - it.width) / 2, 0) } }, 120)
        }
        state.text = when {
            adding -> "نقرا الملف…"
            pinning -> ""
            e.pack == null -> "هذي أيقوناتك الحالية (${e.apps.size} تطبيق)"
            else -> "لقينا أيقونة لـ ${e.found.size} من ${e.apps.size} تطبيق. اضغط أي تطبيق وغيّر أيقونته بنفسك."
        }
        apply.visibility = if (pinning) View.GONE else View.VISIBLE
        pinBar.visibility = if (pinning) View.VISIBLE else View.GONE
        apply.text = if (isHome()) "مركّبة على جوالك ✓" else "ركّبها على جوالي"
        update.text = when (Updater.state) {
            "checking" -> "نتحقق…"; "none" -> "عندك آخر نسخة"; "fail" -> "ما قدرنا نتحقق، جرّب ثاني"
            "loading" -> "ننزّل التحديث ${Updater.percent}%"; "ready" -> "التحديث جاهز، اضغط للتركيب"; else -> "التحقق من التحديث"
        }
        grid.data = e.apps
    }

    // ---------- إضافة ----------
    private fun pick() {
        target = null
        go(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 1)
    }

    private fun go(i: Intent, code: Int) { runCatching { @Suppress("DEPRECATION") startActivityForResult(i, code) }.onFailure { toast("ما لقينا مدير ملفات في جوالك") } }

    @Deprecated("") override fun onActivityResult(code: Int, res: Int, d: Intent?) {
        if (code == 3) {
            // النتيجة ممكن توصل متأخرة (بعد ما يروح الجوال للشاشة الجديدة)، فما نفتح أي شاشة من هنا
            if (Build.VERSION.SDK_INT >= 29 && !getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)) enableHome(false)
            show(); return
        }
        if (code == 77) {
            // المجلد اللي اختاره المستخدم: نحفظه ونكمل التركيب
            if (res == RESULT_OK) d?.data?.let { u -> runCatching { Honor.saveTree(this, u) }.onFailure { toast("ما قدرت أحفظ المجلد") }; onlyIcons() }
            return
        }
        if (res != RESULT_OK || d == null) return
        val l = d.clipData?.let { c -> (0 until c.itemCount).map { c.getItemAt(it).uri } } ?: listOfNotNull(d.data)
        if (code == 1) add(l)
        if (code == 2) Engine.apps.firstOrNull { it.id == target }?.let { a -> l.firstOrNull()?.let { u -> Engine.custom(a, u) { e -> e?.let { toast(it) } } } }
    }

    private fun shared(i: Intent?) {
        i?.getStringExtra("edit")?.let { id -> i.removeExtra("edit"); Engine.apps.firstOrNull { it.id == id }?.let { edit(it) } }
        @Suppress("DEPRECATION")
        val l: List<Uri> = when (i?.action) {
            Intent.ACTION_SEND -> listOfNotNull(i.getParcelableExtra(Intent.EXTRA_STREAM))
            Intent.ACTION_SEND_MULTIPLE -> i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.filterNotNull() ?: emptyList()
            else -> return
        }
        i.action = null
        add(l)
    }

    private fun add(l: List<Uri>) {
        if (l.isEmpty() || adding) return
        adding = true; show()
        Engine.work.execute {
            val r = runCatching { Packs.add(applicationContext, l) }
            Engine.main.post {
                adding = false
                r.onSuccess { Engine.setActive(it) }.onFailure {
                    sheet { s ->
                        addView(text("ما انضاف الملف", 20f, INK, true))
                        addView(text((it as? ImportError)?.say ?: "صار خطأ غير متوقع. جرّب مرة ثانية", 16f, SOFT), gap(0, 8, 0, 18))
                        addView(button("اختر ملف ثاني", true) { s.dismiss(); pick() })
                    }
                }
                show()
            }
        }
    }

    private fun remove(m: Packs.Meta) = sheet { s ->
        addView(text("تحذف «${m.title}»؟", 20f, INK, true))
        addView(text("تنحذف من التطبيق بس. الملف الأصلي في جوالك ما ينلمس.", 15f, SOFT), gap(0, 6, 0, 18))
        addView(button("احذفها", true) {
            s.dismiss()
            Engine.work.execute { Packs.delete(applicationContext, m.id); Engine.main.post { if (Engine.active == m.id) Engine.setActive("") else Engine.rebuild() } }
        })
        addView(button("خلّها", false) { s.dismiss() }, gap(0, 8, 0, 0))
    }

    // ---------- أيقونة تطبيق واحد ----------
    private fun edit(a: App) = sheet { s ->
        gravity = Gravity.CENTER_HORIZONTAL
        val before = ImageView(context); val after = ImageView(context)
        after.setImageBitmap(Engine.icons[a.id])
        Engine.work.execute { val o = Engine.original(a); Engine.main.post { before.setImageBitmap(o) } }
        addView(text(a.label, 20f, INK, true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
        addView(row {
            gravity = Gravity.CENTER
            for ((v, t) in listOf(before to "قبل", after to "بعد")) addView(col {
                gravity = Gravity.CENTER_HORIZONTAL
                addView(v, lp(dp(84), dp(84)))
                addView(text(t, 13f, SOFT), gap(0, 6, 0, 0, WC))
            }, gap(18, 16, 18, 18, WC))
        })
        if (Engine.pack != null) addView(button("اختر من «${Engine.pack!!.title}»", true) { s.dismiss(); choose(a) })
        addView(button("اختر صورة من الجوال", false) {
            s.dismiss(); target = a.id
            go(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 2)
        }, gap(0, 8, 0, 0))
        if (Engine.pack != null && Engine.ownOf(a.id) != "O") addView(button("رجّع أيقونته الأصلية", false) { s.dismiss(); Engine.setOverride(a.id, "O") }, gap(0, 8, 0, 0))
        if (Engine.ownOf(a.id) != null) addView(button("رجّع الاختيار التلقائي", false) { s.dismiss(); Engine.setOverride(a.id, null) }, gap(0, 8, 0, 0))
        addView(button("حطه على شاشتي الحالية", false) { s.dismiss(); pin(a) }, gap(0, 8, 0, 0))
    }

    private val thumbs = LruCache<String, Bitmap>(400)

    private fun choose(a: App) {
        val p = Engine.pack ?: return
        val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        sheet(true) { s ->
            s.setOnDismissListener { pool.shutdownNow() }
            val g = Grid<String>({ Cell(context, 52, SOFT).apply { name.textSize = 10f } }) { v, n ->
                v as Cell
                v.name.text = n; v.tag = n
                val k = p.id + "|" + n
                val hit = thumbs.get(k)
                v.img.setImageBitmap(hit)
                if (hit == null) runCatching { pool.execute {
                    if (v.tag != n) return@execute
                    val b = p.load(n, 144) ?: return@execute
                    Engine.main.post { thumbs.put(k, b); if (v.tag == n) v.img.setImageBitmap(b) }
                } }
                v.setOnClickListener { s.dismiss(); Engine.setOverride(a.id, "P:${p.id}|$n") }
            }
            g.data = p.names
            addView(text("أيقونة «${a.label}»", 20f, INK, true))
            addView(field("ابحث في ${p.names.size} أيقونة") { q ->
                val k = q.trim().lowercase()
                g.data = if (k.isEmpty()) p.names else p.names.filter { k in it.lowercase() }
            }, gap(0, 12, 0, 8))
            addView(grid(5, g), lp(MP, 0, 1f))
        }
    }

    // ---------- التركيب ----------
    /** هونر وهواوي: الأيقونات بس، والشاشة ما تتغير */
    private fun onlyIcons() {
        if (!Honor.ready(this)) {
            sheet { s ->
                addView(text("نحتاج سماح مرة وحدة", 20f, INK, true))
                addView(text("اختر الذاكرة الداخلية من النافذة الجاية، واضغط «استخدام هذا المجلد». بعدها نحط ملف الأيقونات في مجلد السمات بجوالك، والشاشة ما تتغير.", 15f, SOFT), gap(0, 6, 0, 18))
                addView(button("اختر المجلد", true) {
                    s.dismiss()
                    go(Honor.pickIntent(), 77)
                })
            }
            return
        }
        adding = true; show()
        val apps = Engine.apps; val icons = HashMap(Engine.icons)
        val all = Engine.pack?.filter?.backs?.isNotEmpty() == true
        val use = if (all) apps.filter { Engine.ownOf(it.id) != "O" }.map { it.id }.toSet() else Engine.found
        Engine.work.execute {
            val r = runCatching { Honor.write(applicationContext, apps, icons, use) }
            Engine.main.post {
                adding = false; show()
                sheet { s ->
                    r.onSuccess { t ->
                        addView(text("أيقوناتك جاهزة", 20f, INK, true))
                        addView(text("باقي آخر ضغطة من عندك، لأن هونر ما يسمح إلا لك تطبّقها:", 15f, SOFT), gap(0, 6, 0, 10))
                        addView(text("١. اضغط الزر تحت، ويفتح تطبيق السمات على الأيقونات\n٢. اختر «$t»\n٣. اضغط «تطبيق»", 17f, INK, true).apply {
                            background = box(Color.WHITE, 18); setPadding(dp(16), dp(14), dp(16), dp(14)); setLineSpacing(dp(6).toFloat(), 1f)
                        }, gap(0, 0, 0, 10))
                        addView(text("ما لقيتها في القائمة؟ اقفل السمات وافتحها مرة ثانية، أو أعد تشغيل الجوال.", 14f, SOFT), gap(0, 0, 0, 16))
                        addView(button("افتح السمات", true) {
                            s.dismiss()
                            if (homeOn()) enableHome(false)     // نرجّع شاشته القديمة عشان يشوف الأيقونات عليها
                            if (!Honor.openThemes(context)) toast("افتح تطبيق السمات من جوالك، بعدها الأيقونات")
                        })
                    }.onFailure {
                        addView(text("ما قدرنا نجهّزها", 20f, INK, true))
                        addView(text((it as? ImportError)?.say ?: "ما قدرنا نحفظ الملف في مجلد السمات. تأكد إن فيه مساحة في جوالك", 16f, SOFT), gap(0, 8, 0, 18))
                        addView(button("طيب", true) { s.dismiss() })
                    }
                }
            }
        }
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) { if (code == 5 && Honor.allowed(this)) onlyIcons() }

    private fun how() = sheet { s ->
        if (isHome()) {
            addView(text("أيقوناتك مركّبة", 20f, INK, true))
            addView(text("أي تغيير تسويه هنا يطلع على شاشتك على طول.", 15f, SOFT), gap(0, 6, 0, 18))
            if (Honor.here(context)) addView(button("أبي الأيقونات بس على شاشتي القديمة", true) { s.dismiss(); onlyIcons() }, gap(0, 0, 0, 8))
            addView(button("افتح شاشتي", !Honor.here(context)) { s.dismiss(); startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) })
            addView(button("رجّع شاشتي القديمة", false) { s.dismiss(); enableHome(false); toast("رجعت شاشتك القديمة"); Engine.main.postDelayed({ show() }, 600) }, gap(0, 8, 0, 0))
            return@sheet
        }
        addView(text("كيف تبي تركّبها؟", 20f, INK, true))
        fun opt(t: String, d: String, tap: () -> Unit) = col {
            background = box(Color.WHITE, 18, true); setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(text(t, 17f, BLUE, true)); addView(text(d, 14f, SOFT), gap(0, 4, 0, 0))
            setOnClickListener { s.dismiss(); tap() }
        }
        if (Honor.here(context)) addView(opt("الأيقونات بس (الأفضل لجوالك)", "شاشتك وخلفيتك وترتيبك ما يتغير منها شي. تتبدّل الأيقونات بس، من تطبيق السمات في جوالك.") { onlyIcons() }, gap(0, 14, 0, 0))
        addView(opt(if (Honor.here(context)) "شاشة جديدة كاملة" else "كلها مرة وحدة", "نعطيك شاشة رئيسية جديدة فيها كل تطبيقاتك بالأيقونات الجديدة. ترجع لشاشتك القديمة متى ما تبي، وترتيبها ما يروح.") { becomeHome() }, gap(0, 14, 0, 0))
        addView(opt("على شاشتي الحالية", "تبقى شاشتك مثل ما هي، وتضيف التطبيقات اللي تبيها وحدة وحدة. بعض الجوالات تحط علامة صغيرة على زاوية الأيقونة.") { pinning = true; show() }, gap(0, 10, 0, 0))
    }

    private fun enableHome(on: Boolean) = packageManager.setComponentEnabledSetting(ComponentName(this, HomeActivity::class.java),
        if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)

    private fun becomeHome() {
        enableHome(true)
        // النظام يحتاج لحظة يعرف إن الشاشة الجديدة موجودة
        Engine.main.postDelayed({
            val i = if (Build.VERSION.SDK_INT >= 29) getSystemService(RoleManager::class.java).let { if (it.isRoleAvailable(RoleManager.ROLE_HOME)) it.createRequestRoleIntent(RoleManager.ROLE_HOME) else null } else null
            if (i != null) go(i, 3) else go(Intent(Settings.ACTION_HOME_SETTINGS), 4)
        }, 500)
    }

    private fun pin(a: App) { if (!Engine.pin(a)) toast("شاشة جوالك الحالية ما تسمح بالإضافة. جرّب «كلها مرة وحدة»") }
}
