package com.mr.musaed;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** قوالب تصميم جاهزة: الخلفية صورة مولّدة، والنص العربي بيتكتب بالكود فوقها. */
public final class Design {

    public static class Tpl {
        public final String id;
        public final String label;
        public final int w;
        public final int h;
        public final String hint;

        Tpl(String id, String label, int w, int h, String hint) {
            this.id = id;
            this.label = label;
            this.w = w;
            this.h = h;
            this.hint = hint;
        }
    }

    public static final Tpl[] TPLS = {
            new Tpl("post", "بوست خصم", 1080, 1080, "مربع — فيسبوك وإنستجرام"),
            new Tpl("story", "ستوري", 1080, 1920, "طولي — ستوري وريلز"),
            new Tpl("banner", "بانر", 1200, 628, "أفقي — إعلانات وموقع"),
            new Tpl("cover", "غلاف", 1500, 500, "غلاف صفحة أو قناة"),
            new Tpl("logo", "لوجو + اسم", 1080, 1080, "شعار بحروف عربية")
    };

    private Design() {}

    public static Tpl byId(String id) {
        for (Tpl t : TPLS) if (t.id.equals(id)) return t;
        return TPLS[0];
    }

    /** هل الطلب بتاع تصميم (بوست/ستوري/بانر/غلاف/لوجو)؟ */
    public static boolean wantsDesign(String q) {
        if (q == null) return false;
        String s = q.toLowerCase(Locale.ROOT);
        String[] keys = {"بوست", "بوستة", "ستوري", "ستورى", "بانر", "غلاف", "لوجو", "شعار",
                "تصميم", "اعلان", "إعلان", "بوستر", "post", "story", "banner", "cover", "logo",
                "flyer", "design"};
        for (String k : keys) if (s.contains(k)) return true;
        return false;
    }

    public static Tpl guess(String q) {
        String s = q == null ? "" : q.toLowerCase(Locale.ROOT);
        if (s.contains("ستوري") || s.contains("ستورى") || s.contains("story")) return byId("story");
        if (s.contains("بانر") || s.contains("banner")) return byId("banner");
        if (s.contains("غلاف") || s.contains("cover")) return byId("cover");
        if (s.contains("لوجو") || s.contains("شعار") || s.contains("logo")) return byId("logo");
        return byId("post");
    }

    /** عنوان مقترح من طلب المستخدم. */
    public static String headlineFrom(String q) {
        if (q == null) return "";
        String s = q.trim();
        String[] drop = {"اعمل", "إعمل", "صمم", "صمّم", "اعملي", "بوست", "ستوري", "ستورى",
                "بانر", "غلاف", "لوجو", "شعار", "تصميم", "إعلان", "اعلان", "بوستر", "لي", "من فضلك"};
        for (String d : drop) s = s.replace(d, " ");
        s = s.replaceAll("\\s+", " ").trim();
        if (s.length() > 70) s = s.substring(0, 70);
        return s;
    }

    public static String badgeFrom(String q) {
        if (q == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{1,2})\\s*٪|(\\d{1,2})\\s*%").matcher(q);
        if (m.find()) {
            String n = m.group(1) != null ? m.group(1) : m.group(2);
            return "خصم " + n + "٪";
        }
        if (q.contains("خصم")) return "خصم";
        return "";
    }

    /** وصف إنجليزي للخلفية من غير كلام أو حروف — عشان الصورة تطلع خلفية بس. */
    public static String bgPrompt(String userText, Tpl t) {
        String base = "abstract premium background, soft gradient, subtle geometric texture, "
                + "clean empty space, no text, no letters, no words, no watermark, high quality";
        String s = userText == null ? "" : userText.toLowerCase(Locale.ROOT);
        if (s.contains("قهوة") || s.contains("coffee")) base = "coffee beans and warm brown tones, " + base;
        else if (s.contains("مطعم") || s.contains("أكل") || s.contains("food")) base = "food photography background, warm colors, " + base;
        else if (s.contains("ملابس") || s.contains("موضة") || s.contains("fashion")) base = "fashion studio backdrop, soft fabric, " + base;
        else if (s.contains("عقار") || s.contains("شقة") || s.contains("real estate")) base = "modern architecture, soft daylight, " + base;
        else if (s.contains("رياضة") || s.contains("جيم") || s.contains("gym")) base = "dark gym texture, energetic lighting, " + base;
        else if (s.contains("تعليم") || s.contains("كورس") || s.contains("course")) base = "clean study desk, soft light, " + base;
        return base;
    }

    // ---------- الرسم ----------

