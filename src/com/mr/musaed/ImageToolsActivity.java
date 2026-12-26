package com.mr.musaed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** أدوات الصور: قص، تدوير، مقاس، سطوع/تباين، نص، حفظ ومشاركة — كله على الجهاز. */
public class ImageToolsActivity extends Activity {

    private static final int REQ_PICK = 501;
    private static final int MAX_SIDE = 3000;

    private ImageView preview;
    private CropView cropView;
    private Bitmap current;
    private final List<Bitmap> undo = new ArrayList<>();
    private boolean cropping = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(buildUi());
        String path = getIntent() == null ? null : getIntent().getStringExtra("image_path");
        if (path != null && !path.isEmpty()) {
            loadBitmap(Uri.fromFile(new java.io.File(path)));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        undo.clear();
    }

    private TextView tv(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.color("#101828"));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Ui.color("#101828"));
        int ph = Ui.dp(this, 12);
        header.setPadding(ph, Ui.dp(this, 10), ph, Ui.dp(this, 10));
        TextView back = tv("رجوع", 14f, Ui.color("#8AB4FF"), false);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setOnClickListener(v -> finish());
        header.addView(back);
        TextView title = tv("أدوات الصور", 17f, Color.WHITE, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 8));
        title.setLayoutParams(tlp);
        header.addView(title);
        root.addView(header);

        FrameLayout stage = new FrameLayout(this);
        preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setBackgroundColor(Ui.color("#0B1220"));
        stage.addView(preview, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        cropView = new CropView(this);
        cropView.setVisibility(View.GONE);
        stage.addView(cropView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(stage, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(ph, Ui.dp(this, 8), ph, Ui.dp(this, 10));
        root.addView(bar);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.VERTICAL);
        bar.addView(row1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(tools);
        tools.addView(toolButton("اختر صورة", v -> pickImage()));
        tools.addView(toolButton("قص", v -> startCrop()));
        tools.addView(toolButton("تدوير", v -> rotate()));
        tools.addView(toolButton("مقاس", v -> resize()));

        LinearLayout tools2 = new LinearLayout(this);
        tools2.setOrientation(LinearLayout.HORIZONTAL);
        tools2.setPadding(0, Ui.dp(this, 6), 0, 0);
        row1.addView(tools2);
        tools2.addView(toolButton("سطوع/تباين", v -> adjust()));
        tools2.addView(toolButton("نص", v -> addText()));
        tools2.addView(toolButton("تراجع", v -> doUndo()));
        tools2.addView(toolButton("حفظ", v -> save()));
        tools2.addView(toolButton("مشاركة", v -> share()));

        return root;
    }

    private TextView toolButton(String text, View.OnClickListener l) {
        TextView t = tv(text, 12.5f, Color.WHITE, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(0xFF1E2A44, 12f, this));
        int ph = Ui.dp(this, 12);
        int pv = Ui.dp(this, 9);
        t.setPadding(ph, pv, ph, pv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 6));
        t.setLayoutParams(lp);
        t.setOnClickListener(l);
        return t;
    }

    // ---------- اختيار الصورة ----------

    private void pickImage() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "اختار صورة"), REQ_PICK);
        } catch (Exception e) {
            Ui.toast(this, "مفيش تطبيق صور متاح");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) {
            loadBitmap(data.getData());
        }
    }

    private void loadBitmap(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in1 = getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in1, null, bounds);
            if (in1 != null) in1.close();
            int sample = 1;
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxSide / sample > MAX_SIDE) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            InputStream in2 = getContentResolver().openInputStream(uri);
            Bitmap bm = BitmapFactory.decodeStream(in2, null, opts);
            if (in2 != null) in2.close();
            if (bm == null) {
                Ui.toast(this, "مش قادر أقرا الصورة");
                return;
            }
            undo.clear();
            current = bm;
            showCurrent();
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أفتح الصورة");
        }
    }

    private void showCurrent() {
        preview.setImageBitmap(current);
        preview.setColorFilter(null);
        cropView.setBitmap(current);
    }

    private void pushUndo() {
        if (current == null) return;
        undo.add(current);
        while (undo.size() > 3) undo.remove(0);
    }

    private void doUndo() {
        if (undo.isEmpty()) {
            Ui.toast(this, "مفيش خطوة أتراجع عنها");
            return;
        }
        current = undo.remove(undo.size() - 1);
        showCurrent();
    }

    // ---------- القص ----------

    private void startCrop() {
        if (current == null) {
            Ui.toast(this, "اختار صورة الأول");
            return;
        }
        if (!cropping) {
            cropping = true;
            preview.setVisibility(View.GONE);
            cropView.setBitmap(current);
            cropView.setVisibility(View.VISIBLE);
            cropView.resetSelection();
            Ui.toast(this, "حرّك المربع وبعدين اضغط «قص» تاني");
        } else {
            Rect r = cropView.selectionInBitmap();
            if (r == null || r.width() < 8 || r.height() < 8) {
                Ui.toast(this, "حدد منطقة أكبر");
                return;
            }
            try {
                pushUndo();
                current = Bitmap.createBitmap(current, r.left, r.top, r.width(), r.height());
            } catch (Exception e) {
                Ui.toast(this, "مش قادر أقص الصورة");
            }
            cropping = false;
            cropView.setVisibility(View.GONE);
            preview.setVisibility(View.VISIBLE);
            showCurrent();
        }
    }

    // ---------- تدوير ----------

    private void rotate() {
        if (current == null) return;
        pushUndo();
        Matrix m = new Matrix();
        m.postRotate(90);
        current = Bitmap.createBitmap(current, 0, 0, current.getWidth(), current.getHeight(), m, true);
        showCurrent();
    }

    // ---------- مقاس ----------

    private void resize() {
        if (current == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final EditText w = new EditText(this);
        w.setHint("العرض");
        w.setInputType(InputType.TYPE_CLASS_NUMBER);
        w.setText(String.valueOf(current.getWidth()));
        final EditText h = new EditText(this);
        h.setHint("الطول");
        h.setInputType(InputType.TYPE_CLASS_NUMBER);
        h.setText(String.valueOf(current.getHeight()));
        box.addView(w);
        box.addView(h);
        new AlertDialog.Builder(this)
                .setTitle("المقاس (بكسل)")
                .setView(box)
                .setPositiveButton("تطبيق", (d, which) -> {
                    int nw = parseInt(w.getText().toString(), current.getWidth());
                    int nh = parseInt(h.getText().toString(), current.getHeight());
                    nw = Math.max(16, Math.min(4096, nw));
                    nh = Math.max(16, Math.min(4096, nh));
                    pushUndo();
                    current = Bitmap.createScaledBitmap(current, nw, nh, true);
                    showCurrent();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    // ---------- سطوع/تباين ----------

    private void adjust() {
        if (current == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final TextView lb = tv("السطوع: 0", 13f, Ui.color("#101828"), false);
        final SeekBar sb = new SeekBar(this);
        sb.setMax(200);
        sb.setProgress(100);
        final TextView lc = tv("التباين: 0", 13f, Ui.color("#101828"), false);
        final SeekBar sc = new SeekBar(this);
        sc.setMax(200);
        sc.setProgress(100);
        box.addView(lb);
        box.addView(sb);
        box.addView(lc);
        box.addView(sc);
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                int b = sb.getProgress() - 100;
                int c = sc.getProgress() - 100;
                lb.setText("السطوع: " + b);
                lc.setText("التباين: " + c);
                preview.setColorFilter(filter(b, c));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        };
        sb.setOnSeekBarChangeListener(l);
        sc.setOnSeekBarChangeListener(l);
        new AlertDialog.Builder(this)
                .setTitle("السطوع والتباين")
                .setView(box)
                .setPositiveButton("تطبيق", (d, which) -> {
                    int b = sb.getProgress() - 100;
                    int c = sc.getProgress() - 100;
                    pushUndo();
                    current = applyFilter(current, b, c);
                    showCurrent();
                })
                .setNegativeButton("إلغاء", (d, which) -> preview.setColorFilter(null))
                .show();
    }

    private ColorMatrixColorFilter filter(int brightness, int contrast) {
        float b = brightness * 1.2f;
        float c = 1f + contrast / 100f;
        ColorMatrix cm = new ColorMatrix();
        cm.set(new float[]{
                c, 0, 0, 0, b,
                0, c, 0, 0, b,
                0, 0, c, 0, b,
                0, 0, 0, 1, 0});
        return new ColorMatrixColorFilter(cm);
    }

    private Bitmap applyFilter(Bitmap src, int brightness, int contrast) {
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(out);
        Paint p = new Paint();
        p.setColorFilter(filter(brightness, contrast));
        cv.drawBitmap(src, 0, 0, p);
        return out;
    }

    // ---------- نص ----------

    private void addText() {
        if (current == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final EditText et = new EditText(this);
        et.setHint("النص اللي عايز تكتبه");
        box.addView(et);
        final TextView ls = tv("حجم النص: 40", 13f, Ui.color("#101828"), false);
        final SeekBar ss = new SeekBar(this);
        ss.setMax(150);
        ss.setProgress(40);
        ss.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int v, boolean f) {
                ls.setText("حجم النص: " + Math.max(10, v));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        box.addView(ls);
        box.addView(ss);
        new AlertDialog.Builder(this)
                .setTitle("كتابة نص على الصورة")
                .setView(box)
                .setPositiveButton("تطبيق", (d, which) -> {
                    String text = et.getText().toString().trim();
                    if (text.isEmpty()) return;
                    pushUndo();
                    current = drawText(current, text, Math.max(10, ss.getProgress()));
                    showCurrent();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private Bitmap drawText(Bitmap src, String text, int size) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        Canvas cv = new Canvas(out);
        Paint p = new Paint();
        p.setAntiAlias(true);
        p.setTextSize(size);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setShadowLayer(Math.max(2f, size / 12f), 0f, 0f, 0xCC000000);
        float x = out.getWidth() / 2f;
        float y = out.getHeight() - Math.max(size * 1.2f, 24f);
        cv.drawText(text, x, y, p);
        return out;
    }

    // ---------- حفظ ومشاركة ----------

    private byte[] currentBytes() throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        current.compress(Bitmap.CompressFormat.JPEG, 92, bos);
        return bos.toByteArray();
    }

    private void save() {
        if (current == null) {
            Ui.toast(this, "اختار صورة الأول");
            return;
        }
        try {
            final byte[] data = currentBytes();
            final String name = Exports.safeName("musaed-image", "jpg");
            if (Exports.needsLegacyPermission()
                    && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 77);
                return;
            }
            Exports.Saved s = Exports.saveBytes(this, name, "image/jpeg", data);
            Ui.toast(this, "اتحفظ في التنزيلات: " + s.name);
            offerShare(s.name, data, "image/jpeg");
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أحفظ: " + e.getMessage());
        }
    }

    private void share() {
        if (current == null) {
            Ui.toast(this, "اختار صورة الأول");
            return;
        }
        try {
            byte[] data = currentBytes();
            String name = Exports.safeName("musaed-image", "jpg");
            Uri u = Exports.stageForShare(this, name, data);
            Exports.share(this, u, "image/jpeg", "صورة من مساعدي");
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أشارك الصورة");
        }
    }

    private void offerShare(final String name, final byte[] data, final String mime) {
        new AlertDialog.Builder(this)
                .setMessage("اتحفظ في التنزيلات: " + name)
                .setPositiveButton("مشاركة", (d, w) -> {
                    try {
                        Uri u = Exports.stageForShare(this, name, data);
                        Exports.share(this, u, mime, "صورة من مساعدي");
                    } catch (Exception e) {
                        Ui.toast(this, "مش قادر أشارك");
                    }
                })
                .setNegativeButton("تمام", null)
                .show();
    }

    // ---------- عرض القص ----------

    /** طبقة القص: بترسم الصورة في النص وتختار مستطيل بالسحب. */
    static class CropView extends View {
        private Bitmap bm;
        private final RectF dest = new RectF();
        private final RectF sel = new RectF();
        private int mode = 0; // 0 لا شيء، 1 تحريك، 2 زاوية
        private int corner = -1;
        private float lastX, lastY;

        CropView(Context c) {
            super(c);
            setBackgroundColor(0xFF0B1220);
        }

        void setBitmap(Bitmap b) {
            bm = b;
            resetSelection();
        }

        void resetSelection() {
            computeDest();
            float w = dest.width() * 0.7f;
            float h = dest.height() * 0.7f;
            sel.set(dest.centerX() - w / 2, dest.centerY() - h / 2,
                    dest.centerX() + w / 2, dest.centerY() + h / 2);
            invalidate();
        }

        private void computeDest() {
            if (bm == null) return;
            float vw = getWidth(), vh = getHeight();
            if (vw == 0 || vh == 0) return;
            float scale = Math.min(vw / bm.getWidth(), vh / bm.getHeight());
            float w = bm.getWidth() * scale, h = bm.getHeight() * scale;
            dest.set((vw - w) / 2, (vh - h) / 2, (vw + w) / 2, (vh + h) / 2);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            computeDest();
            resetSelection();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (bm == null) return;
            canvas.drawBitmap(bm, null, dest, null);
            Paint dim = new Paint();
            dim.setColor(0x99000000);
            canvas.drawRect(dest.left, dest.top, dest.right, sel.top, dim);
            canvas.drawRect(dest.left, sel.bottom, dest.right, dest.bottom, dim);
            canvas.drawRect(dest.left, sel.top, sel.left, sel.bottom, dim);
            canvas.drawRect(sel.right, sel.top, dest.right, sel.bottom, dim);
            Paint border = new Paint();
            border.setColor(0xFFFFFFFF);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(3f);
            canvas.drawRect(sel, border);
            Paint handle = new Paint();
            handle.setColor(0xFF4F7DF3);
            float r = 14f;
            canvas.drawCircle(sel.left, sel.top, r, handle);
            canvas.drawCircle(sel.right, sel.top, r, handle);
            canvas.drawCircle(sel.left, sel.bottom, r, handle);
            canvas.drawCircle(sel.right, sel.bottom, r, handle);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    corner = nearCorner(x, y);
                    if (corner >= 0) {
                        mode = 2;
                    } else if (sel.contains(x, y)) {
                        mode = 1;
                    } else {
                        mode = 0;
                    }
                    lastX = x;
                    lastY = y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = x - lastX, dy = y - lastY;
                    if (mode == 1) {
                        sel.offset(dx, dy);
                        clampSel();
                    } else if (mode == 2) {
                        resizeByCorner(corner, x, y);
                    }
                    lastX = x;
                    lastY = y;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    mode = 0;
                    corner = -1;
                    return true;
            }
            return super.onTouchEvent(e);
        }

        private void resizeByCorner(int c, float x, float y) {
            float nx = Math.max(dest.left, Math.min(dest.right, x));
            float ny = Math.max(dest.top, Math.min(dest.bottom, y));
            if (c == 0) sel.left = Math.min(nx, sel.right - 40);
            if (c == 1) sel.right = Math.max(nx, sel.left + 40);
            if (c == 2) sel.left = Math.min(nx, sel.right - 40);
            if (c == 3) sel.right = Math.max(nx, sel.left + 40);
            if (c == 0 || c == 2) sel.top = Math.min(ny, sel.bottom - 40);
            if (c == 1 || c == 3) sel.bottom = Math.max(ny, sel.top + 40);
        }

        private void clampSel() {
            if (sel.left < dest.left) sel.offset(dest.left - sel.left, 0);
            if (sel.right > dest.right) sel.offset(dest.right - sel.right, 0);
            if (sel.top < dest.top) sel.offset(0, dest.top - sel.top);
            if (sel.bottom > dest.bottom) sel.offset(0, dest.bottom - sel.bottom);
        }

        private int nearCorner(float x, float y) {
            float t = 60f;
            if (Math.abs(x - sel.left) < t && Math.abs(y - sel.top) < t) return 0;
            if (Math.abs(x - sel.right) < t && Math.abs(y - sel.top) < t) return 1;
            if (Math.abs(x - sel.left) < t && Math.abs(y - sel.bottom) < t) return 2;
            if (Math.abs(x - sel.right) < t && Math.abs(y - sel.bottom) < t) return 3;
            return -1;
        }

        Rect selectionInBitmap() {
            if (bm == null || dest.width() <= 0) return null;
            float scale = dest.width() / bm.getWidth();
            int l = Math.round((sel.left - dest.left) / scale);
            int t = Math.round((sel.top - dest.top) / scale);
            int r = Math.round((sel.right - dest.left) / scale);
            int b = Math.round((sel.bottom - dest.top) / scale);
            l = Math.max(0, Math.min(bm.getWidth() - 1, l));
            t = Math.max(0, Math.min(bm.getHeight() - 1, t));
            r = Math.max(l + 1, Math.min(bm.getWidth(), r));
            b = Math.max(t + 1, Math.min(bm.getHeight(), b));
            return new Rect(l, t, r, b);
        }
    }
}
