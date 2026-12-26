package com.mr.musaed;

import java.util.Locale;

/**
 * اسم اللوجو من نص المستخدم — حرفيًا زي ما كتبه، عربي أو لاتيني.
 * ممنوع يستبدله باسم التطبيق أو بأي اسم تاني.
 */
public final class LogoName {

    private static final String[] KEYS = {
            "باسمي", "بإسمي", "باسم", "بإسم", "اسمها", "اسمه", "اسم ", "الاسم ", "براند",
            "ماركة", "علامة", "named", "brand", "name", "for"
    };

    private static final String[] CUTS = {
            "لوجو", "شعار", "تصميم", "بوست", "ستوري", "ستورى", "بانر", "غلاف", "بوستر",
            "من فضلك", "لو سمحت", "باللون", "بلون", "بألوان", "بخط", "بدون مجال",
            "من غير مجال", "بالاسم فقط", "بدون علامة", "من غير علامة", "ويكتب", "ومكتوب",
            "وعايز", "يكون", "لوغو"
    };

    private static final String[] BAD = {
            "فقط", "بس", "كده", "كدا", "بدون", "مجال", "من", "غير", "عايز", "عاوز", "اعمل",
            "صمم", "لوجو", "شعار", "تصميم", "logo", "design", "post", "banner", "cover", "image"
    };

    private LogoName() {}

    /** بيرجع الاسم الحرفي أو "" لو مش لاقي. */
    public static String extract(String task) {
        if (task == null) return "";
        String t = task.replace('\u00A0', ' ').trim();
        if (t.isEmpty()) return "";
        String quoted = between(t, '«', '»');
        if (quoted.isEmpty()) quoted = between(t, '"', '"');
        if (quoted.isEmpty()) quoted = between(t, '\'', '\'');
        if (!quoted.isEmpty() && ok(quoted)) return clean(quoted);

        String low = t.toLowerCase(Locale.ROOT);
        // الأطول الأول، وبحدود كلمة — «باسمها» مش «اسمها» جواها
        String[] keys = KEYS.clone();
        java.util.Arrays.sort(keys, new java.util.Comparator<String>() {
            @Override
            public int compare(String x, String y) { return y.length() - x.length(); }
        });
        for (String k : keys) {
            int i = findKey(t, low, k);
            if (i < 0) continue;
            String rest = t.substring(i + k.length()).trim();
            rest = rest.replaceFirst("^[\\s:،\\-]+", "");
            rest = cut(rest);
            if (ok(rest)) return clean(rest);
        }
        // بعد كلمة «لوجو/شعار» على طول: «لوجو لمطعم النخلة» أو «لوجو عيادة النور»
        for (String k : new String[]{"لوجو", "لوغو", "شعار", "logo"}) {
            int i = low.indexOf(k);
            if (i < 0) continue;
            String rest = cut(t.substring(i + k.length()).trim());
            rest = rest.replaceFirst("^[\\s:،\\-]+", "");
            rest = rest.replaceFirst("^ل(?=[\\u0600-\\u06FF]{3,})", "");
            rest = rest.replaceFirst("^(باسمي|باسمها|باسم|اسمها|اسمه|اسم)\\s+", "");
            if (ok(rest)) return clean(rest);
        }
        // كلمة لاتينية واضحة (MORADWAN) حتى من غير كلمة «باسم»
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?<![A-Za-z])[A-Za-z][A-Za-z0-9.&_-]{2,24}(?![A-Za-z])").matcher(t);
        while (m.find()) {
            String w = m.group();
            if (!isBad(w)) return w;
        }
        return "";
    }


    /** مكان الكلمة بحدود: الحرف اللي قبلها مش حرف. */
    private static int findKey(String t, String low, String k) {
        int from = 0;
        while (true) {
            int i = low.indexOf(k, from);
            if (i < 0) return -1;
            if (i == 0) return i;
            char prev = t.charAt(i - 1);
            boolean letter = Character.isLetter(prev) || prev == '\u0640';
            int after = i + k.length();
            boolean nextLetter = after < t.length() && Character.isLetter(t.charAt(after))
                    && !k.endsWith(" ");
            if (!letter && !nextLetter) return i;
            from = i + 1;
        }
    }

    private static String between(String s, char a, char b) {
        int i = s.indexOf(a);
        if (i < 0) return "";
        int j = s.indexOf(b, i + 1);
        if (j < 0 || j <= i + 1) return "";
        return s.substring(i + 1, j).trim();
    }

    private static String cut(String s) {
        String out = s;
        for (String c : CUTS) {
            int i = out.indexOf(c);
            if (i > 0) out = out.substring(0, i);
            else if (i == 0) out = "";
        }
        return out.replaceAll("[.,!؟?؛;]+$", "").trim();
    }

    private static boolean ok(String s) {
        if (s == null) return false;
        String v = s.trim();
        if (v.length() < 2 || v.length() > 34) return false;
        String[] w = v.split("\\s+");
        if (w.length > 4) return false;
        int good = 0;
        for (String x : w) if (!isBad(x)) good++;
        return good > 0 && good >= w.length;
    }

    private static boolean isBad(String w) {
        String x = w.toLowerCase(Locale.ROOT).trim();
        for (String b : BAD) if (x.equals(b)) return true;
        return false;
    }

    private static String clean(String s) {
        String v = s.replaceAll("\\s+", " ").trim();
        if (v.length() > 34) v = v.substring(0, 34).trim();
        return v;
    }
}
