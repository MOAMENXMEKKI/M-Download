package com.moamenx.mdownload.ui

import android.content.ClipboardManager
import android.widget.Toast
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moamenx.mdownload.data.DownloadTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAB_HOME = "home"
private const val TAB_SETUP = "setup"

/**
 * Two destinations and one screen for the work: the home screen holds the paste field, the
 * resolved details and the queue. Nothing here opens another screen.
 */
@Composable
fun AppShell(vm: HomeViewModel, onOpen: (DownloadTask) -> Unit) {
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

    fun readClipboard(): String? {
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return null
        val clip = manager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        val text = clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        return Regex("https?://\\S+").find(text)?.value
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AuroraBackdrop()

        when (tab) {
            TAB_HOME -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                HomeScreen(
                    vm = vm,
                    onOpen = onOpen,
                    onPaste = {
                        val link = readClipboard()
                        if (link != null) {
                            vm.openFor(link)
                        } else {
                            Toast.makeText(context, "No link in the clipboard", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onPickHeader = {
                        pickHeader.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onAdjustHeader = { adjustingHeader = true },
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp)
                )
            }

            else -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                SetupScreen(
                    vm = vm,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp)
                )
            }
        }

        BottomDock(
            current = tab,
            onHome = { tab = TAB_HOME },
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
private fun copyHeaderPhoto(context: android.content.Context, uri: android.net.Uri): File? = runCatching {
    val target = File(context.filesDir, "header_photo.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    target
}.getOrNull()
