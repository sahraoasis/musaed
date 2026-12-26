package com.mr.musaed;

import java.util.ArrayList;
import java.util.List;

/** قاموس بحث عربي لمكتبات الأيقونات الإنجليزية + تصنيفات جاهزة. */
public final class ArabicWords {

    private static final String[][] MAP = {
            {"قلب", "heart"}, {"هاتف", "phone"}, {"موبايل", "smartphone"}, {"اتصال", "call phone"},
            {"رسالة", "message chat"}, {"بريد", "mail envelope"}, {"ايميل", "mail"}, {"تنبيه", "bell notification"},
            {"بحث", "search"}, {"اعدادات", "settings gear"}, {"ضبط", "settings"}, {"مستخدم", "user person"},
            {"حساب", "user account"}, {"مجموعة", "users group"}, {"رئيسية", "home house"}, {"بيت", "home"},
            {"ملف", "file document"}, {"مستند", "file document"}, {"مجلد", "folder"}, {"ورقة", "file paper"},
            {"قلم", "pen pencil"}, {"كتابة", "pen edit"}, {"حفظ", "save download"}, {"تنزيل", "download"},
            {"تحميل", "download"}, {"رفع", "upload"}, {"مشاركة", "share"}, {"حذف", "trash delete"},
            {"تعديل", "edit pencil"}, {"اضافة", "plus add"}, {"تم", "check"}, {"صح", "check"}, {"اغلاق", "x close"},
            {"قفل", "lock"}, {"فتح", "unlock open"}, {"مفتاح", "key"}, {"حماية", "shield security"},
            {"امان", "shield"}, {"سحابة", "cloud"}, {"شمس", "sun"}, {"قمر", "moon"}, {"مطر", "rain cloud"},
            {"ثلج", "snow"}, {"رياح", "wind"}, {"مظلة", "umbrella"}, {"حرارة", "thermometer"},
            {"صورة", "image photo"}, {"كاميرا", "camera"}, {"فيديو", "video film"}, {"موسيقى", "music"},
            {"صوت", "volume speaker sound"}, {"مايك", "mic microphone"}, {"سماعة", "headphone"},
            {"تشغيل", "play"}, {"ايقاف", "pause stop"}, {"سيارة", "car"}, {"طيارة", "plane"},
            {"طيران", "plane"}, {"سفر", "plane luggage"}, {"قطار", "train"}, {"اتوبيس", "bus"},
            {"سفينة", "ship"}, {"دراجة", "bike"}, {"خريطة", "map"}, {"موقع", "map pin location"},
            {"مكان", "map pin"}, {"اتجاه", "navigation compass"}, {"عالم", "globe world"},
            {"طعام", "food utensils"}, {"اكل", "food"}, {"قهوة", "coffee"}, {"كوباية", "cup"},
            {"بيتزا", "pizza"}, {"كيكة", "cake"}, {"تفاحة", "apple"}, {"مطعم", "utensils restaurant"},
            {"شوب", "shopping cart"}, {"تسوق", "shopping cart"}, {"عربة", "cart"}, {"شنطة", "bag"},
            {"متجر", "store shop"}, {"هدية", "gift"}, {"طرد", "package box"}, {"شحن", "truck shipping"},
            {"فاتورة", "receipt invoice"}, {"فلوس", "money dollar wallet"}, {"محفظة", "wallet"},
            {"بطاقة", "credit card"}, {"بنك", "bank"}, {"نسبة", "percent"}, {"رسم", "chart"},
            {"احصاء", "chart bar"}, {"نمو", "trending up"}, {"هدف", "target goal"}, {"شغل", "briefcase work"},
            {"شركة", "building company"}, {"تقويم", "calendar"}, {"موعد", "calendar clock"},
            {"ساعة", "clock time"}, {"وقت", "clock"}, {"كود", "code"}, {"برمجة", "code terminal"},
            {"سيرفر", "server"}, {"قاعدة", "database"}, {"بيانات", "database"}, {"معالج", "cpu chip"},
            {"واي فاي", "wifi"}, {"شبكة", "wifi network"}, {"بطارية", "battery"}, {"بلوتوث", "bluetooth"},
            {"شاشة", "monitor screen"}, {"لابتوب", "laptop"}, {"كمبيوتر", "monitor computer"},
            {"طباعة", "printer"}, {"رياضة", "dumbbell sport"}, {"جيم", "dumbbell gym"}, {"جري", "run"},
            {"صحة", "health heart pulse"}, {"دكتور", "stethoscope doctor"}, {"دوا", "pill medicine"},
            {"حقنة", "syringe"}, {"مستشفى", "hospital"}, {"تعليم", "graduation education"},
            {"مدرسة", "school"}, {"كتاب", "book"}, {"مذاكرة", "book study"}, {"نجمة", "star"},
            {"مفضلة", "star bookmark"}, {"اعجاب", "thumbs up like"}, {"ضحك", "smile"}, {"وجه", "smile face"},
            {"حزين", "sad"}, {"معلومة", "info"}, {"مساعدة", "help"}, {"تحذير", "alert warning"},
            {"خطأ", "x error bug"}, {"تحديث", "refresh reload"}, {"تدوير", "rotate"}, {"تكبير", "maximize"},
            {"تصغير", "minimize"}, {"عين", "eye"}, {"اخفاء", "eye off"}, {"طاقة", "power zap"},
            {"نشاط", "activity"}, {"ورقة شجر", "leaf"}, {"شجرة", "tree"}, {"زهرة", "flower"},
            {"جبل", "mountain"}, {"ماء", "droplet water"}, {"نار", "flame fire"}, {"قطة", "cat"},
            {"كلب", "dog"}, {"عصفور", "bird"}, {"سمكة", "fish"}, {"حيوان", "paw animal"},
            {"سهم", "arrow"}, {"قائمة", "list menu"}, {"شبكة مربعات", "grid"}, {"فلتر", "filter"},
            {"رابط", "link"}, {"نسخ", "copy"}, {"مرفق", "paperclip attachment"}, {"ارشيف", "archive zip"},
            {"ضغط", "zip archive"}, {"علامة", "bookmark flag"}, {"علم", "flag"}, {"تثبيت", "pin"},
            {"جرس", "bell"}, {"زمن", "clock"}, {"خريطة ذهنية", "git branch"}, {"فرع", "git branch"},
            {"ملاحظة", "notebook note"}, {"دفتر", "notebook"}, {"الة حاسبة", "calculator"},
            {"حاسبة", "calculator"}, {"نسبة مئوية", "percent"}, {"هاشتاج", "hash"}, {"ات", "at sign"},
            {"تشغيل طاقة", "power"}, {"تخزين", "hard drive storage"}, {"ساعة يد", "watch"},
            {"تابلت", "tablet"}, {"شاحن", "battery charging"}, {"بوصلة", "compass"}, {"عربة تسوق", "cart"},
            {"برجر", "burger"}, {"ساندوتش", "sandwich"}, {"عصير", "drink cup"}, {"مياه", "droplet"},
            {"قفل شاشة", "lock"}, {"معرض", "image gallery"}, {"البوم", "image album"},
            {"العاب", "game"}, {"لعبة", "game"}, {"فيديو بلاي", "play video"}, {"راديو", "radio"}
    };

