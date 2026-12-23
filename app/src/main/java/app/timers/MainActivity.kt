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
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(object {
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
}
