package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

const val APP_CHECK_DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val APP_CHECK_META_PREFS = "lifecontrol_appcheck_meta"
private const val KEY_HAS_HARNESS_DEBUG_TOKEN = "has_harness_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var providerInstalled = false

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val appCheck = FirebaseAppCheck.getInstance()

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(APP_CHECK_DEBUG_TOKEN_EXTRA)?.trim()
            val metaPrefs = context.getSharedPreferences(APP_CHECK_META_PREFS, Context.MODE_PRIVATE)
            var secretUpdated = false

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                val previous = prefs.getString(DEBUG_SECRET_KEY, null)
                if (previous != debugToken) {
                    // Synchronous commit() avoids race with DebugAppCheckProviderFactory init.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    secretUpdated = true
                    Log.d(TAG, "App Check debug secret updated (len=${debugToken.length}).")
                } else {
                    Log.d(TAG, "App Check debug secret already matches launch intent.")
                }
                if (!metaPrefs.getBoolean(KEY_HAS_HARNESS_DEBUG_TOKEN, false)) {
                    metaPrefs.edit()
                        .putBoolean(KEY_HAS_HARNESS_DEBUG_TOKEN, true)
                        .commit()
                }
            }

            val useDebugProvider =
                !debugToken.isNullOrEmpty() || metaPrefs.getBoolean(KEY_HAS_HARNESS_DEBUG_TOKEN, false)

            if (useDebugProvider) {
                if (!providerInstalled) {
                    appCheck.installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    providerInstalled = true
                    Log.d(TAG, "DebugAppCheckProviderFactory installed.")
                }

                if (secretUpdated) {
                    appCheck.getAppCheckToken(true)
                        .addOnSuccessListener {
                            Log.d(TAG, "App Check debug token refreshed successfully.")
                        }
                        .addOnFailureListener { err ->
                            Log.e(TAG, "App Check debug token refresh failed.", err)
                        }
                }
            } else if (!providerInstalled) {
                // Standalone debug APK launched directly on a real phone has no injected debug token.
                // Using DebugAppCheckProviderFactory would generate an unregistered UUID and fail with HTTP 403,
                // so use the provisioned reCAPTCHA Enterprise provider when available.
                Log.w(TAG, "No harness debug token found; attempting reCAPTCHA App Check provider.")
                installRecaptchaProvider(context, appCheck)
            }
        } else if (!providerInstalled) {
            installRecaptchaProvider(context, appCheck)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProvider(context: Context, appCheck: FirebaseAppCheck) {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId != 0) {
        val siteKey = context.getString(resId)
        if (siteKey.isNotBlank()) {
            appCheck.installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
            providerInstalled = true
            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
        } else {
            Log.e(TAG, "recaptcha_site_key resource string is blank.")
        }
    } else {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
    }
}
