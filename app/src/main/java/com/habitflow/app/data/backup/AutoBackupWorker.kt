package com.habitflow.app.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.habitflow.app.data.db.AppDatabase
import com.habitflow.app.data.preferences.ThemePreferencesRepository
import com.habitflow.app.data.repository.HabitFlowRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Offline automatic periodic backup worker writing timestamped HabitFlow JSON snapshots
 * into the user-selected Storage Access Framework folder URI.
 */
class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = ThemePreferencesRepository(applicationContext)
        val config = prefs.themeConfigFlow.first()
        if (config.autoBackupFrequency == "OFF" || config.autoBackupFolderUri.isBlank()) {
            return Result.success()
        }

        return runCatching {
            val treeUri = Uri.parse(config.autoBackupFolderUri)
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val fileName = HabitFlowBackupManager.suggestedFileName()
            val fileUri = DocumentsContract.createDocument(
                applicationContext.contentResolver,
                parentDocUri,
                "application/json",
                fileName
            ) ?: return Result.retry()

            val repo = HabitFlowRepository(AppDatabase.getInstance(applicationContext).habitFlowDao())
            val snap = repo.captureBackupSnapshot()
            val json = HabitFlowBackupManager.exportToJson(
                habits = snap.habits,
                completions = snap.completions,
                routineItems = snap.routineItems,
                tasks = snap.tasks,
                waterLogs = snap.waterLogs,
                themeConfig = config,
                habitNotes = snap.habitNotes,
                focusSessions = snap.focusSessions
            )
            HabitFlowBackupManager.writeBackupToUri(applicationContext, fileUri, json).getOrThrow()
            prefs.updateThemeConfig { it.copy(lastAutoBackupMillis = System.currentTimeMillis()) }
            Result.success()
        }.getOrElse {
            Result.failure()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "habitflow_auto_backup_periodic"

        fun schedule(context: Context, frequency: String) {
            val wm = WorkManager.getInstance(context.applicationContext)
            val intervalHours = when (frequency.uppercase()) {
                "DAILY" -> 24L
                "WEEKLY" -> 24L * 7L
                else -> {
                    wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                    return
                }
            }
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(intervalHours, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
