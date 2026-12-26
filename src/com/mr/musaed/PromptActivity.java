package com.mr.musaed;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** مساعد الوصف العربي: طلب بالعربي ← برومبت إنجليزي جاهز للصق في موقع توليد الفيديو. */
public class PromptActivity extends Activity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private Prefs prefs;
    private EditText input;
    private TextView output;
    private TextView status;
    private String lastPrompt = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        setContentView(build());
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
        TextView title = tv("مساعد الوصف العربي", 20f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        header.addView(row);

        TextView sub = tv("اكتب طلبك بالعربي، واطلع بوصف إنجليزي قوي تلصقه في موقع الفيديو.",
                12f, Ui.color("#667085"), false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(sub);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 16));

        input = new EditText(this);
        input.setHint("مثال: فيديو سينمائي قصير لكوباية قهوة سخنة على ترابيزة خشب، إضاءة ناعمة، كاميرا بطيئة");
        input.setTextSize(14f);
        input.setTextColor(Ui.color("#101828"));
        input.setHintTextColor(Ui.color("#98A2B3"));
        input.setMinLines(3);
        input.setGravity(Gravity.TOP | Gravity.RIGHT);
        input.setBackground(Ui.round(0xFFFFFFFF, 14f, this));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        content.addView(input);

        TextView go = tv("حوّل لإنجليزي", 14f, 0xFFFFFFFF, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.round(0xFF2D6CDF, 16f, this));
        go.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 12);
        go.setLayoutParams(glp);
        go.setOnClickListener(v -> convert());
        content.addView(go);

        status = tv("", 11.5f, Ui.color("#667085"), false);
        status.setPadding(0, Ui.dp(this, 8), 0, 0);
        content.addView(status);

        output = new TextView(this);
        output.setTextSize(13.5f);
        output.setTextColor(Ui.color("#101828"));
        output.setTextIsSelectable(true);
        output.setTypeface(Typeface.MONOSPACE);
        output.setBackground(Ui.round(0xFFFFFFFF, 14f, this));
        output.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        output.setMinLines(4);
        output.setText("الوصف الإنجليزي هيظهر هنا…");
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        olp.topMargin = Ui.dp(this, 10);
        output.setLayoutParams(olp);
        content.addView(output);

        TextView copy = tv("انسخ الوصف", 13.5f, Ui.color("#2D6CDF"), true);
        copy.setGravity(Gravity.CENTER);
        copy.setBackground(Ui.round(0xFFE7EEFC, 16f, this));
        copy.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 10);
        copy.setLayoutParams(clp);
        copy.setOnClickListener(v -> {
            if (lastPrompt.isEmpty()) {
                Ui.toast(this, "حوّل الأول");
                return;
            }
            Ui.copy(this, lastPrompt);
            Ui.toast(this, "اتنسخ — الصقه في الموقع");
        });
        content.addView(copy);

        TextView note = tv(PromptHelper.NOTE, 11.5f, Ui.color("#8A5A00"), false);
        note.setBackground(Ui.round(0xFFFFF7E6, 12f, this));
        note.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 12);
        note.setLayoutParams(nlp);
        content.addView(note);

        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private void convert() {
        final String ar = input.getText().toString().trim();
        if (ar.isEmpty()) {
            Ui.toast(this, "اكتب طلبك بالعربي الأول");
            return;
        }
        String prov = "";
        for (Providers.P p : Providers.ALL) {
            if (prefs.hasKey(p.id)) {
                prov = p.id;
                break;
            }
        }
        if (prov.isEmpty()) {
            String t = PromptHelper.template(ar);
            lastPrompt = t;
            output.setText(t);
            status.setText(PromptHelper.templateMatched(ar)
                    ? "اتحوّل بقالب جاهز (مفيش مفتاح مزود) — حط مفتاح من الإعدادات للتحويل الأدق."
                    : "مفيش مفتاح مزود، والقالب مش عارف كل الكلمات — حط مفتاح Gemini من الإعدادات للتحويل الكامل.");
            return;
        }
        final String provider = prov;
        status.setText("بيتحوّل بـ " + Providers.get(provider).label + "…");
        pool.execute(() -> {
            AiClient.Reply r = AiClient.askAs(provider, prefs.apiKey(provider),
                    prefs.model(provider), PromptHelper.aiRequest(ar), PromptHelper.SYSTEM,
                    prefs.aiTimeoutSec(), 400);
            final String text = r.ok && r.text != null && !r.text.trim().isEmpty()
                    ? r.text.trim()
                    : PromptHelper.template(ar);
            final String why = r.ok ? "" : " (المزود مردّش: " + r.error + ")";
            runOnUiThread(() -> {
                lastPrompt = text;
                output.setText(text);
                status.setText("جاهز — انسخ والصق في الموقع" + why);
            });
        });
    }
}
