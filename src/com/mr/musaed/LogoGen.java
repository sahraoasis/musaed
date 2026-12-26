package com.mr.musaed;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;

/**
 * مارك اللوجو: بيتولّد بموديل الصور (شكل مجرد، بدون حروف)، وبعدين بيتنضف في الكود:
 * الخلفية تتشال، يتقفل على لونين، يتقص على الحبر، ويتوسّط.
 */
public final class LogoGen {

    public static class Mark {
        public Bitmap bmp;
        public boolean ok;
        public String error = "";
        public int attempts;
    }

    private LogoGen() {}

    /** وصف إنجليزي قصير للموضوع — الوصف القصير بيطلع أشكال فلات أنضف. */
    static String subject(String iconKey) {
        if ("coffee".equals(iconKey)) return "coffee cup";
        if ("leaf".equals(iconKey)) return "leaf";
        if ("pen".equals(iconKey)) return "pen nib";
        if ("camera".equals(iconKey)) return "camera";
        if ("fork".equals(iconKey)) return "fork and knife";
        if ("star".equals(iconKey)) return "star";
        if ("heart".equals(iconKey)) return "heart";
        if ("cart".equals(iconKey)) return "shopping cart";
        if ("home".equals(iconKey)) return "house";
        return "abstract spark";
    }

    /** البرومبت: قصير، بدون كلام عن الحروف، وبيطلب فلات صريح. */
    public static String prompt(String iconKey, String direction, int seed) {
        String subj = subject(iconKey);
        if ("geometric".equals(direction)) {
            return "geometric logo mark, " + subj + ", flat vector, bold solid shapes, white background, no text";
        }
        if ("emblem".equals(direction)) {
            return "emblem logo mark, " + subj + ", flat vector, solid shapes, symmetrical, white background, no text";
        }
        if ("line".equals(direction)) {
            return "thin line logo mark, " + subj + ", flat vector, single weight strokes, white background, no text";
        }
        return "logo mark, " + subj + ", flat vector, simple solid shape, white background, minimal, no text";
    }

    /**
     * بيولّد المارك وينضفه. بيجرّب لحد ٣ محاولات (بذرة مختلفة كل مرة) ويرفض النتيجة
     * لو الحبر قليل أوي أو غطّى الصورة كلها (يعني الموديل طلع صورة مش علامة).
     */
    public static Mark make(String iconKey, String direction, int inkColor) {
        Mark out = new Mark();
        for (int i = 0; i < 3; i++) {
            out.attempts = i + 1;
            String p = prompt(iconKey, direction, i);
            ImageGen.Result r = ImageGen.generate(p, 768, 768);
            if (!r.ok || r.image == null) {
                out.error = r.error;
                sleep(3000);
                continue;
            }
            Bitmap src = android.graphics.BitmapFactory.decodeByteArray(r.image, 0, r.image.length);
            if (src == null) {
                out.error = "الصورة رجعت مش مقروءة";
                continue;
            }
            Bitmap clean = clean(src, inkColor);
            if (clean == null) {
                out.error = "الشكل اللي طلع مش صالح كمارك";
                continue;
            }
            out.ok = true;
            out.bmp = clean;
            return out;
        }
        if (out.error == null || out.error.isEmpty()) out.error = "مش قادر أولّد مارك واضح";
        return out;
    }

