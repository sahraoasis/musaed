package com.mr.musaed;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

/** HTTP مباشر لمزود واحد فقط، HTTPS إجباري. */
public final class Http {

    public static class Res {
        public int code;
        public String body = "";
        public String ioError;
    }

    private Http() {}

    public static Res get(String url, int timeoutMs) {
        return exec(url, null, null, timeoutMs);
    }

    public static Res post(String url, String json, Map<String, String> headers, int timeoutMs) {
        return exec(url, json, headers, timeoutMs);
    }

    private static Res exec(String url, String body, Map<String, String> headers, int timeoutMs) {
        Res r = new Res();
        HttpURLConnection c = null;
        try {
            if (url == null || !url.startsWith("https://")) {
                r.ioError = "الرابط مش HTTPS";
                return r;
            }
            URL u = new URL(url);
            c = (HttpURLConnection) u.openConnection();
            c.setConnectTimeout(timeoutMs);
            c.setReadTimeout(timeoutMs);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("User-Agent", "Musaed/1.0 (Android)");
            if (headers != null) {
                for (Map.Entry<String, String> e : headers.entrySet()) {
                    c.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            if (body != null) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] bytes = body.getBytes("UTF-8");
                c.setRequestProperty("Content-Length", String.valueOf(bytes.length));
                OutputStream os = c.getOutputStream();
                os.write(bytes);
                os.flush();
                os.close();
            } else {
                c.setRequestMethod("GET");
            }
            r.code = c.getResponseCode();
            InputStream is = null;
            try {
                is = (r.code >= 200 && r.code < 400) ? c.getInputStream() : c.getErrorStream();
            } catch (Exception ignored) {
                is = c.getErrorStream();
            }
            if (is != null) r.body = read(is);
        } catch (Exception e) {
            r.ioError = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : (": " + e.getMessage()));
        } finally {
            if (c != null) c.disconnect();
        }
        return r;
    }

    private static String read(InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line).append('\n');
        br.close();
        return sb.toString();
    }
}
