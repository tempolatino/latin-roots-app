package com.latinroots.panel

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Repo {
    fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences("lr", Context.MODE_PRIVATE)

    fun pin(ctx: Context): String = prefs(ctx).getString("pin", "") ?: ""

    fun setPin(ctx: Context, pin: String) {
        prefs(ctx).edit().putString("pin", pin).apply()
    }

    fun setQuien(ctx: Context, quien: String) {
        prefs(ctx).edit().putString("quien", quien).apply()
    }

    fun setEstado(ctx: Context, estado: String) {
        prefs(ctx).edit().putString("estado", estado).apply()
    }

    /** Baja los datos de la hoja de Google. Debe llamarse fuera del hilo principal. */
    fun descargar(ctx: Context) {
        val p = prefs(ctx)
        val pin = p.getString("pin", "") ?: ""
        if (pin.isEmpty()) {
            setEstado(ctx, "sin_pin")
            return
        }
        val quien = p.getString("quien", "") ?: ""
        try {
            val con = URL(Config.API).openConnection() as HttpURLConnection
            con.requestMethod = "POST"
            con.doOutput = true
            con.connectTimeout = 8000
            con.readTimeout = 10000
            con.instanceFollowRedirects = true
            con.setRequestProperty("Content-Type", "text/plain;charset=UTF-8")
            val cuerpo = JSONObject().put("pin", pin).put("quien", quien).toString()
            con.outputStream.use { it.write(cuerpo.toByteArray(Charsets.UTF_8)) }
            val texto = con.inputStream.bufferedReader().use { it.readText() }
            con.disconnect()

            val j = JSONObject(texto)
            if (j.has("error")) {
                setEstado(ctx, if (j.optString("error") == "pin") "pin" else "red")
                return
            }
            val data = j.optJSONObject("data")
            if (data == null) {
                setEstado(ctx, "red")
                return
            }
            p.edit()
                .putString("data", data.toString())
                .putString("estado", "ok")
                .putLong("hora_ok", System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            setEstado(ctx, "red")
        }
    }
}
