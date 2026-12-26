package com.mr.musaed;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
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

    /** الاتجاهات الأربعة: كل واحد لوحة ألوان ووزن خط مختلف. */
    public static final String[] DIRECTIONS = {"minimal", "geometric", "emblem", "line"};

    public static String directionFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "هندسي", "geometric", "زوايا", "شكل قوي")) return "geometric";
        if (has(t, "ختم", "شعار دائري", "emblem", "دائري", "سيل")) return "emblem";
        if (has(t, "خط رفيع", "خطوط", "line", "رفيع", "نحيف")) return "line";
        if (has(t, "مينيمال", "minimal", "بسيط", "هادي", "فضاء")) return "minimal";
        return "minimal";
    }

    public static String directionArabic(String d) {
        if ("geometric".equals(d)) return "هندسي";
        if ("emblem".equals(d)) return "ختم";
        if ("line".equals(d)) return "خط رفيع";
        return "مينيمال";
    }

    /** الخط الافتراضي لكل اتجاه — ويتغيّر لو الطلب قال «بخط …». */
    public static String familyForDirection(String direction) {
        if ("geometric".equals(direction)) return "tajawal";
        if ("line".equals(direction)) return "almarai";
        return "cairo";
    }

    /** بيرسم اللوجو: مارك من موديل الصور + الاسم بخط عربي مدمج. */
    /** مرجع المارك: إما شكل مرسوم بالكود، أو صورة من الموديل لو طلبت صريحة. */
    static final class MarkRef {
        final Bitmap model;
        final String kind;
        boolean mono;
        MarkRef(Bitmap model, String kind) { this.model = model; this.kind = kind; }
    }

    public static Bitmap render(Context ctx, int size, String name, String tagline, String markKind,
                                String family, String direction, int brand) {
        return render(ctx, size, name, tagline, new MarkRef(null, markKind), family, direction, brand);
    }

    public static Bitmap render(Context ctx, int size, String name, String tagline, Bitmap modelMark,
                                String markKind, String family, String direction, int brand) {
        return render(ctx, size, name, tagline, new MarkRef(modelMark, markKind), family, direction, brand);
    }

    static Bitmap render(Context ctx, int size, String name, String tagline, MarkRef mark,
                         String family, String direction, int brand) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        String dir = direction == null || direction.isEmpty() ? "minimal" : direction;
        String fam = family == null || family.isEmpty() ? familyForDirection(dir) : family;
        Typeface bold = face(ctx, fam, true), light = face(ctx, fam, false);
        String n = name == null ? "" : name.trim();
        String tg = tagline == null ? "" : tagline.trim();
        if ("geometric".equals(dir)) drawGeometric(cv, size, n, tg, mark, brand, bold, light);
        else if ("emblem".equals(dir)) drawEmblem(cv, size, n, tg, mark, brand, bold, light);
        else if ("line".equals(dir)) drawLine(cv, size, n, tg, mark, brand, bold, light);
        else drawMinimal(cv, size, n, tg, mark, brand, bold, light);
        return bm;
    }

    /** ألوان البالِت — «غير اللون» بيلف عليهم. */
    /** لون الأكسنت الوحيد في البريميوم (جزء من المونوجرام). */
    public static final int ACCENT = 0xFFB08D57;

    public static final int[] PALETTE = {0xFF2D6CDF, 0xFF0E7C66, 0xFF10243E, 0xFF7C2D12,
            0xFF6D28D9, 0xFFB45309, 0xFF0F766E, 0xFF9D174D};

    public static int nextColor(int c) {
        for (int i = 0; i < PALETTE.length; i++) if (PALETTE[i] == c) return PALETTE[(i + 1) % PALETTE.length];
        return PALETTE[0];
    }

    /** تكبير/تصغير التكوين كله حوالين المركز (لطلب «كبّر»/«صغّر»). */
    public static Bitmap zoom(Bitmap src, float factor) {
        if (src == null) return null;
        int size = src.getWidth();
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(0xFFFFFFFF);
        float d = size * factor;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(src, null, new RectF((size - d) / 2f, (size - d) / 2f,
                (size + d) / 2f, (size + d) / 2f), p);
        return out;
    }

    /** تلات مستويات تصميم حقيقية: بسيط (٠) / محترف (١) / بريميوم (٢)، مع variant للتغيير داخل نفس المستوى. */
    public static Bitmap renderLevel(Context ctx, int size, String name, String tagline, String markKind,
                                     String family, int brand, int level, int variant) {
        return renderLevel(ctx, size, name, tagline, new MarkRef(null, markKind), family, brand, level, variant);
    }

    public static Bitmap renderLevel(Context ctx, int size, String name, String tagline, Bitmap markBitmap,
                                     String family, int brand, int level, int variant) {
        return renderLevel(ctx, size, name, tagline, new MarkRef(markBitmap, "meem"), family, brand, level, variant);
    }

    /** نفس اللي فوق، بس بتقول إن المارك مونوجرام — فالشرطة بترسم في التكوين بعرض الاسم بالظبط. */
    public static Bitmap renderLevelMono(Context ctx, int size, String name, String tagline, Bitmap letters,
                                         String family, int brand, int level, int variant) {
        MarkRef mk = new MarkRef(letters, "meem");
        mk.mono = true;
        return renderLevel(ctx, size, name, tagline, mk, family, brand, level, variant);
    }

    static Bitmap renderLevel(Context ctx, int size, String n0, String t0, MarkRef mk,
                              String family, int brand, int level, int variant) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        String fam = family == null || family.isEmpty() ? "cairo" : family;
        Typeface bold = face(ctx, fam, true), light = face(ctx, fam, false);
        String n = n0 == null ? "" : n0.trim();
        String tg = t0 == null ? "" : t0.trim();
        int v = Math.max(0, variant);
        if (level >= 2) drawPremium(cv, size, n, tg, mk, brand, bold, light, v);
        else if (level == 1) drawPro(cv, size, n, tg, mk, brand, bold, light, v);
        else drawSimple(cv, size, n, tg, mk, brand, bold, light, v);
        return bm;
    }

    /** ٠) بسيط: علامة فوق الاسم، مسافات واسعة، لون واحد، من غير سطر تحتاني. */
    private static void drawSimple(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                   Typeface bold, Typeface light, int v) {
        fill(cv, 0xFFFFFFFF);
        float md = size * 0.20f;
        Paint np = textPaint(0xFF111827, bold, size * 0.135f);
        fit(np, n, size * 0.70f);
        float nh = inkH(np, n);
        float gap = size * (0.10f + 0.015f * (v % 3));
        float total = md + gap + nh;
        float top = (size - total) / 2f;
        mark(cv, mk, size / 2f, top + md / 2f, md, brand);
        drawInk(cv, n, size / 2f, top + md + gap + nh / 2f, np);
    }

    /**
     * ١) محترف: هرم واضح مارك ← اسم ← سطر وصفي، بمسافات متناسبة، والاسم أكبر من المارك.
     * ولو المارك مونوجرام: شرطته بتترسم في التكوين بعرض الاسم بالظبط عشان تربط الاتنين.
     */
    private static void drawPro(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                Typeface bold, Typeface light, int v) {
        fill(cv, 0xFFFFFFFF);
        float md = size * (0.150f + 0.004f * (v % 3));
        Paint np = textPaint(0xFF111827, bold, size * 0.138f);
        np.setLetterSpacing(0.026f);
        fit(np, n, size * 0.74f);
        String sub = tg == null ? "" : tg.trim();
        Paint tp = textPaint(0xFF6B7280, light, size * 0.029f);
        tp.setLetterSpacing(0.14f);
        if (!sub.isEmpty()) fit(tp, sub, size * 0.56f);
        float nw = inkW(np, n);
        float nh = inkH(np, n);
        float th = sub.isEmpty() ? 0 : inkH(tp, sub);
        float barH = mk != null && mk.mono ? size * 0.006f : 0f;
        float g1 = size * 0.062f;
        float gb = mk != null && mk.mono ? size * 0.030f : 0f;
        float g2 = sub.isEmpty() ? 0 : size * 0.036f;
        float total = md + g1 + barH + gb + nh + g2 + th;
        float top = (size - total) / 2f - size * 0.012f;
        mark(cv, mk, size / 2f, top + md / 2f, md, brand);
        float y = top + md + g1;
        if (barH > 0) {
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bp.setColor(brand);
            cv.drawRect(size / 2f - nw / 2f, y, size / 2f + nw / 2f, y + barH, bp);
            y += barH + gb;
        }
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        if (!sub.isEmpty()) drawInk(cv, sub, size / 2f, y + nh + g2 + th / 2f, tp);
    }

    /**
     * ٢) بريميوم: نفس هرم المحترف بس أهدى وأفخم — خلفية دافئة، مارك أصغر، اسم أكبر
     * بتباعد أوسع، وصف أخف، والشرطة رفيعة بلون الأكسنت، وهامش أكبر حوالين الكتلة.
     */
    private static void drawPremium(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                    Typeface bold, Typeface light, int v) {
        fill(cv, 0xFFF8F6F1);
        float md = size * ((mk != null && mk.mono ? 0.128f : 0.152f) + 0.004f * (v % 3));
        Paint np = textPaint(0xFF14110F, bold, size * 0.166f);
        np.setLetterSpacing(0.040f);
        fit(np, n, size * 0.70f);
        String sub = tg == null ? "" : tg.trim();
        Paint tp = textPaint(0xFF6E655C, light, size * 0.031f);
        tp.setLetterSpacing(0.22f);
        if (!sub.isEmpty()) fit(tp, sub, size * 0.50f);
        float nw = inkW(np, n);
        float nh = inkH(np, n);
        float th = sub.isEmpty() ? 0 : inkH(tp, sub);
        float barH = mk != null && mk.mono ? size * 0.0045f : 0f;
        float g1 = size * 0.070f;
        float gb = mk != null && mk.mono ? size * 0.038f : 0f;
        float g2 = sub.isEmpty() ? 0 : size * 0.042f;
        float total = md + g1 + barH + gb + nh + g2 + th;
        float top = (size - total) / 2f - size * 0.010f;
        mark(cv, mk, size / 2f, top + md / 2f, md, brand);
        float y = top + md + g1;
        if (barH > 0) {
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bp.setColor(ACCENT);
            cv.drawRect(size / 2f - nw / 2f, y, size / 2f + nw / 2f, y + barH, bp);
            y += barH + gb;
        }
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        if (!sub.isEmpty()) drawInk(cv, sub, size / 2f, y + nh + g2 + th / 2f, tp);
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

    private static void fit(Paint p, String s, float maxW) {
        if (s == null || s.isEmpty() || maxW <= 0) return;
        for (int i = 0; i < 3; i++) {
            float w = inkW(p, s);
            if (w <= maxW || w < 1f) return;
            p.setTextSize(p.getTextSize() * (maxW / w) * 0.995f);
        }
    }

    private static void drawInk(Canvas cv, String s, float cx, float cy, Paint p) {
        if (s == null || s.isEmpty()) return;
        Rect r = new Rect();
        p.getTextBounds(s, 0, s.length(), r);
        float baseline = cy - (r.top + r.bottom) / 2f;
        cv.drawText(s, cx, baseline, p);
    }

    /** بيرسم المارك: صورة الموديل لو موجودة، وإلا الشكل الهندسي المرسوم بالكود. */
    /** حروف الاسم كعلامة (مونوجرام): عربي = أول حرف كبير، لاتيني = أول حرفين أو أول حرف من كلمتين. */
    public static String initials(String name) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return "";
        boolean arabic = n.charAt(0) >= '\u0600' && n.charAt(0) <= '\u06FF';
        String[] w = n.split("\\s+");
        if (arabic) return String.valueOf(n.charAt(0));
        if (w.length >= 2 && !w[0].isEmpty() && !w[1].isEmpty()) {
            return ("" + w[0].charAt(0) + w[1].charAt(0)).toUpperCase(java.util.Locale.ROOT);
        }
        if (n.length() == 1) return n.toUpperCase(java.util.Locale.ROOT);
        return n.substring(0, 2).toUpperCase(java.util.Locale.ROOT);
    }

    /** حروف المونوجرام بس (من غير الشرطة) — المستويات المحترف/بريميوم بيرسموا الشرطة بعرض الاسم. */
    public static Bitmap monogramLetters(Context ctx, String name, int px, int color, String family) {
        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        String ini = initials(name);
        if (ini.isEmpty()) return bm;
        Typeface bold = face(ctx, family == null ? "cairo" : family, true);
        Paint p = textPaint(color, bold, px * 0.72f);
        fit(p, ini, px * 0.84f);
        drawInk(cv, ini, px / 2f, px / 2f, p);
        return bm;
    }

    /** مونوجرام بلونين: الحروف بلون والشرطة اللي تحتها بلون تاني (أكسنت جزء من العلامة نفسها). */
    public static Bitmap monogram2(Context ctx, String name, int px, int letterColor, int barColor, String family) {
        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        String ini = initials(name);
        if (ini.isEmpty()) return bm;
        Typeface bold = face(ctx, family == null ? "cairo" : family, true);
        Paint p = textPaint(letterColor, bold, px * 0.72f);
        fit(p, ini, px * 0.84f);
        float w = inkW(p, ini);
        float h = inkH(p, ini);
        float cy = px * 0.44f;
        drawInk(cv, ini, px / 2f, cy, p);
        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(barColor);
        float bw = Math.max(px * 0.30f, w * 0.92f);
        float by = cy + h / 2f + px * 0.10f;
        cv.drawRect(px / 2f - bw / 2f, by, px / 2f + bw / 2f, by + px * 0.05f, bar);
        return bm;
    }

    /** بيرسم المونوجرام كصورة شفافة عشان تتحط مكان المارك. */
    public static Bitmap monogram(Context ctx, String name, int px, int color, String family) {
        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        String ini = initials(name);
        if (ini.isEmpty()) return bm;
        Typeface bold = face(ctx, family == null ? "cairo" : family, true);
        Paint p = textPaint(color, bold, px * 0.72f);
        fit(p, ini, px * 0.84f);
        float w = inkW(p, ini);
        float h = inkH(p, ini);
        float cy = px * 0.44f;
        drawInk(cv, ini, px / 2f, cy, p);
        Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        bar.setColor(color);
        float bw = Math.max(px * 0.30f, w * 0.92f);
        float by = cy + h / 2f + px * 0.10f;
        cv.drawRect(px / 2f - bw / 2f, by, px / 2f + bw / 2f, by + px * 0.05f, bar);
        return bm;
    }

    /** بيرسم المارك بألوانه زي ما هي (من غير تلوين) — للبريميوم اللي الأكسنت جزء منه. */
    private static void markRaw(Canvas cv, MarkRef mk, float cx, float cy, float d, int fallbackColor) {
        if (mk == null || mk.model == null) {
            mark(cv, mk, cx, cy, d, fallbackColor);
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(mk.model, null, new RectF(cx - d / 2f, cy - d / 2f, cx + d / 2f, cy + d / 2f), p);
    }

    private static void mark(Canvas cv, MarkRef mk, float cx, float cy, float d, int color) {
        if (mk != null && mk.model != null) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setFilterBitmap(true);
            p.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
            RectF dst = new RectF(cx - d / 2f, cy - d / 2f, cx + d / 2f, cy + d / 2f);
            cv.drawBitmap(mk.model, null, dst, p);
            return;
        }
        LogoMarks.draw(cv, mk == null ? "meem" : mk.kind, cx, cy, d, color);
    }

    private static void fill(Canvas cv, int color) {
        cv.drawColor(color);
    }

    /** ١) مينيمال: مارك صغير فوق اسم كبير، فضاء أبيض كتير. */
    private static void drawMinimal(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                    Typeface bold, Typeface light) {
        fill(cv, 0xFFFFFFFF);
        float md = size * 0.205f;
        Paint np = textPaint(0xFF111827, bold, size * 0.145f);
        fit(np, n, size * 0.74f);
        float ns = np.getTextSize();
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF6B7280, light, size * 0.034f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, size * 0.56f);
            th = inkH(tp, tg);
        }
        float g1 = size * 0.085f;
        float g2 = size * 0.055f;
        float total = md + g1 + nh + (tg.isEmpty() ? 0 : g2 + th);
        float top = (size - total) / 2f;
        mark(cv, mk, size / 2f, top + md / 2f, md, brand);
        float y = top + md + g1;
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        if (!tg.isEmpty()) drawInk(cv, tg, size / 2f, y + nh + g2 + th / 2f, tp);
    }

    /** ٢) هندسي: مارك كبير على اليمين والاسم جنبه. */
    private static void drawGeometric(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                      Typeface bold, Typeface light) {
        fill(cv, 0xFFF4F7F6);
        float md = size * 0.33f;
        float gap = size * 0.065f;
        float avail = size - md - gap - size * 0.10f;
        Paint np = textPaint(0xFF0B1F1A, bold, size * 0.115f);
        fit(np, n, avail);
        float ns = np.getTextSize();
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF5B6B66, light, ns * 0.38f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, avail);
            th = inkH(tp, tg);
        }
        float g2 = ns * 0.34f;
        float textH = nh + (tg.isEmpty() ? 0 : g2 + th);
        float totalH = Math.max(md, textH);
        float top = (size - totalH) / 2f;
        float right = size - size * 0.055f;
        mark(cv, mk, right - md / 2f, top + totalH / 2f, md, brand);
        float tcx = right - md - gap - avail / 2f;
        float ty = top + (totalH - textH) / 2f;
        drawInk(cv, n, tcx, ty + nh / 2f, np);
        if (!tg.isEmpty()) drawInk(cv, tg, tcx, ty + nh + g2 + th / 2f, tp);
    }

    /** ٣) ختم: مارك كبير بين شرطتين رفيعتين والاسم بينهم — إطار مطبعي، مش دايرة. */
    private static void drawEmblem(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                   Typeface bold, Typeface light) {
        fill(cv, 0xFFF7F5F0);
        float md = size * 0.275f;
        Paint np = textPaint(0xFF10243E, bold, size * 0.098f);
        fit(np, n, size * 0.62f);
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF6B6F76, light, size * 0.032f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, size * 0.50f);
            th = inkH(tp, tg);
        }
        float ruleW = size * 0.44f;
        float ruleH = size * 0.0045f;
        float g1 = size * 0.055f;
        float g2 = size * 0.045f;
        float total = ruleH + g1 + md + g1 + nh + (tg.isEmpty() ? 0 : g2 + th) + g1 + ruleH;
        float top = (size - total) / 2f;
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setColor(0xFFC9A227);
        float y = top;
        cv.drawRoundRect(new RectF(size / 2f - ruleW / 2f, y, size / 2f + ruleW / 2f, y + ruleH),
                ruleH / 2f, ruleH / 2f, rp);
        y += ruleH + g1;
        mark(cv, mk, size / 2f, y + md / 2f, md, brand);
        y += md + g1;
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        y += nh;
        if (!tg.isEmpty()) {
            y += g2;
            drawInk(cv, tg, size / 2f, y + th / 2f, tp);
            y += th;
        }
        y += g1;
        cv.drawRoundRect(new RectF(size / 2f - ruleW / 2f, y, size / 2f + ruleW / 2f, y + ruleH),
                ruleH / 2f, ruleH / 2f, rp);
    }

    /** ٤) خط: مارك صغير، شرطة رفيعة، واسم بوزن خفيف. */
    private static void drawLine(Canvas cv, int size, String n, String tg, MarkRef mk, int brand,
                                 Typeface bold, Typeface light) {
        fill(cv, 0xFFFFFFFF);
        float md = size * 0.195f;
        Paint np = textPaint(0xFF27272A, light, size * 0.115f);
        fit(np, n, size * 0.70f);
        float ns = np.getTextSize();
        float nh = inkH(np, n);
        Paint tp = textPaint(0xFF71717A, light, size * 0.031f);
        float th = 0f;
        if (!tg.isEmpty()) {
            fit(tp, tg, size * 0.54f);
            th = inkH(tp, tg);
        }
        float ruleH = size * 0.004f;
        float ruleW = size * 0.24f;
        float g1 = size * 0.055f;
        float g2 = size * 0.045f;
        float g3 = size * 0.055f;
        float total = md + g1 + ruleH + g2 + nh + (tg.isEmpty() ? 0 : g3 + th);
        float top = (size - total) / 2f;
        mark(cv, mk, size / 2f, top + md / 2f, md, brand);
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setColor(0xFFA1A1AA);
        float ry = top + md + g1;
        cv.drawRoundRect(new RectF(size / 2f - ruleW / 2f, ry, size / 2f + ruleW / 2f, ry + ruleH),
                ruleH / 2f, ruleH / 2f, rp);
        float y = ry + ruleH + g2;
        drawInk(cv, n, size / 2f, y + nh / 2f, np);
        if (!tg.isEmpty()) drawInk(cv, tg, size / 2f, y + nh + g3 + th / 2f, tp);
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
