# YAWMI — REAL METALLIC GOLD DESIGN
## Stage 2C.1 — TodayScreen Integration: Read-Only Architectural & Visual Preflight

**Date / Time:** 2026-11-28 (`20:21:30 UTC` / `12:21:30 -08:00`)  
**Mode:** Read-Only Architectural & Visual Preflight (zero code, test, resource, or Gradle files modified or created; no active processes stopped; no Stage 2C.1 implementation started).

---

## 1. حالة بيئة التنفيذ والعمليات النشطة

### A. فحص العمليات (`ps` & `manage_task`)
- **`manage_task(Action="list")`:** **`No background tasks are currently running.`**
- **`ps` (`gradle|java|kotlin|emulator|adb`):**
  - `PID 3923` (`PPID 1`, `Ssl`, `ELAPSED 14:58`): `GradleDaemon 9.3.1` (`-Xmx4g`, Daemon خامل بعد اكتمال Stage 2B).
  - لا توجد أي عمليات بناء Gradle CLI، ولا أي عمليات `Gradle Test Executor`، ولا أي عمليات محاكي نشطة.
  - لم تُوقَف أي عملية نشطة أثناء الفحص.

### B. حالة المشروع الحالية بعد Stage 2B
- **Stage 2B Final Report:** `YAWMI_Metallic_Gold_Stage2B_Final_Report.md` مكتمل.
- **Step 8 Regression (31 Suites, excluding `Unit4BCalendarTest`):** `197 / 197 PASSED`, `0 FAILED`, `0 ERRORS`, `0 SKIPPED`.
- **Step 9 Build (`:app:assembleDebug`):** `BUILD SUCCESSFUL`, حزمة `app/build/outputs/apk/debug/app-debug.apk` سليمة وموقّعة (`20,934,559` bytes).
- **سلامة الشاشات والملفات الأخرى:** لم يُجرَ أي تعديل على `TodayScreen.kt` أو `TodayViewModel.kt` أو `TasksScreen.kt` أو `CalendarScreen.kt` أو `TaskListItemCard.kt` أو `CategoryManagerSheet.kt` أو `YawmiShell.kt` بعد Stage 2B.

---

## 2. خريطة المكونات الحالية في `TodayScreen.kt`

يحتوي الملف `app/src/main/java/com/example/feature/dashboard/TodayScreen.kt` (`767` سطراً) على البنية التالية:

