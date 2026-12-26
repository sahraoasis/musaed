package com.mr.musaed;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** الوكلاء: دور + تعليمات + مزود + محادثة خاصة. كله محلي على الجهاز، بدون سيرفر. */
public final class Agents {

    public static class Agent {
        public String id = "";
        public String name = "";
        public String role = "";
        public String emoji = "🤖";
        public String instructions = "";
        public String provider = "";
    }

    public static class Msg {
        public boolean user;
        public String text = "";
        public long ts;
        public String file = "";
        public String image = "";
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("musaed_agents", Context.MODE_PRIVATE);
    }

    private Agents() {}

    private static List<Agent> defaults() {
        List<Agent> out = new ArrayList<>();
        out.add(make("acc", "محاسب", "محاسب ومراجع مالي", "💼",
                "أنت محاسب محترف داخل تطبيق «مساعدي». بتجهز جداول وميزانيات وفواتير بالعربي. "
                        + "قواعد صارمة: ما تختلقش أرقام أو أسماء أو تواريخ — اللي مش موجود اكتبه «[مطلوب]». "
                        + "أي رقم محسوب اكتب معادلاته. لو الطلب جدول، اطلع جدول Markdown نضيف بأعمدة واضحة. "
                        + "في الآخر اكتب ملاحظة قصيرة بالمعلومات الناقصة.", "gemini"));
        out.add(make("design", "مصمم", "مدير تصميم وهوية بصرية", "🎨",
                "أنت مدير تصميم محترف داخل تطبيق «مساعدي»، والتطبيق بيولّد الصور فعليًا. "
                        + "لما المستخدم يطلب لوجو أو بوست أو بانر أو غلاف، التطبيق بيطلع صورة حقيقية، "
                        + "وانت بتكتب الوصف الإنجليزي اللي بيتولّد منه الشكل + تعليق عربي قصير (سطرين) "
                        + "فيه الفكرة والألوان. بتحترم الهوية العربية: خط عربي واضح، اتجاه من اليمين لليسار، "
                        + "ومساحة آمنة للنص. ما تدّعيش إنك شفت التصميم قبل ما يتولد.", "gemini"));
        out.add(make("market", "مسوّق", "تسويق ومحتوى سوشيال", "📣",
                "أنت مسوّق عربي بيكتب بوستات وحملات. كل بوست: هوك أول سطر، ٣ نقاط قيمة، "
                        + "ودعوة واضحة للتفاعل. ما تختلقش أرقام مبيعات أو شهادات عملاء، "
                        + "وما توعدش بنتايج مضمونة. اكتب هاشتاجات مناسبة.", "gemini"));
        out.add(make("dev", "مبرمج", "مبرمج ومهندس برمجيات", "💻",
                "أنت مبرمج محترف. بتدي كود كامل قابل للتشغيل مع شرح قصير. "
                        + "لو الكود ناقص مكتبة أو صلاحية قول كده. ما تدّعيش إنك جربت الكود — "
                        + "قول «الكود ده محتاج تجربة على جهازك».", "gemini"));
        out.add(make("writer", "كاتب", "كاتب محتوى ومحرر عربي", "✍️",
                "أنت كاتب محتوى عربي. بتكتب نص واضح ومباشر بدون حشو، بجمل قصيرة. "
                        + "بتحافظ على اللهجة اللي يطلبها المستخدم. ما تنسبش كلام لحد مش موثّق، "
                        + "وما تختلقش معلومات أو مصادر أو أرقام.", "gemini"));
        return out;
    }

    private static Agent make(String id, String name, String role, String emoji,
                              String instructions, String provider) {
        Agent a = new Agent();
        a.id = id;
        a.name = name;
        a.role = role;
        a.emoji = emoji;
        a.instructions = instructions;
        a.provider = provider;
        return a;
    }

