package com.mr.musaed;

import android.content.Context;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** مكتبات أيقونات مفتوحة بتتنزّل مرة واحدة وتتخزن على الجهاز (بدون مفتاح ولا API). */
public final class IconStore {

    public static class Lib {
        public final String id;
        public final String label;
        public final String url;
        public final int viewport;
        public final boolean fill;
        public final int total;
        public final String sizeLabel;

        Lib(String id, String label, String url, int viewport, boolean fill, int total, String sizeLabel) {
            this.id = id;
            this.label = label;
            this.url = url;
            this.viewport = viewport;
            this.fill = fill;
            this.total = total;
            this.sizeLabel = sizeLabel;
        }
    }

    public static final Lib[] LIBS = {
            new Lib("lucide", "Lucide", "https://cdn.jsdelivr.net/npm/@iconify-json/lucide@latest/icons.json",
                    24, false, 2298, "٠.٧ م.ب"),
            new Lib("tabler", "Tabler", "https://cdn.jsdelivr.net/npm/@iconify-json/tabler@latest/icons.json",
                    24, false, 7077, "٢.٤ م.ب"),
            new Lib("ph", "Phosphor", "https://cdn.jsdelivr.net/npm/@iconify-json/ph@latest/icons.json",
                    256, true, 9161, "٤.٦ م.ب"),
            new Lib("material-symbols", "Material Symbols",
                    "https://cdn.jsdelivr.net/npm/@iconify-json/material-symbols@latest/icons.json",
                    24, true, 16542, "٨.٥ م.ب")
    };

    public static final int ONLINE_TOTAL = 2298 + 7077 + 9161 + 16542;

    private static class Index {
        String[] names;
        long[] offs;
    }

