package com.mr.musaed;

import org.json.JSONObject;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/** عميل صغير لـ GitHub: تسجيل دخول بالجهاز (device flow) + قراءة/كتابة ملف واحد. */
public final class GitHubSync {

    public static final String CLIENT_ID = "178c6fc778ccc68e1d6a";
    public static final String SCOPE = "repo";
    public static final String REPO_NAME = "musaed-sync";
    public static final String FILE_PATH = "state.json";

    public static class Device {
        public String userCode = "";
        public String deviceCode = "";
        public int interval = 5;
        public String verification = "https://github.com/login/device";
    }

    public static class FileRes {
        public boolean ok;
        public String content;
        public String sha;
        public String error;
        public boolean notFound;
    }

    private GitHubSync() {}

    public static Device startDeviceFlow() {
        try {
            Http.Res r = Http.post("https://github.com/login/device/code",
                    "client_id=" + CLIENT_ID + "&scope=" + SCOPE,
                    formHeaders(), 20000, 30000, 40000);
            if (r.ioError != null || r.body == null) return null;
            JSONObject j = new JSONObject(r.body);
            Device d = new Device();
            d.userCode = j.optString("user_code", "");
            d.deviceCode = j.optString("device_code", "");
            d.interval = Math.max(5, j.optInt("interval", 5));
            d.verification = j.optString("verification_uri", d.verification);
            return d.userCode.isEmpty() ? null : d;
        } catch (Exception e) {
            return null;
        }
    }

    /** @return التوكن أو null لو لسه مستني. "EXPIRED"/"ERROR" للحالات الخاصة. */
    public static String pollToken(String deviceCode) {
        try {
            Http.Res r = Http.post("https://github.com/login/oauth/access_token",
                    "client_id=" + CLIENT_ID + "&device_code=" + deviceCode
                            + "&grant_type=urn:ietf:params:oauth:grant-type:device_code",
                    formHeaders(), 20000, 30000, 40000);
            if (r.body == null) return null;
            JSONObject j = new JSONObject(r.body);
            String tok = j.optString("access_token", "");
            if (!tok.isEmpty()) return tok;
            String err = j.optString("error", "");
            if ("authorization_pending".equals(err) || "slow_down".equals(err)) return null;
            if ("expired_token".equals(err)) return "EXPIRED";
            return "ERROR";
        } catch (Exception e) {
            return null;
        }
    }

    private static Map<String, String> formHeaders() {
        Map<String, String> h = new HashMap<>();
        h.put("Content-Type", "application/x-www-form-urlencoded");
        h.put("Accept", "application/json");
        return h;
    }

    private static Map<String, String> apiHeaders(String token) {
        Map<String, String> h = new HashMap<>();
        h.put("Authorization", "Bearer " + token);
        h.put("Accept", "application/vnd.github+json");
        h.put("X-GitHub-Api-Version", "2022-11-28");
        return h;
    }

    public static String loginWith(String token) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("https://api.github.com/user").openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            for (Map.Entry<String, String> e : apiHeaders(token).entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
            c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
            java.io.InputStream is = c.getInputStream();
            StringBuilder sb = new StringBuilder();
            int b;
            while ((b = is.read()) != -1) sb.append((char) b);
            is.close();
            JSONObject j = new JSONObject(sb.toString());
            return j.optString("login", null);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean ensureRepo(String token, String owner) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("https://api.github.com/repos/" + owner + "/" + REPO_NAME).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            for (Map.Entry<String, String> e : apiHeaders(token).entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
            c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
            int code = c.getResponseCode();
            c.disconnect();
            if (code == 200) return true;
            JSONObject body = new JSONObject();
            body.put("name", REPO_NAME);
            body.put("private", true);
            body.put("description", "مساعدي — ملف مزامنة مشفّر بين التطبيق والمتصفح");
            body.put("auto_init", true);
            Http.Res r = Http.post("https://api.github.com/user/repos", body.toString(),
                    apiHeaders(token), 20000, 30000, 40000);
            return r.code == 201 || r.code == 422 || r.code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    public static FileRes getFile(String token, String owner) {
        FileRes out = new FileRes();
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("https://api.github.com/repos/" + owner + "/" + REPO_NAME
                            + "/contents/" + FILE_PATH).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            for (Map.Entry<String, String> e : apiHeaders(token).entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
            c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
            int code = c.getResponseCode();
            if (code == 404) {
                out.ok = true;
                out.notFound = true;
                c.disconnect();
                return out;
            }
            java.io.InputStream is = c.getInputStream();
            StringBuilder sb = new StringBuilder();
            int b;
            while ((b = is.read()) != -1) sb.append((char) b);
            is.close();
            c.disconnect();
            if (code != 200) {
                out.error = "HTTP " + code;
                return out;
            }
            JSONObject j = new JSONObject(sb.toString());
            out.sha = j.optString("sha", "");
            String content = j.optString("content", "").replaceAll("\\s", "");
            out.content = new String(Base64.getDecoder().decode(content), "UTF-8");
            out.ok = true;
            return out;
        } catch (Exception e) {
            out.error = e.getClass().getSimpleName();
            return out;
        }
    }

    public static String putFile(String token, String owner, String content, String sha) {
        try {
            JSONObject body = new JSONObject();
            body.put("message", "musaed sync " + System.currentTimeMillis());
            body.put("content", Base64.getEncoder().encodeToString(content.getBytes("UTF-8")));
            if (sha != null && !sha.isEmpty()) body.put("sha", sha);
            Http.Res r = Http.post("https://api.github.com/repos/" + owner + "/" + REPO_NAME
                    + "/contents/" + FILE_PATH, body.toString(), apiHeaders(token), 20000, 30000, 40000);
            if (r.body == null) return null;
            JSONObject j = new JSONObject(r.body);
            if (j.has("content")) return j.getJSONObject("content").optString("sha", null);
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
