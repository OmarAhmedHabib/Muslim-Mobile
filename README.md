# مسلم

تطبيق Android عربي باسم **مسلم**. بدأ نقل واجهة Android إلى Kotlin وJetpack Compose مع الإبقاء على تجربة الويب الحالية المبنية بـ HTML وCSS وJavaScript وCapacitor متاحة أثناء الانتقال.

**حالة النقل:** شاشة Android الأصلية توفر تنقلاً RTL، وخيارات مظهر فاتح/داكن/حسب النظام، وعداد تسبيح يحفظ تقدمه محلياً. أقسام القرآن والبث والمكتبة ما زالت تفتح تجربة الويب الحالية؛ لم تُنقل بعد إلى وحدات Android أصلية، ولم تُختبر هذه النسخة على جهاز فعلي. لا تعتبرها إصداراً مكتملاً للنشر.

## تنزيل التطبيق وتثبيته على Android

### أحدث إصدار

[![تنزيل أحدث إصدار Android](https://img.shields.io/badge/تنزيل-أحدث%20إصدار%20Android-2e7d32?logo=android&logoColor=white)](https://github.com/OmarAhmedHabib/Muslim-Mobile/releases/latest)

1. افتح [صفحة أحدث إصدار](https://github.com/OmarAhmedHabib/Muslim-Mobile/releases/latest) من هاتف Android.
2. في قسم **Assets**، نزّل ملف APK. إذا كان الاسم يحتوي على `debug-signed-testing` فهذا إصدار تجريبي موقّع بمفتاح التطوير وليس بمفتاح إنتاج؛ أما ملف APK في الإصدار الموقّع للنشر فيكون اسمه مثل `Muslim-Mobile-1.0.0.apk`.
3. بعد اكتمال التنزيل، افتح ملف APK من إشعار التنزيل أو من مجلد **التنزيلات**.
4. إذا طلب Android السماح بالتثبيت من هذا المصدر، اختر **الإعدادات** وفعّل **السماح من هذا المصدر** للمتصفح أو تطبيق الملفات الذي فتح الملف، ثم ارجع وأعد فتح APK.
5. اختر **تثبيت**، ثم افتح **مسلم** من قائمة التطبيقات.

نزّل التطبيق من صفحة الإصدارات الرسمية فقط. قد تختلف أسماء خيارات التثبيت باختلاف إصدار Android والشركة المصنّعة.

### تنزيل إصدار تجريبي من GitHub Actions

تُنشأ نسخة Debug تلقائيًا عند كل دفع إلى فرع `main`، ويمكن بدء بناء يدوي:

1. افتح تبويب [Actions](https://github.com/OmarAhmedHabib/Muslim-Mobile/actions).
2. اختر **Build Android APK** ثم افتح آخر تشغيل ناجح.
3. من قسم **Artifacts** نزّل `Muslim-Mobile-Android-APK`.
4. فك ضغط الملف على الهاتف أو الكمبيوتر، ثم ثبّت `app-debug.apk` بالطريقة الموضحة أعلاه.

تُحذف ملفات Actions التجريبية بعد 30 يومًا. لا تُعد نسخة Debug بديلاً عن إصدار موقّع للنشر.

## إنشاء إصدار جديد

عند إنشاء ودفع وسم إصدار مثل `v1.0.0`، ينشئ GitHub Actions إصدارًا في صفحة **Releases** ويرفق به APK:

```bash
git tag v1.0.0
git push origin v1.0.0
```

إذا لم تُضبط أسرار التوقيع أدناه، ينشر سير العمل APK موقّعًا بمفتاح Android debug الافتراضي، باسم يتضمن `debug-signed-testing`، ويعلّم الإصدار كتجريبي. يمكن تثبيته للاختبار، لكنه ليس موقّعًا بمفتاح إنتاج ولا ينبغي اعتباره إصدارًا إنتاجيًا. لتوقيع الإصدارات للنشر، أضف الأسرار التالية من **Settings > Secrets and variables > Actions**:

| اسم السر | المحتوى |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | ملف keystore بصيغة Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | كلمة مرور keystore |
| `ANDROID_KEY_ALIAS` | اسم المفتاح داخل keystore |
| `ANDROID_KEY_PASSWORD` | كلمة مرور المفتاح |

تُستخدم هذه القيم في سير عمل GitHub فقط؛ لا تضع كلمات المرور أو ملف التوقيع في المستودع. يجب الحفاظ على ملف keystore نفسه للمحافظة على إمكانية تحديث التطبيق المثبت بالتوقيع ذاته.

## البناء محليًا (اختياري)

يتطلب البناء على الكمبيوتر Node.js 20 أو أحدث وJDK 21 وAndroid SDK Platform 35 وBuild Tools 35.0.0. لا تحتاج إلى تثبيت أدوات التطوير على الهاتف لتنزيل APK وتثبيته.

```bash
npm ci
npm run android:sync
npm run android:apk
```

ينتج APK التجريبي في `android/app/build/outputs/apk/debug/app-debug.apk`.

الأوامر المتاحة:

- `npm run build` — تجهيز ملفات الويب في `www/`.
- `npm run android:sync` — تجهيز ملفات الويب ومزامنة Capacitor مع Android.
- `npm run android:apk` — مزامنة المشروع وبناء APK تجريبي والتحقق من وجوده.
- `npm run android:open` — فتح مشروع Android في Android Studio.

عدّل ملفات المصدر في `index.html` و`CSS/` و`JS/`، ثم شغّل المزامنة قبل البناء. لا تعدّل الملفات المولّدة داخل `www/` مباشرة.
