package com.mr.musaed;

import org.json.JSONArray;
import org.json.JSONObject;

/** فحص التحديث من GitHub Releases — قراءة فقط، بدون أي تنزيل تلقائي. */
public final class UpdateCheck {

    public static final String REPO = "sahraoasis/musaed";
    private static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";

    public static class Info {
        public String tag = "";
        public String url = "";
        public String notes = "";
    }

    private UpdateCheck() {}

    public static Info fetch() {
        try {
            Http.Res r = Http.get(API, 12000);
            if (r.ioError != null || r.code != 200 || r.body == null) return null;
            JSONObject j = new JSONObject(r.body);
            Info info = new Info();
            info.tag = j.optString("tag_name", "").trim();
            info.notes = j.optString("name", "").trim();
            info.url = j.optString("html_url", "").trim();
            JSONArray assets = j.optJSONArray("assets");
            for (int i = 0; assets != null && i < assets.length(); i++) {
                JSONObject a = assets.getJSONObject(i);
                String name = a.optString("name", "");
                String dl = a.optString("browser_download_url", "");
                if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".apk") && dl.startsWith("https://")) {
                    info.url = dl;
                    break;
                }
            }
            if (info.tag.isEmpty()) return null;
            return info;
        } catch (Exception e) {
            return null;
        }
    }

    public static String normalize(String v) {
        if (v == null) return "";
        String s = v.trim();
        while (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        return s;
    }

    /** true لو النسخة البعيدة أحدث من المحلية. */
    public static boolean isNewer(String remote, String local) {
        String[] a = normalize(remote).split("[.\\-+]");
        String[] b = normalize(local).split("[.\\-+]");
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? num(a[i]) : 0;
            int y = i < b.length ? num(b[i]) : 0;
            if (x > y) return true;
            if (x < y) return false;
        }
        return false;
    }

    private static int num(String s) {
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') d.append(c);
            else break;
        }
        if (d.length() == 0) return 0;
        try {
            return Integer.parseInt(d.toString());
        } catch (Exception e) {
            return 0;
        }
    }
}
