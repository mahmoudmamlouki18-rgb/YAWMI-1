package com.example.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.preferences.AppLanguage
import com.example.core.time.GreetingPeriod
import com.example.core.time.LocalClock
import com.example.core.time.ObserveTodayTimeAndLifecycle
import com.example.core.time.formatLocalizedHeader
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.TaskStatus
import com.example.domain.category.CategoryUseCases
import com.example.domain.repository.TaskRepository
import com.example.domain.task.TaskReminderUseCases
import com.example.domain.task.TaskUseCases
import com.example.domain.task.TodayDashboardMetrics
import com.example.domain.task.TodayTaskItem
import com.example.feature.tasks.components.CategoryManagerSheet
import com.example.feature.tasks.components.CategoryTokens
import com.example.feature.tasks.components.TaskEditorSheet
import com.example.feature.tasks.components.labelRes
import com.example.feature.tasks.components.toLocalizedMessage
import com.example.ui.components.YawmiMetallicCard
import com.example.ui.components.YawmiMetallicCardStyle
import com.example.ui.components.YawmiMetallicFab
import com.example.ui.components.YawmiMetallicProgressRing
import com.example.ui.components.metallicRimBorder
import com.example.ui.theme.DarkBorderGoldSubtle
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.GOLD_INK
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LightBorderGoldSubtle
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
  language: AppLanguage,
  taskRepository: TaskRepository,
  taskUseCases: TaskUseCases,
  categoryUseCases: CategoryUseCases,
  localClock: LocalClock,
  onOpenTaskDetail: (String) -> Unit,
  onNavigateToTasks: () -> Unit,
  onShowSnackbar: (String) -> Unit = {},
  modifier: Modifier = Modifier,
  taskReminderUseCases: TaskReminderUseCases? = null,
) {
  val viewModel: TodayViewModel =
    viewModel(
      factory =
        TodayViewModelFactory(
          taskRepository = taskRepository,
          categoryUseCases = categoryUseCases,
          taskUseCases = taskUseCases,
          localClock = localClock,
        )
    )
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val semantic = LocalYawmiSemanticColors.current
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current

  ObserveTodayTimeAndLifecycle(
    onStarted = viewModel::onForegroundStarted,
    onResumed = viewModel::onForegroundResumed,
    onStopped = viewModel::onForegroundStopped,
    onSystemTimeChanged = viewModel::onSystemTimeOrZoneChanged,
  )

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is TodayUiEvent.ActionSucceeded -> onShowSnackbar(context.getString(event.messageRes))
        is TodayUiEvent.ActionFailed -> onShowSnackbar(event.error.toLocalizedMessage(context))
      }
    }
  }

  var showEditor by remember { mutableStateOf(false) }
  var showCategoryManager by remember { mutableStateOf(false) }

  if (showEditor) {
    TaskEditorSheet(
      existingTask = null,
      categories = uiState.categories,
      taskUseCases = taskUseCases,
      localClock = localClock,
      onManageCategoriesClick = { showCategoryManager = true },
      onSaved = {
        showEditor = false
        onShowSnackbar(context.getString(R.string.today_msg_task_created))
      },
      onDismiss = { showEditor = false },
      taskReminderUseCases = taskReminderUseCases,
      onPartialSaveWarning = onShowSnackbar,
    )
  }

  if (showCategoryManager) {
    CategoryManagerSheet(
      categories = uiState.categories,
      categoryUseCases = categoryUseCases,
      onDismiss = { showCategoryManager = false },
    )
  }

  val greetingText =
    when (uiState.greetingPeriod) {
      GreetingPeriod.MORNING -> stringResource(R.string.greeting_morning)
      GreetingPeriod.AFTERNOON -> stringResource(R.string.greeting_afternoon)
      GreetingPeriod.EVENING -> stringResource(R.string.greeting_evening)
    }

  val screenBackgroundColor =
    if (palette.isDark) Color(0xFF0D0B08) else MaterialTheme.colorScheme.background

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(screenBackgroundColor)
        .todayAmbientBackdrop(isDark = palette.isDark, layoutDirection = layoutDirection)
        .testTag("screen_today")
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("today_scroll_list"),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item(key = "today_header") {
        Column(
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          TodayLiveStatusPill(isDark = palette.isDark)
          Text(
            text = uiState.todayDate.formatLocalizedHeader(language),
            style = MaterialTheme.typography.labelLarge,
            color = if (palette.isDark) Color(0xFFCFC8B8) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("today_date_label"),
          )
          Text(
            text = greetingText,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("today_greeting_label"),
          )
          Text(
            text = stringResource(R.string.today_summary_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = if (palette.isDark) Color(0xFFD8D2C5) else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "today_progress") {
        DailyProgressCard(
          metrics = uiState.metrics,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("today_progress_card"),
        )
      }

      item(key = "today_metrics") {
        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricChipCard(
            icon = Icons.Outlined.CalendarMonth,
            label = stringResource(R.string.metric_total),
            value = uiState.metrics.totalCount.toString(),
            accentColor = MaterialTheme.colorScheme.onSurface,
            cardTag = "today_metric_total",
            valueTag = "today_metric_total_value",
            modifier = Modifier.weight(1f),
          )
          MetricChipCard(
            icon = Icons.Outlined.CheckCircle,
            label = stringResource(R.string.metric_completed),
            value = uiState.metrics.completedCount.toString(),
            accentColor = semantic.success,
            cardTag = "today_metric_completed",
            valueTag = "today_metric_completed_value",
            modifier = Modifier.weight(1f),
          )
          MetricChipCard(
            icon = Icons.Outlined.Schedule,
            label = stringResource(R.string.metric_remaining),
            value = uiState.metrics.remainingCount.toString(),
            accentColor = MaterialTheme.colorScheme.primary,
            cardTag = "today_metric_remaining",
            valueTag = "today_metric_remaining_value",
            modifier = Modifier.weight(1f),
          )
          MetricChipCard(
            icon = Icons.Outlined.ErrorOutline,
            label = stringResource(R.string.metric_overdue),
            value = uiState.metrics.overdueCount.toString(),
            accentColor = semantic.overdue,
            cardTag = "today_metric_overdue",
            valueTag = "today_metric_overdue_value",
            modifier = Modifier.weight(1f),
          )
        }
      }

      item(key = "today_priorities") {
        ImportantPrioritiesSectionCard(
          items = uiState.priorityItems,
          todayDate = uiState.todayDate,
          onTaskClick = onOpenTaskDetail,
          onToggleComplete = viewModel::toggleTaskCompletion,
          onViewAllClick = onNavigateToTasks,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("today_priorities_card"),
        )
      }

      item(key = "today_upcoming") {
        UpcomingScheduleSectionCard(
          scheduleItems = uiState.scheduleItems,
          unscheduledItems = uiState.unscheduledItems,
          todayDate = uiState.todayDate,
          onTaskClick = onOpenTaskDetail,
          onToggleComplete = viewModel::toggleTaskCompletion,
          onViewAllClick = onNavigateToTasks,
          modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp).testTag("today_upcoming_card"),
        )
      }
    }

    Box(
      modifier =
        Modifier
          .align(Alignment.BottomEnd)
          .padding(horizontal = 20.dp, vertical = 18.dp)
          .drawBehind {
            val glowColor = if (palette.isDark) GOLD_BRIGHT.copy(alpha = 0.28f) else GOLD_BASE.copy(alpha = 0.22f)
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors = listOf(glowColor, Color.Transparent),
                  center = center,
                  radius = size.minDimension * 0.72f,
                ),
              radius = size.minDimension * 0.72f,
              center = center,
            )
          }
    ) {
      YawmiMetallicFab(
        onClick = { showEditor = true },
        shape = CircleShape,
        contentDescription = stringResource(R.string.fab_quick_add_desc),
        modifier = Modifier.size(58.dp).testTag("fab_quick_add"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = null,
          modifier = Modifier.size(28.dp),
        )
      }
    }
  }
}

