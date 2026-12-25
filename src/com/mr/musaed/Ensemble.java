package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** دمج أكتر من مزود في نفس الطلب: مسودة من مزود، مراجعة/دمج من مزود تاني (والتالت للدمج). */
public final class Ensemble {

    public static class Result {
        public boolean ok;
        public String text = "";
        public String error = "";
        public boolean merged;
        public List<String> used = new ArrayList<>();
        public long tookMs;
    }

    private Ensemble() {}

    public static List<Providers.P> ready(Prefs prefs) {
        List<Providers.P> out = new ArrayList<>();
        String def = prefs.defaultProvider();
        Providers.P first = Providers.get(def);
        if (prefs.hasKey(first.id)) out.add(first);
        for (Providers.P p : Providers.ALL) {
            if (!p.id.equals(first.id) && prefs.hasKey(p.id) && out.size() < 3) out.add(p);
        }
        return out;
    }

    public static boolean available(Prefs prefs) {
        return ready(prefs).size() >= 2;
    }

    /** تعليمات تخلي الرد جاهز للتحويل لملف: جدول Markdown كامل أو بلوك كود. */
    public static String augment(String question) {
        return question + "\n\n(تعليمات للنظام: لو الإجابة فيها بيانات جدولية اكتبها كجدول Markdown كامل "
                + "بصف عنوان وصفوف، ولو فيها كود اكتبه في بلوك ``` مع اسم اللغة. "
                + "خلي الجدول والكود جاهزين للنسخ، ومن غير أي كلام زيادة عنهم.)";
    }

    private static String reviewPrompt(String question, String draft, String second) {
        StringBuilder sb = new StringBuilder();
        sb.append("السؤال الأصلي: ").append(question).append("\n\n");
        sb.append("مسودة أولى:\n").append(draft).append("\n\n");
        if (second != null) sb.append("مسودة تانية:\n").append(second).append("\n\n");
        sb.append("مطلوب منك: ادمج أفضل ما في المسودات، صحّح أي معلومة غلط أو ناقصة، ");
        sb.append("ونظّم الإجابة النهائية بالعربي. لو فيه بيانات جدولية اكتبها كجدول Markdown كامل، ");
        sb.append("ولو فيه كود حطه في بلوك ``` مع اسم اللغة. رجّع الإجابة النهائية بس ");
        sb.append("من غير أي تعليق على المراجعة أو على المسودات.");
        return sb.toString();
    }

    public static Result run(Prefs prefs, final String question, final AiClient.Progress cb) {
        long t0 = System.currentTimeMillis();
        Result out = new Result();
        final List<Providers.P> ps = ready(prefs);
        if (ps.size() < 2) {
            AiClient.Reply r = AiClient.ask(prefs, question, text -> {
                if (cb != null) cb.status(text);
            });
            out.ok = r.ok;
            out.text = r.text;
            out.error = r.error;
            out.tookMs = System.currentTimeMillis() - t0;
            if (r.ok) out.used.add(Providers.get(prefs.defaultProvider()).label);
            return out;
        }
        int timeout = Math.min(prefs.aiTimeoutSec(), 90);
        String aug = augment(question);

        if (ps.size() == 2) {
            Providers.P a = ps.get(0);
            Providers.P b = ps.get(1);
            if (cb != null) cb.status(a.label + " بيجهز الرد…");
            AiClient.Reply draft = AiClient.ask(a.id, prefs.apiKey(a.id), prefs.model(a.id), aug, timeout);
            if (!draft.ok) {
                if (cb != null) cb.status(b.label + " بيجهز الرد…");
                AiClient.Reply alt = AiClient.ask(b.id, prefs.apiKey(b.id), prefs.model(b.id), aug, timeout);
                if (!alt.ok) {
                    out.error = alt.error;
                    out.tookMs = System.currentTimeMillis() - t0;
                    return out;
                }
                out.ok = true;
                out.text = alt.text;
                out.used.add(b.label);
                out.tookMs = System.currentTimeMillis() - t0;
                return out;
            }
            if (cb != null) cb.status(b.label + " بيراجع ويحسّن…");
            AiClient.Reply fin = AiClient.ask(b.id, prefs.apiKey(b.id), prefs.model(b.id),
                    reviewPrompt(question, draft.text, null), timeout);
            out.ok = true;
            out.used.add(a.label);
            if (fin.ok && fin.text.trim().length() > 20) {
                out.text = fin.text;
                out.used.add(b.label);
                out.merged = true;
            } else {
                out.text = draft.text;
            }
            out.tookMs = System.currentTimeMillis() - t0;
            return out;
        }

        // 3 مزودين: مسودتين بالتوازي ثم دمج
        final Providers.P a = ps.get(0);
        final Providers.P b = ps.get(1);
        final Providers.P c = ps.get(2);
        if (cb != null) cb.status(a.label + " و" + b.label + " بيجهزوا الرد…");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Future<AiClient.Reply> fa = pool.submit(new Callable<AiClient.Reply>() {
            @Override
            public AiClient.Reply call() {
                return AiClient.ask(a.id, prefs.apiKey(a.id), prefs.model(a.id), aug, timeout);
            }
        });
        Future<AiClient.Reply> fb = pool.submit(new Callable<AiClient.Reply>() {
            @Override
            public AiClient.Reply call() {
                return AiClient.ask(b.id, prefs.apiKey(b.id), prefs.model(b.id), aug, timeout);
            }
        });
        AiClient.Reply da = null;
        AiClient.Reply db = null;
        try {
            da = fa.get();
        } catch (Exception ignored) {
        }
        try {
            db = fb.get();
        } catch (Exception ignored) {
        }
        pool.shutdownNow();
        String d1 = da != null && da.ok ? da.text : null;
        String d2 = db != null && db.ok ? db.text : null;
        if (d1 == null && d2 == null) {
            out.error = da != null && da.error != null && !da.error.isEmpty()
                    ? da.error : (db != null ? db.error : "فشلت كل المحاولات");
            out.tookMs = System.currentTimeMillis() - t0;
            return out;
        }
        if (cb != null) cb.status(c.label + " بيدمج الردود…");
        AiClient.Reply fin = AiClient.ask(c.id, prefs.apiKey(c.id), prefs.model(c.id),
                reviewPrompt(question, d1 == null ? d2 : d1, d1 == null || d2 == null ? null : d2), timeout);
        out.ok = true;
        if (d1 != null) out.used.add(a.label);
        if (d2 != null) out.used.add(b.label);
        if (fin.ok && fin.text.trim().length() > 20) {
            out.text = fin.text;
            out.used.add(c.label);
            out.merged = true;
        } else {
            out.text = d1 != null && (d2 == null || d1.length() >= d2.length()) ? d1 : d2;
        }
        out.tookMs = System.currentTimeMillis() - t0;
        return out;
    }
}
