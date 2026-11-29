# YAWMI — METALLIC GOLD DESIGN
## Stage 2B: Reusable Metallic Components — Step 1: Read-Only Preflight & Component Inventory

**التاريخ:** 2026-11-28 (Local 04:26 -08:00)  
**الوضع:** فحص معماري وتحضير فقط (Read-Only Preflight — لم يُعدَّل أو يُنشأ أي ملف برمجي أو اختباري أو إعدادي).  
**المرحلة السابقة المعتمدة:** Stage 2A (`YAWMI_Metallic_Gold_Stage2A_Report.md`).

---

## 0. نتائج فحص بيئة التنفيذ (Preflight Checks)

1. **فحص عمليات Gradle / الاختبارات النشطة (`ps -ef`):**
   - لا توجد أي عملية اختبار أو بناء Gradle قيد التنفيذ.
   - يوجد فقط `GradleDaemon` خامل (`PID 5328` يعمل منذ `11:57`). لم يتم إيقاف أي عملية.
2. **فحص مخرجات Stage 2A:**
   - `app/src/main/java/com/example/ui/theme/Color.kt`: يحتوي على الثوابت الذهبية المعتمدة (`GOLD_BASE = 0xFFD4AF37`, `GOLD_BRIGHT = 0xFFFFD700`, `GOLD_DEEP = 0xFFAA771C`, `GOLD_CHAMPAGNE = 0xFFF7E7A1`, `GOLD_ANTIQUE = 0xFF8C6420`, `GOLD_INK = 0xFF111111`, `LIGHT_GOLD_TEXT = 0xFF87601E`) وثوابت الوضعين الداكن والفاتح، مع الحفاظ على جميع المعرّفات الـ28 القديمة.
   - `app/src/main/java/com/example/ui/theme/MetallicGold.kt`: يحتوي على `YawmiMetallicPalette` و`YawmiDarkMetallicPalette` و`YawmiLightMetallicPalette` و`LocalYawmiMetallicPalette` ونقاط التوقف (`YawmiMetallicFoilStops`, `YawmiDarkRimStops`, `YawmiLightRimStops`, `YawmiDarkSheenStops`, `YawmiLightSheenStops`) ودوال التدرج الاتجاهية المتوافقة مع RTL/LTR (`foilBrush`, `horizontalFoilBrush`, `rimBrush`, `sheenBrush`, `rememberMetallic*Brush()`).
   - `app/src/main/java/com/example/ui/theme/Theme.kt`: يوفّر `YawmiDarkColorScheme` و`YawmiLightColorScheme` و`LocalYawmiSemanticColors` و`LocalYawmiMetallicPalette` داخل `YawmiTheme`.
3. **الاستخدامات الحالية لـ `YawmiMetallicPalette` ودوال التدرجات المعدنية:**
   - تقتصر حالياً على التعريف والتزويد داخل `MetallicGold.kt` و`Theme.kt` والتحقق الاختباري داخل `MetallicGoldThemeContrastTest.kt`.
   - لا توجد أي شاشة أو مكوّن واجهة يستخدم `LocalYawmiMetallicPalette` أو `rememberMetallic*Brush()` حتى الآن.
4. **التحقق من عدم بدء Stage 2C أو 2D أو 2E:**
   - لا يوجد مجلد `ui/components/` بعد، ولم يُمس أي ملف من الشاشات (`TodayScreen`, `TasksScreen`, `CalendarScreen`, `TaskDetailScreen`, `StatsSettingsScreen`, `HabitsGoalsScreen`, `YawmiShell`, `TaskEditorSheet`).

---

## 1. الملفات والمكونات المشتركة التي تم اكتشافها

