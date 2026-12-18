package com.antigravity.ui

import android.content.Context

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("antigravity_prefs", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(value) = prefs.edit().putString("api_key", value.trim()).apply()

    var modelName: String
        get() = prefs.getString("model_name", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        set(value) = prefs.edit().putString("model_name", value.trim().ifEmpty { "gemini-2.5-flash" }).apply()

    var webUrl: String
        get() = prefs.getString("web_url", "https://antigravity.google/") ?: "https://antigravity.google/"
        set(value) = prefs.edit().putString("web_url", value.trim().ifEmpty { "https://antigravity.google/" }).apply()

    var bridgeUrl: String
        get() = prefs.getString("bridge_url", "http://127.0.0.1:8080/chat") ?: "http://127.0.0.1:8080/chat"
        set(value) = prefs.edit().putString("bridge_url", value.trim().ifEmpty { "http://127.0.0.1:8080/chat" }).apply()

    var useLocalBridge: Boolean
        get() = prefs.getBoolean("use_local_bridge", false)
        set(value) = prefs.edit().putBoolean("use_local_bridge", value).apply()

    var systemPrompt: String
        get() = prefs.getString(
            "system_prompt",
            "You are Antigravity, an autonomous coding and engineering AI agent. Be concise, practical, and provide clean code and step-by-step plans."
        ) ?: ""
        set(value) = prefs.edit().putString("system_prompt", value).apply()
}