| العنصر / Composable | الأسطر | التنفيذ الحالي (M3 / Custom) | `testTag`s المحمية |
|---|---|---|---|
| **Root & Scroll Container** (`TodayScreen`) | `89–296` | `Box` + `LazyColumn(contentPadding = start/end 20.dp, top 16.dp, bottom 96.dp, spacedBy 16.dp)` + حوارات `TaskEditorSheet` و`CategoryManagerSheet` + `ObserveTodayTimeAndLifecycle` + `LaunchedEffect` لرسائل Snackbar. | `screen_today`, `today_scroll_list` |
| **Header Section** (`item "today_header"`) | `173–208` | `Surface(primaryContainer, shapes.small)` لشارة الوضع المحلي + `Spacer` + نصوص التاريخ والتحية والوصف الفرعي. | `today_live_badge`, `today_date_label`, `today_greeting_label` |
| **`DailyProgressCard`** | `210–215`, `298–372` | `Card(surface, BorderStroke(1.dp, borderSubtle), shapes.large)` يحتوي `Row(padding 20.dp)` على اليسار عمود العنوان والملخص، وعلى اليمين `Box(76.dp)` مع `Canvas` يرسم مساراً دائرياً `surfaceContainerHigh` وقوساً مسطحاً بلون `primary` + نص `"$percentInt%"` بخط `JetBrainsMonoFontFamily`. | `today_progress_card`, `today_progress_summary`, `today_progress_percent` |
| **`MetricChipCard` (x4)** (`item "today_metrics"`) | `217–255`, `374–411` | `Row(spacedBy 10.dp)` يضم 4 بطاقات `Card(surface, BorderStroke(1.dp, borderSubtle), shapes.medium)` بنسب متساوية (`weight(1f)`): Total, Completed (`semantic.success`), Remaining (`primary`), Overdue (`semantic.overdue`). | `today_metric_total`, `today_metric_total_value`, `today_metric_completed`, `today_metric_completed_value`, `today_metric_remaining`, `today_metric_remaining_value`, `today_metric_overdue`, `today_metric_overdue_value` |
| **`ImportantPrioritiesSectionCard`** | `257–266`, `414–466` | `Card(surface, BorderStroke(1.dp, borderSubtle), shapes.large)` + `SectionCardHeader` + حالة فراغ أو قائمة `TodayTaskRow` مفصولة بـ `HorizontalDivider(borderSubtle)`. | `today_priorities_card`, `today_priorities_view_all_btn`, `today_priorities_empty`, `today_priority_item_<id>`, `today_priority_complete_btn_<id>` |
| **`UpcomingScheduleSectionCard`** | `268–278`, `469–553` | `Card(surface, BorderStroke(1.dp, borderSubtle), shapes.large)` + `SectionCardHeader` + قائمة مهام مجدولة + قسم فرعي `today_unscheduled_section` للمهام غير المجدولة. | `today_upcoming_card`, `today_upcoming_view_all_btn`, `today_upcoming_empty`, `today_schedule_item_<id>`, `today_schedule_complete_btn_<id>`, `today_unscheduled_section`, `today_unscheduled_item_<id>`, `today_unscheduled_complete_btn_<id>` |
| **`SectionCardHeader`** | `556–589` | `Row` يحتوي أيقونة `primary` + عنوان القسم + `TextButton` ("عرض الكل" / "View all") بحجم لمس `minimumInteractiveComponentSize()`. | `viewAllTag` المُمرر (`today_priorities_view_all_btn`, `today_upcoming_view_all_btn`) |
| **`TodayTaskRow` & `TodayMiniBadge`** | `593–766` | صف تفاعلي داخل البطاقتين فيه `IconButton` للإكمال + العنوان + `FlowRow` من شارات عرض (`Surface` صغيرة بـ `shapes.small` وحشو `horizontal = 7.dp, vertical = 3.dp`) للحالة والتأخير والتاريخ والوقت والفئة. *(ملاحظة: شارات `TodayMiniBadge` للعرض فقط وليست تفاعلية).* | `rowTag`, `completeButtonTag` |
| **Quick Add FAB** | `281–294` | `FloatingActionButton(containerColor = primary, contentColor = onPrimary)` متموضع في `Alignment.BottomEnd` مع `padding(20.dp)` وأيقونة `Icons.Rounded.Add`. | `fab_quick_add` |

### الاعتماديات المباشرة لـ `TodayScreen.kt` (تبقى دون أي تعديل)
- `TodayViewModel.kt` (`TodayUiState`, `TodayUiEvent`, `toggleTaskCompletion`, أحداث دورة الحياة).
- `ObserveTodayTimeAndLifecycle` و`LocalClock` و`formatLocalizedHeader`.
- `TaskEditorSheet` و`CategoryManagerSheet` (`feature/tasks/components/`).
- `YawmiShell.kt` (`presentation/navigation/`).

---

## 3. المكونات المعدنية القابلة لإعادة الاستخدام (من Stage 2B)

تم التحقق من الواجهات الفعلية للمكونات المتاحة تحت `com.example.ui.components` و`com.example.ui.theme`:

1. **`YawmiMetallicCard` (`YawmiMetallicCardStyle`)** — `YawmiMetallicCard.kt`
   - `YawmiMetallicCardStyle.SUBTLE`: خلفية `surface` هادئة + إطار `1.dp` (`borderSubtle` أو `borderColorOverride`) + ظل `0.dp`.
   - `YawmiMetallicCardStyle.ELEVATED_SHEEN`: خلفية `surfaceContainer` (Dark) / `surface` (Light) + لمعة `metallicSheenBackground` اتجاهية غير متحركة + حدود `metallicRimBorder(1.dp)` + ظل `3.dp`/`2.dp`.
   - `YawmiMetallicCardStyle.GOLD_ACCENTED`: تدرج داكن/عاجي-شمبانيا متعدد التوقفات (`#332914..#1A150B` في Dark، `#FCF6E6..#F3E7C9` في Light) + انعكاس علوي + شطفة برونزية `GOLD_ANTIQUE` + إطار `1.5.dp` `rimBrush` + ظل `5.dp`/`4.dp` + `LocalContentColor = onPrimaryContainer`.
   - تدعم `shape`, `onClick`, `enabled`, `borderColorOverride`, `contentPadding`, `RTL/LTR`.

