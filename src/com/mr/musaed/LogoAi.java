package com.mr.musaed;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * المسار الأساسي للوجو: موديل صور من Gemini بيرسم الشكل والاسم العربي في صورة واحدة،
 * وبعد كده الكود بينضّف الصورة (يشيل الخلفية، لون واحد، قص، توسيط) — مش بيرسم.
 * لو مفيش مفتاح أو الموديل رجّع حاجة مرفوضة، اللي بينادي بيرجع لمكتبة الأشكال المرسومة.
 */
public final class LogoAi {

    /** لستة احتياطية لو ListModels فشل — مش الخيار الوحيد، القائمة الحقيقية هي الأصل. */
    public static final String[] FALLBACK_MODELS = {"gemini-3-pro-image", "gemini-2.5-flash-image"};

    public static class Out {
        public boolean ok;
        public Bitmap bmp;
        public String model = "";
        public String error = "";
        public String reason = "";
        public int code;
        public boolean listFailed;
    }

    private LogoAi() {}

    /** وصف المجال بالإنجليزي — الموديل بيفهمه أحسن. */
    public static String fieldEnglish(String field) {
        if ("medical".equals(field)) return "medical clinic (dental / doctors)";
        if ("food".equals(field)) return "restaurant and food";
        if ("coffee".equals(field)) return "coffee shop / cafe";
        if ("retail".equals(field)) return "retail shop / store";
        if ("education".equals(field)) return "education / school / academy";
        if ("auto".equals(field)) return "car repair garage / automotive";
        if ("realestate".equals(field)) return "real estate agency";
        if ("pharmacy".equals(field)) return "pharmacy";
        if ("barber".equals(field)) return "barber shop";
        if ("gym".equals(field)) return "gym / fitness";
        if ("fuel".equals(field)) return "fuel station";
        if ("tech".equals(field)) return "technology / software company";
        if ("finance".equals(field)) return "finance / accounting";
        if ("logistics".equals(field)) return "shipping and logistics";
        return "general business";
    }

