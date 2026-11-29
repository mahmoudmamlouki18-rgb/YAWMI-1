package com.example

import android.content.Context
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.DefaultAppContainer
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.core.time.GreetingPeriod
import com.example.core.time.LocalClock
import com.example.data.local.db.YawmiDatabase
import com.example.domain.category.CategoryUseCases
import com.example.domain.task.TaskDomainResult
import com.example.domain.task.TaskInput
import com.example.domain.task.TaskUseCases
import com.example.feature.dashboard.TodayScreen
import com.example.ui.components.wcagContrastRatio
import com.example.ui.theme.DarkBorderGoldSubtle
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.DarkSurfaceLowest
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.LightBorderGoldSubtle
import com.example.ui.theme.LightPrimaryContainer
import com.example.ui.theme.LightTertiaryContainer
import com.example.ui.theme.YawmiTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class Unit2C1AClock(
  private val date: LocalDate = LocalDate.of(2026, 11, 25),
  private val time: LocalTime = LocalTime.of(9, 15),
  private var epochMs: Long = 1_764_062_100_000L,
  private val zone: ZoneId = ZoneId.of("UTC"),
) : LocalClock {
  override fun currentDate(): LocalDate = date

  override fun currentTime(): LocalTime = time

  override fun currentEpochMs(): Long {
    epochMs += 1_000L
    return epochMs
  }

  override fun greetingPeriod(): GreetingPeriod = GreetingPeriod.MORNING

  override fun zoneId(): ZoneId = zone
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Unit2C1ADailyProgressCardTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private val openDbs = mutableListOf<YawmiDatabase>()

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @After
  fun tearDown() {
    openDbs.forEach { db ->
      if (db.isOpen) db.close()
    }
    openDbs.clear()
  }

  private fun newInMemoryContainer(): Pair<DefaultAppContainer, Unit2C1AClock> {
    val db = YawmiDatabase.inMemory(context)
    openDbs += db
    val clock = Unit2C1AClock()
    val container = DefaultAppContainer(context = context, databaseProvider = { db })
    return container to clock
  }

  private fun waitUntilWithIdle(timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      composeTestRule.waitForIdle()
      if (predicate()) return
      Thread.sleep(20)
    }
    composeTestRule.waitForIdle()
    if (!predicate()) {
      throw AssertionError("Condition still not satisfied after $timeoutMs ms")
    }
  }

  @Test
  fun dailyProgressCard_darkLtr_preservesProgressSemanticsTestTagAndNonOverlappingBounds() {
    val (container, clock) = newInMemoryContainer()
    val taskUseCases = TaskUseCases(container.taskRepository, container.categoryRepository, clock)
    val categoryUseCases = CategoryUseCases(container.categoryRepository, clock)

    runBlocking {
      val t1 =
        (taskUseCases.createTask(TaskInput(title = "Task 1", scheduledDate = "2026-11-25"))
            as TaskDomainResult.Success)
          .value
      taskUseCases.completeTask(t1.id)
      taskUseCases.createTask(TaskInput(title = "Task 2", scheduledDate = "2026-11-25"))
      taskUseCases.createTask(TaskInput(title = "Task 3", scheduledDate = "2026-11-25"))
    }

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        YawmiTheme(themeMode = AppThemeMode.DARK) {
          TodayScreen(
            language = AppLanguage.ENGLISH,
            taskRepository = container.taskRepository,
            taskUseCases = taskUseCases,
            categoryUseCases = categoryUseCases,
            localClock = clock,
            onOpenTaskDetail = {},
            onNavigateToTasks = {},
          )
        }
      }
    }

    waitUntilWithIdle {
      composeTestRule
        .onAllNodesWithTag("today_progress_percent")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    composeTestRule.onNodeWithTag("today_progress_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("today_progress_percent").assertIsDisplayed().assertTextEquals("33%")
    composeTestRule
      .onNodeWithTag("today_progress_summary")
      .assertIsDisplayed()
      .assertTextEquals("1 of 3 completed")

    val expectedRatio = 1f / 3f
    val ringMatcher =
      SemanticsMatcher("ProgressBarRangeInfo around 0.333") { node ->
        val info = node.config.getOrElseNullable(SemanticsProperties.ProgressBarRangeInfo) { null }
        info != null &&
          info.range == 0f..1f &&
          kotlin.math.abs(info.current - expectedRatio) < 0.01f
      }
    composeTestRule
      .onNode(ringMatcher)
      .assertExists()
      .assert(
        SemanticsMatcher.expectValue(
          SemanticsProperties.ContentDescription,
          listOf("Daily Completion: 33%"),
        )
      )

    composeTestRule
      .onNodeWithTag("today_progress_card")
      .assert(hasAnyDescendant(hasTestTag("today_progress_percent")))

    val cardBounds = composeTestRule.onNodeWithTag("today_progress_card").getBoundsInRoot()
    val summaryBounds = composeTestRule.onNodeWithTag("today_progress_summary").getBoundsInRoot()
    val percentBounds = composeTestRule.onNodeWithTag("today_progress_percent").getBoundsInRoot()

    assertTrue(
      "Expected summary (${summaryBounds.right}) to sit strictly left of percentage (${percentBounds.left}) in LTR",
      summaryBounds.right <= percentBounds.left,
    )
    assertTrue(
      "Expected percentage bounds to remain inside card bounds: $percentBounds vs $cardBounds",
      percentBounds.left >= cardBounds.left &&
        percentBounds.right <= cardBounds.right &&
        percentBounds.top >= cardBounds.top &&
        percentBounds.bottom <= cardBounds.bottom,
    )
  }

  @Test
  fun dailyProgressCard_lightRtl_mirrorsLayoutAndPreservesArabicProgressSemanticsAndTags() {
    val (container, clock) = newInMemoryContainer()
    val taskUseCases = TaskUseCases(container.taskRepository, container.categoryRepository, clock)
    val categoryUseCases = CategoryUseCases(container.categoryRepository, clock)

    runBlocking {
      val t1 =
        (taskUseCases.createTask(TaskInput(title = "مهمة أولى", scheduledDate = "2026-11-25"))
            as TaskDomainResult.Success)
          .value
      taskUseCases.completeTask(t1.id)
      val t2 =
        (taskUseCases.createTask(TaskInput(title = "مهمة ثانية", scheduledDate = "2026-11-25"))
            as TaskDomainResult.Success)
          .value
      taskUseCases.completeTask(t2.id)
    }

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ARABIC) {
        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          TodayScreen(
            language = AppLanguage.ARABIC,
            taskRepository = container.taskRepository,
            taskUseCases = taskUseCases,
            categoryUseCases = categoryUseCases,
            localClock = clock,
            onOpenTaskDetail = {},
            onNavigateToTasks = {},
          )
        }
      }
    }

    waitUntilWithIdle {
      composeTestRule
        .onAllNodesWithTag("today_progress_percent")
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    val cardNode = composeTestRule.onNodeWithTag("today_progress_card").fetchSemanticsNode()
    assertTrue(
      "Expected RTL LayoutDirection in Arabic Light mode",
      cardNode.layoutInfo.layoutDirection == LayoutDirection.Rtl,
    )

    composeTestRule.onNodeWithTag("today_progress_percent").assertIsDisplayed().assertTextEquals("100%")
    composeTestRule
      .onNode(
        SemanticsMatcher.expectValue(
          SemanticsProperties.ProgressBarRangeInfo,
          ProgressBarRangeInfo(current = 1f, range = 0f..1f),
        )
      )
      .assertExists()

    val cardBounds = composeTestRule.onNodeWithTag("today_progress_card").getBoundsInRoot()
    val summaryBounds = composeTestRule.onNodeWithTag("today_progress_summary").getBoundsInRoot()
    val percentBounds = composeTestRule.onNodeWithTag("today_progress_percent").getBoundsInRoot()

    assertTrue(
      "Expected percentage (${percentBounds.right}) to sit strictly left of summary (${summaryBounds.left}) in RTL",
      percentBounds.right <= summaryBounds.left,
    )
    assertTrue(
      "Expected percentage bounds to remain inside card bounds: $percentBounds vs $cardBounds",
      percentBounds.left >= cardBounds.left &&
        percentBounds.right <= cardBounds.right &&
        percentBounds.top >= cardBounds.top &&
        percentBounds.bottom <= cardBounds.bottom,
    )
  }

  @Test
  fun dailyProgressCard_medallionDiscAndRingColorsMeetWcagContrastInDarkAndLight() {
    // Light mode: dark bronze medallion disc (DarkPrimaryContainer) over Light champagne card
    val lightCardStops =
      listOf(
        androidx.compose.ui.graphics.Color(0xFFFCF6E6),
        LightTertiaryContainer,
        LightPrimaryContainer,
      )
    val lightDisc = DarkPrimaryContainer
    val lightTrack = lerp(DarkPrimaryContainer, LightBorderGoldSubtle, 0.25f)
    val lightCenterText = GOLD_CHAMPAGNE

    lightCardStops.forEach { cardStop ->
      val discVsCard = wcagContrastRatio(lightDisc, cardStop)
      assertTrue("Expected Light bronze disc vs card >= 12.0:1, got $discVsCard", discVsCard >= 12.0)
    }

    val lightTextContrast = wcagContrastRatio(lightCenterText, lightDisc)
    assertTrue("Expected Light center GOLD_CHAMPAGNE vs disc >= 4.5:1, got $lightTextContrast", lightTextContrast >= 12.0)

    listOf(GOLD_CHAMPAGNE, GOLD_BRIGHT, GOLD_BASE, GOLD_DEEP).forEach { stop ->
      val arcVsDisc = wcagContrastRatio(stop, lightDisc)
      assertTrue("Expected Light arc stop vs bronze disc >= 3.0:1, got $arcVsDisc", arcVsDisc >= 3.0)
    }
    assertTrue(
      "Expected Light track to stand out from disc (>= 1.5:1) and active gold (>= 4.0:1)",
      wcagContrastRatio(lightTrack, lightDisc) >= 1.5 &&
        wcagContrastRatio(GOLD_BASE, lightTrack) >= 4.0,
    )

    // Dark mode: obsidian well (DarkSurfaceLowest) with DarkBorderGoldSubtle track & GOLD_BASE center text
    val darkWell = DarkSurfaceLowest
    val darkTrack = DarkBorderGoldSubtle
    val darkCenterText = GOLD_BASE

    val darkTextContrast = wcagContrastRatio(darkCenterText, darkWell)
    assertTrue("Expected Dark center GOLD_BASE vs obsidian well >= 9.0:1, got $darkTextContrast", darkTextContrast >= 9.0)

    listOf(GOLD_CHAMPAGNE, GOLD_BRIGHT, GOLD_BASE, GOLD_DEEP).forEach { stop ->
      val arcVsWell = wcagContrastRatio(stop, darkWell)
      assertTrue("Expected Dark arc stop vs obsidian well >= 4.5:1, got $arcVsWell", arcVsWell >= 4.5)
    }
    assertTrue(
      "Expected Dark track to stand out from well (>= 1.5:1) and active gold (>= 5.0:1)",
      wcagContrastRatio(darkTrack, darkWell) >= 1.5 &&
        wcagContrastRatio(GOLD_BASE, darkTrack) >= 5.0,
    )
  }
}
