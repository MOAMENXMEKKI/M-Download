package com.moamenx.mdownload

import android.app.Application
import com.moamenx.mdownload.data.TaskStore
import com.moamenx.mdownload.download.DownloadQueue
import com.moamenx.mdownload.download.YtDlpEngine

class MDownloadApp : Application() {

    override fun onCreate() {
        super.onCreate()
        YtDlpEngine.init(this)
        TaskStore.init(this)
        DownloadQueue.init(this)
    }
}
