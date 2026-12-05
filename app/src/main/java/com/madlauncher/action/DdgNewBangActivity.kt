package com.madlauncher.action

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

/** Loads duckduckgo.com/newbang and fills the form from intent extras. */
class DdgNewBangActivity : ComponentActivity() {
    private var filled = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draft = DdgNewBang.Draft(
            site = intent.getStringExtra(DdgNewBang.EXTRA_SITE).orEmpty().ifBlank { "Site" },
            command = intent.getStringExtra(DdgNewBang.EXTRA_COMMAND).orEmpty().ifBlank { "app" },
            url = intent.getStringExtra(DdgNewBang.EXTRA_URL).orEmpty(),
            example = intent.getStringExtra(DdgNewBang.EXTRA_EXAMPLE).orEmpty().ifBlank { "test" },
            category = intent.getStringExtra(DdgNewBang.EXTRA_CATEGORY).orEmpty().ifBlank { "Online Services" },
            comments = intent.getStringExtra(DdgNewBang.EXTRA_COMMENTS).orEmpty(),
            updateExisting = intent.getBooleanExtra(DdgNewBang.EXTRA_UPDATE, false),
        )
        if (draft.url.isBlank()) {
            finish()
            return
        }
        val web = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
                    false

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (filled) return
                    if (url.isNullOrBlank() || !url.contains("duckduckgo.com/newbang")) return
                    filled = true
                    view?.evaluateJavascript(DdgNewBang.fillScript(draft), null)
                }
            }
            loadUrl("https://duckduckgo.com/newbang")
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.WHITE)
                addView(
                    web,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                    ),
                )
            },
        )
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (web.canGoBack()) web.goBack() else finish()
                }
            },
        )
    }
}
