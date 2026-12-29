# المكتبة الإسلامية — تطبيق Android

المشروع مبني بـ HTML وCSS وJavaScript، وتم تجهيزه ليعمل كتطبيق Android باستخدام Capacitor. تُحمَّل ملفات الموقع محليًا داخل التطبيق، بينما تحتاج البيانات والبث والصوت إلى اتصال بالإنترنت.

## المتطلبات

- Node.js 20 أو أحدث وnpm
- Android Studio مع Android SDK Platform 35 وAndroid SDK Build-Tools
- JDK 17

يمكن تثبيت مكونات Android المطلوبة من **Android Studio > Tools > SDK Manager**.

## تنزيل التطبيق وتثبيته على هاتف Android

إذا نُشر ملف APK على GitHub:

1. افتح صفحة المشروع على GitHub، ثم اختر **Releases**. يمكنك فتح أحدث إصدار مباشرةً من `https://github.com/<USERNAME>/<REPOSITORY>/releases/latest` بعد استبدال القيم باسم صاحب المستودع واسم المشروع.
2. من قسم **Assets** نزّل ملف `app-debug.apk` أو ملف APK الذي أرفقه ناشر الإصدار. لا تنزّل **Source code (zip)** إذا كان هدفك تثبيت التطبيق؛ هذا يحتوي على ملفات المشروع وليس تطبيقًا جاهزًا.
3. افتح ملف APK من مجلد **التنزيلات** على الهاتف، ثم وافق على التثبيت. إذا طلب Android ذلك، اسمح مؤقتًا للمتصفح أو تطبيق الملفات بتثبيت تطبيقات غير معروفة، ثم أعد محاولة فتح الملف.
4. بعد انتهاء التثبيت، افتح **المكتبة الإسلامية** من قائمة التطبيقات.

نزّل ملفات APK من صفحة المشروع الرسمية فقط. قد تختلف أسماء خيارات السماح بالتثبيت حسب إصدار Android.

> إذا لم تجد قسم **Releases** أو ملف APK ضمن **Assets**، فهذا يعني أنه لم يُنشر ملف تثبيت جاهز بعد. نزّل ملفات المشروع وابنِ APK باتباع الخطوات أدناه، أو اطلب من ناشر المشروع إرفاق ملف APK بإصدار GitHub.

## تنزيل ملفات المشروع من GitHub وبناء التطبيق

1. افتح صفحة المشروع على GitHub واختر **Code > Download ZIP**، ثم فك ضغط الملف على الكمبيوتر. أو استنسخ المستودع من الطرفية:

   ```powershell
   git clone https://github.com/<USERNAME>/<REPOSITORY>.git
   cd <REPOSITORY>
   ```

2. ثبّت المتطلبات المذكورة أعلاه، ثم افتح PowerShell في مجلد المشروع وشغّل:

   ```powershell
   npm install
   ```

3. إذا كان مجلد `android/` موجودًا في ملفات المشروع، انتقل مباشرةً إلى [بناء APK للتجربة](#بناء-apk-للتجربة). إذا لم يكن موجودًا، أنشئ مشروع Android أول مرة:

   ```powershell
   npm run android:add
   ```

4. ابنِ ملف APK، ثم انقله إلى الهاتف بكابل USB أو نزّله من مساحة تخزين موثوقة:

   ```powershell
   npm run android:apk
   ```

   مكان الملف الناتج موضح في القسم التالي. بعد نقله إلى الهاتف، اتبع خطوات تثبيت APK أعلاه.

## فتح المشروع في Android Studio

```powershell
npm run android:open
```

## بناء APK للتجربة

بعد إنشاء مشروع Android وتثبيت Android SDK Platform 35، شغّل:

```powershell
npm run android:apk
```

يوجد ملف APK التجريبي في:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

لإنشاء APK أو AAB موقّع للنشر، استخدم **Build > Generate Signed Bundle / APK** في Android Studio.

## تحديث ملفات التطبيق

بعد تعديل `index.html` أو ملفات `CSS/` أو `JS/`، شغّل:

```powershell
npm run android:sync
```

ثم أعد تشغيل التطبيق أو ابنِه من جديد. الملفات المولّدة داخل `www/` ليست مصدرًا للتعديل.