### أ. المكونات المشتركة الموجودة حالياً
1. **`app/src/main/java/com/example/feature/tasks/components/TaskListItemCard.kt`**
   - `TaskListItemCard` + `MetadataBadge` (مستخدمة في `TasksScreen` و`CalendarScreen`).
   - تعتمد على `Card` بحدود `semantic.borderSubtle` (أو `semantic.overdue`) وأيقونات حالة وتأجيل وتعديل وحذف وشارات تصنيف/تاريخ/وقت/أولوية.
2. **`app/src/main/java/com/example/feature/tasks/components/CategoryManagerSheet.kt`**
   - `CategoryManagerSheet` (مستخدمة من `TodayScreen` و`TasksScreen`).
   - تتضمن حقول الإدخال، صف عينات الألوان الدائرية، أزرار `Button` / `OutlinedButton` / `TextButton`، وقائمة بطاقات التصنيفات.
3. **`app/src/main/java/com/example/feature/tasks/components/CategoryPalette.kt`**
   - `CategoryTokens` (`COLOR_TOKENS = ["amber", "emerald", "sand", "coral", "slate"]`, `ICON_TOKENS`)، وتُستخدم عبر `CategoryManagerSheet` و`TaskListItemCard` و`TasksScreen` و`TodayScreen` و`TaskEditorSheet` و`TaskDetailScreen`.
4. **`app/src/main/java/com/example/feature/common/FoundationDestinationPlaceholder.kt`**
   - بطاقة عرض موحدة للوجهات قيد التأسيس (`HabitsGoalsScreen`).
5. **`app/src/main/java/com/example/presentation/navigation/YawmiShell.kt`**
   - هيكل التنقل التكيّفي (`NavigationBar` للهواتف و`NavigationRail` للشاشات العريضة >= `600.dp`).
6. **مكونات التحرير والتفاصيل المشتركة:**
   - `TaskEditorSheet.kt`, `TaskEditorScheduleSection.kt`, `TaskEditorExtrasSections.kt`, `YawmiTimePickerDialog.kt`, `TaskDetailRemindersCard.kt`, `TaskDetailRecurrenceCard.kt`.

### ب. أنماط واجهة متكررة محلياً داخل الشاشات (مُرشَّحة للتوحيد في Stage 2B دون تكرار)
1. **الأزرار الأساسية (`Button`):** مكررة في `CategoryManagerSheet` (سطر 187)، `TaskEditorSheet` (سطر 1220)، `TaskDetailScreen` (أسطر 231، 268، 686، 777)، `TaskDetailRemindersCard` (سطر 164)، `TaskDetailRecurrenceCard` (أسطر 129، 747)، `TasksScreen` (سطر 488)، `CalendarScreen` (أسطر 195، 943).
2. **الأزرار الثانوية (`OutlinedButton`):** مكررة في `CategoryManagerSheet` (سطر 176)، `TasksScreen` (سطر 535)، `TaskDetailScreen` (أسطر 440، 669، 707، 755)، `TaskDetailRemindersCard` (أسطر 265، 653، 765، 827)، `TaskDetailRecurrenceCard` (سطر 196).
3. **أزرار الإضافة العائمة (`FloatingActionButton`):** مكررة تماماً بـ 3 نسخ متطابقة في:
   - `TodayScreen.kt` (سطر 281، `fab_quick_add`)
   - `TasksScreen.kt` (سطر 641، `tasks_add_fab`)
   - `CalendarScreen.kt` (سطر 401، `calendar_add_fab`)
4. **البطاقات البارزة والعادية (`Card` + `BorderStroke`):** مكررة في `TodayScreen` (`DailyProgressCard`, `MetricChipCard`, `ImportantPrioritiesSectionCard`, `UpcomingScheduleSectionCard`)، `StatsSettingsScreen` (3 بطاقات)، `CalendarScreen` (`CalendarMonthGridCard`, `CalendarWeekStripCard`, `CalendarDayBannerCard`, `CalendarAgendaEmptyCard`)، `TasksScreen`، `TaskDetailScreen`، `TaskListItemCard`.
5. **مؤشر التقدم الحلقي (`Canvas` `drawArc`):** موجود في `TodayScreen.kt` (`DailyProgressCard`, أسطر 341–369) بلون مسطّح ثابت.
6. **رقائق التحديد والاختيار (`FilterChip`):** مكررة محلياً في `TasksScreen.kt` (`YawmiFilterChip` سطر 860 + `FilterChip` أسطر 396 و838) وفي `StatsSettingsScreen.kt` (`ThemeOptionChip` سطر 199)، إضافةً إلى `SegmentedButton` وخلايا التحديد في `CalendarScreen.kt` (سطر 770).

