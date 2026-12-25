package com.abunawaf.samaati

import android.content.Context
import java.io.File

/** سجل الشحن في ملف داخل التطبيق، آخر 60 يوم */
object Store {
    private var list: ArrayList<Sample>? = null
    private const val KEEP = 60 * 24 * 3600_000L
    private fun file(c: Context) = File(c.filesDir, "log.csv")
    @Synchronized fun all(c: Context): List<Sample> = ArrayList(list ?: ArrayList(runCatching { file(c).readLines().mapNotNull(Sample::of) }.getOrDefault(emptyList())).also { list = it })

    @Synchronized fun add(c: Context, p: Pods, at: Long = System.currentTimeMillis()) {
        if (p.empty) return
        val s = if (p.isSingle) Sample(at, p.single, p.single, null, true) else Sample(at, p.left, p.right, p.case, !p.inCase)
        val last = all(c).lastOrNull()
        if (last != null && last.copy(at = at) == s && at - last.at < 10 * 60_000) return
        put(c, s)
    }
    @Synchronized fun put(c: Context, s: Sample) {
        all(c); val l = list!!
        l += s
        runCatching {
            if (l.size > 200 && l[0].at < s.at - KEEP - 5 * 24 * 3600_000L) { l.removeAll { it.at < s.at - KEEP }; file(c).writeText(l.joinToString("\n", postfix = "\n") { it.line() }) }
            else file(c).appendText(s.line() + "\n")
        }
    }
    @Synchronized fun clear(c: Context) { list = ArrayList(); file(c).delete() }

    /** آخر حالة: للويدجت، ولأول ما ينفتح التطبيق */
    fun save(p: Pods, title: String) {
        fun n(v: Int?) = v ?: -1
        val ch = (if (p.leftCharging) 1 else 0) or (if (p.rightCharging) 2 else 0) or (if (p.caseCharging) 4 else 0)
        State.prefs.edit().putString("last", "${n(p.left)},${n(p.right)},${n(p.case)},${n(p.single)},$ch,${if (p.isSingle) 1 else 0}").putString("lastName", title).putLong("lastAt", System.currentTimeMillis()).apply()
    }
    fun last(): Pods? = runCatching {
        val a = State.prefs.getString("last", null)!!.split(",").map { it.toInt() }
        fun v(i: Int) = a[i].takeIf { it >= 0 }
        Pods(State.prefs.getString("lastName", null) ?: "سماعة", v(0), v(1), v(2), a[4] and 1 > 0, a[4] and 2 > 0, a[4] and 4 > 0, v(3), a[5] == 1)
    }.getOrNull()
    val lastAt get() = State.prefs.getLong("lastAt", 0)
}
