package com.mr.musaed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** مكتبة أيقونات مفتوحة المصدر (Lucide، رخصة ISC) — بحث عربي، تلوين، وتصدير PNG و SVG. */
public final class Icons {

    public static final String LICENSE = "Lucide icons — https://lucide.dev — رخصة ISC\n"
            + "Copyright (c) for portions of Lucide are held by Cole Bemis 2013-2022 as part of Feather (MIT).\n"
            + "All other copyright (c) for Lucide are held by Lucide Contributors 2022.\n\n"
            + "Permission to use, copy, modify, and/or distribute this software for any\n"
            + "purpose with or without fee is hereby granted, provided that the above\n"
            + "copyright notice and this permission notice appear in all copies.\n\n"
            + "THE SOFTWARE IS PROVIDED \"AS IS\" AND THE AUTHOR DISCLAIMS ALL WARRANTIES\n"
            + "WITH REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF\n"
            + "MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR\n"
            + "ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES\n"
            + "WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN\n"
            + "ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF\n"
            + "OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THIS SOFTWARE.\n";

    public static class Icon {
        public String name = "";
        public String ar = "";
        public String body = "";
    }

    private static List<Icon> ALL;
    private static final HashMap<String, Path> PATHS = new HashMap<>();

    private Icons() {}

    public static synchronized List<Icon> all(Context c) {
        if (ALL != null) return ALL;
        List<Icon> out = new ArrayList<>();
        try {
            InputStream is = c.getAssets().open("icons.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = is.read(buf)) > 0) bos.write(buf, 0, r);
            is.close();
            JSONArray a = new JSONArray(new String(bos.toByteArray(), "UTF-8"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Icon ic = new Icon();
                ic.name = o.optString("name", "");
                ic.ar = o.optString("ar", "");
                ic.body = o.optString("body", "");
                if (ic.name.isEmpty() || ic.body.isEmpty()) continue;
                out.add(ic);
            }
        } catch (Exception ignored) {
        }
        ALL = out;
        return out;
    }

    public static List<Icon> search(Context c, String q) {
        List<Icon> all = all(c);
        String s = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return all;
        List<Icon> hit = new ArrayList<>();
        for (Icon ic : all) {
            if (ic.ar.contains(s) || ic.name.toLowerCase(Locale.ROOT).contains(s)) hit.add(ic);
        }
        return hit;
    }

    // ---------- رسم ----------

    private static final java.util.LinkedHashMap<String, Path> PCACHE =
            new java.util.LinkedHashMap<String, Path>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<String, Path> e) {
                    return size() > 500;
                }
            };

    public static Path path(Icon ic) {
        return pathFor("off|" + ic.name, ic.body);
    }

    public static Path pathFor(String key, String body) {
        Path p = PCACHE.get(key);
        if (p != null) return p;
        try {
            p = build(body == null ? "" : body);
        } catch (Exception e) {
            p = new Path();
        }
        PCACHE.put(key, p);
        return p;
    }

    private static HashMap<String, String> attrs(String s) {
        HashMap<String, String> m = new HashMap<>();
        java.util.regex.Matcher mt = java.util.regex.Pattern
                .compile("([a-zA-Z][a-zA-Z0-9-]*)\\s*=\\s*\"([^\"]*)\"")
                .matcher(s);
        while (mt.find()) m.put(mt.group(1), mt.group(2));
        return m;
    }

    private static float num(HashMap<String, String> m, String k, float def) {
        try {
            String v = m.get(k);
            if (v == null) return def;
            return Float.parseFloat(v.trim());
        } catch (Exception e) {
            return def;
        }
    }

