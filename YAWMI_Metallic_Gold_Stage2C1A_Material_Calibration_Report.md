# YAWMI — REAL METALLIC GOLD MATERIAL CALIBRATION
## Stage 2C.1A — Visual Material Correction Report

**Date / Time:** 2026-11-28 (`21:43 UTC` / `13:43 -08:00`)  
**Scope:** Unit 2C.1A ONLY — Visual Material Calibration for `DailyProgressCard` and the `YawmiMetallicProgressRing` medallion within `TodayScreen.kt`.  
**Next Step Status:** **STOPPED** — Unit 2C.1B, Unit 2C.1C, Unit 2C.1D, and Unit 2C.2 have NOT started.

---

## 1. الملفات المعدّلة والجديدة وبصمات `SHA-256`

| الإجراء | مسار الملف | `SHA-256` قبل المعايرة (Post-Upstream Sync) | `SHA-256` بعد المعايرة | السبب |
|---|---|---|---|---|
| **Modified** | `app/src/main/java/com/example/feature/dashboard/TodayScreen.kt` | `f5843c58fd480a26173b68bb45b748a04d0591aad69758cdd55b357e939d9907` | `3cdec09227fc1eba4516e7c2efd2aa704438e7c1378299089e2a0bee76527c92` | معايرة خامة معدن الذهب عيار 24 قيراطاً متعددة الطبقات داخل `DailyProgressCard` وقرص وحلقة الميدالية (مع إضافة `DrawScope.drawPinpointGlint`) دون المساس بالمكونات المشتركة المحمية لـ Stage 2B. |
| **Created (Report)** | `YAWMI_Metallic_Gold_Stage2C1A_Material_Calibration_Report.md` | *(جديد)* | *(هذا التقرير)* | توثيق المعايرة البصرية ونتائج البناء والاختبارات وبصمات الحماية. |

---

## 2. تفاصيل معايرة خامة الذهب المعدني (`24k Polished Reflective Metallic Gold`)

تمت المعايرة بالكامل عبر رسومات Compose المحسوبة وثابتة الإضاءة (`drawWithCache` + `Canvas` primitives + `clipPath`) دون أي Shimmer متحرك يستهلك البطارية ودون أي صور زخرفية ثابتة، مع احترام اتجاهي `RTL` (العربية) و`LTR` (الإنجليزية) والوضعين الداكن والفاتح:

### أ. سطح بطاقة الإنجاز اليومي (`DailyProgressCard`)
1. **Multi-stop 24k Gold Foil Base (`foilBaseBrush`):**
   - **الوضع الداكن:** تدرج قطري من 6 نقاط لونية (`#281B07` ← `#5A3D10` ← `#9C7022` ← `#CFA038` ← `#7B5618` ← `#2B1D07`) يبدأ من جهة النص (`textSideStartX`) وينتهي نحو جهة الميدالية (`ringSideEndX`) لعكس اتجاه الإضاءة تلقائياً بين RTL وLTR.
   - **الوضع الفاتح:** تدرج شامبانيا دافئ من 5 نقاط (`#FCF6E6` ← `#F6E6BC` ← `#ECD188` ← `#F8EBC9` ← `#E5C470`) يحافظ على تباين النصوص الداكنة.
2. **حوض الانعكاس المركز خلف الميدالية (`medallionSweepGlow`):** تدرج شعاعي ذهبي/شامبانيا (`#F7E297` / `#D9AE3F` / `#9A6D1F`) متركز عند موضع الميدالية (`ringCenterX`).
3. **مستويات الانحناء والطي المعدنية (`topRibbonPath` و`foldShadowPath` / `foldCrestPath` / `foldCrestLinePath`):**
   - مستوى لمعان علوي منحنٍ (`cubicTo`) يعكس الإضاءة من أعلى جهة الميدالية.
   - طية سفلية منحوتة بظل برونزي عميق مع قمة مضيئة وحافة خطية لامعة (`foldCrestStrokeBrush`).
4. **خطوط الانعكاس القطرية الدقيقة (`streakBrush1` / `streakBrush2` / `streakBrush3`) + ظلها المرافق:**
   - 3 خطوط انعكاس مائلة مقصوصة تماماً بحدود البطاقة (`clipPath(cardClipPath)`) مع خط ظل برونزي دقيق مجاور للخط الرئيسي لإبراز الحافة المعدنية المصقولة.
