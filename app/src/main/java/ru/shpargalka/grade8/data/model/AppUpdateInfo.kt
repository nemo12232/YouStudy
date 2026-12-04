package ru.shpargalka.grade8.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url")
    val browserDownloadUrl: String = "",
    val size: Long = 0L
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name")
    val tagName: String = "",
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

data class AppUpdateInfo(
    val tagName: String,
    val cleanVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

object AppUpdateParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun normalizeVersion(rawTag: String): String =
        rawTag.trim().removePrefix("v").removePrefix("V").trim()

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteTag)
        val localParts = parseNumericParts(currentVersion)
        if (remoteParts.isEmpty() || localParts.isEmpty()) return false

        val count = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until count) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    fun parseReleaseJson(rawJson: String, currentVersion: String): AppUpdateInfo? {
        val dto = json.decodeFromString(GitHubReleaseDto.serializer(), rawJson)
        if (dto.draft || dto.prerelease) return null

        val cleanRemote = normalizeVersion(dto.tagName)
        if (cleanRemote.isEmpty() || !isNewerVersion(cleanRemote, currentVersion)) return null

        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.browserDownloadUrl.startsWith("https://", ignoreCase = true) &&
                (asset.name.endsWith(".apk", ignoreCase = true) ||
                    asset.browserDownloadUrl.endsWith(".apk", ignoreCase = true))
        } ?: return null

        val formattedNotes = formatReleaseBody(dto.body)

        return AppUpdateInfo(
            tagName = dto.tagName.trim(),
            cleanVersion = cleanRemote,
            releaseNotes = formattedNotes,
            apkDownloadUrl = apkAsset.browserDownloadUrl.trim(),
            apkSizeBytes = apkAsset.size
        )
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = normalizeVersion(version)
            .substringBefore('-')
            .substringBefore('+')
        if (core.isEmpty()) return emptyList()
        return core.split('.')
            .mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
    }

    private fun formatReleaseBody(rawBody: String?): String {
        val cleanedLines = rawBody.orEmpty()
            .lines()
            .map { line ->
                line.trim()
                    .removePrefix("### ")
                    .removePrefix("## ")
                    .removePrefix("# ")
                    .replace(Regex("""^[-*]\s+"""), "• ")
            }
            .filter { it.isNotBlank() }

        return if (cleanedLines.isEmpty()) {
            "Исправления ошибок и улучшение стабильности работы приложения."
        } else {
            cleanedLines.take(8).joinToString("\n")
        }
    }
}
