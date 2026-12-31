# Floris Personal · کیبورد فارسی و انگلیسی

کیبورد اندروید برای فارسی و انگلیسی با تایپ صوتی و ترجمه در خود کیبورد. این نسخهٔ مستقل بر پایهٔ [FlorisBoard 0.5.2](https://github.com/florisboard/florisboard/tree/2e82060251897226c0739b9f52d1d051b02305fb) ساخته شده و کنار نسخهٔ اصلی نصب می‌شود.

[دانلود APK](https://github.com/eb30u/Floris-Personal/releases/download/v0.5.2-personal.1/Floris-Personal.apk) · [سورس ZIP](https://github.com/eb30u/Floris-Personal/archive/refs/tags/v0.5.2-personal.1.zip) · [راهنمای فارسی](docs/Guide-fa.md) · [تغییرات](CHANGELOG.md) · [Build instructions](#build-and-test)

## سه نمای کیبورد

| فارسی | ترجمه پیش از درج | English |
| :---: | :---: | :---: |
| ![چیدمان فارسی با نیم‌فاصله](docs/Cloud-Dark-Persian.png) | ![ویرایش و درج ترجمهٔ انگلیسی](docs/Translation-Persian.png) | ![English layout in Cloud Dark](docs/Cloud-Dark-English.png) |

## پیش از نصب

- **سازگاری** — اندروید ۸ یا جدیدتر روی ARM64 یا x86_64.
- **تایپ دوزبانه** — با کلید کرهٔ زمین زبان را عوض کنید.
- **گفتار و ترجمهٔ ابری** — ابتدا [حریم خصوصی](#حریم-خصوصی) را بخوانید و اطلاعات سرویس خودتان را وارد کنید.

## نصب و استفاده

۱. نسخهٔ آزمایشی را روی اندروید ۸ یا جدیدتر با پردازندهٔ ARM64 یا x86_64 نصب کنید. در تنظیمات اندروید، Floris Personal را فعال و انتخاب کنید. دستگاه‌های ۳۲ بیتی پشتیبانی نمی‌شوند.

۲. برای تغییر زبان، کرهٔ زمین را بزنید. در چیدمان فارسی، میکروفون سمت چپ، حذف سمت راست و نیم‌فاصله کنار فاصله است. تم‌های Cloud و Cloud Dark با روشنایی سیستم تغییر می‌کنند.

### اتصال سرویس گفتار و ترجمه

۳. برای گفتار و ترجمه، بخش **Voice & translation · API** و سپس **Add account or model** را باز کنید. در حالت Google Gemini آدرس و مدل‌ها از قبل وارد شده‌اند. کلید خود را وارد کنید و **Save and activate** را بزنید. برای استفاده از چند کلید، **Add API key** را بزنید.

۴. برای ضبط، میکروفون را لمس کنید. در حالت API با لمس بعدی ضبط ارسال می‌شود. برای لغو پیش از ارسال × را بزنید. برای ترجمه، در نوار ابزار روی نماد ترجمه بزنید، زبان‌ها را انتخاب کنید و متن را بنویسید. پس از بررسی نتیجه، «درج» را بزنید.

### تنظیمات ارائه‌دهندگان

| تنظیم | Google Gemini | سرویس سازگار با OpenAI |
|---|---|---|
| آدرس پایه | `https://generativelanguage.googleapis.com/v1beta` | آدرس HTTPS ارائه‌دهنده، مثلاً `https://example.com/v1` |
| گفتار | `gemini-transcribe-1` یا Flash | `audio/transcriptions` با فایل M4A |
| ترجمه | `gemini-3.6-flash` | `chat/completions` با مدل متنی دلخواه |
| احراز هویت | `x-goog-api-key` | `Authorization: Bearer` |

شناسهٔ قدیمی [Gemini 3.5 Flash](https://ai.google.dev/gemini-api/docs/models/gemini-3.5-flash) هم قابل انتخاب است. گوگل درخواست آن را به ۳٫۶ هدایت می‌کند. در هر حساب می‌توان ۲۰ کلید متفاوت ثبت کرد. در خطای ۴۲۹ برنامه کلید بعدی را امتحان می‌کند و برای همان درخواست بیش از یک بار از هر کلید استفاده نمی‌کند. [سهمیهٔ گوگل](https://ai.google.dev/gemini-api/docs/rate-limits) بین کلیدهای یک پروژه مشترک است.

## حریم خصوصی

کلیدهای شخصی در برنامه قرار نگرفته‌اند. حساب‌ها با کمک Android Keystore رمزگذاری و در فضای خصوصی برنامه ذخیره می‌شوند. فقط از سروری استفاده کنید که به آن اعتماد دارید. در حالت Live متن پنل بعد از مکث به سرور حساب فعال می‌رود. این حالت در شروع خاموش است. در حالت گفتار اندروید، پردازش صدا به سرویس تشخیص گفتار سیستم واگذار می‌شود. استفاده از سرویس خارجی ممکن است هزینه داشته باشد.

## Build and test

Floris Personal is an independent Android keyboard based on FlorisBoard. The personal build uses the **debug** variant, application ID `dev.patrickgold.florisboard.personal`, version code 117. The downloadable APK is debug-signed. A local build signed with a different certificate cannot update it in place. Uninstalling clears saved profiles.

Install Git, JDK 17, Android SDK platform 36, Build Tools 35.0.0, NDK 29.0.14206865, CMake 4.1.2, Ninja and Rust via rustup with Cargo on PATH. Set `ANDROID_HOME` to your SDK. Gradle and the native build download dependencies on first use.

~~~sh
git clone https://github.com/eb30u/Floris-Personal.git
cd Floris-Personal
./gradlew :app:assembleDebug
~~~

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On Windows run these commands from the repository root.

~~~powershell
.\Build-Personal.cmd
.\scripts\test-personal.ps1
.\Test-FlorisBoard.cmd update
~~~

The build script copies the APK to the repository root. The test script checks request formats, Persian responses, key rotation and HTTP failures with mock connections and dummy keys. The optional emulator launcher requires an Android virtual device named `FlorisTest` and port 5580. It installs the APK and selects the keyboard on that emulator. Live provider responses require your own credentials and were not verified for this release.

## Source and history

- [Speech and translation code](app/src/main/kotlin/dev/patrickgold/florisboard/) includes profile storage, request handling and the inline editor.
- [Keyboard toolbar](app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/) and [Cloud themes](app/src/main/assets/ime/theme/org.florisboard.themes/stylesheets/) implement the UI.
- [Development history](history/README.md) includes the first STT prototype, its patch and original Windows scripts.
- [Upstream README](README.upstream.md) and [Apache 2.0 license](LICENSE). Original copyrights and additional asset notices remain with their respective authors. This repository publishes its own builds independently of the FlorisBoard team.