2. **`YawmiMetallicProgressRing`** — `YawmiMetallicProgress.kt`
   - المعاملات: `progress`, `modifier`, `size = 76.dp`, `strokeWidth = 8.dp`, `showPercentage = true`, `label = null`, `trackColor = Color.Unspecified`, `contentDescription = null`, `content: (@Composable () -> Unit)? = null`.
   - الرسم via `drawWithCache`: مسار هادئ + فاصل `borderSubtle` + قوس نشط من 5 توقفات معدنية (`GOLD_CHAMPAGNE -> GOLD_BRIGHT -> GOLD_BASE -> GOLD_DEEP -> GOLD_BASE`) + شطفة برونزية خلفية + انعكاس علوي + أمان كامل ضد `NaN`/`Infinity` + دلالات `ProgressBarRangeInfo(0f..1f)`.
   - تبدأ دائماً من `-90f` باتجاه عقارب الساعة، وتعكس اتجاه التدرج اللوني بين LTR وRTL، وتوفر منفذ `content` المركزي لتخصيص المحتوى عند الحاجة.

3. **`YawmiMetallicFab`** — `YawmiMetallicFab.kt`
   - المعاملات: `onClick`, `modifier`, `enabled = true`, `contentDescription = null`, `shape = FloatingActionButtonDefaults.shape`, `interactionSource`, `content`.
   - حجم أدنى `56.dp x 56.dp`، تدرج رقائق ذهبية 4 توقفات (`foilBrush`)، حالة ضغط مقلّصة الظل (`2.dp` بدل `6.dp`)، انعكاس علوي، شطفة `GOLD_ANTIQUE`، إطار `rimBrush` `1.25.dp`، وأيقونة `GOLD_INK` (`#111111`) بتباين عالٍ.

4. **`YawmiMetallicButton` و`YawmiMetallicOutlinedButton`** — `YawmiMetallicButton.kt`
   - لأزرار CTA الأساسية (`48.dp` ارتفاعاً أدنى) أو الأزرار الثانوية بإطار معدني.

5. **`YawmiMetallicFilterChip`** — `YawmiMetallicChip.kt`
   - لشرائح التحديد التفاعلية (`selected`, `onSelectedChange`, `Role.Checkbox`, حد أدنى `48.dp x 48.dp`).

6. **المعدّلات والتباين (`YawmiMetallicModifiers.kt` و`MetallicGold.kt`)**
   - `Modifier.metallicRimBorder(...)`, `Modifier.metallicSheenBackground(...)`, `accessibleInkOn(...)`, `LocalYawmiMetallicPalette`, `LocalYawmiSemanticColors`.

---

## 4. المسارات الدقيقة للملفات التي ستحتاج إلى تعديل لاحقاً

### ملفات الإنتاج المصرح بتعديلها في Stage 2C.1 (لاحقاً بعد الموافقة):
- `app/src/main/java/com/example/feature/dashboard/TodayScreen.kt` *(الملف الإنتاجي الوحيد المستهدف في Stage 2C.1)*.

### ملفات الاختبار المستهدفة في Stage 2C.1 (في وحدة 2C.1D):
- إنشاء ملف اختبار مخصص لدمج التصميم المعدني في شاشة اليوم (مقترح: `app/src/test/java/com/example/TodayScreenMetallicIntegrationTest.kt`).
- *ملاحظة هامة حول `Unit3B4TodayScreenTest.kt` و`Unit3B4TodayLifecycleAndTimeTest.kt`:* الأصل هو عدم تعديلها وإبقاء جميع اختبارات Stage 3/4 و`Phase1FoundationTest` تعمل كما هي 100%؛ وسيُتحقق في قسم المخاطر أدناه من كيفية الحفاظ على `today_progress_percent` دون كسرها.

