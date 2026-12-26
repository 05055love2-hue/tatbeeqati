package com.abunawaf.samaati

/** تنبيهات الشحن: مرة وحدة لكل نزول أو اكتمال، ما تتكرر */
class Alerts(private val lowAt: Int = 20) {
    private val low = HashSet<String>(); private var full = false
    data class Msg(val low: Boolean, val text: String)

    fun feed(p: Pods, wantLow: Boolean, wantFull: Boolean): Msg? {
        val parts = if (p.isSingle) listOf(Triple("السماعة", p.single, false))
        else listOf(Triple("اليسار", p.left, p.leftCharging), Triple("اليمين", p.right, p.rightCharging), Triple("العلبة", p.case, p.caseCharging))
        val hit = ArrayList<String>()
        parts.forEach { (n, v, ch) ->
            if (v == null) return@forEach
            if (ch || v > lowAt + 10) low -= n
            else if (v <= lowAt && low.add(n)) hit += "$n $v%"
        }
        val done = !p.isSingle && p.inCase && p.left == 100 && p.right == 100
        val first = done && !full
        if (done) full = true else if ((p.left ?: 100) < 90 || (p.right ?: 100) < 90) full = false
        if (hit.isNotEmpty() && wantLow) return Msg(true, hit.joinToString(" • "))
        return if (first && wantFull) Msg(false, "السماعتين وصلت 100%") else null
    }
}

/** يشيل السماعة: يوقف الصوت. يرجعها: يكمل. نتأكد بقراءتين ورا بعض عشان ما يوقف بالغلط */
class EarWatch {
    enum class Do { NONE, PAUSE, PLAY }
    private var sure = -1; private var maybe = -1
    private var before = 0; private var pausedAt = 0L

    fun feed(ears: Int, now: Long, playing: Boolean): Do {
        if (ears != maybe) { maybe = ears; return Do.NONE }
        val old = sure
        if (ears == old) return Do.NONE
        sure = ears
        if (old < 0) return Do.NONE
        if (ears < old) {
            if (!playing) return Do.NONE
            before = old; pausedAt = now
            return Do.PAUSE
        }
        if (pausedAt > 0 && ears >= before) { val ok = now - pausedAt < 10 * 60_000 && !playing; pausedAt = 0; return if (ok) Do.PLAY else Do.NONE }
        return Do.NONE
    }
    fun reset() { sure = -1; maybe = -1; pausedAt = 0 }
}

/** قراءة شحن محفوظة في السجل */
data class Sample(val at: Long, val left: Int?, val right: Int?, val case: Int?, val out: Boolean) {
    fun line() = "$at,${left ?: ""},${right ?: ""},${case ?: ""},${if (out) 1 else 0}"
    companion object {
        fun of(s: String): Sample? = runCatching { val a = s.split(","); Sample(a[0].toLong(), a[1].toIntOrNull(), a[2].toIntOrNull(), a[3].toIntOrNull(), a[4] == "1") }.getOrNull()
    }
}

object Stats {
    /** كم ساعة تجلس السماعة من 100 إلى 0، من النزول الفعلي وهي برا العلبة. null: القراءات ما تكفي */
    fun life(l: List<Sample>): Double? {
        var min = 0.0; var pct = 0
        l.zipWithNext { a, b ->
            val dt = (b.at - a.at) / 60_000.0
            if (a.out && b.out && dt > 0 && dt <= 90) for ((x, y) in listOf(a.left to b.left, a.right to b.right))
                if (x != null && y != null && y <= x) { min += dt; pct += x - y }
        }
        return if (pct >= 40) min * 100 / pct / 60 else null
    }
}

/** رجّع السماعة في العلبة والمقطع شغّال: نكمله إذا طلّعها. لو شغّل شي بنفسه بينهم، أو طوّل، ما نتدخل */
class Resume(private val limit: Long = 10 * 60_000L) {
    private var at = -1L
    val waiting get() = at >= 0
    fun gone(now: Long, wasPlaying: Boolean) { at = if (wasPlaying) now else -1 }
    /** ننادَى كل كم ثانية والسماعة منفصلة */
    fun check(now: Long, playing: Boolean) { if (at >= 0 && (now - at > limit || (playing && now - at > 4_000))) at = -1 }
    fun back(now: Long, playing: Boolean): Boolean { check(now, false); val ok = at >= 0 && !playing; at = -1; return ok }
}
