package com.lollifin.app.data.cache

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

/**
 * Caché persistente en disco ligero para respuestas JSON de Inicio y Bibliotecas,
 * evitando esperas en arranques en frío mientras se sincroniza con el servidor.
 */
object AppDiskCache {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    @Volatile
    private var cacheFolder: File? = null

    fun init(context: Context) {
        if (cacheFolder == null) {
            val dir = File(context.applicationContext.cacheDir, "api_disk_cache")
            if (!dir.exists()) dir.mkdirs()
            cacheFolder = dir
        }
    }

    @PublishedApi
    internal fun fileForKey(key: String): File? {
        val dir = cacheFolder ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return File(dir, "$hex.json")
    }

    suspend inline fun <reified T> read(key: String): T? = withContext(Dispatchers.IO) {
        runCatching {
            val file = fileForKey(key) ?: return@runCatching null
            if (!file.exists() || file.length() == 0L) return@runCatching null
            json.decodeFromString<T>(file.readText())
        }.getOrNull()
    }

    suspend inline fun <reified T> write(key: String, value: T) = withContext(Dispatchers.IO) {
        runCatching {
            val file = fileForKey(key) ?: return@runCatching
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(value))
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
        Unit
    }
}
