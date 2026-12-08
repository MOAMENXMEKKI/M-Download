package com.moamenx.mdownload.data

/** What the user asked for. FILE means a plain file link, downloaded over HTTP. */
enum class DownloadKind {
    VIDEO, AUDIO, IMAGE, FILE;

    companion object {
        fun from(value: String?): DownloadKind =
            entries.firstOrNull { it.name == value } ?: VIDEO
    }
}

enum class TaskState {
    QUEUED, RESOLVING, DOWNLOADING, PROCESSING, COMPLETED, FAILED, CANCELED;

    val isActive: Boolean
        get() = this == QUEUED || this == RESOLVING || this == DOWNLOADING || this == PROCESSING

    companion object {
        fun from(value: String?): TaskState =
            entries.firstOrNull { it.name == value } ?: QUEUED
    }
}

data class DownloadTask(
    val id: Long,
    val url: String,
    val title: String = "",
    val kind: DownloadKind = DownloadKind.VIDEO,
    val quality: String = "best",
    val state: TaskState = TaskState.QUEUED,
    val progress: Int = 0,
    val fileName: String = "",
    val outputUri: String = "",
    val error: String = "",
    /** Final file size once the download finished. 0 while unknown. */
    val sizeBytes: Long = 0,
    /** Live numbers while a download runs: bytes so far, total when known, bytes per second. */
    val bytesDone: Long = 0,
    val bytesTotal: Long = 0,
    val speedBps: Long = 0,
    /** A picture to show next to the file while it downloads, when the link has one. */
    val thumbUrl: String = "",
    /** The link the person actually gave, so a row can name the site rather than a CDN host. */
    val sourceUrl: String = "",
    /** What the file is, so it opens in the right app. */
    val mimeType: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
