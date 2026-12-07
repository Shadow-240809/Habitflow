package com.habitflow.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.habitflow.app.ui.HabitFlowViewModel
import com.habitflow.app.ui.features.focus.FocusScreen
import com.habitflow.app.ui.features.habits.ArchivedHabitsDialog
import com.habitflow.app.ui.features.habits.HabitDetailScreen
import com.habitflow.app.ui.features.habits.HabitsScreen
import com.habitflow.app.ui.features.home.HomeScreen
import com.habitflow.app.ui.features.onboarding.OnboardingScreen
import com.habitflow.app.ui.features.routine.RoutineScreen
import com.habitflow.app.ui.features.settings.AboutScreen
import com.habitflow.app.ui.features.settings.SettingsScreen
import com.habitflow.app.ui.features.tasks.TasksScreen
import com.habitflow.app.ui.features.water.WaterScreen
import com.habitflow.app.ui.glass.HabitFlowGlassNavigation
import com.habitflow.app.ui.glass.HabitFlowGlassRoot
import com.habitflow.app.ui.glass.HabitNavigationRail
import com.habitflow.app.ui.glass.NavDestinationItem
import com.habitflow.app.ui.theme.HabitFlowTheme
import com.habitflow.app.ui.theme.LocalHabitMotion
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.widget.WidgetSyncHelper

object Routes {
    const val HOME = "home"
    const val HABITS = "habits"
    const val ROUTINE = "routine"
    const val TASKS = "tasks"
    const val WATER = "water"
    const val FOCUS = "focus"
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
    private val pendingWidgetTab = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingWidgetTab.value = intent?.getStringExtra(WidgetSyncHelper.EXTRA_OPEN_TAB)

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
                        viewModel = viewModel,
                        pendingWidgetTab = pendingWidgetTab.value,
                        onConsumeWidgetTab = { pendingWidgetTab.value = null }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(WidgetSyncHelper.EXTRA_OPEN_TAB)?.let { tab ->
            pendingWidgetTab.value = tab
        }
    }
}

@Composable
private fun HabitFlowRootShell(
    themeConfig: ThemeConfig,
    viewModel: HabitFlowViewModel,
    pendingWidgetTab: String? = null,
    onConsumeWidgetTab: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val motion = LocalHabitMotion.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = if (themeConfig.hasCompletedOnboarding) {
        backStackEntry?.destination?.route ?: Routes.HOME
    } else {
        Routes.HOME
    }
    val isTopLevel = currentRoute in TAB_ORDER
    val showWallpaper = themeConfig.wallpaper.isVisibleOnRoute(
        route = currentRoute,
        isOnboarding = !themeConfig.hasCompletedOnboarding
    )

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

    LaunchedEffect(pendingWidgetTab, themeConfig.hasCompletedOnboarding) {
        val target = pendingWidgetTab
        if (themeConfig.hasCompletedOnboarding && target != null) {
            if (target in TAB_ORDER) {
                navigateTopLevel(target)
            } else if (target == Routes.FOCUS) {
                navController.navigate(Routes.FOCUS) { launchSingleTop = true }
            }
            onConsumeWidgetTab()
        }
    }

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        HabitFlowGlassRoot(
            showWallpaper = showWallpaper,
            onTierSteppedDown = { newTier ->
                viewModel.emitMessage(
                    message = "Glass stepped down to ${newTier.label} for smooth 60 FPS",
                    actionLabel = "Keep manual",
                    onUndo = {
                        viewModel.updateTheme { cfg ->
                            cfg.copy(
                                glass = cfg.glass.copy(
                                    autoStepDown60Fps = false,
                                    preferTonalTranslucent = false
                                )
                            )
                        }
                    }
                )
            },
            overlay = {
                if (themeConfig.hasCompletedOnboarding) {
                    if (useRail && isTopLevel) {
                        HabitNavigationRail(
                            items = TOP_LEVEL_DESTINATIONS,
                            currentRoute = currentRoute,
                            onSelect = { navigateTopLevel(it.route) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                bottom = if (!useRail && isTopLevel) 92.dp else 16.dp,
                                start = if (useRail && isTopLevel) 112.dp else 16.dp,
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
                } else {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                    )
                }
            }
        ) { _ ->
            AnimatedContent(
                targetState = themeConfig.hasCompletedOnboarding,
                transitionSpec = {
                    fadeIn(motion.effectsSpec()) togetherWith fadeOut(motion.effectsSpec())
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
                        navController = navController,
                        currentRoute = currentRoute,
                        useRail = useRail,
                        isTopLevel = isTopLevel,
                        onNavigateTopLevel = ::navigateTopLevel
                    )
                }
            }
        }
    }
}

