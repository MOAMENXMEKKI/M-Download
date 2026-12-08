package com.moamenx.mdownload.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.moamenx.mdownload.data.DownloadTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAB_HOME = "home"
private const val TAB_BROWSE = "browse"
private const val TAB_SETUP = "setup"
private const val START_URL = "https://duckduckgo.com/"

@Composable
fun AppShell(
    vm: HomeViewModel,
    onOpen: (DownloadTask) -> Unit,
    onOpenExternal: (String) -> Unit
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(TAB_HOME) }
    val scope = rememberCoroutineScope()
    var adjustingHeader by remember { mutableStateOf(false) }
    val pickHeader = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { copyHeaderPhoto(context, uri) }
                if (saved != null) {
                    vm.setHeaderPhoto(saved.absolutePath)
                    adjustingHeader = true
                }
            }
        }
    }

    val address = remember { mutableStateOf(START_URL) }
    val pageUrl = remember { mutableStateOf("") }
    val loading = remember { mutableStateOf(false) }
    val backAvailable = remember { mutableStateOf(false) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    loading.value = true
                    if (url != null) pageUrl.value = url
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    loading.value = false
                    if (url != null) {
                        pageUrl.value = url
                        address.value = url
                    }
                    backAvailable.value = view?.canGoBack() == true
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme.orEmpty()
                    if (scheme == "http" || scheme == "https") return false
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    return true
                }
            }
            webChromeClient = WebChromeClient()
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    LaunchedEffect(tab) {
        if (tab == TAB_BROWSE && webView.url == null) webView.loadUrl(START_URL)
    }

    fun go(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return
        val target = when {
            text.startsWith("http://") || text.startsWith("https://") -> text
            text.contains(" ") || !text.contains(".") -> "https://duckduckgo.com/?q=" + Uri.encode(text)
            else -> "https://$text"
        }
        webView.loadUrl(target)
    }

    fun readClipboard(): String? {
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return null
        val clip = manager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        val text = clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        return Regex("https?://\\S+").find(text)?.value
    }

    BackHandler(enabled = vm.sheetOpen || tab != TAB_HOME) {
        when {
            vm.sheetOpen -> vm.closeSheet()
            tab == TAB_BROWSE && backAvailable.value -> webView.goBack()
            else -> tab = TAB_HOME
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AuroraBackdrop()

        AndroidView(
            factory = { webView },
            update = { view ->
                view.visibility = if (tab == TAB_BROWSE) View.VISIBLE else View.GONE
            },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 62.dp)
        )

        when (tab) {
            TAB_HOME -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                HomeScreen(
                    vm = vm,
                    onOpen = onOpen,
                    onPickHeader = {
                        pickHeader.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onAdjustHeader = { adjustingHeader = true },
                    onPaste = {
                        val link = readClipboard()
                        if (link != null) {
                            vm.openFor(link)
                        } else {
                            Toast.makeText(context, "No link in the clipboard", Toast.LENGTH_SHORT).show()
                        }
                    },
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp)
                )
            }

            TAB_SETUP -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                SetupScreen(
                    vm = vm,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp)
                )
            }

            else -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                BrowserScreen(
                    address = address.value,
                    onAddressChange = { address.value = it },
                    onGo = { go(address.value) },
                    canGoBack = backAvailable.value,
                    onBack = { if (webView.canGoBack()) webView.goBack() },
                    loading = loading.value,
                    reading = vm.resolving,
                    onDownload = {
                        val target = pageUrl.value.ifBlank { address.value }
                        if (target.isNotBlank()) vm.openFor(target)
                    },
                    onClose = { tab = TAB_HOME }
                )
            }
        }

        BottomDock(
            current = tab,
            onHome = { tab = TAB_HOME },
            onBrowse = { tab = TAB_BROWSE },
            onSetup = { tab = TAB_SETUP },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        if (adjustingHeader && vm.headerPath.isNotBlank()) {
            HeaderAdjustSheet(
                path = vm.headerPath,
                scale = vm.headerScale,
                focusX = vm.headerFocusX,
                focusY = vm.headerFocusY,
                onCancel = { adjustingHeader = false },
                onSave = { scale, focusX, focusY ->
                    vm.saveHeaderPlacement(scale, focusX, focusY)
                    adjustingHeader = false
                }
            )
        }

        if (vm.sheetOpen) {
            ResolveSheet(
                vm = vm,
                onDismiss = vm::closeSheet,
                onCopy = {
                    val manager = context.getSystemService(ClipboardManager::class.java)
                    manager?.setPrimaryClip(ClipData.newPlainText("link", vm.url))
                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                },
                onOpenExternal = onOpenExternal
            )
        }
    }
}

@Composable
private fun AuroraBackdrop() {
    val aurora = LocalAurora.current ?: return
    val base = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().background(aurora)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to base.copy(alpha = 0f),
                        0.32f to base.copy(alpha = 0.4f),
                        0.62f to base.copy(alpha = 0.9f),
                        1f to base
                    )
                )
        )
    }
}

/** Copies the picked photo into app storage so the choice survives the picker's grant. */
private fun copyHeaderPhoto(context: android.content.Context, uri: Uri): File? = runCatching {
    val target = File(context.filesDir, "header_photo.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    target
}.getOrNull()
