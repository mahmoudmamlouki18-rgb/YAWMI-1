# YAWMI — METALLIC GOLD DESIGN
## Stage 2B — Unit 2B.3: Premium Metallic Cards & Filter Chips Report

**Date:** 2026-11-28 (UTC 12:54 / Local 04:54 -08:00)  
**Scope:** Unit 2B.3 ONLY (`YawmiMetallicCard.kt`, `YawmiMetallicChip.kt`, `YawmiMetallicCardsAndChipsTest.kt`).  
**Next Step Status:** STOPPED — Awaiting explicit user review and approval before starting Unit 2B.4.

---

## 1. New Files & SHA-256 Hashes

| Action | File Path | SHA-256 |
|---|---|---|
| Created | `app/src/main/java/com/example/ui/components/YawmiMetallicCard.kt` | `60d39104f017842b1fd00b5366c5e20bd6eccf328f71ff9b0bf362ab50a9dd9a` |
| Created | `app/src/main/java/com/example/ui/components/YawmiMetallicChip.kt` | `381ba0e2956faa4c946f3f26aa5a5c0f6e9667dc52640460b17bd6d1d40ed909` |
| Created | `app/src/test/java/com/example/YawmiMetallicCardsAndChipsTest.kt` | `7a9ba12f224ad0c20f916a4699e996a1a2a00fba667a48c665ad5b7a04cc3ceb` |
| Created | `YAWMI_Metallic_Gold_Stage2B_Unit2B3_Report.md` | *(this report)* |

---

## 2. Actual Kotlin APIs Implemented

### A. `YawmiMetallicCardStyle` & `YawmiMetallicCard` (`app/src/main/java/com/example/ui/components/YawmiMetallicCard.kt`)
```kotlin
enum class YawmiMetallicCardStyle {
  SUBTLE,
  ELEVATED_SHEEN,
  GOLD_ACCENTED,
}

@Composable
fun YawmiMetallicCard(
  modifier: Modifier = Modifier,
  style: YawmiMetallicCardStyle = YawmiMetallicCardStyle.SUBTLE,
  shape: Shape = MaterialTheme.shapes.large,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  borderColorOverride: Color? = null,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  content: @Composable ColumnScope.() -> Unit,
)
```

### B. `YawmiMetallicFilterChip` (`app/src/main/java/com/example/ui/components/YawmiMetallicChip.kt`)
```kotlin
@Composable
fun YawmiMetallicFilterChip(
  selected: Boolean,
  onSelectedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  showSelectedIndicator: Boolean = true,
  shape: Shape = MaterialTheme.shapes.small,
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  label: @Composable () -> Unit,
)
```

---

## 3. Build & Detailed Test Results

### A. `compileDebugKotlin`
- **Command:** `gradle :app:compileDebugKotlin`
- **Result:** **BUILD SUCCESSFUL** (executed before and after final test update; `908ms` on final check).

### B. `YawmiMetallicCardsAndChipsTest`
- **Initial Run Observation (`12:53:07Z`):** Failed 1/3 (`metallicCard_supportsRtlLtrDynamicHeightAndOptionalClick`) because Robolectric uses headless stubbed typeface advance metrics where single-line wrapped text without explicit line breaks measured identically (`60px == 60px`). Updated `card_long` in `YawmiMetallicCardsAndChipsTest.kt` to use multi-line `\n` text and a second child block without touching production code.
- **Final Run Command:** `gradle :app:testDebugUnitTest --tests com.example.YawmiMetallicCardsAndChipsTest`
- **Final Result:** **BUILD SUCCESSFUL** in `15s` (`32 actionable tasks: 3 executed, 29 up-to-date`, `2026-11-28T12:53:50Z`).
- **XML Output Path:** `app/build/test-results/testDebugUnitTest/TEST-com.example.YawmiMetallicCardsAndChipsTest.xml`
- **Counts:** **3 tests, 3 PASSED, 0 FAILED, 0 ERRORS, 0 SKIPPED** (`10.291s` suite time).

| Test Method | Duration | Result |
|---|---:|---|
| `metallicFilterChip_togglesSelectionRespectsDisabledMinTouchTargetAndContrast` | `9.594s` | PASS |
| `metallicCard_supportsRtlLtrDynamicHeightAndOptionalClick` | `0.223s` | PASS |
| `metallicCard_threeStylesDistinctAndAccessibleInDarkAndLight` | `0.159s` | PASS |

---

## 4. Contrast Verification Across All Styles, Gradient Stops & States (WCAG 2.1)

