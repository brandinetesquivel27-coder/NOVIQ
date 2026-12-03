package com.example.core.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            runCatching { FirebaseApp.initializeApp(context) }
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "FirebaseApp is not initialized yet, skipping App Check.")
            return
        }

        val appCheck = FirebaseAppCheck.getInstance()
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )

        if (!debugToken.isNullOrEmpty()) {
            // Synchronous commit is required before DebugAppCheckProviderFactory reads the secret.
            prefs.edit(commit = true) {
                putString(DEBUG_SECRET_KEY, debugToken)
            }
            Log.d(TAG, "App Check debug secret configured from launch Intent.")
            appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            appCheck.setTokenAutoRefreshEnabled(true)
            return
        }

        val storedDebugSecret = prefs.getString(DEBUG_SECRET_KEY, null)
        if (!storedDebugSecret.isNullOrBlank()) {
            Log.d(TAG, "Using previously configured App Check debug secret.")
            appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            appCheck.setTokenAutoRefreshEnabled(true)
            return
        }

        // Production or device without debug token: look up recaptcha_site_key safely
        val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
        if (resId != 0) {
            val siteKey = context.getString(resId).trim()
            if (siteKey.isNotBlank()) {
                appCheck.installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheck.setTokenAutoRefreshEnabled(true)
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                return
            }
        }

        // On real devices without a registered debug token, avoid installing DebugAppCheckProviderFactory
        // because it generates an unwhitelisted random token that Firebase AI rejects with "invalid token".
        Log.i(TAG, "App Check operating in standard non-debug mode (unregistered token omitted).")
    } catch (e: Throwable) {
        Log.w(TAG, "App Check initialization non-fatal warning", e)
    }
}
