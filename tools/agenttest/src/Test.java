import com.mr.musaed.*;
import java.io.File;
import java.util.*;

/** اختبار بلاي‑لاين الوكلاء على JVM بمزود وهمي. */
public class Test {
    static int pass = 0, fail = 0;
    static List<String> failures = new ArrayList<>();
    static android.content.Context ctx;
    static Prefs prefs;

    static void check(String name, boolean ok, String detail) {
        if (ok) {
            pass++;
            System.out.println("PASS " + name);
        } else {
            fail++;
            failures.add(name + " — " + detail);
            System.out.println("FAIL " + name + " — " + detail);
        }
    }

    static void clean() {
        File base = new File("/tmp/agenttest-files");
        deleteAll(base);
        base.mkdirs();
        ctx = new android.content.Context();
        prefs = new Prefs(ctx);
        prefs.keys.put("gemini", "test-key");
        AiClient.calls.clear();
        AiClient.caps.clear();
    }

    static void deleteAll(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteAll(k);
        f.delete();
    }

    static AiClient.Reply ok(String text) {
        AiClient.Reply r = new AiClient.Reply();
        r.ok = true;
        r.text = text;
        return r;
    }

    public static void main(String[] a) throws Exception {
        // 1) الوكلاء الافتراضيين
        clean();
        List<Agents.Agent> def = Agents.all(ctx);
        check("defaults: 5 وكلاء", def.size() == 5, "count=" + def.size());
        Set<String> ids = new HashSet<>();
        boolean allFilled = true;
        for (Agents.Agent x : def) {
            ids.add(x.id);
            if (x.name.isEmpty() || x.role.isEmpty() || x.instructions.length() < 40) allFilled = false;
        }
        check("defaults: ids فريدة", ids.size() == def.size(), "unique=" + ids.size());
        check("defaults: كل وكيل له اسم ودور وتعليمات", allFilled, "");
        boolean hasNoFabrication = true;
        for (Agents.Agent x : def) if (!x.instructions.contains("تختلق") && !x.instructions.contains("ما تدّعيش")) hasNoFabrication = false;
        check("defaults: تعليمات فيها منع الاختلاق", hasNoFabrication, "");

        // 2) إضافة/تعديل/حذف
        Agents.Agent custom = new Agents.Agent();
        custom.id = Agents.newId();
        custom.name = "باحث";
        custom.role = "بحث سوق";
        custom.instructions = "أنت باحث. ما تختلقش مصادر.";
        custom.provider = "groq";
        Agents.upsert(ctx, custom);
        check("upsert: الوكيل اتضاف", Agents.byId(ctx, custom.id) != null, "");
        custom.name = "باحث سوق";
        Agents.upsert(ctx, custom);
        check("upsert: التعديل مش بيضيف نسخة", Agents.all(ctx).size() == 6,
                "count=" + Agents.all(ctx).size());
        Agents.remove(ctx, custom.id);
        check("remove: الوكيل اتشال", Agents.byId(ctx, custom.id) == null, "");

        // 3) اختيار الوكيل بالكلمات المفتاحية
        List<Agents.Agent> team = Agents.all(ctx);
        check("pick: ميزانية ← محاسب", "acc".equals(Agents.pick(team, "اعمل ميزانية شهرية لمقهى صغير").id),
                Agents.pick(team, "اعمل ميزانية شهرية لمقهى صغير").id);
        check("pick: كود بايثون ← مبرمج", "dev".equals(Agents.pick(team, "اكتب كود بايثون يقرأ ملف").id),
                Agents.pick(team, "اكتب كود بايثون يقرأ ملف").id);
        check("pick: بوست تسويق ← مسوّق", "market".equals(Agents.pick(team, "اكتب بوست تسويق لحملة اعلان").id),
                Agents.pick(team, "اكتب بوست تسويق لحملة اعلان").id);

        // 4) قراءة خطة المزود
        String plan = "تمام، الخطة:\n[{\"agent\":\"acc\",\"task\":\"اعمل جدول مصاريف\"},"
                + "{\"agent\":\"market\",\"task\":\"اكتب بوست عن العرض\"}]";
        List<Agents.Step> steps = Agents.parsePlan(plan, team, "جهز حملة عرض");
        check("plan: خطتين", steps.size() == 2, "size=" + steps.size());
        check("plan: أول وكيل محاسب", steps.size() > 0 && "acc".equals(steps.get(0).agent.id), "");
        check("plan: مهام مقروءة", steps.size() > 0 && steps.get(0).task.contains("مصاريف"), "");
        List<Agents.Step> junk = Agents.parsePlan("مش فاهم", team, "اعمل ميزانية");
        check("plan: خطة مش مفهومة ← وكيل واحد مناسب", junk.size() == 1 && "acc".equals(junk.get(0).agent.id),
                "size=" + junk.size());
        List<Agents.Step> dup = Agents.parsePlan("[{\"agent\":\"acc\",\"task\":\"أ\"},{\"agent\":\"acc\",\"task\":\"ب\"}]",
                team, "ميزانية");
        check("plan: مفيش تكرار لنفس الوكيل", dup.size() == 1, "size=" + dup.size());
        List<Agents.Step> badId = Agents.parsePlan("[{\"agent\":\"ghost\",\"task\":\"x\"}]", team, "اكتب مقال");
        check("plan: وكيل مش موجود ← fallback", badId.size() == 1 && !"ghost".equals(badId.get(0).agent.id), "");

        // 5) تنفيذ ناجح + جدول ← Excel
        clean();
        final String tableReply = "| البند | المبلغ |\n|---|---|\n| إيجار | 5000 |\n| كهرباء | 700 |\n\n[مطلوب] عدد الموظفين.";
        AiClient.handler = (prov, sys, q, cap) -> ok(tableReply);
        Agents.Agent acc = Agents.byId(ctx, "acc");
        Agents.Run run = Agents.run(ctx, prefs, acc, "اعمل جدول مصاريف");
        check("run: نجح", run.ok, run.error);
        check("run: حفظ ملف md", run.saved.contains(".md"), run.saved);
        check("run: حفظ Excel للجدول", run.saved.contains(".xlsx"), run.saved);
        List<Library.Item> items = Library.list(ctx);
        check("run: ملفين في المكتبة", items.size() == 2, "count=" + items.size());
        boolean xlsxOk = false;
        for (Library.Item it : items) {
            if (it.name.endsWith(".xlsx")) {
                byte[] data = Library.bytes(ctx, it.id);
                xlsxOk = data != null && data.length > 1000;
            }
        }
        check("run: ملف xlsx سليم الحجم", xlsxOk, "");
        check("run: تعليمات الوكيل اتبعتت كنظام", AiClient.calls.size() == 1, "calls=" + AiClient.calls.size());
        check("run: سقف التوكنز 3000", !AiClient.caps.isEmpty() && AiClient.caps.get(0) == 3000,
                "cap=" + AiClient.caps);

        // 6) رد طويل
        clean();
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < 400; i++) big.append("سطر رقم ").append(i).append(" في التقرير الطويل.\n");
        final String longReply = big.toString();
        AiClient.handler = (prov, sys, q, cap) -> ok(longReply);
        Agents.Run lr = Agents.run(ctx, prefs, Agents.byId(ctx, "writer"), "اكتب تقرير طويل");
        boolean longSaved = false;
        for (Library.Item it : Library.list(ctx)) {
            byte[] d = Library.bytes(ctx, it.id);
            if (d != null && new String(d, "UTF-8").contains("سطر رقم 399")) longSaved = true;
        }
        check("long: الرد الطويل اتحفظ كامل", lr.ok && longSaved, "len=" + lr.text.length());

