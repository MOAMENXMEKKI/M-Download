package com.moamenx.mdownload.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Tiny JSON backed store for the download queue. Deliberately not Room: the queue is
 * small, and a single file keeps the build free of annotation processors.
 */
object TaskStore {

    private lateinit var file: File
    private val mutex = Mutex()

    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    fun init(context: Context) {
        if (::file.isInitialized) return
        file = File(context.applicationContext.filesDir, "tasks.json")
        _tasks.value = read()
    }

    fun get(id: Long): DownloadTask? = _tasks.value.firstOrNull { it.id == id }

    suspend fun add(task: DownloadTask): DownloadTask = mutex.withLock {
        val nextId = (_tasks.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val stored = task.copy(id = nextId, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        write(_tasks.value + stored)
        stored
    }

    suspend fun update(task: DownloadTask) = mutex.withLock {
        val list = _tasks.value.map { if (it.id == task.id) task else it }
        write(list)
    }

    /** Live progress with the byte counts and speed the downloading card shows. */
    fun reportLive(id: Long, progress: Int, bytesDone: Long, bytesTotal: Long, speedBps: Long) {
        _tasks.value = _tasks.value.map { task ->
            if (task.id == id) {
                task.copy(
                    progress = progress,
                    bytesDone = bytesDone,
                    bytesTotal = bytesTotal,
                    speedBps = speedBps,
                    state = TaskState.DOWNLOADING,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                task
            }
        }
    }

    /**
     * Live progress for the UI. Deliberately does not touch the file: writing on every
     * percent would hammer storage for no benefit, and the final state is persisted anyway.
     */
    fun reportProgress(id: Long, progress: Int) {
        val list = _tasks.value.map { task ->
            if (task.id == id) {
                task.copy(progress = progress, state = TaskState.DOWNLOADING, updatedAt = System.currentTimeMillis())
            } else {
                task
            }
        }
        _tasks.value = list
    }

    suspend fun remove(id: Long) = mutex.withLock {
        write(_tasks.value.filterNot { it.id == id })
    }

    suspend fun nextQueued(): DownloadTask? = _tasks.value
        .filter { it.state == TaskState.QUEUED }
        .minByOrNull { it.createdAt }

    suspend fun clearFinished() = mutex.withLock {
        write(_tasks.value.filter { it.state.isActive })
    }

    private fun write(list: List<DownloadTask>) {
        _tasks.value = list.sortedByDescending { it.createdAt }
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        runCatching { file.writeText(array.toString()) }
    }

    private fun read(): List<DownloadTask> {
        if (!file.exists()) return emptyList()
        val text = runCatching { file.readText() }.getOrElse { return emptyList() }
        if (text.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(text)
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
                .sortedByDescending { it.createdAt }
        }.getOrElse { emptyList() }
    }

    private fun toJson(task: DownloadTask): JSONObject = JSONObject().apply {
        put("id", task.id)
        put("url", task.url)
        put("title", task.title)
        put("kind", task.kind.name)
        put("quality", task.quality)
        put("state", task.state.name)
        put("progress", task.progress)
        put("fileName", task.fileName)
        put("outputUri", task.outputUri)
        put("error", task.error)
        put("sizeBytes", task.sizeBytes)
        put("createdAt", task.createdAt)
        put("updatedAt", task.updatedAt)
    }

    private fun fromJson(json: JSONObject): DownloadTask = DownloadTask(
        id = json.optLong("id"),
        url = json.optString("url"),
        title = json.optString("title"),
        kind = DownloadKind.from(json.optString("kind")),
        quality = json.optString("quality", "best"),
        state = TaskState.from(json.optString("state")),
        progress = json.optInt("progress"),
        fileName = json.optString("fileName"),
        outputUri = json.optString("outputUri"),
        error = json.optString("error"),
        sizeBytes = json.optLong("sizeBytes"),
        createdAt = json.optLong("createdAt"),
        updatedAt = json.optLong("updatedAt")
    )
}
