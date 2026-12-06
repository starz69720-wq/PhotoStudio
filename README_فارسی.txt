راهنمای ساخت APK با گیت‌هاب (بدون اندروید استودیو)

۱) در github.com حساب بساز و یک Repository جدید بساز (مثلاً PhotoStudioPro).
۲) همهٔ فایل‌های این پروژه را با همین پوشه‌بندی در آن آپلود کن.
   - روی کامپیوتر: Add file > Upload files و کل محتوای پوشه را بکش.
     (پوشهٔ .github هم باید آپلود شود؛ اگر مخفی بود، نمایش فایل‌های مخفی را روشن کن.)
   - روی گوشی: چون پوشه آپلود نمی‌شود، از Add file > Create new file استفاده کن.
     در بالای صفحه اسم فایل را با مسیر کامل بنویس (مثلاً app/build.gradle.kts)
     و متن فایل را کپی کن. برای همهٔ فایل‌های لیست پایین این کار را بکن.
۳) بعد از آپلود، به تب Actions برو. ساخت خودکار شروع می‌شود (حدود ۵ تا ۱۰ دقیقه).
   اگر شروع نشد: Build APK > Run workflow.
۴) وقتی تیک سبز شد، روی آخرین اجرا بزن، پایین صفحه در بخش Artifacts
   فایل PhotoStudioPro-debug-apk را دانلود کن، از حالت zip دربیاور و APK را نصب کن.
   (در گوشی باید «نصب از منابع ناشناس» را برای مرورگر یا فایل‌منیجر روشن کنی.)
۵) اگر ساخت قرمز شد، روی مرحلهٔ قرمز بزن، متن ارور را کپی کن و برای من بفرست.

لیست فایل‌ها:
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  .gitignore
  .github/workflows/build.yml
  app/build.gradle.kts
  app/src/main/AndroidManifest.xml
  app/src/main/res/values/strings.xml
  app/src/main/res/values/themes.xml
  app/src/main/res/drawable/ic_launcher.xml
  app/src/main/java/com/photostudiopro/app/MainActivity.kt
  app/src/main/java/com/photostudiopro/app/SplashScreen.kt
  app/src/main/java/com/photostudiopro/app/HomeScreen.kt
  app/src/main/java/com/photostudiopro/app/Theme.kt
