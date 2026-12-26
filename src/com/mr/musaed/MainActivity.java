package com.mr.musaed;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Typeface;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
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
    private TextView tvMerged;
    private TableParser.Table quickTable;
    private String lastPlan = "";
    private LinearLayout replyTable;
    private TextView btnMode;
    private Runnable pendingSave = null;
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
        replyTable = findViewById(R.id.replyTable);
        historyBox = findViewById(R.id.historyBox);
        chipsBox = null; // الأوامر الجاهزة بقت الاختصارات الأربعة
        updateBar = findViewById(R.id.updateBar);
        tvMerged = findViewById(R.id.tvMerged);
        btnMode = findViewById(R.id.btnMode);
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
        findViewById(R.id.btnIcons).setOnClickListener(v ->
                startActivity(new Intent(this, IconStudioActivity.class)));
        findViewById(R.id.btnDesign).setOnClickListener(v ->
                startActivity(new Intent(this, DesignActivity.class)));
        // أيقونة الإعدادات: خط رفيع بلون هادي، مش دايرة رمادية تقيلة
        try {
            android.widget.ImageButton gear = findViewById(R.id.btnSettings);
            android.graphics.drawable.Drawable gd = gear.getDrawable();
            if (gd != null) gd.setColorFilter(Ui.color("#667085"), android.graphics.PorterDuff.Mode.SRC_IN);
        } catch (Exception ignored) {
        }
        wireShortcuts();
        wireNav();
        applyInsets();
        updateFilesCount();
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
        btnMode.setOnClickListener(v -> {
            if (!Ensemble.available(prefs)) {
                Ui.toast(this, "الدمج محتاج مفتاحين على الأقل — ضيف مفتاح تاني من الإعدادات");
                return;
            }
            prefs.setEnsembleOn(!prefs.ensembleOn());
            updateModeChip();
            Ui.toast(this, prefs.ensembleOn() ? "وضع الدمج شغال" : "وضع سريع (مزود واحد)");
        });
        findViewById(R.id.btnSaveFile).setOnClickListener(v -> {
            if (quickTable != null) {
                doSave("Excel (xlsx)", tvReply.getText().toString(), quickTable);
            } else {
                saveReplyAsFile();
            }
        });
        findViewById(R.id.btnSaveFile).setOnLongClickListener(v -> {
            saveReplyAsFile();
            return true;
        });
        findViewById(R.id.btnSaveCode).setOnClickListener(v -> saveReplyCode());
        findViewById(R.id.btnProject).setOnClickListener(v -> exportProject(tvReply.getText().toString()));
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
        updateFilesCount();
        updateHomeCards();
        maybeCheckUpdates();
        if (Sync.isLinked(prefs) && System.currentTimeMillis() - prefs.syncAt() > 20000L) {
            new Thread(() -> {
                final String r = Sync.pull(this, prefs);
                runOnUiThread(() -> {
                    if (r.startsWith("متزامن")) {
                        updateProviderLine();
                        renderHistory();
                    }
                });
            }).start();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (Sync.isLinked(prefs)) {
            new Thread(() -> Sync.push(this, prefs)).start();
        }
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
        tvProvider.setTextColor(has ? Ui.color("#98A2B3") : Ui.color("#E5484D"));
        updateModeChip();
    }

    private void updateModeChip() {
        boolean on = prefs.ensembleOn() && Ensemble.available(prefs);
        btnMode.setText(on ? "مدموج" : "سريع");
        btnMode.setTextColor(on ? Ui.color("#12B886") : Ui.color("#667085"));
    }

    private void buildChips() {
        if (chipsBox == null) return;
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

    /** الاختصارات الأربعة: تنفيذ مباشر للكشاف والطقس، وقالب جاهز للمؤقت والمنبه. */
    private void wireShortcuts() {
        View flash = findViewById(R.id.btnScFlash);
        if (flash != null) flash.setOnClickListener(v -> submit("الكشاف"));
        View weather = findViewById(R.id.btnScWeather);
        if (weather != null) weather.setOnClickListener(v -> submit("الطقس"));
        View timer = findViewById(R.id.btnScTimer);
        if (timer != null) timer.setOnClickListener(v -> {
            et.setText("مؤقت ١٠ دقايق");
            et.setSelection(et.getText().length());
            et.requestFocus();
        });
        View alarm = findViewById(R.id.btnScAlarm);
        if (alarm != null) alarm.setOnClickListener(v -> {
            et.setText("منبه ٧ الصبح");
            et.setSelection(et.getText().length());
            et.requestFocus();
        });
    }

    /** شريط الحالة وشريط الإيماءات: الليبلات تفضل ظاهرة فوق حرف الشاشة. */
    private void applyInsets() {
        final View root = findViewById(R.id.root);
        if (root == null) return;
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop();
            int bottom = ins.getSystemWindowInsetBottom();
            if (v.getPaddingTop() != top) v.setPadding(0, top, 0, 0);
            View nav = findViewById(R.id.bottomNav);
            if (nav != null) {
                int base = Ui.dp(this, 68);
                int pad = Ui.dp(this, 6);
                android.view.ViewGroup.LayoutParams lp = nav.getLayoutParams();
                if (lp != null && lp.height != base + bottom + pad) {
                    lp.height = base + bottom + pad;
                    nav.setLayoutParams(lp);
                }
                if (nav.getPaddingBottom() != bottom + pad) nav.setPadding(0, 0, 0, bottom + pad);
            }
            return ins;
        });
        root.requestApplyInsets();
    }

    private void wireNav() {
        View.OnClickListener toSites = v -> startActivity(new Intent(this, SitesActivity.class));
        View.OnClickListener toAgents = v -> startActivity(new Intent(this, AgentsActivity.class));
        View.OnClickListener toFiles = v -> startActivity(new Intent(this, FilesActivity.class));
        View home = findViewById(R.id.navHome);
        View chat = findViewById(R.id.navChat);
        View sites = findViewById(R.id.navSites);
        View agents = findViewById(R.id.navAgents);
        View files = findViewById(R.id.navFiles);
        if (home != null) home.setOnClickListener(v -> {
            setNavActive(0);
            scrollTop();
        });
        if (chat != null) chat.setOnClickListener(v -> {
            setNavActive(1);
            scrollToChat();
        });
        if (sites != null) sites.setOnClickListener(toSites);
        if (agents != null) agents.setOnClickListener(toAgents);
        if (files != null) files.setOnClickListener(toFiles);
        View openFiles = findViewById(R.id.btnOpenFiles);
        if (openFiles != null) openFiles.setOnClickListener(toFiles);
        View lastChatCard = findViewById(R.id.cardLastChat);
        if (lastChatCard != null) lastChatCard.setOnClickListener(v -> {
            setNavActive(1);
            scrollToChat();
        });
        setNavActive(0);
    }

    private void setNavActive(int idx) {
        int[] icons = {R.id.navHomeIcon, R.id.navChatIcon, R.id.navSitesIcon,
                R.id.navAgentsIcon, R.id.navFilesIcon};
        int[] labels = {R.id.navHomeText, R.id.navChatText, R.id.navSitesText,
                R.id.navAgentsText, R.id.navFilesText};
        int active = Ui.color("#2D6CDF");
        int idle = Ui.color("#98A2B3");
        for (int i = 0; i < icons.length; i++) {
            android.widget.ImageView ic = findViewById(icons[i]);
            TextView tv = findViewById(labels[i]);
            if (ic != null) {
                ic.setColorFilter(i == idx ? active : idle,
                        android.graphics.PorterDuff.Mode.SRC_IN);
                ic.setAlpha(1f);
            }
            if (tv != null) tv.setTextColor(i == idx ? active : idle);
        }
    }

    private void scrollTop() {
        try {
            findViewById(R.id.scroller).post(() -> {
                android.view.View sc = findViewById(R.id.scroller);
                if (sc instanceof android.widget.ScrollView) ((android.widget.ScrollView) sc).smoothScrollTo(0, 0);
            });
        } catch (Exception ignored) {
        }
    }

    private void scrollToChat() {
        try {
            final View card = findViewById(R.id.cardReply);
            final View sc = findViewById(R.id.scroller);
            if (card == null || !(sc instanceof android.widget.ScrollView)) return;
            sc.post(() -> ((android.widget.ScrollView) sc).smoothScrollTo(0, Math.max(0, card.getTop() - Ui.dp(this, 12))));
        } catch (Exception ignored) {
        }
    }

    private void updateHomeCards() {
        try {
            java.util.List<History.Item> hist = History.load(this);
            View chatCard = findViewById(R.id.cardLastChat);
            if (chatCard != null) {
                if (hist.isEmpty()) {
                    chatCard.setVisibility(View.GONE);
                } else {
                    History.Item it = hist.get(0);
                    chatCard.setVisibility(View.VISIBLE);
                    TextView q = findViewById(R.id.tvLastQ);
                    TextView a = findViewById(R.id.tvLastA);
                    if (q != null) q.setText(it.q == null ? "" : it.q);
                    if (a != null) a.setText(Md.plain(it.a == null ? "" : it.a));
                }
            }

            View fileCard = findViewById(R.id.cardLastFile);
            if (fileCard != null) {
                java.util.List<Library.Item> files = Library.list(this);
                if (files.isEmpty()) {
                    fileCard.setVisibility(View.GONE);
                } else {
                    Library.Item f = files.get(0);
                    fileCard.setVisibility(View.VISIBLE);
                    TextView n = findViewById(R.id.tvLastFile);
                    TextView m = findViewById(R.id.tvLastFileMeta);
                    if (n != null) n.setText(f.name);
                    if (m != null) {
                        m.setText(Library.humanSize(f.size) + " · "
                                + new java.text.SimpleDateFormat("d MMM · h:mm a", new java.util.Locale("ar"))
                                .format(new java.util.Date(f.ts)));
                    }
                }
            }

            View holCard = findViewById(R.id.cardHoliday);
            if (holCard != null) {
                Holidays.Item hol = Holidays.next();
                if (hol == null) {
                    holCard.setVisibility(View.GONE);
                } else {
                    holCard.setVisibility(View.VISIBLE);
                    TextView n = findViewById(R.id.tvHolidayName);
                    TextView w = findViewById(R.id.tvHolidayWhen);
                    if (n != null) n.setText(hol.name);
                    if (w != null) w.setText(Holidays.when(hol));
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void updateFilesCount() {
        // عدد الملفات بقى في تبويب «ملفاتي» نفسه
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
            if (Design.wantsDesign(q)) {
                Intent di = new Intent(this, DesignActivity.class);
                di.putExtra("prompt", q);
                startActivity(di);
                finish(q, "فتحت استوديو التصميم: اختار القالب، عدّل النص، ودوس «اعمل التصميم».");
                return;
            }
            if (ImageGen.wantsImage(q)) {
                setStatus("بصمم الصورة… ممكن تاخد لحد ٣٠ ثانية");
                final String prompt = ImageGen.promptFor(q);
                pool.execute(() -> {
                    final ImageGen.Result ir = ImageGen.generate(prompt, 768, 768);
                    ui.post(() -> {
                        setStatus("اضغط واتكلم");
                        if (!ir.ok) {
                            finish(q, ir.error);
                            return;
                        }
                        String path = ImageGen.saveTemp(this, ir.image);
                        if (path == null) {
                            finish(q, "اتولدت الصورة بس مش قادر أحفظها مؤقتًا.");
                            return;
                        }
                        History.add(this, q, "[صورة] " + q);
                        renderHistory();
                        finish(q, "الصورة جاهزة — فتحتها في أدوات الصور: تقدر تكتب عليها نص، تغيّر المقاس، أو تحفظها.");
                        Intent it = new Intent(this, ImageToolsActivity.class);
                        it.putExtra("image_path", path);
                        startActivity(it);
                    });
                });
                return;
            }
            final boolean artifactReq = Ensemble.isArtifactRequest(q);
            final boolean clarify = !artifactReq && AiClient.needsClarification(q);
            final boolean useEnsemble = (prefs.ensembleOn() && Ensemble.available(prefs))
                    || (artifactReq && Ensemble.available(prefs));
            setStatus(useEnsemble ? "الفريق شغال: مواصفات ← تنفيذ ← فحص" : "بيفكر…");
            aiStart = System.currentTimeMillis();
            ui.removeCallbacks(aiTicker);
            ui.postDelayed(aiTicker, 5000);
            pool.execute(() -> {
                AiClient.Progress cb = progressText -> ui.post(() -> {
                    if (aiStart != 0) setStatus(progressText);
                });
                if (clarify) {
                    final AiClient.Reply r = AiClient.ask(prefs,
                            q + "\n\n(لو الطلب مش واضح، اسأل سؤال توضيح واحد قصير بدل ما تخمّن.)", cb);
                    ui.post(() -> {
                        if (r.ok) finish(q, r.text);
                        else {
                            finish(q, r.error);
                            updateAltProviderButton(true);
                        }
                    });
                    return;
                }
                if (useEnsemble) {
                    final Ensemble.Result er = Ensemble.run(prefs, q, cb);
                    ui.post(() -> {
                        if (er.ok) {
                            lastPlan = er.plan == null ? "" : er.plan;
                            String note = er.merged ? ("فريق: " + joinLabels(er.used) + " — تخطيط ← تنفيذ ← مراجعة") : null;
                            finish(q, er.text, note);
                        } else {
                            finish(q, er.error);
                            updateAltProviderButton(true);
                        }
                    });
                } else {
                    final AiClient.Reply r = AiClient.ask(prefs, q, cb);
                    ui.post(() -> {
                        if (r.ok) finish(q, r.text);
                        else {
                            finish(q, r.error);
                            updateAltProviderButton(true);
                        }
                    });
                }
            });
            return;
        }
        finish(q, out.text);
    }

    private void finish(String q, String reply) {
        finish(q, reply, null);
    }

    private void finish(String q, String reply, String mergedNote) {
        aiStart = 0;
        ui.removeCallbacks(aiTicker);
        showReply(reply);
        if (mergedNote == null) {
            tvMerged.setVisibility(View.GONE);
        } else {
            tvMerged.setText(mergedNote);
            tvMerged.setVisibility(View.VISIBLE);
        }
        setStatus("اضغط واتكلم");
        History.add(this, q, reply);
        renderHistory();
        if (prefs.ttsOn()) tts.speak(reply);
    }

    private static String joinLabels(List<String> labels) {
        StringBuilder sb = new StringBuilder();
        for (String l : labels) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(l);
        }
        return sb.toString();
    }

    // ---------- حفظ الردود كملفات ----------

    private static class Out {
        String name;
        String mime;
        byte[] data;
    }

    private void saveReplyAsFile() {
        final String text = tvReply.getText().toString();
        if (text.trim().isEmpty()) {
            Ui.toast(this, "مفيش رد أحفظه");
            return;
        }
        final TableParser.Table table = TableParser.detect(text);
        final List<String> labels = new ArrayList<>();
        if (table != null) {
            labels.add("Excel (xlsx)");
            labels.add("CSV");
            labels.add("Word (docx)");
        }
        labels.add("PDF");
        labels.add("TXT");
        Ui.choose(this, table != null ? "احفظ الجدول كملف" : "احفظ الرد كملف", labels, which -> {
            String choice = labels.get(which);
            doSave(choice, text, table);
        });
    }

    private void doSave(final String choice, final String text, final TableParser.Table table) {
        if (Exports.needsLegacyPermission()
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = () -> doSave(choice, text, table);
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 103);
            return;
        }
        try {
            Out o = buildExport(choice, text, table);
            Exports.Saved saved = Exports.saveBytes(this, o.name, o.mime, o.data);
            Ui.toast(this, "اتحفظ في التنزيلات: " + saved.name);
            offerShare(o.name, o.data, o.mime);
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أحفظ: " + e.getClass().getSimpleName());
        }
    }

    private Out buildExport(String choice, String text, TableParser.Table table) throws Exception {
        Out o = new Out();
        TableParser.Table t = table != null ? table : TableParser.fromText(text);
        Sheet.apply(t, lastPlan);
        if (choice.startsWith("Excel")) {
            o.name = Exports.safeName("musaed-table", "xlsx");
            o.mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            o.data = XlsxWriter.build(t);
        } else if (choice.equals("CSV")) {
            o.name = Exports.safeName("musaed-table", "csv");
            o.mime = "text/csv";
            o.data = Exports.csvBytes(t);
        } else if (choice.startsWith("Word")) {
            o.name = Exports.safeName("musaed-doc", "docx");
            o.mime = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            o.data = DocxWriter.build("مساعدي", text, t);
        } else if (choice.equals("PDF")) {
            o.name = Exports.safeName("musaed-doc", "pdf");
            o.mime = "application/pdf";
            TableParser.Table real = TableParser.detect(text);
            o.data = real != null
                    ? Exports.pdfTableBytes("مساعدي", real)
                    : Exports.pdfBytes("مساعدي", text);
        } else {
            o.name = Exports.safeName("musaed-doc", "txt");
            o.mime = "text/plain";
            o.data = text.getBytes("UTF-8");
        }
        return o;
    }

    private void saveReplyCode() {
        final String text = tvReply.getText().toString();
        CodeBlocks.Block b = CodeBlocks.best(text);
        if (b == null) {
            Ui.toast(this, "مفيش كود في الرد");
            return;
        }
        if (Exports.needsLegacyPermission()
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = this::saveReplyCode;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 103);
            return;
        }
        try {
            String name = Exports.safeName("musaed-code", b.ext);
            byte[] data = b.code.getBytes("UTF-8");
            Exports.Saved saved = Exports.saveBytes(this, name, Exports.mimeFor(name), data);
            Ui.toast(this, "اتحفظ الكود: " + saved.name);
            offerShare(name, data, Exports.mimeFor(name));
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أحفظ الكود");
        }
    }

    private void exportProject(final String replyText) {
        if (CodeBlocks.extract(replyText).isEmpty()) {
            Ui.toast(this, "مفيش كود في الرد ده — اسألني أكتب مشروع الأول");
            return;
        }
        if (Exports.needsLegacyPermission()
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = () -> exportProject(replyText);
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 103);
            return;
        }
        try {
            CodeProject.Result r = CodeProject.build(replyText);
            String name = Exports.safeName("musaed-project", "zip");
            Exports.Saved saved = Exports.saveBytes(this, name, "application/zip", r.zip);
            Ui.toast(this, "اتحفظ المشروع (" + r.files.size() + " ملف) في التنزيلات");
            offerShare(name, r.zip, "application/zip");
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أصدّر المشروع");
        }
    }

    private void offerShare(final String name, final byte[] data, final String mime) {
        Ui.confirm(this, "اتحفظ في التنزيلات: " + name, "مشاركة", () -> {
            try {
                android.net.Uri u = Exports.stageForShare(this, name, data);
                Exports.share(this, u, mime, "ملف من مساعدي");
            } catch (Exception e) {
                Ui.toast(this, "مش قادر أشارك الملف");
            }
        }, null);
    }

    private void showReply(String text) {
        cardReply.setVisibility(View.VISIBLE);
        renderReply(text);
        boolean hasCode = !CodeBlocks.extract(text).isEmpty();
        quickTable = TableParser.detect(text);
        TextView saveBtn = findViewById(R.id.btnSaveFile);
        saveBtn.setText(quickTable != null ? "احفظ Excel" : "احفظ كملف");
        findViewById(R.id.btnSaveCode).setVisibility(hasCode ? View.VISIBLE : View.GONE);
        findViewById(R.id.btnProject).setVisibility(hasCode ? View.VISIBLE : View.GONE);
        if (scroller != null) {
            scroller.post(() -> scroller.smoothScrollTo(0, cardReply.getTop()));
        }
    }

    /** يعرض الرد: النص عادي، والجدول بيتحول لجدول حقيقي من اليمين للشمال. */
    private void renderReply(String text) {
        if (replyTable != null) replyTable.removeAllViews();
        TableParser.Table t = TableParser.detect(text);
        int[] range = t != null ? TableParser.range(text) : null;
        if (t == null || range == null) {
            tvReply.setText(text);
            tvReply.setVisibility(View.VISIBLE);
            return;
        }
        String[] lines = text.split("\n", -1);
        StringBuilder before = new StringBuilder();
        for (int i = 0; i < range[0]; i++) before.append(lines[i]).append('\n');
        StringBuilder after = new StringBuilder();
        for (int i = range[1]; i < lines.length; i++) after.append(lines[i]).append('\n');
        String pre = before.toString().trim();
        if (pre.isEmpty()) {
            tvReply.setVisibility(View.GONE);
        } else {
            tvReply.setVisibility(View.VISIBLE);
            tvReply.setText(pre);
        }
        if (replyTable != null) {
            replyTable.addView(buildTable(t));
            String post = after.toString().trim();
            if (!post.isEmpty()) {
                TextView tail = new TextView(this);
                tail.setText(post);
                tail.setTextSize(14.5f);
                tail.setTextColor(Ui.color("#344054"));
                tail.setPadding(0, Ui.dp(this, 10), 0, 0);
                replyTable.addView(tail);
            }
        }
    }

    /** جدول بسيط: صف عنوان ملون + صفوف بحدود، RTL، وعدد صفوف محدود عشان الأداء. */
    private View buildTable(TableParser.Table t) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ui.roundStroke(0xFFFFFFFF, 12f, 0xFFD6DEEB, this));
        int cols = Math.max(1, t.cols());
        int maxRows = Math.min(t.totalRows(), 40);

        box.addView(tableRow(t.headers, cols, true));
        for (int r = 0; r < maxRows; r++) {
            List<String> row = new ArrayList<>();
            for (int c = 0; c < cols; c++) row.add(t.cell(r, c));
            box.addView(tableRow(row, cols, false));
        }
        if (t.totalRows() > maxRows) {
            TextView more = new TextView(this);
            more.setText("… و" + (t.totalRows() - maxRows) + " صف كمان في الملف");
            more.setTextSize(11f);
            more.setTextColor(Ui.color("#667085"));
            more.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
            box.addView(more);
        }
        return box;
    }

    private View tableRow(List<String> cells, int cols, boolean header) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (int c = 0; c < cols; c++) {
            TextView cell = new TextView(this);
            cell.setText(c < cells.size() && cells.get(c) != null ? cells.get(c) : "");
            cell.setTextSize(header ? 11.5f : 11f);
            cell.setTextColor(Ui.color(header ? "#1D2939" : "#344054"));
            if (header) cell.setTypeface(Typeface.DEFAULT_BOLD);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(Ui.dp(this, 4), Ui.dp(this, 7), Ui.dp(this, 4), Ui.dp(this, 7));
            cell.setBackgroundColor(header ? 0xFFE8EEFC : 0xFFFFFFFF);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            cell.setLayoutParams(lp);
            row.addView(cell);
        }
        View divider = new View(this);
        divider.setBackgroundColor(0xFFD6DEEB);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(row);
        wrap.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.6f))));
        return wrap;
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
        } else if (requestCode == 103) {
            Runnable r = pendingSave;
            pendingSave = null;
            if (granted && r != null) r.run();
            else if (!granted) setStatus("من غير إذن التخزين مش هقدر أحفظ في التنزيلات.");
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
