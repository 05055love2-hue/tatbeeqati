package com.abunawaf.samaati

/** حالة السماعة: النسب من 0 إلى 100، و null يعني غير معروفة. lid: مفتوحة / مقفلة / غير معروف */
data class Pods(
    val model: String,
    val left: Int? = null, val right: Int? = null, val case: Int? = null,
    val leftCharging: Boolean = false, val rightCharging: Boolean = false, val caseCharging: Boolean = false,
    /** سماعة لها بطارية وحدة */
    val single: Int? = null, val isSingle: Boolean = false,
    val inCase: Boolean = false, val lid: Boolean? = null, val lidCount: Int = 0,
    /** كم سماعة في الأذن. null: السماعة ما ترسلها */
    val ears: Int? = null,
) {
    val empty get() = left == null && right == null && case == null && single == null
    fun line(): String {
        if (isSingle) return single?.let { "البطارية $it%" } ?: "متصلة"
        return listOfNotNull(left?.let { "اليسار $it%" }, right?.let { "اليمين $it%" }, case?.let { "العلبة $it%" }).joinToString(" • ")
    }
}

/** يقرأ الرسالة اللي ترسلها السماعة بالبلوتوث أول ما تنفتح علبتها */
object Reader {
    private val names = mapOf(
        0x0220 to "AirPods 1", 0x0F20 to "AirPods 2", 0x1320 to "AirPods 3", 0x1920 to "AirPods 4", 0x1B20 to "AirPods 4 ANC",
        0x3620 to "AirPods 5", 0x3020 to "AirPods 5", 0x0E20 to "AirPods Pro", 0x1420 to "AirPods Pro 2", 0x2420 to "AirPods Pro 2", 0x2720 to "AirPods Pro 3",
        0x0A20 to "AirPods Max", 0x1F20 to "AirPods Max", 0x2D20 to "AirPods Max 2", 0x0B20 to "Powerbeats Pro", 0x1D20 to "Powerbeats Pro 2",
        0x1120 to "Beats Studio Buds", 0x1620 to "Beats Studio Buds+", 0x1220 to "Beats Fit Pro", 0x2620 to "Beats Solo Buds",
        0x0320 to "Powerbeats 3", 0x0D20 to "Powerbeats 4", 0x0520 to "BeatsX", 0x1020 to "Beats Flex", 0x0620 to "Beats Solo 3",
        0x0920 to "Beats Studio 3", 0x0C20 to "Beats Solo Pro", 0x1720 to "Beats Studio Pro", 0x2520 to "Beats Solo 4",
    )
    private val singles = setOf(0x0A20, 0x1F20, 0x2D20, 0x0320, 0x0D20, 0x0520, 0x1020, 0x0620, 0x0920, 0x0C20, 0x1720, 0x2520)

    private fun tenth(n: Int): Int? = if (n in 0..10) n * 10 else null
    private fun bit(v: Int, b: Int) = (v shr b) and 1 == 1

    fun apple(d: ByteArray?): Pods? {
        if (d == null || d.size < 9) return null
        fun u(i: Int) = d[i].toInt() and 0xFF
        if (u(0) != 0x07 || u(2) != 0x01) return null
        val code = (u(3) shl 8) or u(4)
        val status = u(5); val pods = u(6); val flags = u(7) shr 4; val lidByte = u(8)
        val name = names[code] ?: "سماعة"
        if (code in singles) {
            val v = tenth(pods and 15) ?: tenth(pods shr 4)
            return Pods(name, single = v, isSingle = true)
        }
        // السماعة اللي ترسل تكتب نفسها أول، فنعرف من الخانة 5 هل هي اليسار أو اليمين
        val leftFirst = bit(status, 5)
        val lo = pods and 15; val hi = pods shr 4
        val both = bit(status, 2); val one = bit(status, 4); val self = bit(status, 6)
        return Pods(
            name,
            left = tenth(if (leftFirst) lo else hi), right = tenth(if (leftFirst) hi else lo), case = tenth(u(7) and 15),
            leftCharging = bit(flags, if (leftFirst) 0 else 1), rightCharging = bit(flags, if (leftFirst) 1 else 0), caseCharging = bit(flags, 2),
            inCase = both || one || self,
            lid = if (both || self) !bit(lidByte, 3) else null, lidCount = lidByte and 7,
            ears = (if (bit(status, 1)) 1 else 0) + (if (bit(status, 3)) 1 else 0),
        )
    }

    /** سماعات أندرويد اللي تدعم الاقتران السريع من قوقل */
    fun fast(d: ByteArray?): Pods? {
        if (d == null || d.size < 5) return null
        var i = 1
        while (i < d.size) {
            val h = d[i].toInt() and 0xFF; val len = h shr 4; val type = h and 15
            if (i + len >= d.size) return null
            if ((type == 3 || type == 4) && len == 3) {
                val v = (1..3).map { d[i + it].toInt() and 0xFF }
                if (v.any { (it and 127) in 101..126 }) return null
                fun p(x: Int) = (x and 127).takeIf { it <= 100 }
                return Pods("سماعة", p(v[0]), p(v[1]), p(v[2]), v[0] > 127, v[1] > 127, v[2] > 127, inCase = true, lid = type == 3).takeIf { !it.empty }
            }
            i += len + 1
        }
        return null
    }
}

enum class Act { NONE, UPDATE, SHOW, HIDE }

/** يقرر متى تطلع النافذة: مرة وحدة كل ما انفتحت العلبة، ومن سماعة قريبة بس */
class Brain {
    var last: Pods? = null; private set
    private var at = -1_000_000L
    private var rssi = -100
    private var shownAt = -1_000_000L

    fun feed(p0: Pods, r: Int, now: Long, showing: Boolean, mine: String?, linked: Boolean = false): Act {
        if (mine != null && p0.model != mine) return Act.NONE
        val old = last; val gap = now - at
        // سماعته المتصلة تضعف إشارتها وهي في أذنه والجوال في جيبه، فما نتجاهلها. إلا لو توها كانت أقوى بكثير: هذي سماعة غيره
        val his = linked && (old == null || old.model == p0.model || gap > 10_000)
        if (r < FAR && !his) return Act.NONE
        if (his && r < FAR && r < rssi - 25 && gap < 4_000) return Act.NONE
        // سماعتين قريبين: نخلي الأقرب
        if (old != null && old.model != p0.model && gap < 10_000 && r < rssi + 6) return Act.NONE
        val same = old?.model == p0.model && gap < 30 * 60_000
        // إذا السماعة برا العلبة ما ترسل شحن العلبة، فنخلي آخر رقم نعرفه
        val p = if (same && p0.case == null && !p0.isSingle) p0.copy(case = old?.case) else p0
        last = p; at = now; rssi = r
        if (showing && p.lid == false) return Act.HIDE
        val fresh = !same || gap > GAP
        val opened = p.inCase && when (p.lid) {
            true -> fresh || old?.lid == false || (old?.lidCount != p.lidCount && now - shownAt > 15_000 && old?.lid == true)
            false -> false
            null -> fresh
        }
        if (opened && !showing && r >= NEAR) { shownAt = now; return Act.SHOW }
        // انفتحت وهي بعيدة شوي: نخليها كأنها ما انفتحت، عشان تطلع أول ما تقرب
        if (opened && !showing) at = -1_000_000L
        return Act.UPDATE
    }
    fun put(p: Pods, now: Long) { last = p; at = now }
    fun age(now: Long) = now - at

    companion object { const val NEAR = -66; const val FAR = -80; const val GAP = 8_000L }
}
