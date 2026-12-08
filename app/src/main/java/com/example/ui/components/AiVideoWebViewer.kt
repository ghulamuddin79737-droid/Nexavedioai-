package com.example.ui.components

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NexaPurple
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SurfaceElevated
import org.json.JSONObject

const val HF_SPACE_URL = "https://huggingface.co/spaces/rdata92/LTX-2.3-10Eros"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AiVideoWebViewerCard(
    activePrompt: String,
    isWebViewerOpen: Boolean,
    isWaitingLabelVisible: Boolean,
    launchRequestId: Int,
    onWebLoaded: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pageProgress by remember { mutableIntStateOf(0) }
    var isPageLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var webError by remember { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFileCallback?.onReceiveValue(uris.toTypedArray())
        pendingFileCallback = null
    }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#0B0A12"))
            isFocusable = true
            isFocusableInTouchMode = true

            val wv = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                mediaPlaybackRequiresUserGesture = false
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }

            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    try {
                        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        val request = DownloadManager.Request(Uri.parse(url)).apply {
                            setMimeType(mimeType)
                            addRequestHeader("User-Agent", userAgent)
                            setTitle(fileName)
                            setDescription("Downloading AI video")
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        dm.enqueue(request)
                        onNotify("Video downloading to Downloads/$fileName")
                    } catch (_: Exception) {
                        onNotify("Use download inside WebViewer player.")
                    }
                }
            }
        }
    }

    DisposableEffect(webView) {
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                pageProgress = newProgress
                isPageLoading = newProgress in 1..99
                if (newProgress >= 95) {
                    onWebLoaded()
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = filePathCallback
                val mimeTypes = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() }
                    ?.toTypedArray()
                    ?.takeIf { it.isNotEmpty() }
                    ?: arrayOf("image/*", "video/*")
                fileChooserLauncher.launch(mimeTypes)
                return true
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                return !(url.startsWith("https://") || url.startsWith("http://"))
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                isPageLoading = true
                webError = null
                canGoBack = view?.canGoBack() == true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isPageLoading = false
                canGoBack = view?.canGoBack() == true
                onWebLoaded()
                val promptToInject = activePrompt.trim()
                if (promptToInject.isNotEmpty() && view != null) {
                    val quoted = JSONObject.quote(promptToInject)
                    view.evaluateJavascript(
                        """
                        (function() {
                            try {
                                var areas = document.querySelectorAll('textarea, input[type="text"]');
                                for (var i = 0; i < areas.length; i++) {
                                    areas[i].value = $quoted;
                                    areas[i].dispatchEvent(new Event('input', { bubbles: true }));
                                    areas[i].dispatchEvent(new Event('change', { bubbles: true }));
                                    break;
                                }
                            } catch (e) {}
                        })();
                        """.trimIndent(),
                        null
                    )
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    isPageLoading = false
                    webError = error?.description?.toString() ?: "Unable to load WebViewer"
                }
            }
        }

        onDispose {
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
    }

    LaunchedEffect(isWebViewerOpen, launchRequestId) {
        if (isWebViewerOpen && launchRequestId > 0) {
            webError = null
            isPageLoading = true
            val currentUrl = webView.url
            if (currentUrl.isNullOrBlank() || !currentUrl.contains("LTX-2.3-10Eros")) {
                webView.loadUrl(HF_SPACE_URL)
            } else {
                val promptToInject = activePrompt.trim()
                if (promptToInject.isNotEmpty()) {
                    val quoted = JSONObject.quote(promptToInject)
                    webView.evaluateJavascript(
                        """
                        (function() {
                            try {
                                var areas = document.querySelectorAll('textarea, input[type="text"]');
                                for (var i = 0; i < areas.length; i++) {
                                    areas[i].value = $quoted;
                                    areas[i].dispatchEvent(new Event('input', { bubbles: true }));
                                    areas[i].dispatchEvent(new Event('change', { bubbles: true }));
                                    break;
                                }
                            } catch (e) {}
                        })();
                        """.trimIndent(),
                        null
                    )
                }
                isPageLoading = false
            }
        }
    }

    BackHandler(enabled = isFullscreen || (isWebViewerOpen && canGoBack)) {
        if (isFullscreen) {
            isFullscreen = false
        } else if (webView.canGoBack()) {
            webView.goBack()
        }
    }

    if (isFullscreen && isWebViewerOpen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                color = ObsidianVoid
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    WebViewerToolbar(
                        isLoading = isPageLoading || isWaitingLabelVisible,
                        pageProgress = pageProgress,
                        canGoBack = canGoBack,
                        isFullscreen = true,
                        onBack = { if (webView.canGoBack()) webView.goBack() },
                        onReload = { webView.loadUrl(HF_SPACE_URL) },
                        onToggleFullscreen = { isFullscreen = false }
                    )
                    if (isWaitingLabelVisible || isPageLoading) {
                        GeneratingWaitBanner(pageProgress = pageProgress)
                    }
                    WebViewHost(
                        webView = webView,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_webviewer_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isWebViewerOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1A1138), ObsidianVoid, Color(0xFF0E1D3B))
                            )
                        )
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = NexaPurple,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "AI Video WebViewer",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Prompt likhein aur \"Video Banao\" dabayein — WebViewer yahan open hoga.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                WebViewerToolbar(
                    isLoading = isPageLoading || isWaitingLabelVisible,
                    pageProgress = pageProgress,
                    canGoBack = canGoBack,
                    isFullscreen = false,
                    onBack = { if (webView.canGoBack()) webView.goBack() },
                    onReload = { webView.loadUrl(HF_SPACE_URL) },
                    onToggleFullscreen = { isFullscreen = true }
                )

                if (isWaitingLabelVisible || isPageLoading) {
                    GeneratingWaitBanner(pageProgress = pageProgress)
                }

                if (webError != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = webError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = {
                                webError = null
                                webView.loadUrl(HF_SPACE_URL)
                            }) {
                                Text("Retry")
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(540.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, NexaPurple.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .background(ObsidianVoid)
                ) {
                    if (!isFullscreen) {
                        WebViewHost(
                            webView = webView,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WebViewHost(
    webView: WebView,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView
        },
        modifier = modifier.testTag("hf_space_webview")
    )
}

@Composable
private fun GeneratingWaitBanner(pageProgress: Int) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NexaPurple.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, NexaPurple.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_wait_label")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = CyberBlue,
                    strokeWidth = 2.5.dp
                )
                Text(
                    text = "Video ban rahi hai, please wait...",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            if (pageProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = CyberBlue,
                    trackColor = SurfaceElevated
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = CyberBlue,
                    trackColor = SurfaceElevated
                )
            }
        }
    }
}

@Composable
private fun WebViewerToolbar(
    isLoading: Boolean,
    pageProgress: Int,
    canGoBack: Boolean,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                enabled = canGoBack,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back in WebViewer",
                    tint = if (canGoBack) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            }
            IconButton(
                onClick = onReload,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reload WebViewer",
                    tint = Color.White
                )
            }
            Text(
                text = if (isLoading && pageProgress > 0) "Loading $pageProgress%" else "LTX-2.3 AI WebViewer",
                style = MaterialTheme.typography.labelSmall,
                color = CyberBlue
            )
        }

        IconButton(
            onClick = onToggleFullscreen,
            modifier = Modifier
                .size(40.dp)
                .testTag("toggle_fullscreen_webviewer")
        ) {
            Icon(
                imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen WebViewer",
                tint = Color.White
            )
        }
    }
}
