package com.mr.musaed;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * مكتبة أشكال المجالات، مرسومة بالكود بنسب محسوبة على مربع واحد u حوالين (cx, cy).
 * كل شكل بيخص مجاله، ومفيش حروف ولا أشكال من موديل.
 */
public final class LogoMarks {

    public static final String[] FIELDS = {
            "medical", "food", "coffee", "retail", "education", "auto", "realestate",
            "pharmacy", "barber", "gym", "fuel", "tech", "finance", "logistics"
    };

    public static String fieldArabic(String f) {
        if ("medical".equals(f)) return "طبي";
        if ("food".equals(f)) return "أكل ومطاعم";
        if ("coffee".equals(f)) return "مقاهي";
        if ("retail".equals(f)) return "تجزئة ومتاجر";
        if ("education".equals(f)) return "تعليم";
        if ("auto".equals(f)) return "سيارات وورش";
        if ("realestate".equals(f)) return "عقارات";
        if ("pharmacy".equals(f)) return "صيدلية";
        if ("barber".equals(f)) return "حلاقة";
        if ("gym".equals(f)) return "جيم ورياضة";
        if ("fuel".equals(f)) return "محطة بنزين";
        if ("tech".equals(f)) return "تقنية";
        if ("finance".equals(f)) return "مالي ومحاسبة";
        if ("logistics".equals(f)) return "شحن ولوجستيات";
        return "مش محدد";
    }


    /** وصف قصير للمجال بيتحط تحت الاسم في المستويات الأعلى. */
    public static String fieldDescriptor(String f) {
        if ("medical".equals(f)) return "رعاية طبية";
        if ("food".equals(f)) return "مطعم";
        if ("coffee".equals(f)) return "قهوة مختصة";
        if ("retail".equals(f)) return "متجر";
        if ("education".equals(f)) return "تعليم";
        if ("auto".equals(f)) return "صيانة سيارات";
        if ("realestate".equals(f)) return "عقارات";
        if ("pharmacy".equals(f)) return "صيدلية";
        if ("barber".equals(f)) return "حلاقة";
        if ("gym".equals(f)) return "لياقة ورياضة";
        if ("fuel".equals(f)) return "محطة وقود";
        if ("tech".equals(f)) return "تقنية";
        if ("finance".equals(f)) return "محاسبة وتمويل";
        if ("logistics".equals(f)) return "شحن وتوصيل";
        return "";
    }

    /** المجال من نص الطلب. بيرجع null لو مش معروف — ساعتها بنسأل المستخدم. */
    public static String fieldFor(String task) {
        String t = task == null ? "" : task.toLowerCase(java.util.Locale.ROOT);
        if (has(t, "صيدلية", "صيدليه", "دواء", "أدوية", "ادوية", "pharmacy", "drugstore")) return "pharmacy";
        if (has(t, "عيادة", "عياده", "طبيب", "دكتور", "أسنان", "اسنان", "مستشفى", "معمل", "تحاليل",
                "clinic", "medical", "dental", "hospital", "doctor")) return "medical";
        if (has(t, "مطعم", "مطاعم", "أكل", "اكل", "طعام", "مأكولات", "مشويات", "restaurant", "food", "kitchen")) return "food";
        if (has(t, "مقهى", "قهوة", "قهوه", "كافيه", "كافي", "بن", "coffee", "cafe", "espresso")) return "coffee";
        if (has(t, "متجر", "محل", "بقالة", "بقاله", "تسوق", "shop", "store", "retail", "market")) return "retail";
        if (has(t, "مدرسة", "مدرسه", "تعليم", "كورس", "أكاديمية", "اكاديمية", "معلم", "school", "academy", "course", "edu")) return "education";
        if (has(t, "ورشة", "ورشه", "سيارات", "ميكانيكا", "إطارات", "اطارات", "auto", "garage", "car", "tire")) return "auto";
        if (has(t, "عقار", "عقاري", "شقة", "شقه", "أملاك", "املاك", "إيجار", "ايجار", "real", "estate", "property")) return "realestate";
        if (has(t, "حلاق", "حلاقة", "حلاقه", "باربر", "barber", "salon")) return "barber";
        if (has(t, "جيم", "نادي", "رياضة", "رياضه", "fitness", "gym", "club")) return "gym";
        if (has(t, "بنزين", "محطة", "محطه", "وقود", "fuel", "gas", "petrol")) return "fuel";
        if (has(t, "تقنية", "تقنيه", "برمجة", "برمجه", "تطبيق", "تطبيقات", "شركة برمجيات", "tech", "software", "app")) return "tech";
        if (has(t, "محاسبة", "محاسبه", "مالي", "مالية", "بنك", "تمويل", "استثمار", "finance", "bank", "accounting")) return "finance";
        if (has(t, "شحن", "لوجستيات", "نقل", "توصيل", "لوجيستيك", "logistics", "shipping", "delivery", "cargo")) return "logistics";
        return null;
    }

