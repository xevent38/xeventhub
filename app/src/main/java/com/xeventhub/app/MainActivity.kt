package com.xeventhub.app

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.Manifest
import android.content.pm.PackageManager
import android.app.Activity
import android.content.Intent
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.webkit.ValueCallback
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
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
        private const val MEDIA_PERMISSION_REQUEST_CODE = 5202
        private const val NOTIFICATION_CHANNEL_ID = "xeventhub_updates"
        private const val EXTRA_NOTIFICATION_URL = "xeventhub_notification_url"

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
        createNotificationChannel()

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
                override fun onPageFinished(view: WebView, url: String) {
                    super.onPageFinished(view, url)
                    if (Uri.parse(url).host == "xeventhub.lovable.app") {
                        removeTopContentGap(view)
                    }
                }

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
        installNotificationBridge()
        if (savedInstanceState == null) {
            val launchUrl = safeInternalUrl(intent.getStringExtra(EXTRA_NOTIFICATION_URL)) ?: HOME_URL
            webView.loadUrl(launchUrl)
        } else {
            webView.restoreState(savedInstanceState)
        }

        // Ask once for the media and notification permissions needed by requested features.
        requestStartupPermissions()
    }

    /**
     * Ask only for the permissions used by XEventHub: photos, videos, and
     * notifications. The system file picker itself needs no broad media access.
     */
    private fun requestStartupPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // Runtime media/notification permissions are only needed from Android 13.
            return
        }

        val preferences = getSharedPreferences("startup_permission_prompts", MODE_PRIVATE)
        val permissionsToRequest = mutableListOf<String>()

        // Media prompt: retain the previous once-only behavior.
        if (!preferences.getBoolean("media_requested", false)) {
            val imagesPermission = Manifest.permission.READ_MEDIA_IMAGES
            val videosPermission = Manifest.permission.READ_MEDIA_VIDEO
            val imagesGranted = checkSelfPermission(imagesPermission) == PackageManager.PERMISSION_GRANTED
            val videosGranted = checkSelfPermission(videosPermission) == PackageManager.PERMISSION_GRANTED
            val selectedGranted = Build.VERSION.SDK_INT >= 34 &&
                checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED

            if (!selectedGranted) {
                if (!imagesGranted) permissionsToRequest += imagesPermission
                if (!videosGranted) permissionsToRequest += videosPermission
                if (Build.VERSION.SDK_INT >= 34) {
                    permissionsToRequest += Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                }
            }
            preferences.edit().putBoolean("media_requested", true).apply()
        }

        // Notification prompt is separate so users updating from v1.5 are asked too.
        if (!preferences.getBoolean("notifications_requested", false)) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest += Manifest.permission.POST_NOTIFICATIONS
            }
            preferences.edit().putBoolean("notifications_requested", true).apply()
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissions(
                permissionsToRequest.distinct().toTypedArray(),
                MEDIA_PERMISSION_REQUEST_CODE
            )
        }
    }

    /**
     * The website has a blank band above its first content block on mobile.
     * Remove only top-level page spacing inside this WebView; keep spacing
     * inside cards, buttons, and content sections untouched.
     */
    private fun removeTopContentGap(view: WebView) {
        val script = """
            (function() {
              try {
                var style = document.getElementById('xeventhub-android-top-gap-fix');
                if (!style) {
                  style = document.createElement('style');
                  style.id = 'xeventhub-android-top-gap-fix';
                  (document.head || document.documentElement).appendChild(style);
                }
                style.textContent = [
                  'html, body { margin-top: 0 !important; padding-top: 0 !important; }',
                  'body > #root, body > div:first-child, #root { margin-top: 0 !important; padding-top: 0 !important; }',
                  'body > #root > :first-child, body > div:first-child > :first-child, #root > :first-child { margin-top: 0 !important; padding-top: 0 !important; }'
                ].join('\\n');
              } catch (error) {
                console.warn('XEventHub top spacing adjustment failed', error);
              }
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Notificações do XEventHub",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Vídeos novos, comentários e corações do XEventHub"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Secure, origin-restricted bridge for the XEventHub website. The website
     * can post a JSON notification message; arbitrary third-party frames cannot.
     */
    private fun installNotificationBridge() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            Log.w("XEventHub", "Secure WebMessageListener is unavailable in this WebView.")
            return
        }

        WebViewCompat.addWebMessageListener(
            webView,
            "XEventHubAndroid",
            setOf("https://xeventhub.lovable.app"),
            object : WebViewCompat.WebMessageListener {
                override fun onPostMessage(
                    view: WebView,
                    message: WebMessageCompat,
                    sourceOrigin: Uri,
                    isMainFrame: Boolean,
                    replyProxy: JavaScriptReplyProxy
                ) {
                    if (!isMainFrame || sourceOrigin.host != "xeventhub.lovable.app") return
                    runCatching {
                        val payload = JSONObject(message.data ?: return)
                        if (payload.optString("type") != "notification") return
                        showLocalNotification(
                            payload.optString("id"),
                            payload.optString("title", "XEventHub"),
                            payload.optString("body"),
                            payload.optString("url", "/")
                        )
                    }.onFailure { error ->
                        Log.e("XEventHub", "Invalid notification message from website", error)
                    }
                }
            }
        )
    }

    private fun safeInternalUrl(candidate: String?): String? {
        if (candidate.isNullOrBlank()) return null
        if (candidate.startsWith("/") && !candidate.startsWith("//")) {
            return "https://xeventhub.lovable.app$candidate"
        }
        val uri = runCatching { Uri.parse(candidate) }.getOrNull() ?: return null
        return if (uri.scheme == "https" && uri.host == "xeventhub.lovable.app") {
            uri.toString()
        } else {
            null
        }
    }

    private fun showLocalNotification(id: String, title: String, body: String, targetUrl: String) {
        if (id.isBlank()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val safeUrl = safeInternalUrl(targetUrl) ?: HOME_URL
        val requestCode = id.hashCode()
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_URL, safeUrl)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
        } else {
            Notification.Builder(this)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title.ifBlank { "XEventHub" })
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(requestCode, notification)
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

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent == null) return
        setIntent(intent)
        val target = safeInternalUrl(intent.getStringExtra(EXTRA_NOTIFICATION_URL)) ?: return
        webView.loadUrl(target)
        intent.removeExtra(EXTRA_NOTIFICATION_URL)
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
