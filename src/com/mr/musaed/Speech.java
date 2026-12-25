package com.mr.musaed;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Locale;

/** إدخال صوتي عربي عبر محرك التعرف الموجود على الجهاز. */
public class Speech implements RecognitionListener {

    public interface Callback {
        void onPartial(String text);

        void onFinal(String text);

        void onError(String message);

        void onEnd();
    }

    private final Context ctx;
    private final Callback cb;
    private SpeechRecognizer sr;
    private boolean busy = false;

    public Speech(Context c, Callback cb) {
        this.ctx = c.getApplicationContext();
        this.cb = cb;
    }

    public boolean available() {
        try {
            return SpeechRecognizer.isRecognitionAvailable(ctx);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isBusy() {
        return busy;
    }

    public void start() {
        if (!available()) {
            cb.onError("محرك التعرف الصوتي مش متاح — نزّل تطبيق Google أو فعّل المساعد من إعدادات الجهاز.");
            return;
        }
        try {
            if (sr == null) {
                sr = SpeechRecognizer.createSpeechRecognizer(ctx);
                sr.setRecognitionListener(this);
            }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG");
            i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.getPackageName());
            busy = true;
            sr.startListening(i);
        } catch (Exception e) {
            busy = false;
            cb.onError("مش قادر أبدأ التسجيل.");
        }
    }

    public void stop() {
        try {
            if (sr != null) sr.stopListening();
        } catch (Exception ignored) {
        }
    }

    public void destroy() {
        try {
            if (sr != null) {
                sr.destroy();
                sr = null;
            }
        } catch (Exception ignored) {
        }
        busy = false;
    }

    private String best(Bundle b) {
        ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty()) return list.get(0);
        return null;
    }

    @Override
    public void onReadyForSpeech(Bundle params) {
    }

    @Override
    public void onBeginningOfSpeech() {
    }

    @Override
    public void onRmsChanged(float rmsdB) {
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
    }

    @Override
    public void onEndOfSpeech() {
    }

    @Override
    public void onError(int error) {
        busy = false;
        String msg;
        switch (error) {
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                msg = "مسمعتش كلام — جرب تاني.";
                break;
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                msg = "التعرف الصوتي محتاج نت.";
                break;
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                msg = "إذن المايك مرفوض.";
                break;
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                msg = "المحرك مشغول — استنى لحظة.";
                break;
            case SpeechRecognizer.ERROR_AUDIO:
                msg = "مشكلة في المايك.";
                break;
            case SpeechRecognizer.ERROR_CLIENT:
                msg = "التسجيل اتوقف.";
                break;
            default:
                msg = "مش قادر أسمع — جرب تاني.";
        }
        cb.onError(msg);
        cb.onEnd();
    }

    @Override
    public void onResults(Bundle results) {
        busy = false;
        String text = best(results);
        if (text != null && !text.trim().isEmpty()) cb.onFinal(text.trim());
        else cb.onError("مسمعتش كلام — جرب تاني.");
        cb.onEnd();
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
        String text = best(partialResults);
        if (text != null && !text.trim().isEmpty()) cb.onPartial(text.trim());
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
    }

    public static boolean arabicInstalled(Context c) {
        try {
            return Locale.getDefault() != null;
        } catch (Exception e) {
            return false;
        }
    }
}
