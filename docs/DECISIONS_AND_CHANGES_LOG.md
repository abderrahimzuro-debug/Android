# سجل القرارات والتغيرات — مشروع Ilham

> هذا الملف هو **المرجع الوحيد المؤرشف** لكل قرار وتغيير في المشروع، ليبقى الجميع (المستخدم، المستشار، المبرمج) على نفس المهمة دون انحراف أو فقدان معلومات.
> آخر تحديث: 2026-12-27 — الفرع: `arena/96c1abad-android` (فرع الإدارة) / فرع التطوير: `arena/36bb73f5-android` عند `fb8a472`

## قواعد التوثيق الملزمة للطرفين (من 2026-12-27)

بطلب صريح من المستخدم بعد ملاحظة انحراف وتسرب معلومات:

1. **كل قرار أو تغيير يُدوَّن في هذا السجل في يومه** (جهة الإدارة هنا، وجهة المبرمج في `docs/PROGRAMMER_LOG.md` على فرعه).
2. **ممنوع التغيير الصامت وممنوع تبديل المهمة**: من يعمل على مهمة يبقى عليها؛ أي انحراف ضروري أو معلومة ناقصة يُكتب في اللوق أولاً ويُنتظر رد المستخدم/المستشار قبل التنفيذ.
3. **رسائل commit واضحة** مع رقم المهمة، وكل إغلاق مهمة يُسجَّل فيه: الـcommits، روابط Runs، حجم APK، وما خُتِبر وما لم يُختبر.
4. **أي رابط أو مصدر جديد** يدخل السجل (وقسم مصادر البيانات) مع ترخيصه قبل استخدامه — لا روابط عابرة في الدردشة فقط.
5. تحديث `DEVELOPMENT_STATUS.md` عند إغلاق كل مرحلة.

---

## 1) قرارات تأسيسية (بداية المشروع)

- التطبيق: **Ilham** — مواقيت صلاة، قبلة، قرآن قراءة، حديث، أذكار صباح/مساء، إعدادات. حزمة `dz.oran.ilham`.
- التقنية: Kotlin + Jetpack Compose Material 3 (اختيار المستخدم).
- **المكدس مجمّد لا يتغير**: Gradle 8.9، AGP 8.7.3، Kotlin/Compose 2.0.21، BOM 2024.12.01، Java 17، compile/targetSdk 35. أُضيف لاحقاً minSdk 29 (TASK 2) فصار الحد الأدنى Android 10.
- التكيف إجباري: `dp/sp` فقط؛ Compact ‏<600dp بشريط سفلي، Medium ‏600–839dp بـNavigation Rail، Expanded ‏≥840dp بـRail وعمودين؛ بلا قص/تداخل عند 320dp أو خط نظام 130%.
- البحث محلي مُجزأ: بداية من `assets/search/home_index_ar.json`، قرآن بنص الآيات وتطبيع عربي، حديث بالعنوان والمتن والمرجع والدرجة. الميكروفون اختياري، والبحث الكتابي يعمل دائماً.
- **سقف APK ‏250MB. لا صوت تلاوة داخل الـAPK إطلاقاً**؛ الصوت لاحقاً فقط بتنزيل صريح كامل من المستخدم والتحقق قبل التشغيل.
- بيئة البناء: لا JDK/SDK في بيئة المستشار، وحاسوب المستخدم الشخصي (Pentium P6200/4GB) غير مناسب → **GitHub Actions هو مسار البناء الوحيد المعتمد**.
- تنزيل البيانات يتم عبر codeload/GitHub API لأن `raw.githubusercontent.com` لا يصل منه. تنزيل أرتيفاكتات Actions من بيئة المستشار أعطى EOF مرتين → التحقق يتم عبر GitHub API والـannotations لا بالتنزيل.

## 2) البيانات والمصادر والتراخيص (محمية كما بُنيت)

المصدر المرجعي الكامل: `DATA_SOURCES.md` في جذر المستودع (موجود على الفرعين).

