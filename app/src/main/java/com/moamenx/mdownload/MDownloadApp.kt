package com.moamenx.mdownload

import android.app.Application
import com.moamenx.mdownload.data.Prefs
import com.moamenx.mdownload.data.TaskStore
import com.moamenx.mdownload.download.DownloadQueue
import com.moamenx.mdownload.download.YtDlpEngine
import com.moamenx.mdownload.util.IconSwitcher

class MDownloadApp : Application() {

    override fun onCreate() {
        super.onCreate()
        YtDlpEngine.init(this)
        Prefs.init(this)
        IconSwitcher.apply(this, Prefs.iconName)
        TaskStore.init(this)
        DownloadQueue.init(this)
        Thread { runCatching { YtDlpEngine.ensureEngineFresh(this) } }.start()
    }
}
