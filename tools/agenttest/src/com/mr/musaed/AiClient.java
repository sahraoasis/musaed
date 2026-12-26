package com.mr.musaed;
import java.util.*;
/** ستَب للاختبار: بيرد بردود جاهزة بالترتيب. */
public class AiClient {
    public static class Reply {
        public boolean ok = true;
        public String text = "";
        public String error = "";
        public boolean retryable;
        public boolean retried;
        public boolean truncated;
        public int httpCode = 200;
        public String detail = "";
        public String modelUsed = "";
        public long tookMs;
    }
    public interface Handler { Reply handle(String provider, String system, String question, int maxTokens); }
    public static Handler handler;
    public static final List<String> calls = new ArrayList<>();
    public static final List<Integer> caps = new ArrayList<>();

    public static Reply askAs(String providerId, String key, String model, String question,
                              String system, int readSec, int maxTokens) {
        calls.add(question);
        caps.add(maxTokens);
        if (handler == null) { Reply r = new Reply(); r.text = "رد افتراضي"; return r; }
        return handler.handle(providerId, system, question, maxTokens);
    }
    public static Reply askAs(String providerId, String key, String model, String question,
                              String system, int readSec) {
        return askAs(providerId, key, model, question, system, readSec, 900);
    }
}