    static Path build(String body) {
        Path p = new Path();
        int i = 0;
        while (true) {
            int lt = body.indexOf('<', i);
            if (lt < 0) break;
            int gt = body.indexOf('>', lt);
            if (gt < 0) break;
            String tag = body.substring(lt + 1, gt).trim();
            i = gt + 1;
            if (tag.endsWith("/")) tag = tag.substring(0, tag.length() - 1).trim();
            int sp = tag.indexOf(' ');
            if (sp < 0) continue;
            String tagName = tag.substring(0, sp);
            HashMap<String, String> at = attrs(tag.substring(sp + 1));
            if ("path".equals(tagName)) {
                String d = at.get("d");
                if (d != null) parsePath(d, p);
            } else if ("circle".equals(tagName)) {
                float cx = num(at, "cx", 12), cy = num(at, "cy", 12), r = num(at, "r", 0);
                if (r > 0) p.addCircle(cx, cy, r, Path.Direction.CW);
            } else if ("ellipse".equals(tagName)) {
                float cx = num(at, "cx", 12), cy = num(at, "cy", 12);
                float rx = num(at, "rx", 0), ry = num(at, "ry", 0);
                if (rx > 0 && ry > 0) {
                    RectF rf = new RectF(cx - rx, cy - ry, cx + rx, cy + ry);
                    p.addOval(rf, Path.Direction.CW);
                }
            } else if ("rect".equals(tagName)) {
                float x = num(at, "x", 0), y = num(at, "y", 0);
                float w = num(at, "width", 0), h = num(at, "height", 0);
                float rx = num(at, "rx", 0);
                if (w > 0 && h > 0) {
                    RectF rf = new RectF(x, y, x + w, y + h);
                    if (rx > 0) p.addRoundRect(rf, rx, rx, Path.Direction.CW);
                    else p.addRect(rf, Path.Direction.CW);
                }
            } else if ("line".equals(tagName)) {
                p.moveTo(num(at, "x1", 0), num(at, "y1", 0));
                p.lineTo(num(at, "x2", 0), num(at, "y2", 0));
            } else if ("polyline".equals(tagName) || "polygon".equals(tagName)) {
                String pts = at.get("points");
                if (pts != null) {
                    String[] parts = pts.trim().split("[\\s,]+");
                    boolean first = true;
                    for (int k = 0; k + 1 < parts.length; k += 2) {
                        try {
                            float x = Float.parseFloat(parts[k]);
                            float y = Float.parseFloat(parts[k + 1]);
                            if (first) {
                                p.moveTo(x, y);
                                first = false;
                            } else p.lineTo(x, y);
                        } catch (Exception ignored) {
                        }
                    }
                    if ("polygon".equals(tagName)) p.close();
                }
            }
        }
        return p;
    }

    private static double numAt(ArrayList<Object> v, int idx) {
        if (idx < 0 || idx >= v.size()) return 0;
        Object o = v.get(idx);
        return o instanceof Double ? ((Double) o).doubleValue() : 0;
    }

