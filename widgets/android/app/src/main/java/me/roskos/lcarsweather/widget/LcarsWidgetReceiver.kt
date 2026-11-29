package me.roskos.lcarsweather.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import me.roskos.lcarsweather.worker.WeatherUpdateWorker

class LcarsWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = LcarsWeatherWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WeatherUpdateWorker.schedulePeriodic(context, 15)
        WeatherUpdateWorker.enqueueImmediate(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WeatherUpdateWorker.schedulePeriodic(context, 15)
        WeatherUpdateWorker.enqueueImmediate(context)
    }
}
