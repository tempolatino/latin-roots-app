package com.latinroots.panel

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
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
            val f = fecha(o.optString("f", ""))
            val g = fecha(o.optString("g", "")) ?: f
            out.add(
                Curso(
                    o.optString("id", k.removePrefix("T:")),
                    o.optInt("d", 0),
                    o.optString("n", ""),
                    o.optString("h", ""),
                    o.optString("m", ""),
                    null,
                    f,
                    g
                )
            )
        }
        return out.sortedBy { it.id }
    }

    /** Aplica los cambios hechos con el lápiz del panel (claves "C:b1", etc.). */
    private fun aplicar(c: Curso, data: JSONObject?): Curso {
        val o = data?.optJSONObject("C:${c.id}") ?: return c
        val ini = fecha(o.optString("f", ""))
        val n = o.optString("n", "")
        val h = o.optString("h", "")
        val m = o.optString("m", "")
        return c.copy(
            d = if (ini != null) ini.dayOfWeek.value - 1 else c.d,
            n = if (n.isNotEmpty()) n else c.n,
            h = if (h.isNotEmpty()) h else c.h,
            m = if (m.isNotEmpty()) m else c.m,
            ini = ini
        )
    }

    fun todos(data: JSONObject?): List<Curso> = Cursos.BASE.map { aplicar(it, data) } + talleres(data)

    /** Dias que se recorrio el inicio del curso respecto al 4 de enero + su dia original. */
    private fun desp(c: Curso): Long {
        val ini = c.ini ?: return 0L
        return ChronoUnit.DAYS.between(INICIO.plusDays(c.d0.toLong()), ini)
    }

    private fun fecha(s: String): LocalDate? =
        try {
            if (s.isEmpty()) null else LocalDate.parse(s)
        } catch (e: Exception) {
            null
        }

    private fun cubre(c: Curso, hoy: LocalDate): Boolean {
        val f = c.f ?: return false
        val g = c.g ?: f
        return !hoy.isBefore(f) && !hoy.isAfter(g)
    }

    private fun rangoCorto(f: LocalDate, g: LocalDate): String =
        if (f.year == g.year && f.month == g.month) {
            "${f.dayOfMonth}–${g.dayOfMonth} ${MESES[f.monthValue - 1]}"
        } else {
            "${f.dayOfMonth} ${MESES[f.monthValue - 1]}–${g.dayOfMonth} ${MESES[g.monthValue - 1]}"
        }

    /** Cursos y talleres de hoy. Antes del 4 de enero, si hay talleres con fecha hoy, solo se muestran esos. */
    private fun delDia(data: JSONObject?, hoy: LocalDate): List<Curso> {
        val dia = hoy.dayOfWeek.value - 1
        val lista = todos(data)
        val conFecha = lista.filter { cubre(it, hoy) }
        val regulares = lista.filter { c -> c.f == null && c.d == dia && (c.ini == null || !hoy.isBefore(c.ini)) }
        return if (hoy.isBefore(INICIO) && conFecha.isNotEmpty()) conFecha else regulares + conFecha
    }

    private fun vencido(f: LocalDate, ahora: LocalDateTime): Boolean =
        ahora.isAfter(f.atTime(23, 59, 59))

    /** Cuenta parches atrasados (1a y 2a vuelta), igual que el panel. Incluye talleres. */
    fun atrasados(data: JSONObject, ahora: LocalDateTime = LocalDateTime.now()): Int {
        val p1 = listOf(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 28))
        var n = 0
        for (c in todos(data)) {
            val ft = c.f
            if (ft != null) {
                // Taller con fecha: una sola vuelta (flyer 10 dias antes, publicado 9, publicidad 7)
                val pt = listOf(ft.minusDays(10), ft.minusDays(9), ft.minusDays(7))
                pt.forEachIndexed { j, f ->
                    if (!data.optBoolean("${c.id}-$j", false) && vencido(f, ahora)) n++
                }
            } else {
                val s = desp(c)
                p1.forEachIndexed { j, f ->
                    if (!data.optBoolean("${c.id}-$j", false) && vencido(f.plusDays(s), ahora)) n++
                }
                val p2 = listOf(5, 6, 7).map { LocalDate.of(2027, 1, it + c.d0).plusDays(s) }
                p2.forEachIndexed { j, f ->
                    if (!data.optBoolean("${c.id}v-$j", false) && vencido(f, ahora)) n++
                }
            }
        }
        return n
    }

    fun clasesDeHoy(ctx: Context, hoy: LocalDate = LocalDate.now()): List<ItemClase> {
        val lista = delDia(data(ctx), hoy)
        if (lista.isEmpty()) return listOf(ItemClase("Hoy no hay clases", "", "", ""))
        return lista.mapIndexed { i, c ->
            val base = if (c.suc != null) "${c.m} (${c.suc})" else c.m
            val f = c.f
            val g = c.g
            val maestro = if (f != null && g != null && g != f) "$base · ${rangoCorto(f, g)}" else base
            ItemClase(c.n, c.h, maestro, if (lista.size > 1) "${i + 1}/${lista.size}" else "")
        }
    }

    fun tituloHoy(data: JSONObject?, hoy: LocalDate = LocalDate.now()): String {
        val idx = hoy.dayOfWeek.value - 1
        val dia = DIAS[idx]
        val hayTallerHoy = todos(data).any { cubre(it, hoy) }
        return if (hoy.isBefore(INICIO) && idx != 4 && !hayTallerHoy) {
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
