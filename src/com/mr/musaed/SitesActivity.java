package com.mr.musaed;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** شاشة «المواقع»: كارت لكل موقع بحالته، وتفتح الموقع في وضع المواقع. */
public class SitesActivity extends Activity {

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

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#F4F6FB"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        int ph = Ui.dp(this, 18);
        header.setPadding(ph, Ui.dp(this, 14), ph, Ui.dp(this, 14));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("›", 22f, Ui.color("#2D6CDF"), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        back.setOnClickListener(v -> finish());
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
        row.addView(back);
        TextView title = tv("المواقع", 21f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        header.addView(row);

        TextView sub = tv("افتح جيميني أو شات جيبتي أو كلود جوه التطبيق — من غير مفتاح ولا حدود.",
                12.5f, Ui.color("#667085"), false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(sub);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(ph, Ui.dp(this, 14), ph, Ui.dp(this, 14));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setBackgroundColor(Ui.color("#FFFFFF"));
        footer.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        View dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(0xFF12B886);
        dot.setBackground(dg);
        footer.addView(dot, new LinearLayout.LayoutParams(Ui.dp(this, 8), Ui.dp(this, 8)));
        TextView f = tv((prefs.webAds() ? "حجب الإعلانات شغال · " : "حجب الإعلانات مقفول · ")
                        + Sites.all(prefs).size() + " موقع جاهز",
                11.5f, Ui.color("#475467"), false);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMarginStart(Ui.dp(this, 8));
        f.setLayoutParams(flp);
        footer.addView(f);
        root.addView(footer);
        return root;
    }

    private View sectionHead(String title, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 6);
        lp.bottomMargin = Ui.dp(this, 8);
        box.setLayoutParams(lp);
        box.addView(tv(title, 16f, Ui.color("#101828"), true));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView st = tv(subtitle, 11.5f, Ui.color("#667085"), false);
            st.setPadding(0, Ui.dp(this, 3), 0, 0);
            box.addView(st);
        }
        return box;
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        java.util.List<Sites.Site> allSites = Sites.all(prefs);
        for (String[] sec : Sites.SECTIONS) {
            boolean any = false;
            for (Sites.Site x : allSites) {
                if (sec[0].equals(x.section)) {
                    any = true;
                    break;
                }
            }
            if (!any) continue;
            list.addView(sectionHead(sec[1], sec[2]));
            if (Sites.SEC_VIDEO.equals(sec[0])) {
                TextView helper = tv("مساعد الوصف العربي ↗", 12.5f, 0xFFFFFFFF, true);
                helper.setGravity(Gravity.CENTER);
                helper.setBackground(Ui.round(0xFF2D6CDF, 14f, this));
                helper.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hlp.bottomMargin = Ui.dp(this, 10);
                helper.setLayoutParams(hlp);
                helper.setOnClickListener(v -> startActivity(
                        new Intent(this, PromptActivity.class)));
                list.addView(helper);
            }
            for (final Sites.Site s : allSites) {
                if (!sec[0].equals(s.section)) continue;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Ui.round(0xFFFFFFFF, 20f, this));
            card.setElevation(Ui.dp(this, 2));
            int p = Ui.dp(this, 14);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = Ui.dp(this, 12);
            card.setLayoutParams(clp);

            TextView logo = tv(s.glyph, 22f, 0xFFFFFFFF, true);
            logo.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{s.colorA, s.colorB});
            g.setCornerRadius(Ui.dp(this, 16));
            logo.setBackground(g);
            card.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMarginStart(Ui.dp(this, 12));
            mid.setLayoutParams(mlp);
            mid.addView(tv(s.name, 15.5f, Ui.color("#101828"), true));
            if (s.desc != null && !s.desc.isEmpty()) {
                TextView d = tv(s.desc, 11.5f, Ui.color("#667085"), false);
                d.setPadding(0, Ui.dp(this, 3), 0, 0);
                mid.addView(d);
            }
            if (s.arabic != null && !s.arabic.isEmpty()) {
                boolean okA = s.arabic.contains("✓");
                TextView ar = tv(s.arabic, 11f, Ui.color(okA ? "#0F7B4F" : "#8A5A00"), false);
                ar.setPadding(0, Ui.dp(this, 4), 0, 0);
                mid.addView(ar);
            }
            boolean signed = signedIn(s);
            TextView st = tv(signed ? "مسجل دخول ✓" : "تسجيل دخول مرة واحدة", 11f,
                    Ui.color(signed ? "#12B886" : "#98A2B3"), false);
            st.setPadding(0, Ui.dp(this, 3), 0, 0);
            mid.addView(st);
            card.addView(mid);

            TextView chev = tv("‹", 20f, Ui.color("#98A2B3"), false);
            card.addView(chev);

            card.setOnClickListener(v -> {
                prefs.setWebSite(s.id);
                prefs.setSiteVisited(s.id);
                startActivity(new Intent(this, WebAiActivity.class));
            });
            if (s.custom) {
                card.setOnLongClickListener(v -> {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("حذف الموقع؟")
                            .setMessage(s.name)
                            .setPositiveButton("حذف", (d, w) -> {
                                prefs.removeCustomSite(s.url);
                                render();
                            })
                            .setNegativeButton("إلغاء", null)
                            .show();
                    return true;
                });
            }
            list.addView(card);
            }
        }

        // كارت «أضف موقع»
        LinearLayout add = new LinearLayout(this);
        add.setOrientation(LinearLayout.HORIZONTAL);
        add.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable dash = new android.graphics.drawable.GradientDrawable();
        dash.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        dash.setCornerRadius(Ui.dp(this, 20));
        dash.setColor(0xFFFFFFFF);
        dash.setStroke(Ui.dp(this, 1.5f), 0xFFB6C2D9, Ui.dp(this, 8), Ui.dp(this, 6));
        add.setBackground(dash);
        int ap = Ui.dp(this, 14);
        add.setPadding(ap, ap, ap, ap);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.bottomMargin = Ui.dp(this, 12);
        add.setLayoutParams(alp);

        TextView plus = tv("+", 22f, Ui.color("#2D6CDF"), true);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(Ui.round(0xFFEAF1FE, 16f, this));
        add.addView(plus, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));
        LinearLayout addMid = new LinearLayout(this);
        addMid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams amlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        amlp.setMarginStart(Ui.dp(this, 12));
        addMid.setLayoutParams(amlp);
        addMid.addView(tv("أضف موقع", 15.5f, Ui.color("#101828"), true));
        addMid.addView(tv("أي رابط — والمايك وتحويل الرد هيشتغلوا عليه", 11.5f, Ui.color("#667085"), false));
        add.addView(addMid);
        add.setOnClickListener(v -> addSiteDialog());
        list.addView(add);

        TextView hint = tv("الجلسة محفوظة لكل موقع، والإعلانات محجوبة، والمايك بيكتب جوه الموقع ويبعت لوحده.",
                11.5f, Ui.color("#667085"), false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 10));
        list.addView(hint);
    }

    /** إضافة موقع: اسم + رابط. */
    private void addSiteDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p, p, p);

        final android.widget.EditText name = new android.widget.EditText(this);
        name.setHint("اسم الموقع (مثال: Perplexity)");
        name.setTextSize(13.5f);
        name.setBackgroundResource(R.drawable.bg_input);
        int ip = Ui.dp(this, 12);
        name.setPadding(ip, ip, ip, ip);
        box.addView(name);

        final android.widget.EditText url = new android.widget.EditText(this);
        url.setHint("الرابط (مثال: perplexity.ai)");
        url.setTextSize(13.5f);
        url.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
        url.setBackgroundResource(R.drawable.bg_input);
        url.setPadding(ip, ip, ip, ip);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = Ui.dp(this, 10);
        url.setLayoutParams(ulp);
        box.addView(url);

        new android.app.AlertDialog.Builder(this)
                .setTitle("أضف موقع")
                .setView(box)
                .setPositiveButton("إضافة", (d, w) -> {
                    String u = url.getText().toString().trim();
                    if (u.isEmpty() || !u.contains(".")) {
                        Ui.toast(this, "اكتب رابط صحيح");
                        return;
                    }
                    prefs.addCustomSite(name.getText().toString().trim(), u);
                    render();
                    Ui.toast(this, "اتضاف ✓");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    /** مسجل دخول تقريبًا: فتحناه قبل كده وفيه كوكيز للدومين. */
    private boolean signedIn(Sites.Site s) {
        if (!prefs.siteVisited(s.id)) return false;
        try {
            String c = CookieManager.getInstance().getCookie("https://" + s.domain);
            return c != null && !c.trim().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