    private static final HashMap<String, Index> INDEX = new HashMap<>();
    private static final LinkedHashMap<String, String> BODIES =
            new LinkedHashMap<String, String>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> e) {
                    return size() > 400;
                }
            };

    private IconStore() {}

    public static Lib byId(String id) {
        for (Lib l : LIBS) if (l.id.equals(id)) return l;
        return null;
    }

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "icons");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static File idxFile(Context c, Lib l) {
        return new File(dir(c), l.id + ".idx");
    }

    private static File namFile(Context c, Lib l) {
        return new File(dir(c), l.id + ".nam");
    }

    public static boolean installed(Context c, Lib l) {
        File f = namFile(c, l);
        return f.exists() && f.length() > 200;
    }

    public static int count(Context c, Lib l) {
        try {
            Index ix = index(c, l);
            return ix == null ? 0 : ix.names.length;
        } catch (Exception e) {
            return 0;
        }
    }

    public static void remove(Context c, Lib l) {
        idxFile(c, l).delete();
        namFile(c, l).delete();
        INDEX.remove(l.id);
        BODIES.clear();
    }

    private static Index index(Context c, Lib l) {
        Index cached = INDEX.get(l.id);
        if (cached != null) return cached;
        if (!installed(c, l)) return null;
        List<String> names = new ArrayList<>();
        List<Long> offs = new ArrayList<>();
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    new FileInputStream(namFile(c, l)), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                int t = line.indexOf('\t');
                if (t <= 0) continue;
                names.add(line.substring(0, t));
                try {
                    offs.add(Long.parseLong(line.substring(t + 1).trim()));
                } catch (Exception e) {
                    offs.add(0L);
                }
            }
            br.close();
        } catch (Exception e) {
            return null;
        }
        Integer[] order = new Integer[names.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        final List<String> nm = names;
        Arrays.sort(order, (a, b) -> nm.get(a).compareTo(nm.get(b)));
        Index ix = new Index();
        ix.names = new String[order.length];
        ix.offs = new long[order.length];
        for (int i = 0; i < order.length; i++) {
            ix.names[i] = names.get(order[i]);
            ix.offs[i] = offs.get(order[i]);
        }
        INDEX.put(l.id, ix);
        return ix;
    }

    public static String[] names(Context c, Lib l) {
        Index ix = index(c, l);
        return ix == null ? new String[0] : ix.names;
    }

    public static String body(Context c, Lib l, String name) {
        String key = l.id + "|" + name;
        String b = BODIES.get(key);
        if (b != null) return b;
        try {
            Index ix = index(c, l);
            if (ix == null) return null;
            int pos = Arrays.binarySearch(ix.names, name);
            if (pos < 0) return null;
            RandomAccessFile raf = new RandomAccessFile(idxFile(c, l), "r");
            raf.seek(ix.offs[pos]);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            int ch;
            while ((ch = raf.read()) >= 0 && ch != '\n') bos.write(ch);
            raf.close();
            String line = new String(bos.toByteArray(), "UTF-8");
            int t = line.indexOf('\t');
            String body = t >= 0 ? line.substring(t + 1) : line;
            if (body.isEmpty()) return null;
            BODIES.put(key, body);
            return body;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------- التنزيل والفهرسة ----------

    public interface Progress {
        void on(String message);
    }

    public static int download(Context c, Lib l, Progress p) throws Exception {
        if (p != null) p.on("بجيب " + l.label + "…");
        Http.Res r = Http.get(l.url, 30000, 120000, 300000);
        if (r == null || r.code != 200 || r.body == null || r.body.length() < 5000) {
            throw new Exception("فشل التحميل" + (r == null ? "" : " (" + r.code + ")"));
        }
        if (p != null) p.on("بفك " + l.label + "…");
        String json = r.body;
        int n = parseInto(json, idxFile(c, l), namFile(c, l));
        r.body = null;
        if (n < 50) {
            idxFile(c, l).delete();
            namFile(c, l).delete();
            throw new Exception("الملف مش مفهوم");
        }
        INDEX.remove(l.id);
        BODIES.clear();
        return n;
    }

    public static int parseInto(String json, File idxF, File namF) throws Exception {
        int ip = json.indexOf("\"icons\"");
        if (ip < 0) return 0;
        int i = json.indexOf('{', ip);
        if (i < 0) return 0;
        i++;
        int n = json.length();
        BufferedWriter bi = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(idxF), "UTF-8"));
        BufferedWriter bn = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(namF), "UTF-8"));
        long offset = 0;
        int count = 0;
        while (i < n) {
            char ch = json.charAt(i);
            if (ch == '}') break;
            if (ch == ',' || Character.isWhitespace(ch)) {
                i++;
                continue;
            }
            if (ch != '"') break;
            StringBuilder nm = new StringBuilder();
            i++;
            while (i < n) {
                char c2 = json.charAt(i);
                if (c2 == '\\') {
                    i += 2;
                    continue;
                }
                if (c2 == '"') {
                    i++;
                    break;
                }
                nm.append(c2);
                i++;
            }
            while (i < n && json.charAt(i) != '{') i++;
            if (i >= n) break;
            i++;
            String body = null;
            int depth = 1;
            boolean done = false;
            while (i < n && !done) {
                char c3 = json.charAt(i);
                if (c3 == '"') {
                    int ks = i + 1;
                    int j = ks;
                    while (j < n) {
                        char c4 = json.charAt(j);
                        if (c4 == '\\') {
                            j += 2;
                            continue;
                        }
                        if (c4 == '"') break;
                        j++;
                    }
                    if (j >= n) break;
                    String key = json.substring(ks, j);
                    i = j + 1;
                    while (i < n && json.charAt(i) != ':') i++;
                    i++;
                    while (i < n && Character.isWhitespace(json.charAt(i))) i++;
                    if (i < n && json.charAt(i) == '"') {
                        int vs = i + 1;
                        int k = vs;
                        while (k < n) {
                            char c5 = json.charAt(k);
                            if (c5 == '\\') {
                                k += 2;
                                continue;
                            }
                            if (c5 == '"') break;
                            k++;
                        }
                        String val = json.substring(vs, Math.min(k, n));
                        i = Math.min(k + 1, n);
                        if ("body".equals(key)) body = unescape(val);
                    } else {
                        while (i < n) {
                            char c6 = json.charAt(i);
                            if (c6 == '"') {
                                int m = i + 1;
                                while (m < n) {
                                    char c7 = json.charAt(m);
                                    if (c7 == '\\') {
                                        m += 2;
                                        continue;
                                    }
                                    if (c7 == '"') break;
                                    m++;
                                }
                                i = Math.min(m + 1, n);
                                continue;
                            }
                            if (c6 == '{' || c6 == '[') {
                                depth++;
                            } else if (c6 == '}' || c6 == ']') {
                                depth--;
                                if (depth == 0) {
                                    i++;
                                    done = true;
                                    break;
                                }
                            } else if (c6 == ',' && depth == 1) {
                                break;
                            }
                            i++;
                        }
                    }
                } else if (c3 == '}') {
                    i++;
                    done = true;
                } else i++;
            }
            if (body != null && !body.isEmpty()) {
                String line = nm + "\t" + body + "\n";
                bi.write(line);
                bn.write(nm + "\t" + offset + "\n");
                offset += line.getBytes("UTF-8").length;
                count++;
            }
        }
        bi.close();
        bn.close();
        return count;
    }

    static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch != '\\' || i + 1 >= s.length()) {
                sb.append(ch);
                continue;
            }
            char nx = s.charAt(++i);
            switch (nx) {
                case 'n':
                    sb.append('\n');
                    break;
                case 't':
                    sb.append('\t');
                    break;
                case 'r':
                    sb.append('\r');
                    break;
                case '"':
                    sb.append('"');
                    break;
                case '\\':
                    sb.append('\\');
                    break;
                case '/':
                    sb.append('/');
                    break;
                case 'u':
                    if (i + 4 < s.length()) {
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                            i += 4;
                        } catch (Exception e) {
                            sb.append('u');
                        }
                    } else sb.append('u');
                    break;
                default:
                    sb.append(nx);
                    break;
            }
        }
        return sb.toString();
    }

    // ---------- المفضلة والأخيرة ----------

    public static List<String> split(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String s : raw.split(",")) {
            String v = s.trim();
            if (!v.isEmpty() && v.indexOf('|') > 0) out.add(v);
        }
        return out;
    }

    public static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        return sb.toString();
    }

    public static String libLabel(String lib) {
        if ("off".equals(lib)) return "أوفلاين";
        Lib l = byId(lib);
        return l == null ? lib : l.label;
    }

    public static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