        // 7) رد مقصوص
        clean();
        AiClient.handler = (prov, sys, q, cap) -> {
            AiClient.Reply r = ok("نص طويل اتقص");
            r.truncated = true;
            return r;
        };
        Agents.Run tr = Agents.run(ctx, prefs, Agents.byId(ctx, "dev"), "اكتب كود طويل");
        check("truncated: في تنبيه للمستخدم", tr.ok && tr.text.contains("اتقصّ"), tr.text);

        // 8) فشل المزود
        clean();
        AiClient.handler = (prov, sys, q, cap) -> {
            AiClient.Reply r = new AiClient.Reply();
            r.ok = false;
            r.error = "المزود مردّش";
            r.httpCode = 500;
            return r;
        };
        Agents.Run fr = Agents.run(ctx, prefs, Agents.byId(ctx, "acc"), "اعمل ميزانية");
        check("fail: الفشل بيوصل للمستخدم", !fr.ok && fr.error.contains("مردّش"), fr.error);
        check("fail: مفيش ملف اتكتب", Library.list(ctx).isEmpty(), "count=" + Library.list(ctx).size());

        // 9) رد فاضي
        clean();
        AiClient.handler = (prov, sys, q, cap) -> ok("   ");
        Agents.Run er = Agents.run(ctx, prefs, Agents.byId(ctx, "acc"), "اعمل ميزانية");
        check("empty: الرد الفاضي مش نجاح", !er.ok, "ok=" + er.ok + " text='" + er.text + "'");

