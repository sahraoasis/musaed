package com.mr.musaed;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** يحوّل طلب فيديو عربي لوصف إنجليزي جاهز للصق في مواقع توليد الفيديو. */
public final class PromptHelper {

    public static final String SYSTEM =
            "أنت خبير كتابة برومبتات لتوليد الفيديو بالذكاء الاصطناعي. "
                    + "بتاخد طلب عربي وترجّعه برومبت إنجليزي واحد قوي (سطر إلى ثلاث سطور) يوصف: "
                    + "الموضوع والحركة، الأسلوب البصري، الكاميرا، الإضاءة، والمزاج. "
                    + "قواعد: إنجليزي بس، بدون شرح ولا مقدمات ولا ترجمة للطلب نفسه، "
                    + "ممنوع تطلب حروف أو كلمات عربية تظهر جوه الفيديو، وممنوع تختلق تفاصيل عن علامة تجارية.";

    public static final String NOTE =
            "الحروف العربية اللي تظهر جوه الفيديو نفسه غير موثوقة في النماذج دي — "
                    + "أفضل نتيجة إن الفيديو يطلع من غير نص، وتضيف النص العربي بعدها في تطبيق تعديل.";

    private static final String[][] MAP = {
            // موضوعات
            {"قهوة", "coffee cup with steam"}, {"كوباية", "coffee cup"}, {"كوب", "glass"}, {"مقهى", "cozy cafe interior"}, {"مطعم", "restaurant table"},
            {"طعام", "food close-up"}, {"برجر", "burger"}, {"عصير", "fresh juice glass"},
            {"سيارة", "car"}, {"عربية", "car"}, {"موبايل", "smartphone"}, {"تليفون", "smartphone"},
            {"لابتوب", "laptop"}, {"ساعة", "watch"}, {"عطر", "perfume bottle"}, {"حقيبة", "handbag"},
            {"ملابس", "clothing"}, {"حذاء", "sneakers"}, {"منتج", "product hero shot"},
            {"بحر", "sea waves"}, {"البحر", "sea waves"}, {"للبحر", "sea waves"}, {"صحراء", "desert dunes"}, {"جبل", "mountain landscape"},
            {"مدينة", "city skyline"}, {"شارع", "street scene"}, {"بيت", "house exterior"},
            {"حديقة", "garden"}, {"مطر", "rain"}, {"ثلج", "snowfall"}, {"شمس", "sunlight"},
            {"غروب", "sunset"}, {"شروق", "sunrise"}, {"ليل", "night scene"}, {"نجوم", "starry sky"},
            {"شخص", "a person"}, {"راجل", "a man"}, {"ست", "a woman"}, {"طفل", "a child"},
            {"عامل", "a worker"}, {"فريق", "a team"}, {"عائلة", "a family"}, {"رياضي", "an athlete"},
            {"كلب", "a dog"}, {"قطة", "a cat"}, {"عصفور", "a bird"}, {"سمك", "fish"},
            {"نبات", "plants"}, {"زهرة", "flowers"}, {"مكتب", "modern office"}, {"مصنع", "factory"},
            {"مستشفى", "hospital"}, {"مدرسة", "school"}, {"مول", "shopping mall"},
            // أسلوب
            {"واقعي", "photorealistic"}, {"سينمائي", "cinematic"}, {"احترافي", "professional"},
            {"انمي", "anime style"}, {"أنمي", "anime style"}, {"كرتون", "cartoon style"},
            {"ثلاثي الابعاد", "3D render"}, {"ثلاثي الأبعاد", "3D render"}, {"رسم", "illustration"},
            {"زيتي", "oil painting"}, {"مائي", "watercolor"}, {"فخم", "luxury look"},
            {"بسيط", "minimal clean look"}, {"قديم", "vintage look"}, {"مستقبلي", "futuristic"},
            {"نيون", "neon lights"}, {"ابيض واسود", "black and white"}, {"أبيض وأسود", "black and white"},
            // كاميرا
            {"قريبة", "close-up shot"}, {"واسعة", "wide shot"}, {"متوسطة", "medium shot"},
            {"درون", "aerial drone shot"}, {"طائرة", "aerial drone shot"}, {"بان", "smooth pan"},
            {"تكبير", "slow zoom in"}, {"تصغير", "slow zoom out"}, {"دوران", "orbiting camera"},
            {"بطيئة", "slow motion"}, {"بطيء", "slow motion"}, {"سريعة", "fast motion"},
            {"تايم لابس", "timelapse"}, {"ثابتة", "static shot"}, {"يد", "handheld camera"},
            // إضاءة ومزاج
            {"اضاءة ناعمة", "soft lighting"}, {"إضاءة ناعمة", "soft lighting"},
            {"اضاءة قوية", "dramatic lighting"}, {"استوديو", "studio lighting"},
            {"دافئ", "warm tones"}, {"بارد", "cool tones"}, {"ملون", "vibrant colors"},
            {"هادئ", "calm mood"}, {"حماسي", "energetic mood"}, {"حزين", "melancholic mood"},
            {"مرح", "playful mood"}, {"فخامة", "premium feel"}
    };