### الملفات المحظور تعديلها تماماً:
- `TodayViewModel.kt`, جميع ملفات `domain/*`, `data/*`, `YawmiDatabase.kt`, `1.json`.
- `TaskListItemCard.kt`, `CategoryManagerSheet.kt`, `TaskEditorSheet.kt`.
- `TasksScreen.kt`, `CalendarScreen.kt`, `TaskDetailScreen` (أو شاشات المهام والتقويم وتفاصيل المهمة), `YawmiShell.kt`.
- ملفات Stage 2A / 2B (`Color.kt`, `MetallicGold.kt`, `Theme.kt`, `YawmiMetallic*.kt`), إلا إذا تطلّب عارض `YawmiMetallicProgressRing` تعديلاً مصرحاً به مستقبلاً (وهو ما نُجنّبه عبر منفذ `content`).

---

## 5. خريطة الدمج المقترحة لكل عنصر (توازن Real Metallic Gold)

| عنصر `TodayScreen` الحالي | المكون المقترح والنمط | مبررات التوازن البصري والوظيفي |
|---|---|---|
| **`DailyProgressCard`** (حاوية البطاقة) | `YawmiMetallicCard(style = YawmiMetallicCardStyle.GOLD_ACCENTED, shape = MaterialTheme.shapes.large)` | بطاقة البطل الوحيدة ذات التدرج المعدني الغامق/العاجي (`GOLD_ACCENTED`) مع إطار `1.5.dp` `rimBrush` وشطفة برونزية، فتجذب الانتباه إلى الإنجاز اليومي دون تحويل بقية الشاشة إلى ذهب مزدحم. |
| **حلقة التقدم داخل `DailyProgressCard`** | `YawmiMetallicProgressRing(progress = metrics.completionRatio, size = 76.dp, strokeWidth = 8.dp, ...)` | يستبدل `Canvas` اليدوي ذي اللون الواحد بحلقة الذهب المصقول متعددة التوقفات، مع الحفاظ على `76.dp` و`8.dp` وتمرير محتوى النسبة عبر `content` للحفاظ على `JetBrainsMonoFontFamily` و`today_progress_percent` (انظر قسم المخاطر). |
| **`MetricChipCard` (البطاقات الـ 4)** | `YawmiMetallicCard(style = YawmiMetallicCardStyle.SUBTLE, shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp))` | خلفية `surface` هادئة وإطار `borderSubtle` نظيف مع الحفاظ التام على ألوان الدلالة (`onSurface`, `success`, `primary`, `overdue`) وقياسات العرض المتساوية `weight(1f)`. |
| **`ImportantPrioritiesSectionCard`** | `YawmiMetallicCard(style = YawmiMetallicCardStyle.ELEVATED_SHEEN, shape = MaterialTheme.shapes.large)` | يعطي قسم الأولويات المهمة تمييزاً راقياً عبر لمعة `metallicSheenBackground` وإطار `1.dp` `metallicRimBorder` مع بقاء سطح القراءة (`surfaceContainer`/`surface`) هادئاً وعالي التباين لصفوف المهام. |
| **`UpcomingScheduleSectionCard`** | `YawmiMetallicCard(style = YawmiMetallicCardStyle.SUBTLE, shape = MaterialTheme.shapes.large)` | يحافظ على الهدوء البصري أسفل الشاشة لتجنب الإجهاد البصري وتفادي تكرار التوهج المعدني في كل البطاقات. *(كما يمكن استخدام `ELEVATED_SHEEN` لاحقاً عند الرغبة، لكن `SUBTLE` يحقق تدرجاً بصرياً أفضل: البطل `GOLD_ACCENTED` -> الأولويات `ELEVATED_SHEEN` -> القادم والمؤشرات `SUBTLE`).* |
| **زر Quick Add FAB** | `YawmiMetallicFab(onClick = { showEditor = true }, contentDescription = ..., modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("fab_quick_add"))` | رقائق ذهبية 4 توقفات + انعكاس علوي + شطفة برونزية + أيقونة `GOLD_INK` `#111111`، بنفس أبعاد `56.dp` وبنفس موضع `BottomEnd` في RTL/LTR. |
| **`today_live_badge`** (اختياري هادئ) | الإبقاء على `Surface` أو إضافة `Modifier.metallicRimBorder(shape = MaterialTheme.shapes.small, width = 1.dp)` فقط | شارة صغيرة تُعطي لمسة ذهبية دقيقة في أعلى الشاشة دون ضجيج. |
| **`SectionCardHeader` ("عرض الكل" / `TextButton`)** | **الإبقاء على `TextButton`** (لا يُستبدل بـ `YawmiMetallicButton` أو `YawmiMetallicOutlinedButton`) | `YawmiMetallicButton`/`OutlinedButton` يفرضان `minWidth = 64.dp, minHeight = 48.dp` وحشو أزرار كبير؛ وضع زر ممتلئ أو مؤطر بسمك زر داخل عنوان البطاقة يزاحم العنوان ويُخل بهدوء الترويسة. لا يوجد حالياً زر CTA عادي في `TodayScreen`. |
| **`TodayMiniBadge` (شارات الحالة/الوقت/الفئة)** | **لا يُستبدل بـ `YawmiMetallicFilterChip`** | شارات `TodayMiniBadge` عرضٌ للقراءة فقط (`vertical = 3.dp`) وليست شرائح تصفية تفاعلية؛ استبدالها بـ `YawmiMetallicFilterChip` (`48.dp` ارتفاعاً أدنى + `Role.Checkbox`) سيكبر صفوف المهام بشكل مشوه ويُغيّر الدلالات. |

