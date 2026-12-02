package com.example

import android.app.Application
import android.util.Log
import com.example.core.crash.NoviqCrashGuard
import com.google.firebase.FirebaseApp

class NoviqApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initFirebaseSafely()
        setupGlobalCrashHandler()
    }

    private fun initFirebaseSafely() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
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
