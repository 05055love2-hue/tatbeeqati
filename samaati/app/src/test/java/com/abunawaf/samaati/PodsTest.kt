package com.abunawaf.samaati

import org.junit.Assert.*
import org.junit.Test

class PodsTest {
    private fun b(s: String) = s.split(" ").map { it.toInt(16).toByte() }.toByteArray()
    // رسائل حقيقية مسجّلة من سماعات
    private val pro = "07 19 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"
    private val far = "07 19 01 0E 20 00 F3 8F 02 00 04 79 C6 3F F9 C3 15 D9 11 A1 3C B1 58 66 B9 8B 67"
    private val pro2 = "07 19 01 14 20 55 88 F9 51 00 04 20 50 03 CA D5 C9 AC 0F FA 84 78 94 5A 4D DF F5"
    private val ears = "07 19 01 14 20 2B 9A 8F 01 00 04 0F 26 1A C4 2B FA 2F B9 B6 08 CD 60 CB DF 75 AB"
    private val open5 = "07 19 01 36 20 75 99 F9 51 00 04 FE FE 67 AA BA BE 80 C9 C3 2E 81 10 9E CD A7 46"
    private val shut5 = "07 19 01 36 20 15 99 F9 59 00 04 E1 5E 66 15 6F 0B 36 9A C6 17 43 56 B7 34 28 7D"

    @Test fun batteries() {
        val p = Reader.apple(b(pro))!!
        assertEquals("AirPods Pro", p.model); assertEquals(100, p.left); assertEquals(100, p.right); assertEquals(50, p.case)
        assertTrue(p.leftCharging && p.rightCharging); assertFalse(p.caseCharging); assertEquals(true, p.lid)
        val q = Reader.apple(b(pro2))!!
        assertEquals(80, q.left); assertEquals(90, q.case); assertTrue(q.caseCharging)
    }
    @Test fun sides() {
        val f = Reader.apple(b(far))!!; assertNull(f.left); assertEquals(30, f.right); assertNull(f.case); assertFalse(f.inCase)
        val e = Reader.apple(b(ears))!!; assertEquals(100, e.left); assertEquals(90, e.right); assertNull(e.case); assertFalse(e.inCase)
    }
    @Test fun lid() { assertEquals(true, Reader.apple(b(open5))!!.lid); assertEquals(false, Reader.apple(b(shut5))!!.lid) }
    @Test fun junk() {
        assertNull(Reader.apple(null)); assertNull(Reader.apple(b("07 19 01"))); assertNull(Reader.apple(b("02 15 01 14 20 55 88 F9 51 00")))
        assertNull(Reader.fast(b("00 11 22"))); assertNull(Reader.fast(b("00 F0 01 02 03 04")))
    }
    @Test fun android() {
        val p = Reader.fast(b("00 40 AA BB CC DD 11 0A 33 57 C1 7F"))!!
        assertEquals(87, p.left); assertEquals(65, p.right); assertTrue(p.rightCharging); assertNull(p.case); assertEquals(true, p.lid)
    }
    @Test fun popsOncePerOpening() {
        val o = Reader.apple(b(open5))!!; val s = Reader.apple(b(shut5))!!; val x = Brain()
        assertEquals(Act.SHOW, x.feed(o, -50, 0, false, null))
        assertEquals(Act.UPDATE, x.feed(o, -50, 500, true, null))
        assertEquals(Act.UPDATE, x.feed(o, -50, 1500, false, null))   // قفلها المستخدم: ما ترجع
        assertEquals(Act.HIDE, x.feed(s, -50, 2000, true, null))
        assertEquals(Act.SHOW, x.feed(o, -50, 3000, false, null))
        assertEquals(Act.UPDATE, x.feed(s, -50, 4000, false, null))
        assertEquals(Act.SHOW, x.feed(o, -50, 60_000, false, null))
    }
    @Test fun strangers() {
        val o = Reader.apple(b(open5))!!; val x = Brain()
        assertEquals(Act.NONE, x.feed(o, -90, 0, false, null))
        assertEquals(Act.UPDATE, x.feed(o, -75, 100, false, null))
        assertEquals(Act.SHOW, x.feed(o, -55, 200, false, null))
        assertEquals(Act.NONE, Brain().feed(o, -40, 0, false, "AirPods Pro"))
    }
    @Test fun wornInPocket() {
        val e = Reader.apple(b(ears))!!; val x = Brain()
        assertEquals(Act.NONE, x.feed(e, -90, 0, false, null))                       // مو متصلة: غريبة
        assertEquals(Act.UPDATE, x.feed(e, -90, 100, false, null, true))             // متصلة وضعيفة: نسمعها
        assertEquals(Act.UPDATE, x.feed(e, -60, 5000, false, null, true))
        assertEquals(Act.NONE, x.feed(e, -92, 6000, false, null, true))              // توها قوية: هذي لغيره
        assertEquals(Act.UPDATE, x.feed(e, -92, 10_000, false, null, true))
        assertEquals(Act.NONE, x.feed(Reader.apple(b(pro))!!, -90, 11_000, false, null, true))
        assertEquals(Act.UPDATE, x.feed(Reader.apple(b(pro))!!, -90, 25_000, false, null, true))    // سماعة قديمة سكتت
    }
    @Test fun inEarsNoPopup() { assertEquals(Act.UPDATE, Brain().feed(Reader.apple(b(ears))!!, -40, 0, false, null)) }
    @Test fun remembersCase() {
        val x = Brain(); x.feed(Reader.apple(b(pro2))!!, -40, 0, false, null); x.feed(Reader.apple(b(ears))!!, -40, 5000, false, null)
        assertEquals(90, x.last!!.case)
    }
}