---

## 6. المخاطر المتعلقة بالوظائف والاختبارات (تم التحقق منها من الكود الفعلي)

1. **خطر كسر اختبارات `today_progress_percent` وصيغة النسبة العربية (خطر عالٍ جداً إذا أُهمل):**
   - في `Unit3B4TodayScreenTest.kt` (الأسطر `175`, `180`, `286`, `366`, `401`, `468`, `489`, `512`) وفي `Unit3B4TodayLifecycleAndTimeTest.kt` (السطر `513`):
     - تطلب الاختبارات `onNodeWithTag("today_progress_percent").assertTextEquals("0%")` و`"100%"` **حتى عندما تكون اللغة `AppLanguage.ARABIC`** (مثل `todayScreen_emptyState` سطر 159–180)، وتنتظر `onAllNodesWithText("33%")` (سطر 286) في العربية!
     - بالمقابل، `YawmiMetallicProgressRing` الافتراضي (`showPercentage = true, content = null`) يستخدم `NumberFormat.getPercentInstance(activeLocale)` (والذي قد ينتج محارف اتجاه أو تنسيقاً خاصاً بالمحلية العربية) ولا يضع `testTag("today_progress_percent")` على نص النسبة!
     - **الحل الآمن:** استخدام منفذ `content` في `YawmiMetallicProgressRing` داخل `DailyProgressCard` لعرض `Text(text = "$percentInt%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("today_progress_percent"))`، مع بقاء `showPercentage = false` أو تجاهل النص الافتراضي تلقائياً عندما `content != null`.
2. **خطر تداخل `semantics(mergeDescendants = true)` داخل `YawmiMetallicProgressRing` مع `testTag("today_progress_percent")`:**
   - يضع `YawmiMetallicProgressRing` (`YawmiMetallicProgress.kt:174`) `.semantics(mergeDescendants = true)` على الـ `Box` الخارجي مع `semanticContentDescription = resolvedContentDescription`.
   - عندما تبحث اختبارات `Unit3B4TodayScreenTest` و`Unit3B4TodayLifecycleAndTimeTest` عن `onNodeWithTag("today_progress_percent")` بالوضع الافتراضي (`useUnmergedTree = false`) ثم تنفّذ `assertTextEquals("0%")`, `mergeDescendants = true` على الأب يدمج خصائص الابن في شجرة الدلالات المدمجة، وقد يتعارض أو يختفي `testTag` الابن في الاستعلام المدمج حسب أولوية الدمج!
   - **إجراء الوقاية في 2C.1A:** اختبار سلوك `onNodeWithTag("today_progress_percent").assertTextEquals(...)` و`onAllNodesWithText("33%")` عملياً فور التعديل في 2C.1A؛ وإذا حجب `mergeDescendants = true` وسْم `today_progress_percent` في الاستعلام المدمج دون تعديل `YawmiMetallicProgress.kt`، يمكن إما ضبط بنية `Box` في `DailyProgressCard` أو مراجعة الخيارات في حينه بعد فحص نتيجة `Unit3B4TodayScreenTest`.