@Composable
private fun TodayLiveStatusPill(isDark: Boolean) {
  val pillColor = if (isDark) Color(0xFF231B0B) else MaterialTheme.colorScheme.primaryContainer
  val iconTint = if (isDark) GOLD_CHAMPAGNE else MaterialTheme.colorScheme.primary
  val textTint = if (isDark) GOLD_CHAMPAGNE else MaterialTheme.colorScheme.onPrimaryContainer

  Surface(
    color = pillColor,
    shape = CircleShape,
    modifier = Modifier.metallicRimBorder(shape = CircleShape, width = 1.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.WbSunny,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = stringResource(R.string.today_live_badge),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = textTint,
        modifier = Modifier.testTag("today_live_badge"),
      )
    }
  }
}

@Composable
private fun DailyProgressCard(
  metrics: TodayDashboardMetrics,
  modifier: Modifier = Modifier,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val sanitizedRatio =
    remember(metrics.completionRatio) {
      if (metrics.completionRatio.isNaN()) {
        0f
      } else {
        metrics.completionRatio.coerceIn(0f, 1f)
      }
    }
  val percentInt = (sanitizedRatio * 100f).toInt()
  val ringDiscColor = if (palette.isDark) Color(0xFF0C0C0C) else DarkPrimaryContainer
  val ringTrackColor =
    if (palette.isDark) {
      DarkBorderGoldSubtle
    } else {
      lerp(DarkPrimaryContainer, LightBorderGoldSubtle, 0.25f)
    }
  val ringPercentColor = GOLD_CHAMPAGNE
  val progressTitle = stringResource(R.string.today_progress_title)
  val cardShape = RoundedCornerShape(18.dp)

  YawmiMetallicCard(
    modifier = modifier,
    style = YawmiMetallicCardStyle.GOLD_ACCENTED,
    shape = cardShape,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(cardShape)
          .drawWithCache {
            val isRtl = layoutDirection == LayoutDirection.Rtl
            val width = size.width.coerceAtLeast(1f)
            val height = size.height.coerceAtLeast(1f)
            val cornerRadiusPx = 18.dp.toPx()
            val ringCenterX = if (isRtl) width * 0.19f else width * 0.81f
            val textSideStartX = if (isRtl) width else 0f
            val ringSideEndX = if (isRtl) 0f else width

            val cardClipPath =
              Path().apply {
                addRoundRect(
                  RoundRect(
                    left = 0f,
                    top = 0f,
                    right = width,
                    bottom = height,
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                  )
                )
              }

            // 1. Background-independent, fully opaque (alpha = 1.0f) 6-stop 24k metallic gold base:
            // Deep gold shadow (#7B5412) -> Antique gold (#9E6F1A) -> Rich gold (#C9982C) ->
            // Bright polished gold (#F0C64C) -> Champagne highlight (#F7E292) -> Deep gold (#8F6216)
            val foilBaseBrush =
              Brush.linearGradient(
                0.00f to Color(0xFF7B5412),
                0.15f to Color(0xFF9E6F1A),
                0.34f to Color(0xFFC9982C),
                0.56f to Color(0xFFF0C64C),
                0.76f to Color(0xFFF7E292),
                1.00f to Color(0xFF8F6216),
                start = Offset(ringSideEndX, height * 0.90f),
                end = Offset(textSideStartX, height * 0.05f),
              )

            // 2. Separate directional reflection pool behind medallion side (controlled alpha, never washes out base)
            val medallionSweepGlow =
              Brush.radialGradient(
                0.00f to Color(0xFFFFF4C8).copy(alpha = if (palette.isDark) 0.28f else 0.20f),
                0.42f to Color(0xFFF0C64C).copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                0.78f to Color(0xFFC9982C).copy(alpha = if (palette.isDark) 0.08f else 0.06f),
                1.00f to Color.Transparent,
                center = Offset(ringCenterX + (if (isRtl) width * 0.08f else -width * 0.08f), height * 0.28f),
                radius = width * 0.54f,
              )

            // 3. Sculpted curved upper specular sheen plane
            val topRibbonPath =
              Path().apply {
                if (isRtl) {
                  moveTo(0f, 0f)
                  lineTo(width * 0.78f, 0f)
                  cubicTo(
                    width * 0.54f,
                    height * 0.12f,
                    width * 0.36f,
                    height * 0.46f,
                    0f,
                    height * 0.44f,
                  )
                  close()
                } else {
                  moveTo(width, 0f)
                  lineTo(width * 0.22f, 0f)
                  cubicTo(
                    width * 0.46f,
                    height * 0.12f,
                    width * 0.64f,
                    height * 0.46f,
                    width,
                    height * 0.44f,
                  )
                  close()
                }
              }
            val topRibbonBrush =
              Brush.linearGradient(
                0.00f to Color(0xFFFFF4C4).copy(alpha = if (palette.isDark) 0.20f else 0.15f),
                0.55f to GOLD_BRIGHT.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
                1.00f to Color.Transparent,
                start = Offset(ringCenterX, 0f),
                end = Offset(width * 0.5f, height * 0.48f),
              )

            // 4. Lower sculptural fold ribbon with warm antique-gold crease + champagne crest (no muddy black-brown)
            val foldShadowPath =
              Path().apply {
                if (isRtl) {
                  moveTo(0f, height * 0.70f)
                  cubicTo(
                    width * 0.30f,
                    height * 0.88f,
                    width * 0.66f,
                    height * 0.42f,
                    width,
                    height * 0.82f,
                  )
                  lineTo(width, height)
                  lineTo(0f, height)
                  close()
                } else {
                  moveTo(width, height * 0.70f)
                  cubicTo(
                    width * 0.70f,
                    height * 0.88f,
                    width * 0.34f,
                    height * 0.42f,
                    0f,
                    height * 0.82f,
                  )
                  lineTo(0f, height)
                  lineTo(width, height)
                  close()
                }
              }
            val foldCrestPath =
              Path().apply {
                if (isRtl) {
                  moveTo(width * 0.24f, height)
                  cubicTo(
                    width * 0.52f,
                    height * 0.74f,
                    width * 0.78f,
                    height * 0.76f,
                    width,
                    height * 0.66f,
                  )
                  lineTo(width, height)
                  close()
                } else {
                  moveTo(width * 0.76f, height)
                  cubicTo(
                    width * 0.48f,
                    height * 0.74f,
                    width * 0.22f,
                    height * 0.76f,
                    0f,
                    height * 0.66f,
                  )
                  lineTo(0f, height)
                  close()
                }
              }
            val foldCrestLinePath =
              Path().apply {
                if (isRtl) {
                  moveTo(width * 0.22f, height)
                  cubicTo(
                    width * 0.52f,
                    height * 0.74f,
                    width * 0.78f,
                    height * 0.76f,
                    width,
                    height * 0.66f,
                  )
                } else {
                  moveTo(width * 0.78f, height)
                  cubicTo(
                    width * 0.48f,
                    height * 0.74f,
                    width * 0.22f,
                    height * 0.76f,
                    0f,
                    height * 0.66f,
                  )
                }
              }
            val foldShadowBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0xFF7B5412).copy(alpha = if (palette.isDark) 0.24f else 0.18f),
                    Color(0xFF9E6F1A).copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                  ),
                startY = height * 0.56f,
                endY = height,
              )
            val foldCrestBrush =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.45f to Color(0xFFF0C64C).copy(alpha = if (palette.isDark) 0.26f else 0.20f),
                1.00f to Color(0xFFFFF3BE).copy(alpha = if (palette.isDark) 0.34f else 0.26f),
                start = Offset(width * 0.35f, height),
                end = Offset(textSideStartX, height * 0.64f),
              )
            val foldCrestStrokeBrush =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.42f to GOLD_BRIGHT.copy(alpha = if (palette.isDark) 0.42f else 0.34f),
                0.85f to Color(0xFFFFF8D8).copy(alpha = if (palette.isDark) 0.64f else 0.50f),
                1.00f to Color.Transparent,
                start = Offset(width * 0.25f, height),
                end = Offset(textSideStartX, height * 0.65f),
              )

            // 5. Sharp diagonal reflective streaks + subtle antique-gold relief shadow
            val streakColor = Color(0xFFFFF5CC)
            val streakShadowColor = Color(0xFF7B5412)
            val streakStart1 =
              Offset(if (isRtl) width * 0.08f else width * 0.92f, height * 0.18f)
            val streakEnd1 =
              Offset(if (isRtl) width * 0.46f else width * 0.54f, height * 0.02f)
            val streakBrush1 =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.30f to streakColor.copy(alpha = if (palette.isDark) 0.36f else 0.28f),
                0.65f to streakColor.copy(alpha = if (palette.isDark) 0.56f else 0.42f),
                1.00f to Color.Transparent,
                start = streakStart1,
                end = streakEnd1,
              )

            val streakStart2 =
              Offset(if (isRtl) width * 0.14f else width * 0.86f, height * 0.82f)
            val streakEnd2 =
              Offset(if (isRtl) width * 0.58f else width * 0.42f, height * 0.14f)
            val streakBrush2 =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.40f to streakColor.copy(alpha = if (palette.isDark) 0.20f else 0.15f),
                0.70f to GOLD_CHAMPAGNE.copy(alpha = if (palette.isDark) 0.30f else 0.22f),
                1.00f to Color.Transparent,
                start = streakStart2,
                end = streakEnd2,
              )

            val streakStart3 =
              Offset(if (isRtl) width * 0.54f else width * 0.46f, height * 0.96f)
            val streakEnd3 =
              Offset(if (isRtl) width * 0.96f else width * 0.04f, height * 0.44f)
            val streakBrush3 =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.45f to streakColor.copy(alpha = if (palette.isDark) 0.18f else 0.14f),
                0.80f to streakColor.copy(alpha = if (palette.isDark) 0.38f else 0.28f),
                1.00f to Color.Transparent,
                start = streakStart3,
                end = streakEnd3,
              )

            // 6. Opaque multi-layered beveled metallic edges (alpha = 1.0f on outer & primary rims prevents bleed-through)
            val outerDropLipBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0xFF9E6F1A),
                    Color(0xFF63410B),
                  ),
                startY = 0f,
                endY = height,
              )
            val primaryRimBrush =
              Brush.linearGradient(
                0.00f to Color(0xFFFFF4C2),
                0.24f to Color(0xFFF0C64C),
                0.52f to Color(0xFF8F6216),
                0.78f to Color(0xFFC9982C),
                1.00f to Color(0xFFF7E292),
                start = Offset(ringSideEndX, 0f),
                end = Offset(textSideStartX, height),
              )
            val innerHighlightBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0xFFFFF7D4).copy(alpha = if (palette.isDark) 0.48f else 0.36f),
                    GOLD_CHAMPAGNE.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
                    Color.Transparent,
                  ),
                startY = 0f,
                endY = height * 0.55f,
              )
            val innerShadowBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Transparent,
                    Color(0xFF7B5412).copy(alpha = if (palette.isDark) 0.48f else 0.36f),
                  ),
                startY = height * 0.55f,
                endY = height,
              )

            val insetPx = 1.4.dp.toPx()
            val innerCornerPx = (cornerRadiusPx - insetPx).coerceAtLeast(1f)
            val innerBevelRect =
              RoundRect(
                left = insetPx,
                top = insetPx,
                right = (width - insetPx).coerceAtLeast(insetPx + 1f),
                bottom = (height - insetPx).coerceAtLeast(insetPx + 1f),
                cornerRadius = CornerRadius(innerCornerPx, innerCornerPx),
              )
            val innerBevelPath = Path().apply { addRoundRect(innerBevelRect) }

            val outerLipStroke = Stroke(width = 2.4.dp.toPx())
            val primaryRimStroke = Stroke(width = 1.5.dp.toPx())
            val innerBevelStroke = Stroke(width = 0.8.dp.toPx())
            val streakWidth1 = 1.4.dp.toPx()
            val streakWidth2 = 1.0.dp.toPx()
            val foldCrestStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)

            // 7. Controlled corner specular glints (pinpoint highlights, no diffused fog)
            val topCornerGlintCenter =
              Offset(if (isRtl) 8.dp.toPx() else width - 8.dp.toPx(), 6.dp.toPx())
            val bottomCornerGlintCenter =
              Offset(if (isRtl) width - 10.dp.toPx() else 10.dp.toPx(), height - 6.dp.toPx())
            val secondaryTopGlintCenter =
              Offset(if (isRtl) width - 12.dp.toPx() else 12.dp.toPx(), 5.dp.toPx())
            val glintRadiusLg = 14.dp.toPx()
            val glintRadiusSm = 10.dp.toPx()
            val glintColorCore = Color(0xFFFFFDF0)

            onDrawBehind {
              clipPath(cardClipPath) {
                // Opaque 24k metallic gold base (blocks all underlying background bleed-through)
                drawRect(brush = foilBaseBrush)

                // Separate directional reflection and sculpted sheen overlays
                drawRect(brush = medallionSweepGlow)
                drawPath(path = topRibbonPath, brush = topRibbonBrush)
                drawPath(path = foldShadowPath, brush = foldShadowBrush)
                drawPath(path = foldCrestPath, brush = foldCrestBrush)
                drawPath(path = foldCrestLinePath, brush = foldCrestStrokeBrush, style = foldCrestStroke)

                // Subtle antique-gold companion edge relief next to bright specular streaks
                drawLine(
                  color = streakShadowColor.copy(alpha = if (palette.isDark) 0.28f else 0.22f),
                  start = streakStart1 + Offset(0f, 1.8.dp.toPx()),
                  end = streakEnd1 + Offset(0f, 1.8.dp.toPx()),
                  strokeWidth = streakWidth2,
                )
                drawLine(
                  brush = streakBrush1,
                  start = streakStart1,
                  end = streakEnd1,
                  strokeWidth = streakWidth1,
                  cap = StrokeCap.Round,
                )
                drawLine(
                  brush = streakBrush2,
                  start = streakStart2,
                  end = streakEnd2,
                  strokeWidth = streakWidth2,
                  cap = StrokeCap.Round,
                )
                drawLine(
                  brush = streakBrush3,
                  start = streakStart3,
                  end = streakEnd3,
                  strokeWidth = streakWidth2,
                  cap = StrokeCap.Round,
                )

                // Beveled inner rim layers
                drawPath(path = innerBevelPath, brush = innerShadowBrush, style = innerBevelStroke)
                drawPath(path = innerBevelPath, brush = innerHighlightBrush, style = innerBevelStroke)
              }

              // Opaque outer chamfer + opaque metallic frame + pinpoint corner specular glints
              drawPath(path = cardClipPath, brush = outerDropLipBrush, style = outerLipStroke)
              drawPath(path = cardClipPath, brush = primaryRimBrush, style = primaryRimStroke)

              drawPinpointGlint(
                center = topCornerGlintCenter,
                radius = glintRadiusLg,
                coreColor = glintColorCore,
                intensity = if (palette.isDark) 0.84f else 0.68f,
                crossArmPx = 5.dp.toPx(),
              )
              drawPinpointGlint(
                center = bottomCornerGlintCenter,
                radius = glintRadiusSm,
                coreColor = glintColorCore,
                intensity = if (palette.isDark) 0.70f else 0.56f,
                crossArmPx = 3.5.dp.toPx(),
              )
              drawPinpointGlint(
                center = secondaryTopGlintCenter,
                radius = glintRadiusSm,
                coreColor = glintColorCore,
                intensity = if (palette.isDark) 0.58f else 0.48f,
                crossArmPx = 0f,
              )
            }
          }
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = progressTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = GOLD_INK,
          )
          Text(
            text =
              if (metrics.totalCount == 0) {
                stringResource(R.string.today_progress_empty)
              } else {
                stringResource(R.string.today_progress_summary, metrics.completedCount, metrics.totalCount)
              },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF2A1E08),
            modifier = Modifier.testTag("today_progress_summary"),
          )
        }

        Box(
          modifier =
            Modifier
              .padding(horizontal = 12.dp)
              .width(1.dp)
              .height(54.dp)
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      Color(0xFF7B5412).copy(alpha = 0.55f),
                      Color.Transparent,
                    )
                )
              )
        )

        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .drawWithCache {
                val outerRadius = (size.minDimension / 2f).coerceAtLeast(1f)
                val medallionCenter = Offset(size.width / 2f, size.height / 2f)
                val contactShadowBrush =
                  Brush.radialGradient(
                    0.78f to Color.Transparent,
                    0.88f to Color(0xFF0A0602).copy(alpha = if (palette.isDark) 0.72f else 0.28f),
                    1.00f to Color.Transparent,
                    center = medallionCenter,
                    radius = outerRadius * 1.18f,
                  )
                val discWellBrush =
                  if (palette.isDark) {
                    Brush.radialGradient(
                      0.00f to Color(0xFF0A0805),
                      0.68f to ringDiscColor,
                      0.92f to Color(0xFF1F180B),
                      1.00f to Color(0xFF33240C),
                      center = medallionCenter,
                      radius = outerRadius,
                    )
                  } else {
                    Brush.radialGradient(
                      0.00f to Color(0xFF231C0D),
                      0.78f to ringDiscColor,
                      1.00f to Color(0xFF3C3017),
                      center = medallionCenter,
                      radius = outerRadius,
                    )
                  }
                val bezelRimBrush =
                  Brush.sweepGradient(
                    0.00f to GOLD_BASE,
                    0.14f to Color(0xFF5D4112),
                    0.28f to GOLD_BRIGHT,
                    0.42f to Color(0xFFFFF6CA),
                    0.56f to GOLD_DEEP,
                    0.72f to Color(0xFF47300A),
                    0.86f to GOLD_CHAMPAGNE,
                    1.00f to GOLD_BASE,
                    center = medallionCenter,
                  )
                val innerBevelBrush =
                  Brush.verticalGradient(
                    colors =
                      listOf(
                        Color(0xFF070502).copy(alpha = 0.75f),
                        Color.Transparent,
                        Color(0xFFFFF4C8).copy(alpha = if (palette.isDark) 0.25f else 0.18f),
                      ),
                    startY = medallionCenter.y - outerRadius,
                    endY = medallionCenter.y + outerRadius,
                  )
                val bezelStroke = Stroke(width = 1.9.dp.toPx())
                val innerStroke = Stroke(width = 0.9.dp.toPx())
                val topMedallionGlint =
                  Offset(medallionCenter.x - outerRadius * 0.28f, medallionCenter.y - outerRadius * 0.94f)
                val glintRadius = 8.dp.toPx()

                onDrawBehind {
                  drawCircle(
                    brush = contactShadowBrush,
                    radius = outerRadius * 1.18f,
                    center = center,
                  )
                  drawCircle(
                    brush = discWellBrush,
                    radius = outerRadius,
                    center = center,
                  )
                  drawCircle(
                    brush = innerBevelBrush,
                    radius = (outerRadius - 2.dp.toPx()).coerceAtLeast(1f),
                    center = center,
                    style = innerStroke,
                  )
                  drawCircle(
                    brush = bezelRimBrush,
                    radius = (outerRadius - 0.95.dp.toPx()).coerceAtLeast(1f),
                    center = center,
                    style = bezelStroke,
                  )
                  drawPinpointGlint(
                    center = topMedallionGlint,
                    radius = glintRadius,
                    coreColor = Color(0xFFFFFDF0),
                    intensity = if (palette.isDark) 0.85f else 0.65f,
                    crossArmPx = 3.5.dp.toPx(),
                  )
                }
              }
              .padding(5.dp),
        ) {
          YawmiMetallicProgressRing(
            progress = metrics.completionRatio,
            size = 74.dp,
            strokeWidth = 8.dp,
            showPercentage = false,
            trackColor = ringTrackColor,
            contentDescription = "$progressTitle: $percentInt%",
            content = {},
          )
          Box(
            modifier =
              Modifier
                .size(74.dp)
                .drawWithCache {
                  val minDim = size.minDimension.coerceAtLeast(1f)
                  val ringCenter = Offset(size.width / 2f, size.height / 2f)
                  val strokePx = 8.dp.toPx().coerceIn(2f, minDim * 0.35f)
                  val arcDiameter = (minDim - strokePx).coerceAtLeast(1f)
                  val arcTopLeft =
                    Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
                  val arcSize = Size(arcDiameter, arcDiameter)
                  val sweepAngle = (sanitizedRatio * 360f).coerceIn(0f, 360f)
                  val cap = if (sanitizedRatio >= 1f) StrokeCap.Butt else StrokeCap.Round

                  val outerChamferStroke =
                    Stroke(
                      width = (strokePx + 1.4.dp.toPx()).coerceAtMost(minDim * 0.42f),
                      cap = cap,
                    )
                  val bodyStroke = Stroke(width = strokePx, cap = cap)
                  val specularFilamentStroke =
                    Stroke(width = (strokePx * 0.28f).coerceAtLeast(1.2.dp.toPx()), cap = cap)
                  val innerShadowLipDiameter = (arcDiameter - strokePx * 0.72f).coerceAtLeast(1f)
                  val innerShadowLipTopLeft =
                    Offset(
                      (size.width - innerShadowLipDiameter) / 2f,
                      (size.height - innerShadowLipDiameter) / 2f,
                    )
                  val innerShadowLipSize = Size(innerShadowLipDiameter, innerShadowLipDiameter)
                  val innerShadowLipStroke = Stroke(width = 0.9.dp.toPx(), cap = cap)

                  val outerChamferBrush =
                    Brush.verticalGradient(
                      colors =
                        listOf(
                          Color(0xFF563B0E).copy(alpha = 0.78f),
                          Color(0xFF281A05).copy(alpha = 0.92f),
                        ),
                      startY = arcTopLeft.y,
                      endY = arcTopLeft.y + arcSize.height,
                    )
                  val cylindricalSweepGoldBrush =
                    Brush.sweepGradient(
                      0.00f to Color(0xFF8C6218),
                      0.11f to GOLD_BRIGHT,
                      0.19f to Color(0xFFFFF5C6),
                      0.29f to GOLD_BASE,
                      0.43f to Color(0xFF5E3F0E),
                      0.56f to GOLD_DEEP,
                      0.68f to Color(0xFFFFF6CE),
                      0.78f to GOLD_BRIGHT,
                      0.89f to Color(0xFF6B4811),
                      1.00f to Color(0xFF8C6218),
                      center = ringCenter,
                    )
                  val specularRidgeBrush =
                    Brush.sweepGradient(
                      0.00f to Color.Transparent,
                      0.14f to GOLD_CHAMPAGNE.copy(alpha = 0.55f),
                      0.21f to Color(0xFFFFFBE5).copy(alpha = 0.92f),
                      0.29f to Color.Transparent,
                      0.62f to Color.Transparent,
                      0.69f to Color(0xFFFFFAE0).copy(alpha = 0.96f),
                      0.77f to GOLD_CHAMPAGNE.copy(alpha = 0.60f),
                      0.85f to Color.Transparent,
                      1.00f to Color.Transparent,
                      center = ringCenter,
                    )
                  val ringCrestGlintCenter =
                    Offset(ringCenter.x - arcDiameter * 0.18f, arcTopLeft.y)
                  val ringGlintRadius = 7.dp.toPx()

                  onDrawBehind {
                    if (sanitizedRatio > 0f) {
                      drawArc(
                        brush = outerChamferBrush,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = outerChamferStroke,
                      )
                      drawArc(
                        brush = cylindricalSweepGoldBrush,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = bodyStroke,
                      )
                      drawArc(
                        brush = specularRidgeBrush,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = specularFilamentStroke,
                      )
                      drawArc(
                        color = Color(0xFF2B1C05).copy(alpha = 0.65f),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = innerShadowLipTopLeft,
                        size = innerShadowLipSize,
                        style = innerShadowLipStroke,
                      )
                      if (sanitizedRatio >= 0.88f) {
                        drawPinpointGlint(
                          center = ringCrestGlintCenter,
                          radius = ringGlintRadius,
                          coreColor = Color(0xFFFFFDF2),
                          intensity = if (palette.isDark) 0.92f else 0.78f,
                          crossArmPx = 3.2.dp.toPx(),
                        )
                      }
                    }
                  }
                }
          )
          Text(
            text = "$percentInt%",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = ringPercentColor,
            maxLines = 1,
            modifier = Modifier.testTag("today_progress_percent"),
          )
        }
      }
    }
  }
}

