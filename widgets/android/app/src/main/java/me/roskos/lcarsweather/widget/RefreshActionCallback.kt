package me.roskos.lcarsweather.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.roskos.lcarsweather.data.WeatherFetcher
import me.roskos.lcarsweather.data.WidgetStore

class RefreshActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            val config = WidgetStore.readConfig(context)
            val result = runCatching {
                val snap = WeatherFetcher.refreshSnapshot(config)
                WidgetStore.saveSnapshot(context, snap)
            }
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.message ?: "Refresh failed"
                WidgetStore.saveError(context, msg)
            }
            LcarsWeatherWidget().updateAll(context)
        }
    }
}