---

## 2. تشخيص وإصلاح تباين `CategoryManagerSheet` (المؤجَّل من Stage 2A)

- **الموضع الفعلي:** `app/src/main/java/com/example/feature/tasks/components/CategoryManagerSheet.kt` (السطر `162`)، حيث يُعرض رمز الاختيار `Icons.Outlined.Check` داخل دائرة العيّنة `.background(swatchColor)` باللون:
  `tint = MaterialTheme.colorScheme.onPrimary`
- **حسابات التباين الفعلية (WCAG 2.1) لعينات `CategoryTokens.COLOR_TOKENS` الخمس:**

| الرمز (Token) | الوضع الداكن (`swatchColor`) | `onPrimary (#111111)` | `White (#FFFFFF)` | الأفضل تبايناً | الوضع الفاتح (`swatchColor`) | `onPrimary (#FFFFFF)` | `GOLD_INK (#111111)` | الأفضل تبايناً |
|---|---|---|---|---|---|---|---|---|
| `amber` | `#D4AF37` | **8.98:1** | 2.10:1 | `#111111` | `#87601E` | **5.64:1** | 3.35:1 | `#FFFFFF` |
| `emerald` | `#4CAF7D` | **6.96:1** | 2.71:1 | `#111111` | `#2E7D52` | **5.03:1** | 3.75:1 | `#FFFFFF` |
| `sand` | `#D4B483` | **9.58:1** | 1.97:1 | `#111111` | `#7D6240` | **5.69:1** | 3.32:1 | `#FFFFFF` |
| `coral` | `#E5735C` | **6.24:1** | 3.03:1 | `#111111` | `#C44B37` | **4.76:1** | 3.96:1 | `#FFFFFF` |
| `slate` | `#BDBDBD` | **10.05:1** | 1.88:1 | `#111111` | `#635E56` | **6.43:1** | 2.94:1 | `#FFFFFF` |

- **سبب الخلل:**
  - `MaterialTheme.colorScheme.onPrimary` مقترن دلالياً بـ `primary` فقط، وليس بعينات التصنيفات المتعددة (`emerald`, `sand`, `coral`, `slate`).
  - نجاحه الحالي مع العينات الخمس ناتج عن مصادفة أن جميع ألوان الوضع الداكن فاتحة نسبياً وجميع ألوان الوضع الفاتح داكنة نسبياً؛ لكن أي عينة تصنيف فاتحة في الوضع الفاتح (مثلاً `#D4AF37` حيث الأبيض لا يعطي سوى `2.10:1`) أو داكنة في الوضع الداكن (حيث `#111111` على `#635E56` يعطي `2.94:1`) تكسر معيار WCAG AA (`< 4.5:1`) فوراً.
- **الإصلاح المقترح (دون تغيير ألوان التصنيفات أو سلوكها):**
  - إضافة دالة مساعدة نقية للتباين مثل `accessibleInkOn(background: Color, darkInk: Color = GOLD_INK, lightInk: Color = Color.White): Color` (تحسب نسبة التباين الحقيقية وفق معيار WCAG 2.1 لكل من `darkInk` و`lightInk` مقابل `background` وتختار الأعلى تبايناً).
  - استخدامها في `CategoryManagerSheet.kt:162`: `tint = accessibleInkOn(swatchColor)` (ويمكن أيضاً تغليفها عبر `CategoryTokens.resolveCheckmarkTint(swatchColor)` إذا لزم). بذلك تبقى ألوان التصنيفات وسلوك الاختيار والحفظ مطابقة تماماً للأصل مع ضمان تباين `>= 4.76:1` على كافة العينات الحالية والمستقبلية.

