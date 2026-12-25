package com.mr.musaed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends Activity {

    private Prefs prefs;
    private LinearLayout content;
    private final List<RadioButton> radios = new ArrayList<>();
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#F4F6FB"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        root.addView(buildHeader());

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        content.setPadding(p, p, p, Ui.dp(this, 28));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        buildProviders();
        buildNetwork();
        buildWeather();
        buildVoice();
        buildWeb();
        buildAbout();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }

    private View buildHeader() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setBackgroundColor(Ui.color("#FFFFFF"));
        int ph = Ui.dp(this, 12);
        int pv = Ui.dp(this, 10);
        h.setPadding(ph, pv, ph, pv);

        TextView back = new TextView(this);
        back.setText("رجوع");
        back.setTextSize(14f);
        back.setTextColor(Ui.color("#2D6CDF"));
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        h.addView(back);

        TextView title = new TextView(this);
        title.setText("الإعدادات");
        title.setTextSize(18f);
        title.setTextColor(Ui.color("#101828"));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(Ui.dp(this, 8));
        title.setLayoutParams(lp);
        h.addView(title);
        return h;
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_card);
        int p = Ui.dp(this, 14);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        c.setLayoutParams(lp);
        return c;
    }

    private void section(String title, String subtitle) {
        TextView t = tv(title, 15f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 18);
        t.setLayoutParams(lp);
        content.addView(t);
        if (subtitle != null) {
            TextView s = tv(subtitle, 12f, Ui.color("#667085"), false);
            s.setPadding(0, Ui.dp(this, 3), 0, 0);
            content.addView(s);
        }
    }

    private EditText field(String hint, String value, boolean secret) {
        EditText e = new EditText(this);
        e.setHint(hint);
        if (value != null) e.setText(value);
        e.setTextSize(14f);
        e.setTextColor(Ui.color("#101828"));
        e.setHintTextColor(Ui.color("#98A2B3"));
        e.setBackgroundResource(R.drawable.bg_field);
        int ph = Ui.dp(this, 12);
        int pv = Ui.dp(this, 10);
        e.setPadding(ph, pv, ph, pv);
        e.setSingleLine(true);
        if (secret) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        e.setLayoutParams(lp);
        return e;
    }

    private TextView button(String text, int color) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(12.5f);
        b.setTextColor(color);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(color == Ui.color("#E5484D") ? 0xFFFDECEC : 0xFFE7EEFC,
                14f, this));
        int ph = Ui.dp(this, 14);
        int pv = Ui.dp(this, 9);
        b.setPadding(ph, pv, ph, pv);
        return b;
    }

    private void buildProviders() {
        section("مزوّد الذكاء الاصطناعي",
                "حط مفتاح مزود واحد بس. المفاتيح بتتخزن مشفرة على الجهاز ومش بتظهر تاني.");

        for (final Providers.P prov : Providers.ALL) {
            final LinearLayout c = card();

            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);

            final RadioButton rb = new RadioButton(this);
            rb.setChecked(prefs.defaultProvider().equals(prov.id));
            rb.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.color("#2D6CDF")));
            rb.setOnClickListener(v -> {
                prefs.setDefaultProvider(prov.id);
                for (RadioButton r : radios) r.setChecked(false);
                rb.setChecked(true);
                Ui.toast(this, "المزود الافتراضي: " + prov.label);
            });
            radios.add(rb);
            head.addView(rb);

            TextView name = tv(prov.label, 15f, Ui.color("#101828"), true);
            head.addView(name);
            c.addView(head);

            final TextView keyState = tv("", 12f, Ui.color("#667085"), false);
            keyState.setPadding(0, Ui.dp(this, 4), 0, 0);
            c.addView(keyState);

            final EditText keyField = field("الصق مفتاح " + prov.label + " هنا", "", true);
            c.addView(keyField);

            final EditText modelField = field("الموديل (اختياري)", prefs.model(prov.id), false);
            c.addView(modelField);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, Ui.dp(this, 10), 0, 0);

            TextView save = button("حفظ", Ui.color("#2D6CDF"));
            save.setOnClickListener(v -> {
                String k = keyField.getText().toString().trim();
                if (!k.isEmpty()) prefs.setApiKey(prov.id, k);
                prefs.setModel(prov.id, modelField.getText().toString().trim());
                keyField.setText("");
                refreshKeyState(keyState, prov);
                Ui.toast(this, k.isEmpty() ? "اتحفظ الموديل" : "اتحفظ المفتاح مشفرًا");
            });
            actions.addView(save);

            TextView test = button("اختبار", Ui.color("#2D6CDF"));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.setMarginStart(Ui.dp(this, 8));
            test.setLayoutParams(tlp);
            final TextView testOut = tv("", 12f, Ui.color("#667085"), false);
            test.setOnClickListener(v -> {
                String typed = keyField.getText().toString().trim();
                final String key = typed.isEmpty() ? prefs.apiKey(prov.id) : typed;
                if (key.isEmpty()) {
                    testOut.setTextColor(Ui.color("#E5484D"));
                    testOut.setText("مفيش مفتاح للاختبار.");
                    return;
                }
                testOut.setTextColor(Ui.color("#667085"));
                testOut.setText("بجرّب…");
                final String model = modelField.getText().toString().trim().isEmpty()
                        ? prov.model : modelField.getText().toString().trim();
                final long started = System.currentTimeMillis();
                pool.execute(() -> {
                    AiClient.Reply r = AiClient.ask(prov.id, key, model, "اكتب كلمة: تمام");
                    final long ms = System.currentTimeMillis() - started;
                    ui.post(() -> {
                        if (r.ok) {
                            testOut.setTextColor(Ui.color("#12B886"));
                            testOut.setText("شغال ✓ في " + (ms / 1000.0) + " ثانية"
                                    + (r.fallbackModel ? " (بموديل بديل)" : "")
                                    + " — رد: " + cut(r.text, 50));
                        } else {
                            testOut.setTextColor(Ui.color("#E5484D"));
                            testOut.setText(r.error);
                        }
                    });
                });
            });
            actions.addView(test);
            c.addView(actions);

            testOut.setPadding(0, Ui.dp(this, 8), 0, 0);
            c.addView(testOut);

            TextView link = tv("مكان المفتاح: " + prov.keyUrl, 11f, Ui.color("#2D6CDF"), false);
            link.setPadding(0, Ui.dp(this, 8), 0, 0);
            link.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(prov.keyUrl)));
                } catch (Exception ignored) {
                }
            });
            c.addView(link);

            refreshKeyState(keyState, prov);
            content.addView(c);
        }
    }

    private void refreshKeyState(TextView v, Providers.P prov) {
        if (prefs.hasKey(prov.id)) {
            v.setTextColor(Ui.color("#12B886"));
            v.setText("المفتاح محفوظ ومشفر ✓ (مش هيتعرض تاني)");
        } else {
            v.setTextColor(Ui.color("#667085"));
            v.setText("مفيش مفتاح");
        }
    }

    private static String cut(String s, int n) {
        if (s == null) return "";
        s = s.replace('\n', ' ').trim();
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }

    private void buildNetwork() {
        section("الشبكة والمهل",
                "مهلة انتظار الرد من المزود. الافتراضي ١٢٠ ثانية، والحد الأدنى ٣٠ والأقصى ٣٠٠.");
        LinearLayout c = card();
        final EditText t = field("مهلة الرد بالثواني", String.valueOf(prefs.aiTimeoutSec()), false);
        t.setInputType(InputType.TYPE_CLASS_NUMBER);
        c.addView(t);
        TextView save = button("حفظ المهلة", Ui.color("#2D6CDF"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        save.setLayoutParams(lp);
        save.setOnClickListener(v -> {
            int sec;
            try {
                sec = Integer.parseInt(t.getText().toString().trim());
            } catch (Exception e) {
                sec = 120;
            }
            prefs.setAiTimeoutSec(sec);
            t.setText(String.valueOf(prefs.aiTimeoutSec()));
            Ui.toast(this, "المهلة: " + prefs.aiTimeoutSec() + " ثانية");
        });
        c.addView(save);
        TextView hint = tv("مهلة الاتصال ٢٠ ثانية دايمًا، ومهلة الطلب الكلية = المهلة + ٣٠ ثانية. "
                + "ولو المزود اتأخر أو رجّع خطأ سيرفر، التطبيق بيعيد المحاولة مرة واحدة لوحده.", 11.5f,
                Ui.color("#667085"), false);
        hint.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(hint);
        content.addView(c);
    }

    private void buildWeather() {
        section("الطقس", "المدينة الافتراضية لأمر «الطقس» (Open-Meteo، بدون مفتاح).");
        LinearLayout c = card();
        final EditText city = field("اسم المدينة", prefs.city(), false);
        c.addView(city);
        TextView save = button("حفظ المدينة", Ui.color("#2D6CDF"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        save.setLayoutParams(lp);
        save.setOnClickListener(v -> {
            prefs.setCity(city.getText().toString().trim());
            Ui.toast(this, "المدينة: " + prefs.city());
        });
        c.addView(save);
        content.addView(c);
    }

    private void buildVoice() {
        section("الصوت", null);
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = tv("الرد الصوتي (TTS عربي)", 14f, Ui.color("#101828"), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        label.setLayoutParams(lp);
        row.addView(label);
        Switch sw = new Switch(this);
        sw.setChecked(prefs.ttsOn());
        sw.setOnCheckedChangeListener((v, checked) -> prefs.setTtsOn(checked));
        row.addView(sw);
        c.addView(row);
        TextView hint = tv("اضغط مطولًا على المايك في الشاشة الرئيسية لتشغيل/إيقاف الرد الصوتي بسرعة.", 11.5f, Ui.color("#667085"), false);
        hint.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(hint);
        content.addView(c);
    }

    private void buildWeb() {
        section("وضع الويب", "يفتح الموقع في متصفح داخلي بحسابك، يبعت السؤال ويرجّع الرد نصًا — من غير قراءة أي محادثة قديمة.");
        LinearLayout c = card();
        final String[][] sites = {{"chatgpt", "ChatGPT"}, {"claude", "Claude"}, {"copilot", "Copilot"}, {"gemini", "Gemini"}};
        for (String[] s : sites) {
            RadioButton rb = new RadioButton(this);
            rb.setText(s[1]);
            rb.setTextSize(14f);
            rb.setTextColor(Ui.color("#101828"));
            rb.setChecked(prefs.webSite().equals(s[0]));
            rb.setOnClickListener(v -> {
                prefs.setWebSite(s[0]);
                for (int i = 0; i < c.getChildCount(); i++) {
                    View ch = c.getChildAt(i);
                    if (ch instanceof RadioButton && ch != rb) ((RadioButton) ch).setChecked(false);
                }
                Ui.toast(this, "وضع الويب: " + ((RadioButton) v).getText());
            });
            c.addView(rb);
        }
        content.addView(c);
    }

    private void buildAbout() {
        section("حول", null);
        LinearLayout c = card();
        String version = "1.0.0";
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = pi.versionName;
        } catch (Exception ignored) {
        }
        c.addView(tv("مساعدي — نسخة " + version, 14f, Ui.color("#101828"), true));
        c.addView(tv("Developed by Mohamed Radwan — 2026", 12.5f, Ui.color("#667085"), false));
        TextView more = tv("التفاصيل ›", 12.5f, Ui.color("#2D6CDF"), false);
        more.setPadding(0, Ui.dp(this, 10), 0, 0);
        final String v = version;
        more.setOnClickListener(x -> new AlertDialog.Builder(this)
                .setTitle("حول مساعدي")
                .setMessage("مساعدي — نسخة " + v + "\n"
                        + "Developed by Mohamed Radwan — 2026\n\n"
                        + "مساعد صوتي عربي: أوامر سريعة أوفلاين (كشاف، منبه، مؤقت، اتصال، فتح تطبيق أو موقع، بحث، طقس، حاسبة، واتساب) "
                        + "مع طبقة ذكاء اصطناعي بمفتاحك الخاص.\n\n"
                        + "الخصوصية: مفيش تتبع ولا سيرفر خاص بينا. الاتصالات كلها HTTPS ومباشرة لمزود واحد بس اللي اختارته. "
                        + "المفاتيح متشفرة على الجهاز عبر Android Keystore ومش بتظهر تاني.")
                .setPositiveButton("تمام", null)
                .show());
        c.addView(more);
        content.addView(c);
    }
}
