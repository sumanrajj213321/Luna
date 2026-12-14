package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

@Composable
fun WhoIsSpyScreen(
    firebaseUser: FirebaseUser,
    onBack: () -> Unit
) {
    val gameUrl = remember { BuildConfig.WHOS_SPY_URL.trim() }
    val gameUri = remember(gameUrl) { runCatching { Uri.parse(gameUrl) }.getOrNull() }
    // Accept only a clean HTTPS origin. Credentials, query strings, fragments, and
    // path prefixes are not part of the configured game origin.
    val validUrl = gameUri?.let { uri ->
        uri.scheme == "https" &&
            !uri.host.isNullOrBlank() &&
            uri.encodedAuthority?.contains('@') != true &&
            uri.query == null &&
            uri.fragment == null &&
            uri.path.orEmpty() in setOf("", "/")
    } == true
    val trustedHost = gameUri?.host
    val scope = rememberCoroutineScope()
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(validUrl) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var pendingAudioPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val request = pendingAudioPermissionRequest
        pendingAudioPermissionRequest = null
        if (granted) request?.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) else request?.deny()
    }

    // Keep BackHandler active so browser history changes do not leave a stale
    // canGoBack() value in Compose. Exit the game when there is no page history.
    BackHandler {
        val currentWebView = webView
        if (currentWebView?.canGoBack() == true) {
            currentWebView.goBack()
        } else {
            onBack()
        }
    }

    // Capture the actual WebView instance as the effect key. DisposableEffect(Unit)
    // would capture the initial null value and fail to destroy the created WebView.
    DisposableEffect(webView) {
        val ownedWebView = webView
        onDispose {
            pendingAudioPermissionRequest?.deny()
            pendingAudioPermissionRequest = null
            ownedWebView?.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeAllViews()
                destroy()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF100B1D))
    ) {
        Surface(color = Color(0xFF1D1430), contentColor = Color.White) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    val currentWebView = webView
                    if (currentWebView?.canGoBack() == true) currentWebView.goBack() else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Who's the Spy",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = { pageError = null; loading = true; webView?.reload() }, enabled = validUrl) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reload")
                }
            }
        }

        if (!validUrl) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Who's the Spy is connected in this Yuna build, but its secure hosting URL still needs to be configured with -PWHOS_SPY_URL=https://your-game-domain.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            webView = this
                            setBackgroundColor(android.graphics.Color.rgb(16, 11, 29))
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.allowFileAccessFromFileURLs = false
                            settings.allowUniversalAccessFromFileURLs = false
                            settings.setGeolocationEnabled(false)
                            settings.mediaPlaybackRequiresUserGesture = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                settings.safeBrowsingEnabled = true
                            }
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            webChromeClient = object : WebChromeClient() {
                                override fun onPermissionRequest(request: PermissionRequest) {
                                    val origin = request.origin
                                    val audioOnly = request.resources.isNotEmpty() &&
                                        request.resources.all { it == PermissionRequest.RESOURCE_AUDIO_CAPTURE }
                                    if (origin.scheme != "https" ||
                                        !origin.host.equals(trustedHost, ignoreCase = true) ||
                                        origin.port != gameUri?.port ||
                                        !audioOnly) {
                                        request.deny()
                                        return
                                    }
                                    if (ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED) {
                                        request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                                    } else {
                                        pendingAudioPermissionRequest?.deny()
                                        pendingAudioPermissionRequest = request
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }

                                override fun onPermissionRequestCanceled(request: PermissionRequest) {
                                    if (pendingAudioPermissionRequest === request) {
                                        pendingAudioPermissionRequest = null
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    loading = true
                                    pageError = null
                                }

                                override fun onPageCommitVisible(view: WebView?, url: String?) {
                                    loading = false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    loading = false
                                    scope.launch {
                                        runCatching {
                                            val token = firebaseUser.getIdToken(false).await().token
                                                ?: error("Firebase did not return an ID token.")
                                            val quotedToken = JSONObject.quote(token)
                                            val deliveryScript = """
                                                (function(token) {
                                                  var attempts = 0;
                                                  function deliver() {
                                                    if (window.yunaGameReady === true &&
                                                        typeof window.onYunaIdentityToken === 'function') {
                                                      window.onYunaIdentityToken(token);
                                                      return;
                                                    }
                                                    attempts += 1;
                                                    if (attempts < 100) window.setTimeout(deliver, 250);
                                                  }
                                                  deliver();
                                                })($quotedToken);
                                            """.trimIndent()
                                            view?.evaluateJavascript(deliveryScript, null)
                                        }.onFailure { error ->
                                            Log.e("WhoIsSpy", "Could not pass Yuna identity to the game.", error)
                                            pageError = "Unable to sign in to the game. Please reload and try again."
                                        }
                                    }
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val target = request?.url ?: return true
                                    return target.scheme != "https" ||
                                        target.encodedAuthority?.contains('@') == true ||
                                        !target.host.equals(trustedHost, ignoreCase = true) ||
                                        target.port != gameUri?.port
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: android.webkit.WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        loading = false
                                        pageError = "The game couldn't be loaded. Check your connection and try again."
                                    }
                                }
                            }
                            loadUrl(gameUrl)
                        }
                    },
                    update = { webView = it }
                )

                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFFE7B85C)
                    )
                }

                pageError?.let { message ->
                    Surface(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        color = Color(0xFF211832),
                        contentColor = Color.White,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(message, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Tap reload to try again.",
                                color = Color(0xFFE7B85C),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
