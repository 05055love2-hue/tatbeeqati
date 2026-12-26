package com.abunawaf.samaati

import org.junit.Assert.*
import org.junit.Test

class SmartTest {
    private fun p(l: Int?, r: Int?, c: Int?, inCase: Boolean = false, ch: Boolean = false) = Pods("x", l, r, c, ch, ch, inCase = inCase)
    @Test fun lowOnce() {
        val a = Alerts()
        assertNull(a.feed(p(30, 30, 50), true, true))
        assertEquals("اليسار 20%", a.feed(p(20, 30, 50), true, true)!!.text)
        assertNull(a.feed(p(20, 30, 50), true, true))
        assertEquals("اليمين 20%", a.feed(p(10, 20, 50), true, true)!!.text)
        assertNull(a.feed(p(10, 20, 50, true, true), true, true))      // تشحن
        assertNotNull(a.feed(p(20, 60, 50), true, true))               // نزلت من جديد
        assertNull(Alerts().feed(p(10, 10, 10), false, true))
    }
    @Test fun fullOnce() {
        val a = Alerts()
        assertNull(a.feed(p(100, 100, 50), true, true))                // برا العلبة
        assertFalse(a.feed(p(100, 100, 50, true, true), true, true)!!.low)
        assertNull(a.feed(p(100, 100, 50, true, true), true, true))
        a.feed(p(80, 80, 50), true, true); assertNotNull(a.feed(p(100, 100, 50, true, true), true, true))
    }
    @Test fun ears() {
        val e = EarWatch(); val n = EarWatch.Do.NONE
        assertEquals(n, e.feed(2, 0, true)); assertEquals(n, e.feed(2, 100, true))
        assertEquals(n, e.feed(1, 200, true)); assertEquals(n, e.feed(2, 300, true)); assertEquals(n, e.feed(2, 350, true))   // قراءة غلط وحدة
        assertEquals(n, e.feed(1, 400, true)); assertEquals(EarWatch.Do.PAUSE, e.feed(1, 500, true))
        assertEquals(n, e.feed(2, 900, false)); assertEquals(EarWatch.Do.PLAY, e.feed(2, 1000, false))
        assertEquals(n, e.feed(0, 1100, false)); assertEquals(n, e.feed(0, 1200, false))                                      // ما فيه صوت أصلًا
        assertEquals(n, e.feed(2, 1300, false)); assertEquals(n, e.feed(2, 1400, false))                                      // ما نشغل شي ما وقفناه
    }
    @Test fun resume() {
        val r = Resume()
        assertFalse(r.back(0, false))
        r.gone(1000, true); assertTrue(r.back(60_000, false)); assertFalse(r.back(61_000, false))       // مرة وحدة
        r.gone(1000, false); assertFalse(r.back(5000, false))                                          // ما كان فيه صوت
        r.gone(1000, true); r.check(2000, true); assertTrue(r.back(9000, false))                       // ثواني الإيقاف ما تنحسب
        r.gone(1000, true); r.check(9000, true); assertFalse(r.back(20_000, false))                    // شغّل شي بنفسه
        r.gone(1000, true); assertFalse(r.back(20 * 60_000, false)); r.gone(0, true); assertFalse(r.back(5000, true))
    }
    @Test fun earsFromPacket() {
        fun b(s: String) = s.split(" ").map { it.toInt(16).toByte() }.toByteArray()
        assertEquals(2, Reader.apple(b("07 19 01 14 20 2B 9A 8F 01 00 04 0F 26"))!!.ears); assertEquals(0, Reader.apple(b("07 19 01 14 20 55 88 F9 51 00 04 20"))!!.ears)
    }
    @Test fun life() {
        val m = 60_000L
        val l = (0..5).map { Sample(it * 30 * m, 100 - it * 10, 100 - it * 10, 90, true) }
        assertEquals(5.0, Stats.life(l)!!, .01); assertNull(Stats.life(l.take(2)))
        val back = l + Sample(180 * m, 100, 100, 80, false) + l.map { it.copy(at = it.at + 400 * m) }
        assertEquals(5.0, Stats.life(back)!!, .01)
        val s = Sample(5, null, 40, null, true); assertEquals(s, Sample.of(s.line())); assertNull(Sample.of("junk"))
    }
}
