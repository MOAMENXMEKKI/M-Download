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
        get() = if (ready()) sp.getString(KEY_ICON, "monoline_mint") ?: "monoline_mint" else "violet"
        set(value) {
            if (ready()) sp.edit().putString(KEY_ICON, value).apply()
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

    private const val KEY_LAST_INTAKE = "last_intake"
    private const val KEY_LAST_INTAKE_AT = "last_intake_at"
    private const val KEY_AUTO_DOWNLOAD = "auto_download"
}
