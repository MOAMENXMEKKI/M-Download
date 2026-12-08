package com.moamenx.mdownload.ui

import android.app.Application
import android.net.Uri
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
import com.moamenx.mdownload.download.Instagram
import com.moamenx.mdownload.download.Pinterest
import com.moamenx.mdownload.download.ShortLinks
import com.moamenx.mdownload.download.TikTok
import com.moamenx.mdownload.download.YtDlpEngine
import com.moamenx.mdownload.util.IconSwitcher
import com.moamenx.mdownload.util.LinkKinds
import com.moamenx.mdownload.util.Names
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
    /** The address after short links are followed. Empty until a link has been read. */
    var expandedUrl by mutableStateOf("")
    /** The name the file will be saved under, worked out while the link is read. */
    var resolvedFileName by mutableStateOf("")
        private set

    var theme by mutableStateOf(ThemeChoice.from(Prefs.themeName))
        private set
    var iconName by mutableStateOf(Prefs.iconName)
        private set
    var autoDownload by mutableStateOf(Prefs.autoDownload)
        private set

    private var resolveToken = 0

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
        viewModelScope.launch {
            resolving = true
            note = ""
            // A reason a site reader works out for itself, kept so the engine's generic
            // fallback sentence cannot bury it later in this same resolve.
            var specificNote = ""
            // A short share link hides the real address. Follow it first, so the right
            // extractor runs and the app knows what kind of file it is looking at.
            val target = withContext(Dispatchers.IO) {
                if (ShortLinks.isShort(link)) ShortLinks.expand(link) else link
            }
            if (token != resolveToken) return@launch
            expandedUrl = target
            val detected = LinkKinds.detect(target)
            if (detected != kind) {
                kind = detected
                quality = "best"
            }

            // Instagram hides its media behind a logged-in client, so the three routes a web
            // client uses are tried in order before the engine is asked at all.
            if (kind != DownloadKind.AUDIO && Instagram.isInstagram(target)) {
                val media = withContext(Dispatchers.IO) { Instagram.resolve(target) }
                if (token != resolveToken) return@launch
                if (media != null) {
                    resolving = false
                    directUrl = media.mediaUrl
                    resolvedTitle = media.title.ifBlank {
                        if (media.isVideo) "Instagram video" else "Instagram photo"
                    }
                    resolvedUploader = media.author.ifBlank { "Instagram" }
                    resolvedFileName = Names.mediaFileName(
                        author = media.author,
                        id = media.code,
                        site = "Instagram",
                        extension = if (media.isVideo) "mp4" else "jpg"
                    )
                    resolvedDuration = 0
                    note = ""
                    if (autoStart) download()
                    return@launch
                }
                // Every route came back empty: say what that means, plainly. Kept aside so the
                // engine's generic fallback cannot bury the reason the reader established.
                specificNote = "This post needs a signed-in account. Instagram only serves it to a logged-in " +
                    "browser, and the app has no cookies for it."
                note = specificNote
            }

            // TikTok hands its own page the playable file, so it is read here first; the
            // engine still runs as the fallback when the page gives nothing.
            if (kind != DownloadKind.AUDIO && TikTok.isTikTok(target)) {
                val media = withContext(Dispatchers.IO) { TikTok.resolve(target) }
                if (token != resolveToken) return@launch
                if (media != null) {
                    resolving = false
                    directUrl = media.mediaUrl
                    resolvedTitle = media.title.ifBlank { if (media.isVideo) "TikTok video" else "TikTok photo" }
                    resolvedUploader = media.author
                    val postId = media.videoId.ifBlank { idFromUrl(target) }
                    val ending = if (media.isVideo) "mp4" else "jpg"
                    resolvedFileName = if (media.author.isBlank()) {
                        // No author on the page: the post id on its own still beats "download".
                        "${postId.ifBlank { "tiktok" }}.$ending"
                    } else {
                        Names.mediaFileName(media.author, postId, "TikTok", ending)
                    }
                    resolvedDuration = 0
                    note = ""
                    if (autoStart) download()
                    return@launch
                }
                // The page gave no file: say why, in the app's own words rather than a bare retry.
                specificNote = TikTok.lastError.ifBlank { "TikTok gave no file for this post." }
                note = specificNote
            }

            if (Pinterest.isPinterest(target)) {
                val media = withContext(Dispatchers.IO) {
                    Pinterest.resolve(target, preferVideo = kind == DownloadKind.VIDEO)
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
                return@launch
            }

            if (kind == DownloadKind.FILE) {
                resolvedTitle = target.substringAfterLast('/').substringBefore('?').ifBlank { target }
                resolvedUploader = ""
                resolvedDuration = 0
                note = ""
                resolving = false
                if (autoStart) download()
                return@launch
            }

            val info = withContext(Dispatchers.IO) { YtDlpEngine.resolveInfo(target) }
            if (token != resolveToken) return@launch
            resolving = false
            resolvedTitle = info?.title.orEmpty()
            resolvedUploader = info?.uploader.orEmpty()
            resolvedDuration = info?.durationSeconds ?: 0
            val engineNote = YtDlpEngine.lastError.orEmpty()
            note = if (info == null) {
                // A reason a site reader already established beats the engine's generic
                // signed-in sentence, which is the one it reaches for whenever it is stuck.
                if (specificNote.isNotBlank() && engineNote.contains("signed-in account")) specificNote
                else engineNote.ifBlank { specificNote }
            } else ""
            if (autoStart && info != null) download()
        }
    }

    fun download() {
        val link = url.trim()
        if (link.isEmpty()) return
        // A verified direct file (a Pinterest pin) is fetched as a plain file, so the
        // engine never touches it and the verified URL is exactly what gets downloaded.
        val direct = directUrl.isNotBlank()
        val target = expandedUrl.ifBlank { link }
        Prefs.markHandled(link)
        val task = DownloadTask(
            id = 0,
            url = if (direct) directUrl else target,
            title = resolvedTitle.ifBlank { hostLabel(link) },
            kind = if (direct) DownloadKind.FILE else kind,
            quality = quality,
            // The name worked out while the link was read. Without it the row and the file
            // both fall back to the CDN's own idea of a name, which is no name at all.
            fileName = resolvedFileName,
            sourceUrl = link,
            thumbUrl = if (direct && kind != DownloadKind.AUDIO) directUrl else ""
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
    fun autoIntake(link: String): String? {
        val clean = link.trim()
        if (clean.isEmpty()) return null
        if (!LinkKinds.worthTaking(clean)) return null
        // Already showing this exact link, or busy with one: leave the field alone.
        if (clean == url.trim()) return null
        if (resolving) return null
        if (tasks.value.any { it.state.isActive }) return null
        // The same copy read twice in a row (resume and focus both fire) is skipped, but the
        // same link copied again later is taken, because the dedupe is time bound.
        val sameCopy = Prefs.lastIntake == clean &&
            System.currentTimeMillis() - Prefs.lastIntakeAt < INTAKE_WINDOW_MS
        if (sameCopy) return null
        Prefs.lastIntake = clean
        Prefs.lastIntakeAt = System.currentTimeMillis()
        // A link this app already downloaded is filled in and read, but never started again
        // by itself; the download button is the way to ask for a second copy.
        val seen = Prefs.wasHandled(clean)
        openFor(clean, autoStart = if (seen) false else autoDownload)
        return when {
            seen -> "Already downloaded. Tap download for another copy."
            autoDownload -> "Started from the clipboard"
            else -> "Link taken from the clipboard"
        }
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

    /**
     * Deletes a download for real: the saved file, the staging copy, then the row. Removing
     * only the row would leave the file sitting on the phone.
     */
    fun delete(task: DownloadTask) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { deleteFiles(task) }
            TaskStore.remove(task.id)
        }
    }

    /** Clears every finished row, and the files that go with them. */
    fun clearFinished() {
        viewModelScope.launch {
            val finished = tasks.value.filter { !it.state.isActive }
            withContext(Dispatchers.IO) { finished.forEach { deleteFiles(it) } }
            TaskStore.clearFinished()
        }
    }

    private fun deleteFiles(task: DownloadTask) {
        val app = getApplication<Application>()
        val uri = task.outputUri
        if (uri.startsWith("content://")) {
            runCatching { app.contentResolver.delete(Uri.parse(uri), null, null) }
        } else if (uri.startsWith("/")) {
            runCatching { java.io.File(uri).delete() }
        }
        runCatching {
            java.io.File(java.io.File(app.filesDir, "staging"), task.id.toString()).deleteRecursively()
        }
    }

    /** The numeric id at the end of a media address, when the page did not give one. */
    private fun idFromUrl(url: String): String =
        Regex("(\\d{8,})").find(url)?.groupValues?.get(1).orEmpty()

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
        expandedUrl = ""
        resolvedFileName = ""
        resolvedTitle = ""
        resolvedUploader = ""
        resolvedDuration = 0
        note = ""
    }
}