    public static Bitmap render(Tpl t, Bitmap bg, String headline, String sub, String badge) {
        Bitmap out = Bitmap.createBitmap(t.w, t.h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(0xFF0B1220);
        boolean logo = "logo".equals(t.id);
        if (logo) {
            cv.drawColor(0xFFF7F8FB);
        } else if (bg != null) {
            drawCover(cv, bg, t.w, t.h);
            Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
            scrim.setShader(new LinearGradient(0, t.h * 0.28f, 0, t.h,
                    new int[]{0x00000000, 0xD9000000}, null, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, t.w, t.h, scrim);
        }

        float margin = t.w * 0.075f;
        float maxTextW = t.w - margin * 2;

        if (logo) {
            float mark = t.w * 0.42f;
            if (bg != null) {
                RectF dst = new RectF((t.w - mark) / 2f, t.h * 0.12f,
                        (t.w + mark) / 2f, t.h * 0.12f + mark);
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                cv.drawBitmap(roundCrop(bg, (int) mark), null, dst, p);
            }
            Paint hp = textPaint(t.w * 0.085f, 0xFF101828, true);
            List<String> hl = wrap(headline, hp, maxTextW);
            float y = t.h * 0.12f + mark + t.w * 0.09f;
            for (String line : hl) {
                drawCentered(cv, line, hp, t.w / 2f, y, t.w * 0.05f);
                y += hp.getTextSize() * 1.22f;
            }
            Paint accent = new Paint(Paint.ANTI_ALIAS_FLAG);
            accent.setColor(0xFF2D6CDF);
            cv.drawRoundRect(new RectF(t.w / 2f - t.w * 0.06f, y - hp.getTextSize() * 0.15f,
                    t.w / 2f + t.w * 0.06f, y - hp.getTextSize() * 0.15f + t.w * 0.008f),
                    t.w * 0.004f, t.w * 0.004f, accent);
            y += t.w * 0.05f;
            Paint sp = textPaint(t.w * 0.038f, 0xFF667085, false);
            for (String line : wrap(sub, sp, maxTextW)) {
                drawCentered(cv, line, sp, t.w / 2f, y, t.w * 0.03f);
                y += sp.getTextSize() * 1.35f;
            }
            return out;
        }

        float headSize = t.w * 0.085f;
        float subSize = t.w * 0.042f;
        float bottomPad = t.h * 0.09f;
        if ("story".equals(t.id)) {
            headSize = t.w * 0.095f;
            subSize = t.w * 0.045f;
            bottomPad = t.h * 0.16f;
        } else if ("banner".equals(t.id)) {
            headSize = t.w * 0.062f;
            subSize = t.w * 0.032f;
            bottomPad = t.h * 0.12f;
        } else if ("cover".equals(t.id)) {
            headSize = t.w * 0.044f;
            subSize = t.w * 0.024f;
            bottomPad = t.h * 0.14f;
        }

        Paint hp = textPaint(headSize, 0xFFFFFFFF, true);
        Paint sp = textPaint(subSize, 0xF2FFFFFF, false);
        List<String> head = wrap(headline, hp, maxTextW);
        List<String> subLines = wrap(sub, sp, maxTextW);

        float total = head.size() * hp.getTextSize() * 1.2f;
        if (!subLines.isEmpty()) total += subLines.size() * sp.getTextSize() * 1.35f + subSize * 0.5f;
        float y = t.h - bottomPad - total + hp.getTextSize();

        for (String line : head) {
            drawRight(cv, line, hp, t.w - margin, y);
            y += hp.getTextSize() * 1.2f;
        }
        if (!subLines.isEmpty()) {
            y += subSize * 0.3f;
            for (String line : subLines) {
                drawRight(cv, line, sp, t.w - margin, y);
                y += sp.getTextSize() * 1.35f;
            }
        }

        if (badge != null && !badge.trim().isEmpty()) {
            Paint bp = textPaint(t.w * 0.045f, 0xFFFFFFFF, true);
            float tw = bp.measureText(badge);
            float padH = t.w * 0.035f, padV = t.w * 0.022f;
            float bx = margin, by = t.h * 0.07f;
            RectF box = new RectF(bx, by, bx + tw + padH * 2, by + bp.getTextSize() + padV * 2);
            Paint bgp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgp.setColor(0xFFE5484D);
            cv.drawRoundRect(box, box.height() / 2f, box.height() / 2f, bgp);
            cv.drawText(badge, box.left + padH, box.top + padV + bp.getTextSize() * 0.82f, bp);
        }
        return out;
    }

    private static Paint textPaint(float size, int color, boolean bold) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setShadowLayer(size * 0.06f, 0, size * 0.02f, 0x99000000);
        p.setTextAlign(Paint.Align.RIGHT);
        return p;
    }

    private static void drawRight(Canvas cv, String text, Paint p, float right, float baseline) {
        p.setTextAlign(Paint.Align.RIGHT);
        cv.drawText(text, right, baseline, p);
    }

    private static void drawCentered(Canvas cv, String text, Paint p, float cx, float baseline, float shadow) {
        p.setTextAlign(Paint.Align.CENTER);
        p.setShadowLayer(shadow, 0, shadow * 0.3f, 0x33000000);
        cv.drawText(text, cx, baseline, p);
    }

    private static List<String> wrap(String text, Paint p, float maxW) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return lines;
        for (String para : text.split("\n")) {
            String[] words = para.trim().split("\\s+");
            StringBuilder line = new StringBuilder();
            for (String wd : words) {
                if (wd.isEmpty()) continue;
                String cand = line.length() == 0 ? wd : line.toString() + " " + wd;
                if (line.length() == 0 || p.measureText(cand) <= maxW) {
                    line.setLength(0);
                    line.append(cand);
                } else {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(wd);
                }
            }
            if (line.length() > 0) lines.add(line.toString());
        }
        return lines;
    }

    private static void drawCover(Canvas cv, Bitmap b, int w, int h) {
        float sw = b.getWidth(), sh = b.getHeight();
        float scale = Math.max(w / sw, h / sh);
        float dw = sw * scale, dh = sh * scale;
        RectF dst = new RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
        cv.drawBitmap(b, null, dst, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
    }

    private static Bitmap roundCrop(Bitmap src, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        android.graphics.Path clip = new android.graphics.Path();
        RectF r = new RectF(0, 0, size, size);
        clip.addRoundRect(r, size * 0.22f, size * 0.22f, android.graphics.Path.Direction.CW);
        cv.clipPath(clip);
        drawCover(cv, src, size, size);
        return out;
    }
}
