package com.mr.musaed;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** طبقة الذكاء الاصطناعي: صيغة OpenAI chat/completions + محوّل Gemini، بمهل وإعادة محاولة. */
public final class AiClient {

    public static class Reply {
        public boolean ok;
        public String text = "";
        public String error = "";
        public boolean retryable;
        public boolean retried;
        public String detail = "";
        public boolean fallbackModel;
        public int httpCode;
        public String modelUsed = "";
        public boolean truncated;
        public long tookMs;
    }

    public static final String SYSTEM =
            "أنت «مساعدي»، مساعد صوتي عربي على الموبايل. "
            + "ردودك بالعربي وبأسلوب بسيط ومباشر، من غير مقدمات ولا تكرار للسؤال. "
            + "خلي الرد قصير (٢ إلى ٤ جمل) لأنه بيتقرأ بصوت عالي، إلا لو المستخدم طلب تفصيل. "
            + "لو السؤال محتاج خطوات، اكتبها كنقاط قصيرة.";

    private static final String[] TABLE_WORDS = {"جدول", "شيت", "اكسل", "إكسل", "excel", "sheet", "spreadsheet", "xlsx", "csv"};
    static final String[] ACTION_WORDS = {"اعمل", "أعمل", "اعملي", "اعمللي", "طلع", "طلعلي", "صمم", "حضّر", "حضرلي",
            "جهز", "جهّز", "اكتب", "اكتبلي", "عايز", "عاوز", "محتاج", "ابني", "برمج", "اعمله", "حولي"};
    private static final String[] QUESTION_WORDS = {"ايه", "إيه", "ازاي", "إزاي", "ليه", "لماذا", "هل", "متى", "فين",
            "كام", "كم", "معنى", "اشرح", "شرح", "فسر", "وضح", "وضّح", "عرفني", "علمني", "قولي", "يعني",
            "ايه الفرق", "ما هو", "ما هي", "بتاع ايه", "ممكن تفهمني"};

    /** أسئلة عن التطبيق نفسه — مش طلبات. */
    private static final String[] CAPABILITY_WORDS = {"تعرف تعمل", "بتعمل ايه", "تعمل ايه", "تقدر تعمل",
            "ايه اللي تعرفه", "قدراتك", "انت مين", "مين انت", "عرفني بنفسك", "بتقدر تعمل", "تقدر تعملي ايه",
            "بتعرف تعمل ايه", "ايه امكانياتك", "امكانياتك ايه"};

    static boolean hasAny(String q, String[] words) {
        for (String w : words) if (q.contains(w)) return true;
        return false;
    }

    /** سؤال عادي (مش طلب مخرج)؟ */
    public static boolean isPlainQuestion(String q) {
        if (q == null) return false;
        String s = q.toLowerCase().trim();
        if (hasAny(s, CAPABILITY_WORDS)) return true;   // «تعرف تعمل ايه» مش طلب
        if (hasAny(s, ACTION_WORDS)) return false;
        return hasAny(s, QUESTION_WORDS);
    }

    /** فعل طلب من غير مفعول واضح → نسأله سطر توضيح بدل ما نخمّن. */
    public static boolean needsClarification(String q) {
        if (q == null) return false;
        String s = q.toLowerCase().trim();
        if (s.length() > 60) return false;
        if (hasAny(s, CAPABILITY_WORDS)) return false;
        if (!hasAny(s, ACTION_WORDS)) return false;
        String[] objects = {"جدول", "شيت", "اكسل", "إكسل", "excel", "sheet", "xlsx", "csv", "ملف", "تقرير",
                "كشف", "كود", "تطبيق", "برنامج", "سكربت", "صفحة", "مشروع", "html", "python", "javascript",
                "صورة", "pdf", "وورد", "word"};
        return !hasAny(s, objects);
    }

    /** المستخدم طلب جدول/شيت فعلًا؟ (طلب صريح، مش أي كلمة فيها «اكسل»). */
    public static boolean wantsTable(String q) {
        if (q == null) return false;
        String s = q.toLowerCase().trim();
        if (!hasAny(s, TABLE_WORDS)) return false;
        if (isPlainQuestion(s)) return false;
        return true;
    }

