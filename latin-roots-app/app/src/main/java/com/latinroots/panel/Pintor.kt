package com.latinroots.panel

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews

object Pintor {
    val COLORES = intArrayOf(
        0xFF00E5FF.toInt(), // cian
        0xFFFFD600.toInt(), // amarillo
        0xFFFF4081.toInt(), // rosa
        0xFF76FF03.toInt(), // lima
        0xFFFF9100.toInt()  // naranja
    )

    fun todos(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, ClasesWidget::class.java))
        if (ids.isEmpty()) return
        for (id in ids) mgr.updateAppWidget(id, vistas(ctx, id))
        mgr.notifyAppWidgetViewDataChanged(ids, R.id.flipper)
    }

    private fun vistas(ctx: Context, id: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget)

        val data = Calculos.data(ctx)
        rv.setTextViewText(R.id.titulo, Calculos.tituloHoy(data))
        rv.setTextViewText(R.id.estado, Calculos.textoEstado(ctx))

        if (data == null) {
            rv.setViewVisibility(R.id.badge, View.GONE)
        } else {
            val n = Calculos.atrasados(data)
            rv.setViewVisibility(R.id.badge, View.VISIBLE)
            if (n > 0) {
                rv.setTextViewText(R.id.badge, if (n == 1) "⚠️ 1 atrasado" else "⚠️ $n atrasados")
                rv.setInt(R.id.badge, "setBackgroundResource", R.drawable.badge_rojo)
                rv.setTextColor(R.id.badge, 0xFFFFFFFF.toInt())
            } else {
                rv.setTextViewText(R.id.badge, "✓ Al día")
                rv.setInt(R.id.badge, "setBackgroundResource", R.drawable.badge_verde)
                rv.setTextColor(R.id.badge, 0xFF000000.toInt())
            }
        }

        // Carrusel
        val svc = Intent(ctx, ClasesService::class.java)
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
        rv.setRemoteAdapter(R.id.flipper, svc)

        // Tocar tarjeta o cabecera abre la app
        val abrir = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        rv.setPendingIntentTemplate(R.id.flipper, abrir)
        rv.setOnClickPendingIntent(R.id.logo, abrir)
        rv.setOnClickPendingIntent(R.id.titulo, abrir)

        // Boton de refrescar
        val refrescar = PendingIntent.getBroadcast(
            ctx, 1,
            Intent(ctx, ClasesWidget::class.java).setAction(ClasesWidget.ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.refrescar, refrescar)
        return rv
    }
}
