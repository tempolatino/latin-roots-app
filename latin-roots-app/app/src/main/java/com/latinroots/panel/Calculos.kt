package com.latinroots.panel

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Date
import java.util.Locale

class ItemClase(val titulo: String, val hora: String, val maestro: String, val pos: String)

object Calculos {
    private val DIAS = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
    private val INICIO = LocalDate.of(2027, 1, 4)

    fun data(ctx: Context): JSONObject? {
        val s = Repo.prefs(ctx).getString("data", null) ?: return null
        return try {
            JSONObject(s)
        } catch (e: Exception) {
            null
        }
    }

    /** Talleres agregados con el boton + del panel (claves "T:..."). Los quitados (null) se ignoran. */
    fun talleres(data: JSONObject?): List<Curso> {
        if (data == null) return emptyList()
        val out = mutableListOf<Curso>()
        val claves = data.keys()
        while (claves.hasNext()) {
            val k = claves.next()
            if (!k.startsWith("T:")) continue
            val o = data.optJSONObject(k) ?: continue
            out.add(
                Curso(
                    o.optString("id", k.removePrefix("T:")),
                    o.optInt("d", 0),
                    o.optString("n", ""),
                    o.optString("h", ""),
                    o.optString("m", "")
                )
            )
        }
        return out.sortedBy { it.id }
    }

    fun todos(data: JSONObject?): List<Curso> = Cursos.BASE + talleres(data)

    private fun vencido(f: LocalDate, ahora: LocalDateTime): Boolean =
        ahora.isAfter(f.atTime(23, 59, 59))

    /** Cuenta parches atrasados (1a y 2a vuelta), igual que el panel. Incluye talleres. */
    fun atrasados(data: JSONObject, ahora: LocalDateTime = LocalDateTime.now()): Int {
        val p1 = listOf(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 28))
        var n = 0
        for (c in todos(data)) {
            p1.forEachIndexed { j, f ->
                if (!data.optBoolean("${c.id}-$j", false) && vencido(f, ahora)) n++
            }
            val p2 = listOf(5, 6, 7).map { LocalDate.of(2027, 1, it + c.d) }
            p2.forEachIndexed { j, f ->
                if (!data.optBoolean("${c.id}v-$j", false) && vencido(f, ahora)) n++
            }
        }
        return n
    }

    fun clasesDeHoy(ctx: Context, hoy: LocalDate = LocalDate.now()): List<ItemClase> {
        val dia = hoy.dayOfWeek.value - 1
        val lista = todos(data(ctx)).filter { it.d == dia }
        if (lista.isEmpty()) return listOf(ItemClase("Hoy no hay clases", "", "", ""))
        return lista.mapIndexed { i, c ->
            val maestro = if (c.suc != null) "${c.m} (${c.suc})" else c.m
            ItemClase(c.n, c.h, maestro, if (lista.size > 1) "${i + 1}/${lista.size}" else "")
        }
    }

    fun tituloHoy(hoy: LocalDate = LocalDate.now()): String {
        val idx = hoy.dayOfWeek.value - 1
        val dia = DIAS[idx]
        return if (hoy.isBefore(INICIO) && idx != 4) {
            val f = INICIO.plusDays(idx.toLong())
            "$dia · inician ${f.dayOfMonth} ${MESES[f.monthValue - 1]}"
        } else {
            "$dia ${hoy.dayOfMonth} ${MESES[hoy.monthValue - 1]}"
        }
    }

    fun textoEstado(ctx: Context): String {
        val p = Repo.prefs(ctx)
        val hora = p.getLong("hora_ok", 0L)
        val fmt = SimpleDateFormat("HH:mm", Locale("es", "MX"))
        val h = if (hora > 0) fmt.format(Date(hora)) else ""
        return when (p.getString("estado", "")) {
            "actualizando" -> "Actualizando…"
            "ok" -> "Act. $h"
            "pin" -> "PIN incorrecto: abre la app"
            "sin_pin" -> "Abre la app y pon tu PIN"
            "red" -> if (h.isNotEmpty()) "Sin conexión · datos de $h" else "Sin conexión"
            else -> ""
        }
    }
}
