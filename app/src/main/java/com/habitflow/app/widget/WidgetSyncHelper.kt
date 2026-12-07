package com.habitflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.habitflow.app.HabitFlowApp
import com.habitflow.app.MainActivity
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordinates debounced, off-main-thread synchronization between HabitFlow's Room/DataStore
 * repositories and pinned Android home screen AppWidgets.
 */
object WidgetSyncHelper {

    const val EXTRA_OPEN_TAB = "extra_habitflow_open_tab"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var syncJob: Job? = null

    fun notifyAllWidgets(context: Context) {
        val appContext = context.applicationContext
        syncJob?.cancel()
        syncJob = syncScope.launch {
            delay(60L)
            val manager = AppWidgetManager.getInstance(appContext)
            refreshIfActive(manager, appContext, WaterWidgetProvider::class.java) {
                WaterWidgetProvider.refreshAll(appContext)
            }
            refreshIfActive(manager, appContext, HabitsWidgetProvider::class.java) {
                HabitsWidgetProvider.refreshAll(appContext)
            }
            refreshIfActive(manager, appContext, StatsWidgetProvider::class.java) {
                StatsWidgetProvider.refreshAll(appContext)
            }
            refreshIfActive(manager, appContext, HeatmapWidgetProvider::class.java) {
                HeatmapWidgetProvider.refreshAll(appContext)
            }
            refreshIfActive(manager, appContext, TodosWidgetProvider::class.java) {
                TodosWidgetProvider.refreshAll(appContext)
            }
        }
    }

    private suspend inline fun refreshIfActive(
        manager: AppWidgetManager,
        context: Context,
        providerClass: Class<*>,
        crossinline block: suspend () -> Unit
    ) {
        if (manager.getAppWidgetIds(ComponentName(context, providerClass)).isNotEmpty()) {
            runCatching { block() }
        }
    }

    fun themePreferences(context: Context): ThemePreferencesRepository {
        val app = context.applicationContext as? HabitFlowApp
        return app?.themePreferences ?: ThemePreferencesRepository(context.applicationContext)
    }

    fun openTabPendingIntent(
        context: Context,
        route: String,
        requestCode: Int
    ): PendingIntent {
        val appContext = context.applicationContext
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, route)
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun requestPinWidget(
        context: Context,
        providerClass: Class<*>,
        onResult: (supported: Boolean) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onResult(false)
            return
        }
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            onResult(false)
            return
        }
        val provider = ComponentName(context, providerClass)
        val accepted = runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
        onResult(accepted)
    }
}
