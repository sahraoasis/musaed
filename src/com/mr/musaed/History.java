package com.mr.musaed;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** سجل بسيط لآخر الأوامر والردود (آخر 40). */
public class History {

    public static class Item {
        public String q;
        public String a;
        public long t;
    }

    private static final int MAX = 40;

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("musaed_hist", Context.MODE_PRIVATE);
    }

    public static List<Item> load(Context c) {
        List<Item> out = new ArrayList<>();
        try {
            String raw = sp(c).getString("items", "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.q = o.optString("q");
                it.a = o.optString("a");
                it.t = o.optLong("t");
                out.add(it);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void add(Context c, String q, String a) {
        List<Item> items = load(c);
        Item it = new Item();
        it.q = q;
        it.a = a;
        it.t = System.currentTimeMillis();
        items.add(0, it);
        while (items.size() > MAX) items.remove(items.size() - 1);
        JSONArray arr = new JSONArray();
        for (Item i : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("q", i.q);
                o.put("a", i.a);
                o.put("t", i.t);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        sp(c).edit().putString("items", arr.toString()).apply();
    }

    public static void clear(Context c) {
        sp(c).edit().putString("items", "[]").apply();
    }

    public static void save(Context c, List<Item> items) {
        JSONArray arr = new JSONArray();
        for (Item i : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("q", i.q);
                o.put("a", i.a);
                o.put("t", i.t);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        sp(c).edit().putString("items", arr.toString()).apply();
    }
}