---

## 3. المكونات المقترح تطويرها والمكونات الجديدة المقترحة

### أ. المكونات القائمة المقترح تعديلها في Stage 2B
1. **`app/src/main/java/com/example/feature/tasks/components/CategoryManagerSheet.kt`**
   - إصلاح `tint` لأيقونة الاختيار (`Icons.Outlined.Check`) باستخدام `accessibleInkOn(swatchColor)` فقط، دون تغيير ألوان العينات أو منطق الإدارة.
2. **`app/src/main/java/com/example/ui/theme/MetallicGold.kt`** *(توسعة طفيفة فقط عند الحاجة)*
   - إضافة مساعدات التدرج البرونزي/الانعكاسي الإضافية إن لزم (مثل `pressedFoilStops`, `ringStops`, أو `accessibleInkOn` كأداة ألوان محايدة) مع الإبقاء على عدم وضع أي Composable شاشات داخل طبقة الـ theme نفسها.

### ب. المكونات الجديدة المشتركة المقترحة (تحت حزمة `app/src/main/java/com/example/ui/components/`)
جميعها اختيارية الاستهلاك ومستقلة عن منطق الأعمال، وتنفّذ المظهر المعدني المصقول عبر **تدرجات متعددة التوقف (`foilStops` / `rimStops` / `sheenStops`)، ولمعان علوي/جانبي متحكَّم به، وظلال انتقال برونزية داكنة (`GOLD_DEEP` / `GOLD_ANTIQUE`)، ودعم كامل للوضعين الداكن والفاتح وRTL/LTR وتباين WCAG AA**:

1. **`app/src/main/java/com/example/ui/components/YawmiMetallicModifiers.kt`**
   - `Modifier.metallicRimBorder(...)`: إطار معدني مصقول بعرض دقيق (`1.dp`–`1.5.dp`) باستخدام `rememberMetallicRimBrush()` مع `Shape` محدد، يصلح للحواف والحدود والبطاقات البارزة وحالات التحديد النشطة.
   - `Modifier.metallicSheenBackground(...)`: لمعة سطحية خفيفة (`sheenBrush`) فوق لون السطح الأساسي للبطاقات المميّزة فقط (دون تعميمها على كل العناصر).
   - `YawmiContrastUtils` / `accessibleInkOn(background: Color): Color`.
2. **`app/src/main/java/com/example/ui/components/YawmiMetallicButton.kt`**
   - **`YawmiMetallicButton`**: زر الإجراء الأساسي بطبقة رقائق ذهبية متعددة التوقف (`foilBrush` في الحالة المفعّلة، ومؤثّر برونزي أغمق عند الضغط أو سطح معطّل منخفض التباين البصري مع نص مقروء عند `enabled = false`)، حافة لمعان علوية دقيقة، نص/أيقونة بلون `inkOnFoil` (`#111111`) بتباين `>= 4.82:1` على كل توقفات التدرج، تموّج لمس (`ripple`)، وارتفاع لا يقل عن `48.dp`.
   - **`YawmiMetallicOutlinedButton`**: زر الإجراء الثانوي بحدود معدنية رفيعة (`rimBrush`) على خلفية سطح نظيفة مع دعم `minHeight = 48.dp` وRTL/LTR.
3. **`app/src/main/java/com/example/ui/components/YawmiMetallicFab.kt`**
   - **`YawmiMetallicFab`**: زر عائم موحّد (بديل النسخ الثلاث في `Today` و`Tasks` و`Calendar` عند مرحلة الدمج 2C+) بخلفية رقائق ذهبية اتجاهية، حافة لمعان داخلية دقيقة بسمك `1.dp`، ظل برونزي دافئ، وأيقونة بلون `inkOnFoil` (`#111111`).