    private static final String TABLE_RULE =
            "المستخدم طلب جدول/شيت. ردك لازم يكون جدول Markdown واحد بس: "
            + "سطر العناوين، وبعده سطر فاصل فيه شرطات مثل |---|---|، وبعده صفوف البيانات. "
            + "ممنوع تكتب نقاط أو شرح أو مقدمات قبل الجدول أو بعده. "
            + "خلي الخانة فاضية لو القيمة مش معروفة، ومتخترعش بيانات. "
            + "لو الجدول فيه أرقام ضيف صف إجمالي في الآخر أول خانة فيه «الإجمالي». "
            + "لو فيه عمود محسوب (زي الساعات = الانصراف - الحضور) اكتب في خانته معادلة Excel "
            + "بمراجع الصف نفسه، وأول صف بيانات رقمه 2، مثال: =D2-C2.";

    /** تعليمات النظام المناسبة للسؤال. */
    public static String systemFor(String q) {
        return wantsTable(q) ? SYSTEM + "\n\n" + TABLE_RULE : SYSTEM;
    }

    public static final String ANTHROPIC_VERSION = "2023-06-01";

    public static final int CONNECT_MS = 20000;
    /** لو الموديل مش موجود عند جيميني، بنجرب الـalias العام مرة واحدة. */
    private static final String GEMINI_FALLBACK_MODEL = "gemini-flash-latest";
    public static final int DEFAULT_READ_SEC = 120;
    private static final int RETRY_DELAY_MS = 2000;

    public interface Progress {
        void status(String text);
    }

    /** ترتيب الموديلات البديلة لجيميني لو الموديل الحالي مش متاح أو السيرفر مشغول. */
    private static final String[] GEMINI_CHAIN = {
            "gemini-2.0-flash", "gemini-2.5-flash", "gemini-flash-latest"
    };

    private AiClient() {}

    public static Reply ask(Prefs prefs, String question) {
        return ask(prefs, question, null);
    }

    public static Reply ask(Prefs prefs, String question, Progress cb) {
        String id = prefs.defaultProvider();
        String key = prefs.apiKey(id);
        if (key.isEmpty()) {
            Reply r = new Reply();
            r.error = "مفيش مفتاح لـ " + Providers.get(id).label
                    + ". افتح الإعدادات وحط المفتاح.";
            return r;
        }
        if (Providers.get(id).gemini) {
            return askGeminiChain(prefs, key, prefs.model(id), question, prefs.aiTimeoutSec(), cb);
        }
        return ask(id, key, prefs.model(id), question, prefs.aiTimeoutSec());
    }

