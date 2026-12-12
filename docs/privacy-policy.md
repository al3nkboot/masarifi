# سياسة الخصوصية — مصاريفي

**آخر تحديث:** 12 ديسمبر 2026 · **التطبيق:** `com.midroid.masarifi` · **الإصدار:** 3.2.0

## باختصار
- كل بياناتك (المعاملات، الحسابات، الفئات، الميزانيات، الفواتير، الإعدادات) **محفوظة على جهازك فقط**.
- **ما عندنا أي خادم، ولا إعلانات ولا تتبّع.** صلاحية الإنترنت (`INTERNET`) تُستخدم فقط لما تضغط «التحقق من التحديثات» لاستعلام واجهة GitHub العامة عن آخر إصدار — ما تُرسل أي بيانات شخصية. فتح صفحة التطبيق أو PayPal أو X يتم عبر متصفح النظام.
- **لا إعلانات، لا أدوات تحليل، لا متتبّعات**، ولا حسابات تسجيل دخول.
- النسخ الاحتياطي التلقائي لنظام أندرويد (Google Cloud / adb) و«النقل من جهاز لجهاز» **معطّلان** لهذا التطبيق، فبياناتك ما تنرفع للسحابة إلا عبر النسخ الاحتياطي اللي تختاره أنت داخل التطبيق.

## نسخة متجر التطبيقات
- نسخة المتجر لا تطلب صلاحية قراءة الرسائل ولا استقبالها، ولا فيها تحقق خارجي من التحديثات ولا رابط دفع خارجي. الإدخال فيها يدوي، وبقية المزايا والبيانات نفسها.
- اختيار بداية الشهر المالي إعداد محلي يدخل في النسخة الاحتياطية والمزامنة اللي تختارها أنت فقط.

## الرسائل النصية (SMS)
- يقرأ التطبيق رسائل البنوك **على الجهاز فقط** لتسجيل المعاملات تلقائيًا: عند وصول رسالة جديدة، وعند فحص صندوق الوارد (آخر 90 يومًا) إذا طلبت ذلك.
- الرسالة تُحلَّل محليًا، ويُحفظ منها فقط ما يلزم للمعاملة (المبلغ، التاريخ، التاجر، آخر 4 أرقام من البطاقة، اسم المرسل) مع بصمة (hash) لمنع التكرار. **نص الرسالة الكامل لا يُحفظ** ولا يُرسل لأي جهة.
- رسائل رموز التحقق (OTP) تُتجاهل.

## البيانات اللي يتعامل معها التطبيق
| البيانات | وين تنحفظ | هل تطلع من جهازك؟ |
|---|---|---|
| المعاملات والحسابات والفئات والميزانيات والفواتير والإعدادات | قاعدة بيانات داخل التطبيق على جهازك | لا، إلا إذا عملت نسخة احتياطية أو مزامنة أو تصدير بنفسك |
| أرقام البطاقات (آخر 4 أرقام) اللي تربطها في الإعدادات | على جهازك | ضمن النسخة الاحتياطية/المزامنة فقط إذا فعّلتها |

## النسخ الاحتياطي والمزامنة والتصدير
- النسخ الاحتياطي (يدوي، أو تلقائي في مجلد تختاره) وملف المزامنة بين الأجهزة يُكتبان **فقط في الملف أو المجلد اللي تختاره أنت** عبر منتقي الملفات في أندرويد (مثلًا Google Drive أو ذاكرة الجهاز). التطبيق ما يسجّل دخول لأي حساب؛ النظام هو اللي يتعامل مع Google Drive. إذا اخترت خدمة سحابية، تنطبق عليها سياسة تلك الخدمة.
- ملفات النسخ الاحتياطي والمزامنة وتصدير CSV **غير مشفّرة**؛ احفظها في مكان آمن.
- مشاركة التقارير (PDF وغيرها) تتم فقط لما تضغط مشاركة وتختار التطبيق المستلم.
- استيراد ملفات Money Manager يتم محليًا من ملف تختاره.

## الأذونات
- **قراءة واستقبال الرسائل** (READ_SMS، RECEIVE_SMS): للتسجيل التلقائي من رسائل البنك.
- **الإشعارات** (POST_NOTIFICATIONS): للتنبيهات وتذكيرات الفواتير.
- **الإنترنت** (`INTERNET`): للتحقق اليدوي من التحديثات عبر GitHub Releases API عند طلبك، ولتنزيل نموذج قراءة الإيصالات عبر خدمات Google Play مرة واحدة عند أول استخدام.
- **قراءة الإيصالات:** الصورة تختارها أنت من الكاميرا أو المعرض، وتُقرأ **على جهازك فقط** ولا تُرسل لأي خادم ولا تُرفع لأي جهة. نموذج القراءة نفسه يُنزّله تطبيق خدمات Google Play على جهازك من مرة واحدة؛ إن لم تكن خدمات Google Play متاحة على جهازك تظهر لك رسالة توضّح ذلك وتبقى بقية التطبيق تعمل.
- أذونات تضيفها مكتبة WorkManager لتشغيل المهام الخلفية (النسخ التلقائي، المزامنة، الفحص اليومي): WAKE_LOCK، ACCESS_NETWORK_STATE، RECEIVE_BOOT_COMPLETED، FOREGROUND_SERVICE.
- ما نطلب الوصول لجهات الاتصال أو الموقع. صورة الإيصال تختارها أنت بنفسك من منتقي صور النظام أو الكاميرا.

