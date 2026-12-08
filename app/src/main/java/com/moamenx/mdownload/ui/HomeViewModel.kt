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
import com.moamenx.mdownload.download.YtDlpEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var resolvedMeta by mutableStateOf("")
        private set
    var resolving by mutableStateOf(false)
        private set
    var note by mutableStateOf("")
        private set

    fun onUrlChange(value: String) {
        url = value
        resolvedTitle = ""
        resolvedMeta = ""
    }

    fun onKindChange(value: DownloadKind) {
        kind = value
        resolvedTitle = ""
        resolvedMeta = ""
        note = ""
    }

    fun onQualityChange(value: String) {
        quality = value
    }

    fun setSharedLink(link: String) {
        url = link.trim()
        resolvedTitle = ""
        resolvedMeta = ""
        note = ""
        if (url.isNotEmpty()) resolve()
    }

    fun resolve() {
        val link = url.trim()
        if (link.isEmpty()) return
        if (kind == DownloadKind.FILE) {
            resolvedTitle = link.substringAfterLast('/').substringBefore('?')
            resolvedMeta = ""
            note = "Direct file link"
            return
        }
        viewModelScope.launch {
            resolving = true
            note = ""
            val info = withContext(Dispatchers.IO) { YtDlpEngine.resolveInfo(link) }
            resolving = false
            resolvedTitle = info?.title.orEmpty()
            resolvedMeta = info?.let { describe(it) }.orEmpty()
            note = if (info == null) "Could not read this link yet. You can still try." else ""
        }
    }

    fun enqueue() {
        val link = url.trim()
        if (link.isEmpty()) return
        val task = DownloadTask(
            id = 0,
            url = link,
            title = resolvedTitle,
            kind = kind,
            quality = quality
        )
        viewModelScope.launch {
            TaskStore.add(task)
            DownloadQueue.start(getApplication())
            resolvedTitle = ""
            resolvedMeta = ""
            url = ""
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
            note = "Updating engine..."
            val result = withContext(Dispatchers.IO) { YtDlpEngine.updateEngine(getApplication()) }
            note = result
        }
    }

    private fun describe(info: com.moamenx.mdownload.download.LinkInfo): String {
        val parts = mutableListOf<String>()
        if (info.durationSeconds > 0) {
            val minutes = info.durationSeconds / 60
            val seconds = info.durationSeconds % 60
            parts += if (minutes >= 60) {
                val hours = minutes / 60
                "%d:%02d:%02d".format(hours, minutes % 60, seconds)
            } else {
                "%d:%02d".format(minutes, seconds)
            }
        }
        if (info.uploader.isNotBlank()) parts += info.uploader
        return parts.joinToString("  ·  ")
    }
}
