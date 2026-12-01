package com.example

import android.app.Application
import android.util.Log
import com.example.core.crash.NoviqCrashGuard
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class NoviqApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
        setupGlobalCrashHandler()
    }

    private fun initFirebaseSafely() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val app = try {
                    FirebaseApp.initializeApp(this)
                } catch (t: Throwable) {
                    Log.w("NoviqApp", "Automatic FirebaseApp init skipped or failed: ${t.message}")
                    null
                }

                if (app == null && FirebaseApp.getApps(this).isEmpty()) {
                    val options = FirebaseOptions.Builder()
                        .setApplicationId("1:409610288280:android:e6588a7d6d32af3cc924ed")
                        .setApiKey("AIzaSyBAB3dAPSL29hhYXzZLynlzqPXbILzUE1M")
                        .setProjectId("gen-lang-client-0119028473")
                        .setStorageBucket("gen-lang-client-0119028473.firebasestorage.app")
                        .setGcmSenderId("409610288280")
                        .build()
                    FirebaseApp.initializeApp(this, options)
                    Log.i("NoviqApp", "FirebaseApp initialized with fallback configuration.")
                }
            }
        } catch (t: Throwable) {
            Log.e("NoviqApp", "Non-fatal error initializing FirebaseApp", t)
        }
    }

    private fun setupGlobalCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("NoviqApp", "Uncaught exception on thread ${thread.name}: ${throwable.message}", throwable)
            NoviqCrashGuard.recordCrash(this, throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
