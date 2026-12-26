package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;

/** وضع الفريق: مزود يخطط، ومزود يكتب المخرج، ومزود يراجع ويصحّح — والنتيجة مخرج نهائي جاهز. */
public final class Ensemble {

    public static class Result {
        public boolean ok;
        public String text = "";
        public String error = "";
        public boolean merged;
        public String plan = "";
        public String teamLine = "";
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

    private static final String[] FILE_WORDS = {"ملف", "تقرير", "كشف"};
    private static final String[] CODE_WORDS = {"كود", "تطبيق", "برنامج", "سكربت", "صفحة ويب", "مشروع", "html", "python", "javascript"};

    /** الطلب محتاج مخرج (جدول/ملف/كود) بطلب صريح؟ ساعتها الفريق يشتغل تلقائيًا. */
    public static boolean isArtifactRequest(String q) {
        if (q == null) return false;
        if (AiClient.wantsTable(q)) return true;
        String s = q.toLowerCase().trim();
        if (AiClient.isPlainQuestion(s)) return false;
        if (!AiClient.hasAny(s, AiClient.ACTION_WORDS)) return false;
        return AiClient.hasAny(s, FILE_WORDS) || AiClient.hasAny(s, CODE_WORDS);
    }

    /** عند مفتاح واحد: بنعمل مواصفات ← تنفيذ ← فحص بنفس المزود. */
    public static boolean pipelineFor(String q) {
        return isArtifactRequest(q);
    }

    /** تعليمات تخلي الرد جاهز للتحويل لملف: جدول Markdown كامل أو بلوك كود. */
    public static String augment(String question) {
        if (AiClient.wantsTable(question)) {
            return question + "\n\n(تعليمات للنظام: المستخدم طلب جدول/شيت، فلازم الإجابة تكون "
                    + "جدول Markdown كامل بس — سطر عناوين، سطر فاصل |---|---|، وصفوف بيانات. "
                    + "ممنوع نقاط أو شرح. متخترعش بيانات مش موجودة.)";
        }
        return question + "\n\n(تعليمات للنظام: لو الإجابة فيها بيانات جدولية اكتبها كجدول Markdown كامل "
                + "بصف عنوان وصفوف، ولو فيها كود اكتبه في بلوك ``` مع اسم اللغة. "
                + "خلي الجدول والكود جاهزين للنسخ، ومن غير أي كلام زيادة عنهم.)";
    }

    private static String planPrompt(String question) {
        StringBuilder sb = new StringBuilder();
        sb.append("أنت المخطِّط في فريق من ثلاث خطوات (تخطيط ← تنفيذ ← مراجعة).\n");
        sb.append("طلب المستخدم: ").append(question).append("\n\n");
        sb.append("اكتب مواصفات تنفيذ قصيرة جدًا (٦ سطر كحد أقصى) بالعربي، بصيغة المواصفات دي:\n");
        sb.append("  الأعمدة: اسم١، اسم٢، اسم٣\n");
        sb.append("- لو الطلب جدول/شيت: اكتب أعمدة الجدول بالظبط (أسماء الأعمدة وترتيبها) وأي صفوف لازم تكون موجودة.\n");
        sb.append("- لو الطلب كود أو تطبيق: اكتب الملفات والدوال المطلوبة ونقطة البداية.\n");
        sb.append("- لو الطلب نص أو شرح: اكتب الأقسام الرئيسية بالترتيب.\n");
        sb.append("- لو الجدول فيه عمود بيتحسب من أعمدة تانية (زي ساعات العمل = الانصراف - الحضور)، "
                + "اكتب سطر لكل عمود محسوب بالشكل ده بالظبط:\n");
        sb.append("  معادلة: اسم العمود = [اسم العمود الأول] - [اسم العمود التاني]\n");
        sb.append("  (المعادلة بمراجع أسماء الأعمدة، وتقدر تستخدم + - * / والأقواس)\n");
        sb.append("- ممنوع تحط رقم ثابت جوه المعادلة (زي وقت بداية الدوام أو سعر الساعة أو نسبة خصم). "
                + "أي قيمة ثابتة اكتبها سطر لوحدها:\n");
        sb.append("  ثابت: اسم الثابت = القيمة\n");
        sb.append("  وبعدين استخدمها بالاسم بين أقواس جوه المعادلة، مثال: معادلة: التأخير = [الحضور] - [بداية الدوام]\n");
        sb.append("ممنوع تكتب الإجابة نفسها. الخطة بس.");
        return sb.toString();
    }

