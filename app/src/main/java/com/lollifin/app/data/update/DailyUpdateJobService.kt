package com.lollifin.app.data.update

import android.app.job.JobParameters
import android.app.job.JobService
import com.lollifin.app.LollifinApp
import com.lollifin.app.data.network.AppNetworkClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Servicio periódico diario (JobScheduler) que comprueba en segundo plano
 * si existe una nueva versión en GitHub y lanza una notificación cuando la encuentra.
 */
class DailyUpdateJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            var needsReschedule = false
            var client: HttpClient? = null
            try {
                val app = applicationContext as? LollifinApp
                val prefs = app?.preferencesRepository
                if (prefs != null) {
                    val settings = prefs.userSettingsFlow.first()
                    if (settings.autoCheckUpdatesDaily) {
                        client = HttpClient(OkHttp) {
                            engine {
                                preconfigured = AppNetworkClient.apiOkHttpClient
                            }
                            install(ContentNegotiation) {
                                json(Json {
                                    ignoreUnknownKeys = true
                                    isLenient = true
                                })
                            }
                        }
                        val res = UpdateScheduler.checkNowAndNotify(
                            context = applicationContext,
                            httpClient = client,
                            preferencesRepository = prefs
                        )
                        needsReschedule = res.isFailure
                    }
                }
            } catch (_: Throwable) {
                needsReschedule = true
            } finally {
                client?.close()
                jobFinished(params, needsReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
