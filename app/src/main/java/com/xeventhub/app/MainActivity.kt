package com.xeventhub.app

import android.accounts.AccountManager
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
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var pendingGoogleOAuthUri: Uri? = null

    private external fun nativeArchitecture(): String

    companion object {
        private const val HOME_URL = "https://xeventhub.lovable.app/"
        private const val GOOGLE_ACCOUNT_REQUEST = 4107
        private const val STATE_PENDING_GOOGLE_OAUTH_URL = "pending_google_oauth_url"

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

        pendingGoogleOAuthUri = savedInstanceState
            ?.getString(STATE_PENDING_GOOGLE_OAUTH_URL)
            ?.let(Uri::parse)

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

                    if (isGoogleOAuthRequest(uri)) {
                        pendingGoogleOAuthUri = uri
                        showNativeGoogleAccountPicker()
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

    private fun isGoogleOAuthRequest(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path.orEmpty()
        return host == "accounts.google.com" && path.startsWith("/o/oauth2/")
    }

    /**
     * Opens Android's system account chooser. The user chooses the Google account
     * outside the website; only the selected email is passed as Google's login_hint.
     * The actual OAuth authorization and website session remain with the website's
     * already-configured provider.
     */
    @Suppress("DEPRECATION")
    private fun showNativeGoogleAccountPicker() {
        val pickerIntent = runCatching {
            AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
        }.getOrElse { error ->
            Log.e("XEventHub", "Could not create Google account picker", error)
            pendingGoogleOAuthUri = null
            Toast.makeText(
                this,
                "Não foi possível abrir as contas Google neste aparelho.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            startActivityForResult(pickerIntent, GOOGLE_ACCOUNT_REQUEST)
        } catch (error: Exception) {
            Log.e("XEventHub", "Could not launch Google account picker", error)
            pendingGoogleOAuthUri = null
            Toast.makeText(
                this,
                "O seletor de contas Google não está disponível.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Deprecated("Uses the system account chooser result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != GOOGLE_ACCOUNT_REQUEST) return

        val originalOAuthUri = pendingGoogleOAuthUri
        pendingGoogleOAuthUri = null

        if (resultCode != RESULT_OK || originalOAuthUri == null) {
            Toast.makeText(this, "Seleção da conta Google cancelada.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedEmail = data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (selectedEmail.isNullOrBlank()) {
            Toast.makeText(this, "Não foi possível identificar a conta escolhida.", Toast.LENGTH_LONG).show()
            return
        }

        val selectedAccountOAuthUri = addSelectedAccountHint(originalOAuthUri, selectedEmail)
        Log.i("XEventHub", "Google account selected; continuing OAuth for selected account.")
        webView.loadUrl(selectedAccountOAuthUri.toString())
    }

    private fun addSelectedAccountHint(uri: Uri, email: String): Uri {
        val existingPrompts = uri.getQueryParameter("prompt")
            ?.split(Regex("\\s+"))
            ?.filter { it.isNotBlank() && it != "select_account" }
            ?.distinct()
            .orEmpty()

        val builder = uri.buildUpon().clearQuery()
        for (name in uri.queryParameterNames) {
            if (name == "prompt" || name == "login_hint") continue
            uri.getQueryParameters(name).forEach { value ->
                builder.appendQueryParameter(name, value)
            }
        }

        if (existingPrompts.isNotEmpty()) {
            builder.appendQueryParameter("prompt", existingPrompts.joinToString(" "))
        }
        builder.appendQueryParameter("login_hint", email)
        return builder.build()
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
        pendingGoogleOAuthUri?.let {
            outState.putString(STATE_PENDING_GOOGLE_OAUTH_URL, it.toString())
        }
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
        fullscreenView?.let { (window.decorView as FrameLayout).removeView(it) }
        webView.destroy()
        super.onDestroy()
    }
}