| Component / Pair | Foreground | Background / Gradient Stop | Contrast Ratio | Status |
|---|---|---|---|---|
| `YawmiMetallicCard` (`SUBTLE`, Dark) | `onSurface` (`#FFFFFF`) | `surface` (`#1C1C1C`) | **17.04:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`ELEVATED_SHEEN`, Dark) | `onSurface` (`#FFFFFF`) | `surfaceContainer` (`#262626`) | **15.13:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`SUBTLE` & `ELEVATED_SHEEN`, Light) | `onSurface` (`#27231C`) | `surface` (`#FFFFFF`) | **15.63:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`GOLD_ACCENTED`, Dark Stops 0..3) | `GOLD_CHAMPAGNE` (`#F7E7A1`) | `#332914`, `#2C2412`, `#221C0E`, `#1A150B` | **11.51:1 – 14.62:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`GOLD_ACCENTED`, Light Stops 0..2, Primary Ink) | `LightTextPrimary` (`#27231C`) | `#FCF6E6`, `#F8EAC7`, `#F3E7C9` | **12.72:1 – 14.49:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`GOLD_ACCENTED`, Light Stops 0..2, Secondary Ink) | `LightTextSecondary` (`#635E56`) | `#FCF6E6`, `#F8EAC7`, `#F3E7C9` | **5.23:1 – 5.96:1** | PASS (>= 4.5:1) |
| `YawmiMetallicCard` (`GOLD_ACCENTED`, Light Stops 0..2, Gold Label) | `LIGHT_GOLD_TEXT` (`#87601E`) | `#FCF6E6`, `#F8EAC7`, `#F3E7C9` | **4.59:1 – 5.23:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Selected, Dark Stops 0..2) | `GOLD_CHAMPAGNE` (`#F7E7A1`) | `#332914`, `#2C2412`, `#211B0D` | **11.51:1 – 13.62:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Selected, Light Stops 0..2) | `LightTextPrimary` (`#27231C`) | `#FCF6E6`, `#F8EAC7`, `#F3E7C9` | **12.72:1 – 14.49:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Unselected, Dark) | `onSurfaceVariant` (`#BDBDBD`) | `surface` (`#1C1C1C`) | **9.07:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Unselected, Light) | `onSurfaceVariant` (`#635E56`) | `surface` (`#FFFFFF`) | **6.43:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Disabled, Dark) | `onSurfaceVariant` (`#BDBDBD`) | `surfaceContainerLow` (`#1C1C1C` / `#262626`) | **8.06:1 – 9.07:1** | PASS (>= 4.5:1) |
| `YawmiMetallicFilterChip` (Disabled, Light) | `onSurfaceVariant` (`#635E56`) | `surfaceContainerLow` (`#F7F4EC`) | **5.85:1** | PASS (>= 4.5:1) |

*Note: Dark bronze bevel strokes (`GOLD_ANTIQUE` `#8C6420`) and metallic rim borders (`rimBrush`) are confined strictly to outer decorative edges/rims where no text sits.*

---

## 5. Dark / Light & RTL / LTR Comparison

| Dimension | Dark Theme (`YawmiDarkMetallicPalette`) | Light Theme (`YawmiLightMetallicPalette`) |
|---|---|---|
| `SUBTLE` Card | Calm `surface` (`#1C1C1C`), `1.dp` neutral `borderSubtle` (`#2E2B24`), `0.dp` elevation | Calm `surface` (`#FFFFFF`), `1.dp` neutral `borderSubtle` (`#DDD6C7`), `0.dp` elevation |
| `ELEVATED_SHEEN` Card | `surfaceContainer` (`#262626`) + directional `metallicSheenBackground` + `1.dp` `metallicRimBorder`, `3.dp` elevation | `surface` (`#FFFFFF`) + directional `metallicSheenBackground` + `1.dp` `metallicRimBorder`, `2.dp` elevation |
| `GOLD_ACCENTED` Card | 4-stop obsidian-gold gradient (`#332914`..`#1A150B`), `GOLD_CHAMPAGNE` top highlight, `1.5.dp` `rimBrush` + `GOLD_ANTIQUE` bevel, `GOLD_CHAMPAGNE` ink, `5.dp` elevation | 3-stop warm ivory-gold gradient (`#FCF6E6`..`#F3E7C9`), white top specular highlight, `1.5.dp` `rimBrush` + `GOLD_ANTIQUE` bevel, `#27231C` ink, `4.dp` elevation |
| `YawmiMetallicFilterChip` | Unselected calm `#1C1C1C` + `#2E2B24` border; Selected 3-stop metallic container + specular + `1.25.dp` `rimBrush` + `GOLD_CHAMPAGNE` ink & check | Unselected calm `#FFFFFF` + `#DDD6C7` border; Selected 3-stop warm gold container + white specular + `1.25.dp` `rimBrush` + `#27231C` ink & check |
| LTR vs RTL Mirroring | English LTR: diagonal gradients `Offset(0,0) -> (+∞,+∞)`; Arabic RTL: mirrored `Offset(+∞,0) -> (0,+∞)` verified (`ltrRim != rtlRim`) | Identical LTR/RTL brush mirroring and outline clipping in Light mode |