    /** جيميني: يجرب الموديل الحالي ثم قائمة بدائل، ولو السيرفر مشغول (429/503) يستنى ٣ ثواني ويجرب تاني. */
    private static Reply askGeminiChain(Prefs prefs, String key, String chosen, String question,
                                        int readSec, Progress cb) {
        long t0 = System.currentTimeMillis();
        java.util.List<String> chain = buildGeminiChain(chosen);
        Reply last = null;
        for (int i = 0; i < chain.size(); i++) {
            String model = chain.get(i);
            Reply r = attempt("gemini", key, model, question, readSec);
            if (!r.ok && (r.retryable || r.httpCode == 429)) {
                if (cb != null) cb.status("جوجل مشغول — بجرب تاني…");
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ignored) {
                }
                r = attempt("gemini", key, model, question, readSec);
            }
            r.modelUsed = model;
            if (r.ok) {
                if (!model.equals(chosen)) prefs.setModel("gemini", model);
                r.fallbackModel = !model.equals(chosen);
                r.tookMs = System.currentTimeMillis() - t0;
                return r;
            }
            last = r;
            if (!isModelIssue(r)) break; // مفتاح غلط أو مشكلة تانية — مفيش فايدة من موديل تاني
            if (i + 1 < chain.size() && cb != null) cb.status("بجرب موديل تاني…");
        }
        if (last != null) {
            last.tookMs = System.currentTimeMillis() - t0;
            if (last.httpCode == 503 || last.httpCode == 429) {
                last.error = "جوجل مشغول أو الموديل مش متاح دلوقتي — جرب تاني بعد شوية، "
                        + "أو غيّر الموديل من الإعدادات.";
            }
        }
        return last == null ? new Reply() : last;
    }

    public static Reply ask(String providerId, String key, String model, String question) {
        return ask(providerId, key, model, question, DEFAULT_READ_SEC);
    }

    /** محاولة واحدة + إعادة محاولة واحدة عند timeout أو خطأ سيرفر (5xx). */
    public static Reply ask(String providerId, String key, String model, String question, int readSec) {
        long t0 = System.currentTimeMillis();
        Reply r = attempt(providerId, key, model, question, readSec);
        if (!r.ok && r.httpCode == 404 && "gemini".equals(providerId)
                && !GEMINI_FALLBACK_MODEL.equals(model)) {
            Reply fb = attempt(providerId, key, GEMINI_FALLBACK_MODEL, question, readSec);
            if (fb.ok) {
                fb.fallbackModel = true;
                fb.tookMs = System.currentTimeMillis() - t0;
                return fb;
            }
            r = fb;
        }
        if (r.retryable) {
            try {
                Thread.sleep(RETRY_DELAY_MS);
            } catch (InterruptedException ignored) {
            }
            r = attempt(providerId, key, model, question, readSec);
            r.retried = true;
        }
        r.tookMs = System.currentTimeMillis() - t0;
        if (!r.ok && r.retried) r.error = r.error + " (بعد محاولتين)";
        return r;
    }

    /** ترتيب الموديلات اللي هنجربها: المختار الأول، وبعده البدائل بدون تكرار. */
    static java.util.List<String> buildGeminiChain(String chosen) {
        java.util.List<String> chain = new java.util.ArrayList<>();
        if (chosen != null && !chosen.trim().isEmpty()) chain.add(chosen.trim());
        for (String m : GEMINI_CHAIN) if (!chain.contains(m)) chain.add(m);
        return chain;
    }

    /** هل الخطأ بسبب الموديل/زحمة السيرفر (يعني يستاهل نجرب موديل تاني)؟ */
    static boolean isModelIssue(Reply r) {
        if (r == null) return false;
        if (r.httpCode == 404 || r.httpCode == 503 || r.httpCode == 429) return true;
        return r.httpCode == 400 && r.error != null && r.error.contains("موديل");
    }

    /** مفتاح كلاودفلير شكله «account_id:token» — بنفصله. */
    static String[] splitCloudflare(String key) {
        if (key == null) return null;
        String k = key.trim();
        String[] parts = k.split("[:|\\s]+");
        if (parts.length < 2) return null;
        String account = parts[0].trim();
        StringBuilder tok = new StringBuilder();
        for (int i = 1; i < parts.length; i++) {
            if (tok.length() > 0) tok.append(':');
            tok.append(parts[i].trim());
        }
        if (account.length() < 10 || tok.length() < 10) return null;
        return new String[]{account, tok.toString()};
    }

    private static Reply attempt(String providerId, String key, String model, String question, int readSec) {
        return attempt(providerId, key, model, question, systemFor(question), readSec, 900);
    }

    /** محاولة واحدة بنظام مخصص (للوكيل: تعليماته بدل نظام مساعدي الصوتي). */
    private static Reply attempt(String providerId, String key, String model, String question,
                                 String system, int readSec) {
        return attempt(providerId, key, model, question, system, readSec, 900);
    }

    private static Reply attempt(String providerId, String key, String model, String question,
                                 String system, int readSec, int maxTokens) {
        Providers.P p = Providers.get(providerId);
        String cfAccount = null;
        if ("cloudflare".equals(providerId)) {
            String[] cf = splitCloudflare(key);
            if (cf == null) {
                Reply bad = new Reply();
                bad.error = "مفتاح Cloudflare لازم يكون بالشكل ده: account_id:token — "
                        + "الأكاونت آي دي من صفحة Workers AI، والتوكن من My Profile ← API Tokens بصلاحية Workers AI Read.";
                return bad;
            }
            cfAccount = cf[0];
            key = cf[1];
        }
        int readMs = Math.max(30, Math.min(300, readSec)) * 1000;
        int totalMs = readMs + 30000;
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
                        new JSONArray().put(new JSONObject().put("text", system))));
                body.put("generationConfig", new JSONObject()
                        .put("temperature", 0.6)
                        .put("maxOutputTokens", maxTokens));
                res = Http.post(url, body.toString(), null, CONNECT_MS, readMs, totalMs);
            } else if (p.anthropic) {
                JSONObject body = new JSONObject();
                body.put("model", model);
                body.put("max_tokens", maxTokens);
                body.put("system", system);
                JSONArray msgs = new JSONArray();
                msgs.put(new JSONObject().put("role", "user").put("content", question));
                body.put("messages", msgs);
                Map<String, String> h = new HashMap<>();
                h.put("x-api-key", key);
                h.put("anthropic-version", ANTHROPIC_VERSION);
                h.put("anthropic-dangerous-direct-browser-access", "true");
                res = Http.post(p.url + "/messages", body.toString(), h, CONNECT_MS, readMs, totalMs);
            } else {
                String base = p.url;
                if (cfAccount != null) base = p.url + cfAccount + "/ai/v1";
                String url = base + "/chat/completions";
                JSONObject body = new JSONObject();
                body.put("model", model);
                JSONArray msgs = new JSONArray();
                msgs.put(new JSONObject().put("role", "system").put("content", system));
                msgs.put(new JSONObject().put("role", "user").put("content", question));
                body.put("messages", msgs);
                body.put("temperature", 0.6);
                body.put("max_tokens", maxTokens);
                Map<String, String> h = new HashMap<>();
                h.put("Authorization", "Bearer " + key);
                if ("github".equals(providerId)) {
                    h.put("Accept", "application/vnd.github+json");
                    h.put("X-GitHub-Api-Version", "2022-11-28");
                }
                if ("openrouter".equals(providerId)) {
                    h.put("HTTP-Referer", "https://musaed.local");
                    h.put("X-Title", "Musaed");
                }
                res = Http.post(url, body.toString(), h, CONNECT_MS, readMs, totalMs);
            }
            return parse(p, res, readSec);
        } catch (Exception e) {
            Reply out = new Reply();
            out.error = "خطأ غير متوقع: " + e.getClass().getSimpleName();
            return out;
        }
    }

    static Reply parse(Providers.P p, Http.Res res, int readSec) {
        Reply out = new Reply();
        out.httpCode = res.code;
        if (res.ioError != null) {
            String e = res.ioError;
            if (Http.ERR_TIMEOUT.equals(e)) {
                out.error = "المزود اتأخر في الرد (أكتر من " + readSec + " ثانية). جرّب تاني، "
                        + "أو قصّر السؤال، أو زوّد المهلة من الإعدادات.";
                out.retryable = true;
            } else if (e.contains("UnknownHost") || e.contains("ConnectException")
                    || e.contains("SocketException") || e.contains("SSL")
                    || e.contains("IOException")) {
                out.error = "مش قادر أوصل لسيرفر " + p.label + " — النت ضعيف أو اتقطع.";
            } else {
                out.error = "مشكلة شبكة مع " + p.label + " (" + e + ")";
            }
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
                    if ("MAX_TOKENS".equals(fin)) out.truncated = true;
                    if ("SAFETY".equals(fin) || "PROHIBITED_CONTENT".equals(fin)) {
                        blockReason = "المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.";
                    }
                }
                if (text == null) {
                    JSONObject fb = j.optJSONObject("promptFeedback");
                    if (fb != null && fb.optString("blockReason", "").length() > 0) {
                        blockReason = "المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.";
                    }
                }
            } else if (p.anthropic) {
                text = parseAnthropic(j);
                if (text == null) {
                    String stop = j.optString("stop_reason", "");
                    if ("max_tokens".equals(stop)) out.truncated = true;
                    if ("refusal".equals(stop)) {
                        blockReason = "المزود رفض يرد على السؤال ده — جرّب تصيغه بطريقة تانية.";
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
                    if ("length".equals(c0.optString("finish_reason", ""))) out.truncated = true;
                    if (text == null) {
                        String t = c0.optString("text", "");
                        if (!t.trim().isEmpty()) text = t;
                    }
                }
            }
            if (text == null) {
                String msg = extractError(j);
                if (msg != null) {
                    out.detail = msg;
                    out.error = mapError(res.code, msg, p);
                    out.retryable = res.code >= 500;
                    return out;
                }
            }
        } catch (Exception e) {
            out.error = "رد غير مفهوم من المزود (HTTP " + res.code + ")";
            out.retryable = res.code >= 500;
            return out;
        }
        if (text != null && !text.trim().isEmpty()) {
            out.ok = true;
            out.text = text.trim();
            return out;
        }
        if (blockReason != null) {
            out.error = blockReason;
            return out;
        }
        if (res.code >= 500) {
            out.error = "سيرفر " + p.label + " مش متاح دلوقتي (HTTP " + res.code + ").";
            out.retryable = true;
            return out;
        }
        if (res.code >= 200 && res.code < 300) {
            out.error = "المزود رجّع رد فاضي — جرّب تعيد صياغة السؤال أو غيّر الموديل.";
            return out;
        }
        out.error = mapError(res.code, null, p);
        return out;
    }

    /** نص رد Claude من شكل content[].text. */
    static String parseAnthropic(JSONObject j) {
        try {
            JSONArray content = j.optJSONArray("content");
            if (content == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < content.length(); i++) {
                JSONObject part = content.optJSONObject(i);
                if (part == null) continue;
                if (!"text".equals(part.optString("type", "text"))) continue;
                String t = part.optString("text", "");
                if (t.isEmpty()) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(t);
            }
            return sb.length() == 0 ? null : sb.toString();
        } catch (Exception e) {
            return null;
        }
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

    static String mapError(int code, String msg, Providers.P p) {
        switch (code) {
            case 400:
                String low = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
                if (low.contains("api key") || low.contains("api_key") || low.contains("credential")) {
                    return "المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات.";
                }
                if (low.contains("model")) {
                    return "الموديل مش متاح للمفتاح ده — غيّر اسم الموديل من الإعدادات.";
                }
                if (low.contains("credit balance") || low.contains("billing")
                        || low.contains("quota") || low.contains("payment")) {
                    return "مفتاح " + p.label + " شغال، بس مفيش رصيد كفاية. "
                            + "كلود مدفوع مسبقًا — اشحن من platform.claude.com/settings/billing "
                            + "(أقل شحن ٥ دولار)، أو استخدم مزود مجاني زي Gemini أو Groq.";
                }
                return "الطلب مرفوض: " + trim(msg, 160);
            case 401:
                return "المفتاح غلط أو مش مفعّل — راجع المفتاح في الإعدادات.";
            case 402:
                if ("mistral".equals(p.id)) {
                    return "حساب Mistral مفيهوش رصيد متاح. الطبقة المجانية بتحتاج تحقق برقم الموبايل من "
                            + "console.mistral.ai (Workspace ← Billing) وبعدها بيفتح الاستخدام المجاني.";
                }
                return "الرصيد خلص عند " + p.label + " — اشحن المحفظة أو غيّر المزود.";
            case 403:
                if ("github".equals(p.id)) {
                    return "توكن GitHub مش عليه صلاحية Models. اعمل توكن جديد (fine-grained) وفعّل عليه "
                            + "Models: read — وبعدين الصقه في الإعدادات.";
                }
                if ("cloudflare".equals(p.id)) {
                    return "توكن Cloudflare مش عليه صلاحية Workers AI. اعمل توكن بصلاحية "
                            + "Workers AI Read (Account ← Workers AI ← Read).";
                }
                return "المفتاح مش مسموح له بالموديل ده.";
            case 404:
                return "الموديل مش موجود — غيّر اسم الموديل من الإعدادات.";
            case 413:
                return "السؤال طويل أوي.";
            case 429:
                if ("github".equals(p.id)) {
                    return "خلص حد GitHub Models المجاني (١٠–١٥ طلب في الدقيقة و٥٠–١٥٠ في اليوم حسب باقتك). "
                            + "استنى شوية، أو خلي الفريق يستخدم مزود تاني.";
                }
                if ("cloudflare".equals(p.id)) {
                    return "خلص حد Cloudflare المجاني (١٠ آلاف neuron في اليوم). "
                            + "بيتجدد كل يوم الساعة ٠٠:٠٠ UTC — أو استخدم مزود تاني دلوقتي.";
                }
                return "وصلت لحد الاستخدام في " + p.label + " — استنى دقيقة وجرب تاني، "
                        + "أو خلي الفريق يستخدم مزود تاني.";
            case 0:
                return "مفيش اتصال بالنت.";
            default:
                if (code >= 500) return "سيرفر " + p.label + " مش متاح دلوقتي — جرب تاني.";
                return "خطأ HTTP " + code + (msg == null ? "" : (": " + trim(msg, 120)));
        }
    }


    /** قائمة الموديلات المتاحة فعلًا على المزود بالمفتاح بتاعه. */
    /** طلب بتعليمات نظام مخصصة (وكلاء). */
    public static Reply askAs(String providerId, String key, String model, String question,
                              String system, int readSec) {
        return askAs(providerId, key, model, question, system, readSec, 900);
    }

    /** طلب بتعليمات نظام مخصصة وسقف توكنز (الوكلاء محتاجين سقف أعلى). */
    public static Reply askAs(String providerId, String key, String model, String question,
                              String system, int readSec, int maxTokens) {
        long t0 = System.currentTimeMillis();
        Reply r = attempt(providerId, key, model, question, system, readSec, maxTokens);
        if (r.retryable) {
            try {
                Thread.sleep(RETRY_DELAY_MS);
            } catch (InterruptedException ignored) {
            }
            r = attempt(providerId, key, model, question, system, readSec, maxTokens);
            r.retried = true;
        }
        r.tookMs = System.currentTimeMillis() - t0;
        return r;
    }

    public static java.util.List<String> listModels(String providerId, String key) {
        java.util.List<String> out = new java.util.ArrayList<>();
        Providers.P p = Providers.get(providerId);
        String cfAccount = null;
        if ("cloudflare".equals(providerId)) {
            String[] cf = splitCloudflare(key);
            if (cf == null) return out;
            cfAccount = cf[0];
            key = cf[1];
        }
        try {
            String url;
            Map<String, String> h = new HashMap<>();
            if (p.gemini) {
                url = "https://generativelanguage.googleapis.com/v1beta/models?key=" + key;
            } else if (p.anthropic) {
                url = "https://api.anthropic.com/v1/models?limit=100";
                h.put("x-api-key", key);
                h.put("anthropic-version", ANTHROPIC_VERSION);
            } else if ("cloudflare".equals(providerId)) {
                url = "https://api.cloudflare.com/client/v4/accounts/" + cfAccount + "/ai/models/search?per_page=100";
                h.put("Authorization", "Bearer " + key);
            } else {
                url = p.url + "/models";
                h.put("Authorization", "Bearer " + key);
                if ("github".equals(providerId)) {
                    h.put("Accept", "application/vnd.github+json");
                    h.put("X-GitHub-Api-Version", "2022-11-28");
                }
            }
            String body = httpGet(url, h);
            if (body == null) return out;
            JSONObject j = new JSONObject(body);
            if (p.gemini) {
                JSONArray arr = j.optJSONArray("models");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m == null) continue;
                    JSONArray methods = m.optJSONArray("supportedGenerationMethods");
                    boolean gen = methods == null;
                    for (int k = 0; methods != null && k < methods.length(); k++) {
                        if ("generateContent".equals(methods.optString(k))) gen = true;
                    }
                    if (!gen) continue;
                    String name = m.optString("name", "").replaceFirst("^models/", "");
                    if (!name.isEmpty()) out.add(name);
                }
            } else if (p.anthropic) {
                JSONArray arr = j.optJSONArray("data");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m != null && !m.optString("id", "").isEmpty()) out.add(m.optString("id"));
                }
            } else if ("cloudflare".equals(providerId)) {
                JSONArray arr = j.optJSONArray("result");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m != null && !m.optString("name", "").isEmpty()) out.add(m.optString("name"));
                }
            } else {
                JSONArray arr = j.optJSONArray("data");
                if (arr == null) arr = j.optJSONArray("models");
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m == null) continue;
                    String id = m.optString("id", m.optString("name", ""));
                    if (!id.isEmpty()) out.add(id);
                }
            }
        } catch (Exception ignored) {
        }
        java.util.Collections.sort(out);
        return out;
    }

    private static String httpGet(String url, Map<String, String> headers) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setConnectTimeout(CONNECT_MS);
            c.setReadTimeout(30000);
            for (Map.Entry<String, String> e : headers.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
            c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
            int code = c.getResponseCode();
            java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (is == null) return null;
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            c.disconnect();
            return code >= 400 ? null : new String(bos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    private static String trim(String s, int n) {
        if (s == null) return "";
        s = s.replace('\n', ' ').trim();
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }
}