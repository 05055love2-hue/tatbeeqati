package com.abunawaf.samaati

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** نغمات النافذة، والبحث عن السماعة، ونطق الشحن */
object Sound {
    private const val HZ = 44100
    val names = listOf("بدون", "جرس", "قطرة", "وتر")

    /** نوتة: بدايتها، ترددها، تردد نهايتها، مدتها */
    private class Note(val at: Double, val from: Double, val to: Double, val len: Double)
    private val tunes = listOf(
        emptyList(),
        listOf(Note(0.0, 1174.7, 1174.7, .5), Note(.13, 1760.0, 1760.0, .7)),
        listOf(Note(0.0, 620.0, 1480.0, .16), Note(.17, 900.0, 2100.0, .2)),
        listOf(Note(0.0, 523.3, 523.3, .8), Note(.09, 659.3, 659.3, .8), Note(.18, 784.0, 784.0, .8), Note(.27, 1046.5, 1046.5, .9)),
    )
    private fun build(sec: Double, notes: List<Note>, vol: Double): ShortArray {
        val b = DoubleArray((sec * HZ).toInt())
        notes.forEach { n ->
            val s = (n.at * HZ).toInt(); val e = min(b.size, s + (n.len * HZ).toInt()); var ph = 0.0
            for (i in s until e) {
                val t = (i - s) / HZ.toDouble(); val k = t / n.len
                ph += 2 * PI * (n.from + (n.to - n.from) * k) / HZ
                b[i] += (sin(ph) + .25 * sin(2 * ph)) * exp(-4.5 * k) * min(1.0, t / .006) * min(1.0, (1 - k) / .08)
            }
        }
        return ShortArray(b.size) { (b[it] * vol * 32767).coerceIn(-32767.0, 32767.0).toInt().toShort() }
    }
    private fun track(d: ShortArray, usage: Int): AudioTrack = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(usage).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(HZ).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(d.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().also { it.write(d, 0, d.size) }

    /** نغمة فتح النافذة. ما تشتغل والجوال صامت */
    fun chime(c: Context, which: Int = State.sound) {
        val n = tunes.getOrNull(which)?.takeIf { it.isNotEmpty() } ?: return
        if (c.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        thread { runCatching { val t = track(build(1.3, n, .3), AudioAttributes.USAGE_NOTIFICATION); t.play(); Thread.sleep(1500); t.release() } }
    }

    private var ringing: AudioTrack? = null
    val isRinging get() = ringing != null
    /** صوت يعلى شوي شوي داخل السماعة. يرجع false لو ما هي متصلة */
    fun ring(c: Context, end: () -> Unit): Boolean {
        stopRing()
        val out = c.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == 26 /* BLE */ } ?: return false
        val h = android.os.Handler(android.os.Looper.getMainLooper())
        return runCatching {
            val notes = (0 until 24).flatMap { listOf(Note(it * .5, 1900.0, 2500.0, .16), Note(it * .5 + .18, 2500.0, 3100.0, .16)) }
            val t = track(build(12.0, notes, .8), AudioAttributes.USAGE_MEDIA)
            t.preferredDevice = out; t.setVolume(.05f); ringing = t; t.play()
            for (i in 1..12) h.postDelayed({ if (ringing === t) runCatching { t.setVolume((.05f + i * .08f).coerceAtMost(1f)) } }, i * 500L)
            h.postDelayed({ if (ringing === t) { stopRing(); end() } }, 12_300)
        }.isSuccess
    }
    fun stopRing() { val t = ringing ?: return; ringing = null; runCatching { t.pause(); t.release() } }

    // ---- نطق الشحن ----
    private var tts: TextToSpeech? = null
    fun say(c: Context, s: String, result: (Boolean) -> Unit = {}) {
        fun go(t: TextToSpeech) {
            val ok = runCatching { t.setLanguage(Locale("ar")) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false)
            if (ok) t.speak(s, TextToSpeech.QUEUE_FLUSH, Bundle(), "s")
            result(ok)
        }
        tts?.let { go(it); return }
        var t: TextToSpeech? = null
        t = TextToSpeech(c.applicationContext) { st -> android.os.Handler(android.os.Looper.getMainLooper()).post { if (st == TextToSpeech.SUCCESS) { tts = t; t?.let { go(it) } } else result(false) } }
    }
    fun words(p: Pods): String? {
        if (p.isSingle) return p.single?.let { "شحن السماعة $it بالمئة" }
        val v = listOfNotNull(p.left, p.right).minOrNull() ?: return null
        return "شحن السماعة $v بالمئة" + (p.case?.let { "، والعلبة $it بالمئة" } ?: "")
    }
}