        // 10) مفيش مفتاح
        clean();
        prefs.keys.clear();
        AiClient.handler = (prov, sys, q, cap) -> ok("مفروض ميتنادى");
        Agents.Run nr = Agents.run(ctx, prefs, Agents.byId(ctx, "acc"), "اعمل ميزانية");
        check("nokey: رسالة مفتاح واضحة", !nr.ok && nr.error.contains("مفتاح"), nr.error);

        // 11) مزود الوكيل مش موجود ← يروح للافتراضي
        clean();
        prefs.keys.put("gemini", "k");
        Agents.Agent groqAgent = Agents.byId(ctx, "market");
        groqAgent.provider = "groq";
        check("provider: يروح للافتراضي لو مفيش مفتاح", "gemini".equals(Agents.providerFor(prefs, groqAgent)),
                Agents.providerFor(prefs, groqAgent));

        // 12) توزيع المهام كامل
        clean();
        final String[] plan2 = {"[{\"agent\":\"acc\",\"task\":\"اعمل جدول تكاليف\"},"
                + "{\"agent\":\"market\",\"task\":\"اكتب بوست عن العرض\"}]"};
        final int[] n = {0};
        AiClient.handler = (prov, sys, q, cap) -> {
            n[0]++;
            if (n[0] == 1) return ok(plan2[0]);
            if (q.contains("تكاليف")) return ok("| البند | المبلغ |\n|---|---|\n| بضاعة | 3000 |");
            return ok("بوست: عرض نهاية السنة — خصم حقيقي.");
        };
        Agents.DistResult dr = Agents.distribute(ctx, prefs, Agents.all(ctx), "جهز حملة عرض نهاية السنة", null);
        check("dist: خطتين", dr.steps.size() == 2, "steps=" + dr.steps.size());
        check("dist: تنفيذين", dr.runs.size() == 2, "runs=" + dr.runs.size());
        int okRuns = 0;
        for (Agents.Run r : dr.runs) if (r.ok) okRuns++;
        check("dist: الاتنين نجحوا", okRuns == 2, "ok=" + okRuns);
        check("dist: ملخص فيه أسماء الوكلاء",
                dr.summary.contains("محاسب") && dr.summary.contains("مسوّق"), dr.summary);
        check("dist: ملف الملخص اتحفظ", dr.summaryFile.endsWith(".md"), dr.summaryFile);
        boolean summaryInLib = false;
        for (Library.Item it : Library.list(ctx)) if (it.name.equals(dr.summaryFile)) summaryInLib = true;
        check("dist: الملخص في المكتبة", summaryInLib, "");
        check("dist: كل ناتج في المكتبة (٣ ملفات على الأقل)", Library.list(ctx).size() >= 3,
                "count=" + Library.list(ctx).size());

        // 13) توزيع والمزود فشل في الخطة ← وكيل واحد
        clean();
        AiClient.handler = (prov, sys, q, cap) -> {
            AiClient.Reply r = new AiClient.Reply();
            r.ok = false;
            r.error = "خطة فشلت";
            return r;
        };
        Agents.DistResult dr2 = Agents.distribute(ctx, prefs, Agents.all(ctx), "اعمل ميزانية شهرية", null);
        check("dist-fallback: وكيل واحد على الأقل", dr2.steps.size() >= 1, "steps=" + dr2.steps.size());
        check("dist-fallback: في رسالة خطأ خطة", !dr2.planError.isEmpty(), dr2.planError);