3. **تباين `trackColor` و`onSurfaceVariant` داخل بطاقة `GOLD_ACCENTED`:**
   - داخل `GOLD_ACCENTED` (خلفية `#332914..#1A150B` في Dark و`#FCF6E6..#F3E7C9` في Light):
     - `today_progress_title` بلون `onSurface` (`#FFFFFF` / `#27231C`): تباين `> 12:1`.
     - `today_progress_summary` بلون `onSurfaceVariant` (`#BDBDBD` / `#635E56`): تباين `>= 5.23:1` (متوافق مع WCAG AA).
     - `today_progress_percent` بلون `primary` (`GOLD_BASE #D4AF37` في Dark / `LIGHT_GOLD_TEXT #87601E` في Light): تباين في Dark على `#332914` و`#1A150B` يبلغ `~6.3:1 – 8.3:1`، وفي Light على `#F3E7C9` يبلغ `~4.59:1`؛ ويمكن تمرير `trackColor` مناسب (مثل `MaterialTheme.colorScheme.surfaceContainerHigh` في Dark / `MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)` أو الافتراضي) لضمان وضوح المسار على الخلفية الشمبانيا الفاتحة.
4. **مواءمة محتوى `MetricChipCard` مع `YawmiMetallicCard`:**
   - `YawmiMetallicCard` يضع `Column` داخلياً بدون معامل `horizontalAlignment`، لذا يجب وضع `Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp))` داخل `YawmiMetallicCard(contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp))` حتى تبقى الأرقام والتسميات متمركزة في المنتصف وبنفس التخطيط الأفقي.
5. **ظلال البطاقات واختبار `Phase1FoundationTest` للـ FAB في RTL:**
   - `YawmiMetallicCard` تستخدم `Modifier.shadow(..., clip = false)` و`YawmiMetallicFab` يحافظ على `56.dp x 56.dp` و`Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("fab_quick_add")`؛ لذلك سيبقى تحقق `fabBounds.left < rootCenterX` في `Phase1FoundationTest` صحيحاً تماماً في العربية RTL.

---

## 7. خطة التنفيذ والاختبارات لكل وحدة (مراجعة التبعيات)

التقسيم المقترح (2C.1A -> 2C.1B -> 2C.1C -> 2C.1D) **مناسب ومتوافق مع بنية `TodayScreen.kt` الفعلية** مع التوضيحات التالية:

1. **الوحدة `2C.1A`: `DailyProgressCard` + `YawmiMetallicProgressRing`**
   - **النطاق:** تحديث `DailyProgressCard` فقط في `TodayScreen.kt` لاستخدام `YawmiMetallicCard(style = YawmiMetallicCardStyle.GOLD_ACCENTED)` و`YawmiMetallicProgressRing` مع الحفاظ على `today_progress_card` و`today_progress_summary` و`today_progress_percent` وحسابات `metrics`.
   - **الاختبارات الفورية:** `compileDebugKotlin` + `Unit3B4TodayScreenTest` + `Unit3B4TodayLifecycleAndTimeTest` للتحقق فوراً من عدم كسر `mergeDescendants` أو تنسيق النسبة `"0%"`/`"33%"`/`"100%"` في العربية والإنجليزية.

