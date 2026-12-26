package com.mr.musaed;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** محادثة وكيل واحد: مهمة ← رد ← حفظ تلقائي في مكتبة الملفات. */
public class AgentChatActivity extends Activity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private Prefs prefs;
    private Agents.Agent agent;
    private LinearLayout msgs;
    private ScrollView scroller;
    private EditText input;
    private TextView status;
    private boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        String id = getIntent() == null ? "" : getIntent().getStringExtra("agent_id");
        agent = Agents.byId(this, id);
        if (agent == null) {
            finish();
            return;
        }
        setContentView(build());
        renderMessages();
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
        int ph = Ui.dp(this, 14);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        header.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 12));

        TextView back = tv("›", 22f, Ui.color("#2D6CDF"), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        back.setOnClickListener(v -> finish());
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        header.addView(back);

        TextView avatar = tv(agent.emoji, 20f, Ui.color("#2D6CDF"), false);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(Ui.round(0xFFE7EEFC, 22f, this));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                Ui.dp(this, 40), Ui.dp(this, 40));
        alp.setMarginStart(Ui.dp(this, 8));
        alp.setMarginEnd(Ui.dp(this, 8));
        avatar.setLayoutParams(alp);
        header.addView(avatar);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mid.addView(tv(agent.name, 15f, Ui.color("#101828"), true));
        mid.addView(tv(agent.role + " · " + Agents.providerLabel(agent.provider), 11f,
                Ui.color("#667085"), false));
        header.addView(mid);

        TextView clear = tv("مسح", 11.5f, Ui.color("#667085"), false);
        clear.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        clear.setPadding(Ui.dp(this, 10), Ui.dp(this, 7), Ui.dp(this, 10), Ui.dp(this, 7));
        clear.setOnClickListener(v -> {
            Agents.clear(this, agent.id);
            renderMessages();
            Ui.toast(this, "اتمسحت المحادثة");
        });
        header.addView(clear);
        root.addView(header);

        scroller = new ScrollView(this);
        msgs = new LinearLayout(this);
        msgs.setOrientation(LinearLayout.VERTICAL);
        msgs.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        scroller.addView(msgs);
        root.addView(scroller, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setBackgroundColor(Ui.color("#FFFFFF"));
        footer.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 12));

        status = tv("الوكيل بيشتغل والتطبيق مفتوح — الناتج بيتحفظ في «ملفاتي».", 11f,
                Ui.color("#667085"), false);
        status.setPadding(0, 0, 0, Ui.dp(this, 6));
        footer.addView(status);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);

        input = new EditText(this);
        input.setHint("اكتب المهمة للوكيل…");
        input.setTextSize(14f);
        input.setTextColor(Ui.color("#101828"));
        input.setHintTextColor(Ui.color("#98A2B3"));
        input.setBackground(Ui.round(0xFFF4F6FB, 14f, this));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        input.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        inputRow.addView(input);

        TextView send = tv("ابعت", 13f, 0xFFFFFFFF, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.round(0xFF2D6CDF, 14f, this));
        send.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMarginStart(Ui.dp(this, 8));
        send.setLayoutParams(slp);
        send.setOnClickListener(v -> send());
        inputRow.addView(send);
        footer.addView(inputRow);
        root.addView(footer);
        return root;
    }

    private void renderMessages() {
        msgs.removeAllViews();
        List<Agents.Msg> hist;
        try {
            hist = Agents.history(this, agent.id);
        } catch (Exception e) {
            TextView err = tv("تعذّر تحميل المحادثة — دوس «مسح» وجرب تاني، أو اقفل الشاشة وافتحها.",
                    12.5f, Ui.color("#B42318"), false);
            err.setGravity(Gravity.CENTER);
            err.setPadding(0, Ui.dp(this, 24), 0, 0);
            msgs.addView(err);
            return;
        }
        if (hist.isEmpty()) {
            TextView hint = tv("ابعت أول مهمة لـ " + agent.name + ".\nمثال: «اعمل جدول مصاريف شهر بند »",
                    12.5f, Ui.color("#667085"), false);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, Ui.dp(this, 30), 0, 0);
            msgs.addView(hint);
            return;
        }
        for (Agents.Msg m : hist) msgs.addView(bubble(m));
        scroller.post(() -> scroller.fullScroll(View.FOCUS_DOWN));
    }

    private View bubble(Agents.Msg m) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(m.user ? Gravity.END : Gravity.START);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = Ui.dp(this, 10);
        col.setLayoutParams(wlp);

        if (!m.image.isEmpty()) {
            java.io.File f = libraryFile(m.image);
            if (f != null) {
                ImageView iv = new ImageView(this);
                iv.setAdjustViewBounds(true);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setBackground(Ui.round(0xFFE9ECF3, 16f, this));
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                try {
                    iv.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath(), o));
                } catch (Exception ignored) {
                }
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 260));
                ilp.bottomMargin = Ui.dp(this, 6);
                iv.setLayoutParams(ilp);
                iv.setOnClickListener(v -> {
                    android.content.Intent it = new android.content.Intent(this, ImageToolsActivity.class);
                    it.putExtra("image_path", f.getAbsolutePath());
                    startActivity(it);
                });
                col.addView(iv);
            }
        }

        if (!m.text.trim().isEmpty()) {
            TextView t = new TextView(this);
            t.setText(Md.render(m.text), TextView.BufferType.SPANNABLE);
            t.setTextSize(13.5f);
            t.setTextColor(m.user ? 0xFFFFFFFF : Ui.color("#101828"));
            t.setTextIsSelectable(true);
            t.setLineSpacing(Ui.dp(this, 2), 1f);
            t.setBackground(Ui.round(m.user ? 0xFF2D6CDF : 0xFFFFFFFF, 16f, this));
            t.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            t.setLayoutParams(tlp);
            t.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.84f));
            col.addView(t);
        }

        if (!m.file.isEmpty() && !m.file.equals(m.image)) {
            TextView chip = new TextView(this);
            chip.setText("📄 " + m.file);
            chip.setTextSize(11.5f);
            chip.setTextColor(Ui.color("#1E4FA8"));
            chip.setBackground(Ui.round(0xFFE7EEFC, 12f, this));
            chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 7), Ui.dp(this, 10), Ui.dp(this, 7));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.topMargin = Ui.dp(this, 6);
            chip.setLayoutParams(flp);
            chip.setOnClickListener(v -> startActivity(
                    new android.content.Intent(this, FilesActivity.class)));
            col.addView(chip);
        }
        return col;
    }

    private java.io.File libraryFile(String name) {
        try {
            for (Library.Item it : Library.list(this)) {
                if (it.name.equals(name)) return Library.fileOf(this, it.id);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void send() {
        if (busy) return;
        final String task = input.getText().toString().trim();
        if (task.isEmpty()) {
            Ui.toast(this, "اكتب المهمة الأول");
            return;
        }
        input.setText("");
        final boolean first = Agents.history(this, agent.id).isEmpty();
        Agents.addMsg(this, agent.id, true, task);
        renderMessages();
        busy = true;
        status.setText(agent.name + " بيشتغل…");
        pool.execute(() -> {
            Agents.Run r = Agents.run(this, prefs, agent, task, first);
            runOnUiThread(() -> {
                busy = false;
                if (!r.ok) {
                    Agents.addMsg(this, agent.id, false, "تعذّر التنفيذ: " + r.error);
                    status.setText("فشل — " + r.error);
                } else {
                    String file = "";
                    String image = "";
                    if (r.saved != null && !r.saved.isEmpty()) {
                        if (r.saved.endsWith(".png")) image = r.saved;
                        else file = r.saved;
                        int plus = r.saved.indexOf(" + ");
                        if (plus > 0) file = r.saved;
                    }
                    Agents.addMsg(this, agent.id, false, r.text, file, image);
                    status.setText(r.saved == null || r.saved.isEmpty()
                            ? "تم — الرد في الشات"
                            : "تم — اتحفظ في «ملفاتي»");
                }
                renderMessages();
            });
        });
    }
}
