package com.autolyrics

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import android.content.Intent
import com.autolyrics.auto.LyricsBrowserService
import com.autolyrics.media.MediaTracker

class AutoLyricsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The screens are always dark, so dialogs must be too, or teal text lands on white
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        MediaTracker.init(this)
        try {
            startService(Intent(this, LyricsBrowserService::class.java))
        } catch (_: Exception) { }
    }
}
