package com.wonho.threadsanalytics

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

/**
 * Full-screen WebView shell for the "스레드 분석기" mini-app.
 *
 * The whole app is the single self-contained page in assets/index.html
 * (inline SVG icon + embedded backdrop image). Links that only make sense inside Pickle
 * ("prompt:" / "pickle:") are turned into a clipboard copy + toast instead
 * of an "unknown URL scheme" error page, and external links open in the
 * device browser.
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val ground = Color.parseColor(GROUND_HEX)
        window.statusBarColor = ground
        window.navigationBarColor = ground

        webView = WebView(this).apply {
            setBackgroundColor(ground)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            settings.allowFileAccess = true
            settings.allowContentAccess = false

            // Follow the app's dark theme so the page's prefers-color-scheme: dark palette applies.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                settings.setAlgorithmicDarkeningAllowed(true)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                settings.forceDark = WebSettings.FORCE_DARK_ON
            }

            webViewClient = LocalShellClient()
            loadUrl(INDEX_URL)
        }

        setContentView(webView)
    }

    private inner class LocalShellClient : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            return handleUrl(request.url)
        }
    }

    /** Returns true when the URL was handled here (do not load it in the WebView). */
    private fun handleUrl(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return true
        return when (scheme) {
            "file", "about" -> false // local asset navigation stays inside the WebView

            "prompt", "pickle" -> {
                val raw = uri.toString().substringAfter(':', "")
                val text = Uri.decode(raw).trim()
                if (text.isNotEmpty()) {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("prompt", text))
                    Toast.makeText(
                        this,
                        "요청 문구를 복사했어요. 피클 채팅에 붙여넣어 보세요.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                true
            }

            "http", "https" -> {
                openExternally(uri)
                true
            }

            else -> true // block unknown schemes quietly
        }
    }

    private fun openExternally(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "이 링크를 열 수 있는 앱이 없어요.", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.loadUrl("about:blank")
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        private const val GROUND_HEX = "#0D1117"
        private const val INDEX_URL = "file:///android_asset/index.html"
    }
}
