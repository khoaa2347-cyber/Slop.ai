package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val APPCHECK_TOKEN_STORE_PREFIX = "com.google.firebase.appcheck.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val INJECTED_MARKER_PREFS = "giasuai_appcheck_meta"
private const val INJECTED_MARKER_KEY = "has_injected_debug_token"
private const val USER_DEBUG_TOKEN_KEY = "user_debug_token"
private const val ACTIVE_MODE_KEY = "active_appcheck_mode"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val CI_DEBUG_TOKEN_RES = "ci_appcheck_debug_token"

@Suppress("DiscouragedApi")
private fun readStringResource(context: Context, name: String): String {
    val resId = context.resources.getIdentifier(name, "string", context.packageName)
    return if (resId != 0) context.getString(resId).trim() else ""
}

@Suppress("ApplySharedPref")
private fun writeDebugSecretSync(context: Context, token: String) {
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    val debugPrefs = context.getSharedPreferences(
        "$DEBUG_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    )
    // MUST use synchronous commit() before DebugAppCheckProviderFactory reads it.
    debugPrefs.edit()
        .putString(DEBUG_SECRET_KEY, token)
        .commit()
}

@Suppress("ApplySharedPref")
private fun clearCachedAppCheckTokenSync(context: Context) {
    val apps = FirebaseApp.getApps(context)
    if (apps.isEmpty()) return
    val persistenceKey = FirebaseApp.getInstance().persistenceKey
    context.getSharedPreferences(
        "$APPCHECK_TOKEN_STORE_PREFIX$persistenceKey",
        Context.MODE_PRIVATE
    ).edit().clear().commit()
}

@Suppress("ApplySharedPref")
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "FirebaseApp not initialized (google-services.json missing); skipping App Check.")
            return
        }

        val siteKey = readStringResource(context, RECAPTCHA_SITE_KEY_RES)
        val metaPrefs = context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()
            val userToken = metaPrefs.getString(USER_DEBUG_TOKEN_KEY, "")?.trim().orEmpty()
            val ciToken = readStringResource(context, CI_DEBUG_TOKEN_RES)

            when {
                intentToken.isNotEmpty() -> {
                    writeDebugSecretSync(context, intentToken)
                    metaPrefs.edit()
                        .putBoolean(INJECTED_MARKER_KEY, true)
                        .putString(ACTIVE_MODE_KEY, "debug_intent")
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from Intent extra.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                }

                userToken.isNotEmpty() -> {
                    writeDebugSecretSync(context, userToken)
                    metaPrefs.edit()
                        .putString(ACTIVE_MODE_KEY, "debug_user")
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from in-app Settings.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                }

                ciToken.isNotEmpty() -> {
                    writeDebugSecretSync(context, ciToken)
                    metaPrefs.edit()
                        .putString(ACTIVE_MODE_KEY, "debug_ci")
                        .commit()
                    Log.d(TAG, "App Check debug secret configured from CI resource.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                }

                metaPrefs.getBoolean(INJECTED_MARKER_KEY, false) -> {
                    metaPrefs.edit()
                        .putString(ACTIVE_MODE_KEY, "debug_persisted")
                        .commit()
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    Log.d(TAG, "DebugAppCheckProviderFactory installed (persisted injected token).")
                }

                siteKey.isNotBlank() -> {
                    metaPrefs.edit()
                        .putString(ACTIVE_MODE_KEY, "recaptcha")
                        .commit()
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for standalone device.")
                }

                else -> {
                    metaPrefs.edit()
                        .putString(ACTIVE_MODE_KEY, "debug_auto")
                        .commit()
                    Log.w(TAG, "No debug token or recaptcha_site_key; falling back to DebugAppCheckProviderFactory.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                }
            }
        } else {
            if (siteKey.isNotBlank()) {
                metaPrefs.edit()
                    .putString(ACTIVE_MODE_KEY, "recaptcha")
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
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

fun getSavedUserAppCheckToken(context: Context): String {
    return context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)
        .getString(USER_DEBUG_TOKEN_KEY, "")
        ?.trim()
        .orEmpty()
}

fun hasConfiguredAppCheckDebugToken(context: Context): Boolean {
    val metaPrefs = context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)
    if (!metaPrefs.getString(USER_DEBUG_TOKEN_KEY, "").isNullOrBlank()) return true
    if (readStringResource(context, CI_DEBUG_TOKEN_RES).isNotEmpty()) return true
    return metaPrefs.getBoolean(INJECTED_MARKER_KEY, false)
}

fun getActiveAppCheckModeLabel(context: Context): String {
    val metaPrefs = context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)
    return when (metaPrefs.getString(ACTIVE_MODE_KEY, "")) {
        "debug_user" -> "Đã nạp mã Debug Token (nhập trong Cài đặt)"
        "debug_ci" -> "Đã nạp mã Debug Token (từ GitHub Secret)"
        "debug_intent", "debug_persisted" -> "Đã nạp mã Debug Token (từ trình giả lập)"
        "recaptcha" -> "Chưa có Debug Token · Đang dùng reCAPTCHA"
        else -> "Chưa nạp mã Debug Token"
    }
}

@Suppress("ApplySharedPref")
fun saveUserAppCheckToken(context: Context, rawToken: String): Boolean {
    val cleaned = rawToken.trim()
    if (cleaned.length < 16) return false
    val metaPrefs = context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)
    metaPrefs.edit()
        .putString(USER_DEBUG_TOKEN_KEY, cleaned)
        .putString(ACTIVE_MODE_KEY, "debug_user")
        .commit()
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            writeDebugSecretSync(context, cleaned)
            clearCachedAppCheckTokenSync(context)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to persist user App Check debug secret", e)
    }
    return true
}

@Suppress("ApplySharedPref")
fun clearUserAppCheckToken(context: Context) {
    val metaPrefs = context.getSharedPreferences(INJECTED_MARKER_PREFS, Context.MODE_PRIVATE)
    metaPrefs.edit()
        .remove(USER_DEBUG_TOKEN_KEY)
        .remove(ACTIVE_MODE_KEY)
        .commit()
    try {
        if (FirebaseApp.getApps(context).isNotEmpty()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            ).edit().remove(DEBUG_SECRET_KEY).commit()
            clearCachedAppCheckTokenSync(context)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to clear user App Check debug secret", e)
    }
}

fun isAppCheckTokenError(throwable: Throwable?): Boolean {
    var current = throwable
    var depth = 0
    while (current != null && depth < 6) {
        val msg = current.message?.lowercase().orEmpty()
        if (
            msg.contains("app check") ||
            msg.contains("appcheck") ||
            msg.contains("attestation failed") ||
            (msg.contains("403") && msg.contains("token"))
        ) {
            return true
        }
        current = current.cause
        depth++
    }
    return false
}

fun isBillingOrFreeTierError(throwable: Throwable?): Boolean {
    var current = throwable
    var depth = 0
    while (current != null && depth < 6) {
        val msg = current.message?.lowercase().orEmpty()
        if (
            msg.contains("free tier is not available") ||
            msg.contains("set up billing") ||
            msg.contains("upgrade to the paid tier") ||
            msg.contains("aistudio.google.com/billing") ||
            msg.contains("billing account")
        ) {
            return true
        }
        current = current.cause
        depth++
    }
    return false
}