5. **جيب التباين البرونزي (`legibilityScrimBrush`):**
   - تدرج أفقي برونزي عميق (`#1A1104` / `#281B07` في الداكن، وتفتيح دافئ `#FAF1D8` في الفاتح) خلف عمود العنوان والملخص للحفاظ على وضوح النص بسهولة.
6. **حواف مشطوفة متعددة الطبقات (`Beveled Metallic Edges`):**
   - شفة سفلية غائرة خارجية (`outerDropLipBrush` بسمك `2.4.dp`) + إطار معدني أساسي متعدد التدرج (`primaryRimBrush` بسمك `1.5.dp`) + حافتين داخليتين مشطوفتين (`innerShadowBrush` و`innerHighlightBrush` بسمك `0.8.dp` داخل `innerBevelPath` مزاح بمقدار `1.4.dp`).
7. **نقاط توهج ضوئي مركّزة (`drawPinpointGlint`):**
   - 3 نقاط بريق مركّزة على الزوايا الحرجة للبطاقة بأشعة متعامدة دقيقة دون هالة صفراء منتشرة، وبطريقة ثابتة غير متحركة.

### ب. الميدالية والحلقة (`YawmiMetallicProgressRing` + إطار المعايرة المحيط)
- **الحفاظ على المكون المحمي:** لم يتم تعديل `YawmiMetallicProgress.kt`؛ تم بناء طبقة الميدالية والمعايرة كغلاف/شقيق بصري متطابق هندسياً (`74.dp`) داخل `DailyProgressCard` فقط:
  - **بئر القرص والظل الملامس (`contactShadowBrush`, `discWellBrush`):** ظل ملامس خارجي حول الميدالية، وقرص أوبسيديان/برونز متدرج شعاعياً (`#0A0805` ← `ringDiscColor` ← `#1F180B` ← `#33240C` في الداكن، و`#231C0D` ← `ringDiscColor` ← `#3C3017` في الفاتح).
  - **حافة الغائر وإطار البِزِل (`innerBevelBrush`, `bezelRimBrush`):** إطار `sweepGradient` بثماني نقاط لونية حول الميدالية مع لمعة علوية دقيقة.
  - **حلقة التقدم الأسطوانية (`outerChamferBrush`, `cylindricalSweepGoldBrush`, `specularRidgeBrush`):** حافة شطف برونزية سفلية + جسم ذهبي أسطواني بتوزيع `sweepGradient` متناوب الفصوص (ساعة ~11 وساعة ~5) + خيط لمعان حاد رفيع (`28%` من سماكة المسار) + شفة ظل داخلية + نقطة لمعان عند القمة عند `sanitizedRatio >= 0.88f`.
  - **الدلالات والخط:** إبقاء `YawmiMetallicProgressRing` حاملاً لدلالات `ProgressBarRangeInfo` و`ContentDescription` (`"$progressTitle: $percentInt%"`)، وإبقاء `Text("$percentInt%")` فوقه بخط `JetBrainsMonoFontFamily` ووسم `today_progress_percent` ظاهراً في الشجرة المدمجة.

---

## 3. نتائج البناء (`Gradle`)

1. **`gradle :app:compileDebugKotlin --console=plain`**
   - النتيجة بعد الإصلاح النهائي في `TodayScreen.kt`: **`BUILD SUCCESSFUL in 9s`** (`COMPILE_EXIT=0`).
   - *(ملاحظة سجل التنفيذ: ظهرت محاولة أولى فشلت بسبب مرجع `center` داخل `drawWithCache` بدلاً من `CacheDrawScope`، وتم تصحيحها فوراً بتعريف `medallionCenter` و`ringCenter` ثم نجاح التجميع).*
2. **`gradle :app:assembleDebug --console=plain`**
   - النتيجة النهائية: **`BUILD SUCCESSFUL in 6s`** (`39 actionable tasks: 3 executed, 36 up-to-date`, `ASSEMBLE_EXIT=0`).

---

## 4. نتائج الاختبارات بالأرقام (تشغيل متسلسل دون تزامن)

