package com.habitflow.app.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.habitflow.app.MainActivity
import com.habitflow.app.R
import com.habitflow.app.data.HabitTimeFormatter

/**
 * Foreground service keeping Focus / Pomodoro countdowns visible and interactive from the
 * Android notification shade while the user works or locks their screen.
 */
class FocusTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE -> FocusTimerManager.pause(this)
            ACTION_RESUME -> FocusTimerManager.resume(this)
            ACTION_STOP -> {
                FocusTimerManager.finishAndSave(this, markComplete = false)
                stopSelfSafe()
                return START_NOT_STICKY
            }
            else -> {
                val state = FocusTimerManager.state.value
                if (!state.isActiveSession) {
                    stopSelfSafe()
                    return START_NOT_STICKY
                }
                ensureChannel(this)
                val notification = buildNotification(this, state)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_STICKY
    }

    private fun stopSelfSafe() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    companion object {
        const val CHANNEL_ID = "habitflow_focus_timer_v1"
        const val NOTIFICATION_ID = 7301
        const val ACTION_SYNC = "com.habitflow.app.focus.SYNC"
        const val ACTION_PAUSE = "com.habitflow.app.focus.PAUSE"
        const val ACTION_RESUME = "com.habitflow.app.focus.RESUME"
        const val ACTION_STOP = "com.habitflow.app.focus.STOP"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Focus Timer",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Live focus and Pomodoro countdown timer"
                        setShowBadge(false)
                    }
                )
            }
        }

        fun refreshNotificationIfRunning(context: Context, state: FocusTimerUiState) {
            if (!state.isActiveSession) return
            ensureChannel(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            runCatching { nm.notify(NOTIFICATION_ID, buildNotification(context, state)) }
        }

        fun buildNotification(context: Context, state: FocusTimerUiState): Notification {
            val clock = HabitTimeFormatter.formatCountdown(state.displaySeconds)
            val phaseLabel = when {
                state.isFlowMode -> "${state.linkedTitle} • Flowtime"
                state.phase == FocusPhase.BREAK -> "Break • Round ${state.currentRound}/${state.totalRounds}"
                state.mode == FocusTimerMode.POMODORO -> "${state.linkedTitle} • Round ${state.currentRound}/${state.totalRounds}"
                else -> "${state.linkedTitle} • Timer"
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(com.habitflow.app.widget.WidgetSyncHelper.EXTRA_OPEN_TAB, com.habitflow.app.Routes.FOCUS)
            }
            val openPending = PendingIntent.getActivity(
                context,
                7300,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val toggleIntent = Intent(context, FocusTimerService::class.java).apply {
                action = if (state.isRunning) ACTION_PAUSE else ACTION_RESUME
            }
            val togglePending = PendingIntent.getService(
                context,
                7302,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val stopIntent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                context,
                7303,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle("$clock  •  ${state.phase.label}")
                .setContentText(phaseLabel)
                .setOngoing(state.isRunning)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openPending)
                .addAction(0, if (state.isRunning) "Pause" else "Resume", togglePending)
                .addAction(0, "Stop", stopPending)
                .build()
        }
    }
}
