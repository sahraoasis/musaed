package com.mr.musaed;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/** HTTP مباشر لمزود واحد فقط، HTTPS إجباري، بمهل قابلة للضبط ومهلة إجمالية للطلب. */
public final class Http {

    public static final String ERR_TIMEOUT = "TIMEOUT";

    public static class Res {
        public int code;
        public String body = "";
        public String ioError;
        public long tookMs;
    }

    private Http() {}

    public static Res get(String url, int timeoutMs) {
        return exec(url, null, null, Math.min(20000, timeoutMs), timeoutMs, timeoutMs + 30000);
    }

    public static Res post(String url, String json, Map<String, String> headers, int timeoutMs) {
        return exec(url, json, headers, Math.min(20000, timeoutMs), timeoutMs, timeoutMs + 30000);
    }

    public static Res get(String url, int connectMs, int readMs, int totalMs) {
        return exec(url, null, null, connectMs, readMs, totalMs);
    }

    public static Res post(String url, String json, Map<String, String> headers,
                           int connectMs, int readMs, int totalMs) {
        return exec(url, json, headers, connectMs, readMs, totalMs);
    }

    private static Res exec(final String url, final String body, final Map<String, String> headers,
                            final int connectMs, final int readMs, final int totalMs) {
        final Res r = new Res();
        if (url == null || !url.startsWith("https://")) {
            r.ioError = "NOT_HTTPS";
            return r;
        }
        final long start = System.currentTimeMillis();
        final AtomicReference<HttpURLConnection> ref = new AtomicReference<>();
        final java.util.concurrent.atomic.AtomicBoolean aborted =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        ExecutorService ex = Executors.newSingleThreadExecutor();
        Future<?> f = ex.submit(new Runnable() {
            @Override
            public void run() {
                doExec(url, body, headers, connectMs, readMs, r, ref, aborted);
            }
        });
        try {
            f.get(Math.max(1000, totalMs), TimeUnit.MILLISECONDS);
        } catch (TimeoutException te) {
            aborted.set(true);
            r.ioError = ERR_TIMEOUT;
            HttpURLConnection c = ref.get();
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Exception ignored) {
                }
            }
            f.cancel(true);
        } catch (Exception e) {
            if (r.ioError == null) r.ioError = e.getClass().getSimpleName();
        } finally {
            ex.shutdownNow();
            r.tookMs = System.currentTimeMillis() - start;
        }
        return r;
    }

    private static void doExec(String url, String body, Map<String, String> headers, int connectMs,
                               int readMs, Res r, AtomicReference<HttpURLConnection> ref,
                               java.util.concurrent.atomic.AtomicBoolean aborted) {
        HttpURLConnection c = null;
        try {
            URL u = new URL(url);
            c = (HttpURLConnection) u.openConnection();
            ref.set(c);
            c.setConnectTimeout(connectMs);
            c.setReadTimeout(readMs);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Accept-Encoding", "identity");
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
            InputStream is;
            try {
                is = (r.code >= 200 && r.code < 400) ? c.getInputStream() : c.getErrorStream();
            } catch (Exception e) {
                is = c.getErrorStream();
            }
            if (is != null) r.body = read(is);
        } catch (Exception e) {
            if (!aborted.get()) {
                r.ioError = e.getClass().getSimpleName()
                        + (e.getMessage() == null ? "" : (": " + e.getMessage()));
            }
        } finally {
            if (c != null) c.disconnect();
        }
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
