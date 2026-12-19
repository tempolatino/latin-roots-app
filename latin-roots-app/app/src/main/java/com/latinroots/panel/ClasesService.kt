package com.latinroots.panel

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class ClasesService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        ClasesFactory(applicationContext, intent.getBooleanExtra("chico", false))
}

class ClasesFactory(private val ctx: Context, private val chico: Boolean) : RemoteViewsService.RemoteViewsFactory {
    private var items: List<ItemClase> = emptyList()

    override fun onCreate() {
        items = Calculos.clasesDeHoy(ctx)
    }

    override fun onDataSetChanged() {
        items = Calculos.clasesDeHoy(ctx)
    }

    override fun onDestroy() {}

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, if (chico) R.layout.item_clase_chico else R.layout.item_clase)
        val it = items.getOrNull(position) ?: return rv
        val color = Pintor.COLORES[position % Pintor.COLORES.size]

        rv.setTextViewText(R.id.nombre, it.titulo)
        rv.setTextViewText(R.id.hora, it.hora)
        rv.setTextViewText(R.id.maestro, it.maestro)
        rv.setTextViewText(R.id.pos, it.pos)
        rv.setTextColor(R.id.hora, color)
        rv.setInt(R.id.barra, "setBackgroundColor", color)
        rv.setViewVisibility(R.id.hora, if (it.hora.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)
        rv.setViewVisibility(R.id.maestro, if (it.maestro.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)
        rv.setOnClickFillInIntent(R.id.item_root, Intent())
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = false
}
