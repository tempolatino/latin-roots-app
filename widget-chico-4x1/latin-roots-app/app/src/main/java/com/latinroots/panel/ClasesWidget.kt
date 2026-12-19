package com.latinroots.panel

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

open class ClasesWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH = "com.latinroots.panel.REFRESH"

        fun pedirRefresco(ctx: Context) {
            ctx.sendBroadcast(Intent(ctx, ClasesWidget::class.java).setAction(ACTION_REFRESH))
        }
    }

    // Pinta rapido con lo que ya hay guardado.
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Pintor.todos(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED ->
                descargarYPintar(context, intent.action == ACTION_REFRESH)
        }
    }

    private fun descargarYPintar(context: Context, manual: Boolean) {
        val app = context.applicationContext
        if (manual) {
            Repo.setEstado(app, "actualizando")
            Pintor.todos(app)
        }
        val pendiente = goAsync()
        Thread {
            try {
                Repo.descargar(app)
                Pintor.todos(app)
            } finally {
                pendiente.finish()
            }
        }.start()
    }
}
