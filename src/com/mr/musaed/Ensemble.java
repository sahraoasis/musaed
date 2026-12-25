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

    /** الطلب محتاج مخرج (جدول/شيت/ملف/كود)؟ ساعتها الفريق يشتغل تلقائيًا. */
    public static boolean isArtifactRequest(String q) {
        if (q == null) return false;
        if (AiClient.wantsTable(q)) return true;
        String s = q.toLowerCase();
        String[] kw = {"ملف", "تقرير", "قائمة", "كشف", "csv", "pdf", "وورد", "word", "docx",
                "كود", "تطبيق", "صفحة", "مشروع", "برنامج", "سكربت", "python", "javascript", "html"};
        for (String k : kw) if (s.contains(k)) return true;
        return false;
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
        Providers.P planner = ps.get(0);
        Providers.P producer = ps.size() >= 2 ? ps.get(1) : ps.get(0);
        Providers.P reviewer = ps.size() >= 3 ? ps.get(2) : ps.get(0);

        // ١) تخطيط
        if (cb != null) cb.status(planner.label + " بيخطط…");
        AiClient.Reply plan = AiClient.ask(planner.id, prefs.apiKey(planner.id), prefs.model(planner.id),
                planPrompt(question), timeout);
        String planText = plan.ok ? plan.text.trim() : "";
        if (planText.length() > 1200) planText = planText.substring(0, 1200);
        out.plan = planText;
        if (plan.ok) out.used.add(planner.label);

        // ٢) تنفيذ
        if (cb != null) cb.status(producer.label + " بيكتب المخرج…");
        AiClient.Reply draft = AiClient.ask(producer.id, prefs.apiKey(producer.id), prefs.model(producer.id),
                producePrompt(question, planText), timeout);
        if (!draft.ok) {
            // لو المنتج وقع، المخطط يكتب المخرج بنفسه
            if (cb != null) cb.status(planner.label + " بيكتب المخرج…");
            draft = AiClient.ask(planner.id, prefs.apiKey(planner.id), prefs.model(planner.id),
                    augment(question), timeout);
            if (!draft.ok) {
                out.error = draft.error;
                out.tookMs = System.currentTimeMillis() - t0;
                return out;
            }
        } else {
            out.used.add(producer.label);
        }

        // ٣) مراجعة وتصحيح
        if (cb != null) cb.status(reviewer.label + " بيراجع ويصحّح…");
        AiClient.Reply fin = AiClient.ask(reviewer.id, prefs.apiKey(reviewer.id), prefs.model(reviewer.id),
                reviewPrompt(question, planText, draft.text), timeout);
        out.ok = true;
        if (fin.ok && fin.text.trim().length() > 20) {
            out.text = fin.text;
            if (!out.used.contains(reviewer.label)) out.used.add(reviewer.label);
            out.merged = true;
        } else {
            out.text = draft.text;
        }
        out.tookMs = System.currentTimeMillis() - t0;
        return out;
    }
}