    private static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }

    /** الشكل الأساسي للمجال (وأشكال بديلة عند الطلب). */
    public static String markFor(String field) {
        if ("medical".equals(field)) return "cross";
        if ("food".equals(field)) return "fork";
        if ("coffee".equals(field)) return "cup";
        if ("retail".equals(field)) return "bag";
        if ("education".equals(field)) return "book";
        if ("auto".equals(field)) return "car";
        if ("realestate".equals(field)) return "house";
        if ("pharmacy".equals(field)) return "pill";
        if ("barber".equals(field)) return "scissors";
        if ("gym".equals(field)) return "dumbbell";
        if ("fuel".equals(field)) return "pump";
        if ("tech".equals(field)) return "chip";
        if ("finance".equals(field)) return "chart";
        if ("logistics".equals(field)) return "truck";
        return "cross";
    }

    public static String arabicName(String kind) {
        if ("cross".equals(kind)) return "صليب طبي";
        if ("pulse".equals(kind)) return "نبض";
        if ("fork".equals(kind)) return "شوكة وسكينة";
        if ("plate".equals(kind)) return "طبق";
        if ("cup".equals(kind)) return "فنجان";
        if ("bean".equals(kind)) return "حبة بن";
        if ("bag".equals(kind)) return "كيس تسوق";
        if ("cart".equals(kind)) return "عربة";
        if ("book".equals(kind)) return "كتاب";
        if ("cap".equals(kind)) return "قلنسوة تخرج";
        if ("wrench".equals(kind) || "car".equals(kind)) return "عربية";
        if ("wheel".equals(kind)) return "عجلة";
        if ("house".equals(kind)) return "بيت";
        if ("key".equals(kind)) return "مفتاح";
        if ("pill".equals(kind)) return "كبسولة";
        if ("scissors".equals(kind)) return "مقص";
        if ("dumbbell".equals(kind)) return "دامبل";
        if ("pump".equals(kind)) return "مضخة بنزين";
        if ("chip".equals(kind)) return "شريحة";
        if ("chart".equals(kind)) return "أعمدة بيانية";
        if ("truck".equals(kind)) return "شاحنة";
        return "علامة";
    }

    // ---------- أدوات الرسم ----------

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    private static Paint stroke(int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    private static void rect(Canvas cv, float cx, float cy, float u, float x, float y, float w, float h, Paint p) {
        RectF r = new RectF(cx + x * u, cy + y * u, cx + (x + w) * u, cy + (y + h) * u);
        float rad = Math.min(w, h) * u * 0.5f;
        cv.drawRoundRect(r, rad, rad, p);
    }

    private static void line(Canvas cv, float cx, float cy, float u, float x1, float y1, float x2, float y2, Paint p) {
        cv.drawLine(cx + x1 * u, cy + y1 * u, cx + x2 * u, cy + y2 * u, p);
    }

    private static void circle(Canvas cv, float cx, float cy, float u, float x, float y, float r, Paint p) {
        cv.drawCircle(cx + x * u, cy + y * u, r * u, p);
    }

    // ---------- الرسم ----------

    public static void draw(Canvas cv, String kind, float cx, float cy, float u, int color) {
        String k = kind == null ? "cross" : kind;
        float w = u * 0.115f;
        Paint f = fill(color);
        Paint s = stroke(color, w);
        if ("pulse".equals(k)) {
            Path p = new Path();
            p.moveTo(cx - u * 0.42f, cy);
            p.lineTo(cx - u * 0.20f, cy);
            p.lineTo(cx - u * 0.08f, cy - u * 0.30f);
            p.lineTo(cx + u * 0.05f, cy + u * 0.30f);
            p.lineTo(cx + u * 0.16f, cy);
            p.lineTo(cx + u * 0.42f, cy);
            cv.drawPath(p, s);
        } else if ("fork".equals(k)) {
            for (int i = 0; i < 3; i++) {
                float x = -0.30f + i * 0.13f;
                line(cv, cx, cy, u, x, -0.44f, x, -0.04f, stroke(color, w * 0.85f));
            }
            line(cv, cx, cy, u, -0.30f, -0.04f, -0.04f, -0.04f, stroke(color, w * 0.85f));
            line(cv, cx, cy, u, -0.17f, -0.04f, -0.17f, 0.44f, stroke(color, w * 0.85f));
            // سكينة
            Path blade = new Path();
            blade.moveTo(cx + u * 0.24f, cy - u * 0.44f);
            blade.quadTo(cx + u * 0.40f, cy - u * 0.20f, cx + u * 0.30f, cy + u * 0.06f);
            blade.lineTo(cx + u * 0.24f, cy + u * 0.06f);
            blade.close();
            cv.drawPath(blade, fill(color));
            line(cv, cx, cy, u, 0.27f, 0.02f, 0.27f, 0.44f, stroke(color, w * 0.85f));
        } else if ("plate".equals(k)) {
            circle(cv, cx, cy, u, 0, 0, 0.44f, stroke(color, w * 0.9f));
            circle(cv, cx, cy, u, 0, 0, 0.26f, stroke(color, w * 0.9f));
        } else if ("cup".equals(k)) {
            Path body = new Path();
            body.moveTo(cx - u * 0.235f, cy - u * 0.20f);
            body.lineTo(cx - u * 0.185f, cy + u * 0.155f);
            body.quadTo(cx - u * 0.155f, cy + u * 0.255f, cx - u * 0.02f, cy + u * 0.255f);
            body.lineTo(cx + u * 0.115f, cy + u * 0.255f);
            body.quadTo(cx + u * 0.245f, cy + u * 0.245f, cx + u * 0.265f, cy + u * 0.115f);
            body.lineTo(cx + u * 0.30f, cy - u * 0.20f);
            cv.drawPath(body, stroke(color, u * 0.082f));
            line(cv, cx, cy, u, -0.285f, -0.20f, 0.345f, -0.20f, stroke(color, u * 0.095f));
            RectF hb = new RectF(cx + u * 0.24f, cy - u * 0.075f, cx + u * 0.46f, cy + u * 0.135f);
            cv.drawArc(hb, -84f, 168f, false, stroke(color, u * 0.068f));
        } else if ("bean".equals(k)) {
            Path p = new Path();
            p.addOval(new RectF(cx - u * 0.30f, cy - u * 0.42f, cx + u * 0.30f, cy + u * 0.42f), Path.Direction.CW);
            cv.save();
            cv.rotate(-24f, cx, cy);
            cv.drawPath(p, stroke(color, w));
            Path seam = new Path();
            seam.moveTo(cx - u * 0.02f, cy - u * 0.40f);
            seam.quadTo(cx + u * 0.16f, cy, cx - u * 0.02f, cy + u * 0.40f);
            cv.drawPath(seam, stroke(color, w * 0.85f));
            cv.restore();
        } else if ("bag".equals(k)) {
            Path p = new Path();
            p.moveTo(cx - u * 0.34f, cy - u * 0.16f);
            p.lineTo(cx + u * 0.34f, cy - u * 0.16f);
            p.lineTo(cx + u * 0.28f, cy + u * 0.42f);
            p.lineTo(cx - u * 0.28f, cy + u * 0.42f);
            p.close();
            cv.drawPath(p, s);
            RectF hd = new RectF(cx - u * 0.16f, cy - u * 0.44f, cx + u * 0.16f, cy - u * 0.02f);
            cv.drawArc(hd, 180f, 180f, false, s);
        } else if ("cart".equals(k)) {
            Path p = new Path();
            p.moveTo(cx - u * 0.46f, cy - u * 0.40f);
            p.lineTo(cx - u * 0.30f, cy - u * 0.40f);
            p.lineTo(cx - u * 0.14f, cy + u * 0.12f);
            p.lineTo(cx + u * 0.34f, cy + u * 0.12f);
            p.lineTo(cx + u * 0.45f, cy - u * 0.24f);
            p.lineTo(cx - u * 0.21f, cy - u * 0.24f);
            cv.drawPath(p, s);
            circle(cv, cx, cy, u, -0.08f, 0.30f, 0.10f, f);
            circle(cv, cx, cy, u, 0.28f, 0.30f, 0.10f, f);
        } else if ("book".equals(k)) {
            Path p = new Path();
            p.moveTo(cx - u * 0.42f, cy - u * 0.32f);
            p.quadTo(cx - u * 0.20f, cy - u * 0.42f, cx, cy - u * 0.26f);
            p.quadTo(cx + u * 0.20f, cy - u * 0.42f, cx + u * 0.42f, cy - u * 0.32f);
            p.lineTo(cx + u * 0.42f, cy + u * 0.30f);
            p.quadTo(cx + u * 0.20f, cy + u * 0.20f, cx, cy + u * 0.36f);
            p.quadTo(cx - u * 0.20f, cy + u * 0.20f, cx - u * 0.42f, cy + u * 0.30f);
            p.close();
            cv.drawPath(p, s);
            line(cv, cx, cy, u, 0f, -0.26f, 0f, 0.36f, s);
        } else if ("cap".equals(k)) {
            Path p = new Path();
            p.moveTo(cx, cy - u * 0.36f);
            p.lineTo(cx + u * 0.44f, cy - u * 0.10f);
            p.lineTo(cx, cy + u * 0.16f);
            p.lineTo(cx - u * 0.44f, cy - u * 0.10f);
            p.close();
            cv.drawPath(p, f);
            Path band = new Path();
            band.moveTo(cx - u * 0.22f, cy + u * 0.02f);
            band.lineTo(cx - u * 0.22f, cy + u * 0.28f);
            band.quadTo(cx, cy + u * 0.44f, cx + u * 0.22f, cy + u * 0.28f);
            band.lineTo(cx + u * 0.22f, cy + u * 0.02f);
            cv.drawPath(band, s);
            line(cv, cx, cy, u, 0.34f, -0.02f, 0.36f, 0.30f, s);
        } else if ("wrench".equals(k) || "car".equals(k)) {
            // عربية من الجنب: جسم مليان + قمرة + عجلتين كبيرتين (بتتقري على ٢٤ بكسل)
            Path body = new Path();
            body.moveTo(cx - u * 0.46f, cy + u * 0.04f);
            body.lineTo(cx - u * 0.46f, cy - u * 0.04f);
            body.lineTo(cx - u * 0.20f, cy - u * 0.10f);
            body.lineTo(cx - u * 0.12f, cy - u * 0.24f);
            body.lineTo(cx + u * 0.14f, cy - u * 0.24f);
            body.lineTo(cx + u * 0.26f, cy - u * 0.10f);
            body.lineTo(cx + u * 0.46f, cy - u * 0.04f);
            body.lineTo(cx + u * 0.46f, cy + u * 0.04f);
            body.close();
            cv.drawPath(body, fill(color));
            circle(cv, cx, cy, u, -0.25f, 0.20f, 0.17f, fill(color));
            circle(cv, cx, cy, u, 0.25f, 0.20f, 0.17f, fill(color));
        } else if ("wheel".equals(k)) {
            circle(cv, cx, cy, u, 0, 0, 0.42f, stroke(color, w));
            circle(cv, cx, cy, u, 0, 0, 0.13f, f);
            for (int i = 0; i < 3; i++) {
                double a = Math.toRadians(90 + i * 60);
                line(cv, cx, cy, u, (float) (Math.cos(a) * 0.13f), (float) (Math.sin(a) * 0.13f),
                        (float) (Math.cos(a) * 0.40f), (float) (Math.sin(a) * 0.40f), stroke(color, w * 0.8f));
                double b = a + Math.PI;
                line(cv, cx, cy, u, (float) (Math.cos(b) * 0.13f), (float) (Math.sin(b) * 0.13f),
                        (float) (Math.cos(b) * 0.40f), (float) (Math.sin(b) * 0.40f), stroke(color, w * 0.8f));
            }
        } else if ("house".equals(k)) {
            Path roof = new Path();
            roof.moveTo(cx, cy - u * 0.44f);
            roof.lineTo(cx + u * 0.44f, cy - u * 0.02f);
            roof.lineTo(cx - u * 0.44f, cy - u * 0.02f);
            roof.close();
            cv.drawPath(roof, f);
            rect(cv, cx, cy, u, -0.32f, -0.04f, 0.64f, 0.46f, f);
            Path door = new Path();
            door.addRect(cx - u * 0.075f, cy + u * 0.12f, cx + u * 0.075f, cy + u * 0.42f, Path.Direction.CW);
            cv.drawPath(door, fill(0xFFFFFFFF));
        } else if ("key".equals(k)) {
            circle(cv, cx, cy, u, -0.24f, -0.20f, 0.18f, stroke(color, w * 1.1f));
            line(cv, cx, cy, u, -0.10f, -0.06f, 0.34f, 0.38f, stroke(color, w * 1.1f));
            line(cv, cx, cy, u, 0.20f, 0.24f, 0.06f, 0.38f, stroke(color, w * 1.1f));
            line(cv, cx, cy, u, 0.32f, 0.36f, 0.18f, 0.50f, stroke(color, w * 1.1f));
        } else if ("pill".equals(k)) {
            cv.save();
            cv.rotate(-40f, cx, cy);
            rect(cv, cx, cy, u, -0.40f, -0.18f, 0.80f, 0.36f, stroke(color, w));
            line(cv, cx, cy, u, 0f, -0.18f, 0f, 0.18f, stroke(color, w));
            cv.restore();
        } else if ("scissors".equals(k)) {
            line(cv, cx, cy, u, -0.34f, -0.34f, 0.20f, 0.20f, stroke(color, w));
            line(cv, cx, cy, u, 0.34f, -0.34f, -0.20f, 0.20f, stroke(color, w));
            circle(cv, cx, cy, u, -0.30f, 0.30f, 0.13f, stroke(color, w * 0.9f));
            circle(cv, cx, cy, u, 0.30f, 0.30f, 0.13f, stroke(color, w * 0.9f));
        } else if ("dumbbell".equals(k)) {
            rect(cv, cx, cy, u, -0.42f, -0.10f, 0.14f, 0.20f, f);
            rect(cv, cx, cy, u, 0.28f, -0.10f, 0.14f, 0.20f, f);
            rect(cv, cx, cy, u, -0.30f, -0.22f, 0.10f, 0.44f, f);
            rect(cv, cx, cy, u, 0.20f, -0.22f, 0.10f, 0.44f, f);
            rect(cv, cx, cy, u, -0.20f, -0.05f, 0.40f, 0.10f, f);
        } else if ("pump".equals(k)) {
            rect(cv, cx, cy, u, -0.30f, -0.30f, 0.44f, 0.74f, stroke(color, w));
            rect(cv, cx, cy, u, -0.22f, -0.18f, 0.28f, 0.20f, fill(color));
            Path hose = new Path();
            hose.moveTo(cx + u * 0.14f, cy - u * 0.10f);
            hose.quadTo(cx + u * 0.46f, cy - u * 0.10f, cx + u * 0.40f, cy + u * 0.26f);
            cv.drawPath(hose, stroke(color, w * 0.8f));
            line(cv, cx, cy, u, -0.08f, -0.30f, -0.08f, -0.44f, stroke(color, w * 0.8f));
        } else if ("chip".equals(k)) {
            rect(cv, cx, cy, u, -0.26f, -0.26f, 0.52f, 0.52f, stroke(color, w));
            rect(cv, cx, cy, u, -0.10f, -0.10f, 0.20f, 0.20f, fill(color));
            for (int i = -1; i <= 1; i++) {
                line(cv, cx, cy, u, i * 0.16f, -0.26f, i * 0.16f, -0.42f, stroke(color, w * 0.8f));
                line(cv, cx, cy, u, i * 0.16f, 0.26f, i * 0.16f, 0.42f, stroke(color, w * 0.8f));
                line(cv, cx, cy, u, -0.26f, i * 0.16f, -0.42f, i * 0.16f, stroke(color, w * 0.8f));
                line(cv, cx, cy, u, 0.26f, i * 0.16f, 0.42f, i * 0.16f, stroke(color, w * 0.8f));
            }
        } else if ("chart".equals(k)) {
            float[] hs = {0.26f, 0.44f, 0.62f};
            for (int i = 0; i < 3; i++) {
                float x = -0.30f + i * 0.22f;
                rect(cv, cx, cy, u, x, 0.34f - hs[i], 0.14f, hs[i], f);
            }
            line(cv, cx, cy, u, -0.40f, 0.40f, 0.40f, 0.40f, stroke(color, w * 0.8f));
        } else if ("truck".equals(k)) {
            // صندوق
            Path box = new Path();
            box.addRect(cx - u * 0.44f, cy - u * 0.26f, cx - u * 0.02f, cy + u * 0.16f, Path.Direction.CW);
            cv.drawPath(box, stroke(color, w));
            // كابينة
            Path cab = new Path();
            cab.moveTo(cx + u * 0.02f, cy + u * 0.16f);
            cab.lineTo(cx + u * 0.02f, cy - u * 0.08f);
            cab.lineTo(cx + u * 0.20f, cy - u * 0.26f);
            cab.lineTo(cx + u * 0.44f, cy - u * 0.26f);
            cab.lineTo(cx + u * 0.44f, cy + u * 0.16f);
            cv.drawPath(cab, stroke(color, w));
            circle(cv, cx, cy, u, -0.26f, 0.28f, 0.115f, f);
            circle(cv, cx, cy, u, 0.28f, 0.28f, 0.115f, f);
        } else {
            // صليب طبي
            rect(cv, cx, cy, u, -0.13f, -0.40f, 0.26f, 0.80f, f);
            rect(cv, cx, cy, u, -0.40f, -0.13f, 0.80f, 0.26f, f);
        }
    }
}