    public static final String[] CATEGORIES = {
            "الكل", "واجهة", "اتصال", "ملفات", "وسائط", "أعمال", "تسوق", "سفر",
            "طعام", "صحة", "تعليم", "تقنية", "طقس", "طبيعة", "حيوانات", "حماية"
    };

    private static final String[][] CAT_KEYWORDS = {
            {"واجهة", "arrow,chevron,menu,check,plus,minus,close,x,search,filter,settings,more,grid,list,eye,star,heart,home,user,info,alert,help,refresh,edit,trash,copy,lock,key,bookmark,flag,pin,share,link"},
            {"اتصال", "phone,call,mail,envelope,message,chat,send,bell,notification,wifi,signal,share,link,at,megaphone,inbox,comment"},
            {"ملفات", "file,folder,doc,document,clipboard,archive,book,note,paperclip,save,download,upload,disk,drive,printer,scan"},
            {"وسائط", "camera,image,photo,video,film,music,mic,microphone,headphone,play,pause,volume,speaker,radio,podcast,gallery,picture"},
            {"أعمال", "briefcase,chart,graph,trending,target,wallet,credit,card,dollar,receipt,invoice,building,calculator,percent,coins,bank,business,coin,money"},
            {"تسوق", "cart,bag,store,shop,tag,gift,package,box,truck,discount,shopping,basket,barcode"},
            {"سفر", "plane,flight,map,compass,navigation,car,bus,train,ship,boat,luggage,ticket,globe,world,pin,location,route,road"},
            {"طعام", "coffee,cup,utensils,food,pizza,cake,apple,egg,fish,drink,bottle,cookie,burger,sandwich,restaurant,chef,beer,wine"},
            {"صحة", "heart,pulse,stethoscope,pill,syringe,thermometer,activity,dumbbell,bike,run,health,medical,first,aid,hospital,doctor"},
            {"تعليم", "book,graduation,school,pencil,pen,notebook,award,certificate,study,learn,teacher,student,library"},
            {"تقنية", "code,terminal,server,database,cpu,chip,git,bug,cloud,monitor,laptop,phone,battery,bluetooth,hard,drive,wifi,api,braces,binary"},
            {"طقس", "sun,moon,cloud,rain,snow,wind,umbrella,thermometer,droplet,flame,weather,storm,thunder"},
            {"طبيعة", "leaf,tree,flower,mountain,sun,drop,flame,globe,seed,plant,forest,wave"},
            {"حيوانات", "cat,dog,bird,fish,paw,animal,bug,bee,butterfly,horse,rabbit"},
            {"حماية", "shield,lock,key,security,eye,off,check,badge,fingerprint,password,protect"}
    };

    private ArabicWords() {}

    public static boolean isArabic(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    /** يرجّع كلمات إنجليزية للبحث؛ لو الاستعلام إنجليزي بيرجع نفسه. */
    public static List<String> toEnglish(String q) {
        List<String> out = new ArrayList<>();
        String s = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.isEmpty()) return out;
        if (!isArabic(s)) {
            out.add(s);
            return out;
        }
        for (String[] row : MAP) {
            if (s.contains(row[0])) {
                for (String en : row[1].split(" ")) {
                    if (!en.isEmpty() && !out.contains(en)) out.add(en);
                }
            }
        }
        // لو مفيش تطابق، جرّب أي كلمة إنجليزية جوه الاستعلام
        if (out.isEmpty()) {
            for (String part : s.split("\\s+")) {
                if (!part.isEmpty() && !isArabic(part) && !out.contains(part)) out.add(part);
            }
        }
        return out;
    }

    public static String[] keywordsFor(String category) {
        for (String[] row : CAT_KEYWORDS) {
            if (row[0].equals(category)) return row[1].split(",");
        }
        return null;
    }
}