| الحزمة (`Test Suite`) | عدد الاختبارات | PASS | FAIL | ERROR | SKIP | المدة | ملف XML الموثق |
|---|---:|---:|---:|---:|---:|---:|---|
| `Unit2C1ADailyProgressCardTest` | 3 | 3 | 0 | 0 | 0 | `12.485s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.Unit2C1ADailyProgressCardTest.xml` |
| `Unit3B4TodayScreenTest` | 4 | 4 | 0 | 0 | 0 | `16.526s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.Unit3B4TodayScreenTest.xml` |
| `Unit3B4TodayLifecycleAndTimeTest` | 7 | 7 | 0 | 0 | 0 | `12.859s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.Unit3B4TodayLifecycleAndTimeTest.xml` |
| `Unit3B4TodayDashboardRulesTest` | 3 | 3 | 0 | 0 | 0 | `0.062s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.Unit3B4TodayDashboardRulesTest.xml` |
| `YawmiMetallicProgressTest` | 5 | 5 | 0 | 0 | 0 | `11.565s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.YawmiMetallicProgressTest.xml` |
| `MetallicGoldThemeContrastTest` | 6 | 6 | 0 | 0 | 0 | `12.292s` | `app/build/test-results/testDebugUnitTest/TEST-com.example.MetallicGoldThemeContrastTest.xml` |
| **الإجمالي** | **28** | **28** | **0** | **0** | **0** | — | **100% PASS** |

### تفصيل طرق الاختبار المنفذة
- **`Unit2C1ADailyProgressCardTest` (`3/3 PASS`):**
  - `dailyProgressCard_darkLtr_preservesProgressSemanticsTestTagAndNonOverlappingBounds` (`11.457s`) — PASS
  - `dailyProgressCard_lightRtl_mirrorsLayoutAndPreservesArabicProgressSemanticsAndTags` (`0.468s`) — PASS
  - `dailyProgressCard_medallionDiscAndRingColorsMeetWcagContrastInDarkAndLight` (`0.123s`) — PASS
- **`Unit3B4TodayScreenTest` (`4/4 PASS`):**
  - `todayScreen_quickAddFabCreatesTaskLive_andTogglingCompleteUpdatesMetricsInEnglishLtr` (`13.122s`) — PASS (`0%`, `100%`, Room live update)
  - `todayScreen_displaysRoomMetricsPrioritiesUpcomingAndUnscheduledWithoutInventingDatesInArabicRtl` (`0.585s`) — PASS (`33%` Arabic RTL)
  - `yawmiRootApp_navigatesFromTodayToTaskDetail_updatesOnEditCompleteReopenDelete_andNavigatesToTasks` (`2.22s`) — PASS
  - `todayScreen_emptyState_displaysZeroMetricsAndNoPhase3Placeholder` (`0.226s`) — PASS (`0%`)
- **`Unit3B4TodayLifecycleAndTimeTest` (`7/7 PASS`):** جميع اختبارات دورة الحياة، مناطق التوقيت، التوقيت الصيفي، والانتقال عند منتصف الليل — PASS.
- **`Unit3B4TodayDashboardRulesTest` (`3/3 PASS`):** قواعد الحساب وعدم الازدواجية والحالة الفارغة — PASS.
- **`YawmiMetallicProgressTest` (`5/5 PASS`):** حالات `Dark/Light` و`RTL/LTR` والدلالات وتنظيف القيم الحدية وتقليص النص الطويل — PASS.
- **`MetallicGoldThemeContrastTest` (`6/6 PASS`):** تباين `WCAG AA` و`MetallicGold` stops وانعكاس الفرش — PASS.

---

## 5. التحقق من عدم المساس بالملفات المحمية (`SHA-256` مطابقة 100%)