    /**
     * تنضيف: ياخد لون الخلفية من الكورنرات، يشيل كل قريب منها، يحوّل الباقي لحبر بلون واحد،
     * ويقص على حدود الحبر. بيرجع null لو التغطية مش منطقية.
     */
    public static Bitmap clean(Bitmap src, int inkColor) {
        int w = src.getWidth(), h = src.getHeight();
        if (w < 32 || h < 32) return null;
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        // لون الخلفية: متوسط الكورنرات
        int[] corners = {px[0], px[w - 1], px[(h - 1) * w], px[h * w - 1]};
        int br = 0, bg = 0, bb = 0;
        for (int c : corners) {
            br += (c >> 16) & 0xFF;
            bg += (c >> 8) & 0xFF;
            bb += c & 0xFF;
        }
        br /= 4; bg /= 4; bb /= 4;
        int inkR = Color.red(inkColor), inkG = Color.green(inkColor), inkB = Color.blue(inkColor);
        int minX = w, minY = h, maxX = -1, maxY = -1;
        long ink = 0;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                int dr = Math.abs(r - br), dg = Math.abs(g - bg), db = Math.abs(b - bb);
                int dist = Math.max(dr, Math.max(dg, db));
                int lum = (r * 30 + g * 59 + b * 11) / 100;
                boolean isInk = dist > 42 && lum < 215;
                if (isInk) {
                    out[y * w + x] = (0xFF000000 | (inkR << 16) | (inkG << 8) | inkB);
                    ink++;
                    if (x < minX) minX = x;
                    if (y < minY) minY = y;
                    if (x > maxX) maxX = x;
                    if (y > maxY) maxY = y;
                } else {
                    out[y * w + x] = 0;
                }
            }
        }
        // يشيل الأجزاء الصغيرة المنفصلة (زي أثر العلامة المائية أو نويز)
        dropSmallBlobs(out, w, h);
        minX = w; minY = h; maxX = -1; maxY = -1; ink = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (out[y * w + x] == 0) continue;
                ink++;
                if (x < minX) minX = x;
                if (y < minY) minY = y;
                if (x > maxX) maxX = x;
                if (y > maxY) maxY = y;
            }
        }
        double ratio = ink / (double) (w * h);
        if (ratio < 0.04 || ratio > 0.90 || maxX < minX || maxY < minY) return null;
        // هامش صغير حوالين الحبر
        int pad = Math.max(2, (int) (Math.max(maxX - minX, maxY - minY) * 0.02f));
        minX = Math.max(0, minX - pad);
        minY = Math.max(0, minY - pad);
        maxX = Math.min(w - 1, maxX + pad);
        maxY = Math.min(h - 1, maxY + pad);
        int cw = maxX - minX + 1, ch = maxY - minY + 1;
        Bitmap full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        full.setPixels(out, 0, w, 0, 0, w, h);
        Bitmap crop = Bitmap.createBitmap(full, minX, minY, cw, ch);
        // مربّع شفاف حوالين الشكل عشان النِسَب تفضل صح
        int side = Math.max(cw, ch);
        Bitmap square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(square);
        cv.drawBitmap(crop, (side - cw) / 2f, (side - ch) / 2f, null);
        return square;
    }

    /** بيحتفظ بأكبر كتلة متصلة (وأي كتلة ≥ ١٥٪ منها) وبيمسح الباقي. */
    static void dropSmallBlobs(int[] px, int w, int h) {
        int n = w * h;
        int[] label = new int[n];
        int[] stack = new int[n];
        int best = 0;
        java.util.ArrayList<Integer> sizes = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
        int cur = 0;
        for (int i = 0; i < n; i++) {
            if (px[i] == 0 || label[i] != 0) continue;
            cur++;
            int sp = 0, size = 0;
            stack[sp++] = i;
            label[i] = cur;
            while (sp > 0) {
                int p = stack[--sp];
                size++;
                int x = p % w, y = p / w;
                if (x > 0 && px[p - 1] != 0 && label[p - 1] == 0) { label[p - 1] = cur; stack[sp++] = p - 1; }
                if (x < w - 1 && px[p + 1] != 0 && label[p + 1] == 0) { label[p + 1] = cur; stack[sp++] = p + 1; }
                if (y > 0 && px[p - w] != 0 && label[p - w] == 0) { label[p - w] = cur; stack[sp++] = p - w; }
                if (y < h - 1 && px[p + w] != 0 && label[p + w] == 0) { label[p + w] = cur; stack[sp++] = p + w; }
            }
            ids.add(cur);
            sizes.add(size);
            if (size > best) best = size;
        }
        if (best <= 0) return;
        java.util.HashSet<Integer> keep = new java.util.HashSet<>();
        for (int k = 0; k < ids.size(); k++) {
            if (sizes.get(k) >= best * 0.15) keep.add(ids.get(k));
        }
        for (int i = 0; i < n; i++) {
            if (px[i] != 0 && !keep.contains(label[i])) px[i] = 0;
        }
    }

    /** يكبّر المارك لعرض مطلوب مع الحفاظ على النسبة. */
    public static Bitmap scaled(Bitmap mark, int targetPx) {
        if (mark == null) return null;
        return Bitmap.createScaledBitmap(mark, targetPx, targetPx, true);
    }

    /** بيتأكد إن الشكل مقروء في حجم صغير: بيرجّع نسبة الحبر. */
    public static double inkRatio(Bitmap bm) {
        try {
            int w = bm.getWidth(), h = bm.getHeight();
            int[] px = new int[w * h];
            bm.getPixels(px, 0, w, 0, 0, w, h);
            int n = 0;
            for (int c : px) if ((c >>> 24) > 40) n++;
            return n / (double) (w * h);
        } catch (Exception e) {
            return 0;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}
