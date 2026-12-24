# مختبر HSK (HskLab)

تطبيق أندرويد عربي (RTL) لمذاكرة مفردات HSK 1 و HSK 2 بالكروت، مع قاموس مختار للكلمات القصيرة ومرجع قواعد كامل لـ HSK 1 و 2. الواجهة بـ Jetpack Compose و Material 3، وكل التقدم بيتحفظ تلقائياً على الجهاز.

## التشغيل

| الخطوة | الأمر |
|---|---|
| بناء نسخة الديبج | `./gradlew assembleDebug` |
| تشغيل اختبارات الوحدة | `./gradlew testDebugUnitTest --offline` |
| تثبيت على جهاز/محاكي متصل | `./gradlew installDebug` |

المتطلبات: JDK 17، Android SDK 35 (`ANDROID_HOME` أو `sdk.dir` في `local.properties`)، و Gradle wrapper 8.9 مع AGP 8.7.3 و Kotlin 2.0.21. المشروع بيشتغل مع `compileSdk`/`targetSdk` 35 و `minSdk` 24.

## البنية

- `app/src/main/java/com/medo/hsklab/`
  - `ui/` شاشات Compose: الرئيسية، المذاكرة (`StudyScreen`)، البحث، القواعد وتفاصيلها، والتنقل اليدوي (`Navigation.kt`).
  - `StudyStore.kt` حفظ التقدم لكل مجموعة (التقييمات، الغلط، ترتيب الأسئلة، الموضع) في `SharedPreferences` باسم `hsk_progress`.
  - `SearchIndex.kt` بحث موحّد على المجموعات الثلاثة: هانزي، بينيين من غير تشكيل، معنى عربي، نطق عربي، أو إنجليزي.
  - `UpdateChecker.kt` فحص تحديث من `updates/version.json` وتنزيل الـ APK عبر FileProvider.
  - `Levels.kt` تعريف المجموعات: HSK 1، HSK 2، والقاموس.
- `app/src/main/assets/grammar.json` محتوى القواعد (البداية، HSK 1، HSK 2، والملاحق).
- `app/src/main/java/com/medo/hsklab/*Data.kt` بيانات المفردات (150 كلمة HSK 1، 149 كلمة HSK 2، 348 مدخل قصير للقاموس).
- `app/src/test/java/com/medo/hsklab/` اختبارات JUnit للبحث وتماسك البيانات وترميز شاشات التنقل.

## ملاحظات عن البيانات

- القاموس مبني على `chinese_words_dictionary.md` بعد استبعاد الجمل الطويلة والأجزاء الملزوقة من الـ OCR: كل المدخلات 4 هانزي أو أقل.
- تم تغيير مفتاح تقدم القاموس لـ `dictionary_v2` عشان الإحداثيات المحفوظة القديمة متتشابهش بعد الفلترة.
- حقل `sound` (النطق بالعربي التقريبي) متوفر لكل كلمات HSK 1 والقاموس، ولسه ناقص في معظم كلمات HSK 2، فالواجهة بتخفي السطر لما يكون فاضي.
- مفاتيح التقدم المحفوظة: `hsk1`، `hsk2`، `dictionary_v2`.

## التحديث من داخل التطبيق

`UpdateChecker` بيقرأ نسخة جديدة من العنوان الثابت `VERSION_URL` جوه الملف. لازم النسخة المنشورة لها `versionCode` أعلى من المثبتة، و `apkUrl` مباشر. التثبيت بيحتاج إذن "تثبيت تطبيقات غير معروفة" للمرة الأولى.

## نشر إصدار جديد

```bash
./release.py 2.1 "ملاحظات التحديث"
```

السكربت بيزوّد `versionCode`، يبني الـ APK، يحدّث `updates/version.json` والـ APK في `updates/`، يعمل commit و push، وبعدها يعمل tag `v2.1` يشغّل GitHub Actions اللي بتنشئ Release صفحة بالـ APK. أي نسخة متثبتة بتقرأ `updates/version.json` أول ما تفتح وتقترح التحديث.

## أدوات إضافية

- `tools/build_grammar.py` + `content/HSK1-2-grammar-ar.md`: مصدر ومولّد `app/src/main/assets/grammar.json`.
- `connect-device.py`: إعادة توصيل adb لاسلكياً لو الجهاز مش ظاهر أو البورت اتغير.