2. **الوحدة `2C.1B`: البطاقات والمؤشرات (`MetricChipCard` + `ImportantPrioritiesSectionCard` + `UpcomingScheduleSectionCard`)**
   - **النطاق:** تحويل `MetricChipCard` إلى `YawmiMetallicCard(SUBTLE, shapes.medium)`، و`ImportantPrioritiesSectionCard` إلى `YawmiMetallicCard(ELEVATED_SHEEN, shapes.large)`، و`UpcomingScheduleSectionCard` إلى `YawmiMetallicCard(SUBTLE, shapes.large)` دون المساس بـ `TodayTaskRow` أو `TodayMiniBadge` أو `TaskListItemCard`.
   - **الاختبارات الفورية:** `compileDebugKotlin` + `Unit3B4TodayScreenTest` + `Unit3B4TodayLifecycleAndTimeTest`.

3. **الوحدة `2C.1C`: زر Quick Add والعناصر التفاعلية المناسبة**
   - **النطاق المعدّل وفق المصدر الفعلي:** استبدال `FloatingActionButton` (`fab_quick_add`) بـ `YawmiMetallicFab` مع الحفاظ على `testTag("fab_quick_add")` وموضع `Alignment.BottomEnd` في RTL/LTR. *(ملاحظة: لا توجد أزرار CTA أخرى أو شرائح تصفية تفاعلية في `TodayScreen.kt`؛ يُقترح إبقاء `SectionCardHeader` كـ `TextButton` و`TodayMiniBadge` كشارات عرض، مع إمكانية إضافة `metallicRimBorder` خفيف على `today_live_badge` فقط إذا رغبت بذلك عند اعتماد 2C.1C).*
   - **الاختبارات الفورية:** `compileDebugKotlin` + `Phase1FoundationTest` + `Unit3B4TodayScreenTest`.

4. **الوحدة `2C.1D`: الاختبارات الجديدة والمراجعة البصرية والانحدار النهائي**
   - **النطاق:** إنشاء `TodayScreenMetallicIntegrationTest.kt` لتغطية شاشة اليوم بالكامل في الوضعين الداكن والفاتح، واتجاهي RTL (العربية) وLTR (الإنجليزية)، والتفاعل الحي مع Room (إضافة عبر `YawmiMetallicFab` وإكمال مهمة وتحديث `YawmiMetallicProgressRing` والبطاقات)، والتحقق من التباين WCAG AA.
   - **الاختبارات النهائية:** تشغيل `TodayScreenMetallicIntegrationTest` + اختبارات Stage 2B المعدنية + حزم الانحدار الشاملة (باستثناء `Unit4BCalendarTest`) + `:app:assembleDebug` + تقرير ختامي لـ Stage 2C.1.

---

## 8. بصمات `SHA-256` للملفات المستهدفة والمحمية قبل أي تعديل

