package com.habitflow.app

import android.app.Application
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.data.repository.HabitFlowRepository
import com.habitflow.app.notification.ReminderScheduler

/**
 * Lean single-module Application holding HabitFlow's manual dependency container
 * (Room database, unified repository, and DataStore theme preferences).
 */
class HabitFlowApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var repository: HabitFlowRepository
        private set
    lateinit var themePreferences: ThemePreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = HabitFlowRepository(database.habitFlowDao())
        themePreferences = ThemePreferencesRepository(this)
        ReminderScheduler.ensureNotificationChannel(this)
    }
}