private fun DrawScope.drawPinpointGlint(
  center: Offset,
  radius: Float,
  coreColor: Color,
  intensity: Float,
  crossArmPx: Float,
) {
  val clamped = intensity.coerceIn(0f, 1f)
  drawCircle(
    brush =
      Brush.radialGradient(
        0.00f to coreColor.copy(alpha = clamped),
        0.24f to GOLD_CHAMPAGNE.copy(alpha = 0.72f * clamped),
        0.58f to GOLD_BRIGHT.copy(alpha = 0.24f * clamped),
        1.00f to Color.Transparent,
        center = center,
        radius = radius,
      ),
    radius = radius,
    center = center,
  )
  if (crossArmPx > 0.5f) {
    val lineStroke = 1.dp.toPx()
    drawLine(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent, coreColor.copy(alpha = 0.85f * clamped), Color.Transparent),
          startX = center.x - crossArmPx,
          endX = center.x + crossArmPx,
        ),
      start = Offset(center.x - crossArmPx, center.y),
      end = Offset(center.x + crossArmPx, center.y),
      strokeWidth = lineStroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, coreColor.copy(alpha = 0.85f * clamped), Color.Transparent),
          startY = center.y - crossArmPx,
          endY = center.y + crossArmPx,
        ),
      start = Offset(center.x, center.y - crossArmPx),
      end = Offset(center.x, center.y + crossArmPx),
      strokeWidth = lineStroke,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