4. **`app/src/main/java/com/example/ui/components/YawmiMetallicCard.kt`**
   - **`YawmiMetallicCard`** مع نمط `YawmiMetallicCardStyle` (`SUBTLE`, `ELEVATED_SHEEN`, `GOLD_ACCENTED`):
     - `SUBTLE`: بطاقة سطحية نظيفة بإطار خفيف غير متكلف (للبطاقات القياسية).
     - `ELEVATED_SHEEN`: بطاقة بارزة مع طبقة لمعان قطري مضبوطة الشفافية (`sheenBrush`) وإطار معدني (`rimBrush`) مخصّصة للبطاقات المحورية فقط (مثل بطاقة التقدم اليومي أو ملخصات معينة).
     - `GOLD_ACCENTED`: لحالات التحديد أو الإبراز المحدود مع دعم تمرير `borderBrush` أو `borderColor` مخصّص (مثل حالة `overdue`).
5. **`app/src/main/java/com/example/ui/components/YawmiMetallicProgress.kt`**
   - **`YawmiMetallicProgressRing`**: حلقة تقدم دائرية مرسومة بـ `Canvas` تستخدم تدرجاً معدنياً متعدد التوقفات على القوس النشط (`Brush.sweepGradient` مُعاير بزاوية البدء `-90°` مع معالجة نقطة الالتقاء/الانتقال البرونزي)، وحافة لمعان خفيفة، ومسار خلفي نظيف (`surfaceContainerHigh`)، ونص نسبة مركزي مقروء (`LIGHT_GOLD_TEXT` في الفاتح و`GOLD_BASE`/`GOLD_CHAMPAGNE` في الداكن).
6. **`app/src/main/java/com/example/ui/components/YawmiMetallicChip.kt`**
   - **`YawmiMetallicFilterChip`**: رقاقة تحديد موحّدة (بديل `YawmiFilterChip` و`ThemeOptionChip`) تستخدم حافة معدنية مضيئة خفيفة وخلفية `primaryContainer` عند التحديد مقابل إطار `borderSubtle` في الحالة العادية، مع حد أدنى للمس `48.dp` ودعم `leadingIcon`.

> **قاعدة الانتقائية البصرية:** لن يتم تطبيق التأثير المعدني الكامل (`foilBrush` أو `sheenBrush`) على كل العناصر؛ تظل البطاقات العادية وصفوف القوائم والحقول النصية بأسطح نظيفة واضحة، بينما يُخصَّص المعدن المصقول للأزرار الأساسية، الـ FAB، حلقة التقدم، البطاقات المحورية المحدودة، وحواف/رقائق التحديد النشطة.

---

## 4. خطة تنفيذ Stage 2B مقسمة إلى وحدات صغيرة

| الوحدة | النطاق والملفات | الهدف |
|---|---|---|
| **Unit 2B.1** | `ui/components/YawmiMetallicModifiers.kt` + تعديل `CategoryManagerSheet.kt:162` | إضافة مساعدات الحدود المعدنية (`metallicRimBorder`) واللمعان (`metallicSheenBackground`) وحساب التباين (`accessibleInkOn`) + إصلاح تباين علامة الاختيار في `CategoryManagerSheet`. |
| **Unit 2B.2** | `ui/components/YawmiMetallicButton.kt` + `ui/components/YawmiMetallicFab.kt` | بناء `YawmiMetallicButton`, `YawmiMetallicOutlinedButton`, `YawmiMetallicFab` بتدرجات ذهبية متعددة التوقف، حواف برونزية/لامعة، حالات التمكين والتعطيل، تموّج اللمس، و48dp minimum target. |
| **Unit 2B.3** | `ui/components/YawmiMetallicCard.kt` + `ui/components/YawmiMetallicChip.kt` | بناء البطاقات الانتقائية (`YawmiMetallicCard`) ورقائق الاختيار (`YawmiMetallicFilterChip`) لتهيئة التوحيد في Stage 2C/2D/2E بدون تكرار. |
| **Unit 2B.4** | `ui/components/YawmiMetallicProgress.kt` + بوابة التحقق والاختبارات النهائية لـ Stage 2B | بناء `YawmiMetallicProgressRing`، تشغيل اختبارات Stage 2B الجديدة + اختبارات الانحدار (باستثناء `Unit4BCalendarTest`) + `compileDebugKotlin` + `assembleDebug` + إصدار تقرير Stage 2B والتوقف قبل Stage 2C. |

