package com.mr.musaed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * لوجو مرسوم بالكود: خط عربي حقيقي مدمج + شكل من أربع تركيبات.
 * مفيش موديل صور ولا حروف مخترعة ولا علامة مائية.
 */
public final class Logo {

    public static final String[] ICONS = {"coffee", "leaf", "pen", "camera", "fork", "star", "spark", "heart", "cart", "home"};
    public static final String[] FAMILIES = {"cairo", "tajawal", "almarai"};
    public static final String[] STYLES = {"wordmark", "monogram", "badge", "horizontal"};

    private static final java.util.HashMap<String, Typeface> CACHE = new java.util.HashMap<>();

    private Logo() {}

    // ---------- اختيار من كلام الطلب ----------

    /** يختار الأيقونة من كلام الطلب. */
    public static String iconFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "قهوة", "قهوه", "كافيه", "مقهى", "coffee", "cafe", "بن")) return "coffee";
        if (has(t, "طبيعي", "طبيعى", "أورجانيك", "اورجانيك", "زرع", "نبات", "عضوي", "leaf", "organic", "green")) return "leaf";
        if (has(t, "كتابة", "تعليم", "قلم", "مدرسة", "كورس", "pen", "writing", "school")) return "pen";
        if (has(t, "تصوير", "كاميرا", "فوتوغرافي", "camera", "photo", "studio")) return "camera";
        if (has(t, "مطعم", "أكل", "اكل", "طعام", "fork", "food", "restaurant", "kitchen")) return "fork";
        if (has(t, "فندق", "تقييم", "نجوم", "star", "hotel", "rating")) return "star";
        if (has(t, "متجر", "تسوق", "shop", "store", "cart", "بقالة")) return "cart";
        if (has(t, "عقار", "بيت", "عقاري", "home", "real", "estate", "شقة")) return "home";
        if (has(t, "صحة", "قلب", "heart", "health", "عيادة", "clinic")) return "heart";
        return "spark";
    }

    private static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(w.toLowerCase(java.util.Locale.ROOT))) return true;
        return false;
    }

    /** لون البادج من كلام الطلب. */
    public static int colorFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "أزرق", "ازرق", "blue")) return 0xFF2D6CDF;
        if (has(t, "أخضر", "اخضر", "green")) return 0xFF12B886;
        if (has(t, "ترابي", "بني", "beige", "brown", "دافئ")) return 0xFF8A5A2B;
        if (has(t, "ذهبي", "gold", "أصفر", "اصفر")) return 0xFFC08A1E;
        if (has(t, "أحمر", "احمر", "red")) return 0xFFE5484D;
        if (has(t, "بنفسجي", "purple", "violet")) return 0xFF7048E8;
        if (has(t, "أسود", "اسود", "black")) return 0xFF101828;
        if (has(t, "وردي", "pink")) return 0xFFE64980;
        return 0xFF2D6CDF;
    }

    /** الخط من كلام الطلب: كايرو (افتراضي) / تجوال / المراعي. */
    public static String familyFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "تجوال", "tajawal", "طجوال")) return "tajawal";
        if (has(t, "المراعي", "almarai", "المراعى")) return "almarai";
        return "cairo";
    }

    /** التركيبة من كلام الطلب: اسم لوحده (افتراضي) / مونوجرام / بادج / أفقي. */
    public static String styleFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "مونوجرام", "monogram", "حرف واحد", "حرفين", "حروف")) return "monogram";
        if (has(t, "أفقي", "افقي", "جانبي", "horizontal")) return "horizontal";
        if (has(t, "بادج", "badge", "دائري", "دايرة", "دائرة", "مربع", "بأيقونة", "بايقونة")) return "badge";
        if (has(t, "اسم لوحده", "الاسم لوحده", "اسم لوحدها", "وردمارك", "wordmark", "اسم بس")) return "wordmark";
        return "wordmark";
    }

    /** بيقطع كلام الخط والشكل من اسم العلامة. */
    public static String cutStyleWords(String name) {
        if (name == null) return "";
        String s = name;
        String[] cuts = {"بخط", "خط ", "ستايل", "ستايلش", "لوحده", "لوحدها", "أفقي", "افقي", "مونوجرام",
                "بادج", "دائري", "دايرة", "دائرة", "مربع", "باللون", "بلون", "بألوان", "بألوان", "بالوان",
                "على شكل", "بتاع", "من فضلك", "لو سمحت"};
        for (String c : cuts) {
            int i = s.indexOf(c);
            if (i > 0) s = s.substring(0, i);
        }
        return s.trim();
    }

    public static String familyArabic(String f) {
        if ("tajawal".equals(f)) return "تجوال";
        if ("almarai".equals(f)) return "المراعي";
        return "كايرو";
    }

    public static String styleArabic(String s) {
        if ("monogram".equals(s)) return "مونوجرام";
        if ("badge".equals(s)) return "بادج بأيقونة";
        if ("horizontal".equals(s)) return "أفقي";
        return "الاسم لوحده";
    }

    private static Typeface face(Context ctx, String family, boolean bold) {
        String key = family + (bold ? "-bold" : "-light");
        Typeface tf = CACHE.get(key);
        if (tf != null) return tf;
        try {
            tf = Typeface.createFromAsset(ctx.getAssets(), "fonts/" + key + ".ttf");
        } catch (Throwable e) {
            tf = Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        CACHE.put(key, tf);
        return tf;
    }

    // ---------- الرسم ----------

    /** بيرسم اللوجو كامل: ١٠٨٠×١٠٨٠. */
    public static Bitmap render(Context ctx, int size, String name, String tagline, String iconKey,
                                int brand, boolean circle, String family, String style) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        cv.drawColor(0xFFF7F8FB);
        String fam = family == null || family.isEmpty() ? "cairo" : family;
        String st = style == null || style.isEmpty() ? "wordmark" : style;
        Typeface bold = face(ctx, fam, true), light = face(ctx, fam, false);
        String n = name == null ? "" : name.trim();
        String tg = tagline == null ? "" : tagline.trim();
        if ("monogram".equals(st)) drawMonogram(cv, size, n, brand, circle, bold);
        else if ("badge".equals(st)) drawBadge(cv, size, n, tg, iconKey, brand, circle, bold, light);
        else if ("horizontal".equals(st)) drawHorizontal(cv, size, n, tg, iconKey, brand, circle, bold, light);
        else drawWordmark(cv, size, n, tg, brand, bold, light);
        return bm;
    }

    private static Paint textPaint(int color, Typeface tf, float size) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        return p;
    }

    private static float inkH(Paint p, String s) {
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        return r.height();
    }

    private static float inkW(Paint p, String s) {
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        return r.width();
    }

    /** يصغّر الخط لحد ما الكلام يدخل في العرض المتاح. */
    private static void fit(Paint p, String s, float maxW) {
        if (s == null || s.isEmpty() || maxW <= 0) return;
        for (int i = 0; i < 3; i++) {
            float w = inkW(p, s);
            if (w <= maxW || w < 1f) return;
            p.setTextSize(p.getTextSize() * (maxW / w) * 0.995f);
        }
    }

    /** بيرسم نص بحيث مركز الحبر بتاعه يبقى عند cy (توسيط بصري مش هوامش). */
    private static void drawInk(Canvas cv, String s, float cx, float cy, Paint p) {
        if (s == null || s.isEmpty()) return;
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        float baseline = cy - (r.top + r.bottom) / 2f;
        cv.drawText(s, cx, baseline, p);
    }

    private static void mark(Canvas cv, float cx, float cy, float d, int brand, boolean circle) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(brand);
        if (circle) {
            cv.drawCircle(cx, cy, d / 2f, p);
        } else {
            cv.drawRoundRect(new RectF(cx - d / 2f, cy - d / 2f, cx + d / 2f, cy + d / 2f),
                    d * 0.24f, d * 0.24f, p);
        }
    }

    private static void icon(Canvas cv, String key, float cx, float cy, float d, Paint fill) {
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setColor(0xFFFFFFFF);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(d * 0.055f);
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
        drawIcon(cv, key, cx, cy, d * 0.52f, st, fill);
    }

    /** ١) الاسم لوحده: كبير، بدون بادج. */
    private static void drawWordmark(Canvas cv, int size, String n, String tg, int brand,
                                     Typeface bold, Typeface light) {
        Paint np = textPaint(0xFF101828, bold, size * 0.185f);
        fit(np, n, size * 0.80f);
        float ns = np.getTextSize();
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF667085, light, ns * 0.30f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, size * 0.62f);
            th = inkH(tp, tg);
        }
        float gap = ns * 0.40f;
        // شرطة لون قصيرة تحت الاسم كعلامة هوية
        float ruleW = Math.min(size * 0.13f, ns * 1.1f);
        float ruleH = size * 0.008f;
        float ruleGap = ns * 0.34f;
        float total = nh + ruleGap + ruleH + (tg.isEmpty() ? 0 : gap + th);
        float y = (size - total) / 2f;
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setColor(brand);
        cv.drawRoundRect(new RectF(size / 2f - ruleW / 2f, y + nh + ruleGap,
                size / 2f + ruleW / 2f, y + nh + ruleGap + ruleH), ruleH / 2f, ruleH / 2f, rp);
        if (!tg.isEmpty()) {
            drawInk(cv, tg, size / 2f, y + nh + ruleGap + ruleH + gap + th / 2f, tp);
        }
    }

    /** ٢) مونوجرام: أول حرف أو حرفين في مربع/دايرة. */
    private static void drawMonogram(Canvas cv, int size, String n, int brand, boolean circle, Typeface bold) {
        float d = size * 0.46f;
        mark(cv, size / 2f, size / 2f, d, brand, circle);
        String letters = initials(n);
        Paint lp = textPaint(0xFFFFFFFF, bold, d * (letters.length() > 1 ? 0.34f : 0.46f));
        drawInk(cv, letters, size / 2f, size / 2f, lp);
    }

    private static String initials(String n) {
        String[] parts = n.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            char c = p.charAt(0);
            if (Character.isLetter(c)) {
                if (sb.length() == 0 || sb.charAt(sb.length() - 1) != c) sb.append(c);
            }
            if (sb.length() == 2) break;
        }
        if (sb.length() == 0) sb.append(n.isEmpty() ? "؟" : n.substring(0, 1));
        return sb.toString();
    }

    /** ٣) بادج: أيقونة في دايرة/مربع، والاسم تحته، وسطر أخف تحته. */
    private static void drawBadge(Canvas cv, int size, String n, String tg, String iconKey, int brand,
                                  boolean circle, Typeface bold, Typeface light) {
        float badge = size * 0.32f;
        Paint np = textPaint(0xFF101828, bold, size * 0.115f);
        fit(np, n, size * 0.78f);
        float ns = np.getTextSize();
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF667085, light, ns * 0.40f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, size * 0.60f);
            th = inkH(tp, tg);
        }
        float g1 = badge * 0.20f;
        float g2 = ns * 0.42f;
        float total = badge + g1 + nh + (tg.isEmpty() ? 0 : g2 + th);
        float top = (size - total) / 2f;
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(brand);
        mark(cv, size / 2f, top + badge / 2f, badge, brand, circle);
        icon(cv, iconKey, size / 2f, top + badge / 2f, badge, fill);
        float y = top + badge + g1;
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        if (!tg.isEmpty()) drawInk(cv, tg, size / 2f, y + nh + g2 + th / 2f, tp);
    }

    /** ٤) أفقي: العلامة على اليمين (عربي) والاسم جنبها والسطر تحته. */
    private static void drawHorizontal(Canvas cv, int size, String n, String tg, String iconKey, int brand,
                                       boolean circle, Typeface bold, Typeface light) {
        float badge = size * 0.22f;
        float gap = size * 0.05f;
        Paint np = textPaint(0xFF101828, bold, size * 0.115f);
        Paint tp = textPaint(0xFF667085, light, size * 0.115f * 0.40f);
        float avail = size - badge - gap - size * 0.10f;
        fit(np, n, avail);
        float ns = np.getTextSize();
        tp.setTextSize(ns * 0.40f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, avail);
            th = inkH(tp, tg);
        }
        float nh = inkH(np, n);
        float g2 = ns * 0.34f;
        float textH = nh + (tg.isEmpty() ? 0 : g2 + th);
        float textW = Math.max(inkW(np, n), tg.isEmpty() ? 0 : inkW(tp, tg));
        float totalH = Math.max(badge, textH);
        float totalW = badge + gap + textW;
        float top = (size - totalH) / 2f;
        float left = (size - totalW) / 2f;
        // العلامة على اليمين
        float bx = left + totalW - badge / 2f;
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(brand);
        mark(cv, bx, top + totalH / 2f, badge, brand, circle);
        icon(cv, iconKey, bx, top + totalH / 2f, badge, fill);
        // النص على الشمال
        float tcx = left + textW / 2f;
        float ty = top + (totalH - textH) / 2f;
        drawInk(cv, n, tcx, ty + nh / 2f, np);
        if (!tg.isEmpty()) drawInk(cv, tg, tcx, ty + nh + g2 + th / 2f, tp);
    }

    // ---------- الأيقونات ----------

    /** أيقونات هندسية بسيطة، كلها مقروءة في حجم صغير ومتصلة من غير قطع طايرة. */
    static void drawIcon(Canvas cv, String key, float cx, float cy, float s, Paint stroke, Paint fill) {
        float h = s / 2f;
        Path path = new Path();
        switch (key == null ? "spark" : key) {
            case "coffee": {
                // كوباية مفتوحة من فوق: حرف مستقيم + بخار + مقبض متصل بالجسم
                float top = cy - h * 0.34f;
                float bot = cy + h * 0.50f;
                float left = cx - h * 0.54f;
                float right = cx + h * 0.12f;
                path.moveTo(left, top);
                path.lineTo(left, bot - h * 0.16f);
                path.quadTo(left, bot, left + h * 0.16f, bot);
                path.lineTo(right - h * 0.16f, bot);
                path.quadTo(right, bot, right, bot - h * 0.16f);
                path.lineTo(right, top);
                cv.drawPath(path, stroke);
                path.reset();
                path.moveTo(right, top + h * 0.14f);
                path.cubicTo(right + h * 0.46f, top + h * 0.16f,
                        right + h * 0.46f, bot - h * 0.30f,
                        right, bot - h * 0.26f);
                cv.drawPath(path, stroke);
                cv.drawLine(left - h * 0.10f, top, right + h * 0.10f, top, stroke);
                path.reset();
                path.moveTo(cx - h * 0.30f, top - h * 0.16f);
                path.quadTo(cx - h * 0.12f, top - h * 0.32f, cx - h * 0.30f, top - h * 0.48f);
                cv.drawPath(path, stroke);
                path.reset();
                path.moveTo(cx + h * 0.02f, top - h * 0.16f);
                path.quadTo(cx + h * 0.20f, top - h * 0.32f, cx + h * 0.02f, top - h * 0.48f);
                cv.drawPath(path, stroke);
                break;
            }
            case "leaf": {
                path.moveTo(cx + h * 0.58f, cy - h * 0.58f);
                path.quadTo(cx - h * 0.86f, cy - h * 0.34f, cx - h * 0.06f, cy + h * 0.60f);
                path.quadTo(cx + h * 0.64f, cy + h * 0.06f, cx + h * 0.58f, cy - h * 0.58f);
                cv.drawPath(path, stroke);
                cv.drawLine(cx - h * 0.06f, cy + h * 0.60f, cx + h * 0.48f, cy - h * 0.46f, stroke);
                cv.drawLine(cx - h * 0.06f, cy + h * 0.60f, cx - h * 0.40f, cy + h * 0.74f, stroke);
                break;
            }
            case "pen": {
                path.moveTo(cx - h * 0.60f, cy + h * 0.62f);
                path.lineTo(cx - h * 0.36f, cy + h * 0.06f);
                path.lineTo(cx + h * 0.26f, cy - h * 0.60f);
                path.lineTo(cx + h * 0.60f, cy - h * 0.26f);
                path.lineTo(cx - h * 0.02f, cy + h * 0.38f);
                path.close();
                cv.drawPath(path, stroke);
                break;
            }
            case "camera": {
                RectF body = new RectF(cx - h * 0.72f, cy - h * 0.34f, cx + h * 0.72f, cy + h * 0.58f);
                cv.drawRoundRect(body, h * 0.18f, h * 0.18f, stroke);
                cv.drawCircle(cx, cy + h * 0.12f, h * 0.30f, stroke);
                path.moveTo(cx - h * 0.30f, cy - h * 0.34f);
                path.lineTo(cx - h * 0.30f, cy - h * 0.52f);
                path.quadTo(cx - h * 0.30f, cy - h * 0.62f, cx - h * 0.18f, cy - h * 0.62f);
                path.lineTo(cx + h * 0.12f, cy - h * 0.62f);
                path.quadTo(cx + h * 0.24f, cy - h * 0.62f, cx + h * 0.24f, cy - h * 0.52f);
                path.lineTo(cx + h * 0.24f, cy - h * 0.34f);
                cv.drawPath(path, stroke);
                break;
            }
            case "fork": {
                for (int i = -1; i <= 1; i++) {
                    float x = cx + i * h * 0.30f;
                    cv.drawLine(x, cy - h * 0.64f, x, cy - h * 0.06f, stroke);
                }
                cv.drawLine(cx - h * 0.30f, cy - h * 0.06f, cx + h * 0.30f, cy - h * 0.06f, stroke);
                cv.drawLine(cx, cy - h * 0.06f, cx, cy + h * 0.64f, stroke);
                break;
            }
            case "star": {
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    float r = (i % 2 == 0) ? h * 0.70f : h * 0.30f;
                    float x = cx + (float) Math.cos(ang) * r;
                    float y = cy + (float) Math.sin(ang) * r;
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                path.close();
                cv.drawPath(path, stroke);
                break;
            }
            case "heart": {
                path.moveTo(cx, cy + h * 0.62f);
                path.cubicTo(cx - h * 1.05f, cy - h * 0.14f, cx - h * 0.46f, cy - h * 0.82f, cx, cy - h * 0.26f);
                path.cubicTo(cx + h * 0.46f, cy - h * 0.82f, cx + h * 1.05f, cy - h * 0.14f, cx, cy + h * 0.62f);
                cv.drawPath(path, stroke);
                break;
            }
            case "cart": {
                path.moveTo(cx - h * 0.76f, cy - h * 0.58f);
                path.lineTo(cx - h * 0.48f, cy - h * 0.58f);
                path.lineTo(cx - h * 0.22f, cy + h * 0.20f);
                path.lineTo(cx + h * 0.56f, cy + h * 0.20f);
                path.lineTo(cx + h * 0.74f, cy - h * 0.36f);
                path.lineTo(cx - h * 0.34f, cy - h * 0.36f);
                cv.drawPath(path, stroke);
                cv.drawCircle(cx - h * 0.08f, cy + h * 0.48f, h * 0.17f, fill);
                cv.drawCircle(cx + h * 0.44f, cy + h * 0.48f, h * 0.17f, fill);
                break;
            }
            case "home": {
                path.moveTo(cx - h * 0.68f, cy - h * 0.02f);
                path.lineTo(cx, cy - h * 0.66f);
                path.lineTo(cx + h * 0.68f, cy - h * 0.02f);
                cv.drawPath(path, stroke);
                path.reset();
                path.moveTo(cx - h * 0.46f, cy - h * 0.34f);
                path.lineTo(cx - h * 0.46f, cy + h * 0.62f);
                path.lineTo(cx + h * 0.46f, cy + h * 0.62f);
                path.lineTo(cx + h * 0.46f, cy - h * 0.34f);
                cv.drawPath(path, stroke);
                break;
            }
            default: {
                path.moveTo(cx, cy - h * 0.72f);
                path.lineTo(cx + h * 0.18f, cy - h * 0.18f);
                path.lineTo(cx + h * 0.72f, cy);
                path.lineTo(cx + h * 0.18f, cy + h * 0.18f);
                path.lineTo(cx, cy + h * 0.72f);
                path.lineTo(cx - h * 0.18f, cy + h * 0.18f);
                path.lineTo(cx - h * 0.72f, cy);
                path.lineTo(cx - h * 0.18f, cy - h * 0.18f);
                path.close();
                cv.drawPath(path, stroke);
                break;
            }
        }
    }

    public static String hex(int c) {
        return String.format(java.util.Locale.US, "#%06X", (c & 0xFFFFFF));
    }

    public static int dim(int c, float f) {
        int r = (int) (Color.red(c) * f), g = (int) (Color.green(c) * f), b = (int) (Color.blue(c) * f);
        return Color.rgb(Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }
}
