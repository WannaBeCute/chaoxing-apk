package com.cxrunner.app

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.cxrunner.app.data.AppFiles
import com.cxrunner.app.data.SettingsStore
import com.cxrunner.app.data.UpdateManager
import com.cxrunner.app.service.ScheduleScheduler

class RunnerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        AppFiles.init(this)
        SettingsStore.init(this)
        // 版本检查只读 versionName + 本地 json，不联网，放这里没有开销
        UpdateManager.init(this)
        AppFiles.prepare()
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }
        // 冷启动时补登记定时启动闹钟：
        // Android 会杀掉进程但不一定会发 BOOT_COMPLETED，被用户手动划掉后
        // 闹钟也可能丢失，这里以进程启动作为一个兜底重排点。
        ScheduleScheduler.sync(this)
        publishLastCrash()
    }

    /** 记录未捕获崩溃到私有文件，下次启动复制到 Download，方便定位闪退原因 */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                File(filesDir, "last_crash.txt").writeText(sw.toString())
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun publishLastCrash() {
        val f = File(filesDir, "last_crash.txt")
        if (!f.exists()) return
        Thread {
            try {
                val bytes = f.readBytes()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, "chaoxing-crash.txt")
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                }
                f.delete()
            } catch (_: Throwable) {
            }
        }.start()
    }
}