| الملف المحمي | `SHA-256` المرجعي | `SHA-256` الفعلي بعد المعايرة | الحالة |
|---|---|---|---|
| `app/src/main/java/com/example/feature/dashboard/TodayViewModel.kt` | `81179297dd6b841127acf2fb3644af6ea689cf60d4ffb311083e5b41f95579ee` | `81179297dd6b841127acf2fb3644af6ea689cf60d4ffb311083e5b41f95579ee` | **UNCHANGED** |
| `app/src/main/java/com/example/feature/tasks/TasksScreen.kt` | `22001aa9e909d52da3e03c8b67fc073b659ba4064e4622b2deb0cccbc04b625f` | `22001aa9e909d52da3e03c8b67fc073b659ba4064e4622b2deb0cccbc04b625f` | **UNCHANGED** |
| `app/src/main/java/com/example/feature/calendar/CalendarScreen.kt` | `0d830ffc1f8370d2269ee2fccd14393cf17dadb9eb0d56c580492d1306ae0b08` | `0d830ffc1f8370d2269ee2fccd14393cf17dadb9eb0d56c580492d1306ae0b08` | **UNCHANGED** |
| `app/src/main/java/com/example/feature/tasks/components/TaskListItemCard.kt` | `0ced1e8fc58a4092103083cc223593360e38407d82b84743ec86a51348a3c670` | `0ced1e8fc58a4092103083cc223593360e38407d82b84743ec86a51348a3c670` | **UNCHANGED** |
| `app/src/main/java/com/example/feature/tasks/components/CategoryManagerSheet.kt` | `c5b648eb5fd0e426b987030148ab221de4499bb04215f469269860d5cc3af4a8` | `c5b648eb5fd0e426b987030148ab221de4499bb04215f469269860d5cc3af4a8` | **UNCHANGED** |
| `app/src/main/java/com/example/presentation/navigation/YawmiShell.kt` | `a036de1430821c8ffe80342c3943ba71a7cd1ba7c7de9f66e86e14e270fceffa` | `a036de1430821c8ffe80342c3943ba71a7cd1ba7c7de9f66e86e14e270fceffa` | **UNCHANGED** |
| `app/src/main/java/com/example/data/local/db/YawmiDatabase.kt` | `d49cf3dbc2534a39176fc0414d9ed876b9842881877b24d5f088cb19ace952f5` | `d49cf3dbc2534a39176fc0414d9ed876b9842881877b24d5f088cb19ace952f5` | **UNCHANGED** |
| `app/schemas/com.example.data.local.db.YawmiDatabase/1.json` | `5d4840ee4df4b67c8c3a896b674eb25e5e8ad92d06a2e1b6a346d7bcb551f241` | `5d4840ee4df4b67c8c3a896b674eb25e5e8ad92d06a2e1b6a346d7bcb551f241` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicModifiers.kt` | `7aab97a931e673dea49e7abc84d612f044eef074c62fbfc2e3ff77b5cb17d763` | `7aab97a931e673dea49e7abc84d612f044eef074c62fbfc2e3ff77b5cb17d763` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicButton.kt` | `a5b4f7e7fa094ea3c44715613bbf318614f664ef2ed3d0e5274e994c231d35eb` | `a5b4f7e7fa094ea3c44715613bbf318614f664ef2ed3d0e5274e994c231d35eb` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicFab.kt` | `07f4e4e28115ae92839ccf0df7c01cb97fe18f81569ef3805017042e0ecbd0d6` | `07f4e4e28115ae92839ccf0df7c01cb97fe18f81569ef3805017042e0ecbd0d6` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicCard.kt` | `60d39104f017842b1fd00b5366c5e20bd6eccf328f71ff9b0bf362ab50a9dd9a` | `60d39104f017842b1fd00b5366c5e20bd6eccf328f71ff9b0bf362ab50a9dd9a` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicChip.kt` | `381ba0e2956faa4c946f3f26aa5a5c0f6e9667dc52640460b17bd6d1d40ed909` | `381ba0e2956faa4c946f3f26aa5a5c0f6e9667dc52640460b17bd6d1d40ed909` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/components/YawmiMetallicProgress.kt` | `f61c459db707a2a20ae440adc565a53860ad11183932c0ccd827356be8b21985` | `f61c459db707a2a20ae440adc565a53860ad11183932c0ccd827356be8b21985` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/theme/Color.kt` | `b33a4bd651e1ef884e04e99c9e522f697bae8960841d8b1610f3fbedf99b5636` | `b33a4bd651e1ef884e04e99c9e522f697bae8960841d8b1610f3fbedf99b5636` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/theme/MetallicGold.kt` | `ae667c1e1f4840718dd8f450ee9c28455ba684778c1042261ce90b1192087982` | `ae667c1e1f4840718dd8f450ee9c28455ba684778c1042261ce90b1192087982` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/theme/Theme.kt` | `efc11ffc93f724b55f51252b0cd7df1547ed98b796be4d57f4c953b627b20221` | `efc11ffc93f724b55f51252b0cd7df1547ed98b796be4d57f4c953b627b20221` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/theme/Type.kt` | `bd4e876c6ddf2567b61b190e9cab90ebd5ed9bd0bec03e3aaa304f62621c2ddc` | `bd4e876c6ddf2567b61b190e9cab90ebd5ed9bd0bec03e3aaa304f62621c2ddc` | **UNCHANGED** |
| `app/src/main/java/com/example/ui/theme/Shapes.kt` | `61cdc0ea1f9a18549135db112f0081ced7de45b02f40e68f5a5d3ab3434715ed` | `61cdc0ea1f9a18549135db112f0081ced7de45b02f40e68f5a5d3ab3434715ed` | **UNCHANGED** |
| `app/src/test/java/com/example/Unit2C1ADailyProgressCardTest.kt` | `bf5d2878dc69602faaa2270952b730819a6061f05768c4322dd5e4dce974e5c8` | `bf5d2878dc69602faaa2270952b730819a6061f05768c4322dd5e4dce974e5c8` | **UNCHANGED** |
| `app/src/test/java/com/example/Unit3B4TodayScreenTest.kt` | `c470747003b63e0a4571b73102c6bc96ff21fc2dcd0549b9131113a7c827aafb` | `c470747003b63e0a4571b73102c6bc96ff21fc2dcd0549b9131113a7c827aafb` | **UNCHANGED** |
| `app/src/test/java/com/example/Unit3B4TodayLifecycleAndTimeTest.kt` | `509dd0e083ad8ca2fa3fb34dd24bf36a12464be2447f6a65215b6ffa86e5335f` | `509dd0e083ad8ca2fa3fb34dd24bf36a12464be2447f6a65215b6ffa86e5335f` | **UNCHANGED** |

