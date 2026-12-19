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

        val grandes = mgr.getAppWidgetIds(ComponentName(ctx, ClasesWidget::class.java))
        for (id in grandes) mgr.updateAppWidget(id, vistas(ctx, id))
        if (grandes.isNotEmpty()) mgr.notifyAppWidgetViewDataChanged(grandes, R.id.flipper)

        val chicos = mgr.getAppWidgetIds(ComponentName(ctx, ClasesWidgetChico::class.java))
        for (id in chicos) mgr.updateAppWidget(id, vistasChico(ctx, id))
        if (chicos.isNotEmpty()) mgr.notifyAppWidgetViewDataChanged(chicos, R.id.flipper)
    }

    private fun abrirApp(ctx: Context): PendingIntent =
        PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

    private fun botonRefrescar(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 1,
            Intent(ctx, ClasesWidget::class.java).setAction(ClasesWidget.ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun adaptador(ctx: Context, id: Int, chico: Boolean): Intent {
        val svc = Intent(ctx, ClasesService::class.java)
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        svc.putExtra("chico", chico)
        svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
        return svc
    }

    // ---------- Widget grande (4x2) ----------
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

        rv.setRemoteAdapter(R.id.flipper, adaptador(ctx, id, false))
        val abrir = abrirApp(ctx)
        rv.setPendingIntentTemplate(R.id.flipper, abrir)
        rv.setOnClickPendingIntent(R.id.logo, abrir)
        rv.setOnClickPendingIntent(R.id.titulo, abrir)
        rv.setOnClickPendingIntent(R.id.refrescar, botonRefrescar(ctx))
        return rv
    }

    // ---------- Widget chico (4x1) ----------
    private fun vistasChico(ctx: Context, id: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_chico)

        val data = Calculos.data(ctx)
        val estado = Repo.prefs(ctx).getString("estado", "")
        if (estado == "pin" || estado == "sin_pin") {
            rv.setViewVisibility(R.id.badge, View.VISIBLE)
            rv.setTextViewText(R.id.badge, "🔑 PIN")
            rv.setInt(R.id.badge, "setBackgroundResource", R.drawable.badge_rojo)
            rv.setTextColor(R.id.badge, 0xFFFFFFFF.toInt())
        } else if (data == null) {
            rv.setViewVisibility(R.id.badge, View.GONE)
        } else {
            val n = Calculos.atrasados(data)
            rv.setViewVisibility(R.id.badge, View.VISIBLE)
            if (n > 0) {
                rv.setTextViewText(R.id.badge, "⚠️ $n")
                rv.setInt(R.id.badge, "setBackgroundResource", R.drawable.badge_rojo)
                rv.setTextColor(R.id.badge, 0xFFFFFFFF.toInt())
            } else {
                rv.setTextViewText(R.id.badge, "✓")
                rv.setInt(R.id.badge, "setBackgroundResource", R.drawable.badge_verde)
                rv.setTextColor(R.id.badge, 0xFF000000.toInt())
            }
        }

        rv.setRemoteAdapter(R.id.flipper, adaptador(ctx, id, true))
        rv.setPendingIntentTemplate(R.id.flipper, abrirApp(ctx))
        rv.setOnClickPendingIntent(R.id.badge, abrirApp(ctx))
        rv.setOnClickPendingIntent(R.id.refrescar, botonRefrescar(ctx))
        return rv
    }
}
