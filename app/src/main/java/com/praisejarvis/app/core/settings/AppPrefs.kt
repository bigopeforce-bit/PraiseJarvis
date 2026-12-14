package com.praisejarvis.app.core.settings

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("praisejarvis_settings", Context.MODE_PRIVATE)

    var aiEndpoint: String
        get() = prefs.getString("ai_endpoint", "https://text.pollinations.ai/openai") ?: "https://text.pollinations.ai/openai"
        set(value) = prefs.edit().putString("ai_endpoint", value).apply()

    var aiApiKey: String
        get() = prefs.getString("ai_api_key", "") ?: ""
        set(value) = prefs.edit().putString("ai_api_key", value).apply()

    var language: String
        get() = prefs.getString("language", "en") ?: "en"
        set(value) = prefs.edit().putString("language", value).apply()

    var floatingAvatarEnabled: Boolean
        get() = prefs.getBoolean("floating_avatar_enabled", false)
        set(value) = prefs.edit().putBoolean("floating_avatar_enabled", value).apply()
}