| البيانات | المصدر | العدد | ملاحظة ترخيص |
|---|---|---|---|
| قرآن حفص (hafs-smart) | thetruetruth/quran-data-kfgqpc | 6236 | لا ملف رخصة في المصدر |
| قرآن ورش | المصدر نفسه | 6214 | 4 سجلات خاصة (انظر أدناه) |
| بخاري + مسلم | CheeseWithSauce/HadithsJSONFormat | 7277 + 7459 (+فهرس 154) | MIT |
| أذكار صباح/مساء ar/en | Seen-Arabic/Morning-And-Evening-Adhkar-DB | 34×2 | MIT |
| خطوط Amiri Regular+Bold | Youssif-Salama/amiri-font | — | OFL-1.1 |
| أذان العفاسي mp3 | abodehq/Athan-MP3 | 1,930,973 بايت | **بلا رخصة معلنة — تحذير قبل النشر التجاري** |
| حساب الصلاة | batoulapps/adhan-kotlin 0.0.7 | — | MIT |

- حجم الأصول الكلي ≈29MB؛ كل JSON سليم بلا BOM.
- **سجلات ورش الأربع الخاصة** (ids: 536، 2434، 2824، 2830): `page` نصي وانعكاس أسطر. القرار الموثق: **لا تُعدَّل في الملف إطلاقاً؛ تُعالج في الكود**.
- صفر تغيير في `assets/` مقابل المرجع `0b64d47` هو شرط دائم في بوابة القبول.
- **صوت التلاوة: لا مصدر mp3 معتمد حتى الآن.** القرار الأصلي: يُضاف في المرحلة 2 بتنزيل صريح كامل والتحقق قبل التشغيل، بعد اعتماد مصدر موثق برابطه وترخيصه. (محاولة مصدر سابق بلا ملفات صوت فعلية رُفضت.)

## 3) سجل المهام المنفذة

