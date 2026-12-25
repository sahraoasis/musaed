package com.mr.musaed;

import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract;

/** بحث بسيط في جهات الاتصال بالاسم. */
public final class Contacts {

    public static class Hit {
        public String name;
        public String number;
    }

    private Contacts() {}

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(android.Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static Hit find(Context c, String query) {
        if (query == null || query.trim().isEmpty()) return null;
        String q = query.trim();
        Hit soft = findNormalized(c, q);
        if (soft != null) return soft;
        try {
            Cursor cur = c.getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                    new String[]{"%" + q + "%"},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (cur == null) return null;
            try {
                if (cur.moveToFirst()) {
                    Hit h = new Hit();
                    h.name = cur.getString(0);
                    h.number = cur.getString(1);
                    return h;
                }
            } finally {
                cur.close();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** بحث متسامح مع الهمزات والتاء المربوطة (أحمد = احمد). */
    private static Hit findNormalized(Context c, String query) {
        String q = Commands.norm(query);
        if (q.isEmpty()) return null;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (cur == null) return null;
            int n = 0;
            Hit best = null;
            while (cur.moveToNext() && n < 4000) {
                n++;
                String name = cur.getString(0);
                String num = cur.getString(1);
                if (name == null || num == null) continue;
                String nn = Commands.norm(name);
                if (nn.equals(q)) {
                    Hit h = new Hit();
                    h.name = name;
                    h.number = num;
                    return h;
                }
                if (best == null && nn.contains(q)) {
                    best = new Hit();
                    best.name = name;
                    best.number = num;
                }
            }
            return best;
        } catch (Exception e) {
            return null;
        } finally {
            if (cur != null) cur.close();
        }
    }
}
