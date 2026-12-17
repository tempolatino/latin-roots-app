package com.latinroots.panel

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import org.json.JSONObject
import org.json.JSONTokener

class MainActivity : Activity() {

    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.setBackgroundColor(Color.BLACK)
        setContentView(web)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true

        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                leerCredenciales()
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            // El panel usa prompt() para pedir el PIN y el nombre: aqui los mostramos y los guardamos tambien para el widget.
            override fun onJsPrompt(
                view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?
            ): Boolean {
                if (result == null) return false
                val campo = EditText(this@MainActivity)
                campo.setText(defaultValue ?: "")
                campo.textSize = 20f
                campo.inputType = InputType.TYPE_CLASS_TEXT
                AlertDialog.Builder(this@MainActivity, android.R.style.Theme_Material_Dialog_Alert)
                    .setMessage(message ?: "")
                    .setView(campo)
                    .setPositiveButton("Aceptar") { _, _ ->
                        val t = campo.text.toString()
                        guardarRespuesta(message ?: "", t)
                        result.confirm(t)
                    }
                    .setNegativeButton("Cancelar") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                if (result == null) return false
                AlertDialog.Builder(this@MainActivity, android.R.style.Theme_Material_Dialog_Alert)
                    .setMessage(message ?: "")
                    .setPositiveButton("Aceptar") { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                if (result == null) return false
                AlertDialog.Builder(this@MainActivity, android.R.style.Theme_Material_Dialog_Alert)
                    .setMessage(message ?: "")
                    .setPositiveButton("Aceptar") { _, _ -> result.confirm() }
                    .setNegativeButton("Cancelar") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }
        }

        if (Config.PANEL_URL.startsWith("http")) {
            web.loadUrl(Config.PANEL_URL)
        } else {
            web.loadDataWithBaseURL(
                null,
                "<body style='background:#000;color:#fff;font:22px sans-serif;padding:24px'>" +
                    "Falta la direccion del panel en el archivo Config.kt</body>",
                "text/html", "UTF-8", null
            )
        }
    }

    private fun guardarRespuesta(pregunta: String, respuesta: String) {
        if (pregunta.contains("PIN", ignoreCase = true)) {
            Repo.setPin(this, respuesta)
        } else if (pregunta.contains("llamas", ignoreCase = true)) {
            Repo.setQuien(this, respuesta)
            ClasesWidget.pedirRefresco(this)
        }
    }

    // Respaldo: si el panel ya tenia el PIN guardado, lo copiamos para el widget.
    private fun leerCredenciales() {
        val js = "(function(){try{return JSON.stringify({p:JSON.parse(localStorage.getItem('lrpin')),q:JSON.parse(localStorage.getItem('lrquien'))})}catch(e){return ''}})()"
        web.evaluateJavascript(js) { v ->
            try {
                val s = JSONTokener(v ?: "").nextValue() as? String
                if (!s.isNullOrEmpty()) {
                    val o = JSONObject(s)
                    val p = o.optString("p", "")
                    if (p.isNotEmpty() && p != "null" && p != Repo.pin(this)) {
                        val q = o.optString("q", "")
                        Repo.setPin(this, p)
                        Repo.setQuien(this, if (q == "null") "" else q)
                        ClasesWidget.pedirRefresco(this)
                    }
                }
            } catch (e: Exception) {
                // no pasa nada: el widget usara lo ya guardado
            }
        }
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        ClasesWidget.pedirRefresco(this)
    }

    override fun onPause() {
        web.onPause()
        super.onPause()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
