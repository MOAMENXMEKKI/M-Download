package com.moamenx.mdownload.data

import android.content.Context
import android.content.SharedPreferences

/** Small key-value store for the things that are not the queue. */
object Prefs {

    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = context.applicationContext.getSharedPreferences("mdownload", Context.MODE_PRIVATE)
    }

    private fun ready(): Boolean = ::sp.isInitialized

    var headerPath: String
        get() = if (ready()) sp.getString(KEY_HEADER_PATH, "").orEmpty() else ""
        set(value) {
            if (ready()) sp.edit().putString(KEY_HEADER_PATH, value).apply()
        }

    var headerScale: Float
        get() = if (ready()) sp.getFloat(KEY_HEADER_SCALE, 1f) else 1f
        set(value) {
            if (ready()) sp.edit().putFloat(KEY_HEADER_SCALE, value).apply()
        }

    var headerFocusX: Float
        get() = if (ready()) sp.getFloat(KEY_HEADER_FX, 0f) else 0f
        set(value) {
            if (ready()) sp.edit().putFloat(KEY_HEADER_FX, value).apply()
        }

    var headerFocusY: Float
        get() = if (ready()) sp.getFloat(KEY_HEADER_FY, 0f) else 0f
        set(value) {
            if (ready()) sp.edit().putFloat(KEY_HEADER_FY, value).apply()
        }

    var themeName: String
        get() = if (ready()) sp.getString(KEY_THEME, "soft") ?: "soft" else "soft"
        set(value) {
            if (ready()) sp.edit().putString(KEY_THEME, value).apply()
        }

    var iconName: String
        get() = if (ready()) sp.getString(KEY_ICON, "crown_white") ?: "crown_white" else "crown_white"
        set(value) {
            if (ready()) sp.edit().putString(KEY_ICON, value).apply()
        }

    /** When the engine last pulled a fresh yt-dlp build, so it does not do it on every launch. */
    var engineUpdatedAt: Long
        get() = if (ready()) sp.getLong(KEY_ENGINE_UPDATED, 0L) else 0L
        set(value) {
            if (ready()) sp.edit().putLong(KEY_ENGINE_UPDATED, value).apply()
        }

    /** When false, a clipboard link is still filled in and read, but never started by itself. */
    var autoDownload: Boolean
        get() = if (ready()) sp.getBoolean(KEY_AUTO_DOWNLOAD, true) else true
        set(value) {
            if (ready()) sp.edit().putBoolean(KEY_AUTO_DOWNLOAD, value).apply()
        }

    /** Last link that was taken from the clipboard, so a resume does not download it twice. */
    var lastIntake: String
        get() = if (ready()) sp.getString(KEY_LAST_INTAKE, "").orEmpty() else ""
        set(value) {
            if (ready()) sp.edit().putString(KEY_LAST_INTAKE, value).apply()
        }

    private const val KEY_HEADER_PATH = "header_path"
    private const val KEY_HEADER_SCALE = "header_scale"
    private const val KEY_HEADER_FX = "header_fx"
    private const val KEY_HEADER_FY = "header_fy"
    private const val KEY_THEME = "theme"
    private const val KEY_ICON = "icon"
    /** When the last clipboard link was taken, so the same copy is not read twice. */
    var lastIntakeAt: Long
        get() = if (ready()) sp.getLong(KEY_LAST_INTAKE_AT, 0L) else 0L
        set(value) {
            if (ready()) sp.edit().putLong(KEY_LAST_INTAKE_AT, value).apply()
        }

    /**
     * Links that were already downloaded, newest first, as "time\tlink" lines. A link in
     * here is never started by the clipboard again; tapping download still works.
     */
    fun wasHandled(link: String): Boolean {
        if (!ready()) return false
        val clean = link.trim()
        return handledLinks().any { it == clean }
    }

    fun markHandled(link: String) {
        if (!ready()) return
        val clean = link.trim()
        if (clean.isEmpty()) return
        val now = System.currentTimeMillis()
        val kept = keptWithTimes()
            .filter { it.second != clean && now - it.first < HANDLED_TTL_MS }
            .take(HANDLED_MAX - 1)
        val lines = listOf("$now\t$clean") + kept.map { "${it.first}\t${it.second}" }
        sp.edit().putString(KEY_HANDLED, lines.joinToString("\n")).apply()
    }

    private fun keptWithTimes(): List<Pair<Long, String>> {
        val raw = sp.getString(KEY_HANDLED, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('\t', limit = 2)
            val time = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val link = parts.getOrNull(1) ?: return@mapNotNull null
            time to link
        }
    }

    private fun handledLinks(): List<String> = keptWithTimes().map { it.second }

    private const val KEY_HANDLED = "handled_links"
    private const val HANDLED_MAX = 60
    private const val HANDLED_TTL_MS = 14L * 24 * 60 * 60 * 1000

    private const val KEY_LAST_INTAKE = "last_intake"
    private const val KEY_LAST_INTAKE_AT = "last_intake_at"
    private const val KEY_ENGINE_UPDATED = "engine_updated_at"
    private const val KEY_AUTO_DOWNLOAD = "auto_download"
}
