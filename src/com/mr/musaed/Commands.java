package com.mr.musaed;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.AlarmClock;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** محلل ومشغّل الأوامر السريعة — كلها أوفلاين ما عدا الطقس. */
public final class Commands {

    public static final int KIND_NONE = 0;
    public static final int KIND_WEATHER = 1;
    public static final int KIND_AI = 2;

    public static class Out {
        public boolean handled = false;
        public String text = "";
        public int kind = KIND_NONE;
        public String arg = "";
        public String needsPermission = null;
        public boolean openSettings = false;
    }

    private Commands() {}

    public static Out run(Context c, String raw, Prefs prefs) {
        Out o = new Out();
        String t = norm(raw);
        if (t.isEmpty()) {
            o.handled = true;
            o.text = "اكتب أمر أو اسأل أي حاجة.";
            return o;
        }

        if (t.contains("مساعده") || t.equals("الاوامر") || t.contains("بتعمل ايه")
                || t.contains("تقدر تعمل ايه") || t.equals("help")) {
            o.handled = true;
            o.text = "أقدر: أشغّل الكشاف، أظبط منبه أو مؤقت، أتصل بحد من جهات الاتصال، "
                    + "أفتح تطبيق أو موقع، أبحث على جوجل أو يوتيوب، أقولك الطقس، أحسب أي عملية، "
                    + "أفتح واتساب على رقم، وأي سؤال تاني بجاوب عليه بالذكاء الاصطناعي.";
            return o;
        }

        if (t.contains("الساعه كام") || t.equals("الوقت") || t.startsWith("الوقت ")
                || t.contains("كام الساعه") || t.equals("time")) {
            o.handled = true;
            o.text = "الساعة دلوقتي " + new SimpleDateFormat("h:mm a", new Locale("ar", "EG"))
                    .format(new Date()) + ".";
            return o;
        }

        if (t.contains("التاريخ") || t.contains("تاريخ النهارده") || t.contains("انهي يوم")
                || t.contains("النهارده ايه")) {
            o.handled = true;
            o.text = "النهارده " + new SimpleDateFormat("EEEE d MMMM yyyy", new Locale("ar", "EG"))
                    .format(new Date()) + ".";
            return o;
        }

        if (t.contains("كشاف") || t.contains("الفلاش") || t.contains("flashlight")
                || t.equals("النور") || t.contains("المشعل")) {
            o.handled = true;
            if (!Flashlight.hasPermission(c)) {
                o.needsPermission = android.Manifest.permission.CAMERA;
                o.text = "محتاج إذن الكاميرا عشان أشغّل الكشاف.";
                return o;
            }
            if (!Flashlight.supported(c)) {
                o.text = "الجهاز ده مفيهوش كشاف.";
                return o;
            }
            boolean want;
            if (containsAny(t, "اقفل", "اطفي", "طفي", "قفل", "off", "بطل")) want = false;
            else if (containsAny(t, "شغل", "افتح", "ولع", "on", "نور")) want = true;
            else want = !Flashlight.isOn();
            Boolean res = Flashlight.set(c, want);
            if (res == null) {
                o.text = "مش قادر أتحكم في الكشاف — يمكن الكاميرا مفتوحة في تطبيق تاني.";
            } else {
                o.text = res ? "الكشاف اتشغل." : "الكشاف اتقفل.";
            }
            return o;
        }

        if (t.contains("مؤقت") || t.contains("موقت") || t.contains("عد تنازلي")
                || t.contains("timer") || t.contains("عداد")) {
            int secs = parseDuration(t);
            o.handled = true;
            if (secs <= 0) {
                o.text = "قولي المدة، مثال: «مؤقت ١٠ دقايق».";
                return o;
            }
            try {
                Intent i = new Intent(AlarmClock.ACTION_SET_TIMER);
                i.putExtra(AlarmClock.EXTRA_LENGTH, secs);
                i.putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                i.putExtra(AlarmClock.EXTRA_MESSAGE, "مؤقت من مساعدي");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                o.text = "ظبطت مؤقت " + humanDuration(secs) + ".";
            } catch (Exception e) {
                o.text = "مش لاقي تطبيق الساعة على الجهاز.";
            }
            return o;
        }

        if (t.contains("منبه") || t.contains("نبهني") || t.contains("صحيني")
                || t.contains("alarm")) {
            int[] hm = parseClock(t);
            o.handled = true;
            if (hm == null) {
                o.text = "قولي الوقت، مثال: «منبه ٧ الصبح».";
                return o;
            }
            int hour = hm[0];
            int minute = hm[1];
            if (hm[2] == 1) { // مساء
                if (hour < 12) hour += 12;
            } else if (hm[2] == -1) { // صباح
                if (hour == 12) hour = 0;
            }
            try {
                Intent i = new Intent(AlarmClock.ACTION_SET_ALARM);
                i.putExtra(AlarmClock.EXTRA_HOUR, hour);
                i.putExtra(AlarmClock.EXTRA_MINUTES, minute);
                i.putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                i.putExtra(AlarmClock.EXTRA_MESSAGE, "منبه من مساعدي");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                o.text = "المنبه اتظبط على " + clockText(hour, minute) + ".";
            } catch (Exception e) {
                o.text = "مش لاقي تطبيق المنبه على الجهاز.";
            }
            return o;
        }

        if (t.contains("واتس") || t.contains("whatsapp")) {
            String number = firstNumber(t);
            String name = null;
            if (number == null) {
                Matcher m = Pattern.compile("(?:واتس(?:اب)?)\\s*(?:ل|لـ|علي|على|لل|بـ|ب)?\\s*(.+)").matcher(t);
                if (m.find()) {
                    String cand = m.group(1).trim();
                    cand = stripWords(cand, "ابعت", "رساله", "ل", "علي", "على", "ب", "لل");
                    if (!cand.isEmpty()) name = cand;
                }
            }
            o.handled = true;
            if (number == null && name != null) {
                if (!Contacts.hasPermission(c)) {
                    o.needsPermission = android.Manifest.permission.READ_CONTACTS;
                    o.text = "محتاج إذن جهات الاتصال عشان ألاقي الرقم.";
                    return o;
                }
                Contacts.Hit hit = Contacts.find(c, name);
                if (hit != null) number = hit.number;
            }
            if (number == null) {
                o.text = "قولي الرقم أو اسم حد من جهات الاتصال، مثال: «واتساب لـ ٠١٠…».";
                return o;
            }
            String intl = intlPhone(number);
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + intl));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                o.text = "فتحت واتساب على " + number + ".";
            } catch (Exception e) {
                o.text = "واتساب مش متثبت على الجهاز.";
            }
            return o;
        }

        if (t.startsWith("اتصل") || t.startsWith("كلم") || t.startsWith("رن")
                || t.contains("call ") || t.contains("اتصل ب")) {
            String target = t;
            target = stripWords(target, "اتصل", "كلم", "رن", "علي", "على", "ب", "بـ", "call");
            String number = firstNumber(target);
            String who = target;
            o.handled = true;
            if (number == null) {
                if (who.isEmpty()) {
                    o.text = "قولي اسم مين أو رقمه.";
                    return o;
                }
                if (!Contacts.hasPermission(c)) {
                    o.needsPermission = android.Manifest.permission.READ_CONTACTS;
                    o.text = "محتاج إذن جهات الاتصال عشان ألاقي الرقم.";
                    return o;
                }
                Contacts.Hit hit = Contacts.find(c, who);
                if (hit == null) {
                    o.text = "مش لاقي حد اسمه «" + who + "» في جهات الاتصال.";
                    return o;
                }
                number = hit.number;
                who = hit.name;
            }
            boolean canCall = c.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
            try {
                Intent i = new Intent(canCall ? Intent.ACTION_CALL : Intent.ACTION_DIAL,
                        Uri.parse("tel:" + Uri.encode(number)));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                o.text = canCall ? ("بتصل بـ " + who + ".") : ("فتحت شاشة الاتصال بـ " + who + ".");
            } catch (Exception e) {
                o.text = "مش قادر أفتح الاتصال.";
            }
            return o;
        }

        if (t.contains("يوتيوب") && containsAny(t, "شغل", "ابحث", "دور", "فيديو", "اغنيه", "مقطع")) {
            String q = stripWords(t, "شغل", "ابحث", "دور", "عن", "علي", "على", "في", "يوتيوب",
                    "فيديو", "اغنيه", "مقطع", "لي");
            o.handled = true;
            if (q.isEmpty()) {
                o.text = "على يوتيوب تبحث عن إيه؟";
                return o;
            }
            openUrl(c, "https://www.youtube.com/results?search_query=" + enc(q), o, "يوتيوب");
            return o;
        }

        if (t.startsWith("ابحث") || t.startsWith("دور") || t.contains("بحث عن")
                || t.contains("سيرش") || t.startsWith("search")) {
            String q = stripWords(t, "ابحث", "بحث", "عن", "دور", "علي", "على", "في", "جوجل",
                    "جوجللي", "سيرش", "search", "google");
            o.handled = true;
            if (q.isEmpty()) {
                o.text = "أبحث عن إيه؟";
                return o;
            }
            openUrl(c, "https://www.google.com/search?q=" + enc(q), o, "جوجل");
            return o;
        }

        if (t.contains("موقع") || hasDomain(t)) {
            String site = siteFrom(t);
            if (site != null) {
                o.handled = true;
                openUrl(c, site, o, "الموقع");
                return o;
            }
        }

        if (t.contains("الطقس") || t.contains("الجو") || t.contains("درجه الحراره")
                || t.contains("weather") || t.contains("مطره")) {
            o.handled = true;
            o.kind = KIND_WEATHER;
            String city = stripWordsRaw(raw, "الطقس", "طقس", "الجو", "حاله", "درجه", "الحراره",
                    "كام", "ايه", "النهارده", "اليوم", "بكره", "في", "علي", "على", "weather",
                    "دلوقتي", "الان", "هيكون", "النهاردة", "درجة", "الحرارة", "بكرة", "حالة");
            o.arg = city.isEmpty() ? prefs.city() : city;
            return o;
        }

        if (t.contains("احسب") || t.contains("كام") || t.contains("كم ") || looksMath(raw)) {
            String expr = stripWords(t, "احسب", "احسبلي", "كام", "كم", "يساوي", "الناتج",
                    "كام يساوي", "؟", "?");
            expr = expr.replace("زائد", "+").replace("ناقص", "-").replace("ضرب", "*")
                    .replace("في", "*").replace("تقسيم", "/").replace("علي", "/")
                    .replace("على", "/").replace("جزر", "sqrt").replace(" ", " ");
            String res = Calc.eval(expr);
            if (res != null) {
                o.handled = true;
                o.text = "الناتج " + res + ".";
                return o;
            }
        }

        if (t.startsWith("افتح") || t.startsWith("شغل") || t.startsWith("open")
                || t.contains("شغل تطبيق") || t.contains("افتح تطبيق")) {
            String name = stripWords(t, "افتح", "شغل", "تطبيق", "برنامج", "open", "لي", "app");
            o.handled = true;
            if (name.isEmpty()) {
                o.text = "أفتح إيه؟";
                return o;
            }
            if (name.contains("الاعدادات") || name.equals("ضبط") || name.contains("اعداداتي")) {
                o.openSettings = true;
                o.text = "فتحت الإعدادات.";
                return o;
            }
            AppIndex.App app = AppIndex.find(c, name);
            if (app != null && AppIndex.launch(c, app)) {
                o.text = "فتحت " + app.label + ".";
                return o;
            }
            String site = siteFrom("موقع " + name);
            if (site != null) {
                openUrl(c, site, o, "الموقع");
                return o;
            }
            o.text = "مش لاقي تطبيق اسمه «" + name + "» على الجهاز.";
            return o;
        }

        o.kind = KIND_AI;
        o.arg = raw;
        return o;
    }

    // ---------- helpers ----------

    public static String norm(String s) {
        if (s == null) return "";
        String base = Calc.norm(s);
        StringBuilder b = new StringBuilder();
        for (char ch : base.toCharArray()) {
            if (ch >= '\u064B' && ch <= '\u065F') continue;
            if (ch == '\u0640') continue;
            switch (ch) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': b.append('ا'); break;
                case 'ى': b.append('ي'); break;
                case 'ة': b.append('ه'); break;
                case 'ؤ': b.append('و'); break;
                case 'ئ': b.append('ي'); break;
                case '،': b.append(' '); break;
                default: b.append(ch);
            }
        }
        return b.toString().toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private static boolean containsAny(String t, String... words) {
        for (String w : words) if (t.contains(w)) return true;
        return false;
    }

    private static String stripWords(String t, String... words) {
        String[] parts = t.split(" ");
        StringBuilder out = new StringBuilder();
        outer:
        for (String p : parts) {
            String clean = p.replaceAll("[؟?!.,،؛:]", "");
            if (clean.isEmpty()) continue;
            for (String w : words) {
                if (clean.equals(w)) continue outer;
            }
            if (out.length() > 0) out.append(' ');
            out.append(clean);
        }
        return out.toString().trim();
    }

    private static String firstNumber(String t) {
        Matcher m = Pattern.compile("\\+?\\d[\\d\\s\\-]{4,}").matcher(t);
        if (m.find()) {
            String n = m.group().replaceAll("[\\s\\-]", "");
            return n.length() >= 5 ? n : null;
        }
        return null;
    }

    private static int parseDuration(String t) {
        int total = 0;
        boolean any = false;
        if (t.contains("نص ساعه") || t.contains("نصف ساعه")) {
            total += 1800;
            any = true;
        } else if (t.contains("ربع ساعه")) {
            total += 900;
            any = true;
        }
        if (!any) {
            if (t.contains("ساعه") || t.contains("ساعات") || t.contains("ساعة")) {
                total += 3600;
                any = true;
                if (t.contains("ونص") || t.contains("و نص")) total += 1800;
            } else if (t.contains("دقيقه") || t.contains("دقيقتين") || t.contains("دقيقة")) {
                total += 60;
                any = true;
                if (t.contains("ونص") || t.contains("و نص")) total += 30;
            }
        }
        Matcher m = Pattern.compile("(\\d+)\\s*([^\\s\\d]*)").matcher(t);
        while (m.find()) {
            int n;
            try {
                n = Integer.parseInt(m.group(1));
            } catch (Exception e) {
                continue;
            }
            String u = m.group(2) == null ? "" : m.group(2);
            if (u.startsWith("ث") || u.startsWith("sec")) total += n;
            else if (u.startsWith("د") || u.startsWith("min")) total += n * 60;
            else if (u.startsWith("س") || u.startsWith("h")) total += n * 3600;
            else total += n * 60;
            any = true;
        }
        return any ? total : 0;
    }

    /** @return {hour, minute, period} period: 1 مساءً، -1 صباحًا، 0 غير محدد */
    private static int[] parseClock(String t) {
        int h = -1;
        int min = 0;
        Matcher hm = Pattern.compile("(\\d{1,2})\\s*[:.]\\s*(\\d{2})").matcher(t);
        if (hm.find()) {
            h = safeInt(hm.group(1), -1);
            min = safeInt(hm.group(2), 0);
        } else {
            Matcher hh = Pattern.compile("(\\d{1,2})").matcher(t);
            if (hh.find()) h = safeInt(hh.group(1), -1);
        }
        if (h < 0 || h > 23 || min > 59) return null;
        if (t.contains("الا ربع")) min = 45;
        else if (t.contains("الا تلت")) min = 40;
        else if (t.contains("ونص")) min = 30;
        else if (t.contains("والربع") || t.contains("وربع")) min = 15;
        int period = 0;
        if (containsAny(t, "الصبح", "صباحا", "صباح", "الفجر", "فجر", "am")) period = -1;
        if (containsAny(t, "مساء", "بالليل", "الليل", "العصر", "المغرب", "بعد الظهر", "pm", "ظهرا")) period = 1;
        return new int[]{h, min, period};
    }

    private static int safeInt(String s, int def) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            return def;
        }
    }

    private static String clockText(int h, int m) {
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        String mm = m < 10 ? ("0" + m) : String.valueOf(m);
        String suffix = h < 12 ? "الصبح" : "بالليل";
        return h12 + ":" + mm + " " + suffix;
    }

    private static String humanDuration(int secs) {
        if (secs % 3600 == 0) {
            int h = secs / 3600;
            if (h == 1) return "ساعة";
            if (h == 2) return "ساعتين";
            return h + " ساعات";
        }
        if (secs % 60 == 0) {
            int m = secs / 60;
            if (m == 1) return "دقيقة";
            if (m == 2) return "دقيقتين";
            return m + " دقايق";
        }
        return secs + " ثانية";
    }

    private static String intlPhone(String raw) {
        String d = raw.replaceAll("[^0-9+]", "");
        if (d.startsWith("+")) d = d.substring(1);
        if (d.startsWith("00")) d = d.substring(2);
        if (d.startsWith("01") && d.length() == 11) return "20" + d.substring(1);
        if (d.startsWith("0")) return d.substring(1);
        return d;
    }

    private static String enc(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    private static void openUrl(Context c, String url, Out o, String label) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            o.text = "فتحت " + label + ".";
        } catch (Exception e) {
            o.text = "مش لاقي متصفح على الجهاز.";
        }
    }

    private static boolean hasDomain(String t) {
        return Pattern.compile("([a-z0-9\\-]+\\.)+[a-z]{2,}").matcher(t).find();
    }

    private static String siteFrom(String t) {
        Matcher m = Pattern.compile("([a-z0-9\\-]+\\.)+[a-z]{2,}(/[^\\s]*)?").matcher(t);
        if (m.find()) return "https://" + m.group();
        String[][] sites = {
                {"جوجل", "https://www.google.com"},
                {"يوتيوب", "https://www.youtube.com"},
                {"فيسبوك", "https://www.facebook.com"},
                {"فيس بوك", "https://www.facebook.com"},
                {"انستجرام", "https://www.instagram.com"},
                {"انستقرام", "https://www.instagram.com"},
                {"تويتر", "https://x.com"},
                {"اكس", "https://x.com"},
                {"تليجرام", "https://web.telegram.org"},
                {"تلجرام", "https://web.telegram.org"},
                {"واتساب", "https://web.whatsapp.com"},
                {"ويكيبيديا", "https://ar.wikipedia.org"},
                {"امازون", "https://www.amazon.eg"},
                {"جيميل", "https://mail.google.com"},
                {"الخرايط", "https://maps.google.com"},
                {"خرايط", "https://maps.google.com"},
                {"جوجل ماب", "https://maps.google.com"},
                {"نتفليكس", "https://www.netflix.com"},
                {"تيك توك", "https://www.tiktok.com"},
                {"تيكتوك", "https://www.tiktok.com"},
                {"لينكدان", "https://www.linkedin.com"}
        };
        for (String[] s : sites) {
            if (t.contains(s[0])) return s[1];
        }
        return null;
    }

    private static boolean looksMath(String raw) {
        String n = norm(raw);
        if (!n.matches(".*\\d.*")) return false;
        n = n.replace("زائد", "+").replace("ناقص", "-").replace("ضرب", "*")
                .replace("في", "*").replace("تقسيم", "/").replace("علي", "/")
                .replace("يساوي", "").replace("بين", "");
        String rest = n.replaceAll("[0-9+\\-*/%^().\\s]", "");
        return rest.isEmpty() && n.matches(".*[+\\-*/%^].*");
    }

    /** زي stripWords لكن بيرجّع الكلمات الأصلية (للأسماء والمدن). */
    private static String stripWordsRaw(String raw, String... words) {
        if (raw == null) return "";
        String[] parts = raw.trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        outer:
        for (String p : parts) {
            String clean = p.replaceAll("[؟?!.,،؛:]", "").trim();
            if (clean.isEmpty()) continue;
            String n = norm(clean);
            for (String w : words) {
                if (n.equals(w)) continue outer;
            }
            if (out.length() > 0) out.append(' ');
            out.append(clean);
        }
        return out.toString().trim();
    }
}