@Composable
private fun MainNavigationShell(
    themeConfig: ThemeConfig,
    viewModel: HabitFlowViewModel,
    navController: NavHostController,
    currentRoute: String,
    useRail: Boolean,
    isTopLevel: Boolean,
    onNavigateTopLevel: (String) -> Unit
) {
    val motion = LocalHabitMotion.current
    var habitsSubTab by rememberSaveable { mutableStateOf("habits") }
    var showArchivedDialog by rememberSaveable { mutableStateOf(false) }
    val todayDateString by viewModel.todayDateString.collectAsStateWithLifecycle()
    val archivedHabits by viewModel.archivedHabitsWithStats.collectAsStateWithLifecycle()
    val perfectDaySummary by viewModel.perfectDaySummary.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val todayFocusMinutes = remember(focusSessions, todayDateString) {
        focusSessions.filter { it.dateString == todayDateString }.sumOf { it.elapsedSeconds } / 60
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.refreshDateIfChanged()
        onPauseOrDispose { }
    }

    fun navigateTopLevel(route: String) = onNavigateTopLevel(route)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = if (useRail && isTopLevel) 100.dp else 0.dp)
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
                    enterTransition = {
                        val fromRoute = initialState.destination.route
                        val toRoute = targetState.destination.route
                        val fromIdx = TAB_ORDER[fromRoute]
                        val toIdx = TAB_ORDER[toRoute]
                        if (motion.isOff) {
                            fadeIn(motion.fastEffectsSpec())
                        } else if (fromIdx != null && toIdx != null) {
                            val dir = if (toIdx >= fromIdx) 1 else -1
                            slideInHorizontally(motion.fastSpatialSpec()) { dir * (it / 18) } +
                                fadeIn(motion.fastEffectsSpec())
                        } else {
                            slideInHorizontally(motion.fastSpatialSpec()) { it / 12 } +
                                fadeIn(motion.fastEffectsSpec())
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
                            slideOutHorizontally(motion.fastSpatialSpec()) { dir * (it / 18) } +
                                fadeOut(motion.fastEffectsSpec())
                        } else {
                            slideOutHorizontally(motion.fastSpatialSpec()) { -it / 14 } +
                                fadeOut(motion.fastEffectsSpec())
                        }
                    },
                    popEnterTransition = {
                        if (motion.isOff) fadeIn(motion.fastEffectsSpec())
                        else slideInHorizontally(motion.fastSpatialSpec()) { -it / 14 } + fadeIn(motion.fastEffectsSpec())
                    },
                    popExitTransition = {
                        if (motion.isOff) fadeOut(motion.fastEffectsSpec())
                        else slideOutHorizontally(motion.fastSpatialSpec()) { it / 12 } + fadeOut(motion.fastEffectsSpec())
                    }
                ) {
                    composable(Routes.HOME) {
                        val habitsWithStats by viewModel.habitsWithStats.collectAsStateWithLifecycle()
                        val allCompletions by viewModel.completions.collectAsStateWithLifecycle()
                        val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
                        val tasks by viewModel.tasks.collectAsStateWithLifecycle()
                        val waterLogs by viewModel.waterLogs.collectAsStateWithLifecycle()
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
                            onToggleHabitDate = viewModel::toggleHabitOnDate,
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
                            onToggleRoutine = viewModel::toggleRoutineItem,
                            dayCutoffHour = themeConfig.dayCutoffHour,
                            weekStartDay = themeConfig.weekStartDay,
                            showDailyQuotes = themeConfig.showDailyQuotes,
                            showConfetti = themeConfig.showConfetti,
                            compactHabitCards = themeConfig.compactHabitCards,
                            showWeekStripOnCards = themeConfig.showWeekStripOnCards,
                            perfectDaysTotal = perfectDaySummary.perfectDaysTotal,
                            todayFocusMinutes = todayFocusMinutes,
                            onAdjustHabitAmount = viewModel::adjustHabitAmount,
                            onToggleHabitSubstep = viewModel::toggleHabitSubstep,
                            onOpenFocus = { navController.navigate(Routes.FOCUS) }
                        )
                    }

                    composable(Routes.HABITS) {
                        val habitsWithStats by viewModel.habitsWithStats.collectAsStateWithLifecycle()
                        val allCompletions by viewModel.completions.collectAsStateWithLifecycle()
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
                            },
                            weekStartDay = themeConfig.weekStartDay,
                            compactHabitCards = themeConfig.compactHabitCards,
                            showWeekStripOnCards = themeConfig.showWeekStripOnCards,
                            archivedCount = archivedHabits.size,
                            perfectDaySummary = perfectDaySummary,
                            allCompletions = allCompletions,
                            onAdjustHabitAmount = viewModel::adjustHabitAmount,
                            onToggleHabitSubstep = viewModel::toggleHabitSubstep,
                            onReorderHabits = viewModel::reorderHabits,
                            onOpenArchived = { showArchivedDialog = true },
                            onOpenFocus = { navController.navigate(Routes.FOCUS) }
                        )
                    }

                    composable(
                        route = Routes.HABIT_DETAIL,
                        arguments = listOf(navArgument("habitId") { type = NavType.StringType })
                    ) { entry ->
                        val habitsWithStats by viewModel.habitsWithStats.collectAsStateWithLifecycle()
                        val habitNotes by viewModel.habitNotes.collectAsStateWithLifecycle()
                        val habitId = entry.arguments?.getString("habitId").orEmpty()
                        val habitItem = habitsWithStats.firstOrNull { it.habit.id == habitId }
                            ?: archivedHabits.firstOrNull { it.habit.id == habitId }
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
                            onBack = { navController.popBackStack() },
                            weekStartDay = themeConfig.weekStartDay,
                            habitNotes = habitNotes,
                            onAdjustAmount = { delta ->
                                habitItem?.let { viewModel.adjustHabitAmount(it.habit, delta) }
                            },
                            onToggleSubstep = { stepId ->
                                habitItem?.let { viewModel.toggleHabitSubstep(it.habit, stepId) }
                            },
                            onToggleVacation = {
                                habitItem?.let { viewModel.toggleHabitVacation(it.habit) }
                            },
                            onToggleArchive = {
                                habitItem?.let {
                                    viewModel.setHabitArchived(it.habit, !it.habit.isArchived)
                                }
                            },
                            onSaveNote = { date, txt ->
                                habitItem?.let { viewModel.saveHabitNote(it.habit.id, date, txt) }
                            },
                            onDeleteNote = viewModel::deleteHabitNote
                        )
                    }

                    composable(Routes.ROUTINE) {
                        val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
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
                        val tasks by viewModel.tasks.collectAsStateWithLifecycle()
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
                        val waterLogs by viewModel.waterLogs.collectAsStateWithLifecycle()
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

                    composable(Routes.FOCUS) {
                        val habits by viewModel.habits.collectAsStateWithLifecycle()
                        FocusScreen(
                            habits = habits,
                            sessions = focusSessions,
                            todayDateString = todayDateString,
                            dailyGoalMinutes = themeConfig.dailyFocusGoalMinutes,
                            defaultFocusMinutes = themeConfig.focusDefaultTargetMinutes,
                            defaultBreakMinutes = themeConfig.focusDefaultBreakMinutes,
                            defaultRounds = themeConfig.focusDefaultRounds,
                            savedProfiles = themeConfig.focusSavedProfiles,
                            onSaveFocusPreferences = { targetMinutes, breakMinutes, rounds, savedProfiles ->
                                viewModel.updateTheme {
                                    it.copy(
                                        focusDefaultTargetMinutes = targetMinutes,
                                        focusDefaultBreakMinutes = breakMinutes,
                                        focusDefaultRounds = rounds,
                                        focusSavedProfiles = savedProfiles
                                    )
                                }
                            },
                            onDeleteSession = viewModel::deleteFocusSession,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        val wallpaperBusy by viewModel.wallpaperBusy.collectAsStateWithLifecycle()
                        val pendingRestorePreview by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()
                        val backupBusy by viewModel.backupBusy.collectAsStateWithLifecycle()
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
                            archivedHabits = archivedHabits,
                            onUnarchiveHabit = { viewModel.setHabitArchived(it, false) },
                            onImportThirdPartyUri = viewModel::importHabitsFromUri,
                            onConfigureAutoBackup = viewModel::configureAutoBackup,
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

        if (showArchivedDialog) {
            ArchivedHabitsDialog(
                archivedHabits = archivedHabits,
                onUnarchive = {
                    viewModel.setHabitArchived(it, false)
                    if (archivedHabits.size <= 1) showArchivedDialog = false
                },
                onDismiss = { showArchivedDialog = false }
            )
        }
    }
}