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
                "أنت مدير تصميم محترف. بتوصف التصميم بخطوات عملية: التخطيط، الهوامش، الخطوط، "
                        + "وكود الألوان HEX. بتحترم الهوية العربية: خط عربي واضح، اتجاه من اليمين لليسار، "
                        + "ومساحة آمنة للنص. ما تدّعيش إنك شفت تصميم — بتوصف وتقترح بس.", "gemini"));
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
                        + "بتحافظ على اللهجة اللي يطلبها المستخدم. ما تنسبش كلام لحد مش موثّق.", "gemini"));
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
                out.add(m);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void addMsg(Context c, String id, boolean user, String text) {
        List<Msg> list = history(c, id);
        Msg m = new Msg();
        m.user = user;
        m.text = text == null ? "" : text;
        m.ts = System.currentTimeMillis();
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
                arr.put(o);
            }
            sp(c).edit().putString("chat_" + id, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    // ---------- التشغيل ----------

    /** نظام الوكيل: تعليماته + قواعد التطبيق. */
    public static String systemFor(Agent a) {
        return "أنت وكيل اسمه «" + a.name + "» ودوره: " + a.role + "، جوه تطبيق «مساعدي» على موبايل أندرويد.\n"
                + "تعليماتك:\n" + a.instructions + "\n\n"
                + "قواعد عامة: اكتب بالعربي الواضح. ما تختلقش أرقام أو أسماء أو مصادر أو شهادات. "
                + "اللي مش معروف اكتبه «[مطلوب]» أو اسأل سؤال واحد قصير. "
                + "ردودك جاهزة للاستخدام: عناوين ونقاط، أو جدول Markdown لو الطلب جدول. "
                + "ما تدّعيش إنك نفّذت حاجة خارج المحادثة.";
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
    }

    /** ينفّذ مهمة الوكيل ويحفظ الناتج في مكتبة الملفات تلقائيًا. */
    public static Run run(Context c, Prefs p, Agent a, String task) {
        Run out = new Run();
        String prov = providerFor(p, a);
        if (prov.isEmpty()) {
            out.error = "مفيش مفتاح مزود — افتح الإعدادات وحط مفتاح (Gemini مجاني).";
            return out;
        }
        String key = p.apiKey(prov);
        String model = p.model(prov);
        AiClient.Reply r = AiClient.askAs(prov, key, model, promptFor(a, task), systemFor(a),
                p.aiTimeoutSec());
        if (!r.ok) {
            out.error = r.error == null || r.error.isEmpty() ? "المزود مردّش" : r.error;
            return out;
        }
        out.ok = true;
        out.text = r.text == null ? "" : r.text.trim();
        out.saved = fileOutput(c, a, task, out.text);
        return out;
    }

    /** يحفظ ناتج الوكيل في مكتبة الملفات (Markdown، وExcel لو فيه جدول). */
    static String fileOutput(Context c, Agent a, String task, String text) {
        try {
            String slug = a.name.replaceAll("\\s+", "-");
            String stamp = Exports.stamp();
            String md = "# " + a.name + " — " + a.role + "\n\n"
                    + "**المهمة:** " + (task == null ? "" : task) + "\n\n" + text + "\n";
            String name = "agent-" + slug + "-" + stamp + ".md";
            Library.add(c, name, "text/markdown", md.getBytes("UTF-8"));
            String extra = "";
            try {
                TableParser.Table t = TableParser.detect(text);
                if (t != null && t.rows != null && t.rows.size() > 1) {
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

    public static String providerLabel(String id) {
        if (id == null || id.isEmpty()) return "الافتراضي";
        return Providers.get(id).label;
    }

    public static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
