package com.mr.musaed;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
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
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** استوديو الأيقونات: بحث عربي، ألوان وأشكال، وتصدير PNG و SVG و ZIP — كله أوفلاين. */
public class IconStudioActivity extends Activity {

    private static final int[] COLORS = {
            0xFF101828, 0xFF2D6CDF, 0xFF12B886, 0xFFE5484D,
            0xFFF59F00, 0xFF7048E8, 0xFFE64980, 0xFF0CA678,
            0xFF1C7ED6, 0xFF667085
    };

    private final LinkedHashMap<String, Icons.Icon> selected = new LinkedHashMap<>();
    private LinearLayout grid;
    private TextView countView;
    private EditText searchBox;
    private int color = 0xFF2D6CDF;
    private int container = Icons.CONTAINER_SQUARE;
    private int containerColor = 0xFFE7EEFC;
    private float stroke = 2f;
    private int cellWidth = 0;
    private final List<IconCell> cells = new ArrayList<>();
    private TextView[] colorChips;
    private TextView[] shapeChips;
    private TextView[] strokeChips;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(build());
        fill("");
    }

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
        int ph = Ui.dp(this, 12), pv = Ui.dp(this, 8);
        t.setPadding(ph, pv, ph, pv);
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
        int ph = Ui.dp(this, 16);
        cellWidth = (getResources().getDisplayMetrics().widthPixels - ph * 2) / 4;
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
        TextView title = tv("استوديو الأيقونات", 20f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        countView = tv("", 12f, Ui.color("#667085"), false);
        row.addView(countView);
        header.addView(row);

        TextView sub = tv("١٥٤ أيقونة مفتوحة المصدر (Lucide) — ابحث بالعربي، لوّن، ونزّل PNG أو SVG.",
                12f, Ui.color("#667085"), false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(sub);

        searchBox = new EditText(this);
        searchBox.setHint("ابحث: هاتف، قلب، ملف، سيارة…");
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
                fill(s.toString());
            }
        });
        header.addView(searchBox);
        root.addView(header);

        // شريط الألوان والأشكال
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(Ui.color("#FFFFFF"));
        controls.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 8));

        HorizontalScrollView hs1 = new HorizontalScrollView(this);
        hs1.setHorizontalScrollBarEnabled(false);
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        colorChips = new TextView[COLORS.length];
        for (int i = 0; i < COLORS.length; i++) {
            final int idx = i;
            TextView sw = new TextView(this);
            sw.setBackground(Ui.round(COLORS[i], 16f, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
            lp.setMarginEnd(Ui.dp(this, 8));
            sw.setLayoutParams(lp);
            sw.setOnClickListener(v -> {
                color = COLORS[idx];
                refreshStyle();
            });
            colorChips[i] = sw;
            colorRow.addView(sw);
        }
        TextView lbl = tv("اللون", 11.5f, Ui.color("#667085"), false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMarginEnd(Ui.dp(this, 10));
        llp.gravity = Gravity.CENTER_VERTICAL;
        lbl.setLayoutParams(llp);
        LinearLayout colorLine = new LinearLayout(this);
        colorLine.setOrientation(LinearLayout.HORIZONTAL);
        colorLine.setGravity(Gravity.CENTER_VERTICAL);
        colorLine.addView(lbl);
        colorLine.addView(colorRow);
        hs1.addView(colorLine);
        controls.addView(hs1);

        HorizontalScrollView hs2 = new HorizontalScrollView(this);
        hs2.setHorizontalScrollBarEnabled(false);
        LinearLayout shapeRow = new LinearLayout(this);
        shapeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] shapes = {"بدون خلفية", "مربع", "دائرة"};
        shapeChips = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView c = chip(shapes[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            c.setLayoutParams(lp);
            c.setOnClickListener(v -> {
                container = idx;
                refreshStyle();
            });
            shapeChips[i] = c;
            shapeRow.addView(c);
        }
        String[] strokes = {"خط 1.5", "خط 2", "خط 2.5", "خط 3"};
        float[] strokeVals = {1.5f, 2f, 2.5f, 3f};
        strokeChips = new TextView[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            TextView c = chip(strokes[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.dp(this, 4));
            lp.setMarginEnd(Ui.dp(this, 8));
            c.setLayoutParams(lp);
            c.setOnClickListener(v -> {
                stroke = strokeVals[idx];
                refreshStyle();
            });
            strokeChips[i] = c;
            shapeRow.addView(c);
        }
        hs2.addView(shapeRow);
        controls.addView(hs2);
        root.addView(controls);

        ScrollView sv = new ScrollView(this);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        sv.addView(grid);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setBackgroundColor(Ui.color("#FFFFFF"));
        footer.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 14));
        footer.addView(actionBtn("حفظ PNG", v -> export(false)), lp(1f));
        footer.addView(actionBtn("حفظ SVG", v -> export(true)), lp(1f));
        footer.addView(actionBtn("ZIP للكل", v -> exportZip()), lp(1f));
        root.addView(footer);

        refreshStyle();
        return root;
    }

    private LinearLayout.LayoutParams lp(float w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, w);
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

    private void refreshStyle() {
        for (int i = 0; i < colorChips.length; i++) {
            colorChips[i].setAlpha(COLORS[i] == color ? 1f : 0.55f);
            colorChips[i].setScaleX(COLORS[i] == color ? 1.15f : 1f);
            colorChips[i].setScaleY(COLORS[i] == color ? 1.15f : 1f);
        }
        for (int i = 0; i < shapeChips.length; i++) {
            boolean on = container == i;
            shapeChips[i].setTextColor(on ? 0xFFFFFFFF : Ui.color("#2D6CDF"));
            shapeChips[i].setBackground(Ui.round(on ? 0xFF2D6CDF : 0xFFF2F5FB, 14f, this));
        }
        float[] vals = {1.5f, 2f, 2.5f, 3f};
        for (int i = 0; i < strokeChips.length; i++) {
            boolean on = Math.abs(stroke - vals[i]) < 0.01f;
            strokeChips[i].setTextColor(on ? 0xFFFFFFFF : Ui.color("#2D6CDF"));
            strokeChips[i].setBackground(Ui.round(on ? 0xFF2D6CDF : 0xFFF2F5FB, 14f, this));
        }
        for (IconCell cell : cells) cell.invalidate();
        updateCount();
    }

    private void updateCount() {
        countView.setText(selected.isEmpty() ? "" : "مختار " + selected.size());
    }

    private void fill(String q) {
        List<Icons.Icon> res = Icons.search(this, q);
        grid.removeAllViews();
        cells.clear();
        int cols = 4;
        LinearLayout row = null;
        for (int i = 0; i < res.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = Ui.dp(this, 6);
                row.setLayoutParams(rlp);
                grid.addView(row);
            }
            Icons.Icon ic = res.get(i);
            LinearLayout cellBox = new LinearLayout(this);
            cellBox.setOrientation(LinearLayout.VERTICAL);
            cellBox.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(cellWidth,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.setMarginStart(Ui.dp(this, 3));
            blp.setMarginEnd(Ui.dp(this, 3));
            cellBox.setLayoutParams(blp);

            IconCell view = new IconCell(this, ic);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 54), Ui.dp(this, 54));
            view.setLayoutParams(vlp);
            cellBox.addView(view);
            TextView name = tv(ic.ar, 10.5f, Ui.color("#667085"), false);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(1);
            name.setPadding(0, Ui.dp(this, 4), 0, 0);
            cellBox.addView(name);

            cellBox.setOnClickListener(v -> {
                if (selected.containsKey(ic.name)) selected.remove(ic.name);
                else selected.put(ic.name, ic);
                view.invalidate();
                updateCount();
            });
            cellBox.setOnLongClickListener(v -> {
                selected.clear();
                selected.put(ic.name, ic);
                view.invalidate();
                updateCount();
                Ui.toast(this, "اختارت " + ic.ar + " — دوس حفظ");
                return true;
            });
            cells.add(view);
            row.addView(cellBox);
        }
        if (res.isEmpty()) {
            TextView empty = tv("مفيش أيقونة بالاسم ده — جرّب كلمة تانية زي «قلب» أو «ملف».",
                    13f, Ui.color("#667085"), false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 30), 0, 0);
            grid.addView(empty);
        }
        refreshStyle();
    }

    /** خلية أيقونة بترسم نفسها بالستايل الحالي. */
    private class IconCell extends View {
        private final Icons.Icon ic;

        IconCell(Context c, Icons.Icon ic) {
            super(c);
            this.ic = ic;
        }

        @Override
        protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float size = Math.min(w, h);
            Icons.draw(cv, ic, size, color, stroke, container, containerColor);
            if (selected.containsKey(ic.name)) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Ui.dp(IconStudioActivity.this, 2));
                p.setColor(0xFF12B886);
                cv.drawRoundRect(new android.graphics.RectF(1, 1, w - 1, h - 1),
                        Ui.dp(IconStudioActivity.this, 12), Ui.dp(IconStudioActivity.this, 12), p);
            }
        }
    }

    // ---------- التصدير ----------

    private List<Icons.Icon> picked() {
        List<Icons.Icon> list = new ArrayList<>(selected.values());
        return list;
    }

    private void export(final boolean svg) {
        final List<Icons.Icon> list = picked();
        if (list.isEmpty()) {
            Ui.toast(this, "اختار أيقونة الأول (دوس عليها)");
            return;
        }
        Ui.toast(this, "بصدّر " + list.size() + " أيقونة…");
        new Thread(() -> {
            int ok = 0;
            String lastName = null;
            for (Icons.Icon ic : list) {
                try {
                    byte[] data;
                    String name;
                    if (svg) {
                        data = Icons.svgText(ic, 512, color, stroke, container, containerColor)
                                .getBytes("UTF-8");
                        name = Exports.safeName("icon-" + ic.name, "svg");
                        Exports.saveBytes(this, name, "image/svg+xml", data);
                    } else {
                        data = Icons.pngBytes(ic, 512, color, stroke, container, containerColor);
                        if (data == null) continue;
                        name = Exports.safeName("icon-" + ic.name, "png");
                        Exports.saveBytes(this, name, "image/png", data);
                    }
                    ok++;
                    lastName = name;
                } catch (Exception ignored) {
                }
            }
            final int done = ok;
            final String ln = lastName;
            runOnUiThread(() -> Ui.toast(this, done == 0
                    ? "التصدير فشل"
                    : "اتحفظ " + done + " ملف في التنزيلات ومكتبة الملفات" + (ln == null ? "" : " (" + ln + ")")));
        }).start();
    }

    private void exportZip() {
        final List<Icons.Icon> list = picked();
        if (list.isEmpty()) {
            Ui.toast(this, "اختار أيقونات الأول (دوس على كل واحدة)");
            return;
        }
        Ui.toast(this, "بجهّز ZIP فيه " + list.size() + " أيقونة…");
        new Thread(() -> {
            String name = Exports.safeName("musaed-icons", "zip");
            boolean ok = false;
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                ZipOutputStream zos = new ZipOutputStream(bos);
                for (Icons.Icon ic : list) {
                    zos.putNextEntry(new ZipEntry(ic.name + ".svg"));
                    zos.write(Icons.svgText(ic, 512, color, stroke, container, containerColor)
                            .getBytes("UTF-8"));
                    zos.closeEntry();
                    byte[] png = Icons.pngBytes(ic, 256, color, stroke, container, containerColor);
                    if (png != null) {
                        zos.putNextEntry(new ZipEntry(ic.name + ".png"));
                        zos.write(png);
                        zos.closeEntry();
                    }
                }
                zos.putNextEntry(new ZipEntry("LICENSES.txt"));
                zos.write(Icons.LICENSE.getBytes("UTF-8"));
                zos.closeEntry();
                zos.close();
                Exports.saveBytes(this, name, "application/zip", bos.toByteArray());
                ok = true;
            } catch (Exception ignored) {
            }
            final boolean done = ok;
            runOnUiThread(() -> Ui.toast(this, done
                    ? "الـZIP جاهز في التنزيلات ومكتبة الملفات: " + name
                    : "مش قادر أعمل ZIP"));
        }).start();
    }
}
