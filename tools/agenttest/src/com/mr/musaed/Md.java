package com.mr.musaed;

import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;

/** عرض Markdown بشكل بسيط في الشات: عريض، مائل، عناوين، كود، وقوائم — من غير رموز ظاهرة. */
public final class Md {

    private static final int CODE_BG = 0xFFEFF2F7;
    private static final int CODE_FG = 0xFF1E4FA8;

    private Md() {}

    public static CharSequence render(String src) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        if (src == null) return out;
        boolean inCode = false;
        String[] lines = src.split("\n", -1);
        for (String raw : lines) {
            String line = raw == null ? "" : raw;
            String trimmed = line.trim();
            if (trimmed.startsWith("```")) {
                inCode = !inCode;
                continue;
            }
            if (inCode) {
                int st = out.length();
                out.append(line);
                int en = out.length();
                if (en > st) {
                    out.setSpan(new TypefaceSpan("monospace"), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new BackgroundColorSpan(CODE_BG), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new ForegroundColorSpan(CODE_FG), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                out.append("\n");
                continue;
            }
            if (trimmed.isEmpty()) {
                out.append("\n");
                continue;
            }
            // عناوين
            int hashes = 0;
            while (hashes < trimmed.length() && trimmed.charAt(hashes) == '#') hashes++;
            if (hashes > 0 && hashes <= 6 && trimmed.length() > hashes && trimmed.charAt(hashes) == ' ') {
                String body = trimmed.substring(hashes + 1).trim();
                int st = out.length();
                inline(out, body);
                int en = out.length();
                if (en > st) {
                    out.setSpan(new StyleSpan(Typeface.BOLD), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new RelativeSizeSpan(1.08f), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                out.append("\n");
                continue;
            }
            // قوائم
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
                out.append("• ");
                inline(out, trimmed.substring(2).trim());
                out.append("\n");
                continue;
            }
            if (trimmed.startsWith("• ")) {
                out.append("• ");
                inline(out, trimmed.substring(2).trim());
                out.append("\n");
                continue;
            }
            if (trimmed.matches("^\\d+[.)]\\s+.*")) {
                inline(out, trimmed);
                out.append("\n");
                continue;
            }
            // خط فاصل
            if (trimmed.matches("^[-*_]{3,}$")) {
                out.append("\n");
                continue;
            }
            inline(out, line.trim());
            out.append("\n");
        }
        // شيل آخر سطر فاضي
        while (out.length() > 0 && out.charAt(out.length() - 1) == '\n') {
            out.delete(out.length() - 1, out.length());
        }
        return out;
    }

    /** تنسيق داخل السطر: **عريض**، *مائل*، `كود`، [نص](رابط). */
    private static void inline(SpannableStringBuilder out, String s) {
        if (s == null) return;
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '`') {
                int end = s.indexOf('`', i + 1);
                if (end > i) {
                    int st = out.length();
                    out.append(s, i + 1, end);
                    int en = out.length();
                    if (en > st) {
                        out.setSpan(new TypefaceSpan("monospace"), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        out.setSpan(new BackgroundColorSpan(CODE_BG), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    i = end + 1;
                    continue;
                }
            }
            if (c == '*' && i + 1 < s.length() && s.charAt(i + 1) == '*') {
                int end = s.indexOf("**", i + 2);
                if (end > i) {
                    int st = out.length();
                    out.append(s, i + 2, end);
                    int en = out.length();
                    if (en > st) out.setSpan(new StyleSpan(Typeface.BOLD), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 2;
                    continue;
                }
            }
            if (c == '_' && i + 1 < s.length() && s.charAt(i + 1) == '_') {
                int end = s.indexOf("__", i + 2);
                if (end > i) {
                    int st = out.length();
                    out.append(s, i + 2, end);
                    int en = out.length();
                    if (en > st) out.setSpan(new StyleSpan(Typeface.BOLD), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 2;
                    continue;
                }
            }
            if (c == '*') {
                int end = s.indexOf('*', i + 1);
                if (end > i) {
                    int st = out.length();
                    out.append(s, i + 1, end);
                    int en = out.length();
                    if (en > st) out.setSpan(new StyleSpan(Typeface.ITALIC), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i = end + 1;
                    continue;
                }
            }
            if (c == '[') {
                int close = s.indexOf(']', i + 1);
                if (close > i && close + 1 < s.length() && s.charAt(close + 1) == '(') {
                    int par = s.indexOf(')', close + 2);
                    if (par > close) {
                        int st = out.length();
                        out.append(s, i + 1, close);
                        int en = out.length();
                        if (en > st) {
                            out.setSpan(new ForegroundColorSpan(0xFF2D6CDF), st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        }
                        i = par + 1;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
    }

    /** نص عادي بدون أي رموز Markdown (للملخصات والملفات). */
    public static String plain(String src) {
        if (src == null) return "";
        String s = src.replace("**", "").replace("__", "").replace("`", "");
        s = s.replaceAll("(?m)^#{1,6}\\s*", "");
        s = s.replaceAll("(?m)^\\s*[-*+]\\s+", "• ");
        s = s.replaceAll("\\[([^\\]]+)\\]\\(([^)]+)\\)", "$1");
        return s.trim();
    }

    public static int colorDim() {
        return Color.parseColor("#667085");
    }
}
