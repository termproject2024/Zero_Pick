package com.example.project_g.address

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.widget.Toolbar
import com.example.project_g.R
import com.example.project_g.common.SlideActivity

class AddressWebActivity : SlideActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_address_web)

        // AppCompat Toolbar
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = "주소 검색"
            setDisplayHomeAsUpEnabled(true)
        }

        // WebView 설정
        webView = findViewById(R.id.webViewAddress)
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(JSBridge(), "Android")

        // 다음(daum) 우편번호 위젯
        val html = """
            <!doctype html>
            <html>
              <head>
                <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
                <meta charset="utf-8">
                <script src="https://t1.daumcdn.net/mapjsapi/bundle/postcode/prod/postcode.v2.js"></script>
                <style>html,body,#wrap{margin:0;padding:0;width:100%;height:100%;}</style>
              </head>
              <body>
                <div id="wrap"></div>
                <script>
                  new daum.Postcode({
                    oncomplete: function(data) {
                      var addr = data.roadAddress ? data.roadAddress : data.jibunAddress;
                      if (window.Android && window.Android.onSelectedAddress) {
                        window.Android.onSelectedAddress(addr);
                      }
                    },
                    width : '100%',
                    height : '100%'
                  }).embed(document.getElementById('wrap'));
                </script>
              </body>
            </html>
        """.trimIndent()

        webView.loadDataWithBaseURL("https://t1.daumcdn.net/", html, "text/html", "UTF-8", null)
    }

    // 툴바 ← 버튼
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true } // SlideActivity 가 finish()에 뒤로 전환 적용
            else -> super.onOptionsItemSelected(item)
        }
    }

    // WebView 내 뒤로가기 처리
    override fun onBackPressed() {
        if (this::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed() // SlideActivity.finish() 통해 뒤로 전환
        }
    }

    // JS → Android 브릿지
    inner class JSBridge {
        @JavascriptInterface
        fun onSelectedAddress(address: String) {
            setResult(Activity.RESULT_OK, Intent().putExtra("selected_address", address))
            finish() // 자동 뒤로 전환
        }
    }
}
