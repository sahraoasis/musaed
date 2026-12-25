package com.mr.musaed;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** رد صوتي عربي عبر محرك TTS الموجود على الجهاز. */
public class Tts implements TextToSpeech.OnInitListener {
    private TextToSpeech tts;
    private volatile boolean ready = false;
    private boolean arabic = false;
    private String pending = null;

    public Tts(Context c) {
        try {
            tts = new TextToSpeech(c.getApplicationContext(), this);
        } catch (Exception e) {
            tts = null;
        }
    }

    @Override
    public void onInit(int status) {
        if (tts == null || status != TextToSpeech.SUCCESS) return;
        try {
            int r = tts.setLanguage(new Locale("ar", "EG"));
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                r = tts.setLanguage(new Locale("ar", "SA"));
            }
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                r = tts.setLanguage(new Locale("ar"));
            }
            arabic = !(r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED);
            tts.setSpeechRate(0.98f);
            tts.setPitch(1.0f);
            ready = true;
            if (pending != null) {
                String p = pending;
                pending = null;
                speak(p);
            }
        } catch (Exception ignored) {
        }
    }

    public boolean isArabicAvailable() {
        return ready && arabic;
    }

    public void speak(String text) {
        if (text == null || text.isEmpty()) return;
        if (tts == null || !ready) {
            pending = text;
            return;
        }
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "musaed");
        } catch (Exception ignored) {
        }
    }

    public void stop() {
        try {
            if (tts != null) tts.stop();
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        try {
            if (tts != null) {
                tts.stop();
                tts.shutdown();
            }
        } catch (Exception ignored) {
        }
        tts = null;
    }
}
