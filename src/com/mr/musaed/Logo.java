package com.mr.musaed;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/** لوجو مرسوم بالكود: بادج هندسي + أيقونة + اسم عربي حقيقي. مفيش موديل صور ولا حروف مخترعة. */
public final class Logo {

    public static final String[] ICONS = {"coffee", "leaf", "pen", "camera", "fork", "star", "spark", "heart", "cart", "home"};

    private Logo() {}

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

    /** بيرسم اللوجو كامل: ١٠٨٠×١٠٨٠. */
    public static Bitmap render(int size, String name, String tagline, String iconKey,
                                int brand, boolean circle) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        cv.drawColor(0xFFF7F8FB);

        float badge = size * 0.42f;
        float bx = (size - badge) / 2f;
        float by = size * 0.13f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(brand);
        if (circle) {
            cv.drawCircle(size / 2f, by + badge / 2f, badge / 2f, p);
        } else {
            cv.drawRoundRect(new RectF(bx, by, bx + badge, by + badge), badge * 0.24f, badge * 0.24f, p);
        }

        // أيقونة بيضاء جوه البادج
        Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
        icon.setColor(0xFFFFFFFF);
        icon.setStyle(Paint.Style.STROKE);
        icon.setStrokeWidth(badge * 0.055f);
        icon.setStrokeCap(Paint.Cap.ROUND);
        icon.setStrokeJoin(Paint.Join.ROUND);
        drawIcon(cv, iconKey, bx + badge / 2f, by + badge / 2f, badge * 0.52f, icon, p);

        // الاسم
        Paint np = new Paint(Paint.ANTI_ALIAS_FLAG);
        np.setColor(0xFF101828);
        np.setTextAlign(Paint.Align.CENTER);
        np.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        float nameSize = size * 0.088f;
        np.setTextSize(nameSize);
        String n = name == null ? "" : name.trim();
        if (n.length() > 22) {
            nameSize = size * 0.066f;
            np.setTextSize(nameSize);
        }
        float ny = by + badge + size * 0.13f;
        cv.drawText(n, size / 2f, ny, np);

        // سطر تحت
        if (tagline != null && !tagline.trim().isEmpty()) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setColor(0xFF667085);
            sp.setTextAlign(Paint.Align.CENTER);
            sp.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            sp.setTextSize(size * 0.034f);
            cv.drawText(tagline.trim(), size / 2f, ny + size * 0.072f, sp);
        }
        return bm;
    }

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
                // المقبض: بيبدأ وينتهي على حرف الجسم
                path.reset();
                path.moveTo(right, top + h * 0.14f);
                path.cubicTo(right + h * 0.46f, top + h * 0.16f,
                        right + h * 0.46f, bot - h * 0.30f,
                        right, bot - h * 0.26f);
                cv.drawPath(path, stroke);
                // حرف الكوباية أعرض من الجسم
                cv.drawLine(left - h * 0.10f, top, right + h * 0.10f, top, stroke);
                // بخار: موجتين فوق الحرف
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
                // ورقة لوزية مدببة + عرق + ساق متصلة
                path.moveTo(cx + h * 0.58f, cy - h * 0.58f);
                path.quadTo(cx - h * 0.86f, cy - h * 0.34f, cx - h * 0.06f, cy + h * 0.60f);
                path.quadTo(cx + h * 0.64f, cy + h * 0.06f, cx + h * 0.58f, cy - h * 0.58f);
                cv.drawPath(path, stroke);
                cv.drawLine(cx - h * 0.06f, cy + h * 0.60f, cx + h * 0.48f, cy - h * 0.46f, stroke);
                cv.drawLine(cx - h * 0.06f, cy + h * 0.60f, cx - h * 0.40f, cy + h * 0.74f, stroke);
                break;
            }
            case "pen": {
                // قلم: جسم + سن مدبب، قطعة واحدة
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
                // بروز الفلاش: مفتوح من تحت ومتصل بجسم الكاميرا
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
                // شوكة: ٣ أسنان + رأس + ساق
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
                // عربة: المقبض والسلة خط واحد، والعجلين لامسين السلة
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
                // بيت: سقف + حوائط بتعدّي خط السقف فبتتصل بيه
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
                // شرارة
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