private fun MetricChipCard(
  icon: ImageVector,
  label: String,
  value: String,
  accentColor: Color,
  cardTag: String,
  valueTag: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val shape = RoundedCornerShape(14.dp)

  Surface(
    modifier = modifier.testTag(cardTag),
    shape = shape,
    color = Color.Transparent,
    shadowElevation = if (palette.isDark) 3.dp else 2.dp,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(shape)
          .drawWithCache {
            val width = size.width.coerceAtLeast(1f)
            val height = size.height.coerceAtLeast(1f)
            val isRtl = layoutDirection == LayoutDirection.Rtl
            val startX = if (isRtl) width else 0f
            val endX = if (isRtl) 0f else width
            val cornerRadiusPx = 14.dp.toPx()

            val cardClipPath =
              Path().apply {
                addRoundRect(
                  RoundRect(
                    left = 0f,
                    top = 0f,
                    right = width,
                    bottom = height,
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                  )
                )
              }

            // 1. Opaque warm obsidian (Dark) / warm ivory (Light) base gradient (alpha = 1.0f)
            val baseBrush =
              if (palette.isDark) {
                Brush.linearGradient(
                  0.00f to Color(0xFF1F190F),
                  0.42f to Color(0xFF15120B),
                  0.78f to Color(0xFF0E0C08),
                  1.00f to Color(0xFF19140C),
                  start = Offset(startX, 0f),
                  end = Offset(endX, height),
                )
              } else {
                Brush.linearGradient(
                  0.00f to Color(0xFFFCF8EE),
                  0.45f to Color(0xFFF6EFE0),
                  0.82f to Color(0xFFEEE6D4),
                  1.00f to Color(0xFFF8F3E7),
                  start = Offset(startX, 0f),
                  end = Offset(endX, height),
                )
              }

            // 2. Soft corner radial sheen + delicate diagonal metallic gleam
            val cornerGlowCenter =
              Offset(if (isRtl) width * 0.16f else width * 0.84f, height * 0.18f)
            val cornerGlowAlpha = if (palette.isDark) 0.12f else 0.15f
            val cornerGlowBrush =
              Brush.radialGradient(
                0.00f to GOLD_BRIGHT.copy(alpha = cornerGlowAlpha),
                0.50f to GOLD_BASE.copy(alpha = cornerGlowAlpha * 0.45f),
                1.00f to Color.Transparent,
                center = cornerGlowCenter,
                radius = width * 0.72f,
              )

            val streakStart = Offset(lerpFloat(startX, endX, 0.25f), 0f)
            val streakEnd = Offset(endX, height * 0.55f)
            val streakAlpha = if (palette.isDark) 0.16f else 0.14f
            val streakBrush =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.48f to Color(0xFFFFF5CC).copy(alpha = streakAlpha),
                0.82f to GOLD_CHAMPAGNE.copy(alpha = streakAlpha * 0.75f),
                1.00f to Color.Transparent,
                start = streakStart,
                end = streakEnd,
              )

            // 3. Multi-layered shiny metallic gold border + inner specular bevel
            val outerChamferBrush =
              Brush.verticalGradient(
                colors =
                  if (palette.isDark) {
                    listOf(Color(0xFF8C6218), Color(0xFF47300A))
                  } else {
                    listOf(Color(0xFFB58628), Color(0xFF704D12))
                  },
                startY = 0f,
                endY = height,
              )
            val primaryRimBrush =
              Brush.linearGradient(
                0.00f to Color(0xFFFFF5C4),
                0.24f to Color(0xFFEBC14A),
                0.52f to Color(0xFF936617),
                0.78f to Color(0xFFCE9E30),
                1.00f to Color(0xFFF4DC86),
                start = Offset(startX, 0f),
                end = Offset(endX, height),
              )

            val insetPx = 1.dp.toPx()
            val innerCornerPx = (cornerRadiusPx - insetPx).coerceAtLeast(1f)
            val innerBevelPath =
              Path().apply {
                addRoundRect(
                  RoundRect(
                    left = insetPx,
                    top = insetPx,
                    right = (width - insetPx).coerceAtLeast(insetPx + 1f),
                    bottom = (height - insetPx).coerceAtLeast(insetPx + 1f),
                    cornerRadius = CornerRadius(innerCornerPx, innerCornerPx),
                  )
                )
              }
            val innerHighlightBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0xFFFFF7D4).copy(alpha = if (palette.isDark) 0.34f else 0.40f),
                    GOLD_CHAMPAGNE.copy(alpha = 0.08f),
                    Color.Transparent,
                  ),
                startY = 0f,
                endY = height * 0.50f,
              )

            val outerLipStroke = Stroke(width = 1.7.dp.toPx())
            val primaryRimStroke = Stroke(width = (if (palette.isDark) 1.25.dp else 1.15.dp).toPx())
            val innerBevelStroke = Stroke(width = 0.7.dp.toPx())

            // 4. Pinpoint corner glint on top-trailing (LTR) / top-leading (RTL) corner
            val cornerGlintCenter =
              Offset(if (isRtl) 8.dp.toPx() else width - 8.dp.toPx(), 3.5.dp.toPx())

            onDrawBehind {
              clipPath(cardClipPath) {
                drawRect(brush = baseBrush)
                drawRect(brush = cornerGlowBrush)
                drawLine(
                  brush = streakBrush,
                  start = streakStart,
                  end = streakEnd,
                  strokeWidth = 0.9.dp.toPx(),
                  cap = StrokeCap.Round,
                )
                drawPath(
                  path = innerBevelPath,
                  brush = innerHighlightBrush,
                  style = innerBevelStroke,
                )
              }

              drawPath(path = cardClipPath, brush = outerChamferBrush, style = outerLipStroke)
              drawPath(path = cardClipPath, brush = primaryRimBrush, style = primaryRimStroke)

              drawPinpointGlint(
                center = cornerGlintCenter,
                radius = 8.5.dp.toPx(),
                coreColor = Color(0xFFFFFDF0),
                intensity = if (palette.isDark) 0.56f else 0.42f,
                crossArmPx = 2.8.dp.toPx(),
              )
            }
          }
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .size(26.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = if (palette.isDark) 0.14f else 0.12f))
              .border(
                width = 0.75.dp,
                color = accentColor.copy(alpha = if (palette.isDark) 0.36f else 0.28f),
                shape = CircleShape,
              ),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(15.dp),
          )
        }

        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = value,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          color = accentColor,
          maxLines = 1,
          modifier = Modifier.testTag(valueTag),
        )
      }
    }
  }
}

