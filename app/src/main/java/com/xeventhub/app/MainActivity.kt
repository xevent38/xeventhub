package com.xeventhub.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var uploadFileCallback: ValueCallback<Array<Uri>>? = null

    private external fun nativeArchitecture(): String

    companion object {
        private const val HOME_URL = "https://xeventhub.lovable.app/"
        private const val FILE_CHOOSER_REQUEST_CODE = 5201

        init {
            System.loadLibrary("xeventhub")
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 10, 18)
        window.navigationBarColor = Color.rgb(9, 10, 18)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        enterImmersiveMode()

        Log.i("XEventHub", "Native ABI: " + nativeArchitecture())

        webView = WebView(this).apply {
            setBackgroundColor(Color.rgb(9, 10, 18))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadsImagesAutomatically = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.cacheMode = WebSettings.LOAD_DEFAULT

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean {
                    val uri = request.url

                    // Fix malformed space-separated Google OIDC scopes in the APK only.
                    val correctedOAuthUri = normalizeGoogleOAuthScopes(uri)
                    if (correctedOAuthUri != null) {
                        view.loadUrl(correctedOAuthUri.toString())
                        return true
                    }

                    return when (uri.scheme?.lowercase()) {
                        "http", "https" -> false
                        "mailto", "tel" -> {
                            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            true
                        }
                        else -> true
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    if (filePathCallback == null || fileChooserParams == null) {
                        return false
                    }

                    // Finish any older picker request before starting another one.
                    uploadFileCallback?.onReceiveValue(null)
                    uploadFileCallback = filePathCallback

                    return try {
                        // Use Android's system picker. It grants access only to the
                        // selected files; no broad photo/video library permission is needed.
                        val pickerIntent = fileChooserParams.createIntent().apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                        }
                        val chooser = Intent.createChooser(
                            pickerIntent,
                            "Selecionar foto, GIF ou vídeo"
                        )
                        startActivityForResult(chooser, FILE_CHOOSER_REQUEST_CODE)
                        true
                    } catch (error: Exception) {
                        Log.e("XEventHub", "Could not open image/file picker", error)
                        uploadFileCallback = null
                        filePathCallback.onReceiveValue(null)
                        true
                    }
                }

                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    if (fullscreenView != null) {
                        callback.onCustomViewHidden()
                        return
                    }
                    fullscreenView = view
                    fullscreenCallback = callback
                    (window.decorView as FrameLayout).addView(
                        view,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                    enterImmersiveMode()
                }

                override fun onHideCustomView() {
                    closeFullscreenView()
                }
            }
        }

        setContentView(webView)
        if (savedInstanceState == null) {
            webView.loadUrl(HOME_URL)
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    /**
     * Google expects OIDC scopes as a space-separated list. Some OAuth URL
     * builders encode the separators as literal plus signs (%2B), which Google
     * interprets as one unknown scope and rejects with invalid_scope.
     * Normalize that URL only inside this APK; the website is not modified.
     */
    private fun normalizeGoogleOAuthScopes(uri: Uri): Uri? {
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path.orEmpty()
        if (host != "accounts.google.com" || !path.startsWith("/o/oauth2/")) {
            return null
        }

        val scopeValues = uri.getQueryParameters("scope")
        if (scopeValues.isEmpty()) return null

        val normalizedScopes = scopeValues
            .flatMap { value ->
                value.replace('+', ' ')
                    .trim()
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
            }
            .distinct()
            .joinToString(" ")

        if (normalizedScopes.isBlank()) return null

        val originalScopes = scopeValues.joinToString(" ")
        if (normalizedScopes == originalScopes) return null

        val builder = uri.buildUpon().clearQuery()
        for (name in uri.queryParameterNames) {
            if (name == "scope") continue
            uri.getQueryParameters(name).forEach { value ->
                builder.appendQueryParameter(name, value)
            }
        }
        builder.appendQueryParameter("scope", normalizedScopes)

        Log.i("XEventHub", "Normalized Google OAuth scope separators for APK login.")
        return builder.build()
    }

    @Deprecated("Uses the Android WebView file chooser callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != FILE_CHOOSER_REQUEST_CODE) return

        val callback = uploadFileCallback
        uploadFileCallback = null
        callback?.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(resultCode, data)
        )
    }

    private fun closeFullscreenView() {
        val view = fullscreenView ?: return
        (window.decorView as FrameLayout).removeView(view)
        fullscreenView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        enterImmersiveMode()
    }

    private fun enterImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    @Deprecated("Use the system back dispatcher")
    override fun onBackPressed() {
        if (fullscreenView != null) {
            closeFullscreenView()
        } else if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        enterImmersiveMode()
    }

    override fun onPause() {
        webView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        uploadFileCallback?.onReceiveValue(null)
        uploadFileCallback = null
        fullscreenView?.let { (window.decorView as FrameLayout).removeView(it) }
        webView.destroy()
        super.onDestroy()
    }
}
