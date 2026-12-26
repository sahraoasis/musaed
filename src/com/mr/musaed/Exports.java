package com.mr.musaed;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** حفظ الملفات في التنزيلات (MediaStore) والمشاركة — كله أوفلاين. */
public final class Exports {

    public static class Saved {
        public String name;
        public Uri uri;
        public String path;
    }

    private Exports() {}

    public static String stamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
    }

    public static String safeName(String base, String ext) {
        String b = base == null ? "" : base.trim();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < b.length() && sb.length() < 40; i++) {
            char c = b.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_') sb.append(c);
            else if (c == ' ') sb.append('_');
        }
        if (sb.length() == 0) sb.append("musaed");
        return sb + "-" + stamp() + "." + ext;
    }

    public static boolean needsLegacyPermission() {
        return Build.VERSION.SDK_INT < 29;
    }

    public static Saved saveBytes(Context c, String fileName, String mime, byte[] data) throws Exception {
        Saved s = new Saved();
        s.name = fileName;
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("مش قادر أعمل ملف في التنزيلات");
            OutputStream os = c.getContentResolver().openOutputStream(uri);
            if (os == null) throw new Exception("مش قادر أكتب الملف");
            os.write(data);
            os.flush();
            os.close();
            s.uri = uri;
            s.path = "Download/" + fileName;
            Library.add(c, fileName, mime, data);
            return s;
        }
        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("مش قادر أوصل لمجلد التنزيلات");
        File f = new File(dir, fileName);
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(data);
        fos.flush();
        fos.close();
        MediaScannerConnection.scanFile(c, new String[]{f.getAbsolutePath()}, new String[]{mime}, null);
        s.uri = Uri.fromFile(f);
        s.path = f.getAbsolutePath();
        Library.add(c, fileName, mime, data);
        return s;
    }

    public static Saved saveText(Context c, String baseName, String ext, String mime, String text) throws Exception {
        return saveBytes(c, safeName(baseName, ext), mime, (text == null ? "" : text).getBytes("UTF-8"));
    }

    public static Saved saveTableXlsx(Context c, TableParser.Table t, String baseName) throws Exception {
        return saveBytes(c, safeName(baseName, "xlsx"),
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                XlsxWriter.build(t));
    }

    public static Saved saveTableCsv(Context c, TableParser.Table t, String baseName) throws Exception {
        return saveBytes(c, safeName(baseName, "csv"), "text/csv", csvBytes(t));
    }

    public static Saved savePdf(Context c, String baseName, String title, String body) throws Exception {
        return saveBytes(c, safeName(baseName, "pdf"), "application/pdf", pdfBytes(title, body));
    }

    public static byte[] csvBytes(TableParser.Table t) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        StringBuilder sb = new StringBuilder();
        sb.append(csvRow(t.headers)).append("\r\n");
        for (int i = 0; i < t.rows.size(); i++) {
            List<String> r = t.rows.get(i);
            List<String> out = new ArrayList<>();
            for (int c = 0; c < r.size(); c++) out.add(Sheet.display(t, i, c));
            sb.append(csvRow(out)).append("\r\n");
        }
        bos.write(sb.toString().getBytes("UTF-8"));
        return bos.toByteArray();
    }

    private static String csvRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            String v = cells.get(i) == null ? "" : cells.get(i);
            if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
                sb.append('"').append(v.replace("\"", "\"\"")).append('"');
            } else {
                sb.append(v);
            }
        }
        return sb.toString();
    }

    /** PDF بسيط عبر PdfDocument المدمج: عنوان + نص ملفوف على صفحات A4. */
    public static byte[] pdfBytes(String title, String body) throws Exception {
        PdfDocument doc = new PdfDocument();
        int W = 595, H = 842, M = 40;
        Paint tp = new Paint();
        tp.setAntiAlias(true);
        tp.setTextSize(16f);
        tp.setColor(Color.BLACK);
        tp.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tp.setTextAlign(Paint.Align.RIGHT);
        Paint p = new Paint();
        p.setAntiAlias(true);
        p.setTextSize(11f);
        p.setColor(Color.DKGRAY);
        p.setTextAlign(Paint.Align.RIGHT);

        List<String> lines = wrap(title == null ? "" : title, tp, W - 2 * M);
        lines.add("");
        lines.addAll(wrap(body == null ? "" : body, p, W - 2 * M));

        float lineH = 16f;
        int perPage = (int) ((H - 2 * M) / lineH);
        int idx = 0;
        int page = 1;
        while (idx < lines.size() || page == 1) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, page).create();
            PdfDocument.Page pg = doc.startPage(info);
            Canvas cv = pg.getCanvas();
            cv.drawColor(Color.WHITE);
            float y = M + 14;
            int count = 0;
            boolean first = true;
            while (idx < lines.size() && count < perPage) {
                String line = lines.get(idx);
                if (first) {
                    cv.drawText(line, W - M, y, tp);
                    first = false;
                } else {
                    cv.drawText(line, W - M, y, p);
                }
                y += lineH;
                idx++;
                count++;
            }
            doc.finishPage(pg);
            page++;
            if (idx >= lines.size()) break;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        doc.writeTo(bos);
        doc.close();
        return bos.toByteArray();
    }


    /** PDF لجدول: شبكة حقيقية بعناوين ملونة، من اليمين للشمال، مع تكرار العنوان في كل صفحة. */
    public static byte[] pdfTableBytes(String title, TableParser.Table t) throws Exception {
        PdfDocument doc = new PdfDocument();
        int W = 595, H = 842, M = 28;
        int cols = Math.max(1, t.cols());
        float tableW = W - 2 * M;
        float colW = tableW / cols;

        Paint head = new Paint();
        head.setAntiAlias(true);
        head.setTextSize(9.5f);
        head.setColor(Color.rgb(29, 41, 57));
        head.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        Paint body = new Paint();
        body.setAntiAlias(true);
        body.setTextSize(9.5f);
        body.setColor(Color.rgb(52, 64, 84));
        Paint totalPaint = new Paint(body);
        totalPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        totalPaint.setColor(Color.rgb(16, 24, 40));
        Paint grid = new Paint();
        grid.setColor(Color.rgb(199, 206, 219));
        grid.setStrokeWidth(0.6f);
        Paint fillHead = new Paint();
        fillHead.setColor(Color.rgb(232, 238, 252));
        Paint fillTotal = new Paint();
        fillTotal.setColor(Color.rgb(242, 244, 247));
        Paint titlePaint = new Paint();
        titlePaint.setAntiAlias(true);
        titlePaint.setTextSize(14f);
        titlePaint.setColor(Color.rgb(16, 24, 40));
        titlePaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titlePaint.setTextAlign(Paint.Align.RIGHT);

        int pageNo = 1;
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, pageNo).create();
        PdfDocument.Page pg = doc.startPage(info);
        Canvas cv = pg.getCanvas();
        cv.drawColor(Color.WHITE);
        float y = M + 12;
        if (title != null && !title.trim().isEmpty()) {
            cv.drawText(title, W - M, y, titlePaint);
            y += 20;
        }

        float[] widths = new float[cols];
        for (int c = 0; c < cols; c++) widths[c] = colW;

        // صف العناوين
        List<List<String>> headLines = new ArrayList<>();
        float headH = 0;
        for (int c = 0; c < cols; c++) {
            String h = c < t.headers.size() && t.headers.get(c) != null ? t.headers.get(c) : "";
            List<String> lines = wrap(h, head, widths[c] - 8);
            headLines.add(lines);
            headH = Math.max(headH, lines.size() * 12f + 8);
        }

        for (int i = 0; i < t.rows.size(); i++) {
            List<String> row = t.rows.get(i);
            boolean totals = i == t.totalsRow;
            Paint p = totals ? totalPaint : body;
            List<List<String>> cellLines = new ArrayList<>();
            float rowH = 0;
            for (int c = 0; c < cols; c++) {
                String v = c < row.size() ? Sheet.display(t, i, c) : "";
                List<String> lines = wrap(v, p, widths[c] - 8);
                cellLines.add(lines);
                rowH = Math.max(rowH, lines.size() * 12f + 8);
            }
            if (y + rowH > H - M) {
                doc.finishPage(pg);
                pageNo++;
                info = new PdfDocument.PageInfo.Builder(W, H, pageNo).create();
                pg = doc.startPage(info);
                cv = pg.getCanvas();
                cv.drawColor(Color.WHITE);
                y = M + 12;
                y = drawHeadRow(cv, t, cols, widths, headLines, headH, y, W, M, fillHead, grid, head);
            }
            if (y == M + 12) {
                y = drawHeadRow(cv, t, cols, widths, headLines, headH, y, W, M, fillHead, grid, head);
            }
            // خلفية صف الإجمالي
            if (totals) {
                float left = W - M - tableW;
                cv.drawRect(left, y, W - M, y + rowH, fillTotal);
            }
            for (int c = 0; c < cols; c++) {
                float right = W - M - c * colW;
                float left = right - colW;
                List<String> lines = cellLines.get(c);
                float ty = y + 12;
                for (String line : lines) {
                    cv.drawText(line, right - 4, ty, p);
                    ty += 12f;
                }
                cv.drawLine(left, y, left, y + rowH, grid);
                cv.drawLine(right, y, right, y + rowH, grid);
            }
            cv.drawLine(W - M - tableW, y, W - M, y, grid);
            y += rowH;
            cv.drawLine(W - M - tableW, y, W - M, y, grid);
        }
        doc.finishPage(pg);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        doc.writeTo(bos);
        doc.close();
        return bos.toByteArray();
    }

    private static float drawHeadRow(Canvas cv, TableParser.Table t, int cols, float[] widths,
                                     List<List<String>> headLines, float headH, float y,
                                     int W, int M, Paint fillHead, Paint grid, Paint head) {
        float tableW = W - 2 * M;
        float colW = tableW / cols;
        cv.drawRect(W - M - tableW, y, W - M, y + headH, fillHead);
        for (int c = 0; c < cols; c++) {
            float right = W - M - c * colW;
            float left = right - colW;
            float ty = y + 12;
            for (String line : headLines.get(c)) {
                cv.drawText(line, right - 4, ty, head);
                ty += 12f;
            }
            cv.drawLine(left, y, left, y + headH, grid);
            cv.drawLine(right, y, right, y + headH, grid);
        }
        cv.drawLine(W - M - tableW, y, W - M, y, grid);
        cv.drawLine(W - M - tableW, y + headH, W - M, y + headH, grid);
        return y + headH;
    }

    private static List<String> wrap(String text, Paint paint, float maxWidth) {
        List<String> out = new ArrayList<>();
        String[] paragraphs = text.replace("\r", "").split("\n", -1);
        for (String para : paragraphs) {
            if (para.trim().isEmpty()) {
                out.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String candidate = line.length() == 0 ? word : (line + " " + word);
                if (paint.measureText(candidate) <= maxWidth) {
                    line.setLength(0);
                    line.append(candidate);
                } else {
                    if (line.length() > 0) out.add(line.toString());
                    line.setLength(0);
                    line.append(word);
                }
            }
            if (line.length() > 0) out.add(line.toString());
        }
        return out;
    }

    public static Uri stageForShare(Context c, String fileName, byte[] data) throws Exception {
        File f = new File(ShareProvider.dir(c), fileName);
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(data);
        fos.flush();
        fos.close();
        return ShareProvider.uriFor(fileName);
    }

    public static void share(Context c, Uri uri, String mime, String subject) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, uri);
        if (subject != null) i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        Intent chooser = Intent.createChooser(i, "مشاركة الملف");
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(chooser);
    }

    public static String mimeFor(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".csv")) return "text/csv";
        if (n.endsWith(".zip")) return "application/zip";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        return "text/plain";
    }
}