    static void parsePath(String d, Path path) {
        int i = 0, n = d.length();
        ArrayList<Object> seq = new ArrayList<>();
        i = 0;
        while (i < n) {
            char ch = d.charAt(i);
            if (Character.isLetter(ch)) {
                seq.add(Character.valueOf(ch));
                i++;
            } else if (ch == '-' || ch == '+' || ch == '.' || Character.isDigit(ch)) {
                int st = i;
                if (ch == '-' || ch == '+') i++;
                while (i < n && Character.isDigit(d.charAt(i))) i++;
                if (i < n && d.charAt(i) == '.') {
                    i++;
                    while (i < n && Character.isDigit(d.charAt(i))) i++;
                }
                if (i < n && (d.charAt(i) == 'e' || d.charAt(i) == 'E')) {
                    i++;
                    if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
                    while (i < n && Character.isDigit(d.charAt(i))) i++;
                }
                try {
                    seq.add(Double.valueOf(Double.parseDouble(d.substring(st, i))));
                } catch (Exception e) {
                    seq.add(Double.valueOf(0));
                }
            } else i++;
        }
        char cmd = 0;
        double cx = 0, cy = 0, sx = 0, sy = 0, lcx = 0, lcy = 0;
        char prev = 0;
        int pos = 0;
        while (pos < seq.size()) {
            Object o = seq.get(pos);
            if (o instanceof Character) {
                cmd = ((Character) o).charValue();
                pos++;
                if (cmd == 'Z' || cmd == 'z') {
                    path.close();
                    cx = sx;
                    cy = sy;
                    prev = 'Z';
                    continue;
                }
                continue;
            }
            if (cmd == 0) {
                pos++;
                continue;
            }
            char up = Character.toUpperCase(cmd);
            boolean rel = Character.isLowerCase(cmd);
            double x, y, x1, y1, x2, y2;
            switch (up) {
                case 'M':
                    x = numAt(seq, pos);
                    y = numAt(seq, pos + 1);
                    pos += 2;
                    if (rel) {
                        x += cx;
                        y += cy;
                    }
                    path.moveTo((float) x, (float) y);
                    cx = x;
                    cy = y;
                    sx = x;
                    sy = y;
                    cmd = rel ? 'l' : 'L';
                    prev = 'M';
                    break;
                case 'L':
                    x = numAt(seq, pos);
                    y = numAt(seq, pos + 1);
                    pos += 2;
                    if (rel) {
                        x += cx;
                        y += cy;
                    }
                    path.lineTo((float) x, (float) y);
                    cx = x;
                    cy = y;
                    prev = 'L';
                    break;
                case 'H':
                    x = numAt(seq, pos);
                    pos += 1;
                    if (rel) x += cx;
                    path.lineTo((float) x, (float) cy);
                    cx = x;
                    prev = 'H';
                    break;
                case 'V':
                    y = numAt(seq, pos);
                    pos += 1;
                    if (rel) y += cy;
                    path.lineTo((float) cx, (float) y);
                    cy = y;
                    prev = 'V';
                    break;
                case 'C':
                    x1 = numAt(seq, pos);
                    y1 = numAt(seq, pos + 1);
                    x2 = numAt(seq, pos + 2);
                    y2 = numAt(seq, pos + 3);
                    x = numAt(seq, pos + 4);
                    y = numAt(seq, pos + 5);
                    pos += 6;
                    if (rel) {
                        x1 += cx;
                        y1 += cy;
                        x2 += cx;
                        y2 += cy;
                        x += cx;
                        y += cy;
                    }
                    path.cubicTo((float) x1, (float) y1, (float) x2, (float) y2, (float) x, (float) y);
                    lcx = x2;
                    lcy = y2;
                    cx = x;
                    cy = y;
                    prev = 'C';
                    break;
                case 'S':
                    x2 = numAt(seq, pos);
                    y2 = numAt(seq, pos + 1);
                    x = numAt(seq, pos + 2);
                    y = numAt(seq, pos + 3);
                    pos += 4;
                    if (rel) {
                        x2 += cx;
                        y2 += cy;
                        x += cx;
                        y += cy;
                    }
                    double rx1 = (prev == 'C' || prev == 'S') ? 2 * cx - lcx : cx;
                    double ry1 = (prev == 'C' || prev == 'S') ? 2 * cy - lcy : cy;
                    path.cubicTo((float) rx1, (float) ry1, (float) x2, (float) y2, (float) x, (float) y);
                    lcx = x2;
                    lcy = y2;
                    cx = x;
                    cy = y;
                    prev = 'S';
                    break;
                case 'Q':
                    x1 = numAt(seq, pos);
                    y1 = numAt(seq, pos + 1);
                    x = numAt(seq, pos + 2);
                    y = numAt(seq, pos + 3);
                    pos += 4;
                    if (rel) {
                        x1 += cx;
                        y1 += cy;
                        x += cx;
                        y += cy;
                    }
                    path.quadTo((float) x1, (float) y1, (float) x, (float) y);
                    lcx = x1;
                    lcy = y1;
                    cx = x;
                    cy = y;
                    prev = 'Q';
                    break;
                case 'T':
                    x = numAt(seq, pos);
                    y = numAt(seq, pos + 1);
                    pos += 2;
                    if (rel) {
                        x += cx;
                        y += cy;
                    }
                    double tx = (prev == 'Q' || prev == 'T') ? 2 * cx - lcx : cx;
                    double ty = (prev == 'Q' || prev == 'T') ? 2 * cy - lcy : cy;
                    path.quadTo((float) tx, (float) ty, (float) x, (float) y);
                    lcx = tx;
                    lcy = ty;
                    cx = x;
                    cy = y;
                    prev = 'T';
                    break;
                case 'A': {
                    double arx = numAt(seq, pos);
                    double ary = numAt(seq, pos + 1);
                    double rot = numAt(seq, pos + 2);
                    boolean large = numAt(seq, pos + 3) != 0;
                    boolean sweep = numAt(seq, pos + 4) != 0;
                    x = numAt(seq, pos + 5);
                    y = numAt(seq, pos + 6);
                    pos += 7;
                    if (rel) {
                        x += cx;
                        y += cy;
                    }
                    arcTo(path, cx, cy, arx, ary, rot, large, sweep, x, y);
                    cx = x;
                    cy = y;
                    prev = 'A';
                    break;
                }
                default:
                    pos++;
                    break;
            }
        }
    }

