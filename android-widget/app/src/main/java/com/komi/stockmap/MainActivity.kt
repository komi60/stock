package com.komi.stockmap

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.Toast

/** 앱 화면: 개인 주소의 전체 페이지(편집·수익률 전환 가능)를 그대로 보여 준다 */
class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
        }
        setContentView(web)
        if (Api.dataUrl(Prefs.pageUrl(this)) == null) askUrl() else load()
        StockMapWidget.schedulePeriodic(this)
    }

    private fun load() {
        web.loadUrl(Prefs.pageUrl(this))
        StockMapWidget.refreshNow(this)
    }

    private fun askUrl() {
        val input = EditText(this).apply {
            hint = "https://my-stock-map.ample.run/p/…"
            setText(Prefs.pageUrl(this@MainActivity))
            setSingleLine()
        }
        AlertDialog.Builder(this)
            .setTitle("내 주소")
            .setMessage("받으신 개인 주소(…/p/…)를 붙여 넣으세요.")
            .setView(input)
            .setPositiveButton("저장") { _, _ ->
                val url = input.text.toString().trim()
                if (Api.dataUrl(url) == null) {
                    Toast.makeText(this, "주소 형식이 맞지 않아요 (https://…/p/…)", Toast.LENGTH_LONG).show()
                    askUrl()
                } else {
                    Prefs.setPageUrl(this, url)
                    load()
                }
            }
            .setCancelable(false)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "새로고침")
        menu.add(0, 2, 1, "주소 변경")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> load()
            2 -> askUrl()
        }
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
