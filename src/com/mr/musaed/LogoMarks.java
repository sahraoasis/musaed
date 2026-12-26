package com.mr.musaed;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * مولّد العلامات بالكود: أشكال هندسية محسوبة بنسب ثابتة، مفيش موديل ولا تقدير.
 * كل مارك بيترسم في مربع u حوالين (cx, cy).
 */
public final class LogoMarks {

    /** مارك افتراضي لكل اتجاه. */
    public static String forDirection(String direction) {
        if ("geometric".equals(direction)) return "waves";
        if ("emblem".equals(direction)) return "cup";
        if ("line".equals(direction)) return "bars";
        return "meem";
    }

    public static String arabicName(String kind) {
        if ("waves".equals(kind)) return "موجات صوت";
        if ("cup".equals(kind)) return "فنجان من قوسين وخط";
        if ("bars".equals(kind)) return "أعمدة صوت رفيعة";
        return "حرف الميم";
    }

    private static Paint fillPaint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    private static Paint strokePaint(int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
    }

    public static void draw(Canvas cv, String kind, float cx, float cy, float u, int color) {
        String k = kind == null ? "meem" : kind;
        if ("waves".equals(k)) waves(cv, cx, cy, u, color);
        else if ("cup".equals(k)) cup(cv, cx, cy, u, color);
        else if ("bars".equals(k)) bars(cv, cx, cy, u, color);
        else meem(cv, cx, cy, u, color);
    }

    /** حرف الميم: قدح مربع مدوّر + عمود نازل على الشمال + ذيل بيلف لليسار. */
    static void meem(Canvas cv, float cx, float cy, float u, int color) {
        Paint s = strokePaint(color, u * 0.130f);
        // القدح: مربع مدوّر مفتوح من تحت
        Path bowl = new Path();
        bowl.moveTo(cx - u * 0.205f, cy + u * 0.020f);
        bowl.lineTo(cx - u * 0.205f, cy - u * 0.215f);
        bowl.quadTo(cx - u * 0.205f, cy - u * 0.335f, cx - u * 0.085f, cy - u * 0.335f);
        bowl.lineTo(cx + u * 0.055f, cy - u * 0.335f);
        bowl.quadTo(cx + u * 0.175f, cy - u * 0.335f, cx + u * 0.175f, cy - u * 0.215f);
        bowl.lineTo(cx + u * 0.175f, cy - u * 0.055f);
        bowl.quadTo(cx + u * 0.175f, cy + u * 0.010f, cx + u * 0.095f, cy + u * 0.010f);
        bowl.lineTo(cx - u * 0.205f, cy + u * 0.010f);
        cv.drawPath(bowl, s);
        // العمود النازل
        cv.drawLine(cx - u * 0.205f, cy + u * 0.010f, cx - u * 0.205f, cy + u * 0.255f, s);
        // الذيل بيلف لليسار
        Path tail = new Path();
        tail.moveTo(cx - u * 0.205f, cy + u * 0.250f);
        tail.quadTo(cx - u * 0.215f, cy + u * 0.360f, cx - u * 0.330f, cy + u * 0.355f);
        cv.drawPath(tail, s);
    }

    /** موجات صوت: ٣ أقواس متساوية + نقطة في المركز. */
    static void waves(Canvas cv, float cx, float cy, float u, int color) {
        float ox = cx - u * 0.24f;
        float oy = cy;
        Paint s = strokePaint(color, u * 0.072f);
        for (int i = 1; i <= 3; i++) {
            float r = u * 0.145f * i;
            RectF box = new RectF(ox - r, oy - r, ox + r, oy + r);
            cv.drawArc(box, -52f, 104f, false, s);
        }
        Paint f = fillPaint(color);
        cv.drawCircle(ox, oy, u * 0.058f, f);
    }

    /** فنجان: قوسين للجسم + خط الفوهة + مقبض قوسي. */
    static void cup(Canvas cv, float cx, float cy, float u, int color) {
        Paint s = strokePaint(color, u * 0.082f);
        Path body = new Path();
        body.moveTo(cx - u * 0.235f, cy - u * 0.20f);
        body.lineTo(cx - u * 0.185f, cy + u * 0.155f);
        body.quadTo(cx - u * 0.155f, cy + u * 0.255f, cx - u * 0.02f, cy + u * 0.255f);
        body.lineTo(cx + u * 0.115f, cy + u * 0.255f);
        body.quadTo(cx + u * 0.245f, cy + u * 0.245f, cx + u * 0.265f, cy + u * 0.115f);
        body.lineTo(cx + u * 0.30f, cy - u * 0.20f);
        cv.drawPath(body, s);
        // الفوهة
        Paint rim = strokePaint(color, u * 0.095f);
        cv.drawLine(cx - u * 0.285f, cy - u * 0.20f, cx + u * 0.345f, cy - u * 0.20f, rim);
        // المقبض
        Paint h = strokePaint(color, u * 0.068f);
        RectF hb = new RectF(cx + u * 0.24f, cy - u * 0.075f, cx + u * 0.46f, cy + u * 0.135f);
        cv.drawArc(hb, -84f, 168f, false, h);
    }

    /** أعمدة صوت رفيعة: أربع أعمدة بأطوال مختلفة، قاعها على خط واحد. */
    static void bars(Canvas cv, float cx, float cy, float u, int color) {
        float w = u * 0.075f;
        float gap = u * 0.085f;
        float[] hs = {0.30f, 0.52f, 0.70f, 0.42f};
        float base = cy + u * 0.28f;
        float total = hs.length * w + (hs.length - 1) * gap;
        float x = cx - total / 2f + w / 2f;
        Paint f = fillPaint(color);
        for (float hh : hs) {
            float h = u * hh;
            RectF bar = new RectF(x - w / 2f, base - h, x + w / 2f, base);
            cv.drawRoundRect(bar, w / 2f, w / 2f, f);
            x += w + gap;
        }
    }
}
