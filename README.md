# HskLab

تطبيق أندرويد لمذاكرة مفردات اللغة الصينية: HSK 1 (150 كلمة)، HSK 2 (150 كلمة)، وقاموس كامل (993 وحدة) - كل قسم بتقدمه وحفظه المنفصل.

Native Android app (Kotlin, Views/XML) built entirely from the Linux CLI - no Android Studio.

## بناء وتثبيت

```bash
python3 connect-device.py        # wireless adb (finds the phone even when the port/IP changes)
./gradlew installDebug
```

## نشر تحديث

التطبيق بيتحدّث نفسه من جوه من غير Google Play:

```bash
./release.py 1.2 "إيه الجديد في النسخة دي"
```

السكربت بيزوّد رقم الإصدار، يبني الـ APK، يحدّث `updates/version.json` ويرفعه على GitHub.
أي نسخة متثبتة عند أي حد بتقرا الملف ده عند فتحها وتقترح التحديث (بتحميل وتثبيت بضغطة).

## هيكل البيانات

- `Hsk1Data.kt` / `Hsk2Data.kt` - قوائم المستويين.
- `DictionaryData.kt` - القاموس الكامل المستخرج من ملفات HSK.
- `StudyStore.kt` - حفظ التقدم لكل قسم على حدة (SharedPreferences).
- `UpdateChecker.kt` - فحص وتحميل التحديثات.
