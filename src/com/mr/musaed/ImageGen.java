package com.mr.musaed;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** توليد صور مجاني من غير مفتاح عبر Pollinations (موديل sana). */
public final class ImageGen {

    public static class Result {
        public boolean ok;
        public byte[] image;
        public String error = "";
        public long tookMs;
    }

    private ImageGen() {}

    public static final String MODEL = "sana";

    public static String promptUrl(String prompt, int w, int h) {
        try {
            String q = URLEncoder.encode(prompt == null ? "" : prompt.trim(), "UTF-8").replace("+", "%20");
            int width = Math.max(256, Math.min(1024, w));
            int height = Math.max(256, Math.min(1024, h));
            return "https://image.pollinations.ai/prompt/" + q
                    + "?width=" + width + "&height=" + height + "&model=" + MODEL
                    + "&nologo=true&seed=" + (System.currentTimeMillis() % 1000000);
        } catch (Exception e) {
            return null;
        }
    }

    /** يولّد صورة، ولو الخدمة ردت 402 (حد مجاني) يستنى retry-after، ولو 503 يعيد المحاولة. */
    public static Result generate(String prompt, int w, int h) {
        Result out = new Result();
        long t0 = System.currentTimeMillis();
        String url = promptUrl(prompt, w, h);
        if (url == null || prompt == null || prompt.trim().isEmpty()) {
            out.error = "الوصف فاضي — اكتب إيه الصورة اللي عايزها.";
            return out;
        }
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(120000);
                c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
                c.setRequestProperty("Accept", "image/*");
                int code = c.getResponseCode();
                if (code == 200) {
                    InputStream is = c.getInputStream();
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                    is.close();
                    c.disconnect();
                    byte[] bytes = bos.toByteArray();
                    if (bytes.length < 1000) {
                        out.error = "الصورة رجعت فاضية — جرّب تاني.";
                        out.tookMs = System.currentTimeMillis() - t0;
                        return out;
                    }
                    if (isBlank(bytes)) {
                        out.error = "خدمة الصور رجّعت صورة فاضية (تدرّج رمادي) — مش صورة حقيقية. جرّب تاني بعد شوية.";
                        out.tookMs = System.currentTimeMillis() - t0;
                        return out;
                    }
                    out.ok = true;
                    out.image = stripWatermark(bytes);
                    out.tookMs = System.currentTimeMillis() - t0;
                    return out;
                }
                if (code == 402) {
                    String ra = c.getHeaderField("retry-after");
                    int wait = 20;
                    try {
                        if (ra != null) wait = Math.min(60, Math.max(5, Integer.parseInt(ra.trim())));
                    } catch (Exception ignored) {
                    }
                    c.disconnect();
                    out.error = "حد التوليد المجاني (صورة كل ٤٥ ثانية) — استنى " + wait + " ثانية وجرب تاني.";
                    if (attempt < 2) {
                        Thread.sleep(wait * 1000L);
                        continue;
                    }
                    out.tookMs = System.currentTimeMillis() - t0;
                    return out;
                }
                if (code == 503 || code >= 500) {
                    c.disconnect();
                    if (attempt < 2) {
                        Thread.sleep(3000);
                        continue;
                    }
                    out.error = "خدمة الصور مشغولة دلوقتي — جرّب بعد شوية.";
                    out.tookMs = System.currentTimeMillis() - t0;
                    return out;
                }
                c.disconnect();
                out.error = "مش قادر أولّد الصورة (HTTP " + code + ").";
                out.tookMs = System.currentTimeMillis() - t0;
                return out;
            } catch (Exception e) {
                if (attempt < 2) {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException ignored) {
                    }
                    continue;
                }
                out.error = "مش قادر أوصل لخدمة الصور — اتأكد من النت.";
                out.tookMs = System.currentTimeMillis() - t0;
                return out;
            }
        }
        out.tookMs = System.currentTimeMillis() - t0;
        return out;
    }

    /** يكتب الصورة في ملف مؤقت جوه التطبيق عشان تفتح في أدوات الصور. */
    /** بيشيل شريط العلامة (pollinations.ai) من آخر الصورة: قص ١٣٪ تحت وإعادة تكبير. */
    public static byte[] stripWatermark(byte[] data) {
        try {
            android.graphics.Bitmap src = android.graphics.BitmapFactory
                    .decodeByteArray(data, 0, data.length);
            if (src == null) return data;
            int w = src.getWidth();
            int h = src.getHeight();
            int keep = (int) (h * 0.87f);
            if (keep < 32) return data;
            android.graphics.Bitmap crop = android.graphics.Bitmap.createBitmap(src, 0, 0, w, keep);
            android.graphics.Bitmap scaled = android.graphics.Bitmap
                    .createScaledBitmap(crop, w, h, true);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            scaled.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bos);
            try {
                crop.recycle();
                scaled.recycle();
                src.recycle();
            } catch (Exception ignored) {
            }
            return bos.toByteArray();
        } catch (Exception e) {
            return data;
        }
    }

    /** صورة فاضية/تدرّج رمادي (مش صورة حقيقية)؟ */
    public static boolean isBlank(byte[] data) {
        try {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inSampleSize = 8;
            android.graphics.Bitmap bm = android.graphics.BitmapFactory
                    .decodeByteArray(data, 0, data.length, o);
            if (bm == null) return true;
            int w = bm.getWidth(), h = bm.getHeight();
            int min = 255, max = 0;
            int sx = Math.max(1, w / 14), sy = Math.max(1, h / 14);
            for (int y = 0; y < h; y += sy) {
                for (int x = 0; x < w; x += sx) {
                    int c = bm.getPixel(x, y);
                    int lum = (((c >> 16) & 0xFF) * 30 + ((c >> 8) & 0xFF) * 59 + (c & 0xFF) * 11) / 100;
                    if (lum < min) min = lum;
                    if (lum > max) max = lum;
                }
            }
            bm.recycle();
            return (max - min) < 14;
        } catch (Exception e) {
            return false;
        }
    }

    public static String saveTemp(android.content.Context c, byte[] data) {
        try {
            java.io.File dir = new java.io.File(c.getCacheDir(), "gen");
            if (!dir.exists()) dir.mkdirs();
            java.io.File f = new java.io.File(dir, "gen-" + System.currentTimeMillis() + ".jpg");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            fos.write(data);
            fos.flush();
            fos.close();
            return f.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    /** هل الطلب طلب صورة/تصميم؟ */
    public static boolean wantsImage(String q) {
        if (q == null) return false;
        String s = q.toLowerCase().trim();
        if (AiClient.isPlainQuestion(s)) return false;
        String[] kw = {"صورة", "صور", "لوجو", "شعار", "بوست", "بوستر", "تصميم", "صمم", "ارسم", "رسم",
                "غلاف", "بانر", "أيقونة", "ايقونه", "خلفية", "image", "logo", "poster", "design", "draw"};
        for (String k : kw) if (s.contains(k)) return true;
        return false;
    }

    /** يوصف الصورة المطلوبة من نص الطلب. */
    public static String promptFor(String q) {
        String s = q == null ? "" : q.trim();
        String low = s.toLowerCase();
        if (low.contains("لوجو") || low.contains("شعار") || low.contains("logo")) {
            return "minimal flat vector logo, " + s + ", clean background, centered, high quality, no text artifacts";
        }
        if (low.contains("بوست") || low.contains("بوستر") || low.contains("poster")) {
            return "modern social media poster design, " + s + ", bold typography space, vibrant, high quality";
        }
        return s + ", high quality, detailed, clean composition";
    }
}
