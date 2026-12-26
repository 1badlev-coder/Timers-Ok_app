package app.timers

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView

class MainActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = object : WebChromeClient() {
            private fun ask(message: String?, result: android.webkit.JsResult, cancel: Boolean): Boolean {
                val d = android.app.AlertDialog.Builder(this@MainActivity).setMessage(message).setPositiveButton("OK") { _, _ -> result.confirm() }.setOnCancelListener { result.cancel() }
                if (cancel) d.setNegativeButton("Отмена") { _, _ -> result.cancel() }
                d.show()
                return true
            }
            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: android.webkit.JsResult) = ask(message, result, true)
            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: android.webkit.JsResult) = ask(message, result, false)
            override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: android.webkit.JsPromptResult): Boolean {
                val input = android.widget.EditText(this@MainActivity).apply { setText(defaultValue) }
                android.app.AlertDialog.Builder(this@MainActivity).setMessage(message).setView(input)
                    .setPositiveButton("OK") { _, _ -> result.confirm(input.text.toString()) }
                    .setNegativeButton("Отмена") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }.show()
                return true
            }
        }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun version(): String = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
            @JavascriptInterface fun update(url: String) = install(url)
            @JavascriptInterface fun sync(json: String) = Alarm.sync(applicationContext, json)
            @JavascriptInterface fun volume(v: Int) = getSharedPreferences("timers", MODE_PRIVATE).edit().putInt("volume", v).apply()
            @JavascriptInterface fun pickSound() = startActivityForResult(android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("audio/*"), 2)
        }, "Android")
        web.fitsSystemWindows = true
        val root = android.widget.FrameLayout(this)
        root.addView(web)
        if (s == null) {
            val splash = android.widget.ImageView(this)
            splash.setBackgroundColor(android.graphics.Color.WHITE)
            splash.setImageResource(R.drawable.logo)
            splash.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
            root.addView(splash)
            splash.postDelayed({ root.removeView(splash) }, 1500)
        }
        setContentView(root)
        web.loadUrl("file:///android_asset/index.html")
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
    }

    override fun onActivityResult(code: Int, result: Int, data: android.content.Intent?) {
        val uri = data?.data ?: return
        if (code != 2 || result != RESULT_OK) return
        contentResolver.openInputStream(uri)?.use { i -> openFileOutput("sound", MODE_PRIVATE).use { o -> i.copyTo(o) } }
        android.widget.Toast.makeText(this, "Звук выбран", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun install(url: String) {
        Thread {
            try {
                val pi = packageManager.packageInstaller
                val id = pi.createSession(android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL))
                pi.openSession(id).use { s ->
                    java.net.URL(url).openStream().use { input -> s.openWrite("app", 0, -1).use { o -> input.copyTo(o); s.fsync(o) } }
                    val back = android.content.Intent(this, MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    s.commit(android.app.PendingIntent.getActivity(this, 1, back, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE).intentSender)
                }
            } catch (e: Exception) {
                runOnUiThread { android.widget.Toast.makeText(this, "Не удалось обновить", android.widget.Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    @Suppress("DEPRECATION")
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -99) == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION)
            intent.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)?.let { startActivity(it) }
    }
}