*(ملاحظة: يمكن دمج تنفيذ Unit 2B.1 إلى 2B.4 في حزمة Stage 2B متسلسلة مع بوابة التحقق النهائية أو تنفيذها وحدةً بوحدة حسب موافقة المستخدم على الخطة).*

---

## 5. الاختبارات المطلوبة لكل وحدة

1. **Unit 2B.1 (`MetallicGoldModifiersAndContrastTest`):**
   - التحقق الرياضي (WCAG 2.1) من `accessibleInkOn(swatchColor)` على كافة قيم `CategoryTokens.COLOR_TOKENS` الخمس في الوضعين الداكن والفاتح، وعلى ألوان إضافية ساطعة/داكنة.
   - اختبار Compose/Robolectric على `CategoryManagerSheet` في الوضعين الداكن والفاتح (RTL وLTR) للتحقق من ظهور علامة الاختيار ووضوح تباين لون `Icon` الفعلي مع كل عينة لون.
2. **Unit 2B.2 (`MetallicButtonsAndFabTest`):**
   - اختبار `YawmiMetallicButton`, `YawmiMetallicOutlinedButton`, `YawmiMetallicFab` في الوضعين الداكن والفاتح: تنفيذ `onClick`, حالة `enabled = false` لا تستقبل النقر، الحد الأدنى للأبعاد التفاعلية `>= 48.dp`, انعكاس التدرج الاتجاهي بين `AppLanguage.ENGLISH` (LTR) و`AppLanguage.ARABIC` (RTL), وبقاء لون الحبر `GOLD_INK` في الحالة المفعلة.
3. **Unit 2B.3 (`MetallicCardAndChipTest`):**
   - اختبار `YawmiMetallicCard` بالأنماط الثلاثة (`SUBTLE`, `ELEVATED_SHEEN`, `GOLD_ACCENTED`) و`YawmiMetallicFilterChip` في حالتي التحديد وعدم التحديد في الوضعين الداكن والفاتح وRTL/LTR وقياس `48.dp` لرقاقة الاختيار.
4. **Unit 2B.4 (`MetallicProgressAndRegressionGate`):**
   - اختبار `YawmiMetallicProgressRing` لقيم `0f`, `0.5f`, `1f` والقيم خارج النطاق (`<0f`, `>1f`) والتأكد من عدم حدوث أخطاء رسم في `Canvas` وعرض النسبة النصية بدقة في Dark/Light وRTL/LTR.
   - تشغيل جميع الاختبارات الحالية (باستثناء `Unit4BCalendarTest`) + الاختبارات الجديدة + `compileDebugKotlin` + `assembleDebug`.

---

## 6. المخاطر والتبعيات

1. **توازن البريق في الوضع الفاتح (Light Mode Glare Risk):**
   - الخلفية الفاتحة `#F7F4EC`/`#FFFFFF` تجعل اللمعان الأبيض غير المرئي أو الذهب الباهت (`#F7E7A1`) منخفض التباين إذا استُخدم كلون نص أو حدود رئيسية. **المعالجة:** الاعتماد على `rimBrush` بحواف برونزية أعمق (`GOLD_ANTIQUE` / `GOLD_DEEP`) في الوضع الفاتح، واستخدام `LIGHT_GOLD_TEXT` (`#87601E`) لأي نصوص/نسب رقمية فوق الأسطح الفاتحة.