| الفئة | مسار الملف | SHA-256 الحالي (Baseline Pre-2C.1) |
|---|---|---|
| **المستهدف بالتعديل** | `app/src/main/java/com/example/feature/dashboard/TodayScreen.kt` | `18df24db56a673a07fb5b5ad9056692d02012ac0039596d5d85e9dc91f88e190` |
| **ViewModel (محمي)** | `app/src/main/java/com/example/feature/dashboard/TodayViewModel.kt` | `81179297dd6b841127acf2fb3644af6ea689cf60d4ffb311083e5b41f95579ee` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicModifiers.kt` | `7aab97a931e673dea49e7abc84d612f044eef074c62fbfc2e3ff77b5cb17d763` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicButton.kt` | `a5b4f7e7fa094ea3c44715613bbf318614f664ef2ed3d0e5274e994c231d35eb` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicFab.kt` | `07f4e4e28115ae92839ccf0df7c01cb97fe18f81569ef3805017042e0ecbd0d6` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicCard.kt` | `60d39104f017842b1fd00b5366c5e20bd6eccf328f71ff9b0bf362ab50a9dd9a` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicChip.kt` | `381ba0e2956faa4c946f3f26aa5a5c0f6e9667dc52640460b17bd6d1d40ed909` |
| **مكون معدني (Stage 2B)** | `app/src/main/java/com/example/ui/components/YawmiMetallicProgress.kt` | `f61c459db707a2a20ae440adc565a53860ad11183932c0ccd827356be8b21985` |
| **ثيم محمي (Stage 2A)** | `app/src/main/java/com/example/ui/theme/Color.kt` | `b33a4bd651e1ef884e04e99c9e522f697bae8960841d8b1610f3fbedf99b5636` |
| **ثيم محمي (Stage 2A)** | `app/src/main/java/com/example/ui/theme/MetallicGold.kt` | `ae667c1e1f4840718dd8f450ee9c28455ba684778c1042261ce90b1192087982` |
| **ثيم محمي (Stage 2A)** | `app/src/main/java/com/example/ui/theme/Theme.kt` | `efc11ffc93f724b55f51252b0cd7df1547ed98b796be4d57f4c953b627b20221` |
| **شاشات ومكونات أخرى (محمية)** | `app/src/main/java/com/example/feature/tasks/TasksScreen.kt` | `22001aa9e909d52da3e03c8b67fc073b659ba4064e4622b2deb0cccbc04b625f` |
| **شاشات ومكونات أخرى (محمية)** | `app/src/main/java/com/example/feature/calendar/CalendarScreen.kt` | `0d830ffc1f8370d2269ee2fccd14393cf17dadb9eb0d56c580492d1306ae0b08` |
| **شاشات ومكونات أخرى (محمية)** | `app/src/main/java/com/example/feature/tasks/components/TaskListItemCard.kt` | `0ced1e8fc58a4092103083cc223593360e38407d82b84743ec86a51348a3c670` |
| **شاشات ومكونات أخرى (محمية)** | `app/src/main/java/com/example/presentation/navigation/YawmiShell.kt` | `b5b31ee11633c0a1ada121cf23bd097e6f7390179c4418ed83b056fb3a1317bd` |
| **اختبارات قائمة (مرجعية)** | `app/src/test/java/com/example/Unit3B4TodayScreenTest.kt` | `c470747003b63e0a4571b73102c6bc96ff21fc2dcd0549b9131113a7c827aafb` |
| **اختبارات قائمة (مرجعية)** | `app/src/test/java/com/example/Unit3B4TodayLifecycleAndTimeTest.kt` | `509dd0e083ad8ca2fa3fb34dd24bf36a12464be2447f6a65215b6ffa86e5335f` |
| **اختبارات قائمة (مرجعية)** | `app/src/test/java/com/example/Unit3B4TodayDashboardRulesTest.kt` | `67719167342511936cbb52488b4893f7fbbd5e2be375eae7220f42e08f56255c` |

---

## 9. توفر المحاكي وإمكانية تصوير الوضع الداكن والفاتح

- **أداة `emulator`:** غير مثبتة (`/opt/android/sdk/emulator` غير موجود: `No such file or directory`).
- **أداة `adb`:** موجودة في `/opt/android/sdk/platform-tools/adb`، ولكن `adb devices` يُرجع قائمة أجهزة فارغة (**0 أجهزة أو محاكيات متصلة**).
- **الخلاصة:** لا تتوفر إمكانية تشغيل محاكي Android أو التقاط لقطات شاشة حية (`screencap`) للوضع الداكن والفاتح داخل بيئة البناء السحابية هذه. سيعتمد التحقق البصري في Stage 2C.1 على:
  1. فحوص Compose / Robolectric على `TodayScreen` في الوضعين الداكن والفاتح واتجاهي RTL وLTR.
  2. حسابات التباين WCAG 2.1 ومطابقة الـ Palette والحدود (`getBoundsInRoot`, `LayoutDirection`).
  3. المعاينة الفعلية عبر المحاكي البثي (`Streaming Android Emulator`) لدى المستخدم بعد اكتمال البناء.

---

## نقطة التوقف الإلزامية

- أُجري الفحص بالقراءة فقط، ولم يُعدّل أي ملف برمجي أو اختباري، ولم تبدأ `2C.1A` ولا أي تغييرات على شاشة المهام أو التقويم.
- **بانتظار مراجعتك للتقرير وموافقتك الصريحة للبدء بأول وحدة تنفيذية (`Unit 2C.1A`: دمج `DailyProgressCard` و`YawmiMetallicProgressRing`).**
