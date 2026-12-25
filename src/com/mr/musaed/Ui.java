package com.mr.musaed;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.widget.TextView;
import android.widget.Toast;

public final class Ui {
    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static int px(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    public static void toast(Context c, String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    public static GradientDrawable round(int fill, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable roundStroke(int fill, float radiusDp, int strokeColor, Context c) {
        GradientDrawable d = round(fill, radiusDp, c);
        d.setStroke(dp(c, 1), strokeColor);
        return d;
    }

    public static void copy(Context c, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("musaed", text));
            toast(c, "اتنسخ");
        } catch (Exception e) {
            toast(c, "مش قادر أنسخ");
        }
    }

    public static int color(String hex) {
        return Color.parseColor(hex);
    }

    public interface Pick {
        void pick(int index);
    }

    /** قائمة اختيار بشكل التطبيق (كارت أبيض بحواف مدورة، RTL) بدل الديالوج الافتراضي. */
    public static void choose(final Activity a, String title, java.util.List<String> items, final Pick cb) {
        if (a == null || a.isFinishing()) return;
        final android.app.Dialog d = new android.app.Dialog(a);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
        int m = dp(a, 20);
        wrap.setPadding(m, dp(a, 8), m, dp(a, 8));

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(0xFFFFFFFF, 22f, a));
        card.setElevation(dp(a, 8));
        int cp = dp(a, 6);
        card.setPadding(cp, cp, cp, cp);

        TextView t = new TextView(a);
        t.setText(title);
        t.setTextSize(16f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setTextColor(color("#101828"));
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(a, 12), dp(a, 14), dp(a, 12), dp(a, 8));
        card.addView(t);

        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            TextView row = new TextView(a);
            row.setText(items.get(i));
            row.setTextSize(15f);
            row.setTextColor(color("#1D2939"));
            row.setGravity(android.view.Gravity.CENTER);
            row.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
            row.setBackground(round(i % 2 == 0 ? 0xFFF7F9FD : 0xFFFFFFFF, 14f, a));
            row.setOnClickListener(v -> {
                d.dismiss();
                if (cb != null) cb.pick(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(a, 4);
            row.setLayoutParams(lp);
            card.addView(row);
        }

        TextView cancel = new TextView(a);
        cancel.setText("إلغاء");
        cancel.setTextSize(14f);
        cancel.setTextColor(color("#667085"));
        cancel.setGravity(android.view.Gravity.CENTER);
        cancel.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(a, 8);
        cancel.setLayoutParams(clp);
        cancel.setOnClickListener(v -> d.dismiss());
        card.addView(cancel);

        wrap.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        d.setContentView(wrap);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            w.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }

    /** تأكيد بشكل التطبيق. */
    public static void confirm(final Activity a, String message, String positive,
                               final Runnable yes, final Runnable no) {
        final android.app.Dialog d = new android.app.Dialog(a);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setLayoutDirection(LinearLayout.LAYOUT_DIRECTION_RTL);
        int m = dp(a, 20);
        wrap.setPadding(m, dp(a, 8), m, dp(a, 8));

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(0xFFFFFFFF, 22f, a));
        card.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 12));
        card.setElevation(dp(a, 8));

        TextView t = new TextView(a);
        t.setText(message);
        t.setTextSize(14.5f);
        t.setTextColor(color("#1D2939"));
        t.setGravity(android.view.Gravity.CENTER);
        card.addView(t);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(a, 14);
        row.setLayoutParams(rlp);

        TextView pos = new TextView(a);
        pos.setText(positive);
        pos.setTextSize(14f);
        pos.setTextColor(0xFFFFFFFF);
        pos.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        pos.setGravity(android.view.Gravity.CENTER);
        pos.setBackground(round(0xFF2D6CDF, 14f, a));
        pos.setPadding(dp(a, 18), dp(a, 11), dp(a, 18), dp(a, 11));
        pos.setOnClickListener(v -> {
            d.dismiss();
            if (yes != null) yes.run();
        });
        row.addView(pos);

        TextView neg = new TextView(a);
        neg.setText("تمام");
        neg.setTextSize(14f);
        neg.setTextColor(color("#475467"));
        neg.setGravity(android.view.Gravity.CENTER);
        neg.setBackground(round(0xFFF2F4F7, 14f, a));
        neg.setPadding(dp(a, 18), dp(a, 11), dp(a, 18), dp(a, 11));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.setMarginStart(dp(a, 10));
        neg.setLayoutParams(nlp);
        neg.setOnClickListener(v -> {
            d.dismiss();
            if (no != null) no.run();
        });
        row.addView(neg);
        card.addView(row);

        wrap.addView(card);
        d.setContentView(wrap);
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            w.setLayout(android.view.WindowManager.LayoutParams.MATCH_PARENT,
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }
}
