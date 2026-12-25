package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;

/** يكتشف جدول جوه رد الذكاء الاصطناعي (Markdown أو CSV) ويحوّله صفوف وأعمدة. */
public final class TableParser {

    public static class Table {
        public String source = "markdown";
        /** أعمدة محسوبة بمعادلات Excel (بتتحدد من خطة وضع الفريق أو من الخلايا نفسها). */
        public java.util.List<Sheet.Spec> formulas = new java.util.ArrayList<>();
        /** رقم صف الإجمالي جوه rows، أو -1. */
        public int totalsRow = -1;
        /** ثوابت الشيت (بداية الدوام، سعر الساعة...) تتكتب في ورقة إعدادات والمعادلات تشاور عليها. */
        public java.util.List<Sheet.Param> params = new java.util.ArrayList<>();
        public List<String> headers = new ArrayList<>();
        public List<List<String>> rows = new ArrayList<>();

        public int cols() {
            int n = headers.size();
            for (List<String> r : rows) n = Math.max(n, r.size());
            return n;
        }

        public int totalRows() {
            return rows.size();
        }

        public String cell(int r, int c) {
            List<String> row = rows.get(r);
            return c < row.size() ? row.get(c) : "";
        }
    }

    private TableParser() {}

    public static Table detect(String text) {
        if (text == null) return null;
        Table t = markdown(text);
        if (t != null) return t;
        return csv(text);
    }

    private static Table markdown(String text) {
        String[] lines = text.split("\n", -1);
        for (int i = 0; i + 1 < lines.length; i++) {
            if (!isTableRow(lines[i])) continue;
            if (!isSeparator(lines[i + 1])) continue;
            List<String> head = splitRow(lines[i]);
            List<List<String>> rows = new ArrayList<>();
            int j = i + 2;
            while (j < lines.length && isTableRow(lines[j]) && !isSeparator(lines[j])) {
                rows.add(splitRow(lines[j]));
                j++;
            }
            if (rows.isEmpty()) continue;
            Table t = new Table();
            t.source = "markdown";
            t.headers = head;
            t.rows = rows;
            return t;
        }
        return null;
    }

    private static boolean isTableRow(String line) {
        String s = line.trim();
        if (s.length() < 3) return false;
        return s.contains("|") && (s.startsWith("|") || s.endsWith("|") || s.split("\\|", -1).length >= 3);
    }

    private static boolean isSeparator(String line) {
        String s = line.trim();
        if (!s.contains("-")) return false;
        String only = s.replace("|", "").replace(":", "").replace("-", "").replace(" ", "");
        return only.isEmpty() && s.contains("-");
    }

    private static List<String> splitRow(String line) {
        String s = line.trim();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|")) s = s.substring(0, s.length() - 1);
        List<String> cells = new ArrayList<>();
        for (String c : s.split("\\|", -1)) cells.add(c.trim());
        return cells;
    }

    private static Table csv(String text) {
        String[] lines = text.split("\n", -1);
        for (int i = 0; i + 1 < lines.length; i++) {
            List<String> first = parseCsvLine(lines[i]);
            if (first == null || first.size() < 2) continue;
            List<List<String>> rows = new ArrayList<>();
            int j = i + 1;
            while (j < lines.length) {
                List<String> r = parseCsvLine(lines[j]);
                if (r == null || r.size() != first.size()) break;
                rows.add(r);
                j++;
            }
            if (rows.size() < 2) continue;
            Table t = new Table();
            t.source = "csv";
            t.headers = first;
            t.rows = rows;
            return t;
        }
        return null;
    }

    private static List<String> parseCsvLine(String line) {
        if (line == null) return null;
        String s = line.trim();
        if (s.isEmpty() || !s.contains(",")) return null;
        if (s.startsWith("#") || s.startsWith("//")) return null;
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < s.length() && s.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                out.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        out.add(cur.toString().trim());
        return out.size() >= 2 ? out : null;
    }

    /** حدود الجدول في النص: [أول سطر, آخر سطر + 1] أو null. */
    public static int[] range(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n", -1);
        for (int i = 0; i + 1 < lines.length; i++) {
            if (!isTableRow(lines[i]) || !isSeparator(lines[i + 1])) continue;
            int j = i + 2;
            while (j < lines.length && isTableRow(lines[j]) && !isSeparator(lines[j])) j++;
            return new int[]{i, j};
        }
        return null;
    }