2. **حفاظ `testTag`s وعقد السلوك في Stage 2B وما بعدها:**
   - تعديل `CategoryManagerSheet.kt` يجب ألا يغيّر أي `testTag` (`category_color_*`, `category_save_btn`, إلخ) أو يغيّر ترتيب الحفظ/الأخطاء، كي تبقى اختبارات `Unit3B1EditorAndCategoryTest` و`Unit4A2DTimePickerAndEditorTest` ناجحة 100%.
3. **أداء إعادة التركيب والرسم (`Recomposition` / `Canvas`):**
   - يجب تجنّب إنشاء `Shader`/`Brush` جديد داخل `Canvas` في كل إطار؛ نُنشئ `Brush` عبر `remember` أو `drawWithCache` لضمان سلاسة التمرير في القوائم.
4. **مركزية الشاشات (Stage 2C/2D/2E Dependency):**
   - في Stage 2B نبني المكتبة المشتركة ونصلح `CategoryManagerSheet` فقط؛ استبدال `FloatingActionButton` و`Button` و`Card` داخل الشاشات (`TodayScreen`, `TasksScreen`, `CalendarScreen`, إلخ) مؤجل لـ Stage 2C+ حسب الخطة المعتمدة حتى لا يختلط نطاق المراحل.
5. **الاختبار المعروف بتوقفه (`Unit4BCalendarTest`):**
   - يجب استمرار استبعاد `Unit4BCalendarTest` عند تشغيل حزمة الانحدار المجمّعة لكي لا يتكرر تعليق عملية الاختبار.

---

## 7. الملفات التي ستظل محمية في Stage 2B

- **ملفات النواة والثيم غير المعدّلة:** `Color.kt`, `Theme.kt`, `Type.kt`, `Shapes.kt` *(مع الإبقاء على `MetallicGold.kt` دون أي مكوّنات شاشات، وإضافة مساعدات ألوان/تدرجات نقية فقط عند الضرورة القصوى)*.
- **جميع شاشات التطبيق وهيكله (مؤجلة لـ Stage 2C+):** `YawmiShell.kt`, `TodayScreen.kt`, `TasksScreen.kt`, `CalendarScreen.kt`, `TaskDetailScreen.kt`, `TaskDetailRemindersCard.kt`, `TaskDetailRecurrenceCard.kt`, `TaskEditorSheet.kt`, `TaskEditorScheduleSection.kt`, `TaskEditorExtrasSections.kt`, `YawmiTimePickerDialog.kt`, `StatsSettingsScreen.kt`, `HabitsGoalsScreen.kt`, `FoundationDestinationPlaceholder.kt`, `TaskListItemCard.kt`.
- **طبقة البيانات والمنطق والتذكيرات:** `YawmiDatabase.kt`, `app/schemas/com.example.data.local.db.YawmiDatabase/1.json`, جميع الـ DAOs وEntities وRepositories وUseCases وViewModels و`AppContainer` و`DataStoreAppAppearanceRepository` وملفات `reminder/`.
- **إعدادات المشروع والموارد:** `build.gradle.kts` (root & app), `settings.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`, `res/values/*.xml`, ملفات الخطوط والأيقونات، وجميع ملفات الاختبار السابقة (بما فيها `Unit4BCalendarTest.kt` و`MetallicGoldThemeContrastTest.kt`).

---

**نقطة توقف إلزامية:** تم حفظ تقرير الفحص في `YAWMI_Metallic_Gold_Stage2B_Preflight.md` دون إنشاء أو تعديل أي ملف برمجي أو اختباري، وبانتظار مراجعتك واعتمادك لخطة Stage 2B قبل البدء بالتنفيذ.
