# مساعدي — مساعد صوتي عربي لأندرويد

تطبيق أندرويد عربي (RTL) خفيف: بتتكلم أو بتكتب أمر، والتطبيق ينفّذه على طول. الأوامر السريعة شغالة **أوفلاين** من غير نت، وأي سؤال مفتوح بيروح لمزوّد ذكاء اصطناعي واحد انت اللي تختاره وتحط مفتاحه بنفسك.

- **الباكدج:** `com.mr.musaed`
- **الاسم الظاهر:** مساعدي
- **minSdk 24 (أندرويد 7+) / targetSdk 34**
- **الحجم:** حوالي ١٠٠ كيلوبايت — بدون أي مكتبات خارجية (لا AndroidX ولا Material ولا Gradle)
- **بدون تتبع ولا سيرفر وسيط:** كل الاتصالات HTTPS ومباشرة للمزوّد اللي انت اختارته

## المميزات

**إدخال ورد صوتي**
- إدخال صوتي عربي عبر `SpeechRecognizer` (ar-EG) بزر مايك كبير.
- رد صوتي عربي عبر TTS النظام، ويتقفل/يتشغّل بضغطة مطوّلة على المايك.

**أوامر أوفلاين فورية**
- الكشاف (تشغيل/إطفاء/تبديل) عبر `CameraManager.setTorchMode`.
- منبه ومؤقت بصيغ طبيعية: «منبه ٧ الصبح»، «نبهني ٦:٣٠ مساءً»، «منبه ٧ إلا ربع»، «مؤقت ١٠ دقايق»، «مؤقت ساعة ونص».
- اتصال باسم من جهات الاتصال (بحث متسامح مع الهمزات: أحمد = احمد).
- فتح تطبيق مثبت بالاسم، أو فتح موقع بالاسم أو بالدومين.
- بحث جوجل ويوتيوب، حاسبة، واتساب لرقم (تحويل الأرقام المصرية ٠١… لـ ٢٠…).
- الساعة والتاريخ، وأمر «مساعدة» بيعرض كل الأوامر.

**الطقس** من Open-Meteo (بدون مفتاح)، مع كاش نص ساعة ومدينة افتراضية من الإعدادات.

**طبقة الذكاء الاصطناعي** (صيغة OpenAI `chat/completions` + محوّل خاص لـ Gemini):
Gemini · Groq · OpenRouter · Mistral · Hugging Face.
- شاشة إعدادات: اختيار المزود الافتراضي، حقل مفتاح لكل مزود، اسم الموديل قابل للتعديل، وزر **اختبار** بيبعت طلب حقيقي ويقول النتيجة.
- المفاتيح بتتخزن **مشفّرة على الجهاز** بمفتاح AES-256-GCM جوه Android Keystore، ومش بتتعرض تاني بعد الحفظ.

**وضع الويب (اختياري)**: يفتح ChatGPT / Claude / Copilot / Gemini في WebView بحسابك، يكتب السؤال في الصفحة ويبعت، ويرجّع الرد نصًا. بيقرا الردود الجديدة اللي ظهرت بعد لحظة الإرسال بس — مش المحادثات القديمة.

**سجل** لآخر ٤٠ أمر ورد، مع زر نسخ للرد.

**فحص تحديث**: التطبيق بيقرا `releases/latest` من GitHub مرة كل ٦ ساعات عند الفتح، ولو فيه نسخة أحدث بيعرض شريط «فيه نسخة جديدة» بزر بيفتح لينك التحميل. مفيش أي تنزيل تلقائي.

## المفاتيح مش في الكود

مفيش أي مفتاح API ولا بيانات حساب في هذا المستودع. كل مفتاح بيحطه المستخدم بنفسه جوه التطبيق في شاشة الإعدادات، وبيتخزن مشفّر على جهازه، والتطبيق بيبعت الطلب على طول للمزوّد اللي اختاره.

## البناء

مفيش Gradle: البناء بـ `aapt2` + `javac` + `d8` + `zipalign` + `apksigner`.

المتطلبات:

| الأداة | الرابط |
| --- | --- |
| JDK 17 | https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse |
| build-tools 34 | https://dl.google.com/android/repository/build-tools_r34-linux.zip |
| platform 34 (android.jar) | https://dl.google.com/android/repository/platform-34-ext7_r03.zip |

بعد فك الضغط خلي الشكل كده:

```
sdk/
  android-14/            # build-tools 34
  android-34/android.jar # platform 34
  jdk17/bin              # JDK 17
```

وبعدين:

```bash
SDK=/path/to/sdk bash build.sh
# يطلع build/musaed-1.0.1-unsigned.apk
```

للبناء الموقّع (لو عندك مفتاحك الخاص):

```bash
SDK=/path/to/sdk KEYSTORE=/path/to/my.jks KEYSTORE_PASS='…' KEY_ALIAS='…' bash build.sh
```

الأيقونة بتتولد بـ `python3 tools/make_icons.py` (محتاج Pillow)، والصور موجودة أصلًا في `res/mipmap-*`.

## هيكل المشروع

```
AndroidManifest.xml
build.sh                      # سكربت البناء الكامل
src/com/mr/musaed/
  MainActivity.java           # الشاشة الرئيسية (مايك + حقل + رد + سجل)
  SettingsActivity.java       # المزودين والمفاتيح والموديلات ووضع الويب وحول
  WebAiActivity.java          # وضع الويب (WebView + حقن السؤال وقراءة الرد)
  Commands.java               # محلل الأوامر العربية وتنفيذها
  AiClient.java               # طلبات المزودين + محوّل Gemini + رسائل الأخطاء
  Providers.java              # قائمة المزودين والموديلات الافتراضية
  Http.java                   # HTTP عبر HttpURLConnection (HTTPS فقط)
  Weather.java                # Open-Meteo
  UpdateCheck.java            # فحص التحديث من GitHub Releases
  Calc.java                   # الحاسبة
  Contacts.java / AppIndex.java / Flashlight.java
  Speech.java / Tts.java      # الإدخال والرد الصوتي
  Crypto.java / Prefs.java / History.java / Ui.java / App.java
res/                          # التخطيطات والستrings والdrawables والأيقونة
tools/make_icons.py
```

## ملاحظات

- التطبيق عربي بالكامل وواجهته RTL.
- مش بيشتغل في الخلفية ولا بيطلب أي إذن زيادة عن اللازم: المايك، جهات الاتصال، الاتصال، الكاميرا (للكشاف) — وكلها بتتطلب وقت الاستخدام بس.
- `EncryptedSharedPreferences` (AndroidX Security) مش مستخدمة عمدًا: بتسحب Tink وAndroidX وتكبّر التطبيق ميجابايتات. التشفير هنا مباشر بـ Android Keystore بنفس الفكرة.

Developed by Mohamed Radwan — 2026
