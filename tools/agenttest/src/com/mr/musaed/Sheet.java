package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;

/** يقرأ خطة الشيت (الأعمدة المحسوبة) ويحوّلها معادلات، ويحسب القيم للعرض في CSV/Word/PDF. */
public final class Sheet {

    public static class Param {
        public String name;
        public String value;
    }

    public static class Spec {
        public String column;
        public String expr;      // تعبير بمراجع أسماء أعمدة بين أقواس: [الانصراف] - [الحضور]
        public boolean duration; // الناتج مدة زمنية
    }

    private Sheet() {}

    private static final String[] TOTAL_WORDS = {"إجمالي", "اجمالي", "المجموع", "مجموع", "total", "الإجمالي"};

    public static boolean isTotalsRow(List<String> row) {
        if (row == null) return false;
        for (String c : row) {
            if (c == null) continue;
            String s = c.trim().toLowerCase();
            if (s.isEmpty()) continue;
            for (String w : TOTAL_WORDS) if (s.contains(w)) return true;
            return false;
        }
        return false;
    }

    private static final String[] MONEY_WORDS = {"سعر", "تكلفة", "التكلفة", "مبلغ", "المبلغ", "راتب", "الراتب",
            "قيمة", "القيمة", "جنيه", "ريال", "درهم", "دينار", "دولار", "يورو", "إجمالي", "اجمالي",
            "cost", "price", "amount", "total", "salary", "egp", "usd", "sar", "aed"};

    public static boolean isMoneyHeader(String h) {
        if (h == null) return false;
        String s = h.trim().toLowerCase();
        for (String w : MONEY_WORDS) if (s.contains(w)) return true;
        return false;
    }

