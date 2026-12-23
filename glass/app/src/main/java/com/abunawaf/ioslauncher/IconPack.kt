package com.abunawaf.ioslauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

/** حزم الأيقونات اللي يثبّتها المستخدم من المتجر: نقراها من جواله، ولا فيه منها شي داخل التطبيق • برمجة أبو نواف */
object IconPack {
    class Info(val pkg: String, val label: String, val icon: Drawable?)

    class Pack(val pkg: String, val key: String, private val res: Resources, private val exact: Map<String, String>, private val byPkg: Map<String, String>) {
        /** الأيقونة لنفس الشاشة، وإلا لنفس التطبيق، وإلا لتطبيق ثاني بنفس الوظيفة (اتصال سامسونج مثل اتصال قوقل) */
        fun icon(c: ComponentName, same: List<String>): Drawable? {
            exact[c.flattenToString()]?.let { get(it) }?.let { return it }
            byPkg[c.packageName]?.let { get(it) }?.let { return it }
            for (p in same) byPkg[p]?.let { get(it) }?.let { return it }
            return null
        }

        private fun get(n: String): Drawable? = runCatching {
            var id = res.getIdentifier(n, "drawable", pkg)
            if (id == 0) id = res.getIdentifier(n, "mipmap", pkg)
            if (id == 0) null else res.getDrawableForDensity(id, 480, null)
        }.getOrNull()
    }

    private var last: Pack? = null

    fun installed(c: Context): List<Info> {
        val pm = c.packageManager
        val asks = listOf("org.adw.launcher.THEMES", "org.adw.launcher.icons.ACTION_PICK_ICON", "com.novalauncher.THEME", "com.gau.go.launcherex.theme").map { Intent(it) } +
            listOf("com.anddoes.launcher.THEME", "com.teslacoilsw.launcher.THEME").map { Intent(Intent.ACTION_MAIN).addCategory(it) }
        return asks.flatMap { runCatching { pm.queryIntentActivities(it, 0) }.getOrDefault(emptyList()) }
            .map { it.activityInfo.packageName }.distinct().filter { it != c.packageName }
            .mapNotNull { p -> runCatching { pm.getApplicationInfo(p, 0).let { Info(p, it.loadLabel(pm).toString(), it.loadIcon(pm)) } }.getOrNull() }
            .sortedBy { it.label }
    }

    fun load(c: Context, pkg: String): Pack? {
        if (pkg.isEmpty()) return null
        return runCatching {
            val key = "pack:$pkg:${c.packageManager.getPackageInfo(pkg, 0).lastUpdateTime}"
            last?.takeIf { it.key == key }?.let { return it }
            val res = c.packageManager.getResourcesForApplication(pkg)
            val exact = HashMap<String, String>(); val by = HashMap<String, String>()
            read(res, pkg) { comp, name ->
                val s = comp.substringAfter('{', "").substringBefore('}')
                val cn = ComponentName.unflattenFromString(s) ?: return@read
                exact.putIfAbsent(cn.flattenToString(), name); by.putIfAbsent(cn.packageName, name)
            }
            if (by.isEmpty()) null else Pack(pkg, key, res, exact, by).also { last = it }
        }.getOrNull()
    }

    private fun read(res: Resources, pkg: String, on: (String, String) -> Unit) {
        fun go(x: XmlPullParser) {
            var e = x.eventType
            while (e != XmlPullParser.END_DOCUMENT) {
                if (e == XmlPullParser.START_TAG && x.name == "item") {
                    val a = x.getAttributeValue(null, "component"); val d = x.getAttributeValue(null, "drawable")
                    if (a != null && !d.isNullOrEmpty()) on(a, d)
                }
                e = x.next()
            }
        }
        val id = res.getIdentifier("appfilter", "xml", pkg)
        if (id != 0) { res.getXml(id).use { go(it) }; return }
        val raw = res.getIdentifier("appfilter", "raw", pkg)
        // لو فيه خطأ في نص الملف نكتفي باللي انقرا قبله
        (if (raw != 0) res.openRawResource(raw) else res.assets.open("appfilter.xml")).use { i ->
            runCatching { go(Xml.newPullParser().apply { setInput(i, null) }) }
        }
    }
}
