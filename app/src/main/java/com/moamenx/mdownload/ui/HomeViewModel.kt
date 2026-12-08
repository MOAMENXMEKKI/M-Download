package com.moamenx.mdownload.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.Prefs
import com.moamenx.mdownload.data.TaskState
import com.moamenx.mdownload.data.TaskStore
import com.moamenx.mdownload.download.DownloadQueue
import com.moamenx.mdownload.download.LinkInfo
import com.moamenx.mdownload.download.Pinterest
import com.moamenx.mdownload.download.YtDlpEngine
import com.moamenx.mdownload.util.IconSwitcher
import com.moamenx.mdownload.util.LinkKinds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One row in the format list shown inline under the input. */
data class FormatOption(
    val id: String,
    val title: String,
    val subtitle: String
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private companion object {
        /** How long the same clipboard link counts as the same copy. */
        const val INTAKE_WINDOW_MS = 20_000L
    }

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

    /** Set when a link resolves to a direct file (Pinterest pins), empty otherwise. */
    var directUrl by mutableStateOf("")
        private set

    var theme by mutableStateOf(ThemeChoice.from(Prefs.themeName))
        private set
    var iconName by mutableStateOf(Prefs.iconName)
        private set
    var autoDownload by mutableStateOf(Prefs.autoDownload)
        private set

    // Header photo, stored as a scale plus a focus offset in fractions of the frame.
    var headerPath by mutableStateOf("")
        private set
    var headerScale by mutableStateOf(1f)
        private set
    var headerFocusX by mutableStateOf(0f)
        private set
    var headerFocusY by mutableStateOf(0f)
        private set

    private var resolveToken = 0

    init {
        headerPath = Prefs.headerPath
        headerScale = Prefs.headerScale
        headerFocusX = Prefs.headerFocusX
        headerFocusY = Prefs.headerFocusY
    }

    /** True when the inline block should show the error state. */
    val resolveFailed: Boolean
        get() = url.isNotBlank() && !resolving && resolvedTitle.isBlank()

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

    fun onUrlChange(value: String) {
        url = value
        clearResolved()
        // An emptied field means the last clipboard link is finished with, so the same link
        // can be taken again straight away.
        if (value.isBlank()) forgetIntake()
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

    /** Fills the field with a link and reads it. With auto-download on, a good link starts itself. */
    fun openFor(link: String, autoStart: Boolean? = null) {
        val clean = link.trim()
        if (clean.isEmpty()) return
        url = clean
        clearResolved()
        kind = LinkKinds.detect(clean)
        quality = "best"
        resolve(autoStart = autoStart ?: autoDownload)
    }

    fun resolve(autoStart: Boolean = false) {
        val link = url.trim()
        if (link.isEmpty()) return
        val token = ++resolveToken
        if (Pinterest.isPinterest(link)) {
            viewModelScope.launch {
                resolving = true
                note = ""
                val media = withContext(Dispatchers.IO) {
                    Pinterest.resolve(link, preferVideo = kind == DownloadKind.VIDEO)
                }
                if (token != resolveToken) return@launch
                resolving = false
                if (media == null) {
                    note = Pinterest.lastError ?: "That pin has no file this app can download"
                } else {
                    directUrl = media.mediaUrl
                    resolvedTitle = media.title
                    resolvedUploader = if (media.isVideo) "Pinterest video" else "Pinterest image"
                    resolvedDuration = 0
                    note = ""
                    if (autoStart) download()
                }
            }
            return
        }
        if (kind == DownloadKind.FILE) {
            resolvedTitle = link.substringAfterLast('/').substringBefore('?').ifBlank { link }
            resolvedUploader = ""
            resolvedDuration = 0
            note = ""
            if (autoStart) download()
            return
        }
        viewModelScope.launch {
            resolving = true
            note = ""
            val info = withContext(Dispatchers.IO) { YtDlpEngine.resolveInfo(link) }
            if (token != resolveToken) return@launch
            resolving = false
            resolvedTitle = info?.title.orEmpty()
            resolvedUploader = info?.uploader.orEmpty()
            resolvedDuration = info?.durationSeconds ?: 0
            note = if (info == null) YtDlpEngine.lastError.orEmpty() else ""
            if (autoStart && info != null) download()
        }
    }

    fun download() {
        val link = url.trim()
        if (link.isEmpty()) return
        // A verified direct file (a Pinterest pin) is fetched as a plain file, so the
        // engine never touches it and the verified URL is exactly what gets downloaded.
        val direct = directUrl.isNotBlank()
        val task = DownloadTask(
            id = 0,
            url = if (direct) directUrl else link,
            title = resolvedTitle.ifBlank { hostLabel(link) },
            kind = if (direct) DownloadKind.FILE else kind,
            quality = quality
        )
        viewModelScope.launch {
            TaskStore.add(task)
            DownloadQueue.start(getApplication())
            url = ""
            clearResolved()
            note = ""
        }
    }

    /**
     * Takes a link from the clipboard without being asked. Skips the same link twice, skips
     * anything that does not look like media, and stays out of the way while a link is
     * already in the field or a download is running.
     */
    fun autoIntake(link: String): Boolean {
        val clean = link.trim()
        if (clean.isEmpty()) return false
        if (!LinkKinds.worthTaking(clean)) return false
        // Already showing this exact link, or busy with one: leave the field alone.
        if (clean == url.trim()) return false
        if (resolving) return false
        if (tasks.value.any { it.state.isActive }) return false
        // The same copy read twice in a row (resume and focus both fire) is skipped, but the
        // same link copied again later is taken, because the dedupe is time bound.
        val sameCopy = Prefs.lastIntake == clean &&
            System.currentTimeMillis() - Prefs.lastIntakeAt < INTAKE_WINDOW_MS
        if (sameCopy) return false
        Prefs.lastIntake = clean
        Prefs.lastIntakeAt = System.currentTimeMillis()
        openFor(clean)
        return true
    }

    /** Forgets the last clipboard link, so taking it again later is not treated as a repeat. */
    fun forgetIntake() {
        Prefs.lastIntake = ""
        Prefs.lastIntakeAt = 0L
    }

    fun chooseAutoDownload(enabled: Boolean) {
        autoDownload = enabled
        Prefs.autoDownload = enabled
    }

    fun chooseTheme(choice: ThemeChoice) {
        theme = choice
        Prefs.themeName = choice.id
    }

    fun chooseIcon(name: String) {
        // A launcher that refuses the alias change must not take the screen down with it.
        runCatching { IconSwitcher.apply(getApplication(), name) }
        iconName = name
    }

    fun setHeaderPhoto(path: String) {
        Prefs.headerPath = path
        saveHeaderPlacement(1f, 0f, 0f)
        headerPath = path
    }

    fun saveHeaderPlacement(scale: Float, focusX: Float, focusY: Float) {
        Prefs.headerScale = scale
        Prefs.headerFocusX = focusX
        Prefs.headerFocusY = focusY
        headerScale = scale
        headerFocusX = focusX
        headerFocusY = focusY
    }

    fun removeHeaderPhoto() {
        Prefs.headerPath = ""
        headerPath = ""
        saveHeaderPlacement(1f, 0f, 0f)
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

    private fun clearResolved() {
        directUrl = ""
        resolvedTitle = ""
        resolvedUploader = ""
        resolvedDuration = 0
        note = ""
    }
}