        // 14) حدود المكتبة
        clean();
        AiClient.handler = (prov, sys, q, cap) -> ok("نص");
        for (int i = 0; i < 5; i++) Agents.run(ctx, prefs, Agents.byId(ctx, "writer"), "مهمة " + i);
        check("library: ٥ ملفات بعد ٥ مهام", Library.list(ctx).size() == 5, "count=" + Library.list(ctx).size());

        // 15) توزيع ووكيل بيفشل
        clean();
        final int[] n2 = {0};
        AiClient.handler = (prov, sys, q, cap) -> {
            n2[0]++;
            if (n2[0] == 1) return ok("[{\"agent\":\"acc\",\"task\":\"جدول تكاليف\"},{\"agent\":\"dev\",\"task\":\"سكربت\"}]");
            if (q.contains("سكربت")) {
                AiClient.Reply r = new AiClient.Reply();
                r.ok = false;
                r.error = "مزود وقع";
                return r;
            }
            return ok("| البند | المبلغ |\n|---|---|\n| أ | 10 |");
        };
        Agents.DistResult dr3 = Agents.distribute(ctx, prefs, Agents.all(ctx), "جهز تكاليف وسكربت", null);
        boolean sawFail = false, sawOk = false;
        for (Agents.Run r : dr3.runs) {
            if (r.ok) sawOk = true;
            else sawFail = true;
        }
        check("dist-mixed: نجاح وفشل مع بعض", sawOk && sawFail, "runs=" + dr3.runs.size());
        check("dist-mixed: الملخص بيقول فشل", dr3.summary.contains("فشل"), dr3.summary);

        // 16) سقف المحادثة ٦٠
        clean();
        for (int i = 0; i < 70; i++) Agents.addMsg(ctx, "acc", i % 2 == 0, "رسالة " + i);
        check("history: محدودة بـ٦٠", Agents.history(ctx, "acc").size() == 60,
                "size=" + Agents.history(ctx, "acc").size());
        check("history: الأحدث محفوظ", Agents.history(ctx, "acc").get(59).text.equals("رسالة 69"), "");

        // 17) اسم وكيل فيه إيموجي ← اسم ملف سليم
        clean();
        Agents.Agent em = new Agents.Agent();
        em.id = "em1";
        em.name = "مصمم 🎨";
        em.role = "تصميم";
        em.instructions = "أنت مصمم. ما تختلقش.";
        Agents.upsert(ctx, em);
        AiClient.handler = (prov, sys, q, cap) -> ok("تصميم بسيط");
        Agents.Run emr = Agents.run(ctx, prefs, Agents.byId(ctx, "em1"), "صمم بوست");
        check("emoji: الوكيل اشتغل", emr.ok, emr.error);
        check("emoji: في ملف اتحفظ", !emr.saved.isEmpty(), emr.saved);
        check("emoji: الملف موجود في المكتبة", Library.list(ctx).size() == 1, "count=" + Library.list(ctx).size());

        // 18) تعليمات فاضية ← النظام بيقول الدور
        Agents.Agent blank = new Agents.Agent();
        blank.id = "b1";
        blank.name = "وكيل فاضي";
        blank.role = "مهمات عامة";
        blank.instructions = "";
        check("blank: النظام فيه الدور", Agents.systemFor(blank).contains("مهمات عامة"), "");

        // 19) خطة بأربع وكلاء ← ٣ بحد أقصى
        List<Agents.Step> many = Agents.parsePlan("[{\"agent\":\"acc\",\"task\":\"1\"},{\"agent\":\"dev\",\"task\":\"2\"},"
                + "{\"agent\":\"market\",\"task\":\"3\"},{\"agent\":\"writer\",\"task\":\"4\"}]",
                Agents.all(ctx), "طلب كبير");
        check("plan: ٣ وكلاء بحد أقصى", many.size() == 3, "size=" + many.size());

        // 20) رد طويل فيه جدول في الآخر ← Excel
        clean();
        StringBuilder tb = new StringBuilder();
        for (int i = 0; i < 60; i++) tb.append("شرح سطر ").append(i).append(".\n");
        tb.append("\n| البند | القيمة |\n|---|---|\n| صافي | 1200 |\n");
        final String withTable = tb.toString();
        AiClient.handler = (prov, sys, q, cap) -> ok(withTable);
        Agents.Run wr = Agents.run(ctx, prefs, Agents.byId(ctx, "acc"), "اعمل تقرير بجدول");
        check("table-late: Excel اتعمل", wr.ok && wr.saved.contains(".xlsx"), wr.saved);

