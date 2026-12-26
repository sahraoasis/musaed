package com.mr.musaed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** شاشة الوكلاء: كل وكيل بدوره وتعليماته ومزوده ومحادثته. */
public class AgentsActivity extends Activity {

    private Prefs prefs;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        setContentView(build());
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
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
        TextView title = tv("الوكلاء", 20f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        header.addView(row);

        TextView sub = tv("كل وكيل له دور وتعليمات ومزود ومحادثة خاصة، وناتج شغله بيتحفظ في «ملفاتي» تلقائيًا.",
                12f, Ui.color("#667085"), false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(sub);

        TextView warn = tv("مهم: الوكيل بيشتغل والتطبيق مفتوح. أندرويد بيأخّر أي شغل في الخلفية، "
                + "فمفيش تشغيل لوحده والموبايل مقفول.", 11.5f, Ui.color("#B54708"), false);
        warn.setBackground(Ui.round(0xFFFFFAEB, 12f, this));
        warn.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = Ui.dp(this, 8);
        warn.setLayoutParams(wlp);
        header.addView(warn);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 12));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setBackgroundColor(Ui.color("#FFFFFF"));
        footer.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 14));
        TextView add = tv("+ أضف وكيل", 14f, 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.round(0xFF2D6CDF, 16f, this));
        add.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        add.setOnClickListener(v -> edit(null));
        footer.addView(add, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(footer);
        return root;
    }

    private void render() {
        list.removeAllViews();
        list.addView(distributeCard());
        List<Agents.Agent> all = Agents.all(this);
        for (final Agents.Agent a : all) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Ui.round(0xFFFFFFFF, 16f, this));
            card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = Ui.dp(this, 8);
            card.setLayoutParams(clp);

            TextView avatar = tv(a.emoji == null || a.emoji.isEmpty() ? "🤖" : a.emoji, 22f,
                    0xFFFFFFFF, false);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(Ui.round(0xFFE7EEFC, 24f, this));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 46), Ui.dp(this, 46));
            alp.setMarginEnd(Ui.dp(this, 10));
            avatar.setLayoutParams(alp);
            card.addView(avatar);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            mid.addView(tv(a.name, 14.5f, Ui.color("#101828"), true));
            mid.addView(tv(a.role, 11.5f, Ui.color("#667085"), false));

            List<Agents.Msg> hist = Agents.history(this, a.id);
            String last = hist.isEmpty() ? "لسه مفيش شغل — افتحه وابعت أول مهمة"
                    : (hist.get(hist.size() - 1).user ? "أنت: " : "الوكيل: ")
                    + hist.get(hist.size() - 1).text.replace("\n", " ");
            TextView snippet = tv(last, 11.5f, Ui.color("#98A2B3"), false);
            snippet.setMaxLines(1);
            snippet.setPadding(0, Ui.dp(this, 4), 0, 0);
            mid.addView(snippet);
            TextView meta = tv(Agents.providerLabel(a.provider) + " · " + hist.size() + " رسالة",
                    11f, Ui.color("#667085"), false);
            meta.setPadding(0, Ui.dp(this, 2), 0, 0);
            mid.addView(meta);
            card.addView(mid);

            TextView open = tv("فتح", 12f, Ui.color("#2D6CDF"), true);
            open.setGravity(Gravity.CENTER);
            open.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
            open.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            open.setOnClickListener(v -> {
                Intent i = new Intent(this, AgentChatActivity.class);
                i.putExtra("agent_id", a.id);
                startActivity(i);
            });
            card.addView(open);

            card.setOnLongClickListener(v -> {
                showActions(a);
                return true;
            });
            list.addView(card);
        }
    }

    /** كارت «وزّع المهام» في أعلى الشاشة. */
    private View distributeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.round(0xFFE7EEFC, 16f, this));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(this, 10);
        card.setLayoutParams(clp);

        card.addView(tv("وزّع المهام على الفريق", 15f, Ui.color("#1E4FA8"), true));
        TextView sub = tv("اكتب طلب واحد، والتطبيق يقسّمه على الوكلاء المناسبين، "
                + "كل ناتج بيتحفظ في «ملفاتي» وفي الآخر ملخص واحد.", 11.5f, Ui.color("#2D6CDF"), false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        card.addView(sub);

        TextView go = tv("قسّم ونفّذ", 13f, 0xFFFFFFFF, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.round(0xFF2D6CDF, 14f, this));
        go.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        go.setOnClickListener(v -> distributeDialog());
        card.addView(go);
        return card;
    }

    private void distributeDialog() {
        final EditText e = new EditText(this);
        e.setHint("مثال: جهز حملة عرض نهاية السنة لمقهى — تكاليف وبوست");
        e.setTextSize(14f);
        e.setTextColor(Ui.color("#101828"));
        e.setHintTextColor(Ui.color("#98A2B3"));
        e.setBackground(Ui.round(0xFFF4F6FB, 12f, this));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout wrap = new LinearLayout(this);
        wrap.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 16);
        wrap.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));
        wrap.addView(e);

        new AlertDialog.Builder(this)
                .setTitle("توزيع مهمة")
                .setView(wrap)
                .setPositiveButton("وزّع", (d, w) -> {
                    String req = e.getText().toString().trim();
                    if (req.isEmpty()) {
                        Ui.toast(this, "اكتب الطلب الأول");
                        return;
                    }
                    runDistribute(req);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void runDistribute(final String request) {
        final TextView status = tv("بوزّع المهام…", 13f, Ui.color("#101828"), false);
        status.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));
        final AlertDialog progress = new AlertDialog.Builder(this)
                .setTitle("شغال")
                .setView(status)
                .setCancelable(false)
                .show();
        new Thread(() -> {
            Agents.DistResult res = Agents.distribute(this, prefs, Agents.all(this), request,
                    msg -> runOnUiThread(() -> status.setText(msg)));
            runOnUiThread(() -> {
                try {
                    progress.dismiss();
                } catch (Exception ignored) {
                }
                render();
                showDistResult(request, res);
            });
        }).start();
    }

    private void showDistResult(String request, Agents.DistResult res) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 16);
        box.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));

        int okCount = 0;
        for (Agents.Run r : res.runs) if (r.ok) okCount++;
        box.addView(tv("نجح " + okCount + " من " + res.runs.size(), 13f, Ui.color("#101828"), true));
        for (Agents.Run r : res.runs) {
            String name = r.agent == null ? "وكيل" : r.agent.name;
            TextView line = tv((r.ok ? "✓ " : "✗ ") + name + " — "
                            + (r.ok ? (r.saved.isEmpty() ? "تم" : r.saved) : r.error),
                    12f, r.ok ? Ui.color("#0F5132") : Ui.color("#B42318"), false);
            line.setPadding(0, Ui.dp(this, 6), 0, 0);
            box.addView(line);
        }
        if (!res.planError.isEmpty()) {
            TextView pe = tv("التوزيع الآلي فشل (" + res.planError + ") — اشتغلت على وكيل واحد مناسب.",
                    11.5f, Ui.color("#B54708"), false);
            pe.setPadding(0, Ui.dp(this, 8), 0, 0);
            box.addView(pe);
        }
        if (!res.summaryFile.isEmpty()) {
            TextView sum = tv("الملخص في «ملفاتي»: " + res.summaryFile, 12f, Ui.color("#2D6CDF"), false);
            sum.setPadding(0, Ui.dp(this, 10), 0, 0);
            box.addView(sum);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle("نتيجة التوزيع")
                .setView(sv)
                .setPositiveButton("تم", null)
                .setNeutralButton("افتح ملفاتي", (d, w) ->
                        startActivity(new android.content.Intent(this, FilesActivity.class)))
                .show();
    }

    private void showActions(final Agents.Agent a) {
        final String[] acts = {"تعديل الوكيل", "مسح المحادثة", "حذف الوكيل"};
        new AlertDialog.Builder(this)
                .setTitle(a.name)
                .setItems(acts, (d, which) -> {
                    if (which == 0) edit(a);
                    else if (which == 1) {
                        Agents.clear(this, a.id);
                        render();
                        Ui.toast(this, "اتمسحت محادثة " + a.name);
                    } else {
                        Ui.confirm(this, "أحذف الوكيل «" + a.name + "» ومحادثته؟", "احذف", () -> {
                            Agents.remove(this, a.id);
                            render();
                        }, () -> {
                        });
                    }
                })
                .show();
    }

    /** تعديل أو إضافة وكيل. */
    private void edit(final Agents.Agent existing) {
        final Agents.Agent a = existing == null ? new Agents.Agent() : existing;
        if (existing == null) {
            a.id = Agents.newId();
            a.emoji = "🤖";
            a.provider = prefs.defaultProvider();
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 16);
        box.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));

        final EditText name = field(box, "الاسم — مثال: محاسب", a.name);
        final EditText role = field(box, "الدور — مثال: محاسب ومراجع مالي", a.role);
        final EditText emoji = field(box, "الإيموجي (اختياري)", a.emoji);
        final EditText inst = field(box, "تعليمات الوكيل — اكتب دوره وقواعده", a.instructions);
        inst.setMinLines(4);
        inst.setGravity(Gravity.TOP | Gravity.RIGHT);

        final String[] provider = {a.provider == null ? "" : a.provider};
        final TextView providerChip = tv("المزود: " + Agents.providerLabel(provider[0]),
                13f, Ui.color("#2D6CDF"), false);
        providerChip.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        providerChip.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = Ui.dp(this, 10);
        providerChip.setLayoutParams(plp);
        providerChip.setOnClickListener(v -> {
            List<String> labels = new ArrayList<>();
            final List<String> ids = new ArrayList<>();
            labels.add("الافتراضي (" + Providers.get(prefs.defaultProvider()).label + ")");
            ids.add("");
            for (Providers.P p : Providers.ALL) {
                labels.add(p.label + (prefs.hasKey(p.id) ? "" : " — مفيش مفتاح"));
                ids.add(p.id);
            }
            Ui.choose(this, "مزود الوكيل", labels, idx -> {
                provider[0] = ids.get(idx);
                providerChip.setText("المزود: " + Agents.providerLabel(provider[0]));
            });
        });
        box.addView(providerChip);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "وكيل جديد" : "تعديل " + a.name)
                .setView(sv)
                .setPositiveButton("حفظ", (d, w) -> {
                    String nm = name.getText().toString().trim();
                    if (nm.isEmpty()) {
                        Ui.toast(this, "اكتب اسم الوكيل");
                        return;
                    }
                    a.name = nm;
                    a.role = role.getText().toString().trim();
                    String em = emoji.getText().toString().trim();
                    a.emoji = em.isEmpty() ? "🤖" : em;
                    a.instructions = inst.getText().toString().trim();
                    a.provider = provider[0];
                    Agents.upsert(this, a);
                    render();
                    Ui.toast(this, "اتحفظ الوكيل");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private EditText field(LinearLayout box, String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setTextSize(13.5f);
        e.setTextColor(Ui.color("#101828"));
        e.setHintTextColor(Ui.color("#98A2B3"));
        e.setBackground(Ui.round(0xFFF4F6FB, 12f, this));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        e.setLayoutParams(lp);
        box.addView(e);
        return e;
    }
}