    private static String producePrompt(String question, String plan) {
        StringBuilder sb = new StringBuilder();
        sb.append("طلب المستخدم: ").append(question).append("\n\n");
        if (plan != null && !plan.trim().isEmpty()) {
            sb.append("خطة الفريق:\n").append(plan.trim()).append("\n\n");
        }
        sb.append("نفّذ الطلب كامل وحوّله لمخرج نهائي جاهز للاستخدام:\n");
        sb.append("- جدول/شيت: جدول Markdown كامل بس (عناوين + صفوف)، من غير نقاط أو شرح.\n");
        sb.append("- كود: كود كامل في بلوك ``` مع اسم اللغة، جاهز للنسخ والتشغيل.\n");
        sb.append("- نص: الإجابة النهائية كاملة، من غير تعليق على الخطة.\n");
        sb.append("لو الجدول فيه أرقام ضيف صف إجمالي في آخر الجدول، أول خانة فيه كلمة «الإجمالي».\n");
        sb.append("لو فيه بيانات مش معروفة سيب الخانة فاضية، ومتخترعش أرقام أو أسماء.");
        return sb.toString();
    }

    private static String reviewPrompt(String question, String plan, String draft) {
        StringBuilder sb = new StringBuilder();
        sb.append("طلب المستخدم: ").append(question).append("\n\n");
        if (plan != null && !plan.trim().isEmpty()) {
            sb.append("خطة الفريق:\n").append(plan.trim()).append("\n\n");
        }
        sb.append("المخرج اللي اتكتب:\n").append(draft).append("\n\n");
        sb.append("مهمتك: افحص المخرج على المواصفات وصلّحه قبل ما يتعرض للمستخدم.\n");
        sb.append("تشيك ليست:\n");
        sb.append("- كل الأعمدة اللي في المواصفات موجودة بنفس الاسم والترتيب؟\n");
        sb.append("- الأعمدة المحسوبة اتحسبت صح في كل صف (والقيم أرقام مش كلام)؟\n");
        sb.append("- فيه صف إجمالي في الآخر لو الجدول فيه أرقام؟\n");
        sb.append("- التواريخ والأوقات والأرقام مكتوبة بشكل نضيف (YYYY-MM-DD / HH:MM / رقم)؟\n");
        sb.append("- مفيش صفوف ناقصة ولا أعمدة فاضية زيادة؟\n");
        sb.append("- صحّح أي خطأ أو معلومة ناقصة، وكمّل أي جزء ناقص من الخطة.\n");
        sb.append("- حافظ على شكل المخرج: جدول Markdown كامل يفضل جدول، والكود يفضل كود كامل.\n");
        sb.append("- رجّع المخرج النهائي بس، من غير أي كلام عن المراجعة.");
        return sb.toString();
    }

    /** نتيجة خطوة: الرد + المزود اللي رد فعلًا. */
    private static final class Step {
        AiClient.Reply r;
        Providers.P p;
    }

    /** ينفّذ خطوة على أول مزود شغال، ولو وقع يجرّب اللي بعده بدل ما يقف. */
    private static Step step(Prefs prefs, List<Providers.P> ps, java.util.Set<String> dead,
                             Providers.P preferred, String prompt, int timeout,
                             AiClient.Progress cb, String label) {
        List<Providers.P> order = new ArrayList<>();
        order.add(preferred);
        for (Providers.P p : ps) if (!p.id.equals(preferred.id)) order.add(p);
        Step last = new Step();
        for (Providers.P p : order) {
            if (dead.contains(p.id) || !prefs.hasKey(p.id)) continue;
            if (cb != null) cb.status(p.label + " " + label + "…");
            AiClient.Reply r = AiClient.ask(p.id, prefs.apiKey(p.id), prefs.model(p.id), prompt, timeout);
            last.r = r;
            last.p = p;
            if (r.ok && r.text != null && !r.text.trim().isEmpty()) return last;
            dead.add(p.id);
        }
        return last;
    }