---

## 6. Protected Files Integrity Verification (SHA-256 Match)

| Protected File | SHA-256 | Status |
|---|---|---|
| `app/src/main/java/com/example/ui/theme/Color.kt` | `b33a4bd651e1ef884e04e99c9e522f697bae8960841d8b1610f3fbedf99b5636` | UNCHANGED |
| `app/src/main/java/com/example/ui/theme/MetallicGold.kt` | `ae667c1e1f4840718dd8f450ee9c28455ba684778c1042261ce90b1192087982` | UNCHANGED |
| `app/src/main/java/com/example/ui/theme/Theme.kt` | `efc11ffc93f724b55f51252b0cd7df1547ed98b796be4d57f4c953b627b20221` | UNCHANGED |
| `app/src/main/java/com/example/ui/components/YawmiMetallicModifiers.kt` | `7aab97a931e673dea49e7abc84d612f044eef074c62fbfc2e3ff77b5cb17d763` | UNCHANGED |
| `app/src/main/java/com/example/ui/components/YawmiMetallicButton.kt` | `a5b4f7e7fa094ea3c44715613bbf318614f664ef2ed3d0e5274e994c231d35eb` | UNCHANGED |
| `app/src/main/java/com/example/ui/components/YawmiMetallicFab.kt` | `07f4e4e28115ae92839ccf0df7c01cb97fe18f81569ef3805017042e0ecbd0d6` | UNCHANGED |
| `app/src/main/java/com/example/ui/theme/Type.kt` | `bd4e876c6ddf2567b61b190e9cab90ebd5ed9bd0bec03e3aaa304f62621c2ddc` | UNCHANGED |
| `app/src/main/java/com/example/ui/theme/Shapes.kt` | `61cdc0ea1f9a18549135db112f0081ced7de45b02f40e68f5a5d3ab3434715ed` | UNCHANGED |
| `app/src/main/java/com/example/feature/tasks/components/CategoryManagerSheet.kt` | `c5b648eb5fd0e426b987030148ab221de4499bb04215f469269860d5cc3af4a8` | UNCHANGED |
| `app/src/main/java/com/example/data/local/db/YawmiDatabase.kt` | `d49cf3dbc2534a39176fc0414d9ed876b9842881877b24d5f088cb19ace952f5` | UNCHANGED |
| `app/schemas/com.example.data.local.db.YawmiDatabase/1.json` | `5d4840ee4df4b67c8c3a896b674eb25e5e8ad92d06a2e1b6a346d7bcb551f241` | UNCHANGED |
| `app/src/test/java/com/example/MetallicGoldThemeContrastTest.kt` | `358b3dd03a534b54e0c13446f89bab0b5dd2eab357b75eae0b8e4ffab144a3ad` | UNCHANGED |
| `app/src/test/java/com/example/YawmiMetallicModifiersTest.kt` | `d891e72d5a26c7c7fa83d57118a11330e8fbc77b4693f6015ee1f1ade0871eb0` | UNCHANGED |
| `app/src/test/java/com/example/YawmiMetallicButtonsTest.kt` | `afb91336924227cba37d9c7302a2e2c71c6e2c2111b45ed4b2f7999fd040585e` | UNCHANGED |

---

## 7. Visual Preview Availability & Unresolved Notes

- **Android Emulator / Preview Images:** Not available in this cloud build environment (no Android Emulator or ADB access), so real screenshot captures are unavailable; no speculative preview substitute is included.
- **Screen Wiring:** Per Unit 2B.3 boundaries, neither `YawmiMetallicCard` nor `YawmiMetallicFilterChip` is wired into `TodayScreen`, `TasksScreen`, `CalendarScreen`, or any other feature screen yet (deferred to Stage 2C+).

---

**Mandatory Stopping Point:** Unit 2B.3 is complete and verified. Execution is stopped pending explicit user review and approval before starting Unit 2B.4.
