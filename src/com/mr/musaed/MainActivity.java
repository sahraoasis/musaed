package com.mr.musaed;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int REQ_AUDIO = 101;
    private static final int REQ_CMD_PERM = 102;

    private Prefs prefs;
    private Tts tts;
    private Speech speech;
    private EditText et;
    private ImageButton mic;
    private TextView status;
    private TextView tvReply;
    private TextView tvProvider;
    private LinearLayout cardReply;
    private LinearLayout historyBox;
    private LinearLayout chipsBox;
    private LinearLayout updateBar;
    private ScrollView scroller;

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String pendingCommand = null;
    private long aiStart = 0;
    private String lastQuestion = null;
    private String altProviderId = null;

    private final Runnable aiTicker = new Runnable() {
        @Override
        public void run() {
            if (aiStart == 0) return;
            long sec = (System.currentTimeMillis() - aiStart) / 1000;
            setStatus("لسه مستني الرد… " + sec + " ثانية");
            ui.postDelayed(this, 5000);
        }
    };
    private boolean listening = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new Prefs(this);
        prefs.migrateDefaults();
        tts = new Tts(this);

        et = findViewById(R.id.etCommand);
        mic = findViewById(R.id.btnMic);
        status = findViewById(R.id.tvStatus);
        tvReply = findViewById(R.id.tvReply);
        tvProvider = findViewById(R.id.tvProvider);
        cardReply = findViewById(R.id.cardReply);
        historyBox = findViewById(R.id.historyBox);
        chipsBox = findViewById(R.id.chipsBox);
        updateBar = findViewById(R.id.updateBar);
        scroller = findViewById(R.id.scroller);

        speech = new Speech(this, new Speech.Callback() {
            @Override
            public void onPartial(String text) {
                et.setText(text);
                et.setSelection(et.getText().length());
            }

            @Override
            public void onFinal(String text) {
                submit(text);
            }

            @Override
            public void onError(String message) {
                setStatus(message);
            }

            @Override
            public void onEnd() {
                stopListeningUi();
            }
        });

        mic.setOnClickListener(v -> onMic());
        mic.setOnLongClickListener(v -> {
            prefs.setTtsOn(!prefs.ttsOn());
            Ui.toast(this, prefs.ttsOn() ? "الرد الصوتي اتشغل" : "الرد الصوتي اتقفل");
            return true;
        });

        findViewById(R.id.btnSend).setOnClickListener(v -> submit(et.getText().toString()));
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.btnWeb).setOnClickListener(v ->
                startActivity(new Intent(this, WebAiActivity.class)));
        findViewById(R.id.btnCopy).setOnClickListener(v -> {
            String t = tvReply.getText().toString();
            if (!t.isEmpty()) Ui.copy(this, t);
        });
        findViewById(R.id.btnSpeak).setOnClickListener(v -> {
            String t = tvReply.getText().toString();
            if (!t.isEmpty()) {
                if (!prefs.ttsOn()) {
                    Ui.toast(this, "الرد الصوتي متقفل — اضغط مطولًا على المايك لتشغيله");
                    return;
                }
                tts.speak(t);
            }
        });
        findViewById(R.id.btnAltProvider).setOnClickListener(v -> {
            if (altProviderId == null) return;
            prefs.setDefaultProvider(altProviderId);
            updateProviderLine();
            updateAltProviderButton(false);
            if (lastQuestion != null) submit(lastQuestion);
        });
        findViewById(R.id.btnClear).setOnClickListener(v -> {
            History.clear(this);
            renderHistory();
            cardReply.setVisibility(View.GONE);
        });

        et.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                submit(et.getText().toString());
                return true;
            }
            return false;
        });

        buildChips();
        renderHistory();
        updateProviderLine();

        if (!prefs.hasKey(prefs.defaultProvider())) {
            showReply("أهلًا بيك في «مساعدي». الأوامر السريعة شغالة أوفلاين. "
                    + "عشان أجاوب على أي سؤال، افتح الإعدادات (الترس فوق) وحط مفتاح مزود واحد بس — "
                    + "Gemini أو Groq أو OpenRouter أو Mistral أو Hugging Face.");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateProviderLine();
        maybeCheckUpdates();
    }

    private String currentVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    /** فحص تحديث من GitHub — مرة كل ٦ ساعات، ومن غير أي تنزيل تلقائي. */
    private void maybeCheckUpdates() {
        String cachedTag = prefs.updateTag();
        String cachedUrl = prefs.updateUrl();
        if (!cachedTag.isEmpty() && UpdateCheck.isNewer(cachedTag, currentVersion())) {
            showUpdateBar(cachedTag, cachedUrl);
        } else {
            updateBar.setVisibility(View.GONE);
        }
        long sixHours = 6L * 60L * 60L * 1000L;
        if (System.currentTimeMillis() - prefs.updateCheckedAt() < sixHours) return;
        prefs.setUpdateCheckedAt(System.currentTimeMillis());
        pool.execute(() -> {
            final UpdateCheck.Info info = UpdateCheck.fetch();
            ui.post(() -> {
                if (info == null) return;
                if (UpdateCheck.isNewer(info.tag, currentVersion())) {
                    prefs.setUpdate(info.tag, info.url);
                    showUpdateBar(info.tag, info.url);
                } else {
                    prefs.clearUpdate();
                    updateBar.setVisibility(View.GONE);
                }
            });
        });
    }

    private void showUpdateBar(String tag, final String url) {
        if (url == null || url.isEmpty()) {
            updateBar.setVisibility(View.GONE);
            return;
        }
        TextView text = findViewById(R.id.updateText);
        text.setText("فيه نسخة جديدة " + tag + " من «مساعدي»");
        updateBar.setVisibility(View.VISIBLE);
        View btn = findViewById(R.id.updateBtn);
        btn.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
            } catch (Exception e) {
                Ui.toast(this, "مش قادر أفتح لينك التحميل");
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            aiStart = 0;
            ui.removeCallbacks(aiTicker);
            tts.shutdown();
            speech.destroy();
            pool.shutdownNow();
        } catch (Exception ignored) {
        }
    }

    private void updateProviderLine() {
        Providers.P p = Providers.get(prefs.defaultProvider());
        boolean has = prefs.hasKey(p.id);
        tvProvider.setText(has ? ("المزود: " + p.label) : ("المزود: " + p.label + " — مفيش مفتاح"));
        tvProvider.setTextColor(has ? Ui.color("#12B886") : Ui.color("#E5484D"));
    }

    private void buildChips() {
        chipsBox.removeAllViews();
        String[] chips = {"الكشاف", "مؤقت ١٠ دقايق", "منبه ٧ الصبح", "الطقس", "احسب ٢٥ في ٤", "افتح يوتيوب"};
        for (String c : chips) {
            TextView v = new TextView(this);
            v.setText(c);
            v.setTextSize(12f);
            v.setTextColor(Ui.color("#2D6CDF"));
            v.setBackgroundResource(R.drawable.bg_chip);
            int ph = Ui.dp(this, 12);
            int pv = Ui.dp(this, 8);
            v.setPadding(ph, pv, ph, pv);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            v.setLayoutParams(lp);
            v.setOnClickListener(x -> submit(c));
            chipsBox.addView(v);
        }
    }

    private void renderHistory() {
        historyBox.removeAllViews();
        List<History.Item> items = History.load(this);
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("مفيش أوامر لسه — ابدأ بالمايك.");
            empty.setTextSize(13f);
            empty.setTextColor(Ui.color("#667085"));
            empty.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            historyBox.addView(empty);
            return;
        }
        int n = Math.min(items.size(), 10);
        for (int i = 0; i < n; i++) {
            final History.Item it = items.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_row);
            int pad = Ui.dp(this, 12);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 8);
            row.setLayoutParams(lp);

            TextView q = new TextView(this);
            q.setText("«" + it.q + "»");
            q.setTextSize(13f);
            q.setTextColor(Ui.color("#101828"));
            q.setTypeface(q.getTypeface(), android.graphics.Typeface.BOLD);
            row.addView(q);

            TextView a = new TextView(this);
            a.setText(it.a);
            a.setTextSize(13f);
            a.setTextColor(Ui.color("#667085"));
            a.setMaxLines(3);
            a.setEllipsize(TextUtils.TruncateAt.END);
            a.setPadding(0, Ui.dp(this, 4), 0, 0);
            row.addView(a);

            row.setOnClickListener(v -> {
                et.setText(it.q);
                et.setSelection(et.getText().length());
                showReply(it.a);
            });
            row.setOnLongClickListener(v -> {
                Ui.copy(this, it.a);
                return true;
            });
            historyBox.addView(row);
        }
    }

    private void onMic() {
        if (!speech.available()) {
            setStatus("محرك التعرف الصوتي مش متاح — نزّل تطبيق Google.");
            return;
        }
        if (listening) {
            speech.stop();
            stopListeningUi();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            return;
        }
        tts.stop();
        listening = true;
        mic.setBackgroundResource(R.drawable.bg_mic_active);
        setStatus("بيسمع… اتكلم");
        speech.start();
    }

    private void stopListeningUi() {
        listening = false;
        mic.setBackgroundResource(R.drawable.bg_mic);
        if (status.getText().toString().startsWith("بيسمع")) setStatus("اضغط واتكلم");
    }

    private void submit(String text) {
        final String q = text == null ? "" : text.trim();
        if (q.isEmpty()) {
            setStatus("اكتب أو قول أمر الأول");
            return;
        }
        et.setText("");
        hideKeyboard();
        tts.stop();
        setStatus("بشوف الأمر…");

        lastQuestion = q;
        updateAltProviderButton(false);
        final Commands.Out out = Commands.run(this, q, prefs);

        if (out.needsPermission != null) {
            pendingCommand = q;
            showReply(out.text);
            requestPermissions(new String[]{out.needsPermission}, REQ_CMD_PERM);
            return;
        }
        if (out.openSettings) {
            showReply(out.text);
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        if (out.kind == Commands.KIND_WEATHER) {
            final String city = out.arg;
            setStatus("بجيب الطقس…");
            pool.execute(() -> {
                final String r = Weather.now(city);
                ui.post(() -> finish(q, r));
            });
            return;
        }
        if (out.kind == Commands.KIND_AI) {
            if (!online()) {
                finish(q, "مفيش نت على الجهاز — شغّل الواي فاي أو البيانات وجرب تاني.");
                return;
            }
            setStatus("بيفكر…");
            aiStart = System.currentTimeMillis();
            ui.removeCallbacks(aiTicker);
            ui.postDelayed(aiTicker, 5000);
            pool.execute(() -> {
                AiClient.Reply r = AiClient.ask(prefs, q, progressText ->
                        ui.post(() -> {
                            if (aiStart != 0) setStatus(progressText);
                        }));
                ui.post(() -> {
                    finish(q, r.ok ? r.text : r.error);
                    if (!r.ok) updateAltProviderButton(true);
                });
            });
            return;
        }
        finish(q, out.text);
    }

    private void finish(String q, String reply) {
        aiStart = 0;
        ui.removeCallbacks(aiTicker);
        showReply(reply);
        setStatus("اضغط واتكلم");
        History.add(this, q, reply);
        renderHistory();
        if (prefs.ttsOn()) tts.speak(reply);
    }

    private void showReply(String text) {
        cardReply.setVisibility(View.VISIBLE);
        tvReply.setText(text);
        if (scroller != null) {
            scroller.post(() -> scroller.smoothScrollTo(0, cardReply.getTop()));
        }
    }

    @SuppressWarnings("deprecation")
    private boolean online() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private void updateAltProviderButton(boolean allowShow) {
        TextView btn = findViewById(R.id.btnAltProvider);
        if (!allowShow) {
            btn.setVisibility(View.GONE);
            altProviderId = null;
            return;
        }
        String cur = prefs.defaultProvider();
        String found = null;
        String label = null;
        for (Providers.P p : Providers.ALL) {
            if (!p.id.equals(cur) && prefs.hasKey(p.id)) {
                found = p.id;
                label = p.label;
                break;
            }
        }
        if (found == null) {
            btn.setVisibility(View.GONE);
            altProviderId = null;
            return;
        }
        altProviderId = found;
        btn.setText("جرّب مزود تاني: " + label);
        btn.setVisibility(View.VISIBLE);
    }

    private void setStatus(String s) {
        status.setText(s);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(et.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_AUDIO) {
            if (granted) onMic();
            else setStatus("من غير إذن المايك مش هقدر أسمعك.");
        } else if (requestCode == REQ_CMD_PERM) {
            String cmd = pendingCommand;
            pendingCommand = null;
            if (cmd != null) {
                if (granted) submit(cmd);
                else setStatus("من غير الإذن ده مش هقدر أنفذ الأمر.");
            }
        }
    }
}
