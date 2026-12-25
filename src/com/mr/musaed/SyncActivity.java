package com.mr.musaed;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ربط التطبيق بالمتصفح: تسجيل دخول GitHub مرة واحدة + رمز ربط + مزامنة مشفرة. */
public class SyncActivity extends Activity {

    private Prefs prefs;
    private LinearLayout content;
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private GitHubSync.Device device;
    private String status = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        setContentView(build());
        render();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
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
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView button(String text, int color, View.OnClickListener l) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(13f);
        b.setTextColor(color);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.round(color == Ui.color("#E5484D") ? 0xFFFDECEC : 0xFFE7EEFC, 14f, this));
        int ph = Ui.dp(this, 14);
        int pv = Ui.dp(this, 10);
        b.setPadding(ph, pv, ph, pv);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        lp.setMarginEnd(Ui.dp(this, 8));
        b.setLayoutParams(lp);
        return b;
    }

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#F4F6FB"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        int ph = Ui.dp(this, 12);
        header.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        TextView back = tv("رجوع", 14f, Ui.color("#2D6CDF"), false);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        header.addView(back);
        TextView title = tv("ربط المتصفح", 18f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 8));
        title.setLayoutParams(tlp);
        header.addView(title);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        content.setPadding(p, p, p, Ui.dp(this, 30));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }

    private void render() {
        content.removeAllViews();
        if (prefs.syncToken().isEmpty()) {
            content.addView(tv("اربط التطبيق بالمتصفح", 16f, Ui.color("#101828"), true));
            content.addView(tv("هتسجل دخول GitHub مرة واحدة، والتطبيق هيعمل ملف خاص (private) "
                    + "اسمه musaed-sync في حسابك. الملف مشفر بمفتاح خاص بيك، والمفاتيح والإعدادات "
                    + "والمحادثات بتتزامن بين الموبايل والمتصفح في الاتجاهين.", 12.5f, Ui.color("#667085"), false));

            LinearLayout c = card();
            c.addView(tv("١) اضغط «ابدأ الربط» هيطلعلك كود.", 13f, Ui.color("#101828"), false));
            c.addView(tv("٢) افتح github.com/login/device وأدخل الكود.", 13f, Ui.color("#101828"), false));
            c.addView(tv("٣) وافق، وبعدها هيطلعلك «رمز الربط» — انسخه والصقه في صفحة المتصفح.", 13f, Ui.color("#101828"), false));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(button("ابدأ الربط", Ui.color("#2D6CDF"), v -> startDevice()));
            c.addView(row);

            if (device != null) {
                TextView code = tv(device.userCode, 26f, Ui.color("#2D6CDF"), true);
                code.setPadding(0, Ui.dp(this, 12), 0, 0);
                code.setTextIsSelectable(true);
                c.addView(code);
                c.addView(button("افتح github.com/login/device", Ui.color("#2D6CDF"), v -> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(device.verification)));
                    } catch (Exception ignored) {
                    }
                }));
                c.addView(tv("مستني الموافقة…", 12f, Ui.color("#667085"), false));
            }
            if (!status.isEmpty()) {
                TextView s = tv(status, 12f, Ui.color("#12B886"), false);
                s.setPadding(0, Ui.dp(this, 10), 0, 0);
                c.addView(s);
            }
            content.addView(c);

            LinearLayout c2 = card();
            c2.addView(tv("عندك رمز ربط من المتصفح؟", 14f, Ui.color("#101828"), true));
            final EditText paste = new EditText(this);
            paste.setHint("الصق رمز الربط MSD1.… هنا");
            paste.setTextSize(12f);
            paste.setInputType(InputType.TYPE_CLASS_TEXT);
            paste.setBackgroundResource(R.drawable.bg_field);
            int ip = Ui.dp(this, 12);
            paste.setPadding(ip, ip, ip, ip);
            paste.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            c2.addView(paste);
            c2.addView(button("ربط بالرمز", Ui.color("#2D6CDF"), v -> {
                if (Sync.link(prefs, paste.getText().toString())) {
                    Ui.toast(this, "اتربط ✓");
                    doPull();
                    render();
                } else {
                    Ui.toast(this, "الرمز مش صحيح");
                }
            }));
            content.addView(c2);
            return;
        }

        // مربوط
        LinearLayout c = card();
        c.addView(tv("مربوط بحساب " + prefs.syncOwner(), 15f, Ui.color("#12B886"), true));
        String at = prefs.syncAt() > 0
                ? new SimpleDateFormat("d MMM yyyy — h:mm a", new Locale("ar", "EG"))
                .format(new Date(prefs.syncAt()))
                : "لسه";
        c.addView(tv("آخر مزامنة: " + at, 12.5f, Ui.color("#667085"), false));
        content.addView(c);

        LinearLayout c2 = card();
        c2.addView(tv("رمز الربط للمتصفح", 14f, Ui.color("#101828"), true));
        c2.addView(tv("انسخه والصقه مرة واحدة في صفحة المتصفح (الإعدادات ← الربط). "
                + "الرمز ده فيه صلاحية الوصول لملف المزامنة — متبعتوش لحد.", 11.5f, Ui.color("#667085"), false));
        final String code = Sync.pairingCode(prefs);
        TextView codeView = tv(code, 10.5f, Ui.color("#101828"), false);
        codeView.setTypeface(Typeface.MONOSPACE);
        codeView.setTextIsSelectable(true);
        codeView.setPadding(0, Ui.dp(this, 8), 0, 0);
        c2.addView(codeView);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(button("نسخ", Ui.color("#2D6CDF"), v -> Ui.copy(this, code)));
        row.addView(button("مشاركة", Ui.color("#2D6CDF"), v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, code);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(Intent.createChooser(i, "مشاركة رمز الربط"));
        }));
        c2.addView(row);
        content.addView(c2);

        LinearLayout c3 = card();
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.addView(button("مزامنة الآن", Ui.color("#2D6CDF"), v -> {
            status = "بزامن…";
            render();
            pool.execute(() -> {
                String r1 = Sync.pull(this, prefs);
                String r2 = Sync.push(this, prefs);
                ui.post(() -> {
                    status = r1 + " / " + r2;
                    Ui.toast(this, status);
                    render();
                });
            });
        }));
        row3.addView(button("فصل الربط", Ui.color("#E5484D"), v -> {
            Sync.unlink(prefs);
            Ui.toast(this, "اتفصل — البيانات المحلية زي ما هي");
            render();
        }));
        c3.addView(row3);
        if (!status.isEmpty()) {
            c3.addView(tv(status, 12f, Ui.color("#667085"), false));
        }
        content.addView(c3);
    }

    private void startDevice() {
        status = "بجهز كود الربط…";
        render();
        pool.execute(() -> {
            final GitHubSync.Device d = GitHubSync.startDeviceFlow();
            ui.post(() -> {
                if (d == null) {
                    status = "مش قادر أبدأ الربط — تأكد من النت";
                    render();
                    return;
                }
                device = d;
                status = "";
                render();
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(d.verification)));
                } catch (Exception ignored) {
                }
                poll(0);
            });
        });
    }

    private void poll(final int tries) {
        if (device == null || tries > 120) return;
        ui.postDelayed(() -> pool.execute(() -> {
            final String token = GitHubSync.pollToken(device.deviceCode);
            ui.post(() -> {
                if (token == null) {
                    poll(tries + 1);
                    return;
                }
                if ("EXPIRED".equals(token) || "ERROR".equals(token)) {
                    status = "الكود انتهت صلاحيته — اضغط «ابدأ الربط» تاني";
                    device = null;
                    render();
                    return;
                }
                finishLink(token);
            });
        }), Math.max(5, device.interval) * 1000L);
    }

    private void finishLink(final String token) {
        status = "تم الدخول — بجهز ملف المزامنة…";
        render();
        pool.execute(() -> {
            final String login = GitHubSync.loginWith(token);
            if (login == null) {
                ui.post(() -> {
                    status = "مش قادر أقرا حساب GitHub";
                    render();
                });
                return;
            }
            GitHubSync.ensureRepo(token, login);
            final String key = newSyncKey();
            prefs.setSync(token, login, key);
            String push = Sync.push(this, prefs);
            ui.post(() -> {
                device = null;
                status = "اتربط ✓ " + push;
                Ui.toast(this, "اتربط بحساب " + login);
                render();
            });
        });
    }

    private static String newSyncKey() {
        byte[] k = new byte[32];
        new java.security.SecureRandom().nextBytes(k);
        return android.util.Base64.encodeToString(k, android.util.Base64.NO_WRAP);
    }

    private void doPull() {
        pool.execute(() -> {
            final String r = Sync.pull(this, prefs);
            ui.post(() -> {
                status = r;
                Ui.toast(this, r);
            });
        });
    }
}
