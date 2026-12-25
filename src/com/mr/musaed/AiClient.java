package com.mr.musaed;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** طبقة الذكاء الاصطناعي: صيغة OpenAI chat/completions + محوّل Gemini. */
public final class AiClient {

    public static class Reply {
        public boolean ok;
        public String text = "";
        public String error = "";
    }

    public static final String SYSTEM =
            "أنت «مساعدي»، مساعد صوتي عربي على الموبايل. "
            + "ردودك بالعربي وبأسلوب بسيط ومباشر، من غير مقدمات ولا تكرار للسؤال. "
            + "خلي الرد قصير (٢ إلى ٤ جمل) لأنه بيتقرأ بصوت عالي، إلا لو المستخدم طلب تفصيل. "
            + "لو السؤال محتاج خطوات، اكتبها كنقاط قصيرة.";

    private static final int TIMEOUT = 35000;

    private AiClient() {}

    public static Reply ask(Prefs prefs, String question) {
        String id = prefs.defaultProvider();
        String key = prefs.apiKey(id);
        if (key.isEmpty()) {
            Reply r = new Reply();
            r.ok = false;
            r.error = "مفيش مفتاح لـ " + Providers.get(id).label
                    + ". افتح الإعدادات وحط المفتاح.";
            return r;
        }
        return ask(id, key, prefs.model(id), question);
    }

