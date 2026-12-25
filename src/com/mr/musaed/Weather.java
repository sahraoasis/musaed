package com.mr.musaed;

import org.json.JSONArray;
import org.json.JSONObject;

/** الطقس من Open-Meteo — بدون مفتاح وبدون تتبع. */
public final class Weather {

    private static String cacheKey = "";
    private static String cacheText = "";
    private static long cacheAt = 0;

    private Weather() {}

    public static String now(String city) {
        String c = (city == null || city.trim().isEmpty()) ? "القاهرة" : city.trim();
        if (c.equals(cacheKey) && System.currentTimeMillis() - cacheAt < 30 * 60 * 1000L) {
            return cacheText;
        }
        try {
            double[] latlon = geocode(c);
            if (latlon == null) return "مش لاقي مدينة اسمها «" + c + "»";
            String url = "https://api.open-meteo.com/v1/forecast?latitude=" + latlon[0]
                    + "&longitude=" + latlon[1]
                    + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
                    + "&daily=temperature_2m_max,temperature_2m_min"
                    + "&timezone=auto&forecast_days=1";
            Http.Res r = Http.get(url, 15000);
            if (r.ioError != null) return "مفيش اتصال بالنت — مش قادر أجيب الطقس";
            JSONObject j = new JSONObject(r.body);
            JSONObject cur = j.getJSONObject("current");
            double t = cur.getDouble("temperature_2m");
            double feels = cur.getDouble("apparent_temperature");
            int code = cur.optInt("weather_code", 0);
            double hum = cur.optDouble("relative_humidity_2m", -1);
            double wind = cur.optDouble("wind_speed_10m", -1);
            String desc = describe(code);
            String out = "الجو في " + c + " دلوقتي " + Math.round(t) + "° " + desc
                    + "، وباين كأنه " + Math.round(feels) + "°";
            JSONObject daily = j.optJSONObject("daily");
            if (daily != null) {
                JSONArray mx = daily.optJSONArray("temperature_2m_max");
                JSONArray mn = daily.optJSONArray("temperature_2m_min");
                if (mx != null && mn != null && mx.length() > 0 && mn.length() > 0) {
                    out += ". النهارده من " + Math.round(mn.getDouble(0)) + "° لـ "
                            + Math.round(mx.getDouble(0)) + "°";
                }
            }
            if (hum >= 0) out += "، والرطوبة " + Math.round(hum) + "%";
            if (wind >= 0) out += "، والرياح " + Math.round(wind) + " كم/س";
            out += ".";
            cacheKey = c;
            cacheText = out;
            cacheAt = System.currentTimeMillis();
            return out;
        } catch (Exception e) {
            return "مش قادر أجيب الطقس دلوقتي — جرب تاني";
        }
    }

    private static double[] geocode(String city) {
        try {
            String url = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=ar&format=json&name="
                    + java.net.URLEncoder.encode(city, "UTF-8");
            Http.Res r = Http.get(url, 15000);
            if (r.ioError != null || r.body == null) return null;
            JSONObject j = new JSONObject(r.body);
            JSONArray res = j.optJSONArray("results");
            if (res == null || res.length() == 0) return null;
            JSONObject g = res.getJSONObject(0);
            return new double[]{g.getDouble("latitude"), g.getDouble("longitude")};
        } catch (Exception e) {
            return null;
        }
    }

    private static String describe(int code) {
        if (code == 0) return "صافي";
        if (code == 1) return "صافي غالبًا";
        if (code == 2) return "غيوم متفرقة";
        if (code == 3) return "غائم";
        if (code == 45 || code == 48) return "شبورة";
        if (code >= 51 && code <= 57) return "رشّة خفيفة";
        if (code >= 61 && code <= 65) return "مطر";
        if (code == 66 || code == 67) return "مطر متجمد";
        if (code >= 71 && code <= 77) return "تلج";
        if (code >= 80 && code <= 82) return "زخات مطر";
        if (code >= 85 && code <= 86) return "زخات تلج";
        if (code >= 95) return "عاصفة رعدية";
        return "";
    }
}
