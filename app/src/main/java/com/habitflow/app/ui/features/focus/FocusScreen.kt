@file:OptIn(ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.focus

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitflow.app.data.HabitTimeFormatter
import com.habitflow.app.data.HabitTimeFormatter.FocusProfile
import com.habitflow.app.data.db.FocusSessionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.focus.FocusPhase
import com.habitflow.app.focus.FocusTimerManager
import com.habitflow.app.focus.FocusTimerMode
import com.habitflow.app.ui.components.EditorialScreenHeader
import com.habitflow.app.ui.components.HabitFlowOptionStrip
import com.habitflow.app.ui.components.MetricBadge
import com.habitflow.app.ui.components.OptionStripItem
import com.habitflow.app.ui.components.StreakStatItem
import com.habitflow.app.ui.components.StreakStatPillRow
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassIconButton
import com.habitflow.app.ui.glass.habitFlowScrollEdgeEffect
import com.habitflow.app.ui.theme.LocalDomainColors
import com.habitflow.app.ui.theme.LocalHabitSpacing
import com.habitflow.app.ui.theme.tabular
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private enum class TimerVisualStyle(val id: String, val label: String) {
    RING("RING", "Ring"),
    MINIMAL("MINIMAL", "Minimal"),
    DOTS("DOTS", "Dots")
}

private const val MAX_SAVED_FOCUS_PROFILES = 8

@Composable
fun FocusScreen(
    habits: List<HabitEntity>,
    sessions: List<FocusSessionEntity>,
    todayDateString: String,
    dailyGoalMinutes: Int,
    defaultFocusMinutes: Int = 25,
    defaultBreakMinutes: Int = 5,
    defaultRounds: Int = 4,
    savedProfiles: List<String> = FocusProfile.DEFAULT_PROFILES.map { it.storageKey },
    onSaveFocusPreferences: (
        targetMinutes: Int,
        breakMinutes: Int,
        rounds: Int,
        savedProfiles: List<String>
    ) -> Unit = { _, _, _, _ -> },
    onDeleteSession: (FocusSessionEntity) -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val domain = LocalDomainColors.current
    val spacing = LocalHabitSpacing.current
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val timerState by FocusTimerManager.state.collectAsStateWithLifecycle()
    var visualStyle by rememberSaveable { mutableStateOf(TimerVisualStyle.RING.id) }
    var showCustomTimeSheet by rememberSaveable { mutableStateOf(false) }

    // Hydrate saved user defaults once when opening Focus screen while idle.
    LaunchedEffect(Unit) {
        if (!FocusTimerManager.state.value.isActiveSession) {
            FocusTimerManager.configure(
                targetMinutes = defaultFocusMinutes,
                breakMinutes = defaultBreakMinutes,
                totalRounds = defaultRounds
            )
        }
    }

    // Keep "Ends HH:MM" preview clock current while on Focus screen.
    var nowTickMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerState.targetMinutes, timerState.remainingSeconds, timerState.isRunning) {
        nowTickMillis = System.currentTimeMillis()
        while (true) {
            delay(30_000L)
            nowTickMillis = System.currentTimeMillis()
        }
    }

    val keepAwakeActive = timerState.keepScreenAwake && timerState.isRunning
    DisposableEffect(view, keepAwakeActive) {
        view.keepScreenOn = keepAwakeActive
        onDispose { view.keepScreenOn = false }
    }

    val parsedProfiles = remember(savedProfiles) {
        savedProfiles.mapNotNull { FocusProfile.parse(it) }
            .distinctBy { it.storageKey }
            .ifEmpty { FocusProfile.DEFAULT_PROFILES }
    }
    val currentProfile = FocusProfile(
        targetMinutes = timerState.targetMinutes,
        breakMinutes = timerState.breakMinutes,
        rounds = timerState.totalRounds
    )

    fun applyIdleConfig(
        habitId: String = timerState.linkedHabitId,
        title: String = timerState.linkedTitle,
        targetMinutes: Int = timerState.targetMinutes,
        breakMinutes: Int = timerState.breakMinutes,
        rounds: Int = timerState.totalRounds,
        keepScreenAwake: Boolean = timerState.keepScreenAwake,
        profilesList: List<FocusProfile> = parsedProfiles
    ) {
        FocusTimerManager.configure(
            habitId = habitId,
            title = title,
            targetMinutes = targetMinutes,
            breakMinutes = breakMinutes,
            totalRounds = rounds,
            keepScreenAwake = keepScreenAwake
        )
        val safeTarget = targetMinutes.coerceIn(0, 600)
        val safeBreak = if (safeTarget == 0) 0 else breakMinutes.coerceIn(0, 120)
        val safeRounds = if (safeTarget == 0) 1 else rounds.coerceIn(1, 12)
        onSaveFocusPreferences(
            safeTarget,
            safeBreak,
            safeRounds,
            profilesList.map { it.storageKey }.take(MAX_SAVED_FOCUS_PROFILES)
        )
    }

    val todayMinutes = sessions
        .filter { it.dateString == todayDateString }
        .sumOf { it.elapsedSeconds } / 60

    val clockText = if (timerState.isFlowMode && !timerState.isActiveSession) {
        "∞"
    } else {
        HabitTimeFormatter.formatCountdown(timerState.displaySeconds)
    }

    val dialCaption = when {
        timerState.isFlowMode && !timerState.isActiveSession -> "Open Flowtime • Tap to customize"
        timerState.isFlowMode -> "Elapsed count-up • No limit"
        !timerState.isActiveSession ->
            "${HabitTimeFormatter.formatFocusEndAt(nowTickMillis, timerState.targetMinutes * 60, is24Hour)} • Tap or drag"
        else -> HabitTimeFormatter.formatFocusEndAt(nowTickMillis, timerState.remainingSeconds, is24Hour)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .habitFlowScrollEdgeEffect(),
        contentPadding = PaddingValues(
            start = spacing.screenHorizontal,
            end = spacing.screenHorizontal,
            top = 12.dp,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "focus_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .statusBarsPadding()
            ) {
                EditorialScreenHeader(
                    eyebrow = "TODAY • $todayMinutes/$dailyGoalMinutes MIN GOAL",
                    title = "Focus Timer",
                    leading = {
                        HabitFlowGlassIconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                        }
                    },
                    trailing = {
                        MetricBadge(
                            label = if (todayMinutes >= dailyGoalMinutes) "Goal hit" else "${((todayMinutes * 100f) / dailyGoalMinutes.coerceAtLeast(1)).toInt().coerceIn(0, 100)}%",
                            icon = Icons.Rounded.Timer,
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer
                        )
                    }
                )
            }
        }

        item(key = "focus_style_strip") {
            HabitFlowOptionStrip(
                items = TimerVisualStyle.entries.map { OptionStripItem(it.id, it.label) },
                selectedId = visualStyle,
                onSelect = { visualStyle = it },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item(key = "focus_timer_card") {
            HabitCard(
                modifier = Modifier.widthIn(max = 680.dp),
                useGlassWhenEnabled = true,
                elevated = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val statusBadge = when {
                            timerState.phase == FocusPhase.BREAK -> "BREAK"
                            timerState.phase == FocusPhase.FOCUS && timerState.isFlowMode -> "FLOWING"
                            timerState.phase == FocusPhase.FOCUS -> "FOCUSING"
                            else -> timerState.mode.label.uppercase(Locale.US)
                        }
                        MetricBadge(
                            label = statusBadge,
                            containerColor = if (timerState.phase == FocusPhase.BREAK) cs.tertiaryContainer else cs.primaryContainer,
                            contentColor = if (timerState.phase == FocusPhase.BREAK) cs.onTertiaryContainer else cs.onPrimaryContainer
                        )
                        Text(
                            text = when {
                                timerState.isFlowMode -> "No limit"
                                timerState.mode == FocusTimerMode.POMODORO ->
                                    "Round ${timerState.currentRound}/${timerState.totalRounds} • +${timerState.breakMinutes}m"
                                else -> HabitTimeFormatter.formatDuration(timerState.targetMinutes)
                            },
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = cs.onSurfaceVariant
                        )
                    }

                    // Interactive Visual Dial (tap center to open Custom Setter / Retime; drag ring while idle)
                    val ringColor = if (timerState.phase == FocusPhase.BREAK) cs.tertiary else cs.primary
                    val breakPreviewColor = cs.tertiary.copy(alpha = 0.42f)
                    val trackColor = cs.surfaceContainerHighest.copy(alpha = 0.55f)
                    val dialFraction = if (timerState.isActiveSession) {
                        timerState.progressFraction
                    } else if (timerState.isFlowMode) {
                        1f
                    } else {
                        (timerState.targetMinutes / 120f).coerceIn(0.03f, 1f)
                    }
                    val restArcFraction = if (!timerState.isActiveSession && timerState.mode == FocusTimerMode.POMODORO) {
                        (timerState.breakMinutes / 120f).coerceIn(0f, 1f - dialFraction)
                    } else {
                        0f
                    }

                    val latestState by rememberUpdatedState(timerState)
                    val latestPersist by rememberUpdatedState(::applyIdleConfig)
                    val canDragDial = !timerState.isActiveSession && !timerState.isFlowMode
                    val dragModifier = if (canDragDial) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    latestPersist(
                                        latestState.linkedHabitId,
                                        latestState.linkedTitle,
                                        latestState.targetMinutes,
                                        latestState.breakMinutes,
                                        latestState.totalRounds,
                                        latestState.keepScreenAwake,
                                        parsedProfiles
                                    )
                                },
                                onDragCancel = {
                                    latestPersist(
                                        latestState.linkedHabitId,
                                        latestState.linkedTitle,
                                        latestState.targetMinutes,
                                        latestState.breakMinutes,
                                        latestState.totalRounds,
                                        latestState.keepScreenAwake,
                                        parsedProfiles
                                    )
                                }
                            ) { change, _ ->
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val angle = atan2(dx.toDouble(), -dy.toDouble())
                                val snapped = HabitTimeFormatter.snapFocusDialMinutes(
                                    angleRadians = angle,
                                    currentMinutes = latestState.targetMinutes
                                )
                                if (snapped != latestState.targetMinutes) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    FocusTimerManager.configure(targetMinutes = snapped)
                                }
                            }
                        }
                    } else Modifier

                    when (visualStyle) {
                        TimerVisualStyle.MINIMAL.id -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCustomTimeSheet = true }
                                    .padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = clockText,
                                    style = MaterialTheme.typography.displayLarge.tabular(),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = timerState.linkedTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dialCaption,
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TimerVisualStyle.DOTS.id -> {
                            Box(
                                modifier = Modifier
                                    .size(226.dp)
                                    .then(dragModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val dotCount = 24
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val radius = size.minDimension * 0.43f
                                    val lit = (dialFraction * dotCount).toInt().coerceIn(0, dotCount)
                                    for (i in 0 until dotCount) {
                                        val angle = Math.toRadians((i * (360.0 / dotCount)) - 90.0)
                                        val x = cx + (radius * cos(angle)).toFloat()
                                        val y = cy + (radius * sin(angle)).toFloat()
                                        drawCircle(
                                            color = if (i < lit) ringColor else trackColor,
                                            radius = if (i == (lit - 1).coerceAtLeast(0) && !timerState.isFlowMode) 9.5f else 6.5f,
                                            center = Offset(x, y)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .clickable { showCustomTimeSheet = true }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(clockText, style = MaterialTheme.typography.displayMedium.tabular(), color = cs.onSurface)
                                    Text(
                                        timerState.linkedTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        dialCaption,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = cs.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(226.dp)
                                    .then(dragModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                val sweep = dialFraction * 360f
                                val restSweep = restArcFraction * 360f
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 16.dp.toPx()
                                    val pad = stroke / 2f
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    val radius = (size.minDimension - stroke) / 2f
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(pad, pad),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    if (restSweep > 1f) {
                                        drawArc(
                                            color = breakPreviewColor,
                                            startAngle = -90f + sweep,
                                            sweepAngle = restSweep,
                                            useCenter = false,
                                            topLeft = Offset(pad, pad),
                                            size = arcSize,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = Offset(pad, pad),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    if (!timerState.isActiveSession && !timerState.isFlowMode) {
                                        val headAngle = Math.toRadians((-90f + sweep).toDouble())
                                        val headCenter = Offset(
                                            x = cx + (radius * cos(headAngle)).toFloat(),
                                            y = cy + (radius * sin(headAngle)).toFloat()
                                        )
                                        drawCircle(color = ringColor.copy(alpha = 0.25f), radius = stroke * 0.9f, center = headCenter)
                                        drawCircle(color = cs.surface, radius = stroke * 0.35f, center = headCenter)
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .clickable { showCustomTimeSheet = true }
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(clockText, style = MaterialTheme.typography.displayMedium.tabular(), color = cs.onSurface)
                                    Text(
                                        timerState.linkedTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        dialCaption,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = cs.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Idle Quick Time Adjusters (-5m / Custom Time / +5m)
                    if (!timerState.isActiveSession) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!timerState.isFlowMode) {
                                FilledTonalButton(
                                    onClick = {
                                        val next = (timerState.targetMinutes - 5).coerceAtLeast(1)
                                        applyIdleConfig(targetMinutes = next)
                                    },
                                    enabled = timerState.targetMinutes > 1,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" 5m", style = MaterialTheme.typography.labelLarge.tabular())
                                }
                            }
                            AssistChip(
                                onClick = { showCustomTimeSheet = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = if (timerState.isFlowMode) "Customize Mode" else "Custom Time",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                            if (!timerState.isFlowMode) {
                                FilledTonalButton(
                                    onClick = {
                                        val next = (timerState.targetMinutes + 5).coerceAtMost(600)
                                        applyIdleConfig(targetMinutes = next)
                                    },
                                    enabled = timerState.targetMinutes < 600,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" 5m", style = MaterialTheme.typography.labelLarge.tabular())
                                }
                            }
                        }
                    }

                    // Primary Controls
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!timerState.isActiveSession) {
                            Button(
                                onClick = { FocusTimerManager.start(context) },
                                shape = CircleShape,
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Text(
                                    text = " Start • ${HabitTimeFormatter.formatFocusProfileLabel(currentProfile)}",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (timerState.isRunning) FocusTimerManager.pause(context)
                                    else FocusTimerManager.resume(context)
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(
                                    if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Text(if (timerState.isRunning) " Pause" else " Resume")
                            }
                            if (timerState.phase == FocusPhase.BREAK) {
                                FilledTonalButton(
                                    onClick = { FocusTimerManager.skipBreak(context) },
                                    shape = CircleShape,
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" Skip")
                                }
                            } else if (!timerState.isFlowMode) {
                                FilledTonalButton(
                                    onClick = { FocusTimerManager.addOneMinute(context) },
                                    shape = CircleShape,
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("1m")
                                }
                            }
                            FilledTonalButton(
                                onClick = { showCustomTimeSheet = true },
                                shape = CircleShape,
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Retime")
                            }
                            TextButton(
                                onClick = { FocusTimerManager.finishAndSave(context, markComplete = true) },
                                colors = ButtonDefaults.textButtonColors(contentColor = cs.error)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Finish")
                            }
                        }
                    }
                }
            }
        }

        if (!timerState.isActiveSession) {
            item(key = "focus_summary_pills") {
                val goalPct = ((todayMinutes * 100f) / dailyGoalMinutes.coerceAtLeast(1)).toInt().coerceIn(0, 100)
                StreakStatPillRow(
                    items = listOf(
                        StreakStatItem(
                            icon = Icons.Rounded.Schedule,
                            value = if (todayMinutes > 0) HabitTimeFormatter.formatDuration(todayMinutes) else "0m",
                            label = "Today",
                            tint = cs.primary
                        ),
                        StreakStatItem(
                            icon = Icons.Rounded.CheckCircle,
                            value = "$goalPct%",
                            label = "Daily Goal",
                            tint = if (goalPct >= 100) domain.success else domain.focus
                        ),
                        StreakStatItem(
                            icon = Icons.Rounded.History,
                            value = "${sessions.count { it.completed }}",
                            label = "Completed",
                            tint = domain.warning
                        )
                    ),
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }

            item(key = "focus_config_card") {
                HabitCard(
                    modifier = Modifier.widthIn(max = 680.dp),
                    useGlassWhenEnabled = true
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Session Setup", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            TextButton(onClick = { showCustomTimeSheet = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Custom Set")
                            }
                        }

                        // Mode selector: Timer / Pomodoro / Flowtime
                        HabitFlowOptionStrip(
                            items = FocusTimerMode.entries.map { OptionStripItem(it.name, it.label) },
                            selectedId = timerState.mode.name,
                            onSelect = { selected ->
                                val mode = runCatching { FocusTimerMode.valueOf(selected) }.getOrDefault(FocusTimerMode.TIMER)
                                when (mode) {
                                    FocusTimerMode.TIMER -> {
                                        val mins = timerState.lastTimedMinutes.coerceIn(1, 600)
                                        applyIdleConfig(targetMinutes = mins, breakMinutes = 0, rounds = 1)
                                    }
                                    FocusTimerMode.POMODORO -> {
                                        val mins = timerState.lastTimedMinutes.coerceIn(1, 600)
                                        val brk = timerState.breakMinutes.takeIf { it > 0 } ?: timerState.lastPomodoroBreakMinutes.coerceAtLeast(5)
                                        val rds = if (timerState.breakMinutes > 0) timerState.totalRounds else timerState.lastPomodoroRounds.coerceAtLeast(2)
                                        applyIdleConfig(targetMinutes = mins, breakMinutes = brk, rounds = rds)
                                    }
                                    FocusTimerMode.FLOW -> {
                                        applyIdleConfig(targetMinutes = 0, breakMinutes = 0, rounds = 1)
                                    }
                                }
                            }
                        )

                        // Streak-style Saved Quick Presets + "+ Save Preset" pill
                        Text("Saved Presets", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(parsedProfiles, key = { it.storageKey }) { profile ->
                                val selected = profile == currentProfile
                                val icon = when {
                                    profile.safeTarget == 0 -> Icons.Rounded.AllInclusive
                                    profile.safeBreak > 0 -> Icons.Rounded.Repeat
                                    else -> Icons.Rounded.Timer
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        applyIdleConfig(
                                            targetMinutes = profile.safeTarget,
                                            breakMinutes = profile.safeBreak,
                                            rounds = profile.safeRounds
                                        )
                                    },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(HabitTimeFormatter.formatFocusProfileLabel(profile)) },
                                    trailingIcon = if (selected && parsedProfiles.size > 1) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove preset",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable {
                                                        val updated = parsedProfiles.filterNot { it == profile }
                                                        onSaveFocusPreferences(
                                                            timerState.targetMinutes,
                                                            timerState.breakMinutes,
                                                            timerState.totalRounds,
                                                            updated.map { it.storageKey }
                                                        )
                                                    }
                                            )
                                        }
                                    } else null
                                )
                            }
                            if (currentProfile !in parsedProfiles && parsedProfiles.size < MAX_SAVED_FOCUS_PROFILES) {
                                item(key = "save_custom_preset") {
                                    Surface(
                                        onClick = {
                                            val updated = (parsedProfiles + currentProfile)
                                                .distinctBy { it.storageKey }
                                                .take(MAX_SAVED_FOCUS_PROFILES)
                                            onSaveFocusPreferences(
                                                timerState.targetMinutes,
                                                timerState.breakMinutes,
                                                timerState.totalRounds,
                                                updated.map { it.storageKey }
                                            )
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.45f)),
                                        color = Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                            Text("Save Preset", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                                        }
                                    }
                                }
                            }
                        }

                        if (!timerState.isFlowMode) {
                            val focusOptions = listOf(10, 15, 25, 45, 60, 90)
                            Text("Focus Duration", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                focusOptions.forEach { fMin ->
                                    FilterChip(
                                        selected = timerState.targetMinutes == fMin,
                                        onClick = { applyIdleConfig(targetMinutes = fMin) },
                                        label = { Text(HabitTimeFormatter.formatDuration(fMin)) }
                                    )
                                }
                                val isCustomFocus = timerState.targetMinutes !in focusOptions
                                FilterChip(
                                    selected = isCustomFocus,
                                    onClick = { showCustomTimeSheet = true },
                                    label = {
                                        Text(
                                            if (isCustomFocus) {
                                                "Custom: ${HabitTimeFormatter.formatDuration(timerState.targetMinutes)}"
                                            } else {
                                                "Custom…"
                                            }
                                        )
                                    }
                                )
                            }

                            if (timerState.mode == FocusTimerMode.POMODORO) {
                                val breakOptions = listOf(5, 10, 15, 20)
                                Text("Break Duration", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    breakOptions.forEach { bMin ->
                                        FilterChip(
                                            selected = timerState.breakMinutes == bMin,
                                            onClick = { applyIdleConfig(breakMinutes = bMin) },
                                            label = { Text("${bMin}m") }
                                        )
                                    }
                                    val isCustomBreak = timerState.breakMinutes !in breakOptions
                                    FilterChip(
                                        selected = isCustomBreak,
                                        onClick = { showCustomTimeSheet = true },
                                        label = {
                                            Text(if (isCustomBreak) "Custom: ${timerState.breakMinutes}m" else "Custom…")
                                        }
                                    )
                                }

                                val roundOptions = listOf(1, 2, 4, 6)
                                Text("Rounds", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    roundOptions.forEach { rounds ->
                                        FilterChip(
                                            selected = timerState.totalRounds == rounds,
                                            onClick = { applyIdleConfig(rounds = rounds) },
                                            label = { Text("${rounds}x") }
                                        )
                                    }
                                    val isCustomRounds = timerState.totalRounds !in roundOptions
                                    FilterChip(
                                        selected = isCustomRounds,
                                        onClick = { showCustomTimeSheet = true },
                                        label = {
                                            Text(if (isCustomRounds) "Custom: ${timerState.totalRounds}x" else "Custom…")
                                        }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Flowtime runs without a countdown cap. Tap Custom Set above to switch back to Timer or Pomodoro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }

                        Text("Link to Habit (auto-completes on finish)", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                val selected = timerState.linkedHabitId.isEmpty()
                                FilterChip(
                                    selected = selected,
                                    onClick = { FocusTimerManager.configure(habitId = "", title = "Deep Focus") },
                                    label = { Text("Free Focus") }
                                )
                            }
                            items(habits.filter { !it.isArchived }, key = { it.id }) { h ->
                                val selected = timerState.linkedHabitId == h.id
                                val durationTag = if (h.durationMinutes > 0) " • ${HabitTimeFormatter.formatDuration(h.durationMinutes)}" else ""
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (h.durationMinutes in 1..600) {
                                            applyIdleConfig(
                                                habitId = h.id,
                                                title = h.title,
                                                targetMinutes = h.durationMinutes
                                            )
                                        } else {
                                            FocusTimerManager.configure(habitId = h.id, title = h.title)
                                        }
                                    },
                                    label = { Text("${h.title}$durationTag", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Keep screen awake while timing", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            Switch(
                                checked = timerState.keepScreenAwake,
                                onCheckedChange = { FocusTimerManager.configure(keepScreenAwake = it) }
                            )
                        }
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item(key = "focus_history_header") {
                Text(
                    text = "Recent Sessions (${sessions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                )
            }
            items(sessions.take(25), key = { it.id }) { session ->
                HabitCard(
                    modifier = Modifier.widthIn(max = 680.dp),
                    useGlassWhenEnabled = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.label.ifBlank { "Deep Focus" },
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface
                            )
                            val mins = (session.elapsedSeconds / 60).coerceAtLeast(1)
                            Text(
                                text = "${session.dateString} • ${HabitTimeFormatter.formatDuration(mins)} ${if (session.completed) "• Completed" else "• Saved"}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = cs.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteSession(session) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete session", tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCustomTimeSheet) {
        FocusCustomTimeSheet(
            initialMode = timerState.mode,
            initialFocusMinutes = if (timerState.targetMinutes > 0) timerState.targetMinutes else timerState.lastTimedMinutes,
            initialBreakMinutes = timerState.breakMinutes,
            initialRounds = timerState.totalRounds,
            isActiveSession = timerState.isActiveSession,
            isBreakPhase = timerState.phase == FocusPhase.BREAK,
            canSavePreset = parsedProfiles.size < MAX_SAVED_FOCUS_PROFILES,
            onDismiss = { showCustomTimeSheet = false },
            onApply = { _, targetMin, breakMin, rounds, savePreset ->
                showCustomTimeSheet = false
                if (timerState.isActiveSession) {
                    FocusTimerManager.retime(
                        context = context,
                        targetMinutes = targetMin,
                        breakMinutes = breakMin,
                        totalRounds = rounds
                    )
                } else {
                    val newProfile = FocusProfile(targetMin, breakMin, rounds)
                    val updatedProfiles = if (savePreset) {
                        (parsedProfiles + newProfile)
                            .distinctBy { it.storageKey }
                            .take(MAX_SAVED_FOCUS_PROFILES)
                    } else parsedProfiles
                    applyIdleConfig(
                        targetMinutes = targetMin,
                        breakMinutes = breakMin,
                        rounds = rounds,
                        profilesList = updatedProfiles
                    )
                }
            }
        )
    }
}