    /** هل الاسم عربي؟ عشان البرومبت يطلب النص بالخط الصحيح. */
    static boolean isArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0600' && c <= '\u06FF') return true;
            if (Character.isLetter(c)) return false;
        }
        return false;
    }

    /** وصف الأسلوب بس — الشكل بيجي من المجال. */
    static String styleWords(String dir) {
        if ("geometric".equals(dir)) return "geometric style built from circles and straight edges, bold solid shapes";
        if ("emblem".equals(dir)) return "emblem style, the mark inside one clean geometric frame, symmetrical";
        if ("line".equals(dir)) return "thin uniform line art, one stroke weight, outline only";
        return "minimal style, one simple solid shape, lots of white space";
    }

    /** البرومبت: الشكل والاسم العربي في نفس المخرج، فلات، خلفية بيضا، متوسّط. */
    public static String prompt(String name, String tagline, String fieldEn, String dir, int brand) {
        StringBuilder b = new StringBuilder();
        boolean ar = isArabic(name);
        b.append("Design one complete flat vector logo for a brand. Square canvas, pure white background.\n");
        b.append("Business field: ").append(fieldEn).append(".\n");
        if (ar) {
            b.append("Brand name in Arabic, spelled exactly: \"").append(name).append("\". ");
            b.append("Render the Arabic text right to left with correctly joined letterforms, no Latin letters, no misspellings, no extra words.\n");
        } else {
            b.append("Brand name in Latin letters, spelled exactly: \"").append(name).append("\". ");
            b.append("Keep the exact spelling and letter case, no translation, no extra words.\n");
        }
        if (tagline != null && !tagline.trim().isEmpty()) {
            b.append("Smaller line under the name, spelled exactly: \"").append(tagline.trim()).append("\".\n");
        }
        b.append("Layout: the logo mark above the brand name as one centered lockup with generous margins.\n");
        b.append("Mark: one simple symbol that says the business field, not a letter, not a person.\n");
        b.append("Style: ").append(styleWords(dir)).append(".\n");
        b.append("Flat vector only: solid shapes, one flat color ").append(Logo.hex(brand)).append(", ");
        b.append("no gradients, no 3D, no photo, no shadow, no glow, no texture, no mockup, ");
        b.append("no watermark, no frame, no background scene.\n");
        return b.toString();
    }

    /**
     * موديلات الصور المتاحة فعلًا على مفتاح المستخدم (ListModels).
     * بيرجع null لو النداء نفسه فشل، ولستة فاضية لو المفتاح مش مسموح له بالصور.
     */
    public static java.util.List<String> listImageModels(String key) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100&key=" + key;
        Http.Res r = Http.get(url, 15000, 20000, 40000);
        if (r.ioError != null || r.code != 200) return null;
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        try {
            JSONObject j = new JSONObject(r.body);
            JSONArray arr = j.optJSONArray("models");
            for (int i = 0; arr != null && i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null) continue;
                String name = m.optString("name", "").replaceFirst("^models/", "");
                if (name.isEmpty()) continue;
                String low = name.toLowerCase(java.util.Locale.ROOT);
                boolean img = low.contains("image") || low.contains("nano-banana");
                if (!img) continue;
                JSONArray methods = m.optJSONArray("supportedGenerationMethods");
                boolean gen = methods == null;
                for (int k = 0; methods != null && k < methods.length(); k++) {
                    if ("generateContent".equals(methods.optString(k))) gen = true;
                }
                if (!gen) continue;
                out.add(name);
            }
        } catch (Exception e) {
            return null;
        }
        final java.util.HashMap<String, Integer> rk = new java.util.HashMap<>();
        for (String n : out) rk.put(n, rank(n));
        java.util.Collections.sort(out, new java.util.Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                int c = Integer.compare(rk.get(a), rk.get(b));
                return c != 0 ? c : a.compareTo(b);
            }
        });
        return out;
    }

    /** ترتيب التفضيل: الأقوى في رسم النصوص الأول، والـlite آخر حاجة. */
    static int rank(String m) {
        String low = m.toLowerCase(java.util.Locale.ROOT);
        boolean lite = low.contains("lite");
        if (low.contains("pro-image") && !lite) return 0;
        if (low.contains("nano-banana") && !lite) return 1;
        if (low.contains("flash-image") && !lite) return 2;
        if (lite) return 5;
        return 3;
    }

    /**
     * بيجرّب موديلات الصور: المحفوظ من مرة قبل كده، وإلا القائمة الحقيقية من ListModels،
     * وإلا اللستة الاحتياطية. أول نتيجة مقبولة بعد التنضيف بتتحفظ عشان مش نعمل ListModels كل مرة.
     */
    public static Out make(Prefs p, String apiKey, String name, String tagline,
                           String fieldEn, String dir, int brand) {
        Out out = new Out();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            out.error = "مفيش مفتاح Gemini";
            out.reason = "no_key";
            return out;
        }
        java.util.LinkedHashSet<String> cands = new java.util.LinkedHashSet<>();
        String cached = p == null ? "" : p.logoImageModelRaw();
        if (!cached.isEmpty()) cands.add(cached);
        else {
            java.util.List<String> listed = listImageModels(apiKey.trim());
            if (listed == null) {
                out.listFailed = true;
            } else if (listed.isEmpty()) {
                out.reason = "no_image_permission";
                out.error = "المفتاح ده مش مسموح له بتوليد الصور";
                return out;
            } else {
                cands.addAll(listed);
            }
        }
        for (String f : FALLBACK_MODELS) cands.add(f);
        String pr = prompt(name, tagline, fieldEn, dir, brand);
        for (String m : cands) {
            for (int mode = 0; mode < 2; mode++) {
                byte[] img = request(apiKey.trim(), m, pr, mode == 0, out);
                if (img == null) {
                    if (out.code == 400 && mode == 0) continue;   // جرّب TEXT+IMAGE
                    if (out.code == 404 && m.equals(cached) && p != null) p.setLogoImageModel("");
                    break;                                        // جرّب موديل تاني
                }
                Bitmap src = null;
                try {
                    src = android.graphics.BitmapFactory.decodeByteArray(img, 0, img.length);
                } catch (Exception ignored) {
                }
                if (src == null) {
                    out.error = "الصورة رجعت مش مقروءة";
                    break;
                }
                Bitmap clean = clean(src, brand);
                if (clean == null) {
                    out.error = "الشكل اللي طلع مش صالح كلوجو";
                    break;
                }
                out.ok = true;
                out.bmp = clean;
                out.model = m;
                out.error = "";
                out.reason = "";
                if (p != null) p.setLogoImageModel(m);
                return out;
            }
        }
        if (out.error.isEmpty()) out.error = "الموديل مارجّعش صورة";
        if (out.reason.isEmpty()) out.reason = "failed";
        return out;
    }

    /** نداء واحد للموديل، بيرجّع بايتات الصورة أو null. */
    static byte[] request(String key, String model, String prompt, boolean imageOnly, Out out) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model
                + ":generateContent?key=" + key;
        try {
            JSONObject gen = new JSONObject();
            JSONArray mods = new JSONArray();
            mods.put("IMAGE");
            if (!imageOnly) mods.put(0, "TEXT");
            gen.put("responseModalities", mods);
            JSONObject imgCfg = new JSONObject();
            imgCfg.put("aspectRatio", "1:1");
            gen.put("imageConfig", imgCfg);

            JSONObject part = new JSONObject();
            part.put("text", prompt);
            JSONArray parts = new JSONArray();
            parts.put(part);
            JSONObject content = new JSONObject();
            content.put("role", "user");
            content.put("parts", parts);
            JSONArray contents = new JSONArray();
            contents.put(content);
            JSONObject body = new JSONObject();
            body.put("contents", contents);
            body.put("generationConfig", gen);

            Map<String, String> h = new HashMap<>();
            h.put("Content-Type", "application/json");
            Http.Res r = Http.post(url, body.toString(), h, 20000, 90000, 120000);
            out.code = r.code;
            if (r.ioError != null) {
                out.error = r.ioError;
                return null;
            }
            if (r.code != 200) {
                out.error = "HTTP " + r.code + " " + shortErr(r.body);
                return null;
            }
            JSONObject root = new JSONObject(r.body);
            JSONArray cands = root.optJSONArray("candidates");
            if (cands == null || cands.length() == 0) {
                out.error = "مفيش نتيجة من الموديل";
                return null;
            }
            for (int i = 0; i < cands.length(); i++) {
                JSONObject c = cands.optJSONObject(i);
                if (c == null) continue;
                JSONObject ct = c.optJSONObject("content");
                if (ct == null) continue;
                JSONArray ps = ct.optJSONArray("parts");
                if (ps == null) continue;
                for (int j = 0; j < ps.length(); j++) {
                    JSONObject pp = ps.optJSONObject(j);
                    if (pp == null) continue;
                    JSONObject in = pp.optJSONObject("inlineData");
                    if (in == null) in = pp.optJSONObject("inline_data");
                    if (in == null) continue;
                    String data = in.optString("data", "");
                    if (data.isEmpty()) continue;
                    try {
                        return android.util.Base64.decode(data, android.util.Base64.DEFAULT);
                    } catch (Exception ignored) {
                    }
                }
            }
            out.error = "الرد مفيهوش صورة";
            return null;
        } catch (Exception e) {
            out.error = e.getClass().getSimpleName();
            return null;
        }
    }

    private static String shortErr(String body) {
        if (body == null) return "";
        int i = body.indexOf("\"message\"");
        if (i < 0) return body.length() > 120 ? body.substring(0, 120) : body;
        String s = body.substring(i);
        return s.length() > 140 ? s.substring(0, 140) : s;
    }

    /**
     * تنضيف اللوجو الكامل: لون الخلفية من الكورنرات، شيل القريب منه، الباقي لون واحد،
     * شيل النقط الصغيرة جدًا، قص على الحبر، ومربّع. بيرجع null لو التغطية مش منطقية.
     */
    public static Bitmap clean(Bitmap src, int inkColor) {
        int w = src.getWidth(), h = src.getHeight();
        if (w < 64 || h < 64) return null;
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        int[] corners = {px[0], px[w - 1], px[(h - 1) * w], px[h * w - 1]};
        int br = 0, bg = 0, bb = 0;
        for (int c : corners) {
            br += (c >> 16) & 0xFF;
            bg += (c >> 8) & 0xFF;
            bb += c & 0xFF;
        }
        br /= 4; bg /= 4; bb /= 4;
        int inkR = Color.red(inkColor), inkG = Color.green(inkColor), inkB = Color.blue(inkColor);
        // بوّابة الفلات: اللوجو الحقيقي ألوانه قليلة ومن غير تدرّجات. صورة فوتوغرافية أو بورتريه
        // بتطلع ألوانها كتير ووسطيات كتير — بنرفضها ونرجع للمكتبة بدل ما نسلّم شكل غلط.
        java.util.HashSet<Integer> quant = new java.util.HashSet<>();
        long mid = 0;
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                int dist = Math.max(Math.abs(r - br), Math.max(Math.abs(g - bg), Math.abs(b - bb)));
                int lum = (r * 30 + g * 59 + b * 11) / 100;
                quant.add(((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4));
                if (dist > 48 && lum >= 120 && lum <= 215) mid++;
                if (dist > 48 && lum < 225) {
                    out[y * w + x] = (0xFF000000 | (inkR << 16) | (inkG << 8) | inkB);
                } else {
                    out[y * w + x] = 0;
                }
            }
        }
        double midShare = mid / (double) (w * h);
        if (midShare > 0.06 || quant.size() > 150) return null;
        dropSpecks(out, w, h);
        int minX = w, minY = h, maxX = -1, maxY = -1;
        long ink = 0;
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
        if (ratio < 0.02 || ratio > 0.70 || maxX < minX || maxY < minY) return null;
        int cw = maxX - minX + 1, ch = maxY - minY + 1;
        double ar = cw / (double) ch;
        if (ar < 0.45 || ar > 2.2) return null;
        int pad = Math.max(3, (int) (Math.max(cw, ch) * 0.04f));
        minX = Math.max(0, minX - pad);
        minY = Math.max(0, minY - pad);
        maxX = Math.min(w - 1, maxX + pad);
        maxY = Math.min(h - 1, maxY + pad);
        cw = maxX - minX + 1;
        ch = maxY - minY + 1;
        Bitmap full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        full.setPixels(out, 0, w, 0, 0, w, h);
        Bitmap crop = Bitmap.createBitmap(full, minX, minY, cw, ch);
        int side = Math.max(cw, ch);
        Bitmap square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(square);
        cv.drawBitmap(crop, (side - cw) / 2f, (side - ch) / 2f, null);
        return square;
    }

    /** بيشيل النقط الصغيرة جدًا بس (أثر نويز) — بيسيب نقاط الحروف العربية. */
    static void dropSpecks(int[] px, int w, int h) {
        int n = w * h;
        int[] label = new int[n];
        int[] stack = new int[n];
        java.util.ArrayList<Integer> sizes = new java.util.ArrayList<>();
        java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
        long total = 0;
        int cur = 0;
        for (int i = 0; i < n; i++) {
            if (px[i] == 0 || label[i] != 0) continue;
            cur++;
            int sp = 0, size = 0;
            stack[sp++] = i;
            label[i] = cur;
            while (sp > 0) {
                int q = stack[--sp];
                size++;
                int x = q % w, y = q / w;
                if (x > 0 && px[q - 1] != 0 && label[q - 1] == 0) { label[q - 1] = cur; stack[sp++] = q - 1; }
                if (x < w - 1 && px[q + 1] != 0 && label[q + 1] == 0) { label[q + 1] = cur; stack[sp++] = q + 1; }
                if (y > 0 && px[q - w] != 0 && label[q - w] == 0) { label[q - w] = cur; stack[sp++] = q - w; }
                if (y < h - 1 && px[q + w] != 0 && label[q + w] == 0) { label[q + w] = cur; stack[sp++] = q + w; }
            }
            ids.add(cur);
            sizes.add(size);
            total += size;
        }
        if (total <= 0) return;
        long floor = Math.max(24, (long) (total * 0.0008));
        java.util.HashSet<Integer> keep = new java.util.HashSet<>();
        for (int k = 0; k < ids.size(); k++) if (sizes.get(k) >= floor) keep.add(ids.get(k));
        for (int i = 0; i < n; i++) if (px[i] != 0 && !keep.contains(label[i])) px[i] = 0;
    }

    /** يحط اللوجو المنضّف على كانفس أبيض مربّع بهامش — الناتج النهائي للمكتبة. */
    public static Bitmap finish(Bitmap mark, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        cv.drawColor(0xFFFFFFFF);
        if (mark == null) return out;
        float margin = size * 0.12f;
        float inner = size - margin * 2f;
        float scale = Math.min(inner / mark.getWidth(), inner / mark.getHeight());
        float dw = mark.getWidth() * scale, dh = mark.getHeight() * scale;
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        cv.drawBitmap(mark, null, new android.graphics.RectF((size - dw) / 2f, (size - dh) / 2f,
                (size + dw) / 2f, (size + dh) / 2f), p);
        return out;
    }
}
