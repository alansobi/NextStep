package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness.
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

// Fallback Firebase app configuration matching provisioned google-services.json
// when resource-based auto-initialization returns null in exported/cached builds.
private const val FALLBACK_PROJECT_ID = "gen-lang-client-0732364337"
private const val FALLBACK_APP_ID = "1:1056291850562:android:d876720f0f3182a8b5e0db"
private const val FALLBACK_API_KEY = "AIzaSyDD_MamssN9rDYe2eCaFbcvMe93umWOGDE"
private const val FALLBACK_GCM_SENDER_ID = "1056291850562"
private const val FALLBACK_STORAGE_BUCKET = "gen-lang-client-0732364337.firebasestorage.app"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appContext = context.applicationContext ?: context
        val firebaseApp = ensureDefaultFirebaseApp(appContext)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                // Synchronous commit() ensures the debug secret is persisted before provider init.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = readStringResource(appContext, RECAPTCHA_SITE_KEY_RES)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun ensureDefaultFirebaseApp(appContext: Context): FirebaseApp {
    if (FirebaseApp.getApps(appContext).isNotEmpty()) {
        return FirebaseApp.getInstance()
    }

    FirebaseApp.initializeApp(appContext)?.let { return it }

    Log.w(TAG, "Default FirebaseApp resource lookup returned null; initializing via explicit options.")
    val appId = readStringResource(appContext, "google_app_id") ?: FALLBACK_APP_ID
    val apiKey = readStringResource(appContext, "google_api_key") ?: FALLBACK_API_KEY
    val projectId = readStringResource(appContext, "project_id") ?: FALLBACK_PROJECT_ID
    val gcmSenderId = readStringResource(appContext, "gcm_defaultSenderId") ?: FALLBACK_GCM_SENDER_ID
    val storageBucket = readStringResource(appContext, "google_storage_bucket") ?: FALLBACK_STORAGE_BUCKET
    val recaptchaSiteKey = readStringResource(appContext, RECAPTCHA_SITE_KEY_RES)

    val optionsBuilder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
        .setProjectId(projectId)
        .setGcmSenderId(gcmSenderId)
        .setStorageBucket(storageBucket)

    if (!recaptchaSiteKey.isNullOrBlank()) {
        optionsBuilder.setRecaptchaSiteKey(recaptchaSiteKey)
    }

    return FirebaseApp.initializeApp(appContext, optionsBuilder.build())
}

private fun readStringResource(context: Context, name: String): String? {
    val resId = context.resources.getIdentifier(name, "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}
