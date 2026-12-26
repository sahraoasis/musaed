package com.mr.musaed;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** منتقي لون كامل (تدرّج + تشبّع + إضاءة + كود HEX) بدون أي مكتبة. */
public final class ColorPickDialog {

    public interface OnColor {
        void picked(int color);
    }

    private static final int[] QUICK = {
            0xFF101828, 0xFF2D6CDF, 0xFF12B886, 0xFFE5484D, 0xFFF59F00, 0xFF7048E8,
            0xFFE64980, 0xFF0CA678, 0xFF1C7ED6, 0xFF667085, 0xFFFFFFFF, 0xFFF1F3F7
    };

    private ColorPickDialog() {}

    public static void show(final Activity a, String title, int initial, final OnColor cb) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackground(Ui.round(0xFFFFFFFF, 22f, a));
        int pad = Ui.dp(a, 16);
        root.setPadding(pad, pad, pad, pad);

        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(15f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Ui.color("#101828"));
        root.addView(t);

        final float[] hsv = new float[3];
        Color.colorToHSV(initial, hsv);

        final View preview = new View(a);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        plp.topMargin = Ui.dp(a, 10);
        preview.setLayoutParams(plp);
        preview.setBackground(Ui.round(initial, 14f, a));
        root.addView(preview);

        final EditText hex = new EditText(a);
        hex.setTextSize(13f);
        hex.setSingleLine(true);
        hex.setInputType(InputType.TYPE_CLASS_TEXT);
        hex.setText(String.format(java.util.Locale.US, "#%06X", (initial & 0xFFFFFF)));
        hex.setBackground(Ui.round(0xFFF4F6FB, 12f, a));
        hex.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(a, 8);
        hex.setLayoutParams(hlp);
        root.addView(hex);

        final Bar hue = new Bar(a, Bar.HUE);
        final Bar sat = new Bar(a, Bar.SAT);
        final Bar val = new Bar(a, Bar.VAL);
        root.addView(hue, barLp(a));
        root.addView(sat, barLp(a));
        root.addView(val, barLp(a));

        final Runnable sync = new Runnable() {
            public void run() {
                hue.setHue(hsv[0]);
                sat.setHsv(hsv[0], hsv[1], hsv[2]);
                val.setHsv(hsv[0], hsv[1], hsv[2]);
                int c = Color.HSVToColor(hsv);
                preview.setBackground(Ui.round(c, 14f, a));
                String hx = String.format(java.util.Locale.US, "#%06X", (c & 0xFFFFFF));
                if (!hex.getText().toString().equalsIgnoreCase(hx)) hex.setText(hx);
            }
        };

        hue.onChange = v -> {
            hsv[0] = v;
            sync.run();
        };
        sat.onChange = v -> {
            hsv[1] = v / 100f;
            sync.run();
        };
        val.onChange = v -> {
            hsv[2] = v / 100f;
            sync.run();
        };

