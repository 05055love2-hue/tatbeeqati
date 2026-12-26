package com.abunawaf.samaati

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent

/** يوقف الصوت ويكمله. أول شي بأمر الوسائط، ولو التطبيق ما استجاب (مثل بعض تطبيقات المقاطع) ناخذ الصوت منه فيوقف */
class Quiet(c: Context) {
    private val am = c.getSystemService(AudioManager::class.java)
    private val h = Handler(Looper.getMainLooper())
    private var held: AudioFocusRequest? = null
    private val force = Runnable { if (am.isMusicActive) hold(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT) }

    private fun key(k: Int) { am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k)) }
    private fun hold(kind: Int) {
        val r = AudioFocusRequest.Builder(kind).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            // شغّل هو شي بنفسه: خلاص ما لنا دخل
            .setOnAudioFocusChangeListener({ if (it < 0) held = null }, h).build()
        if (am.requestAudioFocus(r) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) held = r
    }
    fun pause() { key(KeyEvent.KEYCODE_MEDIA_PAUSE); h.removeCallbacks(force); h.postDelayed(force, 600) }
    fun play() {
        h.removeCallbacks(force)
        val r = held
        if (r != null) { held = null; am.abandonAudioFocusRequest(r) } else key(KeyEvent.KEYCODE_MEDIA_PLAY)
    }
    /** انفصلت السماعة والصوت موقوف: نثبّت الإيقاف قبل ما نترك الصوت، عشان ما يشتغل فجأة من سماعة الجوال */
    fun drop() {
        h.removeCallbacks(force)
        val old = held ?: return
        hold(AudioManager.AUDIOFOCUS_GAIN); am.abandonAudioFocusRequest(old); held?.let { if (it !== old) am.abandonAudioFocusRequest(it) }; held = null
    }
}