### TASK 0 — الهيكل الأولي ✅ مقبولة
- هيكل مصغر و`MainActivity` يعرض `Ilham`؛ بناء Actions ناجح (Run ‏51956329054)، APK ‏31,268,596 بايت.
- خطأ موثق وقع هنا: ثُبّتت المهمة أولاً على فرع خاطئ ثم أُلغي ذلك كلياً؛ الصيغة الصحيحة والمثبتة: فرع التطوير `arena/36bb73f5-android` منشعباً من `c45aebc` (الذي دخلته TASK 0 عبر PR #3 إلى `main`).

### TASK 1 — ميزات المرحلة 1 ✅ منفذة (بناءً)
- عند `53a6644`: 40 ملفاً مقابل `c45aebc`، صفر تغيير أصول، Run ‏51975203579 ناجح، APK ‏35,690,124.
- **رُفضت تشغيلياً**: `minSdk=30` أقصى Android 10، والانهيار عند الإقلاع (أدناه) لم يُكتشف لأن اختبارات الوحدة صفر ملفات.

### TASK 2 — دعم Android 10 ✅ منفذة (كوداً وبناءً)
- عند `caf75cb`: ملفان فقط مقابل TASK 1 (`minSdk 30→29` + بديل موقع ما قبل API 30)، Run ‏52021572016 ناجح، APK ‏35,706,616.
- **رُفضت كقبول نهائي**: أبلغ المستخدم عن «Ilham keeps stopping» على TECNO KD7 (Android 10)، وتأكد الانهيار نفسه على Android 13 و17 بلقطتي Appetize (Pixel 11 Pro XL / Android 17: شاشة بيضاء ثم حوار الإيقاف).

### تحقيق انهيار الإقلاع (بين TASK 2 و3)
- دُقّق مسار الإقلاع كاملاً ملفاً ملفاً: الخطوط وحساب الصلاة والجدولة والبحث وبيانات البداية (13 عنصراً مطابقاً لنموذج `HomeItem`) كلها محمية/سليمة؛ سلامة ثنائيات الخطوط والصوت تحققت من magic bytes.
- فرضيات سقطت بالدليل: غياب Hijrah API (موجود منذ API 26)، نقص إذن خدمة أمامية (الإذنان موجودان)، مشكلة HiOS فقط (تكرر على كل النسخ)، فساد ملفات.
- **الانحراف الموثق**: كُتبت أولاً مسودة إصلاح مركزة على تغليف تنسيق الهجري وحده — استُبدلت بعد ظهور دليل Android 13/17 لأنها كانت ستعالج اشتباهاً واحداً غير مثبت وتترك أي سبب آخر قائماً. الدرس المسجل: لا إصلاح لسبب غير مثبت بسلسلة أدلة.

### TASK 3 — الهجري الجدولي + تحصين الإقلاع ✅
- `6fcc6b4`: تحصين مسارات الإقلاع (مُلتقط انهيار debug فقط في `MainActivity` لا يخفي الانهيار بل يسجل `last-crash.txt`، تغليفات في Fonts/Location/Settings/HomeViewModel).
- `b75b115`: استبدال `HijrahChronology` نهائياً من الشاشة الرئيسية بحساب جدولي نقي `TabularIslamicCalendar` (دورة 30 سنة/10631 يوماً، سنوات كبيسة {2,5,7,10,13,16,18,21,24,26,29}) + فحوص مرجعية `tools/TabularCalendarChecks.kt` تعمل في CI.
- تحقق المستشار المستقل: إعادة تنفيذ الخوارزمية في Python — التواريخ المرجعية الأربعة صحيحة، واستمرارية 400 سنة بصفر أخطاء. صفر أي استخدام Hijrah في الكود.
- `83d1431` / `5d29417` / `ece8ecc`: إعداد محاكي Android 17 في Actions وإظهار أدلة الانهيار (العمل على البنية التحتية للفحص).

### السبب الجذري الثاني — ثبت من logcat المحاكي عند `ece8ecc`
- من `last-crash.txt` (Run ‏52030385711، فحص الإقلاع فاشل): ‏`IllegalStateException: No ActivityResultRegistryOwner was provided via LocalActivityResultRegistryOwner` عند `Components.kt:73` (`SearchField` ←‏ `rememberLauncherForActivityResult`) من `HomeScreen.kt:123`. التثبيت `Success` والإطلاق `Status: ok` ثم انهيار فوري عند أول تركيب لحقل البحث — على كل النسخ والأجهزة. الخلل نفسه في `SettingsScreen.kt:49,52`.
- هذا هو على الأرجح سبب «الشاشة البيضاء ثم keeps stopping» الأصلي على Android 10/13/17 معاً.

### TASK 4 — توفير ActivityResultRegistryOwner ✅
- `fb8a472`: سطر واحد في `MainActivity` — ‏`LocalActivityResultRegistryOwner provides this` في جذر `CompositionLocalProvider` (ملف واحد، ‎+7/−1). فخ موثق: لا يصح تحويل `LocalContext` لأن التطبيق يستبدله بـ`createConfigurationContext`.
- **قبول مثبت**: Build ‏52032264737 ناجح (`app-debug.apk` بأرتيفاكت 18,219,348 بايت مضغوطاً) + Verify ‏52032264725 ناجح (خطوة «Install APK and verify the home screen»: تثبيت، فتح، علامتا الرئيسية ظاهرتان، حيّ 10 ثوانٍ بعدها، صفر crash) — على نفس الـSHA، وبفحص لم يُضعف (diff الـtools والـworkflow فارغ).
- ملاحظة شفافة: وظيفة اختبار هاتف TECNO الحقيقي في CI تُتخطى لعدم وجود runner ذاتي؛ التأكيد الفيزيائي على الجهاز ما زال **بنداً مفتوحاً** عند المستخدم (أُرسل له الرابط بالبريد بتاريخ 2026-12-27، message-id ‏`1a2b4f5d1b97fe37`).

## 4) التصميم — مؤجل بقرار صريح

- الواجهة الحالية بسيطة وظيفية بـMaterial 3؛ هذا مقصود في مرحلة التطوير التي نحن فيها، وليس إلغاءً لهدف «تصميم عالمي مثل التطبيقات الرائدة» الذي ذكره المستخدم في بداية المحادثة — بل هو **مرحلة لاحقة مجدولة** بعد إغلاق المرحلة 1.
- الشعار: محاولات توليد صور لم تُقبل ولم يُدمج أي شيء في المشروع؛ سُلّم برومبت نصي (أدناه) كمرجع لمرحلة الهوية. لا توجد أيقونة تطبيق مدمجة حتى الآن.

### ملحق: برومبت الشعار المسلّم (verbatim)

```text
Design a single premium Android app icon logo for "Ilham", a modern Islamic app for prayer times, Qibla direction, Qur'an reading, authentic Hadith, and morning/evening adhkar. Futuristic 2027 minimalist style, flat vector with very subtle premium depth.

The hero mark is one large, correctly shaped geometric Arabic letter "هـ" (isolated ha), clearly readable at a glance, built from clean Kufi-inspired block forms with generous negative space. Integrate the app's ideas subtly inside and around the letter: the lower curves form the pages of an open book, a small golden sunrise arc rises from the center representing the five daily prayers and morning/evening adhkar, and one minimal directional tick suggests the Qibla compass. Add a very simplified eight-point Islamic geometry echo without ornament clutter.

Deep emerald green rounded-square app-icon background (#0B3D2E), warm gold gradient mark (#C9A227 to #E8C766), with a touch of warm ivory highlight (#F7F3EA). Centered composition inside the Android adaptive-icon safe zone, generous padding, high contrast, crisp edges, instantly recognizable from 16px to large sizes.

Show only one finished icon, front view, no presentation board and no phone mockup. No readable words, names, numbers, or Latin letters; the only letterform is the stylized Arabic "هـ". Avoid mosque/dome/minaret clichés, crescent-moon clichés, people, prayer beads, Qur'anic calligraphy phrases, photorealism, clutter, blur, and distorted Arabic letterforms.
```

Negative Prompt:

```text
no text, no English letters, no numerals, no watermark, no multiple logos, no logo variations, no presentation sheet, no phone mockup, no mosque silhouette, no dome, no minaret, no crescent, no people praying, no prayer beads, no calligraphy verse, no photorealism, no 3D render, no clutter, no blur, no distorted Arabic letter
```

## 5) المرحلة 2 — المتفق عليه من البداية (لم تبدأ إلا بـTASK 5)

بالترتيب المخطط في `DEVELOPMENT_STATUS.md`: (1) التلاوة الصوتية بالتنزيل الصريح الكامل مع التحقق قبل التشغيل — **بعد اعتماد مصدر موثق لم يُختر بعد**؛ (2) وضع صفحات المصحف (Page Mode) + التحفيظ؛ (3) الأدعية والرؤى الشرعية؛ (4) منطق التحديات وبوت التحدي (المواصفات والقواعد جاهزة: `docs/CHALLENGE_BOT_SPEC.md` و`assets/challenges/rules_ar.json` — 22 قاعدة).

## 6) بنود مفتوحة معلنة (لا تُنسى)

1. تأكيد المستخدم الفعلي على TECNO KD7 لنتيجة `fb8a472` (أو تقرير `last-crash.txt` إن حدث شيء).
2. اعتماد مصدر صوت تلاوة موثق (رابط + ترخيص + طريقة تحقق) قبل أي كود صوت.
3. رخصة/استبدال صوت الأذان قبل النشر التجاري.
4. اختبارات وحدة حقيقية في مصدر التطبيق (حالياً صفر ملفات؛ نعتمد على فحص المحاكي الآلي).
5. مرحلة الهوية البصرية والأيقونة المدمجة في المشروع.
6. توقيع Release وصفحة المتجر عند النشر.

## 7) تصحيح موثق — 2026-12-27: لغة رسائل التكليف للمبرمج

- **القرار الأصلي (منذ TASK 1): رسائل التكليف الموجهة للمبرمج تُكتب باللغة الإنجليزية**، وهكذا كُتبت تكليفات TASK 1 وTASK 2 وTASK 3 وTASK 4.
- **المخالفة**: المسودة الأولى لرسالة بدء المرحلة الثانية (TASK 5) كُتبت بالعربية في 2026-12-27، ناقضةً هذا القرار. نبّه المستخدم إلى ذلك وعدّه بداية نسيان للقرارات.
- **التصحيح المنفذ في اليوم نفسه**: أُعيدت كتابة `docs/PROGRAMMER_TASK_05_PHASE2_KICKOFF.md` كاملة بالإنجليزية (نسخة محفوظة في GitHub على هذا الفرع، وتجاوزت المسودة العربية)، مع بقاء كل المحتوى والروابط والقيود كما هي.
- **قاعدة ملزمة مضافة لقواعد التوثيق في القسم التمهيدي**: تُكتب كل رسائل المبرمج بالإنجليزية؛ وتُكتب مخاطبة المستخدم ووثائق الإدارة بالعربية. أي مخالفة تُدوَّن هنا مع تصحيحها في يومها.
