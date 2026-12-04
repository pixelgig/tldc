package com.tldc.owner.data

import android.content.Context
import com.tldc.owner.BuildConfig

object ServerConfig {
    private const val PREFS = "tldc_settings"
    private const val KEY_SERVER = "server_override"

    fun baseUrl(context: Context): String {
        if (BuildConfig.DEBUG) {
            val override = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SERVER, null)
            if (!override.isNullOrBlank()) return override.trimEnd('/')
        }
        return BuildConfig.DEFAULT_BASE_URL.trimEnd('/')
    }

    fun setDebugOverride(context: Context, value: String?) {
        if (!BuildConfig.DEBUG) return
        val clean = value?.trim()?.trimEnd('/')
        if (clean.isNullOrBlank()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_SERVER).apply()
        } else if (clean.startsWith("http://") || clean.startsWith("https://")) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SERVER, clean).apply()
        }
    }

    fun language(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("language", "en") ?: "en"

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("language", if (language == "hi") "hi" else "en").apply()
    }
}