    /** يشيل علامات الماركداون من خانة قبل ما تتكتب في أي ملف. */
    public static String clean(String v) {
        if (v == null) return "";
        String s = v;
        s = s.replace("**", "").replace("__", "").replace("`", "");
        s = s.replaceAll("(?m)^\\s*#{1,6}\\s*", "");
        s = s.replaceFirst("^\\s*>+\\s*", "");
        s = s.replaceFirst("^\\s*[\\u2022\\u25CF\\u25AA\\u2713\\u2714\\u25A0\\u00B7\\u2013\\u2014\\-\\*]+\\s+", "");
        s = s.replaceFirst("^\\s*\\(?\\d{1,3}[.)]\\s+", "");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    /** يبني مواصفات الأعمدة المحسوبة من خطة الفريق + يعلّم صف الإجمالي. */
    public static void apply(TableParser.Table t, String plan) {
        if (t == null) return;
        // ٠) تنضيف علامات الماركداون من كل خانة
        for (int i = 0; i < t.headers.size(); i++) t.headers.set(i, clean(t.headers.get(i)));
        for (List<String> row : t.rows) {
            for (int c = 0; c < row.size(); c++) {
                String v = row.get(c);
                if (v == null) continue;
                if (v.trim().startsWith("=")) continue; // معادلة: منلمسش
                row.set(c, clean(v));
            }
        }
        t.formulas.clear();
        t.params.clear();
        t.totalsRow = -1;
        for (int i = 0; i < t.rows.size(); i++) {
            if (isTotalsRow(t.rows.get(i))) {
                t.totalsRow = i;
                break;
            }
        }
        // ٠) ثوابت الشيت
        if (plan != null && !plan.trim().isEmpty()) {
            for (String raw : plan.split("\n")) {
                Param pm = parseParam(raw);
                if (pm != null) t.params.add(pm);
            }
            // ١) معادلات من الخطة
            for (String raw : plan.split("\n")) {
                Spec s = parseLine(raw, t);
                if (s != null) t.formulas.add(s);
            }
        }
        // ٢) خلايا الموديل نفسها لو فيها = معادلة، نحولها لعمود محسوب
        for (int c = 0; c < t.cols(); c++) {
            boolean anyFormula = false;
            for (int r = 0; r < t.rows.size(); r++) {
                if (r == t.totalsRow) continue;
                String v = cell(t, r, c);
                if (v.startsWith("=")) {
                    anyFormula = true;
                    break;
                }
            }
            if (!anyFormula) continue;
            String header = c < t.headers.size() ? t.headers.get(c) : ("عمود " + (c + 1));
            boolean exists = false;
            for (Spec s : t.formulas) if (s.column.equals(header)) exists = true;
            if (exists) continue;
            Spec s = new Spec();
            s.column = header;
            s.expr = null; // المعادلة موجودة في الخلية نفسها
            s.duration = isDurationHeader(header);
            t.formulas.add(s);
        }
    }

    /** «ثابت: بداية الدوام = 09:00» */
    static Param parseParam(String raw) {
        String line = raw == null ? "" : raw.trim();
        if (line.isEmpty() || !line.contains("=")) return null;
        String low = line.toLowerCase();
        if (!(low.contains("ثابت") || low.contains("إعداد") || low.contains("اعداد") || low.contains("constant"))) return null;
        int eq = line.indexOf('=');
        String name = line.substring(0, eq)
                .replaceAll("(?i)ثابت|إعداد|اعداد|constant|:|-|\\*", " ").trim();
        String value = line.substring(eq + 1).trim();
        // القيمة بس: أول توكن (وقت أو رقم أو كلمة)
        String[] parts = value.split("\\s+");
        value = parts.length > 0 ? parts[0] : "";
        if (name.isEmpty() || value.isEmpty()) return null;
        if (name.length() > 40) name = name.substring(0, 40);
        Param p = new Param();
        p.name = name;
        p.value = value;
        return p;
    }

    public static int paramIndex(TableParser.Table t, String name) {
        for (int i = 0; i < t.params.size(); i++) {
            if (t.params.get(i).name.equals(name)) return i;
        }
        return -1;
    }

    private static Spec parseLine(String raw, TableParser.Table t) {
        String line = raw.trim();
        if (line.isEmpty()) return null;
        if (!line.contains("=") || !line.contains("[")) return null;
        String low = line.toLowerCase();
        if (!(low.contains("معادلة") || low.contains("formula") || low.contains("محسوب"))) return null;
        int eq = line.indexOf('=');
        String left = line.substring(0, eq);
        String right = line.substring(eq + 1).trim();
        // اسم العمود: آخر جزء من غير كلمات مفتاحية
        left = left.replaceAll("(?i)معادلة|formula|محسوب|:|\\-|\\*", " ").trim();
        String colName = left;
        int idx = -1;
        for (int c = 0; c < t.headers.size(); c++) {
            if (t.headers.get(c) != null && t.headers.get(c).trim().equals(colName)) {
                idx = c;
                break;
            }
        }
        if (idx < 0) {
            for (int c = 0; c < t.headers.size(); c++) {
                String h = t.headers.get(c) == null ? "" : t.headers.get(c).trim();
                if (!h.isEmpty() && (colName.contains(h) || h.contains(colName))) {
                    idx = c;
                    break;
                }
            }
        }
        if (idx < 0) return null;
        // التعبير لازم يشير لأعمدة موجودة
        if (!right.contains("[")) return null;
        String expr = extractExpr(right);
        if (expr == null || !expr.contains("[")) return null;
        Spec s = new Spec();
        s.column = t.headers.get(idx).trim();
        s.expr = expr;
        s.duration = isDurationHeader(s.column) || right.matches(".*\\bمدة\\b.*");
        return s;
    }

    /** يقتطع التعبير الحسابي بس من نص الخطة (بيقف عند أول كلمة أو ملاحظة). */
    static String extractExpr(String right) {
        StringBuilder sb = new StringBuilder();
        boolean started = false, inBracket = false;
        for (int i = 0; i < right.length(); i++) {
            char c = right.charAt(i);
            boolean ok = inBracket || c == '[' || c == ']' || c == '(' || c == ')' || c == '+'
                    || c == '-' || c == '*' || c == '/' || c == '.' || c == ' '
                    || (c >= '0' && c <= '9');
            if (ok) {
                if (c == '[') inBracket = true;
                if (c == ']') inBracket = false;
                if (c != ' ') started = true;
                sb.append(c);
            } else if (started) {
                break;
            }
        }
        String e = sb.toString().trim();
        return e.isEmpty() ? null : e;
    }

    public static boolean isDurationHeader(String h) {
        if (h == null) return false;
        String s = h.trim();
        String[] words = {"ساعات", "ساعة", "مدة", "المدة", "فارق", "الفرق", "تأخير", "التأخير", "وقت إضافي", "الوقت الإضافي"};
        for (String w : words) if (s.contains(w)) return true;
        return false;
    }

    static String cell(TableParser.Table t, int r, int c) {
        if (r < 0 || r >= t.rows.size()) return "";
        List<String> row = t.rows.get(r);
        if (c >= row.size() || row.get(c) == null) return "";
        return row.get(c).trim();
    }

    public static int columnIndex(TableParser.Table t, String name) {
        for (int c = 0; c < t.headers.size(); c++) {
            String h = t.headers.get(c) == null ? "" : t.headers.get(c).trim();
            if (h.equals(name)) return c;
        }
        return -1;
    }

    /** قيمة الخلية للعرض في CSV/Word/PDF: المعادلة تتحسب رقم. */
    public static String display(TableParser.Table t, int r, int c) {
        String v = cell(t, r, c);
        if (!v.startsWith("=")) return v;
        Spec spec = specForColumn(t, c);
        Double d = spec != null && spec.expr != null ? evaluate(t, r, spec) : null;
        if (d == null) return "";
        return spec.duration ? fmtDuration(d) : fmtNum(d);
    }

    static Spec specForColumn(TableParser.Table t, int c) {
        if (t.headers.isEmpty() || c >= t.headers.size()) return null;
        String h = t.headers.get(c).trim();
        for (Spec s : t.formulas) if (s.column.equals(h)) return s;
        return null;
    }

    /** يحسب قيمة المعادلة لصف معيّن من قيم الصف نفسه. */
    public static Double evaluate(TableParser.Table t, int r, Spec s) {
        if (s == null || s.expr == null) return null;
        try {
            String e = s.expr;
            // [اسم] → قيمة رقمية
            while (e.contains("[")) {
                int a = e.indexOf('[');
                int b = e.indexOf(']', a);
                if (b < 0) return null;
                String name = e.substring(a + 1, b).trim();
                int ci = columnIndex(t, name);
                String raw;
                if (ci >= 0) {
                    raw = cell(t, r, ci);
                } else {
                    int pi = paramIndex(t, name);
                    if (pi < 0) return null;
                    raw = t.params.get(pi).value;
                }
                Double v = timeFraction(raw);
                if (v == null) v = num(raw);
                if (v == null) return null;
                e = e.substring(0, a) + "(" + v + ")" + e.substring(b + 1);
            }
            e = e.replaceAll("[^0-9+\\-*/().]", "");
            if (e.isEmpty()) return null;
            Double val = new Expr(e).parse();
            if (val == null) return null;
            if (s.duration) val = val * 24.0; // فرق توقيتات → ساعات
            return val;
        } catch (Exception ex) {
            return null;
        }
    }

    public static String fmtNum(double d) {
        if (Math.abs(d - Math.rint(d)) < 1e-9) return String.valueOf((long) Math.rint(d));
        return String.format(java.util.Locale.US, "%.2f", d);
    }

    public static String fmtDuration(double hours) {
        long totalMin = Math.round(hours * 60.0);
        long h = totalMin / 60, m = Math.abs(totalMin % 60);
        return String.format(java.util.Locale.US, "%d:%02d", h, m);
    }

    /** يحوّل «17:00» أو «5:00 م» لكسر من اليوم. */
    public static Double timeFraction(String v) {
        if (v == null) return null;
        String s = digits(v.trim());
        if (!s.matches("\\d{1,2}:\\d{2}(:\\d{2})?")) return null;
        String[] p = s.split(":");
        int h = Integer.parseInt(p[0]);
        int m = Integer.parseInt(p[1]);
        if (h < 0 || h > 23 || m > 59) return null;
        String low = v.toLowerCase();
        if (low.contains("م") && h < 12) h += 12;
        if (low.contains("ص") && h == 12) h = 0;
        return (h * 60.0 + m) / 1440.0;
    }

    public static Double num(String v) {
        if (v == null) return null;
        String s = digits(v.trim()).replaceAll("[,٬\\s]", "");
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** يحوّل الأرقام العربية لإنجليزية. */
    public static String digits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '٠' && c <= '٩') sb.append((char) ('0' + (c - '٠')));
            else if (c >= '۰' && c <= '۹') sb.append((char) ('0' + (c - '۰')));
            else sb.append(c);
        }
        return sb.toString();
    }

    /** تاريخ ISO → رقم سيريال Excel. */
    public static Double dateSerial(String v) {
        if (v == null) return null;
        String s = digits(v.trim());
        if (!s.matches("\\d{4}-\\d{1,2}-\\d{1,2}")) return null;
        String[] p = s.split("-");
        try {
            int y = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]), d = Integer.parseInt(p[2]);
            long days = daysFromCivil(y, m, d) - daysFromCivil(1899, 12, 30);
            return (double) days;
        } catch (Exception e) {
            return null;
        }
    }

    private static long daysFromCivil(int y, int m, int d) {
        y -= m <= 2 ? 1 : 0;
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    /** حساب تعبير حسابي بسيط (+ - * / وأقواس). */
    static final class Expr {
        private final String s;
        private int i = 0;

        Expr(String s) {
            this.s = s;
        }

        Double parse() {
            double v = sum();
            skip();
            return i >= s.length() ? v : null;
        }

        private void skip() {
            while (i < s.length() && s.charAt(i) == ' ') i++;
        }

        private double sum() {
            double v = term();
            while (true) {
                skip();
                if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                    char op = s.charAt(i++);
                    double t = term();
                    v = op == '+' ? v + t : v - t;
                } else return v;
            }
        }

        private double term() {
            double v = factor();
            while (true) {
                skip();
                if (i < s.length() && (s.charAt(i) == '*' || s.charAt(i) == '/')) {
                    char op = s.charAt(i++);
                    double t = factor();
                    v = op == '*' ? v * t : (t == 0 ? 0 : v / t);
                } else return v;
            }
        }

        private double factor() {
            skip();
            if (i < s.length() && s.charAt(i) == '(') {
                i++;
                double v = sum();
                skip();
                if (i < s.length() && s.charAt(i) == ')') i++;
                return v;
            }
            int start = i;
            while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
            if (start == i) return 0;
            try {
                return Double.parseDouble(s.substring(start, i));
            } catch (Exception e) {
                return 0;
            }
        }
    }
}