    /** تحويل قوس SVG لخطوط صغيرة (تقريب كفاية للأيقونات). */
    private static void arcTo(Path p, double x0, double y0, double rx, double ry,
                              double rotDeg, boolean large, boolean sweep, double x1, double y1) {
        if (rx == 0 || ry == 0) {
            p.lineTo((float) x1, (float) y1);
            return;
        }
        rx = Math.abs(rx);
        ry = Math.abs(ry);
        double phi = Math.toRadians(rotDeg % 360);
        double cosP = Math.cos(phi), sinP = Math.sin(phi);
        double dx2 = (x0 - x1) / 2, dy2 = (y0 - y1) / 2;
        double x1p = cosP * dx2 + sinP * dy2;
        double y1p = -sinP * dx2 + cosP * dy2;
        double lam = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry);
        if (lam > 1) {
            double s = Math.sqrt(lam);
            rx *= s;
            ry *= s;
        }
        double sign = (large == sweep) ? -1 : 1;
        double num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p;
        double den = rx * rx * y1p * y1p + ry * ry * x1p * x1p;
        double co = den == 0 ? 0 : sign * Math.sqrt(Math.max(0, num / den));
        double cxp = co * (rx * y1p) / ry;
        double cyp = co * -(ry * x1p) / rx;
        double cx = cosP * cxp - sinP * cyp + (x0 + x1) / 2;
        double cy = sinP * cxp + cosP * cyp + (y0 + y1) / 2;
        double t1 = Math.atan2((y1p - cyp) / ry, (x1p - cxp) / rx);
        double t2 = Math.atan2((-y1p - cyp) / ry, (-x1p - cxp) / rx);
        double dt = t2 - t1;
        if (!sweep && dt > 0) dt -= 2 * Math.PI;
        if (sweep && dt < 0) dt += 2 * Math.PI;
        int steps = 12;
        for (int s = 1; s <= steps; s++) {
            double t = t1 + dt * s / steps;
            double ex = cx + rx * Math.cos(t) * cosP - ry * Math.sin(t) * sinP;
            double ey = cy + rx * Math.cos(t) * sinP + ry * Math.sin(t) * cosP;
            p.lineTo((float) ex, (float) ey);
        }
    }

    // ---------- تصدير ----------

    public static final int CONTAINER_NONE = 0;
    public static final int CONTAINER_SQUARE = 1;
    public static final int CONTAINER_CIRCLE = 2;

    public static void draw(Canvas cv, Icon ic, float size, int color, float strokeUnits,
                            int container, int containerColor) {
        drawBody(cv, "off|" + ic.name, ic.body, 24f, false, size, color, strokeUnits, container, containerColor);
    }

    public static void drawBody(Canvas cv, String key, String body, float viewport, boolean fill,
                                float size, int color, float strokeUnits,
                                int container, int containerColor) {
        if (container != CONTAINER_NONE) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(containerColor);
            if (container == CONTAINER_CIRCLE) cv.drawCircle(size / 2f, size / 2f, size / 2f, bg);
            else cv.drawRoundRect(new RectF(0, 0, size, size), size * 0.22f, size * 0.22f, bg);
        }
        float inset = container != CONTAINER_NONE ? size * 0.19f : size * 0.06f;
        float box = size - inset * 2;
        float vp = viewport <= 0 ? 24f : viewport;
        float scale = box / vp;
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (fill) {
            sp.setStyle(Paint.Style.FILL);
        } else {
            sp.setStyle(Paint.Style.STROKE);
            sp.setStrokeCap(Paint.Cap.ROUND);
            sp.setStrokeJoin(Paint.Join.ROUND);
            sp.setStrokeWidth(strokeUnits);
        }
        sp.setColor(color);
        int save = cv.save();
        cv.translate(inset, inset);
        cv.scale(scale, scale);
        cv.drawPath(pathFor(key, body), sp);
        cv.restoreToCount(save);
    }

    public static Bitmap bitmap(Icon ic, int sizePx, int color, float strokeUnits,
                                int container, int containerColor) {
        Bitmap bm = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        draw(cv, ic, sizePx, color, strokeUnits, container, containerColor);
        return bm;
    }

    public static byte[] pngBytes(Icon ic, int sizePx, int color, float strokeUnits,
                                  int container, int containerColor) {
        try {
            Bitmap bm = bitmap(ic, sizePx, color, strokeUnits, container, containerColor);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.PNG, 100, bos);
            bm.recycle();
            return bos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    public static byte[] pngBytesFor(String body, float viewport, boolean fill, int sizePx,
                                     int color, float strokeUnits, int container, int containerColor) {
        try {
            Bitmap bm = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bm);
            drawBody(cv, "b" + body.hashCode(), body, viewport, fill, sizePx, color, strokeUnits,
                    container, containerColor);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.PNG, 100, bos);
            bm.recycle();
            return bos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    public static String hex(int color) {
        return String.format(Locale.US, "#%06X", (color & 0xFFFFFF));
    }

    public static String svgText(Icon ic, int sizePx, int color, float strokeUnits,
                                 int container, int containerColor) {
        return svgBody(ic.body, 24f, false, sizePx, color, strokeUnits, container, containerColor);
    }

    public static String svgBody(String body, float viewport, boolean fill, int sizePx, int color,
                                 float strokeUnits, int container, int containerColor) {
        float vp = viewport <= 0 ? 24f : viewport;
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(sizePx)
                .append("\" height=\"").append(sizePx)
                .append("\" viewBox=\"0 0 ").append(fmt(vp)).append(" ").append(fmt(vp)).append("\"");
        if (fill) {
            sb.append(" fill=\"").append(hex(color)).append("\">\n");
        } else {
            sb.append(" fill=\"none\" stroke=\"").append(hex(color))
                    .append("\" stroke-width=\"").append(fmt(strokeUnits))
                    .append("\" stroke-linecap=\"round\" stroke-linejoin=\"round\">\n");
        }
        float half = vp / 2f;
        if (container == CONTAINER_CIRCLE) {
            sb.append("  <circle cx=\"").append(fmt(half)).append("\" cy=\"").append(fmt(half))
                    .append("\" r=\"").append(fmt(half)).append("\" fill=\"").append(hex(containerColor))
                    .append("\" stroke=\"none\"/>\n");
        } else if (container == CONTAINER_SQUARE) {
            sb.append("  <rect x=\"0\" y=\"0\" width=\"").append(fmt(vp)).append("\" height=\"")
                    .append(fmt(vp)).append("\" rx=\"").append(fmt(vp * 0.22f)).append("\" fill=\"")
                    .append(hex(containerColor)).append("\" stroke=\"none\"/>\n");
        }
        float inset = container != CONTAINER_NONE ? vp * 0.19f : vp * 0.06f;
        float scale = (vp - inset * 2) / vp;
        sb.append("  <g transform=\"translate(").append(fmt(inset)).append(" ")
                .append(fmt(inset)).append(") scale(").append(fmt(scale)).append(")\">\n    ")
                .append(body.replace("currentColor", hex(color))).append("\n  </g>\n</svg>\n");
        return sb.toString();
    }

    static String fmt(float v) {
        if (Math.abs(v - Math.round(v)) < 0.001f) return String.valueOf(Math.round(v));
        return String.format(Locale.US, "%.3f", v);
    }
}
