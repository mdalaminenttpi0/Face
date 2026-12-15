package com.example.data

import android.content.Context

private const val PREFS_NAME = "facemorph_user_api_keys"
private const val KEY_PREFIX = "gemini_api_key_"

class UserApiKeyStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getApiKey(userId: String): String {
        if (userId.isBlank()) return ""
        return prefs.getString("$KEY_PREFIX$userId", "")?.trim().orEmpty()
    }

    fun saveApiKey(userId: String, apiKey: String) {
        if (userId.isBlank()) return
        val cleaned = apiKey.trim()
        prefs.edit().apply {
            if (cleaned.isEmpty()) {
                remove("$KEY_PREFIX$userId")
            } else {
                putString("$KEY_PREFIX$userId", cleaned)
            }
        }.apply()
    }

    fun clearApiKey(userId: String) {
        if (userId.isBlank()) return
        prefs.edit().remove("$KEY_PREFIX$userId").apply()
    }

    fun getMaskedPreview(userId: String): String? {
        val key = getApiKey(userId)
        if (key.isEmpty()) return null
        return if (key.length > 8) {
            "${key.take(4)}••••${key.takeLast(4)}"
        } else {
            "••••${key.takeLast(2)}"
        }
    }
}
