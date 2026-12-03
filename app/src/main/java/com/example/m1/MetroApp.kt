package com.example.m1

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.m1.db.MetroDatabaseHelper

/**
 * Application entry point for Ahmedabad Metro.
 * Initializes the local SQLite database singleton on startup and automatically
 * applies the user Light/Dark theme across passenger screens.
 */
class MetroApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Ensure SQLite database is created and seeded on startup
        MetroDatabaseHelper.getInstance(this).readableDatabase

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {
                UserThemeHelper.applyTheme(activity)
                UserLanguageHelper.applyLanguage(activity)
            }
            override fun onActivityResumed(activity: Activity) {
                UserThemeHelper.applyTheme(activity)
                UserLanguageHelper.applyLanguage(activity)
            }
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    companion object {
        lateinit var instance: MetroApp
            private set
    }
}
