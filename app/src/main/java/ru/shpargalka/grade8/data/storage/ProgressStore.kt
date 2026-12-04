package ru.shpargalka.grade8.data.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.shpargalka.grade8.data.model.ProgressBackup

private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shpargalka_progress"
)

class ProgressStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
    }

    private val learnedKey = stringSetPreferencesKey("learned_paragraph_ids")
    private val learnedTimestampsKey = stringPreferencesKey("learned_timestamps_json")
    private val favoritesKey = stringSetPreferencesKey("favorite_paragraph_ids")
    private val blitzMistakesKey = stringSetPreferencesKey("blitz_mistake_paragraph_ids")
    private val personalNotesKey = stringPreferencesKey("personal_notes_json")
    private val lastOpenedKey = stringPreferencesKey("last_opened_paragraph_id")

    val learnedIdsFlow: Flow<Set<String>> = context.progressDataStore.data.map { prefs ->
        prefs[learnedKey] ?: emptySet()
    }

    val learnedTimestampsFlow: Flow<Map<String, Long>> = context.progressDataStore.data.map { prefs ->
        decodeLongMap(prefs[learnedTimestampsKey])
    }

    val favoriteIdsFlow: Flow<Set<String>> = context.progressDataStore.data.map { prefs ->
        prefs[favoritesKey] ?: emptySet()
    }

    val blitzMistakeIdsFlow: Flow<Set<String>> = context.progressDataStore.data.map { prefs ->
        prefs[blitzMistakesKey] ?: emptySet()
    }

    val personalNotesFlow: Flow<Map<String, String>> = context.progressDataStore.data.map { prefs ->
        decodeStringMap(prefs[personalNotesKey])
    }

    val lastOpenedIdFlow: Flow<String?> = context.progressDataStore.data.map { prefs ->
        prefs[lastOpenedKey]
    }

    suspend fun toggleLearned(paragraphId: String, nowMillis: Long = System.currentTimeMillis()) {
        context.progressDataStore.edit { prefs ->
            val current = prefs[learnedKey]?.toMutableSet() ?: mutableSetOf()
            val timestamps = decodeLongMap(prefs[learnedTimestampsKey]).toMutableMap()
            if (paragraphId in current) {
                current.remove(paragraphId)
                timestamps.remove(paragraphId)
            } else {
                current.add(paragraphId)
                timestamps[paragraphId] = nowMillis
            }
            prefs[learnedKey] = current
            prefs[learnedTimestampsKey] = json.encodeToString(timestamps)
        }
    }

    suspend fun markLearned(paragraphId: String, nowMillis: Long = System.currentTimeMillis()) {
        context.progressDataStore.edit { prefs ->
            val current = prefs[learnedKey]?.toMutableSet() ?: mutableSetOf()
            val timestamps = decodeLongMap(prefs[learnedTimestampsKey]).toMutableMap()
            current.add(paragraphId)
            timestamps[paragraphId] = nowMillis
            prefs[learnedKey] = current
            prefs[learnedTimestampsKey] = json.encodeToString(timestamps)
        }
    }

    suspend fun toggleFavorite(paragraphId: String) {
        context.progressDataStore.edit { prefs ->
            val current = prefs[favoritesKey]?.toMutableSet() ?: mutableSetOf()
            if (paragraphId in current) current.remove(paragraphId) else current.add(paragraphId)
            prefs[favoritesKey] = current
        }
    }

    suspend fun recordBlitzResult(
        testedParagraphIds: Set<String>,
        mistakeParagraphIds: Set<String>
    ) {
        context.progressDataStore.edit { prefs ->
            val current = prefs[blitzMistakesKey]?.toMutableSet() ?: mutableSetOf()
            // Clear mistakes for tested paragraphs that had 0 errors, add those with errors
            val cleared = testedParagraphIds - mistakeParagraphIds
            current.removeAll(cleared)
            current.addAll(mistakeParagraphIds)
            prefs[blitzMistakesKey] = current
        }
    }

    suspend fun savePersonalNote(paragraphId: String, note: String) {
        context.progressDataStore.edit { prefs ->
            val notes = decodeStringMap(prefs[personalNotesKey]).toMutableMap()
            val trimmed = note.trimEnd()
            if (trimmed.isBlank()) {
                notes.remove(paragraphId)
            } else {
                notes[paragraphId] = trimmed
            }
            prefs[personalNotesKey] = json.encodeToString(notes)
        }
    }

    suspend fun setLastOpened(paragraphId: String) {
        context.progressDataStore.edit { prefs ->
            prefs[lastOpenedKey] = paragraphId
        }
    }

    suspend fun exportBackupJson(nowMillis: Long = System.currentTimeMillis()): String {
        val prefs = context.progressDataStore.data.first()
        val backup = ProgressBackup(
            version = 1,
            exportedAtMillis = nowMillis,
            learnedIds = prefs[learnedKey] ?: emptySet(),
            learnedTimestamps = decodeLongMap(prefs[learnedTimestampsKey]),
            favoriteIds = prefs[favoritesKey] ?: emptySet(),
            blitzMistakeIds = prefs[blitzMistakesKey] ?: emptySet(),
            personalNotes = decodeStringMap(prefs[personalNotesKey]),
            lastOpenedId = prefs[lastOpenedKey]
        )
        return json.encodeToString(backup)
    }

    suspend fun importBackupJson(rawJson: String): Result<ProgressBackup> = runCatching {
        val backup = json.decodeFromString<ProgressBackup>(rawJson.trim())
        context.progressDataStore.edit { prefs ->
            prefs[learnedKey] = backup.learnedIds
            prefs[learnedTimestampsKey] = json.encodeToString(backup.learnedTimestamps)
            prefs[favoritesKey] = backup.favoriteIds
            prefs[blitzMistakesKey] = backup.blitzMistakeIds
            prefs[personalNotesKey] = json.encodeToString(backup.personalNotes)
            if (!backup.lastOpenedId.isNullOrBlank()) {
                prefs[lastOpenedKey] = backup.lastOpenedId
            } else {
                prefs.remove(lastOpenedKey)
            }
        }
        backup
    }

    private fun decodeLongMap(raw: String?): Map<String, Long> =
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<String, Long>>(raw) }.getOrDefault(emptyMap())

    private fun decodeStringMap(raw: String?): Map<String, String> =
        if (raw.isNullOrBlank()) emptyMap()
        else runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
}