private enum class YawmiSectionMetallicTier {
  PRIORITY,
  SCHEDULE,
}

@Composable
private fun YawmiMetallicSectionCard(
  tier: YawmiSectionMetallicTier,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val cardShape = RoundedCornerShape(18.dp)
  val isPriority = tier == YawmiSectionMetallicTier.PRIORITY
  val elevation =
    if (palette.isDark) {
      if (isPriority) 5.dp else 3.dp
    } else {
      if (isPriority) 3.dp else 2.dp
    }

  Surface(
    modifier = modifier,
    shape = cardShape,
    color = Color.Transparent,
    shadowElevation = elevation,
  ) {
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(cardShape)
          .drawWithCache {
            val width = size.width.coerceAtLeast(1f)
            val height = size.height.coerceAtLeast(1f)
            val isRtl = layoutDirection == LayoutDirection.Rtl
            val startX = if (isRtl) width else 0f
            val endX = if (isRtl) 0f else width
            val cornerRadiusPx = 18.dp.toPx()

            val cardClipPath =
              Path().apply {
                addRoundRect(
                  RoundRect(
                    left = 0f,
                    top = 0f,
                    right = width,
                    bottom = height,
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                  )
                )
              }

            // 1. Opaque base surface (alpha = 1.0f) tuned so shiny gold borders & accents pop clearly,
            // stepped down by tier below DailyProgressCard.
            val baseBrush =
              if (palette.isDark) {
                if (isPriority) {
                  Brush.linearGradient(
                    0.00f to Color(0xFF231B0F),
                    0.35f to Color(0xFF18130B),
                    0.72f to Color(0xFF110D08),
                    1.00f to Color(0xFF1C160B),
                    start = Offset(startX, 0f),
                    end = Offset(endX, height),
                  )
                } else {
                  Brush.linearGradient(
                    0.00f to Color(0xFF1A150E),
                    0.38f to Color(0xFF13100B),
                    0.75f to Color(0xFF0D0B08),
                    1.00f to Color(0xFF15120C),
                    start = Offset(startX, 0f),
                    end = Offset(endX, height),
                  )
                }
              } else {
                if (isPriority) {
                  Brush.linearGradient(
                    0.00f to Color(0xFFFCF7EB),
                    0.42f to Color(0xFFF5ECD7),
                    0.78f to Color(0xFFEDE2C7),
                    1.00f to Color(0xFFF7F0DF),
                    start = Offset(startX, 0f),
                    end = Offset(endX, height),
                  )
                } else {
                  Brush.linearGradient(
                    0.00f to Color(0xFFFCF9F2),
                    0.45f to Color(0xFFF6F1E5),
                    0.80f to Color(0xFFEEE8D9),
                    1.00f to Color(0xFFF8F4EA),
                    start = Offset(startX, 0f),
                    end = Offset(endX, height),
                  )
                }
              }

            // 2. Soft corner radial sheen & delicate brushed metallic streaks (subtler than hero card)
            val cornerGlowCenter =
              Offset(if (isRtl) width * 0.14f else width * 0.86f, height * 0.18f)
            val cornerGlowAlpha =
              if (palette.isDark) {
                if (isPriority) 0.14f else 0.08f
              } else {
                if (isPriority) 0.18f else 0.10f
              }
            val cornerGlowBrush =
              Brush.radialGradient(
                0.00f to GOLD_BRIGHT.copy(alpha = cornerGlowAlpha),
                0.48f to GOLD_BASE.copy(alpha = cornerGlowAlpha * 0.45f),
                1.00f to Color.Transparent,
                center = cornerGlowCenter,
                radius = width * 0.56f,
              )

            val streakStart = Offset(lerpFloat(startX, endX, 0.42f), height * 0.04f)
            val streakEnd = Offset(endX, height * 0.36f)
            val streakAlpha =
              if (palette.isDark) {
                if (isPriority) 0.22f else 0.12f
              } else {
                if (isPriority) 0.20f else 0.11f
              }
            val streakBrush =
              Brush.linearGradient(
                0.00f to Color.Transparent,
                0.45f to Color(0xFFFFF5CC).copy(alpha = streakAlpha),
                0.78f to GOLD_CHAMPAGNE.copy(alpha = streakAlpha * 0.75f),
                1.00f to Color.Transparent,
                start = streakStart,
                end = streakEnd,
              )

            // 3. Calm sculptural lower wave + metallic crest hairline
            val wavePath =
              Path().apply {
                moveTo(startX, height * 0.80f)
                cubicTo(
                  lerpFloat(startX, endX, 0.34f),
                  height * 0.62f,
                  lerpFloat(startX, endX, 0.68f),
                  height * 0.96f,
                  endX,
                  height * 0.60f,
                )
                lineTo(endX, height)
                lineTo(startX, height)
                close()
              }
            val curveStrokePath =
              Path().apply {
                moveTo(startX, height * 0.82f)
                cubicTo(
                  lerpFloat(startX, endX, 0.36f),
                  height * 0.61f,
                  lerpFloat(startX, endX, 0.72f),
                  height * 0.92f,
                  endX,
                  height * 0.56f,
                )
              }
            val waveFillColor =
              GOLD_BASE.copy(
                alpha =
                  if (palette.isDark) {
                    if (isPriority) 0.085f else 0.045f
                  } else {
                    if (isPriority) 0.075f else 0.04f
                  }
              )
            val curveStrokeBrush =
              Brush.linearGradient(
                0.00f to GOLD_DEEP.copy(alpha = if (isPriority) 0.22f else 0.12f),
                0.45f to GOLD_BASE.copy(alpha = if (isPriority) 0.36f else 0.20f),
                0.82f to GOLD_CHAMPAGNE.copy(alpha = if (isPriority) 0.54f else 0.30f),
                1.00f to GOLD_BRIGHT.copy(alpha = if (isPriority) 0.42f else 0.22f),
                start = Offset(startX, height * 0.82f),
                end = Offset(endX, height * 0.56f),
              )

            // 4. Multi-layered shiny metallic gold border (PRIORITY stronger than SCHEDULE)
            val outerChamferBrush =
              Brush.verticalGradient(
                colors =
                  if (palette.isDark) {
                    listOf(Color(0xFF8C6218), Color(0xFF47300A))
                  } else {
                    listOf(Color(0xFFB58628), Color(0xFF704D12))
                  },
                startY = 0f,
                endY = height,
              )
            val primaryRimBrush =
              if (isPriority) {
                Brush.linearGradient(
                  0.00f to Color(0xFFFFF6CC),
                  0.22f to Color(0xFFF0C64C),
                  0.50f to Color(0xFF9E6F1A),
                  0.76f to Color(0xFFD4AF37),
                  1.00f to Color(0xFFFFF2B8),
                  start = Offset(startX, 0f),
                  end = Offset(endX, height),
                )
              } else {
                Brush.linearGradient(
                  0.00f to Color(0xFFF8E69E),
                  0.26f to Color(0xFFD8AE42),
                  0.54f to Color(0xFF875E18),
                  0.80f to Color(0xFFC2952C),
                  1.00f to Color(0xFFEDD178),
                  start = Offset(startX, 0f),
                  end = Offset(endX, height),
                )
              }

            val insetPx = 1.2.dp.toPx()
            val innerCornerPx = (cornerRadiusPx - insetPx).coerceAtLeast(1f)
            val innerBevelPath =
              Path().apply {
                addRoundRect(
                  RoundRect(
                    left = insetPx,
                    top = insetPx,
                    right = (width - insetPx).coerceAtLeast(insetPx + 1f),
                    bottom = (height - insetPx).coerceAtLeast(insetPx + 1f),
                    cornerRadius = CornerRadius(innerCornerPx, innerCornerPx),
                  )
                )
              }
            val innerHighlightBrush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0xFFFFF7D4).copy(
                      alpha =
                        if (palette.isDark) {
                          if (isPriority) 0.40f else 0.24f
                        } else {
                          if (isPriority) 0.45f else 0.28f
                        }
                    ),
                    GOLD_CHAMPAGNE.copy(alpha = if (isPriority) 0.12f else 0.06f),
                    Color.Transparent,
                  ),
                startY = 0f,
                endY = height * 0.50f,
              )

            val outerLipStroke =
              Stroke(width = (if (isPriority) 2.2.dp else 1.65.dp).toPx())
            val primaryRimStroke =
              Stroke(
                width =
                  (if (palette.isDark) {
                    if (isPriority) 1.45.dp else 1.15.dp
                  } else {
                    if (isPriority) 1.35.dp else 1.05.dp
                  })
                    .toPx()
              )
            val innerBevelStroke = Stroke(width = 0.75.dp.toPx())
            val waveStroke = Stroke(width = (if (isPriority) 1.1.dp else 0.9.dp).toPx())

            // 5. Pinpoint corner specular glints (2 on PRIORITY, 1 softer on SCHEDULE)
            val primaryGlintCenter =
              Offset(if (isRtl) 10.dp.toPx() else width - 10.dp.toPx(), 4.dp.toPx())
            val secondaryGlintCenter =
              Offset(if (isRtl) width - 12.dp.toPx() else 12.dp.toPx(), height - 4.dp.toPx())
            val glintColorCore = Color(0xFFFFFDF0)

            onDrawBehind {
              clipPath(cardClipPath) {
                drawRect(brush = baseBrush)
                drawRect(brush = cornerGlowBrush)
                drawLine(
                  brush = streakBrush,
                  start = streakStart,
                  end = streakEnd,
                  strokeWidth = 1.1.dp.toPx(),
                  cap = StrokeCap.Round,
                )
                drawPath(path = wavePath, color = waveFillColor)
                drawPath(path = curveStrokePath, brush = curveStrokeBrush, style = waveStroke)
                drawPath(
                  path = innerBevelPath,
                  brush = innerHighlightBrush,
                  style = innerBevelStroke,
                )
              }

              drawPath(path = cardClipPath, brush = outerChamferBrush, style = outerLipStroke)
              drawPath(path = cardClipPath, brush = primaryRimBrush, style = primaryRimStroke)

              drawPinpointGlint(
                center = primaryGlintCenter,
                radius = (if (isPriority) 12.dp else 10.dp).toPx(),
                coreColor = glintColorCore,
                intensity =
                  if (palette.isDark) {
                    if (isPriority) 0.72f else 0.46f
                  } else {
                    if (isPriority) 0.56f else 0.34f
                  },
                crossArmPx = (if (isPriority) 4.2.dp else 3.2.dp).toPx(),
              )

              if (isPriority) {
                drawPinpointGlint(
                  center = secondaryGlintCenter,
                  radius = 9.dp.toPx(),
                  coreColor = glintColorCore,
                  intensity = if (palette.isDark) 0.50f else 0.38f,
                  crossArmPx = 3.dp.toPx(),
                )
              }
            }
          }
    ) {
      content()
    }
  }
}

