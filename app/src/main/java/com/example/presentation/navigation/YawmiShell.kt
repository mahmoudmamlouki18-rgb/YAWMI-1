package com.example.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.preferences.AppAppearanceState
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.core.time.LocalClock
import com.example.domain.category.CategoryUseCases
import com.example.domain.repository.TaskRepository
import com.example.domain.task.TaskReminderUseCases
import com.example.domain.task.TaskUseCases
import com.example.feature.calendar.CalendarScreen
import com.example.feature.dashboard.TodayScreen
import com.example.feature.habits.HabitsGoalsScreen
import com.example.feature.settings.StatsSettingsScreen
import com.example.feature.tasks.TasksScreen
import com.example.feature.tasks.detail.TaskDetailScreen
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.GOLD_INK
import com.example.ui.theme.LightBorderGoldSubtle
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors
import kotlinx.coroutines.launch

private data class TopDestination(
  val route: Any,
  @param:StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
  val matches: (androidx.navigation.NavDestination?) -> Boolean,
)

@Composable
fun YawmiShell(
  appearanceState: AppAppearanceState,
  localClock: LocalClock,
  taskRepository: TaskRepository,
  taskUseCases: TaskUseCases,
  categoryUseCases: CategoryUseCases,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
  taskReminderUseCases: TaskReminderUseCases? = null,
  pendingOpenTaskId: String? = null,
  onConsumeOpenTaskId: () -> Unit = {},
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val palette = LocalYawmiMetallicPalette.current

  LaunchedEffect(pendingOpenTaskId) {
    val targetTaskId = pendingOpenTaskId
    if (!targetTaskId.isNullOrBlank()) {
      navController.navigate(TaskDetailRoute(targetTaskId)) {
        launchSingleTop = true
      }
      onConsumeOpenTaskId()
    }
  }

  val destinations = remember {
    listOf(
      TopDestination(
        route = TodayRoute,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_today",
        matches = { dest -> dest?.hierarchy?.any { it.hasRoute<TodayRoute>() } == true },
      ),
      TopDestination(
        route = TasksRoute,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_tasks",
        matches = { dest -> dest?.hierarchy?.any { it.hasRoute<TasksRoute>() } == true },
      ),
      TopDestination(
        route = CalendarRoute,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_calendar",
        matches = { dest -> dest?.hierarchy?.any { it.hasRoute<CalendarRoute>() } == true },
      ),
      TopDestination(
        route = HabitsGoalsRoute,
        labelRes = R.string.nav_habits_goals,
        selectedIcon = Icons.Filled.TrackChanges,
        unselectedIcon = Icons.Outlined.TrackChanges,
        testTag = "nav_habits_goals",
        matches = { dest -> dest?.hierarchy?.any { it.hasRoute<HabitsGoalsRoute>() } == true },
      ),
      TopDestination(
        route = StatsSettingsRoute,
        labelRes = R.string.nav_stats_settings,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_stats_settings",
        matches = { dest -> dest?.hierarchy?.any { it.hasRoute<StatsSettingsRoute>() } == true },
      ),
    )
  }

  val navigateTopLevel: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    val showTopLevelChrome =
      currentDestination?.hierarchy?.any { it.hasRoute<TaskDetailRoute>() } != true

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      contentWindowInsets = WindowInsets.safeDrawing,
      containerColor =
        if (palette.isDark) Color(0xFF0D0B08) else MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (showTopLevelChrome && !useRail) {
          YawmiMetallicBottomBar(
            destinations = destinations,
            currentDestination = currentDestination,
            onNavigate = navigateTopLevel,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showTopLevelChrome && useRail) {
          NavigationRail(
            containerColor =
              if (palette.isDark) Color(0xFF13100A) else MaterialTheme.colorScheme.surface
          ) {
            destinations.forEach { dest ->
              val selected = dest.matches(currentDestination)
              val label = stringResource(dest.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(text = label, maxLines = 1) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = GOLD_INK,
                    selectedTextColor =
                      if (palette.isDark) GOLD_CHAMPAGNE else MaterialTheme.colorScheme.primary,
                    indicatorColor = GOLD_BASE,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = TodayRoute,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<TodayRoute> {
            TodayScreen(
              language = appearanceState.language,
              taskRepository = taskRepository,
              taskUseCases = taskUseCases,
              taskReminderUseCases = taskReminderUseCases,
              categoryUseCases = categoryUseCases,
              localClock = localClock,
              onOpenTaskDetail = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
              onNavigateToTasks = { navigateTopLevel(TasksRoute) },
              onShowSnackbar = { msg ->
                coroutineScope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(msg)
                }
              },
            )
          }
          composable<TasksRoute> {
            TasksScreen(
              taskRepository = taskRepository,
              taskUseCases = taskUseCases,
              taskReminderUseCases = taskReminderUseCases,
              categoryUseCases = categoryUseCases,
              localClock = localClock,
              onShowSnackbar = { msg ->
                coroutineScope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(msg)
                }
              },
              onOpenTaskDetail = { taskId ->
                navController.navigate(TaskDetailRoute(taskId))
              },
            )
          }
          composable<TaskDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<TaskDetailRoute>()
            TaskDetailScreen(
              taskId = route.taskId,
              taskRepository = taskRepository,
              taskUseCases = taskUseCases,
              taskReminderUseCases = taskReminderUseCases,
              categoryUseCases = categoryUseCases,
              localClock = localClock,
              onNavigateBack = { navController.popBackStack() },
              onShowSnackbar = { msg ->
                coroutineScope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(msg)
                }
              },
            )
          }
          composable<CalendarRoute> {
            CalendarScreen(
              language = appearanceState.language,
              taskRepository = taskRepository,
              taskUseCases = taskUseCases,
              categoryUseCases = categoryUseCases,
              localClock = localClock,
              onOpenTaskDetail = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
              onShowSnackbar = { msg ->
                coroutineScope.launch {
                  snackbarHostState.currentSnackbarData?.dismiss()
                  snackbarHostState.showSnackbar(msg)
                }
              },
            )
          }
          composable<HabitsGoalsRoute> { HabitsGoalsScreen() }
          composable<StatsSettingsRoute> {
            StatsSettingsScreen(
              appearanceState = appearanceState,
              onSelectThemeMode = onSelectThemeMode,
              onSelectLanguage = onSelectLanguage,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun YawmiMetallicBottomBar(
  destinations: List<TopDestination>,
  currentDestination: androidx.navigation.NavDestination?,
  onNavigate: (Any) -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val semantic = LocalYawmiSemanticColors.current
  val layoutDirection = LocalLayoutDirection.current
  val dockShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
  val tileShape = RoundedCornerShape(14.dp)

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(dockShape)
        .drawWithCache {
          val outline = dockShape.createOutline(size, layoutDirection, this)
          val bgBrush =
            if (palette.isDark) {
              Brush.verticalGradient(colors = listOf(Color(0xFF17130C), Color(0xFF0E0C08)))
            } else {
              Brush.verticalGradient(colors = listOf(Color.White, Color(0xFFF6F1E5)))
            }
          val topRimBrush =
            if (palette.isDark) {
              Brush.verticalGradient(
                colors =
                  listOf(
                    GOLD_CHAMPAGNE.copy(alpha = 0.85f),
                    GOLD_BASE.copy(alpha = 0.25f),
                    Color.Transparent,
                  ),
                startY = 0f,
                endY = (size.height * 0.72f).coerceAtLeast(1f),
              )
            } else {
              Brush.verticalGradient(
                colors = listOf(LightBorderGoldSubtle, Color.Transparent),
                startY = 0f,
                endY = (size.height * 0.72f).coerceAtLeast(1f),
              )
            }
          val rimStroke = Stroke(width = 1.25.dp.toPx())
          onDrawBehind {
            drawOutline(outline = outline, brush = bgBrush)
            drawOutline(outline = outline, brush = topRimBrush, style = rimStroke)
          }
        }
  ) {
    val interactionSources = remember(destinations) { destinations.map { MutableInteractionSource() } }
    val pressedStates = interactionSources.map { it.collectIsPressedAsState().value }

    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .windowInsetsPadding(
            WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
          )
          .padding(horizontal = 6.dp, vertical = 6.dp)
          .selectableGroup(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      destinations.forEachIndexed { index, dest ->
        val selected = dest.matches(currentDestination)
        val isPressed = pressedStates[index]
        val isGoldActive = selected || isPressed
        val nextGoldActive =
          index < destinations.lastIndex &&
            (destinations[index + 1].matches(currentDestination) || pressedStates[index + 1])
        val label = stringResource(dest.labelRes)
        val interactionSource = interactionSources[index]

        val inactiveIconTint =
          if (palette.isDark) Color(0xFFF3EFE6) else MaterialTheme.colorScheme.onSurfaceVariant
        val inactiveTextTint =
          if (palette.isDark) Color(0xFFDAD4C7) else MaterialTheme.colorScheme.onSurfaceVariant

        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 56.dp)
              .minimumInteractiveComponentSize()
              .clip(tileShape)
              .then(
                if (isGoldActive) {
                  Modifier.drawWithCache {
                    val width = size.width.coerceAtLeast(1f)
                    val height = size.height.coerceAtLeast(1f)
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val startX = if (isRtl) width else 0f
                    val endX = if (isRtl) 0f else width
                    val cornerRadiusPx = 14.dp.toPx()
                    val tileClipPath =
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
                    val glowFactor = if (isPressed && !selected) 0.85f else 1.0f

                    // 1. Opaque 6-stop 24k metallic gold base matching DailyProgressCard
                    val foilBaseBrush =
                      Brush.linearGradient(
                        0.00f to Color(0xFF8B5F14),
                        0.15f to GOLD_DEEP,
                        0.34f to Color(0xFFC9982C),
                        0.56f to Color(0xFFF0C64C),
                        0.78f to Color(0xFFF7E292),
                        1.00f to Color(0xFF9E6F1A),
                        start = Offset(startX, height * 0.90f),
                        end = Offset(endX, height * 0.06f),
                      )

                    // 2. Directional reflection pool & sculpted specular sheen
                    val sweepGlowBrush =
                      Brush.radialGradient(
                        0.00f to Color(0xFFFFF4C8).copy(alpha = (if (palette.isDark) 0.28f else 0.20f) * glowFactor),
                        0.45f to Color(0xFFF0C64C).copy(alpha = (if (palette.isDark) 0.18f else 0.12f) * glowFactor),
                        1.00f to Color.Transparent,
                        center = Offset(if (isRtl) width * 0.22f else width * 0.78f, height * 0.22f),
                        radius = width * 0.65f,
                      )

                    val topRibbonPath =
                      Path().apply {
                        if (isRtl) {
                          moveTo(0f, 0f)
                          lineTo(width * 0.80f, 0f)
                          cubicTo(width * 0.54f, height * 0.16f, width * 0.36f, height * 0.44f, 0f, height * 0.48f)
                          close()
                        } else {
                          moveTo(width, 0f)
                          lineTo(width * 0.20f, 0f)
                          cubicTo(width * 0.46f, height * 0.16f, width * 0.64f, height * 0.44f, width, height * 0.48f)
                          close()
                        }
                      }
                    val topRibbonBrush =
                      Brush.linearGradient(
                        0.00f to Color(0xFFFFF4C4).copy(alpha = (if (palette.isDark) 0.22f else 0.16f) * glowFactor),
                        0.60f to GOLD_BRIGHT.copy(alpha = 0.10f * glowFactor),
                        1.00f to Color.Transparent,
                        start = Offset(if (isRtl) width * 0.2f else width * 0.8f, 0f),
                        end = Offset(width * 0.5f, height * 0.50f),
                      )

                    val foldCrestPath =
                      Path().apply {
                        if (isRtl) {
                          moveTo(width * 0.22f, height)
                          cubicTo(width * 0.52f, height * 0.74f, width * 0.78f, height * 0.76f, width, height * 0.62f)
                          lineTo(width, height)
                          close()
                        } else {
                          moveTo(width * 0.78f, height)
                          cubicTo(width * 0.48f, height * 0.74f, width * 0.22f, height * 0.76f, 0f, height * 0.62f)
                          lineTo(0f, height)
                          close()
                        }
                      }
                    val foldCrestBrush =
                      Brush.linearGradient(
                        0.00f to Color.Transparent,
                        0.48f to Color(0xFFF0C64C).copy(alpha = 0.24f * glowFactor),
                        1.00f to Color(0xFFFFF3BE).copy(alpha = 0.32f * glowFactor),
                        start = Offset(width * 0.40f, height),
                        end = Offset(startX, height * 0.62f),
                      )

                    // 3. Sharp diagonal reflective streak
                    val streakStart = Offset(if (isRtl) width * 0.12f else width * 0.88f, height * 0.22f)
                    val streakEnd = Offset(if (isRtl) width * 0.56f else width * 0.44f, height * 0.04f)
                    val streakBrush =
                      Brush.linearGradient(
                        0.00f to Color.Transparent,
                        0.35f to Color(0xFFFFF5CC).copy(alpha = 0.36f * glowFactor),
                        0.72f to Color(0xFFFFF5CC).copy(alpha = 0.56f * glowFactor),
                        1.00f to Color.Transparent,
                        start = streakStart,
                        end = streakEnd,
                      )

                    // 4. Multi-layered beveled metallic rims
                    val outerChamferBrush =
                      Brush.verticalGradient(
                        colors = listOf(Color(0xFF9E6F1A), Color(0xFF63410B)),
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
                        start = Offset(startX, 0f),
                        end = Offset(endX, height),
                      )

                    val insetPx = 1.1.dp.toPx()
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
                            Color(0xFFFFF7D4).copy(alpha = 0.46f * glowFactor),
                            GOLD_CHAMPAGNE.copy(alpha = 0.14f * glowFactor),
                            Color.Transparent,
                          ),
                        startY = 0f,
                        endY = height * 0.54f,
                      )
                    val innerShadowBrush =
                      Brush.verticalGradient(
                        colors =
                          listOf(
                            Color.Transparent,
                            Color(0xFF7B5412).copy(alpha = 0.44f),
                          ),
                        startY = height * 0.55f,
                        endY = height,
                      )

                    val outerLipStroke = Stroke(width = 1.8.dp.toPx())
                    val primaryRimStroke = Stroke(width = 1.25.dp.toPx())
                    val innerBevelStroke = Stroke(width = 0.75.dp.toPx())

                    val topCornerGlintCenter =
                      Offset(if (isRtl) 7.dp.toPx() else width - 7.dp.toPx(), 4.dp.toPx())
                    val bottomCornerGlintCenter =
                      Offset(if (isRtl) width - 8.dp.toPx() else 8.dp.toPx(), height - 4.dp.toPx())

                    onDrawBehind {
                      clipPath(tileClipPath) {
                        drawRect(brush = foilBaseBrush)
                        drawRect(brush = sweepGlowBrush)
                        drawPath(path = topRibbonPath, brush = topRibbonBrush)
                        drawPath(path = foldCrestPath, brush = foldCrestBrush)
                        drawLine(
                          brush = streakBrush,
                          start = streakStart,
                          end = streakEnd,
                          strokeWidth = 1.1.dp.toPx(),
                          cap = StrokeCap.Round,
                        )
                        drawPath(
                          path = innerBevelPath,
                          brush = innerShadowBrush,
                          style = innerBevelStroke,
                        )
                        drawPath(
                          path = innerBevelPath,
                          brush = innerHighlightBrush,
                          style = innerBevelStroke,
                        )
                      }
                      drawPath(path = tileClipPath, brush = outerChamferBrush, style = outerLipStroke)
                      drawPath(path = tileClipPath, brush = primaryRimBrush, style = primaryRimStroke)

                      drawNavPinpointGlint(
                        center = topCornerGlintCenter,
                        radius = 9.5.dp.toPx(),
                        coreColor = Color(0xFFFFFDF0),
                        intensity = (if (palette.isDark) 0.80f else 0.64f) * glowFactor,
                        crossArmPx = 3.4.dp.toPx(),
                      )
                      drawNavPinpointGlint(
                        center = bottomCornerGlintCenter,
                        radius = 7.dp.toPx(),
                        coreColor = Color(0xFFFFFDF0),
                        intensity = (if (palette.isDark) 0.56f else 0.44f) * glowFactor,
                        crossArmPx = 2.4.dp.toPx(),
                      )
                    }
                  }
                } else {
                  Modifier
                }
              )
              .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(color = GOLD_INK),
                role = Role.Tab,
                onClick = { onNavigate(dest.route) },
              )
              .testTag(dest.testTag),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
          ) {
            Icon(
              imageVector = if (isGoldActive) dest.selectedIcon else dest.unselectedIcon,
              contentDescription = null,
              tint = if (isGoldActive) GOLD_INK else inactiveIconTint,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = label,
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (isGoldActive) FontWeight.Bold else FontWeight.Medium
                ),
              color = if (isGoldActive) GOLD_INK else inactiveTextTint,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (index < destinations.lastIndex && !isGoldActive && !nextGoldActive) {
          Box(
            modifier =
              Modifier
                .width(1.dp)
                .height(30.dp)
                .background(if (palette.isDark) Color(0xFF2D271A) else semantic.borderSubtle)
          )
        }
      }
    }
  }
}

private fun DrawScope.drawNavPinpointGlint(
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

