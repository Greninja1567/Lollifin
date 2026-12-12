package com.lollifin.app.data.update

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.lollifin.app.data.cache.AppDiskCache
import com.lollifin.app.data.preferences.UserPreferencesRepository
import io.ktor.client.HttpClient
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

@Serializable
data class PendingUpdateInfo(
    val latestVersionName: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long? = null,
    val sourceLabel: String,
    val detectedAtMs: Long = System.currentTimeMillis()
)

object UpdateScheduler {
    private const val TAG = "UpdateScheduler"
    private const val JOB_ID = 4201
    private const val PENDING_UPDATE_CACHE_KEY = "pending_github_update"
    const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // Cada 24 horas
    private const val FLEX_INTERVAL_MS = 3L * 60L * 60L * 1000L

    fun syncSchedule(context: Context, enabled: Boolean) {
        if (enabled) {
            scheduleDailyCheck(context)
        } else {
            cancelDailyCheck(context)
        }
    }

    fun scheduleDailyCheck(context: Context) {
        try {
            val appContext = context.applicationContext
            UpdateNotificationHelper.ensureChannel(appContext)
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return

            val component = ComponentName(appContext, DailyUpdateJobService::class.java)
            val jobInfo = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(CHECK_INTERVAL_MS, FLEX_INTERVAL_MS)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build()

            scheduler.schedule(jobInfo)
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo programar la búsqueda diaria de actualizaciones", t)
        }
    }

    fun cancelDailyCheck(context: Context) {
        try {
            val scheduler = context.applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            scheduler.cancel(JOB_ID)
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo cancelar la búsqueda diaria de actualizaciones", t)
        }
    }

    suspend fun getValidPendingUpdate(context: Context): PendingUpdateInfo? {
        val cached = AppDiskCache.read<PendingUpdateInfo>(PENDING_UPDATE_CACHE_KEY) ?: return null
        if (cached.latestVersionName.isBlank()) return null
        val installed = GitHubUpdateChecker.getInstalledVersion(context)
        val isStillNewer = GitHubUpdateChecker.isNewerVersion(cached.latestVersionName, installed.versionName)
        if (!isStillNewer) {
            AppDiskCache.write(PENDING_UPDATE_CACHE_KEY, PendingUpdateInfo("", "", "", "", sourceLabel = ""))
            return null
        }
        return cached
    }

    suspend fun checkNowAndNotify(
        context: Context,
        httpClient: HttpClient,
        preferencesRepository: UserPreferencesRepository
    ): Result<PendingUpdateInfo?> {
        val checker = GitHubUpdateChecker(httpClient)
        val result = checker.checkForUpdates(context)
        val now = System.currentTimeMillis()

        return result.map { checkResult ->
            preferencesRepository.recordUpdateCheck(now)
            when (checkResult) {
                is AppUpdateCheckResult.UpdateAvailable -> {
                    val pending = PendingUpdateInfo(
                        latestVersionName = checkResult.latestVersionName,
                        title = checkResult.title,
                        notes = checkResult.notes,
                        pageUrl = checkResult.pageUrl,
                        apkDownloadUrl = checkResult.apkDownloadUrl,
                        apkSizeBytes = checkResult.apkSizeBytes,
                        sourceLabel = checkResult.sourceLabel,
                        detectedAtMs = now
                    )
                    AppDiskCache.write(PENDING_UPDATE_CACHE_KEY, pending)

                    val settings = preferencesRepository.userSettingsFlow.first()
                    if (settings.lastNotifiedUpdateVersion != checkResult.latestVersionName) {
                        UpdateNotificationHelper.showUpdateAvailableNotification(
                            context = context,
                            latestVersionName = checkResult.latestVersionName,
                            title = checkResult.title,
                            notes = checkResult.notes
                        )
                        preferencesRepository.setLastNotifiedUpdateVersion(checkResult.latestVersionName)
                    }
                    pending
                }

                is AppUpdateCheckResult.UpToDate -> {
                    AppDiskCache.write(PENDING_UPDATE_CACHE_KEY, PendingUpdateInfo("", "", "", "", sourceLabel = ""))
                    null
                }
            }
        }
    }
}
