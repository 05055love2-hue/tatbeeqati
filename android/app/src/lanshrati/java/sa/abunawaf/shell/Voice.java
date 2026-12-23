package sa.abunawaf.shell;

import android.app.Activity;
import android.app.Fragment;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

/**
 * لانشراتي: الأوامر الصوتية (window.VOICE) • برمجة أبو نواف
 * نستخدم نافذة الصوت حقت الجهاز نفسه، فما نحتاج إذن المايك في التطبيق.
 */
@SuppressWarnings("deprecation")
public class Voice {
    private static final int REQ = 7401;
    private static final String TAG = "lnVoice";

    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(cur = new Js(a, w), "VOICE");
    }

    private static Js cur;

    /** الواجهة انقفلت: نقفل الصوت الناطق (كان يبقى شغّال بالذاكرة) */
    static void close(Activity a) {
        Js j = cur;
        if (j == null || j.a != a) return;
        cur = null; j.ttsOk = false;
        try { if (j.tts != null) j.tts.shutdown(); } catch (Throwable ignored) {}
    }

    static void send(final WebView w, final String fn, final String arg) {
        w.post(new Runnable() { public void run() {
            try { w.evaluateJavascript("window." + fn + "&&" + fn + "(" + JSONObject.quote(arg) + ")", null); } catch (Exception ignored) {}
        } });
    }

    /** قطعة بدون واجهة، وظيفتها تستقبل نتيجة نافذة الصوت */
    public static class Ear extends Fragment {
        WebView web;
        @Override public void onActivityResult(int req, int res, Intent data) {
            if (req != REQ || web == null) return;
            ArrayList<String> l = data == null ? null : data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res == Activity.RESULT_OK && l != null && !l.isEmpty()) send(web, "onVoice", l.get(0));
            else send(web, "onVoiceErr", "none");
        }
    }

    static class Js {
        final Activity a;
        final WebView w;
        TextToSpeech tts;
        boolean ttsOk;
        Js(Activity a, WebView w) { this.a = a; this.w = w; }

        @JavascriptInterface
        public void listen(final String lang) {
            a.runOnUiThread(new Runnable() { public void run() {
                try {
                    Ear e = (Ear) a.getFragmentManager().findFragmentByTag(TAG);
                    if (e == null) {
                        e = new Ear();
                        a.getFragmentManager().beginTransaction().add(e, TAG).commitAllowingStateLoss();
                        a.getFragmentManager().executePendingTransactions();
                    }
                    e.web = w;
                    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
                    i.putExtra(RecognizerIntent.EXTRA_PROMPT, lang.startsWith("en") ? "Listening…" : "أسمعك…");
                    e.startActivityForResult(i, REQ);
                } catch (Throwable t) {
                    send(w, "onVoiceErr", "nosvc");
                }
            } });
        }

        @JavascriptInterface
        public void media(String cmd) {
            try {
                AudioManager am = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
                if ("up".equals(cmd) || "down".equals(cmd)) {
                    int dir = "up".equals(cmd) ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER;
                    for (int n = 0; n < 2; n++) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI);
                    return;
                }
                int k = "next".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_NEXT
                        : "prev".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_PREVIOUS
                        : "pause".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_PAUSE
                        : "play".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_PLAY : 0;
                if (k == 0) return;
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, k));
                am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, k));
            } catch (Throwable ignored) {}
        }

        /** يرد بالصوت (إذا الشاشة فيها صوت ناطق)، والكتابة تطلع على الشاشة بكل حال */
        @JavascriptInterface
        public void say(final String text, final String lang) {
            a.runOnUiThread(new Runnable() { public void run() {
                try {
                    if (ttsOk) { speak(text, lang); return; }
                    if (tts != null) return;
                    tts = new TextToSpeech(a.getApplicationContext(), new TextToSpeech.OnInitListener() {
                        @Override public void onInit(int s) {
                            ttsOk = s == TextToSpeech.SUCCESS;
                            if (ttsOk) speak(text, lang);
                        }
                    });
                } catch (Throwable ignored) {}
            } });
        }

        void speak(String text, String lang) {
            try {
                tts.setLanguage(Locale.forLanguageTag(lang));
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ln");
            } catch (Throwable ignored) {}
        }
    }
}
