package com.mr.musaed;

/**
 * قرار مسار اللوجو — منطق خالص من غير أندرويد عشان يتجرّب على الـJVM.
 * اسم؟ سؤال مجال؟ مونوجرام؟ علامة مجال؟
 */
public final class LogoPlan {

    /** نتيجة تحليل طلب اللوجو: نسأل اسم، نسأل مجال، مونوجرام، أو علامة مجال. */
    public static class Plan {
        public String action = "mark";
        public String name = "";
        public String field;
    }

    /** قرار مسار اللوجو من غير أي أندرويد — عشان يتجرّب على الـJVM. */
    public static Plan of(String task, String pending) {
        Plan pl = new Plan();
        String raw = task == null ? "" : task.trim();
        String t = lower(raw);
        int words = raw.isEmpty() ? 0 : raw.split("\\s+").length;
        boolean answered = words <= 6 && pending != null && !pending.isEmpty();
        boolean noField = isNoField(t);

        String name = LogoName.extract(raw);
        if (name.isEmpty() && answered) name = pending;
        pl.name = name;
        if (name.isEmpty()) {
            pl.action = "askName";
            return pl;
        }
        String field = LogoMarks.fieldFor(raw);
        if (field == null && !noField && !answered) {
            pl.action = "askField";
            return pl;
        }
        pl.field = field;
        pl.action = field == null ? "monogram" : "mark";
        return pl;
    }

    /** جواب «بدون مجال» وأخواته. */
    public static boolean isNoField(String t) {
        if (t == null) return false;
        String s = t.trim();
        String[] keys = {"بدون مجال", "من غير مجال", "بالاسم فقط", "بدون علامة", "من غير علامة",
                "بدون تخصص", "مش عايز مجال", "أي مجال", "اي مجال", "أي حاجة", "اي حاجة",
                "مش عارف", "ماعرفش", "معرفش", "مفيش", "من غير", "بدون", "لا", "مش مهم", "أيوه بدون"};
        for (String k : keys) {
            if (s.equals(k)) return true;
            if (k.length() <= 2) continue;              // «لا» بالظبط بس — مش جوه كلمة
            if (s.startsWith(k + " ") || s.endsWith(" " + k)) return true;
            if (s.contains(k)) return true;
        }
        return false;
    }

    static String lower(String s) {
        return s == null ? "" : s.toLowerCase(java.util.Locale.ROOT);
    }


    public static final int NONE = 0, LEVEL_UP = 1, SIMPLER = 2, VARIANT = 3, COLOR = 4, BIGGER = 5, SMALLER = 6;

    /** طلب تحسين على آخر لوجو — بيفضل في مسار اللوجو. */
    public static int refine(String task) {
        String t = norm(lower(task));
        if (t.isEmpty()) return NONE;
        if (has(t, "احترافي اكتر", "احترافي أكثر", "أكثر احترافية", "اكثر احترافية", "احترافيه اكتر",
                "افخم", "أفخم", "فخم", "بريميوم", "premium", "طوره", "طوّره", "حسنه", "حسّنه",
                "احسن", "أحسن", "أفضل", "افضل")) return LEVEL_UP;
        if (has(t, "ابسط", "أبسط", "بسيط", "بسّط", "بسط")) return SIMPLER;
        if (has(t, "غير اللون", "غيّر اللون", "لون تاني", "لون تانى", "لون مختلف", "بدل اللون",
                "غير لون", "لون غير")) return COLOR;
        if (has(t, "كبر", "كبّر", "أكبر", "اكبر")) return BIGGER;
        if (has(t, "صغر", "صغّر", "أصغر", "اصغر")) return SMALLER;
        if (has(t, "شكل تاني", "شكل تانى", "تصميم تاني", "تصميم تانى", "مش عاجبني", "مش عاجبنى",
                "حاجة تانية", "حاجة تانية", "غير الشكل", "غيّر الشكل", "تاني", "تانى")) return VARIANT;
        return NONE;
    }

    /** مستوى البداية من الطلب نفسه: «احترافي» = ١، «فخم/بريميوم» = ٢. */
    public static int startLevel(String task) {
        String t = norm(lower(task));
        if (has(t, "فخم", "أفخم", "افخم", "بريميوم", "premium", "راقي", "راقى")) return 2;
        if (has(t, "احترافي", "احترافى", "محترف", "pro", "professional")) return 1;
        return 0;
    }

    static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(norm(w))) return true;
        return false;
    }

    /** توحيد الحروف: أإآ→ا، ى→ي، ة→ه، وشيل التشكيل والتطويل. */
    public static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == 'أ' || c == 'إ' || c == 'آ' || c == 'ٱ') c = 'ا';
            else if (c == 'ى') c = 'ي';
            else if (c == 'ة') c = 'ه';
            else if (c == 'ؤ') c = 'و';
            else if (c == 'ئ') c = 'ي';
            if (c == '\u0640' || (c >= '\u064B' && c <= '\u0652')) continue;
            b.append(c);
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    private LogoPlan() {}
}
