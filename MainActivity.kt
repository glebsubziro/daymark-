package com.daymark.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private val prefs by lazy { getSharedPreferences("daymark_lock", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (prefs.getString("pin_hash", null) == null) showPinSetup() else showPinEntry()
    }

    private fun pinScreen(title: String, message: String, confirm: Boolean, onDone: (String) -> Unit) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 36, 48, 24)
            setBackgroundColor(Color.rgb(20, 20, 20))
        }
        val heading = TextView(this).apply {
            text = title; textSize = 23f; setTextColor(Color.WHITE)
        }
        val info = TextView(this).apply {
            text = message; textSize = 14f; setTextColor(Color.LTGRAY)
            setPadding(0, 12, 0, 18)
        }
        val input = EditText(this).apply {
            hint = if (confirm) "Придумай PIN из 6 цифр" else "6 цифр"
            inputType = 2
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setSingleLine(true)
        }
        layout.addView(heading)
        layout.addView(info)
        layout.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        AlertDialog.Builder(this)
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton(if (confirm) "Продолжить" else "Открыть", null)
            .show().also { dialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.rgb(255, 138, 36))
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val pin = input.text.toString()
                    if (!pin.matches(Regex("\\d{6}"))) {
                        input.error = "Нужно ровно 6 цифр"
                        return@setOnClickListener
                    }
                    dialog.dismiss()
                    onDone(pin)
                }
            }
    }

    private fun showPinSetup() {
        pinScreen(
            "Добро пожаловать в Daymark",
            "Создай личный PIN-код. Не используй PIN от банковских приложений.",
            true
        ) { first ->
            pinScreen("Повтори PIN", "Введи те же 6 цифр ещё раз.", true) { second ->
                if (first != second) {
                    Toast.makeText(this, "PIN-коды не совпали. Попробуй ещё раз.", Toast.LENGTH_LONG).show()
                    showPinSetup()
                } else {
                    storePin(first)
                    openApp()
                }
            }
        }
    }

    private fun showPinEntry() {
        pinScreen("Daymark", "Введи PIN-код, чтобы открыть приложение.", false) { entered ->
            if (verifyPin(entered)) openApp()
            else {
                Toast.makeText(this, "Неверный PIN-код", Toast.LENGTH_SHORT).show()
                showPinEntry()
            }
        }
    }

    private fun storePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(pin, salt)
        prefs.edit()
            .putString("pin_salt", salt.joinToString("") { "%02x".format(it) })
            .putString("pin_hash", hash.joinToString("") { "%02x".format(it) })
            .apply()
    }

    private fun verifyPin(pin: String): Boolean {
        val salt = hexToBytes(prefs.getString("pin_salt", "") ?: "")
        val expected = prefs.getString("pin_hash", "") ?: return false
        val actual = derive(pin, salt).joinToString("") { "%02x".format(it) }
        return MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun hexToBytes(s: String): ByteArray =
        if (s.length % 2 != 0) ByteArray(0) else s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun openApp() {
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowFileAccessFromFileURLs = false
        webView.settings.allowUniversalAccessFromFileURLs = false
        webView.settings.allowContentAccess = false
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onPause() {
        super.onPause()
        if (::webView.isInitialized) webView.evaluateJavascript("window.daymarkSave && window.daymarkSave()", null)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}
