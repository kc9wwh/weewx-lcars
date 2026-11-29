package me.roskos.lcarsweather.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.roskos.lcarsweather.data.WeatherFetcher
import me.roskos.lcarsweather.data.WidgetStore
import me.roskos.lcarsweather.widget.LcarsWeatherWidget
import java.util.concurrent.TimeUnit

class WeatherUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val config = WidgetStore.readConfig(applicationContext)
        val outcome = runCatching {
            val snap = WeatherFetcher.refreshSnapshot(config)
            WidgetStore.saveSnapshot(applicationContext, snap)
        }
        if (outcome.isFailure) {
            val msg = outcome.exceptionOrNull()?.message ?: "Unable to fetch telemetry"
            WidgetStore.saveError(applicationContext, msg)
        }
        LcarsWeatherWidget().updateAll(applicationContext)
        if (outcome.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "lcars_weather_periodic"
        private const val IMMEDIATE_WORK_NAME = "lcars_weather_immediate"

        fun schedulePeriodic(context: Context, refreshMinutes: Int) {
            val interval = refreshMinutes.coerceIn(15, 180).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherUpdateWorker>(interval, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<WeatherUpdateWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
