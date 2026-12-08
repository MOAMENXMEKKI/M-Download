package com.moamenx.mdownload.download

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.moamenx.mdownload.data.DownloadKind
import com.moamenx.mdownload.data.DownloadTask
import com.moamenx.mdownload.data.TaskState
import com.moamenx.mdownload.data.TaskStore
import com.moamenx.mdownload.util.Names
import java.io.File
import java.io.IOException
import java.util.Collections

/**
 * Runs the queue one task at a time. Every yt-dlp job is a Python process, so a single
 * active download keeps memory sane on mid range phones.
 */
object DownloadQueue {

    private lateinit var appContext: Context
    private val canceled: MutableSet<Long> = Collections.synchronizedSet(mutableSetOf())

    @Volatile
    private var running = false

    @Volatile
    private var currentProcessId: String? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun start(context: Context) {
        ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
    }

    fun cancel(taskId: Long) {
        canceled.add(taskId)
        currentProcessId?.let { YtDlpEngine.cancel(it) }
    }

    fun isCanceled(taskId: Long): Boolean = canceled.contains(taskId)

    /** Works through queued tasks; returns when the queue is empty. */
    suspend fun drain(onUpdate: (DownloadTask) -> Unit) {
        if (running) return
        running = true
        try {
            while (true) {
                val queued = TaskStore.nextQueued() ?: break
                runTask(queued, onUpdate)
            }
        } finally {
            running = false
        }
    }

    private suspend fun runTask(initial: DownloadTask, onUpdate: (DownloadTask) -> Unit) {
        var task = initial.copy(state = TaskState.RESOLVING, progress = 0, error = "", updatedAt = now())
        TaskStore.update(task)
        onUpdate(task)

        val workDir = File(File(appContext.filesDir, "staging"), task.id.toString())
        workDir.mkdirs()
        val before = workDir.listFiles()?.map { it.name }?.toSet() ?: emptySet()

        try {
            var lastReported = -1
            val onProgress: (Int, Long, Long, Long) -> Unit = { raw, done, total, speed ->
                val percent = raw.coerceIn(0, 100)
                if (percent != lastReported) {
                    lastReported = percent
                    task = task.copy(
                        state = TaskState.DOWNLOADING,
                        progress = percent,
                        bytesDone = done,
                        bytesTotal = total,
                        speedBps = speed,
                        updatedAt = now()
                    )
                    TaskStore.reportLive(task.id, percent, done, total, speed)
                    onUpdate(task)
                }
            }

            val produced: File = if (task.kind == DownloadKind.FILE) {
                onProgress(0, 0L, 0L, 0L)
                var contentType = ""
                val target = File(workDir, task.fileName.ifBlank { nameForDirectLink(task.url) })
                val fetched = DirectDownloader.download(
                    url = task.url,
                    target = target,
                    onProgress = { percent, done, total -> onProgress(percent, done, total, 0L) },
                    isCanceled = { isCanceled(task.id) },
                    onContentType = { contentType = it }
                )
                // A media address usually carries no file name, so the ending comes from what
                // the server said the file is. Without this a video lands as download.bin.
                val wantedExtension = Names.extensionFor(contentType, task.url)
                val named = if (fetched.extension.equals(wantedExtension, ignoreCase = true)) {
                    fetched
                } else {
                    val renamed = File(fetched.parentFile, fetched.nameWithoutExtension + "." + wantedExtension)
                    if (fetched.renameTo(renamed)) renamed else fetched
                }
                task = task.copy(
                    mimeType = contentType.substringBefore(';').trim().ifBlank {
                        MediaPublisher.mimeFor(named.name)
                    }
                )
                named
            } else {
                val processId = "mdownload-${task.id}"
                currentProcessId = processId
                YtDlpEngine.download(task.url, task.kind, task.quality, workDir, processId, onProgress)
                currentProcessId = null
                workDir.listFiles()
                    ?.filter { it.isFile && it.length() > 0 && it.name !in before }
                    ?.maxByOrNull { it.length() }
                    ?: throw IOException("The engine finished but produced no file")
            }

            task = task.copy(
                state = TaskState.PROCESSING,
                progress = 100,
                title = task.title.ifBlank { produced.nameWithoutExtension },
                fileName = produced.name,
                mimeType = task.mimeType.ifBlank { MediaPublisher.mimeFor(produced.name) },
                updatedAt = now()
            )
            TaskStore.update(task)
            onUpdate(task)

            val uri = MediaPublisher.publish(
                appContext,
                produced,
                mimeType = task.mimeType.ifBlank { MediaPublisher.mimeFor(produced.name) }
            )
            workDir.deleteRecursively()

            task = task.copy(state = TaskState.COMPLETED, outputUri = uri, error = "", updatedAt = now())
            TaskStore.update(task)
            onUpdate(task)
        } catch (t: Throwable) {
            val wasCanceled = canceled.remove(task.id)
            workDir.deleteRecursively()
            task = task.copy(
                state = if (wasCanceled) TaskState.CANCELED else TaskState.FAILED,
                error = if (wasCanceled) "" else (t.message ?: t.javaClass.simpleName),
                updatedAt = now()
            )
            TaskStore.update(task)
            onUpdate(task)
        } finally {
            currentProcessId = null
        }
    }

    private fun nameForDirectLink(url: String): String {
        val fromPath = url.substringBefore('?').substringAfterLast('/').trim()
        val cleaned = fromPath.ifBlank { "download" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (cleaned.contains('.')) cleaned else "$cleaned.bin"
    }

    private fun now(): Long = System.currentTimeMillis()
}