    /** يرسل سؤال لمزود معيّن بمفتاح وموديل محددين (يُستخدم في الاختبار الذاتي كمان). */
    public static Reply ask(String providerId, String key, String model, String question) {
        Reply out = new Reply();
        Providers.P p = Providers.get(providerId);
        try {
            Http.Res res;
            if (p.gemini) {
                String url = p.url + model + ":generateContent?key=" + key;
                JSONObject body = new JSONObject();
                JSONArray contents = new JSONArray();
                JSONObject turn = new JSONObject();
                turn.put("role", "user");
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("text", question));
                turn.put("parts", parts);
                contents.put(turn);
                body.put("contents", contents);
                body.put("systemInstruction", new JSONObject().put("parts",
                        new JSONArray().put(new JSONObject().put("text", SYSTEM))));
                body.put("generationConfig", new JSONObject()
                        .put("temperature", 0.6)
                        .put("maxOutputTokens", 900));
                res = Http.post(url, body.toString(), null, TIMEOUT);
            } else {
                String url = p.url + "/chat/completions";
                JSONObject body = new JSONObject();
                body.put("model", model);
                JSONArray msgs = new JSONArray();
                msgs.put(new JSONObject().put("role", "system").put("content", SYSTEM));
                msgs.put(new JSONObject().put("role", "user").put("content", question));
                body.put("messages", msgs);
                body.put("temperature", 0.6);
                body.put("max_tokens", 900);
                Map<String, String> h = new HashMap<>();
                h.put("Authorization", "Bearer " + key);
                if ("openrouter".equals(providerId)) {
                    h.put("HTTP-Referer", "https://musaed.local");
                    h.put("X-Title", "Musaed");
                }
                res = Http.post(url, body.toString(), h, TIMEOUT);
            }
            return parse(p, res);
        } catch (Exception e) {
            out.ok = false;
            out.error = "خطأ في الطلب: " + e.getClass().getSimpleName();
            return out;
        }
    }

    static Reply parse(Providers.P p, Http.Res res) {
        Reply out = new Reply();
        if (res.ioError != null) {
            out.ok = false;
            out.error = "مفيش اتصال بالنت (" + res.ioError + ")";
            return out;
        }
        String text = null;
        String blockReason = null;
        try {
            JSONObject j = new JSONObject(res.body == null ? "{}" : res.body);
            if (p.gemini) {
                JSONArray cands = j.optJSONArray("candidates");
                if (cands != null && cands.length() > 0) {
                    JSONObject c0 = cands.getJSONObject(0);
                    JSONObject content = c0.optJSONObject("content");
                    if (content != null) {
                        JSONArray parts = content.optJSONArray("parts");
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; parts != null && i < parts.length(); i++) {
                            String t = parts.getJSONObject(i).optString("text", "");
                            if (!t.isEmpty()) {
                                if (sb.length() > 0) sb.append('\n');
                                sb.append(t);
                            }
                        }
                        if (sb.length() > 0) text = sb.toString();
                    }
                    String fin = c0.optString("finishReason", "");
                    if ("SAFETY".equals(fin) || "PROHIBITED_CONTENT".equals(fin)) {
                        blockReason = "المزود رفض يرد على السؤال ده";
                    }
                }
                if (text == null) {
                    JSONObject fb = j.optJSONObject("promptFeedback");
                    if (fb != null && fb.optString("blockReason", "").length() > 0) {
                        blockReason = "المزود رفض يرد على السؤال ده";
                    }
                }
            } else {
                JSONArray choices = j.optJSONArray("choices");
                if (choices != null && choices.length() > 0) {
                    JSONObject c0 = choices.getJSONObject(0);
                    JSONObject msg = c0.optJSONObject("message");
                    if (msg != null) {
                        String c = msg.optString("content", "");
                        if (!c.trim().isEmpty()) text = c;
                        else if (msg.optString("reasoning", "").length() > 0) {
                            text = msg.optString("reasoning", "");
                        }
                    }
                    if (text == null) {
                        String t = c0.optString("text", "");
                        if (!t.trim().isEmpty()) text = t;
                    }
                }
            }
            if (text == null) {
                String msg = extractError(j);
                if (msg != null) {
                    out.ok = false;
                    out.error = mapError(res.code, msg, p);
                    return out;
                }
            }
        } catch (Exception e) {
            out.ok = false;
            out.error = "رد غير مفهوم من المزود (HTTP " + res.code + ")";
            return out;
        }
        if (text != null && !text.trim().isEmpty()) {
            out.ok = true;
            out.text = text.trim();
            return out;
        }
        out.ok = false;
        out.error = blockReason != null ? blockReason : mapError(res.code, null, p);
        return out;
    }

    private static String extractError(JSONObject j) {
        try {
            JSONObject err = j.optJSONObject("error");
            if (err != null) {
                String m = err.optString("message", "");
                if (!m.isEmpty()) return m;
                Object o = err.opt("error");
                if (o instanceof String) return (String) o;
            }
            JSONArray arr = j.optJSONArray("error");
            if (arr != null && arr.length() > 0) {
                JSONObject e0 = arr.optJSONObject(0);
                if (e0 != null) return e0.optString("message", "error");
            }
            if (j.has("detail")) return String.valueOf(j.opt("detail"));
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String mapError(int code, String msg, Providers.P p) {
        switch (code) {
            case 400:
                String low = msg == null ? "" : msg.toLowerCase(java.util.Locale.ROOT);
                if (low.contains("api key") || low.contains("api_key") || low.contains("credential")) {
                    return "المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات";
                }
                if (low.contains("model")) {
                    return "الموديل مش متاح للمفتاح ده — غيّر اسم الموديل من الإعدادات";
                }
                return "الطلب مرفوض: " + trim(msg, 160);
            case 401:
                return "المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات";
            case 402:
                return "الرصيد خلص عند " + p.label;
            case 403:
                return "المفتاح مش مسموح له بالموديل ده";
            case 404:
                return "الموديل مش موجود — غيّر اسم الموديل من الإعدادات";
            case 413:
                return "السؤال طويل أوي";
            case 429:
                return "وصلت لحد الاستخدام المجاني — استنى دقيقة وجرب تاني";
            case 0:
                return "مفيش اتصال بالنت";
            default:
                if (code >= 500) return "سيرفر " + p.label + " مش متاح دلوقتي — جرب تاني";
                return "خطأ HTTP " + code + (msg == null ? "" : (": " + trim(msg, 120)));
        }
    }

    private static String trim(String s, int n) {
        if (s == null) return "";
        s = s.replace('\n', ' ').trim();
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
