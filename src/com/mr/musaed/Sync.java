package com.mr.musaed;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** مزامنة مشفّرة بين التطبيق والمتصفح عبر ملف واحد في حساب GitHub الخاص بالمستخدم. */
public final class Sync {

    public static final String PREFIX = "MSD1.";

    private Sync() {}

    public static boolean isLinked(Prefs p) {
        return !p.syncToken().isEmpty() && !p.syncOwner().isEmpty() && !p.syncKey().isEmpty();
    }

    public static String pairingCode(Prefs p) {
        try {
            JSONObject o = new JSONObject();
            o.put("v", 1);
            o.put("o", p.syncOwner());
            o.put("r", GitHubSync.REPO_NAME);
            o.put("p", GitHubSync.FILE_PATH);
            o.put("t", p.syncToken());
            o.put("k", p.syncKey());
            String json = o.toString();
            String b64 = Base64.encodeToString(json.getBytes("UTF-8"),
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            return PREFIX + b64;
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean link(Prefs p, String code) {
        try {
            String c = code == null ? "" : code.trim();
            if (!c.startsWith(PREFIX)) return false;
            String b64 = c.substring(PREFIX.length());
            int pad = (4 - b64.length() % 4) % 4;
            for (int i = 0; i < pad; i++) b64 += "=";
            byte[] raw = Base64.decode(b64, Base64.URL_SAFE | Base64.NO_WRAP);
            JSONObject o = new JSONObject(new String(raw, "UTF-8"));
            String token = o.optString("t", "");
            String owner = o.optString("o", "");
            String key = o.optString("k", "");
            if (token.isEmpty() || owner.isEmpty() || key.isEmpty()) return false;
            p.setSync(token, owner, key);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void unlink(Prefs p) {
        p.clearSync();
    }

    // ---------- التشفير ----------

    private static String enc(String plain, String keyB64) throws Exception {
        byte[] key = Base64.decode(keyB64, Base64.NO_WRAP);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"));
        byte[] iv = c.getIV();
        byte[] ct = c.doFinal(plain.getBytes("UTF-8"));
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
    }

    private static String dec(String stored, String keyB64) throws Exception {
        String[] parts = stored.split(":");
        byte[] key = Base64.decode(keyB64, Base64.NO_WRAP);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), "UTF-8");
    }

    // ---------- حالة التطبيق ----------

    public static JSONObject stateJson(Context c, Prefs p) {
        try {
            JSONObject s = new JSONObject();
            JSONObject keys = new JSONObject();
            JSONObject models = new JSONObject();
            for (Providers.P prov : Providers.ALL) {
                String k = p.apiKey(prov.id);
                if (!k.isEmpty()) keys.put(prov.id, k);
                models.put(prov.id, p.model(prov.id));
            }
            s.put("keys", keys);
            s.put("models", models);
            s.put("defaultProvider", p.defaultProvider());
            s.put("timeoutSec", p.aiTimeoutSec());
            s.put("ensemble", p.ensembleOn());
            JSONArray hist = new JSONArray();
            List<History.Item> items = History.load(c);
            for (History.Item it : items) {
                JSONObject o = new JSONObject();
                o.put("q", it.q);
                o.put("a", it.a);
                o.put("t", it.t);
                hist.put(o);
            }
            s.put("history", hist);
            JSONArray sites = new JSONArray();
            for (Sites.Site st : p.customSites()) {
                JSONObject o = new JSONObject();
                o.put("name", st.name);
                o.put("url", st.url);
                sites.put(o);
            }
            JSONArray files = new JSONArray();
            long budget = 900 * 1024;
            for (Library.Item it : Library.list(c)) {
                JSONObject o = new JSONObject();
                o.put("name", it.name);
                o.put("mime", it.mime);
                o.put("size", it.size);
                o.put("ts", it.ts);
                if (it.mime.startsWith("image/") && it.size <= 120 * 1024 && budget > 0) {
                    byte[] data = Library.bytes(c, it.id);
                    if (data != null && data.length <= budget) {
                        o.put("data", Base64.encodeToString(data, Base64.NO_WRAP));
                        budget -= data.length;
                    }
                }
                files.put(o);
            }
            s.put("files", files);
            s.put("customSites", sites);
            s.put("updatedAt", System.currentTimeMillis());
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    public static void applyState(Context c, Prefs p, JSONObject s) {
        try {
            JSONObject keys = s.optJSONObject("keys");
            if (keys != null) {
                java.util.Iterator<String> it = keys.keys();
                while (it.hasNext()) {
                    String id = it.next();
                    String v = keys.optString(id, "");
                    if (!v.isEmpty() && !v.equals(p.apiKey(id))) p.setApiKey(id, v);
                }
            }
            JSONObject models = s.optJSONObject("models");
            if (models != null) {
                java.util.Iterator<String> it = models.keys();
                while (it.hasNext()) {
                    String id = it.next();
                    String v = models.optString(id, "");
                    if (!v.isEmpty()) p.setModel(id, v);
                }
            }
            String def = s.optString("defaultProvider", "");
            if (!def.isEmpty()) p.setDefaultProvider(def);
            int t = s.optInt("timeoutSec", 0);
            if (t >= 30 && t <= 300) p.setAiTimeoutSec(t);
            if (s.has("ensemble")) p.setEnsembleOn(s.optBoolean("ensemble", true));

            JSONArray sites = s.optJSONArray("customSites");
            if (sites != null) {
                java.util.Set<String> have = new java.util.HashSet<>();
                for (Sites.Site st : p.customSites()) have.add(st.url);
                for (int i = 0; i < sites.length(); i++) {
                    JSONObject o = sites.optJSONObject(i);
                    if (o == null) continue;
                    String url = o.optString("url", "");
                    if (url.isEmpty() || have.contains(url)) continue;
                    p.addCustomSite(o.optString("name", ""), url);
                }
            }

            JSONArray hist = s.optJSONArray("history");
            if (hist != null) {
                List<History.Item> local = History.load(c);
                List<History.Item> merged = new ArrayList<>();
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (int i = 0; i < hist.length(); i++) {
                    JSONObject o = hist.getJSONObject(i);
                    History.Item it = new History.Item();
                    it.q = o.optString("q", "");
                    it.a = o.optString("a", "");
                    it.t = o.optLong("t", 0);
                    if (seen.add(it.q + "|" + it.t)) merged.add(it);
                }
                for (History.Item it : local) {
                    if (seen.add(it.q + "|" + it.t)) merged.add(it);
                }
                merged.sort((a, b) -> Long.compare(b.t, a.t));
                while (merged.size() > 40) merged.remove(merged.size() - 1);
                History.save(c, merged);
            }
        } catch (Exception ignored) {
        }
    }

    // ---------- النقل ----------

    /** @return نص حالة عربي للعرض. */
    public static String pull(Context c, Prefs p) {
        if (!isLinked(p)) return "مش مربوط";
        GitHubSync.FileRes f = GitHubSync.getFile(p.syncToken(), p.syncOwner());
        if (!f.ok) return "فشلت القراءة: " + (f.error == null ? "" : f.error);
        if (f.notFound) return "مفيش ملف مزامنة لسه";
        try {
            JSONObject file = new JSONObject(f.content);
            String plain = dec(file.getString("iv") + ":" + file.getString("data"), p.syncKey());
            JSONObject remote = new JSONObject(plain);
            applyState(c, p, remote);
            p.setSyncSha(f.sha);
            p.setSyncAt(System.currentTimeMillis());
            return "متزامن ✓";
        } catch (Exception e) {
            return "مش قادر أفك التشفير — الرمز غلط؟";
        }
    }

    public static String push(Context c, Prefs p) {
        if (!isLinked(p)) return "مش مربوط";
        try {
            JSONObject state = stateJson(c, p);
            if (state == null) return "مفيش بيانات";
            String encStr = enc(state.toString(), p.syncKey());
            String[] parts = encStr.split(":");
            JSONObject file = new JSONObject();
            file.put("v", 1);
            file.put("updatedAt", System.currentTimeMillis());
            file.put("iv", parts[0]);
            file.put("data", parts[1]);
            String sha = GitHubSync.putFile(p.syncToken(), p.syncOwner(), file.toString(), p.syncSha());
            if (sha == null) return "فشل الحفظ على GitHub";
            p.setSyncSha(sha);
            p.setSyncAt(System.currentTimeMillis());
            return "اتحفظ ✓";
        } catch (Exception e) {
            return "فشل الحفظ";
        }
    }
}
