package com.mr.musaed;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** مكتبة الملفات: كل صورة أو شيت أو مستند أو تصميم اتعمل في التطبيق، جاهز للفتح والمشاركة. */
public class FilesActivity extends Activity {

    private LinearLayout list;
    private TextView summary;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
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
        TextView title = tv("ملفاتي", 21f, Ui.color("#101828"), true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(this, 10));
        title.setLayoutParams(tlp);
        row.addView(title);
        header.addView(row);

        summary = tv("", 12.5f, Ui.color("#667085"), false);
        summary.setPadding(0, Ui.dp(this, 8), 0, 0);
        header.addView(summary);
        root.addView(header);

        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(ph, Ui.dp(this, 12), ph, Ui.dp(this, 12));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private void render() {
        list.removeAllViews();
        List<Library.Item> items = Library.list(this);
        long total = 0;
        for (Library.Item it : items) total += it.size;
        summary.setText(items.isEmpty()
                ? "أي ملف تعمله في مساعدي (صورة، شيت، مستند، أيقونات) بيتحفظ هنا تلقائيًا."
                : items.size() + " ملف · " + Library.humanSize(total)
                + " · بيتحفظوا جوه التطبيق وبيظهروا في المزامنة");

        if (items.isEmpty()) {
            TextView empty = tv("لسه مفيش ملفات.\nاطلب صورة أو شيت أو مستند من الشاشة الرئيسية، أو نزّل أيقونة من استوديو الأيقونات.",
                    13.5f, Ui.color("#667085"), false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 40), 0, 0);
            list.addView(empty);
            return;
        }
        for (Library.Item it : items) list.addView(card(it));
    }

    private View card(final Library.Item it) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.round(0xFFFFFFFF, 16f, this));
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(clp);

        boolean image = it.mime.startsWith("image/");
        if (image) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 46), Ui.dp(this, 46));
            ilp.setMarginEnd(Ui.dp(this, 10));
            iv.setLayoutParams(ilp);
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 8;
                Bitmap bm = BitmapFactory.decodeFile(Library.fileOf(this, it.id).getAbsolutePath(), o);
                if (bm != null) iv.setImageBitmap(bm);
            } catch (Exception ignored) {
            }
            card.addView(iv);
        } else {
            TextView badge = tv(extLabel(it.name), 11.5f, Ui.color("#2D6CDF"), true);
            badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(0xFFE7EEFC, 12f, this));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    Ui.dp(this, 46), Ui.dp(this, 46));
            blp.setMarginEnd(Ui.dp(this, 10));
            badge.setLayoutParams(blp);
            card.addView(badge);
        }

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView name = tv(it.name, 13f, Ui.color("#101828"), true);
        name.setMaxLines(2);
        mid.addView(name);
        String date = new SimpleDateFormat("d MMM yyyy · h:mm a", new Locale("ar"))
                .format(new Date(it.ts));
        TextView meta = tv(Library.humanSize(it.size) + " · " + date, 11.5f,
                Ui.color("#667085"), false);
        meta.setPadding(0, Ui.dp(this, 3), 0, 0);
        mid.addView(meta);
        card.addView(mid);

        TextView open = tv("فتح", 12f, Ui.color("#2D6CDF"), true);
        open.setGravity(Gravity.CENTER);
        open.setBackground(Ui.round(0xFFF2F5FB, 12f, this));
        open.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        open.setOnClickListener(v -> open(it));
        card.addView(open);

        card.setOnLongClickListener(v -> {
            showActions(it);
            return true;
        });
        return card;
    }

    private String extLabel(String name) {
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toUpperCase(Locale.US);
        if (ext.length() > 4) ext = ext.substring(0, 4);
        return ext.isEmpty() ? "ملف" : ext;
    }

    private void showActions(final Library.Item it) {
        final String[] acts = {"فتح", "مشاركة", "حذف"};
        new AlertDialog.Builder(this)
                .setTitle(it.name)
                .setItems(acts, (d, which) -> {
                    if (which == 0) open(it);
                    else if (which == 1) share(it);
                    else Ui.confirm(this, "أحذف " + it.name + " من مكتبة الملفات؟", "احذف", () -> {
                        Library.delete(this, it.id);
                        render();
                    }, () -> {
                    });
                })
                .show();
    }

    private Uri stage(Library.Item it) throws Exception {
        byte[] data = Library.bytes(this, it.id);
        if (data == null) throw new Exception("الملف مش موجود");
        File f = new File(ShareProvider.dir(this), it.name);
        java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
        fos.write(data);
        fos.flush();
        fos.close();
        return ShareProvider.uriFor(it.name);
    }

    private void open(Library.Item it) {
        if (it.mime.startsWith("image/")) {
            Intent i = new Intent(this, ImageToolsActivity.class);
            i.putExtra("image_path", Library.fileOf(this, it.id).getAbsolutePath());
            startActivity(i);
            return;
        }
        try {
            Uri uri = stage(it);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, it.mime.isEmpty() ? Exports.mimeFor(it.name) : it.mime);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) {
            Ui.toast(this, "مفيش تطبيق بيفتح النوع ده — جرّب «مشاركة».");
        }
    }

    private void share(Library.Item it) {
        try {
            Uri uri = stage(it);
            Exports.share(this, uri, it.mime.isEmpty() ? Exports.mimeFor(it.name) : it.mime, it.name);
        } catch (Exception e) {
            Ui.toast(this, "مش قادر أجهّز الملف للمشاركة");
        }
    }
}
