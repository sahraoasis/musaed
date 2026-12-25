package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;

/** يكتشف جدول جوه رد الذكاء الاصطناعي (Markdown أو CSV) ويحوّله صفوف وأعمدة. */
public final class TableParser {

    public static class Table {
        public String source = "markdown";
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
}
