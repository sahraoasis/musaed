package com.mr.musaed;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** استوديو التصميم: قالب جاهز + خلفية مولّدة + نص عربي بيتكتب بالكود. */
public class DesignActivity extends Activity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private Design.Tpl tpl = Design.TPLS[0];
    private EditText headBox;
    private EditText subBox;
    private EditText badgeBox;
    private ImageView preview;
    private TextView status;
    private LinearLayout tplRow;
    private Bitmap result;
    private Bitmap bgImage;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String prompt = getIntent() == null ? "" : getIntent().getStringExtra("prompt");
        tpl = Design.guess(prompt);
        setContentView(build());
        if (prompt != null && !prompt.trim().isEmpty()) {
            headBox.setText(Design.headlineFrom(prompt));
            badgeBox.setText(Design.badgeFrom(prompt));
        }
        buildTplChips();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }

    private TextView tv(String text, float sp, int col, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView chip(String text) {
        TextView t = tv(text, 12.5f, Ui.color("#2D6CDF"), false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(0xFFF2F5FB, 14f, this));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        return t;
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(14f);
        e.setTextColor(Ui.color("#101828"));
        e.setHintTextColor(Ui.color("#98A2B3"));
        e.setBackground(Ui.round(0xFFF4F6FB, 14f, this));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        e.setLayoutParams(lp);
        return e;
    }

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#F4F6FB"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int ph = Ui.dp(this, 16);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        header.setPadding(ph, Ui.dp(this, 14), ph, Ui.dp(this, 12));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("›", 22f, Ui.color("#2D6CDF"), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        back.setOnClickListener(v -> finish());
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
        row.addView(back);
        TextView title = tv("استوديو التصميم", 20f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        header.addView(row);

        TextView sub = tv("قالب جاهز + خلفية مولّدة + نص عربي مرسوم بالكود — النتيجة بوست جاهز للنشر.",
                12f, Ui.color("#667085"), false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(sub);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 16));

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        tplRow = new LinearLayout(this);
        tplRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(tplRow);
        content.addView(hs);

        headBox = field("العنوان الرئيسي — مثال: خصم نهاية السنة");
        content.addView(headBox);
        subBox = field("سطر تحت العنوان (اختياري)");
        content.addView(subBox);
        badgeBox = field("شارة (اختياري) — مثال: خصم ٢٥٪");
        content.addView(badgeBox);

        TextView go = tv("اعمل التصميم", 14f, 0xFFFFFFFF, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.round(0xFF2D6CDF, 16f, this));
        go.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 12);
        go.setLayoutParams(glp);
        go.setOnClickListener(v -> generate());
        content.addView(go);

        status = tv("", 12f, Ui.color("#667085"), false);
        status.setPadding(0, Ui.dp(this, 8), 0, 0);
        content.addView(status);

        preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackground(Ui.round(0xFFE9ECF3, 16f, this));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 320));
        plp.topMargin = Ui.dp(this, 10);
        preview.setLayoutParams(plp);
        content.addView(preview);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 12);
        actions.setLayoutParams(alp);
        actions.addView(actionBtn("حفظ PNG", v -> save()), lp());
        actions.addView(actionBtn("مشاركة", v -> share()), lp());
        actions.addView(actionBtn("خلفية تانية", v -> generate()), lp());
        content.addView(actions);

        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private LinearLayout.LayoutParams lp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMarginStart(Ui.dp(this, 4));
        p.setMarginEnd(Ui.dp(this, 4));
        return p;
    }

    private TextView actionBtn(String text, View.OnClickListener l) {
        TextView t = tv(text, 13f, Ui.color("#2D6CDF"), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(0xFFE7EEFC, 16f, this));
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        t.setOnClickListener(l);
        return t;
    }

    private void buildTplChips() {
        tplRow.removeAllViews();
        for (Design.Tpl t : Design.TPLS) {
            final Design.Tpl item = t;
            TextView c = chip(t.label);
            boolean on = t.id.equals(tpl.id);
            c.setTextColor(on ? 0xFFFFFFFF : Ui.color("#2D6CDF"));
            c.setBackground(Ui.round(on ? 0xFF2D6CDF : 0xFFF2F5FB, 14f, this));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMarginEnd(Ui.dp(this, 6));
            c.setLayoutParams(clp);
            c.setOnClickListener(v -> {
                tpl = item;
                buildTplChips();
                status.setText(tpl.hint);
                if (result != null) generate();
            });
            tplRow.addView(c);
        }
        status.setText(tpl.hint);
    }

    private void generate() {
        final String head = headBox.getText().toString().trim();
        final String sub = subBox.getText().toString().trim();
        final String badge = badgeBox.getText().toString().trim();
        if (head.isEmpty()) {
            Ui.toast(this, "اكتب العنوان الأول");
            return;
        }
        status.setText("بجهّز الخلفية…");
        pool.execute(() -> {
            int gw = Math.min(1024, tpl.w);
            int gh = Math.min(1024, (int) (1024f * tpl.h / Math.max(1, tpl.w)));
            if (tpl.h > tpl.w) {
                gh = 1024;
                gw = Math.min(1024, (int) (1024f * tpl.w / Math.max(1, tpl.h)));
            }
            ImageGen.Result r = ImageGen.generate(Design.bgPrompt(head + " " + sub, tpl), gw, gh);
            Bitmap bg = null;
            if (r.ok && r.image != null) {
                try {
                    bg = android.graphics.BitmapFactory.decodeByteArray(r.image, 0, r.image.length);
                } catch (Exception ignored) {
                }
            }
            final Bitmap bgFinal = bg;
            final String err = r.ok ? null : r.error;
            runOnUiThread(() -> {
                if (bgFinal == null) {
                    status.setText("الخلفية فشلت" + (err == null ? "" : ": " + err) + " — هعمل التصميم بخلفية لون.");
                } else {
                    status.setText("جاهز — تقدر تحفظ أو تجرب خلفية تانية.");
                }
                bgImage = bgFinal;
                result = Design.render(tpl, bgFinal, head, sub, badge);
                preview.setImageBitmap(result);
            });
        });
    }

    private byte[] pngBytes() {
        if (result == null) return null;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        result.compress(Bitmap.CompressFormat.PNG, 100, bos);
        return bos.toByteArray();
    }

    private void save() {
        if (result == null) {
            Ui.toast(this, "اعمل التصميم الأول");
            return;
        }
        try {
            String name = Exports.safeName("design-" + tpl.id, "png");
            Exports.saveBytes(this, name, "image/png", pngBytes());
            Ui.toast(this, "اتحفظ في التنزيلات ومكتبة الملفات: " + name);
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أحفظ الصورة");
        }
    }

    private void share() {
        if (result == null) {
            Ui.toast(this, "اعمل التصميم الأول");
            return;
        }
        try {
            String name = Exports.safeName("design-" + tpl.id, "png");
            Uri uri = Exports.stageForShare(this, name, pngBytes());
            Exports.share(this, uri, "image/png", name);
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أجهّز الصورة للمشاركة");
        }
    }
}