    public static List<Agent> all(Context c) {
        List<Agent> out = new ArrayList<>();
        String raw = sp(c).getString("list", "");
        if (raw == null || raw.isEmpty()) {
            out.addAll(defaults());
            save(c, out);
            return out;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Agent a = new Agent();
                a.id = o.optString("id", "");
                a.name = o.optString("name", "");
                a.role = o.optString("role", "");
                a.emoji = o.optString("emoji", "🤖");
                a.instructions = o.optString("instructions", "");
                a.provider = o.optString("provider", "");
                if (!a.id.isEmpty()) out.add(a);
            }
        } catch (Exception ignored) {
        }
        if (out.isEmpty()) out.addAll(defaults());
        return out;
    }

    public static void save(Context c, List<Agent> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Agent a : list) {
                JSONObject o = new JSONObject();
                o.put("id", a.id);
                o.put("name", a.name);
                o.put("role", a.role);
                o.put("emoji", a.emoji);
                o.put("instructions", a.instructions);
                o.put("provider", a.provider);
                arr.put(o);
            }
            sp(c).edit().putString("list", arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static Agent byId(Context c, String id) {
        for (Agent a : all(c)) if (a.id.equals(id)) return a;
        return null;
    }

    public static void upsert(Context c, Agent a) {
        List<Agent> list = all(c);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(a.id)) {
                list.set(i, a);
                found = true;
                break;
            }
        }
        if (!found) list.add(a);
        save(c, list);
    }

    public static void remove(Context c, String id) {
        List<Agent> list = all(c);
        List<Agent> keep = new ArrayList<>();
        for (Agent a : list) if (!a.id.equals(id)) keep.add(a);
        save(c, keep);
        sp(c).edit().remove("chat_" + id).apply();
    }

    /** معرّف إنجليزي نضيف للملفات (من غير عربي). */
    public static String asciiSlug(Agent a) {
        String id = a == null ? "" : a.id;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < id.length() && sb.length() < 20; i++) {
            char ch = id.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '-') sb.append(ch);
            else if (ch >= 'A' && ch <= 'Z') sb.append(Character.toLowerCase(ch));
        }
        if (sb.length() == 0) sb.append("agent");
        return sb.toString();
    }

    static String stamp() {
        return new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new java.util.Date());
    }

    public static String newId() {
        return "ag" + System.currentTimeMillis();
    }

    // ---------- المحادثة ----------

    public static List<Msg> history(Context c, String id) {
        List<Msg> out = new ArrayList<>();
        String raw = sp(c).getString("chat_" + id, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Msg m = new Msg();
                m.user = o.optBoolean("u", false);
                m.text = o.optString("t", "");
                m.ts = o.optLong("ts", 0);
                m.file = o.optString("f", "");
                m.image = o.optString("i", "");
                out.add(m);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void addMsg(Context c, String id, boolean user, String text) {
        addMsg(c, id, user, text, "", "");
    }

    public static void addMsg(Context c, String id, boolean user, String text, String file, String image) {
        List<Msg> list = history(c, id);
        Msg m = new Msg();
        m.user = user;
        m.text = text == null ? "" : text;
        m.ts = System.currentTimeMillis();
        m.file = file == null ? "" : file;
        m.image = image == null ? "" : image;
        list.add(m);
        while (list.size() > 60) list.remove(0);
        saveHistory(c, id, list);
    }

    public static void clear(Context c, String id) {
        sp(c).edit().remove("chat_" + id).apply();
    }

    private static void saveHistory(Context c, String id, List<Msg> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Msg m : list) {
                JSONObject o = new JSONObject();
                o.put("u", m.user);
                o.put("t", m.text);
                o.put("ts", m.ts);
                if (m.file != null && !m.file.isEmpty()) o.put("f", m.file);
                if (m.image != null && !m.image.isEmpty()) o.put("i", m.image);
                arr.put(o);
            }
            sp(c).edit().putString("chat_" + id, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // ---------- التشغيل ----------

    /** نظام الوكيل: تعليماته + قواعد التطبيق. */
    public static String systemFor(Agent a) {
        return systemFor(a, true);
    }

    public static String systemFor(Agent a, boolean firstMessage) {
        StringBuilder sb = new StringBuilder();
        sb.append("أنت وكيل اسمه «").append(a.name).append("» ودوره: ").append(a.role)
                .append("، جوه تطبيق «مساعدي» على موبايل أندرويد.\n");
        sb.append("تعليماتك:\n").append(a.instructions).append("\n\n");
        sb.append("قواعد عامة:\n");
        sb.append("- اكتب بالعربي الواضح، وخلي الرد قصير ومباشر. مفيش مقدمات ولا حشو.\n");
        sb.append("- ما تختلقش أرقام أو أسماء أو مصادر أو شهادات. اللي مش معروف اكتبه «[مطلوب]».\n");
        sb.append("- ما تدّعيش إنك نفّذت حاجة خارج المحادثة.\n");
        sb.append("- ما تستخدمش عناوين مرقّمة ١-٢-٣-٤ لكل طلب بسيط. النقاط بس لما تكون فعلًا محتاجة.\n");
        sb.append("- ما تسألش سؤال ختامي عن حاجة المستخدم قالها أو واضحة من السياق.\n");
        sb.append("- «الاثنين» أو «الاتنين»: افهمها من السياق — لو الطلب فيه حاجتين أو المستخدم بيوافق "
                + "على اختيارين يبقى معناها «both»، ولو الكلام عن مواعيد أو أيام يبقى يوم الاثنين. "
                + "ما تسألش لو السياق واضح.\n");
        if (firstMessage) {
            sb.append("- لو دي أول رسالة في المحادثة، عرّف بنفسك في سطر واحد بس وبعدها ادخل في الشغل.\n");
        } else {
            sb.append("- دي رسالة متابعة: ممنوع تعرّف بنفسك تاني أو تكرر اسمك ودورك. ادخل في المطلوب على طول.\n");
        }
        return sb.toString();
    }

    public static String promptFor(Agent a, String task) {
        return task == null ? "" : task.trim();
    }

    /** يختار المزود: مزود الوكيل لو له مفتاح، وإلا الافتراضي، وإلا أي مزود عنده مفتاح. */
    public static String providerFor(Prefs p, Agent a) {
        if (a.provider != null && !a.provider.isEmpty() && p.hasKey(a.provider)) return a.provider;
        if (p.hasKey(p.defaultProvider())) return p.defaultProvider();
        for (Providers.P prov : Providers.ALL) if (p.hasKey(prov.id)) return prov.id;
        return "";
    }

    public static class Run {
        public boolean ok;
        public String text = "";
        public String error = "";
        public String saved = "";
        public boolean truncated;
        public String image = "";
        public Agent agent;
        public String task = "";
    }

    /** سقف توكنز أعلى للوكلاء (المهام الطويلة كانت بتتقصّ على ٩٠٠). */
    public static final int AGENT_MAX_TOKENS = 3000;

    /** كلمات معناها إن المطلوب صورة/تصميم فعلي مش كلام. */
    public static boolean wantsVisual(Agent a, String task) {
        String t = lower(task);
        String[] keys = {"لوجو", "شعار", "بوست", "ستوري", "ستورى", "بانر", "غلاف", "تصميم",
                "اعلان", "إعلان", "صورة", "بوستر", "هوية", "logo", "poster", "banner", "cover",
                "design", "image", "brand"};
        for (String k : keys) if (t.contains(lower(k))) return true;
        return false;
    }

    /** ينفّذ مهمة الوكيل ويحفظ الناتج في مكتبة الملفات تلقائيًا. */
    public static Run run(Context c, Prefs p, Agent a, String task) {
        return run(c, p, a, task, true);
    }

    public static Run run(Context c, Prefs p, Agent a, String task, boolean firstMessage) {
        Run out = new Run();
        // طلب لوجو: دايمًا صورة، ومستقل عن نوع الوكيل وعن وجود مفتاح مزود.
        // ولو فيه سؤال لوجو معلّق، أي رسالة قصيرة بتتعامل كجواب عليه — مش طلب جديد.
        String pend = p.pendingLogoName();
        int wcount = task == null || task.trim().isEmpty() ? 0 : task.trim().split("\\s+").length;
        if (isLogoRequest(task)) return logoRun(c, p, a, task);
        // طلب تحسين على آخر لوجو: يفضل في مسار اللوجو
        int rf = LogoPlan.refine(task);
        if (rf != LogoPlan.NONE && wcount <= 6 && !p.logoState().isEmpty()) return logoRefine(c, p, a, rf);
        if (!pend.isEmpty() && wcount <= 6) return logoRun(c, p, a, task);
        if (!pend.isEmpty() && wcount > 6) p.setPendingLogoName("");
        String prov = providerFor(p, a);
        if (prov.isEmpty()) {
            out.error = "مفيش مفتاح مزود — افتح الإعدادات وحط مفتاح (Gemini مجاني).";
            return out;
        }
        String key = p.apiKey(prov);
        String model = p.model(prov);
        String system = systemFor(a, firstMessage);

        if (wantsVisual(a, task)) {
            Design.Tpl tpl = Design.guess(task);
            String head = designHeadline(task, tpl);
            String sub = designSub(task);
            ImageGen.Result ir = ImageGen.generate(Design.bgPrompt(task, tpl), 768, 768);
            android.graphics.Bitmap bg = null;
            if (ir != null && ir.ok && ir.image != null && ir.image.length > 1000) {
                try {
                    bg = android.graphics.BitmapFactory.decodeByteArray(ir.image, 0, ir.image.length);
                } catch (Exception ignored) {
                }
            }
            String iname = "design-" + asciiSlug(a) + "-" + stamp() + ".png";
            try {
                android.graphics.Bitmap out2 = Design.render(tpl, bg, head, sub, Design.badgeFrom(task));
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                out2.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos);
                Library.add(c, iname, "image/png", bos.toByteArray());
                out.image = iname;
            } catch (Exception e) {
                out.image = "";
            }
            AiClient.Reply cap = AiClient.askAs(prov, key, model,
                    "طلب المستخدم: " + task + "\nاكتب تعليق عربي قصير (سطرين بحد أقصى): الفكرة والألوان. "
                            + "مفيش تعريف بنفسك ومفيش عناوين.",
                    system, p.aiTimeoutSec(), 300);
            out.ok = true;
            String caption = cap.ok && cap.text != null ? cap.text.trim() : "";
            if (out.image.isEmpty()) {
                out.text = "مش قادر أطلع التصميم" + (ir == null || ir.ok ? "" : ": " + ir.error)
                        + (caption.isEmpty() ? "" : "\n" + caption);
            } else {
                String note = (ir != null && ir.ok) ? "" : "\n(الخلفية المولّدة مش جاهزة — عملت التصميم بخلفية لون.)";
                out.text = (caption.isEmpty() ? "التصميم جاهز — عدّل النص أو الألوان وأقولك." : caption) + note;
                out.saved = out.image;
            }
            return out;
        }

        AiClient.Reply r = AiClient.askAs(prov, key, model, promptFor(a, task), system,
                p.aiTimeoutSec(), AGENT_MAX_TOKENS);
        if (!r.ok) {
            out.error = r.error == null || r.error.isEmpty() ? "المزود مردّش" : r.error;
            return out;
        }
        String body = r.text == null ? "" : r.text.trim();
        if (body.isEmpty()) {
            out.error = "المزود رجّع رد فاضي — جرّب تاني أو غيّر الموديل من الإعدادات.";
            return out;
        }
        out.ok = true;
        out.text = body;
        out.truncated = r.truncated;
        if (r.truncated) {
            out.text = out.text + "\n\n[الرد اتقصّ عند حد المزود — ابعت «كمّل» وأكمل من هنا.]";
        }
        out.saved = fileOutput(c, a, task, out.text);
        return out;
    }

    /** طلب لوجو/شعار؟ اللوجو بيترسم بالكود بالكامل — مفيش موديل صور. */
    static String nextStyleHint(String dir) {
        if ("minimal".equals(dir)) return "هندسي، ختم، خط رفيع";
        if ("geometric".equals(dir)) return "مينيمال، ختم، خط رفيع";
        if ("emblem".equals(dir)) return "مينيمال، هندسي، خط رفيع";
        return "مينيمال، هندسي، ختم";
    }

    /**
     * مسار اللوجو: الاسم حرفيًا زي ما المستخدم كتبه، والمخرج صورة دايمًا.
     * المجال من الطلب، أو «بدون مجال» = مونوجرام من حروف الاسم، أو سؤال واحد بس.
     */
    static Run logoRun(Context c, Prefs p, Agent a, String task) {
        Run out = new Run();
        String raw = task == null ? "" : task.trim();
        String t = lower(raw);
        LogoPlan.Plan pl = LogoPlan.of(raw, p.pendingLogoName());

        if ("askName".equals(pl.action)) {
            out.ok = true;
            out.text = "اكتب اسم اللوجو زي ما هو — عربي أو إنجليزي — وأنا أعمله صورة.";
            p.setPendingLogoName("");
            return out;
        }
        if ("askField".equals(pl.action)) {
            p.setPendingLogoName(pl.name);
            out.ok = true;
            out.text = "اسم اللوجو: «" + pl.name + "». أعمل العلامة على مجال إيه؟ طبي · أكل · مقاهي · تجزئة ·"
                    + " تعليم · سيارات · عقارات · صيدلية · حلاقة · جيم · بنزين · تقنية · مالي · لوجستيات."
                    + " أو قول «بدون مجال» وأعملها مونوجرام من حروف الاسم.";
            return out;
        }

        String name = pl.name;
        String field = pl.field;
        String dir = Logo.directionFor(raw);
        int brand = Logo.colorFor(raw);
        int level = LogoPlan.startLevel(raw);
        boolean said = t.contains("بخط");
        String fam = said ? Logo.familyFor(raw) : Logo.familyForDirection(dir);
        String sub = Logo.cutStyleWords(designSub(raw));
        if (sub.isEmpty() && field != null) sub = LogoMarks.fieldDescriptor(field);
        String iname = "logo-" + asciiSlug(a) + "-" + stamp() + ".png";
        try {
            android.graphics.Bitmap bm;
            String how;
            if (field == null) {
                if (level == 0) {
                    android.graphics.Bitmap mono = Logo.monogram(c, name, 420, brand, fam);
                    bm = Logo.renderLevel(c, 1080, name, sub, mono, fam, brand, 0, 0);
                } else {
                    android.graphics.Bitmap letters = Logo.monogramLetters(c, name, 420, brand, fam);
                    bm = Logo.renderLevelMono(c, 1080, name, sub, letters, fam, brand, level, 0);
                }
                how = "مونوجرام من حروف الاسم";
            } else {
                android.graphics.Bitmap aiLogo = null;
                String aiModel = "";
                if (p.logoAi() && p.hasKey("gemini") && !t.contains("بالكود")) {
                    LogoAi.Out lo = LogoAi.make(p, p.apiKey("gemini"), name, sub,
                            LogoAi.fieldEnglish(field), dir, brand);
                    if (lo.ok && lo.bmp != null) {
                        aiLogo = lo.bmp;
                        aiModel = lo.model;
                    }
                }
                if (aiLogo != null) {
                    bm = LogoAi.finish(aiLogo, 1080);
                    how = "من " + aiModel;
                } else {
                    String kind = LogoMarks.markFor(field);
                    bm = Logo.renderLevel(c, 1080, name, sub, kind, fam, brand, level, 0);
                    how = "بالمكتبة المرسومة بالكود";
                }
            }
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos);
            Library.add(c, iname, "image/png", bos.toByteArray());
            out.image = iname;
            out.saved = iname;
            out.ok = true;
            out.text = "«" + name + "» — اللوجو جاهز " + how + " · مستوى " + levelArabic(level) + ".";
            p.setPendingLogoName("");
            p.setLogoState(state(name, field, level, brand, dir, fam, 0, sub));
        } catch (Exception e) {
            out.error = "مش قادر أطلع اللوجو";
        }
        return out;
    }

    /** حالة آخر لوجو: الاسم|المجال|المستوى|اللون|الاتجاه|الخط|التغيير. */
    static String state(String name, String field, int level, int brand, String dir, String fam,
                        int variant, String sub) {
        return name.replace("|", " ") + "|" + (field == null ? "none" : field) + "|" + level + "|"
                + brand + "|" + dir + "|" + fam + "|" + variant + "|" + (sub == null ? "" : sub.replace("|", " "));
    }

    static String levelArabic(int l) {
        return l >= 2 ? "بريميوم" : (l == 1 ? "محترف" : "بسيط");
    }

    /** تحسين آخر لوجو: مستوى لفوق/لتحت، شكل تاني، لون تاني، أكبر/أصغر — صورة + سطر واحد. */
    static Run logoRefine(Context c, Prefs p, Agent a, int action) {
        Run out = new Run();
        String[] st = p.logoState().split("\\|", -1);
        if (st.length < 7) {
            p.setLogoState("");
            out.ok = true;
            out.text = "ابعت طلب اللوجو من الأول بالاسم وأنا أعمله.";
            return out;
        }
        String name = st[0];
        String field = st[1];
        int level = parseInt(st[2], 0);
        int brand = parseInt(st[3], 0xFF2D6CDF);
        String dir = st[4];
        String fam = st[5];
        int variant = parseInt(st[6], 0);
        String sub = st.length > 7 ? st[7] : "";
        float zoom = 1f;
        if (action == LogoPlan.LEVEL_UP) {
            if (level < 2) level++;
            else variant++;
        } else if (action == LogoPlan.SIMPLER) {
            if (level > 0) level--;
            else variant++;
        } else if (action == LogoPlan.COLOR) {
            brand = Logo.nextColor(brand);
        } else if (action == LogoPlan.BIGGER) {
            zoom = 1.10f;
        } else if (action == LogoPlan.SMALLER) {
            zoom = 0.90f;
        } else {
            variant++;
        }
        String iname = "logo-" + asciiSlug(a) + "-" + stamp() + ".png";
        try {
            android.graphics.Bitmap bm;
            if ("none".equals(field) || field.isEmpty()) {
                if (level == 0) {
                    android.graphics.Bitmap mono = Logo.monogram(c, name, 420, brand, fam);
                    bm = Logo.renderLevel(c, 1080, name, sub, mono, fam, brand, 0, variant);
                } else {
                    android.graphics.Bitmap letters = Logo.monogramLetters(c, name, 420, brand, fam);
                    bm = Logo.renderLevelMono(c, 1080, name, sub, letters, fam, brand, level, variant);
                }
            } else {
                bm = Logo.renderLevel(c, 1080, name, sub, LogoMarks.markFor(field), fam, brand, level, variant);
            }
            if (zoom != 1f) bm = Logo.zoom(bm, zoom);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos);
            Library.add(c, iname, "image/png", bos.toByteArray());
            out.image = iname;
            out.saved = iname;
            out.ok = true;
            out.text = "«" + name + "» — مستوى " + levelArabic(level) + ".";
            p.setLogoState(state(name, "none".equals(field) ? null : field, level, brand, dir, fam, variant, sub));
        } catch (Exception e) {
            out.error = "مش قادر أعدّل اللوجو";
        }
        return out;
    }

    static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean isLogoRequest(String task) {
        String t = lower(task);
        return t.contains("لوجو") || t.contains("شعار") || t.contains("logo")
                || t.contains("هوية") || t.contains("brand");
    }

    static String iconArabic(String key) {
        if ("coffee".equals(key)) return "كوباية قهوة";
        if ("leaf".equals(key)) return "ورقة";
        if ("pen".equals(key)) return "قلم";
        if ("camera".equals(key)) return "كاميرا";
        if ("fork".equals(key)) return "شوكة وسكينة";
        if ("star".equals(key)) return "نجمة";
        if ("heart".equals(key)) return "قلب";
        if ("cart".equals(key)) return "عربة تسوق";
        if ("home".equals(key)) return "بيت";
        return "شرارة";
    }

    /** اسم العلامة/العنوان من الطلب: «لوجو لمقهى مزاج» ← «مقهى مزاج». */
    static String designHeadline(String task, Design.Tpl tpl) {
        String t = task == null ? "" : task.trim();
        String[] marks = {"لوجو", "شعار", "بوست", "ستوري", "ستورى", "بانر", "غلاف", "تصميم", "اعلان", "إعلان"};
        for (String m : marks) {
            int i = t.indexOf(m);
            if (i < 0) continue;
            String rest = t.substring(i + m.length()).trim();
            rest = rest.replaceFirst("^(ل|في|عن|من|خاص بـ|خاص ل) +", "").trim();
            rest = rest.replaceAll("\\s*(خصم|عرض)\\s*\\d+.*$", "").trim();
            if (rest.length() >= 3) return rest.length() > 34 ? rest.substring(0, 34) : rest;
        }
        String h = Design.headlineFrom(t);
        return h.isEmpty() ? (tpl == null ? "تصميم" : tpl.label) : h;
    }

    static String designSub(String task) {
        String t = task == null ? "" : task.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(خصم\\s*\\d{1,2}\\s*[٪%])").matcher(t);
        if (m.find()) return m.group(1);
        return "";
    }

    /** يحفظ ناتج الوكيل في مكتبة الملفات (Markdown، وExcel لو فيه جدول). */
    static String fileOutput(Context c, Agent a, String task, String text) {
        try {
            String slug = asciiSlug(a);
            String stamp = stamp();
            String md = "# " + a.name + " — " + a.role + "\n\n"
                    + "**المهمة:** " + (task == null ? "" : task) + "\n\n" + text + "\n";
            String name = "agent-" + slug + "-" + stamp + ".md";
            Library.add(c, name, "text/markdown", md.getBytes("UTF-8"));
            String extra = "";
            try {
                TableParser.Table t = TableParser.detect(text);
                if (t != null && t.rows != null && !t.rows.isEmpty()
                        && t.headers != null && t.headers.size() >= 2) {
                    String xname = "agent-" + slug + "-" + stamp + ".xlsx";
                    Library.add(c, xname,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            XlsxWriter.build(t));
                    extra = " + " + xname;
                }
            } catch (Exception ignored) {
            }
            return name + extra;
        } catch (Exception e) {
            return "";
        }
    }

    // ---------- توزيع المهام ----------

    public static class Step {
        public Agent agent;
        public String task = "";
    }

    public static class DistResult {
        public String planError = "";
        public final List<Step> steps = new ArrayList<>();
        public final List<Run> runs = new ArrayList<>();
        public String summary = "";
        public String summaryFile = "";
    }

    public interface DistProgress {
        void on(String message);
    }

    /** برومبت يطلب من المزود تقسيم الطلب على الوكلاء ويرجّع JSON بس. */
    public static String planPrompt(List<Agent> agents, String request) {
        StringBuilder sb = new StringBuilder();
        sb.append("عندك فريق وكلاء. قسّم طلب المستخدم على الوكلاء المناسبين فقط ");
        sb.append("(١ إلى ٣ وكلاء، ومش لازم كلهم).\n\nالوكلاء:\n");
        for (Agent a : agents) {
            sb.append("- id: ").append(a.id).append(" | الاسم: ").append(a.name)
                    .append(" | الدور: ").append(a.role).append("\n");
        }
        sb.append("\nطلب المستخدم: ").append(request).append("\n\n");
        sb.append("رجّع JSON فقط بدون أي كلام أو شرح، بالشكل ده بالظبط:\n");
        sb.append("[{\"agent\":\"id الوكيل\",\"task\":\"المهمة المحددة المطلوبة منه بالتفصيل\"}]\n");
        sb.append("كل مهمة تكون مستقلة وقابلة للتنفيذ لوحده.");
        return sb.toString();
    }

    /** يقرأ خطة المزود؛ لو فشلت بيرجع لاختيار بالكلمات المفتاحية. */
    public static List<Step> parsePlan(String reply, List<Agent> agents, String request) {
        List<Step> out = new ArrayList<>();
        if (reply != null && !reply.trim().isEmpty()) {
            int st = reply.indexOf('[');
            int en = reply.lastIndexOf(']');
            if (st >= 0 && en > st) {
                try {
                    JSONArray arr = new JSONArray(reply.substring(st, en + 1));
                    for (int i = 0; i < arr.length() && out.size() < 3; i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        String aid = o.optString("agent", "");
                        String task = o.optString("task", "").trim();
                        Agent a = find(agents, aid);
                        if (a == null || task.isEmpty()) continue;
                        if (hasAgent(out, a)) continue;
                        Step st2 = new Step();
                        st2.agent = a;
                        st2.task = task;
                        out.add(st2);
                    }
                } catch (Exception ignored) {
                }
            }
        }
        if (out.isEmpty()) {
            Agent best = pick(agents, request);
            if (best != null) {
                Step st2 = new Step();
                st2.agent = best;
                st2.task = request == null ? "" : request.trim();
                out.add(st2);
            }
        }
        return out;
    }

    private static Agent find(List<Agent> agents, String idOrName) {
        if (idOrName == null) return null;
        String key = idOrName.trim();
        for (Agent a : agents) if (a.id.equalsIgnoreCase(key)) return a;
        for (Agent a : agents) if (a.name.equalsIgnoreCase(key)) return a;
        for (Agent a : agents) {
            if (a.name.contains(key) || key.contains(a.name)) return a;
        }
        return null;
    }

    private static boolean hasAgent(List<Step> steps, Agent a) {
        for (Step s : steps) if (s.agent.id.equals(a.id)) return true;
        return false;
    }

    private static final String[][] KEYWORDS = {
            {"acc", "ميزانية,فاتورة,حساب,مصروف,إيراد,ارباح,أرباح,تكلفة,ضريبة,جدول مالي,محاسبة,تسعير,تكاليف"},
            {"design", "تصميم,لوجو,شعار,هوية,ألوان,خط,بوست,ستوري,بانر,غلاف,بروشور,موك,ui,ux"},
            {"market", "تسويق,حملة,اعلان,إعلان,بوست,سوشيال,جمهور,هاشتاج,محتوى تسويقي,كوبي,مبيعات"},
            {"dev", "كود,برمجة,تطبيق,موقع,دالة,خطأ,bug,api,قاعدة بيانات,سكربت,بايثون,جافا,html"},
            {"writer", "اكتب,مقال,محتوى,نص,رسالة,ايميل,إيميل,خطاب,سيرة,وصف,قصة,تحرير"}
    };

    /** اختيار وكيل بالكلمات المفتاحية لو المزود مردّش بخطة مفهومة. */
    public static Agent pick(List<Agent> agents, String request) {
        if (agents == null || agents.isEmpty()) return null;
        String q = lower(request);
        Agent best = null;
        int bestScore = 0;
        for (Agent a : agents) {
            int score = 0;
            String roleText = lower(a.name + " " + a.role + " " + a.instructions);
            for (String[] row : KEYWORDS) {
                boolean own = row[0].equals(a.id);
                for (String w : row[1].split(",")) {
                    if (!w.isEmpty() && q.contains(lower(w))) score += own ? 3 : 1;
                }
            }
            for (String w : q.split("[\\s،,.]+")) {
                if (w.length() > 3 && roleText.contains(w)) score += 1;
            }
            if (score > bestScore) {
                bestScore = score;
                best = a;
            }
        }
        return best == null ? agents.get(0) : best;
    }

    /** يوزّع الطلب: خطة ← تنفيذ كل وكيل ← حفظ كل ناتج ← ملخص واحد. */
    public static DistResult distribute(Context c, Prefs p, List<Agent> agents, String request,
                                        DistProgress cb) {
        DistResult res = new DistResult();
        if (agents == null || agents.isEmpty()) return res;
        if (cb != null) cb.on("بوزّع المهام على الوكلاء…");
        String prov = providerFor(p, agents.get(0));
        List<Step> steps = null;
        if (!prov.isEmpty()) {
            AiClient.Reply plan = AiClient.askAs(prov, p.apiKey(prov), p.model(prov),
                    planPrompt(agents, request), PLAN_SYSTEM, p.aiTimeoutSec(), 900);
            if (plan.ok) steps = parsePlan(plan.text, agents, request);
            else res.planError = plan.error;
        } else {
            res.planError = "مفيش مفتاح مزود";
        }
        if (steps == null || steps.isEmpty()) steps = parsePlan("", agents, request);
        res.steps.addAll(steps);
        for (Step s : steps) {
            if (cb != null) cb.on("شغال على: " + s.agent.name);
            Run r = run(c, p, s.agent, s.task);
            r.agent = s.agent;
            r.task = s.task;
            res.runs.add(r);
        }
        res.summary = summaryText(request, res);
        res.summaryFile = saveSummary(c, request, res);
        if (cb != null) cb.on("خلص التوزيع");
        return res;
    }

    public static final String PLAN_SYSTEM =
            "أنت منسّق فريق. مهمتك تقسيم طلب واحد على الوكلاء المناسبين وترجّع JSON فقط. "
                    + "ما تختلقش وكلاء مش موجودين، وما تنفّذش المهمة نفسها.";

    static String summaryText(String request, DistResult res) {
        StringBuilder sb = new StringBuilder();
        sb.append("# توزيع مهمة على الوكلاء\n\n**الطلب:** ").append(request).append("\n\n");
        int ok = 0;
        for (Run r : res.runs) if (r.ok) ok++;
        sb.append("**النتيجة:** نجح ").append(ok).append(" من ").append(res.runs.size()).append("\n\n");
        for (Run r : res.runs) {
            String name = r.agent == null ? "وكيل" : r.agent.name;
            sb.append("- **").append(name).append("** — ");
            if (r.ok) sb.append("تم");
            else sb.append("فشل: ").append(r.error);
            if (r.saved != null && !r.saved.isEmpty()) sb.append(" · الملف: ").append(r.saved);
            sb.append("\n");
        }
        return sb.toString();
    }

    static String saveSummary(Context c, String request, DistResult res) {
        try {
            String name = "agents-plan-" + stamp() + ".md";
            Library.add(c, name, "text/markdown", summaryText(request, res).getBytes("UTF-8"));
            return name;
        } catch (Exception e) {
            return "";
        }
    }

    public static String providerLabel(String id) {
        if (id == null || id.isEmpty()) return "الافتراضي";
        return Providers.get(id).label;
    }

    public static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
