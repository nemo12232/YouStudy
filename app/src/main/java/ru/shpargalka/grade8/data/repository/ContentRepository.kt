package ru.shpargalka.grade8.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.shpargalka.grade8.data.model.Paragraph

class ContentRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun loadParagraphs(): List<Paragraph> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("content.json").bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        json.decodeFromString<List<Paragraph>>(raw)
            .sortedWith(compareBy<Paragraph> { it.subject }.thenBy { it.paragraphNumber })
    }
}