## حذف البيانات
احذف البيانات من التطبيق، أو امسح بيانات التطبيق، أو ألغِ تثبيته — وبتنحذف كل البيانات من جهازك. ملفات النسخ الاحتياطي والمزامنة والتصدير اللي حفظتها في مكان آخر (مثل Google Drive) تحذفها بنفسك.

## الأطفال
التطبيق أداة مالية عامة وغير موجّه للأطفال، وما يجمع بيانات من أي أحد.

## التغييرات والتواصل
بننشر أي تحديث لهذه السياسة في نفس الصفحة مع تاريخ التحديث.
للتواصل: [GitHub Issues](https://github.com/al3nkboot/masarifi/issues) · [hazard7791@gmail.com](mailto:hazard7791@gmail.com)

---

# Privacy Policy — Masarifi («مصاريفي»)

**Last updated:** 12 December 2026 · **App:** `com.midroid.masarifi` · **Version:** 3.2.0

## Summary
- All your data (transactions, accounts, categories, budgets, bills, settings) is **stored only on your device**.
- **We have no server, ads, or trackers.** The Internet permission (`INTERNET`) is used only when you tap «Check for updates» to query the public GitHub Releases API — no personal data is sent. Opening the app page, PayPal, or X uses the system browser.
- **No ads, no analytics, no trackers**, and no sign-in accounts.
- Android's system backup (Google cloud / adb) and device-to-device transfer are **disabled** for this app, so your data only reaches the cloud through a backup you set up yourself in the app.

## Google Play edition
- The Play edition requests no SMS read or receive permission, and contains no external update check and no external payment link. Entry there is manual; the other features and data are the same.
- The financial-month start day is a local setting that only travels inside a backup or sync file you choose yourself.

## SMS
- The app reads bank SMS **on the device only** to record transactions automatically: when a new SMS arrives, and when you ask it to scan the inbox (last 90 days).
- Messages are parsed locally; only what the transaction needs is kept (amount, date, merchant, card last 4 digits, sender name) plus a hash to avoid duplicates. **The full message text is not stored** and is never sent anywhere.
- One-time password (OTP) messages are ignored.

## Data the app handles
| Data | Where it is stored | Does it leave your device? |
|---|---|---|
| Transactions, accounts, categories, budgets, bills, settings | App database on your device | No — only if you back up, sync or export yourself |
| Card numbers (last 4 digits) you link in settings | On your device | Only inside your backup/sync file, if you enable it |

## Backup, sync and export
- Backups (manual, or automatic into a folder you pick) and the multi-device sync file are written **only to the file or folder you choose** with Android's file picker (e.g. Google Drive or device storage). The app never signs in to any account; Android handles Google Drive. If you choose a cloud service, that service's policy applies.
- Backup, sync and CSV export files are **not encrypted**; keep them somewhere safe.
- Reports (PDF etc.) are shared only when you tap share and pick the receiving app.
- Money Manager imports are processed locally from a file you pick.

## Permissions
- **Read and receive SMS** (READ_SMS, RECEIVE_SMS): automatic recording from bank SMS.
- **Notifications** (POST_NOTIFICATIONS): alerts and bill reminders.
- **Internet** (`INTERNET`): for the manual «Check for updates» call to the public GitHub Releases API when you ask for it (not in the Play edition), and so Google Play services can fetch the receipt-OCR model once on first use.
- **Receipt OCR:** you pick the photo yourself from the camera or gallery; it is read **only on your device** and never uploaded. The recognition model itself is downloaded once by Google Play services; without Play services the app explains that and the rest keeps working.
- Permissions added by the WorkManager library for background jobs (auto backup, sync, daily check): WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE.
- No access to contacts, location, or photos.

## Deleting data
Delete data in the app, clear the app's data, or uninstall it — all data is removed from your device. Backup, sync and export files you saved elsewhere (e.g. Google Drive) must be deleted by you.

## Children
The app is a general finance utility, not directed at children, and collects no data from anyone.

## Changes and contact
Updates to this policy will be posted on this page with a new date.
Contact: [GitHub Issues](https://github.com/al3nkboot/masarifi/issues) · [hazard7791@gmail.com](mailto:hazard7791@gmail.com)
