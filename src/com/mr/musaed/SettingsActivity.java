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
        buildEnsemble();
        buildTools();
        buildNetwork();
        buildWeather();
        buildVoice();
        buildLogo();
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

            final EditText keyField = field(prov.id.equals("cloudflare")
                    ? "account_id:token" : "الصق مفتاح " + prov.label + " هنا", "", true);
            c.addView(keyField);

            if (prov.id.equals("cloudflare")) {
                TextView h = tv("الصيغة: account_id:token — الأكاونت آي دي من صفحة Workers AI، "
                        + "والتوكن من My Profile ← API Tokens بصلاحية Workers AI Read. المجاني ١٠ آلاف neuron يوميًا.",
                        11f, Ui.color("#667085"), false);
                c.addView(h);
            } else if (prov.id.equals("github")) {
                TextView h = tv("توكن GitHub بصلاحية Models: read (fine-grained token). "
                        + "مجاني بحدود ١٠–١٥ طلب/دقيقة و٥٠–١٥٠/يوم.", 11f, Ui.color("#667085"), false);
                c.addView(h);
            } else if (prov.id.equals("anthropic")) {
                TextView h = tv("كلود مدفوع مسبقًا — أقل شحن ٥ دولار من platform.claude.com. "
                        + "من غير رصيد هيقولك إن الرصيد خلص.", 11f, Ui.color("#667085"), false);
                c.addView(h);
            }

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
                            String code = r.httpCode > 0 ? ("HTTP " + r.httpCode + " — ") : "";
                            String raw = r.detail == null || r.detail.isEmpty() ? "" : ("\n" + r.detail);
                            testOut.setText(code + r.error + raw);
                        }
                    });
                });
            });
            actions.addView(test);

            TextView fetch = button("جيب الموديلات", Ui.color("#2D6CDF"));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            flp.setMarginStart(Ui.dp(this, 8));
            fetch.setLayoutParams(flp);
            fetch.setOnClickListener(v -> {
                String typed = keyField.getText().toString().trim();
                final String key = typed.isEmpty() ? prefs.apiKey(prov.id) : typed;
                if (key.isEmpty()) {
                    testOut.setTextColor(Ui.color("#E5484D"));
                    testOut.setText("حط المفتاح الأول.");
                    return;
                }
                testOut.setTextColor(Ui.color("#667085"));
                testOut.setText("بجيب الموديلات…");
                pool.execute(() -> {
                    final java.util.List<String> list = AiClient.listModels(prov.id, key);
                    ui.post(() -> {
                        if (list.isEmpty()) {
                            testOut.setTextColor(Ui.color("#E5484D"));
                            testOut.setText("مش قادر أجيب الموديلات — المفتاح مش متاح له القائمة، "
                                    + "أو الصلاحية ناقصة. جرّب «اختبار» وشوف الخطأ.");
                            return;
                        }
                        testOut.setTextColor(Ui.color("#12B886"));
                        testOut.setText("لقيت " + list.size() + " موديل متاح — اختار واحد.");
                        Ui.choose(this, "موديلات " + prov.label, list, idx -> {
                            String m = list.get(idx);
                            modelField.setText(m);
                            prefs.setModel(prov.id, m);
                            Ui.toast(this, "الموديل: " + m);
                        });
                    });
                });
            });
            actions.addView(fetch);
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

    private Runnable pendingSave = null;

    private void buildEnsemble() {
        section("دمج المزودين",
                "لما يكون فيه مفتاحين أو أكتر: مزود يجهز الرد، ومزود تاني يراجع ويصحّح ويدمج، "
                        + "والنتيجة النهائية تطلعلك في رد واحد. مع ٣ مفاتيح: اتنين يجهزوا بالتوازي والتالت يدمج.");
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = tv("استخدم كل المفاتيح في نفس الطلب", 14f, Ui.color("#101828"), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        label.setLayoutParams(lp);
        row.addView(label);
        Switch sw = new Switch(this);
        sw.setChecked(prefs.ensembleOn());
        sw.setOnCheckedChangeListener((v, checked) -> {
            prefs.setEnsembleOn(checked);
            Ui.toast(this, checked ? "الدمج شغال" : "وضع سريع");
        });
        row.addView(sw);
        c.addView(row);

        java.util.List<Providers.P> ready = Ensemble.ready(prefs);
        StringBuilder names = new StringBuilder();
        for (Providers.P p : ready) {
            if (names.length() > 0) names.append(" + ");
            names.append(p.label);
        }
        TextView state = tv(ready.size() >= 2
                        ? ("المشاركون دلوقتي: " + names)
                        : ("محتاج مفتاحين على الأقل — عندك " + ready.size() + " بس"),
                12f, ready.size() >= 2 ? Ui.color("#12B886") : Ui.color("#E5484D"), false);
        state.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(state);
        content.addView(c);
    }

    private void buildTools() {
        section("أدوات", "كلها على الجهاز ومن غير إنترنت.");
        LinearLayout c = card();

        TextView images = tv("أدوات الصور ›", 14f, Ui.color("#101828"), false);
        images.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        images.setOnClickListener(v -> startActivity(new Intent(this, ImageToolsActivity.class)));
        c.addView(images);

        TextView hint = tv("قص، تدوير ٩٠°، تغيير المقاس، سطوع/تباين، كتابة نص، حفظ ومشاركة.", 11.5f,
                Ui.color("#667085"), false);
        c.addView(hint);

        TextView sync = tv("ربط المتصفح (مزامنة مع نسخة الويب) ›", 14f, Ui.color("#101828"), false);
        sync.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        sync.setOnClickListener(v -> startActivity(new Intent(this, SyncActivity.class)));
        c.addView(sync);

        TextView syncHint = tv("ملف مشفّر في حسابك على GitHub: المفاتيح والإعدادات والمحادثات تتنقل بين الموبايل والمتصفح.", 11.5f,
                Ui.color("#667085"), false);
        c.addView(syncHint);

        TextView project = tv("صدّر مشروع (zip) من آخر رد فيه كود ›", 14f, Ui.color("#101828"), false);
        project.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        project.setOnClickListener(v -> exportLastProject());
        c.addView(project);

        TextView hint2 = tv("بياخد آخر رد فيه كود من السجل ويحطه في zip جوه التنزيلات جاهز للبناء.", 11.5f,
                Ui.color("#667085"), false);
        c.addView(hint2);
        content.addView(c);
    }

    private void exportLastProject() {
        java.util.List<History.Item> items = History.load(this);
        String found = null;
        for (History.Item it : items) {
            if (!CodeBlocks.extract(it.a).isEmpty()) {
                found = it.a;
                break;
            }
        }
        if (found == null) {
            Ui.toast(this, "مفيش رد فيه كود في السجل — اسأل التطبيق يكتب كود الأول");
            return;
        }
        final String text = found;
        if (Exports.needsLegacyPermission()
                && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingSave = () -> doExport(text);
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 103);
            return;
        }
        doExport(text);
    }

    private void doExport(String replyText) {
        try {
            CodeProject.Result r = CodeProject.build(replyText);
            String name = Exports.safeName("musaed-project", "zip");
            Exports.Saved saved = Exports.saveBytes(this, name, "application/zip", r.zip);
            final byte[] data = r.zip;
            new AlertDialog.Builder(this)
                    .setMessage("اتحفظ المشروع (" + r.files.size() + " ملف) في التنزيلات:\n" + saved.name)
                    .setPositiveButton("مشاركة", (d, w) -> {
                        try {
                            android.net.Uri u = Exports.stageForShare(this, name, data);
                            Exports.share(this, u, "application/zip", "مشروع من مساعدي");
                        } catch (Exception e) {
                            Ui.toast(this, "مش قادر أشارك الملف");
                        }
                    })
                    .setNegativeButton("تمام", null)
                    .show();
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أصدّر المشروع");
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == 103) {
            Runnable r = pendingSave;
            pendingSave = null;
            if (results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
                    && r != null) {
                r.run();
            }
        }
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

    private void buildLogo() {
        section("اللوجو",
                "المسار الأساسي: موديل صور من Gemini بيرسم الشكل والاسم العربي في صورة واحدة، والكود بينضّفها بس (خلفية، لون واحد، قص، توسيط). لو المفتاح مش مسموح له بالصور، التطبيق بيرجع تلقائيًا للمكتبة المرسومة بالكود من غير ما تفشل.");
        LinearLayout c = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = tv("توليد اللوجو بالذكاء الاصطناعي (Gemini)", 14f, Ui.color("#101828"), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        label.setLayoutParams(lp);
        row.addView(label);
        Switch sw = new Switch(this);
        sw.setChecked(prefs.logoAi());
        sw.setOnCheckedChangeListener((v, checked) -> prefs.setLogoAi(checked));
        row.addView(sw);
        c.addView(row);

        String m = prefs.logoImageModel();
        TextView state = tv(m.isEmpty()
                        ? "موديل الصور: لسه ما اتحددش — أول طلب لوجو هيقرأ قائمة موديلات مفتاحك ويختار موديل صور منها."
                        : "موديل الصور المحفوظ: " + m,
                12f, Ui.color("#667085"), false);
        state.setPadding(0, Ui.dp(this, 10), 0, 0);
        c.addView(state);

        TextView hint = tv("بيستخدم مفتاح Gemini اللي فوق، مش موديل النص المختار — الموديل المختار للنص مش بالضرورة بيرسم صور. مفتاح Groq وغيره مالهاش توليد صور.",
                11.5f, Ui.color("#667085"), false);
        hint.setPadding(0, Ui.dp(this, 8), 0, 0);
        c.addView(hint);

        TextView reset = button("امسح الموديل المحفوظ (يقرأ القائمة من جديد)", Ui.color("#2D6CDF"));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 12);
        reset.setLayoutParams(rlp);
        reset.setOnClickListener(v -> {
            prefs.setLogoImageModel("");
            Ui.toast(this, "اتمسح — هنقرأ قائمة موديلات الصور من أول وجديد");
        });
        c.addView(reset);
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
