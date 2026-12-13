package com.praisejarvis.app.core.memory

import android.content.Context

class LocalMemoryStore(context: Context) : MemoryStore {
    private val prefs = context.getSharedPreferences("praisejarvis_memory", Context.MODE_PRIVATE)

    override suspend fun save(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override suspend fun get(key: String): String? = prefs.getString(key, null)

    override suspend fun clearAll() {
        prefs.edit().clear().apply()
    }
}
