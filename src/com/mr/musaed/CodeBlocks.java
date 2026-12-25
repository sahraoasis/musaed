package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** يستخرج بلوكات الكود من الرد ويحدد امتداد الملف المناسب. */
public final class CodeBlocks {

    public static class Block {
        public String lang = "";
        public String code = "";
        public String ext = "txt";
        public String fileName = "";
    }

    private CodeBlocks() {}

    public static List<Block> extract(String text) {
        List<Block> out = new ArrayList<>();
        if (text == null) return out;
        String[] lines = text.split("\n", -1);
        int i = 0;
        while (i < lines.length) {
            String l = lines[i].trim();
            if (l.startsWith("```") || l.startsWith("~~~")) {
                String fence = l.substring(0, 3);
                String lang = l.substring(3).trim();
                StringBuilder sb = new StringBuilder();
                int j = i + 1;
                boolean closed = false;
                while (j < lines.length) {
                    String c = lines[j].trim();
                    if (c.startsWith(fence)) {
                        closed = true;
                        break;
                    }
                    sb.append(lines[j]).append('\n');
                    j++;
                }
                String code = sb.toString();
                if (!code.trim().isEmpty()) {
                    Block b = new Block();
                    b.lang = lang;
                    b.code = code;
                    b.ext = extFor(lang, code);
                    b.fileName = "code." + b.ext;
                    out.add(b);
                }
                i = closed ? j + 1 : j;
            } else {
                i++;
            }
        }
        return out;
    }

    public static Block best(String text) {
        List<Block> all = extract(text);
        Block best = null;
        for (Block b : all) if (best == null || b.code.length() > best.code.length()) best = b;
        return best;
    }

    public static String extFor(String lang, String code) {
        String l = lang == null ? "" : lang.trim().toLowerCase(Locale.ROOT);
        if (l.startsWith("python")) return "py";
        if (l.startsWith("py")) return "py";
        if (l.equals("js") || l.startsWith("javascript") || l.equals("node")) return "js";
        if (l.equals("ts") || l.startsWith("typescript")) return "ts";
        if (l.startsWith("html") || l.equals("xml")) return l.equals("xml") ? "xml" : "html";
        if (l.startsWith("css")) return "css";
        if (l.startsWith("json")) return "json";
        if (l.startsWith("sql")) return "sql";
        if (l.equals("sh") || l.startsWith("bash") || l.startsWith("shell")) return "sh";
        if (l.startsWith("java")) return "java";
        if (l.equals("kt") || l.startsWith("kotlin")) return "kt";
        if (l.equals("c")) return "c";
        if (l.startsWith("cpp") || l.equals("c++")) return "cpp";
        if (l.equals("cs") || l.startsWith("csharp") || l.startsWith("c#")) return "cs";
        if (l.startsWith("php")) return "php";
        if (l.startsWith("yaml") || l.equals("yml")) return "yml";
        if (l.startsWith("md") || l.startsWith("markdown")) return "md";
        if (l.startsWith("swift")) return "swift";
        if (l.startsWith("go")) return "go";
        if (l.startsWith("rust") || l.equals("rs")) return "rs";
        if (l.startsWith("rb") || l.startsWith("ruby")) return "rb";
        if (l.startsWith("gradle")) return "gradle";
        if (l.startsWith("docker")) return "dockerfile";
        if (l.startsWith("text") || l.startsWith("plain")) return "txt";
        return guess(code);
    }

    /** تخمين من شكل الكود لو اللغة مش مكتوبة. */
    static String guess(String code) {
        if (code == null) return "txt";
        String c = code.trim();
        if (c.startsWith("<?php")) return "php";
        if (c.startsWith("<!DOCTYPE") || c.startsWith("<html")) return "html";
        if (c.startsWith("{") && (c.contains("\":") || c.contains("\": "))) return "json";
        if (c.contains("public class ") || c.contains("public static void main")) return "java";
        if (c.contains("def ") && c.contains(":")) return "py";
        if (c.contains("import ") && c.contains("from '")) return "js";
        if (c.contains("SELECT ") || c.contains("CREATE TABLE")) return "sql";
        if (c.startsWith("#!/bin/") || c.contains("sudo ")) return "sh";
        if (c.contains("fun main(") || c.contains("val ")) return "kt";
        if (c.startsWith("#") && c.contains(": ")) return "yml";
        return "txt";
    }
}
