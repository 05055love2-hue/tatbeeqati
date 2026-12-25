package com.abunawaf.icons

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

/** شاشة رئيسية بسيطة تعرض كل التطبيقات بالأيقونات الجديدة */
class HomeActivity : Activity() {
    private lateinit var pager: ViewPager2
    private lateinit var dots: LinearLayout
    private lateinit var dock: LinearLayout
    private var rows = 0
    private var pages: List<List<App>> = emptyList()
    private val tell = { show() }

    private val pagesA = object : RecyclerView.Adapter<Holder>() {
        override fun getItemCount() = pages.size
        override fun onCreateViewHolder(p: ViewGroup, t: Int) = Holder(col().apply { layoutParams = RecyclerView.LayoutParams(MP, MP) })
        override fun onBindViewHolder(h: Holder, i: Int) {
            val box = h.itemView as LinearLayout
            box.removeAllViews()
            val l = pages[i]
            for (r in 0 until rows) box.addView(row {
                gravity = Gravity.TOP
                for (c in 0 until 4) { val a = l.getOrNull(r * 4 + c); addView(if (a == null) View(context) else cell(a, true), lp(0, WC, 1f)) }
            }, lp(MP, 0, 1f))
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        pager = ViewPager2(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; adapter = pagesA }
        dots = row { gravity = Gravity.CENTER }
        dock = row { background = box(0x40FFFFFF, 28); setPadding(dp(6), dp(4), dp(6), dp(4)) }
        val search = text("ابحث عن تطبيق", 15f, Color.WHITE).apply {
            background = box(0x73101828, 18, true); gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(dp(14), dp(11), dp(14), dp(11)); setShadowLayer(6f, 0f, 1f, 0x90000000.toInt()); setOnClickListener { find() }
        }
        val root = col {
            addView(search, gap(18, 10, 18, 6))
            addView(pager, LinearLayout.LayoutParams(MP, 0, 1f).apply { setMargins(dp(8), 0, dp(8), 0) })
            addView(dots, gap(0, 4, 0, 10))
            addView(dock, gap(12, 0, 12, 10))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, i -> val s = i.getInsets(WindowInsetsCompat.Type.systemBars()); v.setPadding(0, s.top, 0, s.bottom); i }
        pager.addOnLayoutChangeListener { _, _, t, _, bt, _, _, _, _ ->
            val n = ((bt - t) / dp(98)).coerceIn(3, 7)
            if (n != rows) { rows = n; pager.post { show() } }
        }
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() { override fun onPageSelected(p: Int) = dotsAt(p) })
        setContentView(root)
        Engine.listeners += tell
        show()
    }

    override fun onDestroy() { Engine.listeners -= tell; super.onDestroy() }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); pager.setCurrentItem(0, true) }
    @Deprecated("") override fun onBackPressed() { if (pager.currentItem > 0) pager.setCurrentItem(0, true) }

    private fun dockIds(): List<String> {
        if (Engine.prefs.contains("dock") || Engine.apps.isEmpty()) return Engine.ids("dock")
        val l = listOf("phone", "messages", "browser", "camera").mapNotNull { k ->
            Engine.apps.firstOrNull { k in Names.of(it.pkg, "") }
        }.map { it.id }.distinct()
        Engine.saveIds("dock", l)
        return l
    }

    private fun show() {
        if (rows == 0) return
        val d = dockIds()
        val by = Engine.apps.associateBy { it.id }
        val top = Engine.ids("top").mapNotNull { by[it] }
        val rest = (top + Engine.apps).distinctBy { it.id }.filter { it.id !in d }
        pages = rest.chunked(rows * 4)
        val at = pager.currentItem
        pagesA.notifyDataSetChanged()
        dock.removeAllViews()
        d.mapNotNull { by[it] }.forEach { dock.addView(cell(it, false), lp(0, WC, 1f)) }
        dock.visibility = if (dock.childCount == 0) View.GONE else View.VISIBLE
        dotsAt(at.coerceAtMost(maxOf(0, pages.size - 1)))
    }

    private fun dotsAt(p: Int) {
        dots.removeAllViews()
        for (i in pages.indices) dots.addView(View(this).apply { background = box(if (i == p) Color.WHITE else 0x66FFFFFF, 4) }, gap(4, 0, 4, 0, dp(7), dp(7)))
    }

    private fun cell(a: App, name: Boolean) = Cell(this, 60, Color.WHITE, true).apply {
        this.name.text = a.label; if (!name) this.name.visibility = View.GONE
        img.setImageBitmap(Engine.icons[a.id]); img.contentDescription = a.label
        setOnClickListener { Engine.open(a) }
        setOnLongClickListener { menu(a); true }
    }

    private fun menu(a: App) = sheet { s ->
        val d = Engine.ids("dock")
        addView(text(a.label, 20f, INK, true), gap(0, 0, 0, 14))
        fun b(t: String, main: Boolean = false, f: () -> Unit) = addView(button(t, main) { s.dismiss(); f() }, gap(0, 0, 0, 8))
        b("غيّر الأيقونة", true) { startActivity(Intent(this@HomeActivity, MainActivity::class.java).putExtra("edit", a.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        if (a.id in d) b("شيله من الشريط اللي تحت") { Engine.saveIds("dock", d - a.id); show() }
        else {
            if (d.size < 4) b("حطه في الشريط اللي تحت") { Engine.saveIds("dock", d + a.id); show() }
            b("قدّمه أول الشاشة") { Engine.saveIds("top", listOf(a.id) + (Engine.ids("top") - a.id)); show() }
        }
        b("معلومات التطبيق") { Engine.info(a) }
        if (a.info.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0)
            b("احذف التطبيق") { runCatching { startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.pkg, null)).putExtra(Intent.EXTRA_USER, a.user)) } }
    }

    private fun find() = sheet(true) { s ->
        val g = Grid<App>({ Cell(context, 56, INK) }) { v, a ->
            v as Cell; v.name.text = a.label; v.img.setImageBitmap(Engine.icons[a.id])
            v.setOnClickListener { s.dismiss(); Engine.open(a) }
        }
        g.data = Engine.apps
        val f = field("ابحث عن تطبيق") { q ->
            val k = Names.norm(q)
            g.data = if (k.isEmpty()) Engine.apps else Engine.apps.filter { a -> Names.of(a.pkg, a.label).any { k in it } }
        }
        addView(f, gap(0, 0, 0, 8))
        addView(grid(4, g), lp(MP, 0, 1f))
        f.requestFocus()
    }
}
