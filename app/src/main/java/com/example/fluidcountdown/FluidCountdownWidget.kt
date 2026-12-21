package com.example.fluidcountdown

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class FluidCountdownWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
        scheduleRefresh(context)
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_DATE_CHANGED) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(android.content.ComponentName(context, FluidCountdownWidget::class.java))
                .forEach { updateWidget(context, manager, it) }
        }
    }

    companion object {
        private const val START_YEAR = 2026
        private const val START_MONTH = 12 // Calendar-style month number (1-12)
        private const val START_DAY = 2
        private const val END_YEAR = 2027
        private const val END_MONTH = 2
        private const val END_DAY = 2

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val start = localMidnight(START_YEAR, START_MONTH, START_DAY)
            val end = localMidnight(END_YEAR, END_MONTH, END_DAY)
            val now = System.currentTimeMillis()
            val total = (end - start).coerceAtLeast(1L)
            val remainingMs = (end - now).coerceAtLeast(0L)
            val remaining = ((end - now).toDouble() / total).coerceIn(0.0, 1.0)
            val elapsed = 1.0 - remaining

            val days = remainingMs / 86_400_000L
            val hours = (remainingMs % 86_400_000L) / 3_600_000L
            val minutes = (remainingMs % 3_600_000L) / 60_000L

            val views = RemoteViews(context.packageName, R.layout.widget_fluid_countdown)
            views.setImageViewBitmap(R.id.fluid_circle, renderLiquid(remaining, now))
            views.setTextViewText(R.id.days, String.format(Locale.US, "%02d DAYS", days))
            views.setTextViewText(R.id.hours, String.format(Locale.US, "%02d HRS", hours))
            views.setTextViewText(R.id.minutes, String.format(Locale.US, "%02d MIN", minutes))

            val percent = String.format(Locale.US, "%.1f%%", remaining * 100.0)
            val center = if (now < start) "STARTING SOON" else if (now >= end) "COMPLETE" else percent
            views.setTextViewText(R.id.remaining_label, "TIME REMAINING  •  $center")
            manager.updateAppWidget(id, views)
        }

        private fun localMidnight(year: Int, month: Int, day: Int): Long {
            return java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.YEAR, year)
                set(java.util.Calendar.MONTH, month - 1)
                set(java.util.Calendar.DAY_OF_MONTH, day)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        private fun renderLiquid(remaining: Double, now: Long): Bitmap {
            val size = 660
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val cx = size / 2f
            val cy = size / 2f
            val radius = 294f
            val p = Paint(Paint.ANTI_ALIAS_FLAG)

            // Outer glass rings
            p.color = Color.rgb(27, 48, 73)
            canvas.drawCircle(cx, cy, 321f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 5f
            p.color = Color.rgb(116, 170, 207)
            canvas.drawCircle(cx, cy, 318f, p)
            p.strokeWidth = 2f
            p.color = Color.argb(95, 183, 220, 255)
            canvas.drawCircle(cx, cy, 301f, p)
            p.style = Paint.Style.FILL

            // Dark glass interior
            p.color = Color.rgb(17, 31, 51)
            canvas.drawCircle(cx, cy, radius, p)

            val clip = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
            val save = canvas.save()
            canvas.clipPath(clip)

            val level = (1.0 - remaining).toFloat()
            val surfaceY = (cy + radius - 2f) - level * (radius * 2f)
            val redMode = remaining <= 0.25
            val c1 = if (redMode) Color.rgb(255, 80, 83) else Color.rgb(57, 225, 239)
            val c2 = if (redMode) Color.rgb(244, 48, 74) else Color.rgb(40, 124, 249)
            val c3 = if (redMode) Color.rgb(161, 35, 82) else Color.rgb(111, 75, 225)

            // Liquid body with animated-looking wave contour (stable on widget refresh)
            val phase = (now / 9000.0).toFloat()
            val wave = Path().apply {
                moveTo(0f, surfaceY)
                for (x in 0..size step 5) {
                    val xf = x.toFloat()
                    val y = surfaceY + sin(xf / 48f + phase) * 7f +
                        sin(xf / 24f + phase * 0.72f) * 2.5f
                    lineTo(xf, y)
                }
                lineTo(size.toFloat(), size.toFloat())
                lineTo(0f, size.toFloat())
                close()
            }
            p.shader = android.graphics.LinearGradient(
                80f, surfaceY, size - 60f, size.toFloat(),
                intArrayOf(c1, c2, c3), null, android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawPath(wave, p)
            p.shader = null

            // Soft highlight along the liquid surface
            val highlight = Path().apply {
                for (x in 0..size step 5) {
                    val xf = x.toFloat()
                    val y = surfaceY + sin(xf / 48f + phase) * 7f +
                        sin(xf / 24f + phase * 0.72f) * 2.5f
                    if (x == 0) moveTo(xf, y) else lineTo(xf, y)
                }
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4f
            p.color = Color.argb(175, 220, 250, 255)
            canvas.drawPath(highlight, p)
            p.style = Paint.Style.FILL

            // Bubbles
            p.color = Color.argb(85, 220, 250, 255)
            val bubbles = arrayOf(
                floatArrayOf(155f, 470f, 7f), floatArrayOf(480f, 510f, 5f),
                floatArrayOf(390f, 420f, 4f), floatArrayOf(230f, 550f, 3f),
                floatArrayOf(520f, 350f, 4f)
            )
            bubbles.forEach { b ->
                if (b[1] > surfaceY + 15f) canvas.drawCircle(b[0], b[1], b[2], p)
            }
            canvas.restoreToCount(save)

            // Centered percentage and descriptor
            p.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            p.textAlign = Paint.Align.CENTER
            p.setShadowLayer(8f, 0f, 2f, Color.BLACK)
            p.color = Color.WHITE
            p.textSize = 91f
            val label = String.format(Locale.US, "%.1f%%", remaining * 100.0)
            canvas.drawText(label, cx, cy + 20f, p)
            p.clearShadowLayer()
            p.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            p.textSize = 24f
            p.color = Color.rgb(220, 237, 255)
            canvas.drawText("TIME LEFT", cx, cy + 61f, p)

            return bitmap
        }

        private fun scheduleRefresh(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "fluid_countdown_refresh",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