    private PromptHelper() {}

    /** قالب ترجمة بدون أي مزود: يجمع الكلمات اللي يعرفها في وصف إنجليزي. */
    public static String template(String arabic) {
        if (arabic == null) return "";
        String s = arabic.trim();
        if (s.isEmpty()) return "";
        String low = s.toLowerCase(Locale.ROOT);
        List<String> parts = new ArrayList<>();
        for (String[] row : MAP) {
            if (!hasWord(low, row[0].toLowerCase(Locale.ROOT))) continue;
            boolean dup = false;
            for (String p : parts) {
                if (p.contains(row[1]) || row[1].contains(p)) {
                    dup = true;
                    break;
                }
            }
            if (!dup) parts.add(row[1]);
        }
        StringBuilder sb = new StringBuilder();
        if (parts.isEmpty()) {
            sb.append("A short cinematic video shot of the scene described by the user");
        } else {
            for (int i = 0; i < parts.size() && i < 8; i++) {
                if (i > 0) sb.append(", ");
                sb.append(parts.get(i));
            }
        }
        sb.append(", high detail, natural motion, 4k, no text, no letters, no watermark");
        return sb.toString();
    }

    public static boolean templateMatched(String arabic) {
        if (arabic == null) return false;
        String low = arabic.toLowerCase(Locale.ROOT);
        for (String[] row : MAP) if (hasWord(low, row[0].toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    /** مطابقة كلمة كاملة: «قطة» ما تتطابقش جوه «لقطة»، و«يد» ما تتطابقش جوه «فيديو». */
    static boolean hasWord(String text, String key) {
        if (key.isEmpty()) return false;
        int from = 0;
        while (true) {
            int i = text.indexOf(key, from);
            if (i < 0) return false;
            int before = i - 1;
            int after = i + key.length();
            boolean okBefore = beforeOk(text, before, key.length());
            boolean okAfter = after >= text.length() || !isArabicLetter(text.charAt(after));
            if (okBefore && okAfter) return true;
            from = i + 1;
        }
    }

    /** يسمح بحروف الجر وال التعريف قبل الكلمة الطويلة: «للبحر» فيها «بحر». */
    static boolean beforeOk(String text, int before, int keyLen) {
        if (before < 0) return true;
        if (!isArabicLetter(text.charAt(before))) return true;
        if (keyLen < 4) return false;
        int j = before;
        int prefixes = 0;
        while (j >= 0 && prefixes < 2 && "لبوفكا".indexOf(text.charAt(j)) >= 0) {
            j--;
            prefixes++;
        }
        return j < 0 || !isArabicLetter(text.charAt(j));
    }

    static boolean isArabicLetter(char c) {
        return (c >= 0x0621 && c <= 0x064A) || (c >= 0x0660 && c <= 0x0669) || c == 0x0640;
    }

    /** طلب التحويل للمزود. */
    public static String aiRequest(String arabic) {
        return "حوّل الطلب ده لبرومبت فيديو إنجليزي:\n" + (arabic == null ? "" : arabic.trim());
    }
}