    /** يبني جدول من أي رد: نقاط، «عنوان: قيمة»، أو سطور عادية. عشان زر Excel يشتغل دايمًا. */
    public static Table fromText(String text) {
        Table t = new Table();
        t.source = "text";
        List<String> all = new ArrayList<>();
        List<String> items = new ArrayList<>();
        if (text != null) {
            boolean fence = false;
            for (String raw : text.split("\n", -1)) {
                String line = raw.trim();
                if (line.startsWith("```")) {
                    fence = !fence;
                    continue;
                }
                if (fence || line.isEmpty()) continue;
                if (line.matches("^\\|?[\\s:|-]+\\|?$")) continue;
                boolean bullet = isBullet(line);
                String clean = clean(line);
                if (clean.isEmpty()) continue;
                all.add(clean);
                if (bullet) items.add(clean);
                if (all.size() >= 200) break;
            }
        }
        if (all.isEmpty()) {
            t.headers.add("المحتوى");
            t.rows.add(new ArrayList<>(java.util.Collections.singletonList(
                    text == null ? "" : text.trim())));
            return t;
        }
        // لو الرد فيه نقاط، الجدول يبقى النقاط بس — من غير المقدمة والخاتمة.
        List<String> base = items.size() >= 2 ? items : all;
        int withValue = 0;
        for (String l : base) if (splitPair(l) != null) withValue++;
        boolean twoCols = base.size() >= 2 && withValue * 10 >= base.size() * 6;
        if (twoCols) {
            t.headers.add("البند");
            t.headers.add("التفاصيل");
            for (String l : base) {
                String[] pair = splitPair(l);
                List<String> row = new ArrayList<>();
                if (pair == null) {
                    row.add(l);
                    row.add("");
                } else {
                    row.add(pair[0]);
                    row.add(pair[1]);
                }
                t.rows.add(row);
            }
        } else {
            t.headers.add("المحتوى");
            for (String l : base) {
                List<String> row = new ArrayList<>();
                row.add(l);
                t.rows.add(row);
            }
        }
        return t;
    }

    private static boolean isBullet(String line) {
        if (line.isEmpty()) return false;
        char c = line.charAt(0);
        if ("\u2022\u25CF\u25AA\u2713\u2714\u25A0\u00B7\u2013\u2014-*".indexOf(c) >= 0) return true;
        if (Character.isDigit(c) || (c >= '\u0660' && c <= '\u0669')) {
            int i = 0;
            while (i < line.length() && (Character.isDigit(line.charAt(i))
                    || (line.charAt(i) >= '\u0660' && line.charAt(i) <= '\u0669'))) i++;
            if (i > 0 && i < line.length() && (line.charAt(i) == '.' || line.charAt(i) == ')' || line.charAt(i) == '-')) {
                return true;
            }
        }
        return false;
    }

    /** الجدول الموجود في الرد، ولو مفيش يبني واحد من نص الرد. */
    public static Table detectOrBuild(String text) {
        Table t = detect(text);
        return t != null ? t : fromText(text);
    }

    private static String clean(String line) {
        String s = line;
        s = s.replace("**", "").replace("__", "").replace("`", "");
        while (s.startsWith("#") || s.startsWith(">")) {
            s = s.substring(1).trim();
        }
        s = s.replaceFirst("^[\\u2022\\u25CF\\u25AA\\u2713\\u2714\\u25A0\\u00B7\\-\\*\\u2013\\u2014]+\\s*", "");
        s = s.replaceFirst("^\\(?\\d{1,3}[.)\\u0660-\\u0669]{0,3}\\)?\\s+", "");
        s = s.replaceFirst("^[\\u0660-\\u0669]{1,3}[.)]\\s+", "");
        return s.trim();
    }

    /** «عنوان: قيمة» أو «عنوان - قيمة» → مصفوفة من عنصرين، وإلا null. */
    private static String[] splitPair(String line) {
        int idx = line.indexOf(':');
        if (idx < 0) idx = line.indexOf('\uFF1A');
        if (idx > 0 && idx < line.length() - 1) {
            String a = line.substring(0, idx).trim();
            String b = line.substring(idx + 1).trim();
            if (!a.isEmpty() && !b.isEmpty() && a.length() <= 40) return new String[]{a, b};
        }
        for (String sep : new String[]{" - ", " \u2013 ", " = "}) {
            int i = line.indexOf(sep);
            if (i > 0 && i < line.length() - sep.length()) {
                String a = line.substring(0, i).trim();
                String b = line.substring(i + sep.length()).trim();
                if (!a.isEmpty() && !b.isEmpty() && a.length() <= 40) return new String[]{a, b};
            }
        }
        return null;
    }
}
