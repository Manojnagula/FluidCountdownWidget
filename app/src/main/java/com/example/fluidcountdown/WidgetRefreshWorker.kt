package com.example.fluidcountdown

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WidgetRefreshWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    override fun doWork(): Result {
        val manager = AppWidgetManager.getInstance(applicationContext)
        val component = ComponentName(applicationContext, FluidCountdownWidget::class.java)
        manager.getAppWidgetIds(component).forEach {
            FluidCountdownWidget.updateWidget(applicationContext, manager, it)
        }
        return Result.success()
    }
}
