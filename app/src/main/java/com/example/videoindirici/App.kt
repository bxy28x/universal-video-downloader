package com.example.videoindirici

import android.app.Application
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Thread {
            try {
                YoutubeDL.getInstance().init(this)
                FFmpeg.getInstance().init(this)
                ready = true
            } catch (e: Exception) {
                error = e.message ?: "Başlatma hatası"
            }
            finished = true
        }.start()
    }

    companion object {
        @Volatile var ready = false
        @Volatile var finished = false
        @Volatile var error: String? = null
    }
}
