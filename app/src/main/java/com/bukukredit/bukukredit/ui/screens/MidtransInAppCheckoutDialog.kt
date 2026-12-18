package com.bukukredit.bukukredit.ui.screens

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bukukredit.bukukredit.service.AdaptiveBatteryProfile
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.MidtransPaymentService
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import kotlinx.coroutines.delay
import java.util.Collections
import java.util.WeakHashMap

private const val TAG_MIDTRANS_WEBVIEW = "MidtransWebView"

/**
 * Weak set tracking already-destroyed WebViews so `disposeSecureWebView` is strictly idempotent
 * and never invokes `WebView.destroy()` twice across `onRenderProcessGone` + `AndroidView.onRelease`.
 */
private val disposedWebViews: MutableSet<WebView> =
    Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

/**
 * Safe teardown WebViewClient that ALWAYS returns `true` in `onRenderProcessGone`.
 * Never replace `webViewClient` with a bare `WebViewClient()` during teardown, because its
 * default `onRenderProcessGone` returns `false` and causes Chromium to kill the host process.
 */
private object SafeTeardownWebViewClient : WebViewClient() {
    override fun onRenderProcessGone(
        view: WebView?,
        detail: RenderProcessGoneDetail?
    ): Boolean = true
}

/**
 * Detects Android emulators or low-RAM devices where hardware-accelerated Chromium layers inside
 * Compose dialogs frequently trigger SwiftShader/GPU renderer kills (`code -1`).
 */
private fun shouldPreferSoftwareWebViewLayer(ctx: Context): Boolean {
    val fp = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hw = Build.HARDWARE.lowercase()
    val isEmulator = fp.contains("generic") ||
        fp.contains("emulator") ||
        model.contains("emulator") ||
        model.contains("sdk_gphone") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        hw.contains("goldfish") ||
        hw.contains("ranchu")
    if (isEmulator) return true
    val am = runCatching { ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager }.getOrNull()
    return am?.isLowRamDevice == true
}

