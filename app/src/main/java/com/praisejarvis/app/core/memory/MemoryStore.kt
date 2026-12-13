package com.praisejarvis.app.core.memory

/** User-controlled memory contract. Implementations must support clear/export. */
interface MemoryStore {
    suspend fun save(key: String, value: String)
    suspend fun get(key: String): String?
    suspend fun clearAll()
}
