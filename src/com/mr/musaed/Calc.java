package com.mr.musaed;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** حاسبة بسيطة: + - * / % ^ والأقواس، وتفهم الأرقام العربية. */
public final class Calc {
    private final String s;
    private int i = 0;

    private Calc(String s) {
        this.s = s;
    }

    public static String eval(String expr) {
        if (expr == null) return null;
        String e = norm(expr);
        if (e.trim().isEmpty()) return null;
        try {
            Calc c = new Calc(e);
            double v = c.expr();
            c.ws();
            if (c.i < e.length()) return null;
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
            return fmt(v);
        } catch (Exception ex) {
            return null;
        }
    }

    public static String norm(String in) {
        StringBuilder b = new StringBuilder();
        for (char ch : in.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + (ch - '\u0660')));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + (ch - '\u06F0')));
            else b.append(ch);
        }
        return b.toString().replace('×', '*').replace('÷', '/').replace('٪', '%')
                .replace('−', '-').replace(',', '.');
    }

    static String fmt(double v) {
        BigDecimal bd = new BigDecimal(v, new MathContext(12)).setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        String out = bd.toPlainString();
        if (out.contains(".") && out.endsWith("0")) out = out.substring(0, out.length() - 1);
        return out;
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private double expr() {
        double v = term();
        while (true) {
            ws();
            if (i < s.length() && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                char op = s.charAt(i++);
                double r = term();
                v = op == '+' ? v + r : v - r;
            } else return v;
        }
    }

    private double term() {
        double v = pow();
        while (true) {
            ws();
            if (i < s.length() && (s.charAt(i) == '*' || s.charAt(i) == '/' || s.charAt(i) == '%')) {
                char op = s.charAt(i++);
                double r = pow();
                if (op == '*') v = v * r;
                else if (op == '/') v = v / r;
                else v = v % r;
            } else return v;
        }
    }

    private double pow() {
        double base = unary();
        ws();
        if (i < s.length() && s.charAt(i) == '^') {
            i++;
            return Math.pow(base, pow());
        }
        return base;
    }

    private double unary() {
        ws();
        if (i < s.length() && s.charAt(i) == '-') {
            i++;
            return -unary();
        }
        if (i < s.length() && s.charAt(i) == '+') {
            i++;
            return unary();
        }
        return atom();
    }

    private double atom() {
        ws();
        if (i < s.length() && s.charAt(i) == '(') {
            i++;
            double v = expr();
            ws();
            if (i < s.length() && s.charAt(i) == ')') i++;
            return v;
        }
        int start = i;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        if (start == i) throw new RuntimeException("bad");
        return Double.parseDouble(s.substring(start, i));
    }
}
