package com.escom.ra10.mobile

import android.content.Context
import com.escom.ra10.shared.Content
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class ContentCache(private val ctx: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val file get() = File(ctx.filesDir, "content-cache.json")

    fun save(list: List<Content>) = runCatching { file.writeText(json.encodeToString(list)) }

    fun load(): List<Content> {
        val text = runCatching { file.readText() }.getOrNull()
            ?: ctx.assets.open("content.json").bufferedReader().use { it.readText() }
        return runCatching { json.decodeFromString<List<Content>>(text) }.getOrDefault(emptyList())
    }
}
