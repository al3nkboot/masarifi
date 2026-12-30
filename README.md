<div dir="rtl" align="center">

<img src="docs/images/icon.png" width="112" alt="أيقونة مصاريفي">

# مصاريفي · Masarifi

**تطبيق لإدارة مصاريفك: إدخال يدوي، ميزانيات، تحليل، فواتير ونسخ احتياطي، وبياناتك تظل في تلفونك. ومع البنوك العُمانية تتسجّل مصاريفك بروحها من رسائل البنك.**

[![أحدث إصدار](https://img.shields.io/github/v/release/al3nkboot/masarifi?label=%D8%A7%D9%84%D8%A5%D8%B5%D8%AF%D8%A7%D8%B1&color=F25C54)](https://github.com/al3nkboot/masarifi/releases)
[![Downloads](https://img.shields.io/github/downloads/al3nkboot/masarifi/total?label=downloads&color=blue)](https://github.com/al3nkboot/masarifi/releases)
[![نسخة تجريبية](https://img.shields.io/github/v/release/al3nkboot/masarifi?include_prereleases&label=beta&color=4A90E2)](https://github.com/al3nkboot/masarifi/releases)
[![CI](https://img.shields.io/github/actions/workflow/status/al3nkboot/masarifi/pr.yml?label=CI)](https://github.com/al3nkboot/masarifi/actions/workflows/pr.yml)
![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DBE7A)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#)
[![PayPal Support](https://img.shields.io/badge/PayPal-Midroid5G-00457C?logo=paypal&logoColor=white)](https://paypal.me/Midroid5G)
[![X @midroid5G](https://img.shields.io/badge/X-%40midroid5G-000000?logo=x&logoColor=white)](https://x.com/midroid5G)

### [⬇️ تحميل التطبيق (APK)](https://github.com/al3nkboot/masarifi/releases)

الإصدار الحالي **3.4.0** — بنسختين للتحميل المباشر ونسخة مهيأة للمتجر:

| | النسخة الكاملة `Masarifi.apk` | بدون الرسائل `Masarifi-nosms.apk` |
|---|---|---|
| قراءة رسائل البنك وتسجيل المصاريف تلقائياً | ✅ | ❌ (إدخال يدوي) |
| صلاحية الرسائل SMS | تطلبها | لا تطلبها أبداً |
| باقي المزايا (الفواتير، الضمانات، النسخ الاحتياطي…) | ✅ | ✅ |

**Two editions / نسختان:** *Full* reads bank SMS to log expenses automatically; *No-SMS* has no SMS permission at all (manual entry). Both share the same package and data, so installing one replaces the other and keeps your data. / النسختان بنفس الحزمة والبيانات: تثبيت واحدة يستبدل الأخرى وتبقى بياناتك.

<img src="docs/images/v300/01_home_ar_gold.png" width="24%" alt="الرئيسية"> <img src="docs/images/v300/02_more_ar_gold.png" width="24%" alt="المزيد"> <img src="docs/images/v300/03_subscriptions_ar_gold.png" width="24%" alt="الاشتراكات">
<img src="docs/images/v300/04_trips_ar_gold.png" width="19%" alt="ميزانيات السفر"> <img src="docs/images/v300/05_installments_ar_gold.png" width="19%" alt="الأقساط"> <img src="docs/images/v300/06_jamaiya_ar_gold.png" width="19%" alt="الجمعية"> <img src="docs/images/v300/07_card_cycles_ar_gold.png" width="19%" alt="دورة البطاقة">

### الجديد في 3.4.0

<div dir="rtl">

- **تخصيص الأدوات:** أداة الصرف وأداة الفواتير على الشاشة الرئيسية صارتا قابلتين للتخصيص كل واحدة على حدة، بالفترة والحساب.
- **استيراد كشف الحساب:** استورد كشف حسابك البنكي من شاشة المزيد، مع معاينة قبل التأكيد وتخطي المكرر تلقائياً.
- **تجميد الاشتراك:** جمّد أي اشتراك متكرر مؤقتاً دون حذفه، واستأنفه من نفس التاريخ متى شئت.
- **تاريخ بدء الاستيراد:** اختر تاريخ بدء اختياري لفحص رسائل البنك، والافتراضي يبقى آخر تسعين يوماً.
- **بياناتك:** عملياتك وحساباتك تبقى كما هي، والنسخة الاحتياطية القديمة تُستعاد كما هي.

</div>

**What's new:** per-widget customization for the spending and bills widgets (period + account) · bank statement import with a preview before confirming and duplicate skipping · freeze a recurring subscription and resume it from the same date · an optional start date for bank-message import, defaulting to the last 90 days · your data and old backups stay intact.

### الجديد في 3.3.0

<div dir="rtl">

- **الوسوم:** وسوم على العمليات مع تصفية ومجاميع لكل وسم، وتدخل في النسخة الاحتياطية والمزامنة.
- **القوالب:** قوالب جاهزة للعمليات المتكررة من شاشة المزيد، محفوظة على الجهاز فقط.
- **حاسبة المبلغ:** حاسبة داخل شاشة إضافة العملية وتعديلها.
- **أداة الصرف:** أداة على الشاشة الرئيسية تعرض صرف الشهر واليوم.
- **التعديل الجماعي:** غيّر تصنيف عمليات محددة أو أضف لها وسماً دفعة واحدة.

</div>

**What's new:** tags with filtering and per-tag totals, in backup and sync · ready templates for repeated transactions, stored on this device only · an amount calculator in the add/edit screen · a spending home-screen widget · bulk edit for selected transactions.

### الجديد في 3.2.0

<div dir="rtl">

- **شريط تنقل عائم:** يختفي عند التمرير للأسفل ويعود عند الصعود، وزر الإضافة يتحرك معه.
- **بداية الشهر المالي:** حدّد يوم بداية شهرك من الإعدادات، فتُحسب الحركات والإحصائيات والميزانيات من ذلك اليوم.
- **نسخة المتجر:** نسخة مهيأة لمتجر التطبيقات بلا صلاحيات رسائل، ورابط سياسة الخصوصية ظاهر داخل التطبيق.
- **بياناتك:** لا تغيير في قاعدة البيانات، والنسخة الاحتياطية القديمة تُستعاد كما هي.

</div>

**What's new:** a floating bottom navigation bar that hides on scroll down and returns on scroll up · a financial-month start day (for example the 25th or 28th) applied to transactions, stats, budgets, budget alerts and the financial summary · a Google Play edition with no SMS permission, no external update check and no external payment link, plus an in-app privacy-policy link in every edition · no database change, old backups still restore.

### الجديد في 3.1.0

<div dir="rtl">

- **أسرع وأخف:** فتح أسرع وحجم أصغر وقوائم أسرع في الرسم.
- **أرتب:** بطاقة واحدة أعلى الشاشة الرئيسية وأقسام أوضح في شاشة المزيد.
- **بياناتك:** لا تغيير في قاعدة البيانات، والنسخة الاحتياطية القديمة تُستعاد كما هي.

</div>

**What's new:** faster startup, a smaller app and smoother lists · one summary card on Home and clearer sections in More · no database change, old backups still restore.

### الجديد في 3.0.0

<div dir="rtl">

- **تقدر تصرف اليوم:** حدّد يوم الراتب والمدخرات المخططة، ويظهر لك مبلغ آمن للصرف حتى يوم الراتب في الصفحة الرئيسية وسطر في ودجت الفواتير وإشعار اختياري مطفي افتراضياً.
- **قوائم التسوق:** أضف عناصر بسعر اختياري، وعلّم اللي شريته، ثم احفظ القائمة كاملة كمصروف واحد وتنفرغ، وتقدر ترجع تستخدمها.
- **إضافة سريعة:** جملة واحدة بالعربي أو الإنجليزي مع معاينة قبل الحفظ، وبلاط في الإعدادات السريعة.
- **اشتراكات:** اكتشاف تلقائي من المصروفات المتكررة، مع التكلفة السنوية وتنبيه عند ارتفاع السعر.
- **ميزانيات السفر:** ميزانية لكل رحلة، وربط مصاريفها بها، والمصروف مقابل المتبقي.
- **«الثيم الذهبي»:** ثيم اختياري جديد.
- **دورة كشف البطاقة:** يوم إغلاق الكشف ويوم الاستحقاق، مع مجموع الدورة والدفع القادم.
- **الأقساط:** المبلغ الكلي والقسط الشهري وعدد الأشهر، وتتابع المبلغ المتبقي، وتسجّل القسط كمصروف.
- **الجمعية:** المساهمة الشهرية وعدد الأعضاء ودور الاستلام، مع متابعة الأشهر المدفوعة وحالة الاستلام.
- **قراءة الإيصالات على الجهاز:** من صورة الإيصال عبر الكاميرا أو المعرض، وتملأ المبلغ والتاريخ واسم المتجر والملاحظة للمراجعة قبل الحفظ. تحتاج خدمات Google Play لتنزيل نموذج القراءة مرة واحدة عند أول استخدام، والصورة تُقرأ على جهازك ولا تُرسل لأي جهة.
- **أخف وأحدث:** تطبيق أصغر يدعم الأجهزة الحديثة ذات المعمارية ٦٤ بت فقط.
- **البيانات:** الجديد داخل النسخة الاحتياطية (وقوائم التسوق محلية فقط)، وبياناتك القديمة تبقى كما هي بعد التحديث.

</div>

**What's new:** a safe-to-spend amount until payday, shown on the home card, the bills widget and an optional pinned notification (off by default) · reusable local shopping lists with optional prices, check-off and one-expense save · one-sentence quick add in Arabic or English with preview, plus a Quick Settings tile · subscriptions inferred from recurring expenses with a yearly cost and a price-rise alert · trip budgets linked to their expenses, in the app currency · an optional «Gold theme» · card statement cycle with close and due days plus the cycle total and next payment · installments with the total, monthly payment and remaining amount, and a payment logged as an expense · جمعية circles with the monthly contribution, member count, payout turn, paid months and received status · on-device receipt OCR from a camera or gallery photo, filling the amount, date and merchant/note for review before saving (Google Play services fetch the recognition model once on first use; the photo is read on the device and never uploaded) · new data included in the JSON backup (shopping lists stay local) · a smaller app that supports modern 64-bit devices only · existing data is kept.

### الجديد في 3.0.0-beta3

<div dir="rtl">

- **دورة كشف البطاقة:** حدّد يوم إغلاق الكشف ويوم الاستحقاق، ويظهر لك مجموع الدورة والدفع القادم.
- **الأقساط:** المبلغ الكلي والقسط الشهري وعدد الأشهر، وتابع المبلغ المتبقي، وسجّل القسط كمصروف.
- **الجمعية:** المساهمة الشهرية وعدد الأعضاء ودور الاستلام، مع تتبع الأشهر المدفوعة وحالة الاستلام.
- **قراءة الإيصالات على الجهاز:** من صورة الإيصال (الكاميرا أو المعرض) عبر التعرف على النص على الجهاز، ويملأ المبلغ والتاريخ واسم المتجر/الملاحظة للمراجعة قبل الحفظ.
- **البيانات:** Room v15 إضافي (أيام البطاقة في الحسابات + installment_plans + jamaiya)، والجديد داخل النسخة الاحتياطية JSON، وبياناتك القديمة كلها كما هي.

</div>

**What's new:** card statement cycle with close and due days, cycle total and next payment · installments with the total, monthly payment, remaining months/amount, and a payment logged as an expense · جمعية circles with the monthly contribution, member count, payout turn, paid months and received status · on-device receipt OCR from a camera or gallery photo that fills the amount, date and merchant/note for review before saving · Room v15 is additive (card days on accounts plus installment_plans and jamaiya) and the new tables are included in JSON backup; existing data is kept.

### الجديد في 3.0.0-beta2

<div dir="rtl">

- **اشتراكات:** اكتشاف تلقائي من المصروفات المتكررة، مع التكلفة السنوية وتنبيه عند ارتفاع السعر.
- **ميزانيات السفر:** ميزانية للرحلة، وربط المصروفات بها، والمصروف مقابل المتبقي — بعملة التطبيق فقط.
- **«الثيم الذهبي»:** ثيم اختياري جديد مستوحى من مواقيتي.

</div>

**What's new:** subscriptions detected from recurring expenses with a yearly cost and a price-rise alert · travel budgets with a trip budget, linked expenses and spent-vs-remaining in the app currency · an optional «Gold theme» inspired by Mawaqiti.

### الجديد في 3.0.0-beta1

<div dir="rtl">

- **تقدر تصرف اليوم:** يوم الراتب، والمدخرات المخططة، وبطاقة في الصفحة الرئيسية، وسطر في ودجت الفواتير، وإشعار مثبّت اختياري مطفي افتراضياً.
- **قوائم التسوق:** عناصر بسعر اختياري، وتعليم العناصر، ثم حفظ القائمة كمصروف واحد وتفريغها.
- **إضافة سريعة:** جملة واحدة عربي/إنجليزي، مع معاينة ثم حفظ، وبلاط في الإعدادات السريعة.
- قوائم التسوق محلية فقط (ما تدخل النسخة الاحتياطية أو المزامنة)، وبياناتك القديمة كما هي (Room v13 إضافي).

</div>

**What's new:** a safe-to-spend daily amount from your payday day and planned savings, shown on the home card, the bills widget and an optional pinned notification (off by default) · local shopping lists with optional prices, check-off, one-expense save and clear · one-sentence quick add in Arabic or English with preview, plus a Quick Settings tile.

### الجديد في 2.9.0

<div dir="rtl">

- **قفل التطبيق:** رمز سري مع البصمة أو قفل الجوال، ينقفل عند فتح التطبيق أو بعد نص دقيقة في الخلفية، ومطفي إلا إذا شغلته.
- **صورة الفاتورة:** أرفق صورة من الكاميرا أو المعرض مع أي عملية، مع التكبير والحذف، وتدخل في النسخة الاحتياطية.
- **تقسيم المشتريات:** وزّع فاتورة واحدة على أكثر من فئة، ومجموع الأجزاء يساوي المبلغ الكلي.
- **توقع الرصيد:** بطاقة في تبويب الميزانية تبين رصيدك المتوقع آخر الشهر.

</div>

**What's new:** an optional app lock with PIN/biometric/device lock · receipt photos from camera or gallery (backed up) · split a purchase across categories · an end-of-month projected balance card.

### الجديد في 2.8.0

<div dir="rtl">

- الميزانية: مؤشر يوضح كم باقي لك تصرف هالشهر، مع مجموع الميزانيات والمصروف والأيام المتبقية، وشريط لكل فئة فيه علامة «اليوم» لوتيرة الصرف، والمبلغ الزائد بالأحمر.
- قائمة العمليات: الجزء العلوي ينطوي عند التمرير لتحت ويبقى شريط رفيع للشهر والتبويبات، ويرجع يطلع عند التمرير لفوق.

</div>

**What's new:** a budget gauge for remaining-to-spend this month, with total budget, total spent, days left, and a per-category bar with a Today pace marker (over-limit in red) · the Transactions header collapses on scroll-down to a slim month+tabs bar and expands again on scroll-up.

### الجديد في 2.7.0

<div dir="rtl">

- أهداف الادخار: هدف بمبلغ وموعد، ونسبة تقدم، وكم تحتاج تدخر كل شهر، وأقرب هدف في الصفحة الرئيسية.
- الديون وتقسيم المصاريف: اللي أقرضته واللي عليك، وتسديد جزئي أو كامل، وتقسيم فاتورة مشتركة على أصحابك.
- صافي الثروة: حسابات للاستثمارات وللقروض والائتمان، والقروض تنخصم من مجموعك.
- تقارير أسرع: هذا الأسبوع وهذا الشهر وآخر ثلاثة أشهر وهذه السنة، مع أكثر المتاجر صرفاً ونسبة الادخار.
- فلاتر سريعة في قائمة العمليات، وزر لتكرار أي عملية سابقة.
- الأهداف والديون محفوظة في النسخة الاحتياطية اليومية وملفات التصدير، وتتزامن بين جهازيك.

</div>

**What's new:** savings goals with progress and a home card · debts/IOUs with partial settlement and bill splitting · net worth with Investment and Loan/credit account types · quick report periods (this week / this month / last 3 months / this year), top merchants and savings rate · quick type filters on the transaction list and a duplicate-transaction action · goals, contributions, debts and settlements are included in JSON/CSV export-import, the daily Drive backup and two-device sync (2.6.x backups still restore).

### الجديد في 2.6.3 / What's new
- ترحيل الرصيد (اختياري، متوقف افتراضياً): المتبقي أو العجز من الشهر السابق يظهر في تبويب المعاملات دون إنشاء عملية — Optional balance carry-over (off by default) shows last month's signed remainder on the Transactions tab; it is not stored as a transaction and is left out of Stats
- حذف حساب دون حذف معاملاته: نقلها إلى حساب آخر، أو إلى سلة قابلة للاستعادة، والحذف النهائي يحتاج تأكيداً ثانياً — Delete an account without wiping its transactions (move them, or soft-delete to a restorable bin; wiping needs a second confirm)
- دمج حسابين مع الإبقاء على الرصيد الافتتاحي للحساب الهدف — Merge accounts, keeping the target's opening balance
- وضع تعديل للحسابات مع سحب للترتيب، وإخفاء حساب، وتفاصيل الحساب مع رصيد جارٍ — Accounts edit mode with drag-to-reorder, hide account, and a running balance on the account detail

- صفحة «الفئات» بأسلوب Money Manager: زر حذف أحمر، الإيموجي والاسم مع عدد الفئات الفرعية وأسمائها، قلم للتعديل، ومقبض ≡ للسحب وتغيير الترتيب — Money Manager-style categories: red delete, emoji + name + subcategory count, pencil, drag handle to reorder
- الضغط على فئة يعرض فئاتها الفرعية مع «إضافة فئة فرعية»، ويمكن ترتيبها بالسحب أيضاً — Tap a category to open its subcategories (add / edit / delete / drag)
- حذف فئة فرعية ينقل معاملاتها إلى الفئة الرئيسية بدلاً من تركها بلا فئة — Deleting a subcategory keeps its transactions on the parent
- إصلاح لمرة واحدة: المعاملات المستوردة من Money Manager قبل 2.6.1 تُنقل إلى فئتها الفرعية عند تطابق مؤكد، مع إمكانية التراجع — One-time, undoable repair moves pre-2.6.1 Money Manager imports onto their subcategory when the match is unambiguous; re-importing the same file fixes the rest exactly

<img src="docs/images/v262/01_customize_ar_dark.png" width="24%" alt="الفئات"> <img src="docs/images/v262/02_expanded_ar_dark.png" width="24%" alt="الفئات الفرعية"> <img src="docs/images/v262/02_expanded_ar_light.png" width="24%" alt="الفئات الفرعية - فاتح">

### الجديد في 2.6.1 / What's new
- فئات Money Manager الفرعية تُستورد كفئات فرعية حقيقية، ونقل الإيموجي من بداية الاسم — Money Manager subcategories imported as real subcategories; leading emoji moved out of names

### الجديد في 2.6.0 / What's new
- عملات كل دول الجامعة العربية + قائمة عملة قابلة للتمرير — Currencies for all Arab League countries; scrollable currency list
- التحقق من التحديثات وصفحة التطبيق في «المزيد» عبر GitHub Releases — Check for updates + app page link in More (GitHub Releases)
- صلاحية الإنترنت فقط لهذا التحقق اليدوي — `INTERNET` only for that manual check

### الجديد في 2.5.0 / What's new
- الضمانات للأجهزة المنزلية والإلكترونيات مع حساب تاريخ الانتهاء وحالة (ساري / ينتهي قريباً / منتهي) — Warranties for appliances & electronics with expiry status
- صور الفاتورة من الكاميرا أو المعرض، مع عرض مكبّر — Invoice photos from camera or gallery, zoomable viewer
- تنبيه قبل انتهاء الضمان بـ 30 و 7 أيام — Reminders 30 and 7 days before expiry
- النسخ الاحتياطي يشمل الضمانات وصورها — Backup includes warranties and their photos
- زر الإضافة في تبويب «يومي» صار في المنتصف حتى لا يغطي المبالغ — Centred Add button on the Daily tab

### 2.4.0

<img src="docs/images/v240/01_home_tab1_ar_dark.png" width="19%" alt="الرئيسية"> <img src="docs/images/v240/01_home_tab1_ar_light.png" width="19%" alt="الرئيسية (فاتح)"> <img src="docs/images/v240/06_bills_midscroll_ar_dark.png" width="19%" alt="الفواتير"> <img src="docs/images/v240/07_more_ar_dark.png" width="19%" alt="المزيد"> <img src="docs/images/v240/09_categories_ar_light.png" width="19%" alt="الفئات">

<sub>الرئيسية (داكن/فاتح) · الفواتير · المزيد · الفئات. كل البيانات في الصور وهمية.</sub>

### الجديد في 2.4.0 / What's new
- تصميم Material 3 أنظف بنظام tokens موحّد للخطوط والمسافات والأشكال — Cleaner Material 3 with design tokens
- خط IBM Plex Sans Arabic (رخصة OFL) بأرقام جدولية — IBM Plex Sans Arabic (OFL), tabular figures
- 5 تبويبات ثابتة بأسماء قصيرة: يومي · تقويم · شهري · إجمالي · ملاحظات — Fixed 5 tabs with short labels
- زر «تم الدفع» انتقل تحت عنوان الفاتورة — Bill "Paid" button moved under the title
- أيقونات فئات ذكية حسب الاسم — Keyword-based category icons
- زر FAB ينكمش عند التمرير — Collapsing FAB

[English](#english)

</div>

<div dir="rtl">

## المزايا

تطبيق أندرويد لإدارة المصاريف على طريقة Money Manager، بثيم داكن وواجهة عربية (والإنجليزية متوفرة). تسجّل عملياتك يدويًا أو تلقائيًا من رسائل البنك. عملة واحدة للتطبيق تختارها من الإعدادات: الريال العُماني (الافتراضي)، الدرهم الإماراتي، الريال السعودي، الدينار الكويتي، الدينار البحريني، الريال القطري، الدولار، اليورو، أو الروبية الهندية. لا يدعم حاليًا عدة عملات في نفس الوقت.

### 📩 تسجيل تلقائي من رسائل البنك (البنوك العُمانية حاليًا)
- يقرأ رسائل SMS من البنوك العُمانية فقط حاليًا ويحوّلها إلى عمليات، مع قواعد قابلة للتعديل.
- يربط كل بطاقة بحسابها (البنك + آخر 4 أرقام).
- يدمج الرسالتين المكررتين لنفس العملية، ويسجّل التحويل بين حساباتك عملية تحويل واحدة، والسحب من الصراف تحويلًا إلى النقد.
- أداة «إصلاح العمليات التلقائية» لمراجعة العمليات القديمة وتصحيحها مع إمكانية التراجع.

### 📊 الميزانية والتحليل
- ميزانية شهرية وميزانية لكل فئة، مع تنبيهات عند 80% و100%.
- إحصائيات ورسوم بيانية وملخص مالي ونصائح حول إنفاقك، وتنبيه عند ارتفاع مفاجئ في المصروف.

### 🧹 بيانات مرتبة
- كشف التكرار بين ما تسجّله يدويًا وما يصل من رسائل البنك، مع شاشة لمراجعة المكررات المحتملة.
- تحديد عدة عمليات وحذفها مرة وحدة، مع زر «تراجع».
- عمليات متكررة (راتب، اشتراكات…).
- استيراد بياناتك من تطبيق Money Manager ‏(xlsx/CSV).

### ☁️ نسخ احتياطي ومزامنة عبر Google Drive
- نسخ احتياطي يومي تلقائي إلى مجلد تختاره في Drive، ويحتفظ بآخر 10 نسخ.
- مزامنة جهازين عن طريق ملف واحد مشترك في Drive.

### 🎯 الأهداف والديون وصافي الثروة
- أهداف ادخار بنسبة تقدم وموعد، وأقرب هدف يظهر في الرئيسية.
- سجل للديون: اللي لك واللي عليك، مع التسديد وتقسيم المصاريف المشتركة.
- صافي الثروة: الأصول ناقص القروض والبطاقات المدينة.

### 🧾 الفواتير (تجريبي في 2.1)
- فواتير متكررة (شهرية، سنوية، أو كل عدة أشهر) مع تذكير قبل موعدها.
- زر «تم الدفع» يسجّل المصروف مباشرة، ويعرض دمجه مع رسالة البنك إن وُجدت.
- تقويم للفواتير وسجل للدفعات، وودجت على الشاشة الرئيسية.

## البنوك المدعومة

| البنك | الحالة |
|---|---|
| بنك مسقط (وميثاق) | قواعد مخصصة: مشتريات البطاقة، التحويل عبر الجوال، الخصم والإيداع |
| ثواني – بطاقة موجب | قواعد مخصصة: مشتريات البطاقة |
| بنك ظفار (وميسرة) | قواعد مخصصة للرسائل العربية: الخصم والإيداع |
| البنك الوطني العماني، صحار الدولي، بنك عمان العربي، HSBC عُمان، البنك الأهلي، بنك نزوى، العز الإسلامي | يتعرّف على المرسل ويطبّق القواعد العامة. لم تُختبر على رسائل حقيقية بعد |

التسجيل التلقائي يدعم حاليًا البنوك العُمانية فقط. بنكك من دولة ثانية، أو مو في القائمة، أو رسائله ما تنقرأ صح؟ شوف قسم [ساهم](#ساهم). باقي مزايا التطبيق تشتغل بدون رسائل البنك.

## الخصوصية

- **لا يوجد خادم ولا إعلانات ولا تتبّع.** صلاحية الإنترنت تُستخدم فقط لما تطلب «التحقق من التحديثات» (استعلام GitHub العام).
- بياناتك محفوظة في تلفونك فقط. النسخ الاحتياطي والمزامنة يكتبان ملفًا في **حسابك أنت** على Google Drive عن طريق منتقي الملفات في النظام، بدون تسجيل دخول داخل التطبيق.
- الصلاحيات المطلوبة: قراءة واستقبال الرسائل (للتسجيل التلقائي)، والإشعارات (للتنبيهات والتذكيرات).
- أرقام البطاقات التي تربطها في الإعدادات تُحفظ على الجهاز فقط.
- التفاصيل: [سياسة الخصوصية](docs/privacy-policy.md).

## التثبيت

1. **التحميل المباشر لآخر نسخة كاملة:** [اضغط هنا](https://github.com/al3nkboot/masarifi/releases/latest/download/Masarifi.apk)
2. **من تطبيق Downloader:** اكتب الرمز **9584465**
3. إذا تبي النسخة بدون الرسائل، أو ملف بإصدار معيّن، روح [صفحة الإصدارات](https://github.com/al3nkboot/masarifi/releases). المتطلب: أندرويد ٨ أو أحدث.
4. افتح الملف واسمح بـ«تثبيت التطبيقات من مصادر غير معروفة» للمتصفح أو مدير الملفات.
5. **تحذير بلاي بروتكت:** لأن التطبيق يطلب صلاحية الرسائل وما نُشر في المتجر، قد يظهر تحذير أو يُحظر التثبيت. اضغط «مزيد من التفاصيل» ثم «التثبيت على أي حال». قد تختلف الأسماء حسب الجهاز.
6. افتح التطبيق واسمح بصلاحية الرسائل والإشعارات. إذا رفض أندرويد منح صلاحية الرسائل («إعداد محظور»): الإعدادات ← التطبيقات ← مصاريفي ← ⋮ ← «السماح بالإعدادات المحظورة»، ثم فعّلها.
7. من الإعدادات اربط بطاقاتك بحساباتك، ويمكنك استيراد الرسائل القديمة.

## ساهم

أكبر مساعدة: **عيّنات من رسائل بنكك** حتى نضيف بنوك أكثر، من عُمان أو من أي دولة ثانية. افتح [Issue جديد](https://github.com/al3nkboot/masarifi/issues/new?template=bank-sms.md) والصق نص الرسالة كما هو، بعد **إخفاء** رقم البطاقة والحساب والرصيد والأسماء (مثلًا `XXXX1234` ← `XXXX0000`).

البلاغات والاقتراحات مرحّب فيها كذلك.

### إضافة بنك (للمطوّرين)

كل البنوك في جدول واحد: `banks` في [`DefaultSmsConfig.kt`](app/src/main/java/com/midroid/masarifi/sms/DefaultSmsConfig.kt). إضافة بنك = إضافة عنصر `BankProfile` واحد بدون كود جديد:
- `senderIds` و`bodyNames`: اسم المرسل والكلمات التي تعرّف البنك في نص الرسالة.
./gradlew assembleFullDebug assembleNosmsDebug   # app/build/outputs/apk/{full,nosms}/debug/
- `debitKeywords` و`creditKeywords` (اختياري): كلمات خصم/إيداع إضافية خاصة بالبنك.

اكتب القواعد من رسالة حقيقية مُخفاة فقط (من [قالب عيّنة رسالة بنك](.github/ISSUE_TEMPLATE/bank-sms.md))، وأضف لها اختبارًا في `BankTableTest.kt`.

## البناء من المصدر

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # الاختبارات، ومنها اختبارات لقطات الشاشة (Robolectric)
```
يتطلب Android SDK و JDK 17. التفاصيل التقنية بالإنجليزية في [`docs/README.en.md`](docs/README.en.md).

## 💙 دعم استمرارية تطوير التطبيق

إذا أعجبك التطبيق واستفدت منه، يمكنك دعم المطور **`@midroid5G`** للمساهمة في استمرار تطوير التطبيق وتحديثه مجانًا وبدون إعلانات:

- **PayPal:** [**paypal.me/Midroid5G**](https://paypal.me/Midroid5G) (`@Midroid5G`)
- **حساب X (تويتر):** [**@midroid5G**](https://x.com/midroid5G)

## الحقوق

من تطوير [@midroid5G](https://x.com/midroid5G). مبني بـ Kotlin و Jetpack Compose و Material 3 و Room و WorkManager.

© جميع الحقوق محفوظة. المشروع بدون رخصة مفتوحة حاليًا.

</div>

---

## English

**Masarifi** is an Android expense tracker in the style of Money Manager, with a dark theme. Arabic is the default language and English is available. Add transactions manually, or have them logged automatically from bank SMS. The app uses one currency, chosen in Settings: OMR (default), AED, SAR, KWD, BHD, QAR, USD, EUR or INR. Multiple currencies at once are not supported.

**Automatic SMS logging currently supports Omani banks only:** dedicated rules for Bank Muscat, Bank Dhofar and Thawani/Mojab card; other Omani banks use generic rules that haven't been tested on real messages yet. Every other feature works without bank SMS.

- Budgets with 80%/100% alerts, charts, a financial summary and spending tips.
- Duplicate detection between manual entries and SMS, multi-select delete with undo, recurring transactions, and import from Money Manager.
- Automatic daily backup to your own Google Drive (keeps the last 10 copies), plus two-device sync through one shared Drive file.
- **2.1 beta:** recurring bills with reminders, a "Paid" button that records the expense, a bills calendar and a home-screen widget.
- **Privacy:** there's no server and no ads. `INTERNET` is used only for the optional manual update check against GitHub. Your data stays on your phone and in your own Drive. See the [privacy policy](docs/privacy-policy.md).

### Install

1. **Direct download (latest full edition):** [Masarifi.apk](https://github.com/al3nkboot/masarifi/releases/latest/download/Masarifi.apk)
2. **Downloader app** (Android TV / head units): enter code **9584465**
3. Both editions, including the No-SMS build, are on [Releases](https://github.com/al3nkboot/masarifi/releases) (Android 8.0+). Play Protect may warn you because the app reads SMS. Tap *More details → Install anyway*.
If your bank (from any country) isn't supported, [open an issue](https://github.com/al3nkboot/masarifi/issues/new?template=bank-sms.md) with a **masked** sample SMS.
To add a bank in code: add one `BankProfile` entry (sender IDs, `SmsRule` regexes using `{AMT}` `{CUR}` `{MERCHANT}` `{CARD}` `{DATE}`, optional debit/credit keywords) to `banks` in [`DefaultSmsConfig.kt`](app/src/main/java/com/midroid/masarifi/sms/DefaultSmsConfig.kt), based only on a real masked sample ([template](.github/ISSUE_TEMPLATE/bank-sms.md)), plus a test in `BankTableTest.kt`.
- **Support development:** [**PayPal (@Midroid5G)**](https://paypal.me/Midroid5G) · [**@midroid5G on X**](https://x.com/midroid5G)

Technical docs: [docs/README.en.md](docs/README.en.md). © All rights reserved. No open-source license has been granted.

<div dir="rtl">

## المساهمة والمجتمع

البلاغات والاقتراحات مرحب بها في [قضايا المستودع](https://github.com/al3nkboot/masarifi/issues)، وانظر [دليل المساهمة](CONTRIBUTING.md) و[مدونة السلوك](CODE_OF_CONDUCT.md).

</div>

## Contributing & community

Bug reports and suggestions are welcome in the [issue tracker](https://github.com/al3nkboot/masarifi/issues); see [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
