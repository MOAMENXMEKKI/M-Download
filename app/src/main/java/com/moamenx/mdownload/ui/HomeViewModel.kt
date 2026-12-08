package com.moamenx.mdownload.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState
import com.moamenx.mdownload.data.TaskStore
import com.moamenx.mdownload.download.DownloadQueue
import com.moamenx.mdownload.download.LinkInfo
import com.moamenx.mdownload.download.YtDlpEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One row in the format list on the resolve sheet. */
data class FormatOption(
    val id: String,
    val title: String,
    val subtitle: String
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    val tasks = TaskStore.tasks

    var url by mutableStateOf("")
        private set
    var kind by mutableStateOf(DownloadKind.VIDEO)
        private set
    var quality by mutableStateOf("best")
        private set
    var resolvedTitle by mutableStateOf("")
        private set
    var resolvedUploader by mutableStateOf("")
        private set
    var resolvedDuration by mutableStateOf(0)
        private set
    var resolving by mutableStateOf(false)
        private set
    var note by mutableStateOf("")
        private set
    var sheetOpen by mutableStateOf(false)
        private set
    var clipboardLink by mutableStateOf<String?>(null)
        private set

    private var lastSeenClipboard: String? = null
    private var dismissedClipboard: String? = null
    private var resolveToken = 0

    val formats: List<FormatOption>
        get() = when (kind) {
            DownloadKind.VIDEO -> listOf(
                FormatOption("best", "Best available", "MP4 · highest video + audio, merged"),
                FormatOption("1080", "1080p", "MP4 · up to 1080p"),
                FormatOption("720", "720p", "MP4 · up to 720p"),
                FormatOption("480", "480p", "MP4 · smaller file")
            )
            DownloadKind.AUDIO -> listOf(
                FormatOption("best", "MP3 audio", "Audio only · best quality, no video")
            )
            DownloadKind.IMAGE -> listOf(
                FormatOption("best", "Original image", "Full resolution, original format")
            )
            DownloadKind.FILE -> listOf(
                FormatOption("best", "Original file", "Straight download, no conversion")
            )
        }

    /** True when the sheet is showing a link the engine could not read. */
    val sheetFailed: Boolean
        get() = sheetOpen && !resolving && resolvedTitle.isBlank()

    fun onUrlChange(value: String) {
        url = value
        clearResolved()
    }

    fun onKindChange(value: DownloadKind) {
        kind = value
        quality = "best"
        clearResolved()
        if (url.isNotBlank()) resolve()
    }

    fun onFormatChange(id: String) {
        quality = id
    }

    /** Used by the paste card, the browser toolbar and the share intent. */
    fun openFor(link: String) {
        val clean = link.trim()
        if (clean.isEmpty()) return
        url = clean
        clearResolved()
        sheetOpen = true
        resolve()
    }

    fun openSheet() {
        if (url.isBlank()) return
        sheetOpen = true
        if (resolvedTitle.isBlank() && !resolving) resolve()
    }

    fun closeSheet() {
        sheetOpen = false
    }

    fun resolve() {
        val link = url.trim()
        if (link.isEmpty()) return
        val token = ++resolveToken
        if (kind == DownloadKind.FILE) {
            resolvedTitle = link.substringAfterLast('/').substringBefore('?').ifBlank { link }
            resolvedUploader = ""
            resolvedDuration = 0
            note = ""
            return
        }
        viewModelScope.launch {
            resolving = true
            note = ""
            val info = withContext(Dispatchers.IO) { YtDlpEngine.resolveInfo(link) }
            if (token != resolveToken) return@launch
            resolving = false
            applyInfo(info)
        }
    }

    private fun applyInfo(info: LinkInfo?) {
        resolvedTitle = info?.title.orEmpty()
        resolvedUploader = info?.uploader.orEmpty()
        resolvedDuration = info?.durationSeconds ?: 0
        note = if (info == null) YtDlpEngine.lastError.orEmpty() else ""
    }

    fun download() {
        val link = url.trim()
        if (link.isEmpty()) return
        val task = DownloadTask(
            id = 0,
            url = link,
            title = resolvedTitle.ifBlank { hostLabel(link) },
            kind = kind,
            quality = quality
        )
        viewModelScope.launch {
            TaskStore.add(task)
            DownloadQueue.start(getApplication())
            url = ""
            clearResolved()
            sheetOpen = false
            note = ""
        }
    }

    fun cancel(id: Long) = DownloadQueue.cancel(id)

    fun retry(task: DownloadTask) {
        viewModelScope.launch {
            TaskStore.update(task.copy(state = TaskState.QUEUED, progress = 0, error = ""))
            DownloadQueue.start(getApplication())
        }
    }

    fun remove(id: Long) {
        viewModelScope.launch { TaskStore.remove(id) }
    }

    fun clearFinished() {
        viewModelScope.launch { TaskStore.clearFinished() }
    }

    fun updateEngine() {
        viewModelScope.launch {
            note = "Updating the engine..."
            note = withContext(Dispatchers.IO) { YtDlpEngine.updateEngine(getApplication()) }
        }
    }

    fun engineReady(): Boolean = YtDlpEngine.isReady()

    fun engineError(): String = YtDlpEngine.lastError.orEmpty()

    /**
     * Called when the app comes to the foreground. Android only hands the clipboard to a
     * focused app (API 29+), so this can never run from a background service.
     */
    fun offerClipboard(link: String) {
        if (link == lastSeenClipboard) return
        lastSeenClipboard = link
        if (link == dismissedClipboard) return
        if (url.isNotBlank() || sheetOpen) return
        clipboardLink = link
    }

    fun useClipboard() {
        val link = clipboardLink
        clipboardLink = null
        if (link != null) openFor(link)
    }

    fun dismissClipboard() {
        dismissedClipboard = clipboardLink
        clipboardLink = null
    }

    fun clearNote() {
        note = ""
    }

    private fun clearResolved() {
        resolvedTitle = ""
        resolvedUploader = ""
        resolvedDuration = 0
        note = ""
    }
}
