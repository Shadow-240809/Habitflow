package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.HabitFlowViewModel
import com.example.ui.glass.HabitFlowGlassNavigation
import com.example.ui.glass.HabitFlowGlassRoot
import com.example.ui.glass.HabitNavigationRail
import com.example.ui.glass.NavDestinationItem
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HabitDetailScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WaterScreen
import com.example.ui.theme.HabitFlowTheme
import com.example.ui.theme.LocalHabitMotion
import com.example.ui.theme.ThemeConfig

object Routes {
    const val HOME = "home"
    const val HABITS = "habits"
    const val ROUTINE = "routine"
    const val TASKS = "tasks"
    const val WATER = "water"
    const val MONTHLY = HABITS // Backwards-compatible alias pointing to Habits / Monthly view
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun habitDetail(habitId: String): String = "habit_detail/${Uri.encode(habitId)}"
}

private val TOP_LEVEL_DESTINATIONS = listOf(
    NavDestinationItem(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestinationItem(Routes.HABITS, "Habits", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    NavDestinationItem(Routes.ROUTINE, "Routine", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    NavDestinationItem(Routes.TASKS, "Tasks", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    NavDestinationItem(Routes.WATER, "Water", Icons.Rounded.WaterDrop, Icons.Outlined.WaterDrop)
)

private val TAB_ORDER = TOP_LEVEL_DESTINATIONS.mapIndexed { idx, item -> item.route to idx }.toMap()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HabitFlowApp

        setContent {
            val viewModel: HabitFlowViewModel = viewModel(
                factory = HabitFlowViewModel.Factory(
                    appContext = applicationContext,
                    repository = app.repository,
                    themePrefs = app.themePreferences
                )
            )
            val themeConfigOrNull by viewModel.themeConfig.collectAsStateWithLifecycle()
            val config = themeConfigOrNull ?: ThemeConfig(hasCompletedOnboarding = true)

            HabitFlowTheme(config = config) {
                if (themeConfigOrNull != null) {
                    HabitFlowRootShell(
                        themeConfig = config,
                        viewModel = viewModel
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitFlowRootShell(
    themeConfig: ThemeConfig,
    viewModel: HabitFlowViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val motion = LocalHabitMotion.current
    var activeRoute by rememberSaveable { mutableStateOf(Routes.HOME) }
    val showWallpaper = themeConfig.wallpaper.isVisibleOnRoute(
        route = activeRoute,
        isOnboarding = !themeConfig.hasCompletedOnboarding
    )

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onUndo?.invoke()
            }
        }
    }

    HabitFlowGlassRoot(
        showWallpaper = showWallpaper,
        onTierSteppedDown = { newTier ->
            viewModel.emitMessage("Glass stepped down to ${newTier.label} for smooth 60 FPS")
        }
    ) { backdropCaptureModifier ->
        AnimatedContent(
            targetState = themeConfig.hasCompletedOnboarding,
            transitionSpec = {
                (scaleIn(motion.spatialSpec(), initialScale = 0.96f) + fadeIn(motion.effectsSpec())) togetherWith
                    (scaleOut(motion.spatialSpec(), targetScale = 1.04f) + fadeOut(motion.effectsSpec()))
            },
            label = "onboarding_to_main"
        ) { onboarded ->
            if (!onboarded) {
                OnboardingScreen(
                    themeConfig = themeConfig,
                    onUpdateTheme = viewModel::updateTheme,
                    onFinish = { userName, focusAreas ->
                        viewModel.applyOnboardingPreferences(userName, focusAreas)
                    }
                )
            } else {
                MainNavigationShell(
                    themeConfig = themeConfig,
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    backdropCaptureModifier = backdropCaptureModifier,
                    onActiveRouteChanged = { activeRoute = it }
                )
            }
        }
    }
}

@Composable
private fun MainNavigationShell(
    themeConfig: ThemeConfig,
    viewModel: HabitFlowViewModel,
    snackbarHostState: SnackbarHostState,
    backdropCaptureModifier: Modifier,
    onActiveRouteChanged: (String) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val motion = LocalHabitMotion.current

    LaunchedEffect(currentRoute) {
        onActiveRouteChanged(currentRoute)
    }

    var habitsSubTab by rememberSaveable { mutableStateOf("habits") }

    val habitsWithStats by viewModel.habitsWithStats.collectAsStateWithLifecycle()
    val allCompletions by viewModel.completions.collectAsStateWithLifecycle()
    val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val waterLogs by viewModel.waterLogs.collectAsStateWithLifecycle()
    val todayDateString by viewModel.todayDateString.collectAsStateWithLifecycle()
    val pendingRestorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
    val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()
    val wallpaperBusy by viewModel.wallpaperBusy.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDateIfChanged()
        onPauseOrDispose { }
    }

    val isTopLevel = currentRoute in TAB_ORDER

    fun navigateTopLevel(route: String) {
        if (route == currentRoute) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopLevel) {
                HabitNavigationRail(
                    items = TOP_LEVEL_DESTINATIONS,
                    currentRoute = currentRoute,
                    onSelect = { navigateTopLevel(it.route) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(backdropCaptureModifier),
                    enterTransition = {
                        val fromRoute = initialState.destination.route
                        val toRoute = targetState.destination.route
                        val fromIdx = TAB_ORDER[fromRoute]
                        val toIdx = TAB_ORDER[toRoute]
                        if (motion.isOff) {
                            fadeIn(motion.fastEffectsSpec())
                        } else if (fromIdx != null && toIdx != null) {
                            val dir = if (toIdx >= fromIdx) 1 else -1
                            slideInHorizontally(motion.spatialSpec()) { dir * (it / 5) } +
                                fadeIn(motion.effectsSpec())
                        } else {
                            scaleIn(motion.spatialSpec(), initialScale = 0.94f) +
                                fadeIn(motion.effectsSpec())
                        }
                    },
                    exitTransition = {
                        val fromRoute = initialState.destination.route
                        val toRoute = targetState.destination.route
                        val fromIdx = TAB_ORDER[fromRoute]
                        val toIdx = TAB_ORDER[toRoute]
                        if (motion.isOff) {
                            fadeOut(motion.fastEffectsSpec())
                        } else if (fromIdx != null && toIdx != null) {
                            val dir = if (toIdx >= fromIdx) -1 else 1
                            slideOutHorizontally(motion.spatialSpec()) { dir * (it / 5) } +
                                fadeOut(motion.effectsSpec())
                        } else {
                            scaleOut(motion.spatialSpec(), targetScale = 1.03f) +
                                fadeOut(motion.effectsSpec())
                        }
                    },
                    popEnterTransition = {
                        if (motion.isOff) fadeIn(motion.fastEffectsSpec())
                        else scaleIn(motion.spatialSpec(), initialScale = 1.03f) + fadeIn(motion.effectsSpec())
                    },
                    popExitTransition = {
                        if (motion.isOff) fadeOut(motion.fastEffectsSpec())
                        else scaleOut(motion.spatialSpec(), targetScale = 0.94f) + fadeOut(motion.effectsSpec())
                    }
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            userName = themeConfig.userName,
                            habitsWithStats = habitsWithStats,
                            allCompletions = allCompletions,
                            routineItems = routineItems,
                            tasks = tasks,
                            waterLogs = waterLogs,
                            dailyWaterGoalMl = themeConfig.dailyWaterGoalMl,
                            todayDateString = todayDateString,
                            onToggleHabit = viewModel::toggleHabitToday,
                            onOpenHabitDetail = { habitId ->
                                navController.navigate(Routes.habitDetail(habitId))
                            },
                            onQuickAddWater = { viewModel.addWater(it) },
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onNavigateToTab = ::navigateTopLevel,
                            onOpenMonthlyInsights = {
                                habitsSubTab = "monthly"
                                navigateTopLevel(Routes.HABITS)
                            },
                            onToggleRoutine = viewModel::toggleRoutineItem
                        )
                    }

                    composable(Routes.HABITS) {
                        HabitsScreen(
                            habitsWithStats = habitsWithStats,
                            todayDateString = todayDateString,
                            activeSubTab = habitsSubTab,
                            onSelectSubTab = { habitsSubTab = it },
                            onToggleHabitToday = viewModel::toggleHabitToday,
                            onToggleHabitDate = viewModel::toggleHabitOnDate,
                            onOpenHabitDetail = { habitId ->
                                navController.navigate(Routes.habitDetail(habitId))
                            },
                            onSaveHabit = viewModel::saveHabit,
                            onDeleteHabit = viewModel::deleteHabit,
                            onPermissionDenied = {
                                viewModel.emitMessage("Notification permission denied — reminders remain muted")
                            }
                        )
                    }

                    composable(
                        route = Routes.HABIT_DETAIL,
                        arguments = listOf(navArgument("habitId") { type = NavType.StringType })
                    ) { entry ->
                        val habitId = entry.arguments?.getString("habitId").orEmpty()
                        val habitItem = habitsWithStats.firstOrNull { it.habit.id == habitId }
                        HabitDetailScreen(
                            habitWithStats = habitItem,
                            todayDateString = todayDateString,
                            onToggleToday = {
                                habitItem?.let { viewModel.toggleHabitToday(it.habit) }
                            },
                            onToggleDate = { date ->
                                habitItem?.let { viewModel.toggleHabitOnDate(it.habit, date) }
                            },
                            onSaveHabit = viewModel::saveHabit,
                            onDeleteHabit = { habit ->
                                viewModel.deleteHabit(habit)
                                navController.popBackStack()
                            },
                            onPermissionDenied = {
                                viewModel.emitMessage("Notification permission denied — reminders remain muted")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ROUTINE) {
                        RoutineScreen(
                            routineItems = routineItems,
                            todayDateString = todayDateString,
                            onToggleDone = viewModel::toggleRoutineItem,
                            onToggleReminder = viewModel::toggleRoutineReminder,
                            onSaveRoutine = viewModel::saveRoutineItem,
                            onDeleteRoutine = viewModel::deleteRoutineItem,
                            onPermissionDenied = {
                                viewModel.emitMessage("Notification permission denied — reminders remain muted")
                            },
                            onReorderRoutines = viewModel::reorderRoutineItems
                        )
                    }

                    composable(Routes.TASKS) {
                        TasksScreen(
                            tasks = tasks,
                            todayDateString = todayDateString,
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onSaveTask = viewModel::saveTask,
                            onDeleteTask = viewModel::deleteTask,
                            onReorderTasks = viewModel::reorderTasks
                        )
                    }

                    composable(Routes.WATER) {
                        WaterScreen(
                            waterLogs = waterLogs,
                            dailyGoalMl = themeConfig.dailyWaterGoalMl,
                            todayDateString = todayDateString,
                            onAddWater = viewModel::addWater,
                            onUndoLastLog = viewModel::undoLastWaterLog,
                            onDeleteLog = viewModel::deleteWaterLog,
                            onUpdateGoal = viewModel::updateWaterGoal
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            themeConfig = themeConfig,
                            onUpdateTheme = viewModel::updateTheme,
                            onSetUseExactAlarms = viewModel::setUseExactAlarms,
                            onMessage = { viewModel.emitMessage(it) },
                            wallpaperBusy = wallpaperBusy,
                            onSelectWallpaper = viewModel::selectWallpaper,
                            onImportGalleryWallpaper = viewModel::importGalleryWallpaper,
                            onClearCustomWallpaper = viewModel::clearCustomWallpaperPhoto,
                            onExtractWallpaperAccent = viewModel::extractAndApplyWallpaperAccent,
                            pendingRestorePreview = pendingRestorePreview,
                            backupBusy = backupBusy,
                            onExportBackupToUri = viewModel::exportBackupToUri,
                            onInspectBackupFromUri = viewModel::inspectBackupFromUri,
                            onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                            onDismissRestorePreview = viewModel::dismissRestorePreview,
                            onOpenAbout = { navController.navigate(Routes.ABOUT) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ABOUT) {
                        AboutScreen(
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (!useRail && isTopLevel) 92.dp else 16.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                )

                if (!useRail && isTopLevel) {
                    HabitFlowGlassNavigation(
                        items = TOP_LEVEL_DESTINATIONS,
                        currentRoute = currentRoute,
                        onSelect = { navigateTopLevel(it.route) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}