/**
 * Embeds Midtrans Snap directly inside the payment popup (no leaving the app, no QR link).
 * Strictly lifecycle-aware, renderer-crash-resilient (`onRenderProcessGone`), and battery-adaptive:
 * trims image cache before launching Chromium, prefers software layer on emulators/low-RAM devices,
 * detaches safely on release with a crash-safe teardown client, and recovers cleanly on error.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InlineMidtransSnapCard(
    checkoutUrl: String,
    isQrisMode: Boolean,
    onPollForPaymentCode: () -> Unit,
    onExpandFullscreen: () -> Unit,
    onFinishedCallback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeUrl = remember(checkoutUrl) {
        MidtransPaymentService.validateTrustedCheckoutUrl(checkoutUrl)
    } ?: return

    val lifecycleOwner = LocalLifecycleOwner.current
    var loadProgress by remember(safeUrl) { mutableIntStateOf(15) }
    var webViewRef by remember(safeUrl) { mutableStateOf<WebView?>(null) }
    var reloadNonce by remember(safeUrl) { mutableIntStateOf(0) }
    var forceSoftwareLayer by remember(safeUrl) { mutableStateOf(false) }
    var pageErrorMessage by remember(safeUrl) { mutableStateOf<String?>(null) }

    DisposableEffect(safeUrl, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            if (wv in disposedWebViews) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Lifecycle-aware, battery-adaptive polling: pauses automatically when user switches to m-Banking
    LaunchedEffect(safeUrl, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var tries = 0
            while (tries < 30) {
                val isDeepEco = AppIntelligenceGuardian.snapshot.value.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO
                val waitMs = when {
                    isDeepEco -> 10_000L
                    tries < 5 -> 4_000L
                    tries < 12 -> 7_000L
                    else -> 12_000L
                }
                delay(waitMs)
                tries++
                onPollForPaymentCode()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("midtrans_inline_snap_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isQrisMode) {
                            "Pilih QRIS Pembayaran di Sini"
                        } else {
                            "Pilih Bank Virtual Account di Sini"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isQrisMode) {
                            "Langsung tampil di dalam popup tanpa keluar aplikasi."
                        } else {
                            "Ketuk bank tujuan — nomor VA langsung tampil di popup ini."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onExpandFullscreen,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("midtrans_inline_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Perbesar tampilan pembayaran",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (pageErrorMessage == null && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            ) {
                if (pageErrorMessage != null) {
                    WebViewRecoveryPlaceholder(
                        message = pageErrorMessage!!,
                        onRetry = {
                            pageErrorMessage = null
                            forceSoftwareLayer = true
                            loadProgress = 15
                            reloadNonce++
                        }
                    )
                } else {
                    key(safeUrl, reloadNonce) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                createSecureMidtransWebView(
                                    ctx = ctx,
                                    safeUrl = safeUrl,
                                    forceSoftwareLayer = forceSoftwareLayer,
                                    onProgress = { loadProgress = it },
                                    onFinishedCallback = onFinishedCallback,
                                    onMainFrameError = { msg ->
                                        pageErrorMessage = msg
                                    },
                                    onRendererGone = { failedView ->
                                        disposeSecureWebView(failedView)
                                        if (webViewRef === failedView) {
                                            webViewRef = null
                                        }
                                        forceSoftwareLayer = true
                                        pageErrorMessage = "Tampilan pembayaran direset oleh sistem untuk menjaga kestabilan. Ketuk tombol di bawah untuk memuat ulang."
                                    }
                                ).also { webViewRef = it }
                            },
                            onRelease = { wv ->
                                disposeSecureWebView(wv)
                                if (webViewRef === wv) {
                                    webViewRef = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MidtransInAppCheckoutDialog(
    checkoutUrl: String,
    customerName: String,
    onFinishedOrClosed: () -> Unit
) {
    val safeUrl = remember(checkoutUrl) {
        MidtransPaymentService.validateTrustedCheckoutUrl(checkoutUrl)
    } ?: return

    val lifecycleOwner = LocalLifecycleOwner.current
    var loadProgress by remember(safeUrl) { mutableIntStateOf(15) }
    var webViewRef by remember(safeUrl) { mutableStateOf<WebView?>(null) }
    var reloadNonce by remember(safeUrl) { mutableIntStateOf(0) }
    var forceSoftwareLayer by remember(safeUrl) { mutableStateOf(false) }
    var pageErrorMessage by remember(safeUrl) { mutableStateOf<String?>(null) }

    DisposableEffect(safeUrl, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            if (wv in disposedWebViews) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { wv.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { wv.onResume() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Dialog(
        onDismissRequest = onFinishedOrClosed,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 16.dp)
                .testTag("midtrans_in_app_checkout_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pembayaran Midtrans • $customerName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Semua proses tetap di dalam aplikasi Buku Kredit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onFinishedOrClosed,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("midtrans_checkout_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup dan tampilkan kode bayar"
                        )
                    }
                }

                if (pageErrorMessage == null && loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (pageErrorMessage != null) {
                        WebViewRecoveryPlaceholder(
                            message = pageErrorMessage!!,
                            onRetry = {
                                pageErrorMessage = null
                                forceSoftwareLayer = true
                                loadProgress = 15
                                reloadNonce++
                            }
                        )
                    } else {
                        key(safeUrl, reloadNonce) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    createSecureMidtransWebView(
                                        ctx = ctx,
                                        safeUrl = safeUrl,
                                        forceSoftwareLayer = forceSoftwareLayer,
                                        onProgress = { loadProgress = it },
                                        onFinishedCallback = onFinishedOrClosed,
                                        onMainFrameError = { msg ->
                                            pageErrorMessage = msg
                                        },
                                        onRendererGone = { failedView ->
                                            disposeSecureWebView(failedView)
                                            if (webViewRef === failedView) {
                                                webViewRef = null
                                            }
                                            forceSoftwareLayer = true
                                            pageErrorMessage = "Tampilan pembayaran direset oleh sistem untuk menjaga kestabilan. Ketuk tombol di bawah untuk memuat ulang."
                                        }
                                    ).also { webViewRef = it }
                                },
                                onRelease = { wv ->
                                    disposeSecureWebView(wv)
                                    if (webViewRef === wv) {
                                        webViewRef = null
                                    }
                                }
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onFinishedOrClosed,
                            modifier = Modifier.testTag("midtrans_checkout_done_sync_button")
                        ) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Selesai & Tampilkan Kode Bayar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WebViewRecoveryPlaceholder(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag("midtrans_webview_retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Muat Ulang Pembayaran")
        }
    }
}

private fun disposeSecureWebView(webView: WebView?) {
    if (webView == null) return
    if (!disposedWebViews.add(webView)) return
    runCatching {
        webView.webChromeClient = null
        webView.webViewClient = SafeTeardownWebViewClient
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.onPause()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.clearHistory()
        webView.clearFormData()
        webView.removeAllViews()
        webView.destroy()
    }
}

@Suppress("DEPRECATION")
@SuppressLint("SetJavaScriptEnabled")
private fun createSecureMidtransWebView(
    ctx: Context,
    safeUrl: String,
    forceSoftwareLayer: Boolean,
    onProgress: (Int) -> Unit,
    onFinishedCallback: () -> Unit,
    onMainFrameError: (String) -> Unit,
    onRendererGone: (WebView?) -> Unit
): WebView {
    // Free cached bitmaps before allocating Chromium renderer memory
    runCatching {
        CustomerMediaUtils.trimRamImageCache(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
    }
    val useSoftware = forceSoftwareLayer || shouldPreferSoftwareWebViewLayer(ctx)
    return WebView(ctx).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        if (useSoftware) {
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }
        }
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            setGeolocationEnabled(false)
            saveFormData = false
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgress(newProgress)
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase().orEmpty()
                val host = uri.host?.lowercase().orEmpty()

                // Intercept BukuKredit Midtrans redirect callbacks and refresh status immediately inside the app
                if (scheme == "bukukredit" ||
                    (scheme == "https" && host == "bukukredit.app" && uri.path.orEmpty().startsWith("/midtrans"))
                ) {
                    onFinishedCallback()
                    return true
                }

                // Keep all payment navigation inside the WebView (block non-HTTPS schemes & external redirects)
                if (scheme != "https") {
                    return true
                }
                return false
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    onMainFrameError("Gagal memuat halaman pembayaran Midtrans. Periksa koneksi internet lalu coba muat ulang.")
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                Log.w(
                    TAG_MIDTRANS_WEBVIEW,
                    "Midtrans WebView renderer gone (didCrash=${detail?.didCrash()})"
                )
                onRendererGone(view)
                // Always return true so Chromium never terminates the host app process
                return true
            }
        }
        loadUrl(safeUrl)
    }
}