        LinearLayout quick = new LinearLayout(a);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qlp.topMargin = Ui.dp(a, 12);
        quick.setLayoutParams(qlp);
        for (int c : QUICK) {
            final int col = c;
            View sw = new View(a);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Ui.dp(a, 28), 1f);
            slp.setMarginStart(Ui.dp(a, 2));
            slp.setMarginEnd(Ui.dp(a, 2));
            sw.setLayoutParams(slp);
            sw.setBackground(Ui.roundStroke(col, 10f, 0xFFE4E7EC, a));
            sw.setOnClickListener(v -> {
                Color.colorToHSV(col, hsv);
                sync.run();
            });
            quick.addView(sw);
        }
        root.addView(quick);

        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(a, 14);
        actions.setLayoutParams(alp);

        TextView cancel = new TextView(a);
        cancel.setText("إلغاء");
        cancel.setGravity(Gravity.CENTER);
        cancel.setTextSize(14f);
        cancel.setTextColor(Ui.color("#667085"));
        cancel.setBackground(Ui.round(0xFFF2F5FB, 14f, a));
        cancel.setPadding(0, Ui.dp(a, 11), 0, Ui.dp(a, 11));
        cancel.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cancel.setOnClickListener(v -> d.dismiss());
        actions.addView(cancel);

        TextView ok = new TextView(a);
        ok.setText("تم");
        ok.setGravity(Gravity.CENTER);
        ok.setTextSize(14f);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        ok.setTextColor(0xFFFFFFFF);
        ok.setBackground(Ui.round(0xFF2D6CDF, 14f, a));
        ok.setPadding(0, Ui.dp(a, 11), 0, Ui.dp(a, 11));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        olp.setMarginStart(Ui.dp(a, 8));
        ok.setLayoutParams(olp);
        ok.setOnClickListener(v -> {
            int c = Color.HSVToColor(hsv);
            String hx = hex.getText().toString().trim();
            if (hx.matches("#?[0-9a-fA-F]{6}")) {
                try {
                    c = 0xFF000000 | Integer.parseInt(hx.replace("#", ""), 16);
                } catch (Exception ignored) {
                }
            }
            if (cb != null) cb.picked(c);
            d.dismiss();
        });
        actions.addView(ok);
        root.addView(actions);

        hex.setOnFocusChangeListener((v, has) -> {
            if (!has) {
                String hx = hex.getText().toString().trim();
                if (hx.matches("#?[0-9a-fA-F]{6}")) {
                    try {
                        int c = 0xFF000000 | Integer.parseInt(hx.replace("#", ""), 16);
                        Color.colorToHSV(c, hsv);
                        sync.run();
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        sync.run();
        d.setContentView(root);
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(Ui.round(0xFFFFFFFF, 22f, a));
            d.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.9f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static LinearLayout.LayoutParams barLp(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 26));
        lp.topMargin = Ui.dp(a, 10);
        return lp;
    }

    /** شريط تدرّج بيتسحب بالإصبع. */
    static class Bar extends View {
        static final int HUE = 0, SAT = 1, VAL = 2;
        private final int mode;
        private float hue = 210, sat = 0.7f, val = 0.87f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Paint knob = new Paint(Paint.ANTI_ALIAS_FLAG);
        FloatConsumer onChange;

        Bar(Activity a, int mode) {
            super(a);
            this.mode = mode;
            knob.setStyle(Paint.Style.STROKE);
            knob.setStrokeWidth(Ui.dp(a, 2.5f));
            knob.setColor(0xFFFFFFFF);
        }

        interface FloatConsumer {
            void on(float v);
        }

        void setHue(float h) {
            hue = h;
            invalidate();
        }

        void setHsv(float h, float s, float v) {
            hue = h;
            sat = s;
            val = v;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            rect.set(0, 0, getWidth(), getHeight());
            float r = getHeight() / 2f;
            int[] colors;
            float[] pos = null;
            if (mode == HUE) {
                colors = new int[7];
                for (int i = 0; i < 7; i++) colors[i] = Color.HSVToColor(new float[]{i * 60f, 1f, 1f});
            } else if (mode == SAT) {
                colors = new int[]{
                        Color.HSVToColor(new float[]{hue, 0f, val}),
                        Color.HSVToColor(new float[]{hue, 1f, val})};
            } else {
                colors = new int[]{
                        Color.HSVToColor(new float[]{hue, sat, 0f}),
                        Color.HSVToColor(new float[]{hue, sat, 1f})};
            }
            paint.setShader(new LinearGradient(0, 0, getWidth(), 0, colors, pos,
                    Shader.TileMode.CLAMP));
            cv.drawRoundRect(rect, r, r, paint);
            paint.setShader(null);
            float t = mode == HUE ? hue / 360f : (mode == SAT ? sat : val);
            float x = Math.max(r, Math.min(getWidth() - r, t * getWidth()));
            cv.drawCircle(x, getHeight() / 2f, r - Ui.dp(getContext(), 2f), knob);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
                float t = Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth())));
                if (mode == HUE) {
                    hue = t * 360f;
                    if (onChange != null) onChange.on(hue);
                } else if (mode == SAT) {
                    sat = t;
                    if (onChange != null) onChange.on(t * 100f);
                } else {
                    val = t;
                    if (onChange != null) onChange.on(t * 100f);
                }
                invalidate();
                return true;
            }
            return true;
        }
    }
}