@Composable
private fun ImportantPrioritiesSectionCard(
  items: List<TodayTaskItem>,
  todayDate: LocalDate,
  onTaskClick: (String) -> Unit,
  onToggleComplete: (TaskEntity) -> Unit,
  onViewAllClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalYawmiSemanticColors.current
  val palette = LocalYawmiMetallicPalette.current
  val dividerColor =
    if (palette.isDark) GOLD_BASE.copy(alpha = 0.22f) else semantic.borderSubtle

  YawmiMetallicSectionCard(
    tier = YawmiSectionMetallicTier.PRIORITY,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SectionCardHeader(
        title = stringResource(R.string.section_priorities),
        icon = Icons.Outlined.Flag,
        iconTint = if (palette.isDark) GOLD_BRIGHT else MaterialTheme.colorScheme.primary,
        viewAllTag = "today_priorities_view_all_btn",
        onViewAllClick = onViewAllClick,
      )

      if (items.isEmpty()) {
        SectionEmptyState(
          message = stringResource(R.string.section_priorities_empty),
          messageTag = "today_priorities_empty",
          isDark = palette.isDark,
          iconContent = {
            Icon(
              imageVector = Icons.Outlined.AssignmentTurnedIn,
              contentDescription = null,
              tint = if (palette.isDark) GOLD_CHAMPAGNE else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
          },
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          items.forEachIndexed { index, item ->
            TodayTaskRow(
              item = item,
              todayDate = todayDate,
              rowTag = "today_priority_item_${item.task.id}",
              completeButtonTag = "today_priority_complete_btn_${item.task.id}",
              onClick = { onTaskClick(item.task.id) },
              onToggleComplete = { onToggleComplete(item.task) },
            )
            if (index < items.lastIndex) {
              HorizontalDivider(color = dividerColor)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun UpcomingScheduleSectionCard(
  scheduleItems: List<TodayTaskItem>,
  unscheduledItems: List<TodayTaskItem>,
  todayDate: LocalDate,
  onTaskClick: (String) -> Unit,
  onToggleComplete: (TaskEntity) -> Unit,
  onViewAllClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = LocalYawmiSemanticColors.current
  val palette = LocalYawmiMetallicPalette.current
  val dividerColor =
    if (palette.isDark) GOLD_BASE.copy(alpha = 0.16f) else semantic.borderSubtle

  YawmiMetallicSectionCard(
    tier = YawmiSectionMetallicTier.SCHEDULE,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SectionCardHeader(
        title = stringResource(R.string.section_upcoming),
        icon = Icons.Outlined.EventAvailable,
        iconTint = if (palette.isDark) GOLD_BASE else MaterialTheme.colorScheme.primary,
        viewAllTag = "today_upcoming_view_all_btn",
        onViewAllClick = onViewAllClick,
      )

      if (scheduleItems.isEmpty() && unscheduledItems.isEmpty()) {
        SectionEmptyState(
          message = stringResource(R.string.section_upcoming_empty),
          messageTag = "today_upcoming_empty",
          isDark = palette.isDark,
          iconContent = {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
              val iconTint =
                if (palette.isDark) GOLD_CHAMPAGNE else MaterialTheme.colorScheme.primary
              Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(38.dp),
              )
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                      if (palette.isDark) Color(0xFF13100B)
                      else Color(0xFFF6F1E5)
                    )
                    .border(1.dp, iconTint, CircleShape),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Schedule,
                  contentDescription = null,
                  tint = iconTint,
                  modifier = Modifier.size(13.dp),
                )
              }
            }
          },
        )
      } else {
        if (scheduleItems.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            scheduleItems.forEachIndexed { index, item ->
              TodayTaskRow(
                item = item,
                todayDate = todayDate,
                rowTag = "today_schedule_item_${item.task.id}",
                completeButtonTag = "today_schedule_complete_btn_${item.task.id}",
                onClick = { onTaskClick(item.task.id) },
                onToggleComplete = { onToggleComplete(item.task) },
              )
              if (index < scheduleItems.lastIndex) {
                HorizontalDivider(color = dividerColor)
              }
            }
          }
        }

        if (unscheduledItems.isNotEmpty()) {
          if (scheduleItems.isNotEmpty()) {
            HorizontalDivider(color = dividerColor)
          }
          Column(
            modifier = Modifier.fillMaxWidth().testTag("today_unscheduled_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = stringResource(R.string.today_section_unscheduled),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            unscheduledItems.forEachIndexed { index, item ->
              TodayTaskRow(
                item = item,
                todayDate = todayDate,
                rowTag = "today_unscheduled_item_${item.task.id}",
                completeButtonTag = "today_unscheduled_complete_btn_${item.task.id}",
                onClick = { onTaskClick(item.task.id) },
                onToggleComplete = { onToggleComplete(item.task) },
              )
              if (index < unscheduledItems.lastIndex) {
                HorizontalDivider(color = dividerColor)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SectionEmptyState(
  message: String,
  messageTag: String,
  isDark: Boolean,
  iconContent: @Composable () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier
          .size(56.dp)
          .drawWithCache {
            val glowColor =
              if (isDark) GOLD_BRIGHT.copy(alpha = 0.18f) else GOLD_BASE.copy(alpha = 0.12f)
            val sparkleColor =
              if (isDark) GOLD_CHAMPAGNE.copy(alpha = 0.60f) else GOLD_BASE.copy(alpha = 0.42f)
            val sparkleSoft = sparkleColor.copy(alpha = 0.35f)
            onDrawBehind {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.52f,
                  ),
                radius = size.minDimension * 0.52f,
                center = center,
              )
              drawCircle(
                color = sparkleColor,
                radius = 1.8.dp.toPx(),
                center = Offset(size.width * 0.16f, size.height * 0.34f),
              )
              drawCircle(
                color = sparkleSoft,
                radius = 1.4.dp.toPx(),
                center = Offset(size.width * 0.84f, size.height * 0.28f),
              )
              drawCircle(
                color = sparkleSoft,
                radius = 1.2.dp.toPx(),
                center = Offset(size.width * 0.22f, size.height * 0.72f),
              )
            }
          },
    ) {
      iconContent()
    }

    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth().testTag(messageTag),
    )
  }
}

@Composable
private fun SectionCardHeader(
  title: String,
  icon: ImageVector,
  iconTint: Color,
  viewAllTag: String,
  onViewAllClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    TextButton(
      onClick = onViewAllClick,
      modifier = Modifier.minimumInteractiveComponentSize().testTag(viewAllTag),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.today_action_view_all),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

private fun Modifier.todayAmbientBackdrop(
  isDark: Boolean,
  layoutDirection: LayoutDirection,
): Modifier =
  this.drawWithCache {
    val width = size.width
    val height = size.height
    val isRtl = layoutDirection == LayoutDirection.Rtl

    val topCurveFill =
      Path().apply {
        val anchorX = if (isRtl) width else 0f
        val farX = if (isRtl) 0f else width
        moveTo(anchorX, 0f)
        lineTo(lerpFloat(anchorX, farX, 0.72f), 0f)
        cubicTo(
          lerpFloat(anchorX, farX, 0.55f),
          height * 0.14f,
          lerpFloat(anchorX, farX, 0.25f),
          height * 0.22f,
          anchorX,
          height * 0.30f,
        )
        close()
      }

    val topHairlineCurve =
      Path().apply {
        val anchorX = if (isRtl) width else 0f
        val farX = if (isRtl) 0f else width
        moveTo(lerpFloat(anchorX, farX, 0.85f), 0f)
        cubicTo(
          lerpFloat(anchorX, farX, 0.65f),
          height * 0.15f,
          lerpFloat(anchorX, farX, 0.25f),
          height * 0.24f,
          anchorX,
          height * 0.34f,
        )
      }

    val bottomCurveStroke =
      Path().apply {
        val anchorX = if (isRtl) 0f else width
        val farX = if (isRtl) width else 0f
        moveTo(anchorX, height * 0.68f)
        cubicTo(
          lerpFloat(anchorX, farX, 0.28f),
          height * 0.78f,
          lerpFloat(anchorX, farX, 0.58f),
          height * 0.88f,
          farX,
          height * 0.94f,
        )
      }

    val waveFillColor =
      if (isDark) GOLD_BASE.copy(alpha = 0.055f) else GOLD_BASE.copy(alpha = 0.045f)
    val lineColor =
      if (isDark) GOLD_CHAMPAGNE.copy(alpha = 0.16f) else GOLD_BASE.copy(alpha = 0.12f)
    val lineStroke = Stroke(width = 1.dp.toPx())

    onDrawBehind {
      drawPath(path = topCurveFill, color = waveFillColor)
      drawPath(path = topHairlineCurve, color = lineColor, style = lineStroke)
      drawPath(path = bottomCurveStroke, color = lineColor, style = lineStroke)
    }
  }

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
  start + (stop - start) * fraction


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayTaskRow(
  item: TodayTaskItem,
  todayDate: LocalDate,
  rowTag: String,
  completeButtonTag: String,
  onClick: () -> Unit,
  onToggleComplete: () -> Unit,
) {
  val task = item.task
  val semantic = LocalYawmiSemanticColors.current
  val todayStr = remember(todayDate) { todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }
  val tomorrowStr =
    remember(todayDate) { todayDate.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .padding(vertical = 6.dp, horizontal = 4.dp)
        .testTag(rowTag),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    IconButton(
      onClick = onToggleComplete,
      modifier = Modifier.minimumInteractiveComponentSize().testTag(completeButtonTag),
    ) {
      val (icon, tint) =
        if (task.status == TaskStatus.IN_PROGRESS) {
          Icons.Outlined.PlayCircle to MaterialTheme.colorScheme.primary
        } else {
          Icons.Outlined.RadioButtonUnchecked to MaterialTheme.colorScheme.onSurfaceVariant
        }
      Icon(
        imageVector = icon,
        contentDescription = stringResource(R.string.task_action_complete),
        tint = tint,
      )
    }

    Column(
      modifier = Modifier.weight(1f).padding(top = 4.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = task.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val statusColor =
          if (task.status == TaskStatus.IN_PROGRESS) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.secondary
          }
        TodayMiniBadge(
          text = stringResource(task.status.labelRes()),
          contentColor = statusColor,
          containerColor = statusColor.copy(alpha = 0.14f),
        )

        if (item.isOverdue) {
          TodayMiniBadge(
            text = stringResource(R.string.task_badge_overdue),
            contentColor = semantic.overdue,
            containerColor = semantic.overdue.copy(alpha = 0.16f),
          )
        }

        val dateLabel =
          when (task.scheduledDate) {
            null -> stringResource(R.string.task_schedule_unscheduled)
            todayStr -> stringResource(R.string.task_schedule_today)
            tomorrowStr -> stringResource(R.string.task_schedule_tomorrow)
            else -> task.scheduledDate
          }
        val dateColor =
          when {
            item.isOverdue -> semantic.overdue
            task.scheduledDate == null -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.onSurface
          }
        TodayMiniBadge(
          text = dateLabel,
          contentColor = dateColor,
          containerColor =
            if (item.isOverdue) semantic.overdue.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceVariant,
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = dateColor,
              modifier = Modifier.size(12.dp),
            )
          },
          useMonoFont =
            task.scheduledDate != null &&
              task.scheduledDate != todayStr &&
              task.scheduledDate != tomorrowStr,
        )

        if (task.startTime != null) {
          val timeText =
            if (task.endTime != null) "${task.startTime} – ${task.endTime}" else task.startTime
          TodayMiniBadge(
            text = timeText,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp),
              )
            },
            useMonoFont = true,
          )
        }

        item.category?.let { category ->
          val catColor = CategoryTokens.resolveColor(category.colorToken)
          TodayMiniBadge(
            text = category.name,
            contentColor = MaterialTheme.colorScheme.onSurface,
            containerColor = catColor.copy(alpha = 0.14f),
            leadingIcon = {
              Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(catColor))
            },
          )
        }
      }
    }
  }
}

@Composable
private fun TodayMiniBadge(
  text: String,
  contentColor: Color,
  containerColor: Color,
  useMonoFont: Boolean = false,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  Surface(
    color = containerColor,
    shape = MaterialTheme.shapes.small,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      leadingIcon?.invoke()
      Text(
        text = text,
        style =
          if (useMonoFont) {
            MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
          } else {
            MaterialTheme.typography.labelSmall
          },
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}
