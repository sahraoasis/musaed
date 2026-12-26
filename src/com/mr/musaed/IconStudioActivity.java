package com.mr.musaed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** استوديو الأيقونات: أوفلاين + مكتبات بتتنزّل، بحث عربي، تلوين كامل، وتصدير PNG/SVG/ZIP. */
public class IconStudioActivity extends Activity {

    private static final int MAX_SHOWN = 120;
    private static final int[] SIZES = {128, 256, 512, 1024};

    /** أيقونة معروضة. */
    private static class Ref {
        String lib;
        String name;
        String ar;
    }

    private Prefs prefs;
    private final LinkedHashMap<String, Ref> selected = new LinkedHashMap<>();
    private final LinkedHashSet<Integer> sizes = new LinkedHashSet<>();
    private final List<Cell> cells = new ArrayList<>();
    private final java.util.HashSet<String> favSet = new java.util.HashSet<>();

    private LinearLayout grid;
    private TextView countView;
    private TextView headView;
    private TextView footView;
    private EditText searchBox;
    private LinearLayout catRow;
    private LinearLayout scopeRow;

    private String scope = "all";
    private String category = "الكل";
    private String query = "";
    private int color = 0xFF2D6CDF;
    private int container = Icons.CONTAINER_SQUARE;
    private int containerColor = 0xFFE7EEFC;
    private float stroke = 2f;
    private TextView colorChip;
    private TextView bgChip;
    private TextView sizeChip;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        sizes.add(512);
        setContentView(build());
        refresh();
    }

    // ---------- بناء الشاشة ----------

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

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#F4F6FB"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        int ph = Ui.dp(this, 16);
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Ui.color("#FFFFFF"));
        header.setPadding(ph, Ui.dp(this, 14), ph, Ui.dp(this, 10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("›", 22f, Ui.color("#2D6CDF"), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        back.setOnClickListener(v -> finish());
        back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
        row.addView(back);
        TextView title = tv("استوديو الأيقونات", 20f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        countView = tv("", 12f, Ui.color("#667085"), false);
        row.addView(countView);
        header.addView(row);

        headView = tv("", 12f, Ui.color("#667085"), false);
        headView.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(headView);

        searchBox = new EditText(this);
        searchBox.setHint("ابحث: هاتف، قلب، سيارة، coffee…");
        searchBox.setTextSize(14f);
        searchBox.setSingleLine(true);
        searchBox.setBackground(Ui.round(0xFFF4F6FB, 14f, this));
        searchBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        searchBox.setTextColor(Ui.color("#101828"));
        searchBox.setHintTextColor(Ui.color("#98A2B3"));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 10);
        searchBox.setLayoutParams(slp);
        searchBox.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                query = s.toString();
                refresh();
            }
        });
        header.addView(searchBox);

        HorizontalScrollView hs1 = new HorizontalScrollView(this);
        hs1.setHorizontalScrollBarEnabled(false);
        scopeRow = new LinearLayout(this);
        scopeRow.setOrientation(LinearLayout.HORIZONTAL);
        scopeRow.setPadding(0, Ui.dp(this, 10), 0, 0);
        hs1.addView(scopeRow);
        header.addView(hs1);
        root.addView(header);

        LinearLayout styles = new LinearLayout(this);
        styles.setOrientation(LinearLayout.VERTICAL);
        styles.setBackgroundColor(Ui.color("#FFFFFF"));
        styles.setPadding(ph, Ui.dp(this, 6), ph, Ui.dp(this, 8));

        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        hs2.addView(catRow);
        styles.addView(hs2);

        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = Ui.dp(this, 8);
        styleRow.setLayoutParams(srlp);

        colorChip = chip("اللون");
        colorChip.setOnClickListener(v -> ColorPickDialog.show(this, "لون الأيقونة", color, c -> {
            color = c;
            updateStyleChips();
            invalidateCells();
        }));
        styleRow.addView(colorChip);

        bgChip = chip("الخلفية");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMarginStart(Ui.dp(this, 6));
        bgChip.setLayoutParams(blp);
        bgChip.setOnClickListener(v -> {
            container = (container + 1) % 3;
            updateStyleChips();
            invalidateCells();
        });
        bgChip.setOnLongClickListener(v -> {
            ColorPickDialog.show(this, "لون الخلفية", containerColor, c -> {
                containerColor = c;
                updateStyleChips();
                invalidateCells();
            });
            return true;
        });
        styleRow.addView(bgChip);

        sizeChip = chip("الحجم");
        LinearLayout.LayoutParams zlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        zlp.setMarginStart(Ui.dp(this, 6));
        sizeChip.setLayoutParams(zlp);
        sizeChip.setOnClickListener(v -> pickSizes());
        styleRow.addView(sizeChip);

        TextView strokeChip = chip("الخط");
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        klp.setMarginStart(Ui.dp(this, 6));
        strokeChip.setLayoutParams(klp);
        strokeChip.setOnClickListener(v -> {
            stroke = stroke >= 3f ? 1.5f : stroke + 0.5f;
            updateStyleChips();
            invalidateCells();
        });
        styleRow.addView(strokeChip);
        styles.addView(styleRow);
        root.addView(styles);

        ScrollView sv = new ScrollView(this);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        sv.addView(grid);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setBackgroundColor(Ui.color("#FFFFFF"));
        footer.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 12));
        footView = tv("", 11.5f, Ui.color("#667085"), false);
        footView.setPadding(0, 0, 0, Ui.dp(this, 6));
        footer.addView(footView);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(actionBtn("حفظ PNG", v -> export(false)), btnLp());
        btns.addView(actionBtn("حفظ SVG", v -> export(true)), btnLp());
        btns.addView(actionBtn("ZIP للكل", v -> exportZip()), btnLp());
        footer.addView(btns);
        root.addView(footer);

        buildScopeChips();
        buildCatChips();
        updateStyleChips();
        return root;
    }

    private LinearLayout.LayoutParams btnLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMarginStart(Ui.dp(this, 4));
        p.setMarginEnd(Ui.dp(this, 4));
        return p;
    }

    private TextView actionBtn(String text, View.OnClickListener l) {
        TextView t = tv(text, 13f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(0xFF2D6CDF, 16f, this));
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        t.setOnClickListener(l);
        return t;
    }

    private void buildScopeChips() {
        scopeRow.removeAllViews();
        String[][] items = {{"all", "الكل"}, {"fav", "مفضلة"}, {"recent", "الأخيرة"},
                {"off", "أوفلاين"}, {"libs", "المكتبات"}};
        for (String[] it : items) {
            TextView c = chip(it[1]);
            boolean on = it[0].equals(scope);
            c.setTextColor(on ? 0xFFFFFFFF : Ui.color("#2D6CDF"));
            c.setBackground(Ui.round(on ? 0xFF2D6CDF : 0xFFF2F5FB, 14f, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            c.setLayoutParams(lp);
            final String id = it[0];
            c.setOnClickListener(v -> {
                if ("libs".equals(id)) {
                    showLibraries();
                    return;
                }
                scope = id;
                buildScopeChips();
                refresh();
            });
            scopeRow.addView(c);
        }
    }

    private void buildCatChips() {
        catRow.removeAllViews();
        for (String cat : ArabicWords.CATEGORIES) {
            TextView c = chip(cat);
            boolean on = cat.equals(category);
            c.setTextColor(on ? 0xFFFFFFFF : Ui.color("#2D6CDF"));
            c.setBackground(Ui.round(on ? 0xFF2D6CDF : 0xFFF2F5FB, 14f, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
            c.setLayoutParams(lp);
            c.setOnClickListener(v -> {
                category = cat;
                buildCatChips();
                refresh();
            });
            catRow.addView(c);
        }
    }

    private void updateStyleChips() {
        if (colorChip == null) return;
        colorChip.setText("اللون");
        colorChip.setTextColor(color);
        colorChip.setBackground(Ui.roundStroke(0xFFFFFFFF, 14f, color, this));
        String shape = container == Icons.CONTAINER_NONE ? "بدون خلفية"
                : container == Icons.CONTAINER_SQUARE ? "مربع" : "دائرة";
        bgChip.setText(shape);
        if (container == Icons.CONTAINER_NONE) {
            bgChip.setBackground(Ui.round(0xFFF2F5FB, 14f, this));
        } else {
            bgChip.setBackground(Ui.roundStroke(containerColor, 14f, 0xFFD0D5DD, this));
        }
        StringBuilder sb = new StringBuilder();
        for (int s : sizes) {
            if (sb.length() > 0) sb.append("/");
            sb.append(s);
        }
        sizeChip.setText("حجم " + sb);
        sizeChip.setBackground(Ui.round(0xFFF2F5FB, 14f, this));
    }

    private void invalidateCells() {
        for (Cell c : cells) c.invalidate();
    }

    // ---------- المحتوى ----------

    private int installedCount() {
        int n = 0;
        for (IconStore.Lib l : IconStore.LIBS) if (IconStore.installed(this, l)) n += IconStore.count(this, l);
        return n;
    }

    private void loadFavs() {
        favSet.clear();
        favSet.addAll(IconStore.split(prefs.iconFav()));
    }

    private void refresh() {
        loadFavs();
        List<Ref> out = new ArrayList<>();
        List<String> en = ArabicWords.toEnglish(query);
        String[] catKeys = ArabicWords.keywordsFor(category);
        boolean hasQuery = query != null && !query.trim().isEmpty();

        if ("fav".equals(scope) || "recent".equals(scope)) {
            List<String> keys = IconStore.split("fav".equals(scope) ? prefs.iconFav() : prefs.iconRecent());
            for (String k : keys) {
                int bar = k.indexOf('|');
                if (bar <= 0) continue;
                Ref r = new Ref();
                r.lib = k.substring(0, bar);
                r.name = k.substring(bar + 1);
                if (matches(r, en, catKeys, hasQuery)) out.add(r);
            }
        } else {
            // الأوفلاين دايمًا موجود
            for (Icons.Icon ic : Icons.all(this)) {
                Ref r = new Ref();
                r.lib = "off";
                r.name = ic.name;
                r.ar = ic.ar;
                if (matches(r, en, catKeys, hasQuery)) out.add(r);
            }
            if (!"off".equals(scope)) {
                for (IconStore.Lib l : IconStore.LIBS) {
                    if (!IconStore.installed(this, l)) continue;
                    for (String name : IconStore.names(this, l)) {
                        Ref r = new Ref();
                        r.lib = l.id;
                        r.name = name;
                        if (matches(r, en, catKeys, hasQuery)) {
                            out.add(r);
                            if (out.size() > MAX_SHOWN * 4) break;
                        }
                    }
                }
            }
        }

        int total = out.size();
        if (out.size() > MAX_SHOWN) out = new ArrayList<>(out.subList(0, MAX_SHOWN));

        grid.removeAllViews();
        cells.clear();
        int ph = Ui.dp(this, 16);
        int cellW = (getResources().getDisplayMetrics().widthPixels - ph * 2) / 4;
        LinearLayout row = null;
        for (int i = 0; i < out.size(); i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = Ui.dp(this, 6);
                row.setLayoutParams(rlp);
                grid.addView(row);
            }
            final Ref ref = out.get(i);
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER);
            box.setLayoutParams(new LinearLayout.LayoutParams(cellW, ViewGroup.LayoutParams.WRAP_CONTENT));

            Cell cell = new Cell(this, ref);
            cell.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 54), Ui.dp(this, 54)));
            box.addView(cell);
            TextView name = tv(label(ref), 10f, Ui.color("#667085"), false);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(1);
            name.setPadding(0, Ui.dp(this, 4), 0, 0);
            box.addView(name);

            box.setOnClickListener(v -> {
                String key = ref.lib + "|" + ref.name;
                if (selected.containsKey(key)) selected.remove(key);
                else selected.put(key, ref);
                cell.invalidate();
                updateFoot();
            });
            box.setOnLongClickListener(v -> {
                String key = ref.lib + "|" + ref.name;
                List<String> favs = IconStore.split(prefs.iconFav());
                if (favs.contains(key)) {
                    favs.remove(key);
                    Ui.toast(this, "اتشالت من المفضلة");
                } else {
                    favs.add(0, key);
                    Ui.toast(this, "اتضافت للمفضلة ★");
                }
                while (favs.size() > 300) favs.remove(favs.size() - 1);
                prefs.setIconFav(IconStore.join(favs));
                loadFavs();
                invalidateCells();
                return true;
            });
            cells.add(cell);
            row.addView(box);
        }
        if (out.isEmpty()) {
            TextView empty = tv(emptyText(), 13f, Ui.color("#667085"), false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 30), 0, 0);
            grid.addView(empty);
        } else if (total > MAX_SHOWN) {
            TextView more = tv("بيظهر أول " + MAX_SHOWN + " من " + total + " — اكتب كلمة أدق أو اختار تصنيف.",
                    12f, Ui.color("#667085"), false);
            more.setGravity(Gravity.CENTER);
            more.setPadding(0, Ui.dp(this, 12), 0, 0);
            grid.addView(more);
        }
        updateHead();
        updateFoot();
    }

    private String emptyText() {
        if ("fav".equals(scope)) return "مفيش مفضلة لسه — دوس مطوّل على أي أيقونة تحبها.";
        if ("recent".equals(scope)) return "مفيش أيقونات استخدمتها لسه.";
        if ("off".equals(scope)) return "مفيش نتايج في الـ١٥٤ الأوفلاين.";
        if (installedCount() == 0) return "مفيش نتايج. نزّل المكتبات من زر «المكتبات» لـ٣٥ ألف أيقونة.";
        return "مفيش أيقونة بالاسم ده — جرّب كلمة تانية.";
    }

    private String label(Ref r) {
        if (r.ar != null && !r.ar.isEmpty()) return r.ar;
        return r.name.replace('-', ' ');
    }

    private boolean matches(Ref r, List<String> en, String[] catKeys, boolean hasQuery) {
        String nm = r.name.toLowerCase(Locale.ROOT);
        if (catKeys != null) {
            boolean ok = false;
            for (String k : catKeys) {
                if (!k.isEmpty() && nm.contains(k)) {
                    ok = true;
                    break;
                }
            }
            if (!ok) return false;
        }
        if (!hasQuery) return true;
        if (r.ar != null && r.ar.contains(query.trim())) return true;
        if (en.isEmpty()) return false;
        for (String token : en) if (nm.contains(token)) return true;
        return false;
    }

    private void updateHead() {
        int inst = installedCount();
        String libs = inst == 0 ? "نزّل المكتبات من زر «المكتبات»"
                : "متاح على الجهاز " + inst;
        headView.setText("أوفلاين ١٥٤ · أونلاين " + IconStore.ONLINE_TOTAL + " · " + libs);
    }

    private void updateFoot() {
        if (footView == null) return;
        footView.setText(selected.isEmpty()
                ? "دوس على أي أيقونة تختارها (تقدر تختار كتير) · دوس مطوّل = مفضلة ★"
                : "مختار " + selected.size() + " أيقونة — جاهزة للحفظ");
        countView.setText(selected.isEmpty() ? "" : String.valueOf(selected.size()));
    }

    // ---------- الخلية ----------

    private class Cell extends View {
        private final Ref ref;

        Cell(Context c, Ref ref) {
            super(c);
            this.ref = ref;
        }

        @Override
        protected void onDraw(Canvas cv) {
            String body;
            float vp = 24f;
            boolean fill = false;
            if ("off".equals(ref.lib)) {
                Icons.Icon ic = findBundled(ref.name);
                body = ic == null ? null : ic.body;
            } else {
                IconStore.Lib lib = IconStore.byId(ref.lib);
                if (lib == null) return;
                vp = lib.viewport;
                fill = lib.fill;
                body = IconStore.body(IconStudioActivity.this, lib, ref.name);
            }
            if (body == null) return;
            float size = Math.min(getWidth(), getHeight());
            Icons.drawBody(cv, ref.lib + "|" + ref.name, body, vp, fill, size, color, stroke,
                    container, containerColor);
            if (selected.containsKey(ref.lib + "|" + ref.name)) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(IconStudioActivity.this, 2));
                p.setColor(0xFF12B886);
                cv.drawRoundRect(new RectF(1, 1, getWidth() - 1, getHeight() - 1),
                        Ui.dp(IconStudioActivity.this, 12), Ui.dp(IconStudioActivity.this, 12), p);
            }
            if (favSet.contains(ref.lib + "|" + ref.name)) {
                Paint star = new Paint(Paint.ANTI_ALIAS_FLAG);
                star.setColor(0xFFF59F00);
                star.setTextSize(Ui.dp(IconStudioActivity.this, 11));
                cv.drawText("★", 2, Ui.dp(IconStudioActivity.this, 11), star);
            }
        }
    }

    private Icons.Icon findBundled(String name) {
        for (Icons.Icon ic : Icons.all(this)) if (ic.name.equals(name)) return ic;
        return null;
    }

    // ---------- الحجم والمكتبات ----------

    private void pickSizes() {
        final String[] labels = {"128 بكسل", "256 بكسل", "512 بكسل", "1024 بكسل"};
        final boolean[] checked = new boolean[SIZES.length];
        for (int i = 0; i < SIZES.length; i++) checked[i] = sizes.contains(SIZES[i]);
        new AlertDialog.Builder(this)
                .setTitle("مقاسات التصدير")
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("تم", (d, w) -> {
                    sizes.clear();
                    for (int i = 0; i < SIZES.length; i++) if (checked[i]) sizes.add(SIZES[i]);
                    if (sizes.isEmpty()) sizes.add(512);
                    updateStyleChips();
                })
                .show();
    }

    private void showLibraries() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        final TextView status = tv("", 12f, Ui.color("#667085"), false);
        for (final IconStore.Lib l : IconStore.LIBS) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Ui.dp(this, 8);
            row.setLayoutParams(rlp);

            LinearLayout txt = new LinearLayout(this);
            txt.setOrientation(LinearLayout.VERTICAL);
            txt.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView name = tv(l.label, 13.5f, Ui.color("#101828"), true);
            txt.addView(name);
            final boolean inst = IconStore.installed(this, l);
            TextView meta = tv((inst ? "منزّلة · " + IconStore.count(this, l) + " أيقونة" :
                    l.total + " أيقونة · " + l.sizeLabel), 11.5f, Ui.color("#667085"), false);
            txt.addView(meta);
            row.addView(txt);

            final TextView btn = chip(inst ? "حذف" : "تنزيل");
            btn.setOnClickListener(v -> {
                if (IconStore.installed(this, l)) {
                    IconStore.remove(this, l);
                    btn.setText("تنزيل");
                    meta.setText(l.total + " أيقونة · " + l.sizeLabel);
                    refresh();
                } else {
                    btn.setText("بينزل…");
                    btn.setEnabled(false);
                    status.setText("بنزّل " + l.label + "…");
                    new Thread(() -> {
                        String msg;
                        try {
                            int n = IconStore.download(this, l, m -> runOnUiThread(() -> status.setText(m)));
                            msg = "اتنزّلت " + l.label + ": " + n + " أيقونة";
                        } catch (Exception e) {
                            msg = "فشل تنزيل " + l.label + " — " + e.getMessage();
                        }
                        final String m2 = msg;
                        runOnUiThread(() -> {
                            status.setText(m2);
                            btn.setText("تنزيل");
                            btn.setEnabled(true);
                            refresh();
                        });
                    }).start();
                }
            });
            row.addView(btn);
            box.addView(row);
        }
        box.addView(status);
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle("مكتبات الأيقونات")
                .setView(sv)
                .setPositiveButton("تم", null)
                .show();
    }

    // ---------- التصدير ----------

    private String licenses() {
        return "Lucide — ISC License — https://lucide.dev\n"
                + "Tabler Icons — MIT License — https://tabler.io/icons\n"
                + "Phosphor Icons — MIT License — https://phosphoricons.com\n"
                + "Material Symbols — Apache License 2.0 — https://fonts.google.com/icons\n\n"
                + "الأيقونات دي مفتوحة المصدر ومسموح استخدامها في المشاريع الشخصية والتجارية\n"
                + "مع الاحتفاظ بإشعار الترخيص ده.\n";
    }

    private byte[] pngFor(Ref ref, int size) {
        String body;
        float vp = 24f;
        boolean fill = false;
        if ("off".equals(ref.lib)) {
            Icons.Icon ic = findBundled(ref.name);
            if (ic == null) return null;
            body = ic.body;
        } else {
            IconStore.Lib lib = IconStore.byId(ref.lib);
            if (lib == null) return null;
            vp = lib.viewport;
            fill = lib.fill;
            body = IconStore.body(this, lib, ref.name);
        }
        if (body == null) return null;
        return Icons.pngBytesFor(body, vp, fill, size, color, stroke, container, containerColor);
    }

    private String svgFor(Ref ref, int size) {
        String body;
        float vp = 24f;
        boolean fill = false;
        if ("off".equals(ref.lib)) {
            Icons.Icon ic = findBundled(ref.name);
            if (ic == null) return null;
            body = ic.body;
        } else {
            IconStore.Lib lib = IconStore.byId(ref.lib);
            if (lib == null) return null;
            vp = lib.viewport;
            fill = lib.fill;
            body = IconStore.body(this, lib, ref.name);
        }
        if (body == null) return null;
        return Icons.svgBody(body, vp, fill, size, color, stroke, container, containerColor);
    }

    private List<Ref> picked() {
        return new ArrayList<>(selected.values());
    }

    private void noteRecent(List<Ref> refs) {
        List<String> rec = IconStore.split(prefs.iconRecent());
        for (Ref r : refs) {
            String key = r.lib + "|" + r.name;
            rec.remove(key);
            rec.add(0, key);
        }
        while (rec.size() > 60) rec.remove(rec.size() - 1);
        prefs.setIconRecent(IconStore.join(rec));
    }

    private void export(final boolean svg) {
        final List<Ref> list = picked();
        if (list.isEmpty()) {
            Ui.toast(this, "اختار أيقونة الأول (دوس عليها)");
            return;
        }
        final List<Integer> sizeList = new ArrayList<>(sizes);
        Ui.toast(this, "بصدّر " + list.size() + " أيقونة…");
        new Thread(() -> {
            int ok = 0;
            for (Ref r : list) {
                for (int size : sizeList) {
                    try {
                        String base = "icon-" + r.name + "-" + size;
                        if (svg) {
                            String text = svgFor(r, size);
                            if (text == null) continue;
                            Exports.saveBytes(this, Exports.safeName("icon-" + r.name, "svg"),
                                    "image/svg+xml", text.getBytes("UTF-8"));
                        } else {
                            byte[] data = pngFor(r, size);
                            if (data == null) continue;
                            Exports.saveBytes(this, Exports.safeName(base, "png"), "image/png", data);
                        }
                        ok++;
                    } catch (Exception ignored) {
                    }
                }
            }
            noteRecent(list);
            final int done = ok;
            runOnUiThread(() -> Ui.toast(this, done == 0 ? "التصدير فشل"
                    : "اتحفظ " + done + " ملف في التنزيلات ومكتبة الملفات"));
        }).start();
    }

    private void exportZip() {
        final List<Ref> list = picked();
        if (list.isEmpty()) {
            Ui.toast(this, "اختار أيقونات الأول (دوس على كل واحدة)");
            return;
        }
        final List<Integer> sizeList = new ArrayList<>(sizes);
        Ui.toast(this, "بجهّز ZIP فيه " + list.size() + " أيقونة…");
        new Thread(() -> {
            String name = Exports.safeName("musaed-icons", "zip");
            boolean ok = false;
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                ZipOutputStream zos = new ZipOutputStream(bos);
                java.util.HashSet<String> used = new java.util.HashSet<>();
                for (Ref r : list) {
                    String base = r.name;
                    if (!used.add(base)) base = r.lib + "-" + r.name;
                    String svg = svgFor(r, sizeList.get(0));
                    if (svg != null) {
                        zos.putNextEntry(new ZipEntry(base + ".svg"));
                        zos.write(svg.getBytes("UTF-8"));
                        zos.closeEntry();
                    }
                    for (int size : sizeList) {
                        byte[] png = pngFor(r, size);
                        if (png == null) continue;
                        zos.putNextEntry(new ZipEntry(base + (sizeList.size() > 1 ? "-" + size : "") + ".png"));
                        zos.write(png);
                        zos.closeEntry();
                    }
                }
                zos.putNextEntry(new ZipEntry("LICENSES.txt"));
                zos.write(licenses().getBytes("UTF-8"));
                zos.closeEntry();
                zos.close();
                Exports.saveBytes(this, name, "application/zip", bos.toByteArray());
                ok = true;
            } catch (Exception ignored) {
            }
            noteRecent(list);
            final boolean done = ok;
            runOnUiThread(() -> Ui.toast(this, done
                    ? "الـZIP جاهز في التنزيلات ومكتبة الملفات: " + name
                    : "مش قادر أعمل ZIP"));
        }).start();
    }
}
