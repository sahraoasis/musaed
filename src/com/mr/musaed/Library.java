package com.mr.musaed;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** مكتبة الملفات: كل صورة/شيت/مستند/تصميم بيتحفظ هنا ويفضل قابل للفتح والمشاركة. */
public final class Library {

    public static class Item {
        public String id;
        public String name;
        public String mime;
        public long size;
        public long ts;
    }

    private static final int MAX_ITEMS = 300;
    private static final long MAX_BYTES = 80L * 1024 * 1024;

    private Library() {}

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "library");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static File indexFile(Context c) {
        return new File(dir(c), "index.json");
    }

    public static File fileOf(Context c, String id) {
        return new File(dir(c), id);
    }

    public static synchronized List<Item> list(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            File f = indexFile(c);
            if (!f.exists()) return out;
            String json = new String(readAll(f), "UTF-8");
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Item it = new Item();
                it.id = o.optString("id", "");
                it.name = o.optString("name", "");
                it.mime = o.optString("mime", "");
                it.size = o.optLong("size", 0);
                it.ts = o.optLong("ts", 0);
                if (it.id.isEmpty()) continue;
                File f2 = fileOf(c, it.id);
                if (!f2.exists()) continue;
                it.size = f2.length();
                out.add(it);
            }
        } catch (Exception ignored) {
        }
        out.sort((x, y) -> Long.compare(y.ts, x.ts));
        return out;
    }

    private static void saveIndex(Context c, List<Item> items) {
        try {
            JSONArray a = new JSONArray();
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("name", it.name);
                o.put("mime", it.mime);
                o.put("size", it.size);
                o.put("ts", it.ts);
                a.put(o);
            }
            FileOutputStream fos = new FileOutputStream(indexFile(c));
            fos.write(a.toString().getBytes("UTF-8"));
            fos.flush();
            fos.close();
        } catch (Exception ignored) {
        }
    }

    /** يضيف الملف للمكتبة. بيرجع null لو فشل — الحفظ الأساسي مش بيتأثر. */
    public static synchronized Item add(Context c, String name, String mime, byte[] data) {
        if (data == null || data.length == 0) return null;
        try {
            String clean = clean(name);
            String id = System.currentTimeMillis() + "-" + Math.abs((clean + data.length).hashCode() % 99991) + "-" + clean;
            File f = new File(dir(c), id);
            FileOutputStream fos = new FileOutputStream(f);
            fos.write(data);
            fos.flush();
            fos.close();
            Item it = new Item();
            it.id = id;
            it.name = clean;
            it.mime = mime == null ? "" : mime;
            it.size = data.length;
            it.ts = System.currentTimeMillis();
            List<Item> all = list(c);
            all.add(0, it);
            trim(c, all);
            saveIndex(c, all);
            return it;
        } catch (Exception e) {
            return null;
        }
    }

    private static void trim(Context c, List<Item> all) {
        long total = 0;
        List<Item> keep = new ArrayList<>();
        for (Item it : all) {
            total += it.size;
            if (keep.size() < MAX_ITEMS && total <= MAX_BYTES) keep.add(it);
            else fileOf(c, it.id).delete();
        }
        all.clear();
        all.addAll(keep);
    }

    public static synchronized boolean delete(Context c, String id) {
        try {
            fileOf(c, id).delete();
            List<Item> all = list(c);
            List<Item> keep = new ArrayList<>();
            for (Item it : all) if (!it.id.equals(id)) keep.add(it);
            saveIndex(c, keep);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static byte[] bytes(Context c, String id) {
        try {
            File f = fileOf(c, id);
            if (!f.exists()) return null;
            return readAll(f);
        } catch (Exception e) {
            return null;
        }
    }

    private static byte[] readAll(File f) throws Exception {
        InputStream is = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int r;
        while ((r = is.read(buf)) > 0) bos.write(buf, 0, r);
        is.close();
        return bos.toByteArray();
    }

    private static String clean(String name) {
        String n = name == null ? "" : name.trim();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length() && sb.length() < 60; i++) {
            char ch = n.charAt(i);
            if (ch == '/' || ch == '\\' || ch == ':' || ch == 0) sb.append('_');
            else sb.append(ch);
        }
        if (sb.length() == 0) sb.append("musaed-file");
        return sb.toString();
    }

    public static String humanSize(long bytes) {
        if (bytes < 1024) return bytes + " بايت";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.US, "%.0f ك.ب", bytes / 1024.0);
        return String.format(java.util.Locale.US, "%.1f م.ب", bytes / (1024.0 * 1024.0));
    }
}
