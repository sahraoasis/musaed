package com.mr.musaed;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("musaed", Context.MODE_PRIVATE);
    }

    public String defaultProvider() {
        String v = sp.getString("provider", "");
        if (v == null || v.isEmpty()) return "gemini";
        return v;
    }

    public void setDefaultProvider(String id) {
        sp.edit().putString("provider", id).apply();
    }

    public String apiKey(String id) {
        return Crypto.dec(sp.getString("key_" + id, ""));
    }

    public void setApiKey(String id, String value) {
        sp.edit().putString("key_" + id, Crypto.enc(value == null ? "" : value.trim())).apply();
    }

    public boolean hasKey(String id) {
        return !apiKey(id).isEmpty();
    }

    public String model(String id) {
        String m = sp.getString("model_" + id, "");
        if (m == null || m.trim().isEmpty()) return Providers.get(id).model;
        return m.trim();
    }

    public void setModel(String id, String m) {
        sp.edit().putString("model_" + id, m == null ? "" : m.trim()).apply();
    }

    public String logoState() {
        String v = sp.getString("logo_state", "");
        return v == null ? "" : v;
    }

    public void setLogoState(String v) {
        sp.edit().putString("logo_state", v == null ? "" : v).apply();
    }

    public String pendingLogoName() {
        String v = sp.getString("pending_logo_name", "");
        return v == null ? "" : v.trim();
    }

    public void setPendingLogoName(String v) {
        sp.edit().putString("pending_logo_name", v == null ? "" : v.trim()).apply();
    }

    public boolean logoAi() {
        return sp.getBoolean("logo_ai", true);
    }

    public void setLogoAi(boolean v) {
        sp.edit().putBoolean("logo_ai", v).apply();
    }

    public String logoImageModel() {
        String m = sp.getString("logo_img_model", "");
        return m == null ? "" : m.trim();
    }

    public String logoImageModelRaw() {
        String m = sp.getString("logo_img_model", "");
        return m == null ? "" : m.trim();
    }

    public void setLogoImageModel(String m) {
        sp.edit().putString("logo_img_model", m == null ? "" : m.trim()).apply();
    }

    public boolean ttsOn() {
        return sp.getBoolean("tts", true);
    }

    public void setTtsOn(boolean on) {
        sp.edit().putBoolean("tts", on).apply();
    }

    public boolean webDesktop() {
        return sp.getBoolean("web_desktop", false);
    }

    public void setWebDesktop(boolean v) {
        sp.edit().putBoolean("web_desktop", v).apply();
    }

    public java.util.List<Sites.Site> customSites() {
        java.util.List<Sites.Site> out = new java.util.ArrayList<>();
        String raw = sp.getString("custom_sites", "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            org.json.JSONArray arr = new org.json.JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String url = o.optString("url", "");
                String name = o.optString("name", "");
                if (url.isEmpty()) continue;
                out.add(Sites.custom(name, url));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public void addCustomSite(String name, String url) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("custom_sites", "[]"));
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("name", name);
            o.put("url", url.startsWith("http") ? url : "https://" + url);
            arr.put(o);
            sp.edit().putString("custom_sites", arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public void removeCustomSite(String url) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray(sp.getString("custom_sites", "[]"));
            org.json.JSONArray out = new org.json.JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o != null && !o.optString("url", "").equals(url)) out.put(o);
            }
            sp.edit().putString("custom_sites", out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public boolean webAds() {
        return sp.getBoolean("web_ads", true);
    }

    public void setWebAds(boolean v) {
        sp.edit().putBoolean("web_ads", v).apply();
    }

    public boolean siteVisited(String id) {
        return sp.getBoolean("site_" + id, false);
    }

    public void setSiteVisited(String id) {
        sp.edit().putBoolean("site_" + id, true).apply();
    }

    public String webSite() {
        String v = sp.getString("webs", "chatgpt");
        return v == null ? "chatgpt" : v;
    }

    public void setWebSite(String v) {
        sp.edit().putString("webs", v).apply();
    }

    public String city() {
        String v = sp.getString("city", "القاهرة");
        return (v == null || v.trim().isEmpty()) ? "القاهرة" : v.trim();
    }

    public void setCity(String v) {
        sp.edit().putString("city", v).apply();
    }

    public long updateCheckedAt() {
        return sp.getLong("upd_at", 0L);
    }

    public void setUpdateCheckedAt(long t) {
        sp.edit().putLong("upd_at", t).apply();
    }

    public String updateTag() {
        return sp.getString("upd_tag", "");
    }

    public String updateUrl() {
        return sp.getString("upd_url", "");
    }

    public void setUpdate(String tag, String url) {
        sp.edit().putString("upd_tag", tag == null ? "" : tag)
                .putString("upd_url", url == null ? "" : url).apply();
    }

    public void clearUpdate() {
        sp.edit().remove("upd_tag").remove("upd_url").apply();
    }

    public int aiTimeoutSec() {
        int v = sp.getInt("ai_timeout", 120);
        if (v < 30) v = 30;
        if (v > 300) v = 300;
        return v;
    }

    public void setAiTimeoutSec(int sec) {
        if (sec < 30) sec = 30;
        if (sec > 300) sec = 300;
        sp.edit().putInt("ai_timeout", sec).apply();
    }

    /** ترحيل مرة واحدة: يرجّع موديل جيميني الافتراضي القديم للافتراضي الجديد الأسرع. */
    public void migrateDefaults() {
        if (sp.getBoolean("mig_102", false)) return;
        String m = sp.getString("model_gemini", "");
        if ("gemini-flash-latest".equals(m) || "gemini-2.5-flash".equals(m)) {
            sp.edit().putString("model_gemini", "").apply();
        }
        sp.edit().putBoolean("mig_102", true).apply();
    }

    public boolean ensembleOn() {
        return sp.getBoolean("ensemble", true);
    }

    public void setEnsembleOn(boolean on) {
        sp.edit().putBoolean("ensemble", on).apply();
    }

    // ---------- المزامنة ----------
    public String syncToken() {
        return Crypto.dec(sp.getString("sync_tok", ""));
    }

    public String syncOwner() {
        return sp.getString("sync_owner", "");
    }

    public String syncKey() {
        return Crypto.dec(sp.getString("sync_key", ""));
    }

    public void setSync(String token, String owner, String key) {
        sp.edit()
                .putString("sync_tok", Crypto.enc(token))
                .putString("sync_owner", owner)
                .putString("sync_key", Crypto.enc(key))
                .apply();
    }

    public void clearSync() {
        sp.edit().remove("sync_tok").remove("sync_owner").remove("sync_key")
                .remove("sync_sha").remove("sync_at").apply();
    }

    public String syncSha() {
        return sp.getString("sync_sha", "");
    }

    public void setSyncSha(String sha) {
        sp.edit().putString("sync_sha", sha == null ? "" : sha).apply();
    }

    public String iconFav() {
        return sp.getString("icon_fav", "");
    }

    public void setIconFav(String v) {
        sp.edit().putString("icon_fav", v == null ? "" : v).apply();
    }

    public String iconRecent() {
        return sp.getString("icon_recent", "");
    }

    public void setIconRecent(String v) {
        sp.edit().putString("icon_recent", v == null ? "" : v).apply();
    }

    public long syncAt() {
        return sp.getLong("sync_at", 0L);
    }

    public void setSyncAt(long t) {
        sp.edit().putLong("sync_at", t).apply();
    }
}