    public static Result run(Prefs prefs, final String question, final AiClient.Progress cb) {
        long t0 = System.currentTimeMillis();
        final Result out = new Result();
        final List<Providers.P> ps = ready(prefs);

        // مزود واحد + طلب عادي: الطريق العادي زي ما هو
        if (ps.size() < 2 && !isArtifactRequest(question)) {
            AiClient.Reply r = AiClient.ask(prefs, question, cb);
            out.ok = r.ok;
            out.text = r.text;
            out.error = r.error;
            out.tookMs = System.currentTimeMillis() - t0;
            if (r.ok) out.used.add(Providers.get(prefs.defaultProvider()).label);
            return out;
        }

        int timeout = Math.min(prefs.aiTimeoutSec(), 60);
        java.util.Set<String> dead = new java.util.HashSet<>();
        // الأدوار بتتوزّع على مزودين مختلفين قد الإمكان، وبنعرف مين عمل إيه فعلًا
        Providers.P planner = ps.get(0);

        // ١) مواصفات
        Step planStep = step(prefs, ps, dead, planner, planPrompt(question), timeout, cb, "بيخطط");
        String planText = planStep.r != null && planStep.r.ok ? planStep.r.text.trim() : "";
        if (planText.length() > 1500) planText = planText.substring(0, 1500);
        out.plan = planText;
        if (planStep.p != null && planStep.r != null && planStep.r.ok) out.used.add(planStep.p.label);

        Providers.P planWho = planStep.p != null ? planStep.p : planner;

        // ٢) تنفيذ — مزود تاني غير اللي خطط لو متاح
        Providers.P producer = pickOther(ps, planWho, dead);
        Step draftStep = step(prefs, ps, dead, producer, producePrompt(question, planText), timeout, cb, "بيكتب المخرج");
        if (draftStep.r == null || !draftStep.r.ok) {
            // كل المزودين وقعوا في التنفيذ: نجرب الطريق المباشر على أول واحد لسه فيه أمل
            draftStep = step(prefs, ps, dead, pickOther(ps, planWho, dead), augment(question), timeout, cb, "بيكتب المخرج");
        }
        if (draftStep.r == null || !draftStep.r.ok) {
            out.error = draftStep.r != null && draftStep.r.error != null && !draftStep.r.error.isEmpty()
                    ? draftStep.r.error : "كل المزودين رجعوا خطأ — جرب تاني بعد شوية.";
            out.tookMs = System.currentTimeMillis() - t0;
            return out;
        }
        out.used.add(draftStep.p.label);
        Providers.P draftWho = draftStep.p;

        // ٣) فحص وتصحيح — مزود تالت غير اللي كتب، ولو مفيش، غير اللي كتب لو متاح
        Providers.P reviewer = pickOther(ps, draftWho, dead);
        Step reviewStep = step(prefs, ps, dead, reviewer,
                reviewPrompt(question, planText, draftStep.r.text), timeout, cb, "بيراجع ويصحّح");
        out.ok = true;
        if (reviewStep.r != null && reviewStep.r.ok && reviewStep.r.text.trim().length() > 20) {
            out.text = reviewStep.r.text;
            if (!out.used.contains(reviewStep.p.label)) out.used.add(reviewStep.p.label);
            out.merged = true;
        } else {
            out.text = draftStep.r.text;
        }
        StringBuilder tl = new StringBuilder();
        tl.append("مواصفات: ").append(planWho.label);
        tl.append(" · تنفيذ: ").append(draftWho.label);
        if (out.merged && reviewStep.p != null) tl.append(" · فحص: ").append(reviewStep.p.label);
        out.teamLine = tl.toString();
        out.tookMs = System.currentTimeMillis() - t0;
        return out;
    }

    /** أول مزود مختلف عن المستبعد ولسه شغال. */
    private static Providers.P pickOther(List<Providers.P> ps, Providers.P avoid, java.util.Set<String> dead) {
        for (Providers.P p : ps) {
            if (avoid != null && p.id.equals(avoid.id)) continue;
            if (dead.contains(p.id)) continue;
            return p;
        }
        return avoid != null ? avoid : ps.get(0);
    }
}