- حالة المهام الخلفية بعد الانتهاء (`manage_task list`): `No background tasks are currently running.`

---

## 6. حالة التحقق البصري المباشر والقيود المتبقية

- **توفّر المحاكي و`ADB`:**
  - `emulator`: غير متاح في بيئة البناء السحابية (`emulator: not found`).
  - `adb`: مثبّت في `/opt/android/sdk/platform-tools/adb` ولكن `adb devices` يعرض قائمة فارغة (**0 أجهزة أو محاكيات متصلة**).
  - بناءً على ذلك، **لم يتم إجراء فحص بصري حي على شاشة محاكي أو التقاط لقطة شاشة فعلية بعد المعايرة** داخل هذه البيئة، ويعتمد القبول البصري النهائي بالبكسل على معاينتك عبر Streaming Emulator في AI Studio.
- **الفجوات البصرية المتبقية مقارنة بالصورة المرجعية (خارج نطاق Stage 2C.1A):**
  - مكونات `TodayScreen` الأخرى (`MetricChipCard`، `ImportantPrioritiesSectionCard`، `UpcomingScheduleSectionCard`، زر `FAB` الدائري، وشريط التنقل السفلي في `YawmiShell`) لم تُعدّل في هذه المرحلة وتنتظر وحداتها المعتمدة لاحقاً (`2C.1B` / `2C.1C` / `2C.2`).
  - اختبارات `Unit4BCalendarTest` (خارج نطاق 2C.1A) لم تُضمّن في هذه الجولة.

---

## نقطة التوقف الإلزامية

- أُنجزت المعايرة البصرية في **Stage 2C.1A** (`DailyProgressCard` والميدالية والحلقة) والتحقق منها بالكامل (`28 / 28 PASSED` و`:app:assembleDebug` ناجح) دون المساس بأي ملف محمي.
- **توقّفت هنا بانتظار مراجعتك البصرية عبر Streaming Emulator وموافقتك الصريحة قبل بدء أي مرحلة أخرى.**