        // 21) وكيل التصميم يولّد صورة حقيقية
        clean();
        ImageGen.fail = false;
        ImageGen.calls = 0;
        AiClient.handler = (prov, sys, q, cap) -> ok("لوجو بسيط بألوان دافئة.");
        Agents.Run vr = Agents.run(ctx, prefs, Agents.byId(ctx, "design"), "اعمل لوجو لمقهى مزاج", true);
        check("visual: نجح", vr.ok, vr.error);
        check("visual: صورة اتولدت", ImageGen.calls == 1, "calls=" + ImageGen.calls);
        check("visual: اسم صورة png", vr.image.endsWith(".png"), vr.image);
        check("visual: الملف في المكتبة", Library.list(ctx).size() == 1, "count=" + Library.list(ctx).size());
        check("visual: التعليق قصير", vr.text.length() < 400, "len=" + vr.text.length());

        // 22) توليد الصورة فشل
        clean();
        ImageGen.fail = true;
        AiClient.handler = (prov, sys, q, cap) -> ok("تعليق");
        Agents.Run vf = Agents.run(ctx, prefs, Agents.byId(ctx, "design"), "اعمل بوست خصم", true);
        check("visual-fail: بيقول الصورة مش اتولدت", vf.text.contains("مش اتولدت"), vf.text);
        ImageGen.fail = false;

        // 23) منع التعريف المتكرر
        Agents.Agent d = Agents.byId(ctx, "design");
        String sysFirst = Agents.systemFor(d, true);
        String sysNext = Agents.systemFor(d, false);
        check("intro: أول رسالة فيها إذن بالتعريف", sysFirst.contains("أول رسالة"), "");
        check("intro: المتابعة فيها منع التعريف", sysNext.contains("ممنوع تعرّف"), "");
        check("intro: المتابعة مش بتطلب تعريف", !sysNext.contains("عرّف بنفسك في سطر"), "");
        check("rules: قاعدة الاثنين موجودة", sysNext.contains("الاثنين"), "");
        check("rules: منع العناوين المرقمة", sysNext.contains("عناوين مرقّمة"), "");
        check("rules: منع سؤال ختامي", sysNext.contains("سؤال ختامي"), "");

        // 24) أسماء ملفات إنجليزية نضيفة
        check("slug: معرّف إنجليزي", Agents.asciiSlug(d).matches("[a-z0-9-]+"), Agents.asciiSlug(d));
        clean();
        AiClient.handler = (prov, sys, q, cap) -> ok("نص");
        Agents.Run nr2 = Agents.run(ctx, prefs, Agents.byId(ctx, "market"), "اعمل خطة", true);
        check("name: اسم الملف نضيف", nr2.saved.matches("agent-[a-z0-9-]+-\\d{8}-\\d{6}\\.md"), nr2.saved);

        // 25) Markdown للنص العادي
        String md = "### عنوان\n**عريض** و `كود` و[رابط](https://x.y)\n- نقطة أولى";
        String plain = Md.plain(md);
        check("md: شال النجوم", !plain.contains("**"), plain);
        check("md: شال الهاش", !plain.contains("#"), plain);
        check("md: شال أقواس الرابط", !plain.contains("]("), plain);
        check("md: ساب النص", plain.contains("عريض") && plain.contains("نقطة أولى"), plain);

        // 26) كشف الطلبات البصرية
        check("visual-detect: لوجو", Agents.wantsVisual(d, "اعمل لوجو"), "");
        check("visual-detect: بوست", Agents.wantsVisual(d, "اعمل بوست خصم"), "");
        check("visual-detect: ميزانية مش صورة", !Agents.wantsVisual(Agents.byId(ctx, "acc"), "اعمل ميزانية شهرية"), "");

        System.out.println("\n== نتيجة: نجح " + pass + " / فشل " + fail);
        for (String f : failures) System.out.println("  ✗ " + f);
    }
}
