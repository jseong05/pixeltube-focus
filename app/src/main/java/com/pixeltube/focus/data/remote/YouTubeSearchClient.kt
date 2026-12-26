package com.pixeltube.focus.data.remote

import com.pixeltube.focus.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight zero-API-key YouTube search client parsing public ytInitialData JSON.
 * Handles both raw JSON objects and JS-escaped single-quoted strings ('\x7b\x22...').
 * Extracts real channelId (UC...) so users can subscribe with one tap from search results.
 */
@Singleton
class YouTubeSearchClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (Regex("^[a-zA-Z0-9_-]{11}$").matches(trimmed)) return trimmed

        val patterns = listOf(
            Regex("""(?:youtube\.com/watch\?.*?v=)([a-zA-Z0-9_-]{11})"""),
            Regex("""(?:youtu\.be/)([a-zA-Z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/shorts/)([a-zA-Z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/live/)([a-zA-Z0-9_-]{11})"""),
            Regex("""(?:youtube\.com/embed/)([a-zA-Z0-9_-]{11})""")
        )
        return patterns.firstNotNullOfOrNull { it.find(trimmed)?.groupValues?.getOrNull(1) }
    }

    suspend fun search(query: String, limit: Int = 20): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@runCatching emptyList()

                val directId = extractVideoId(trimmed)
                if (directId != null) {
                    return@runCatching listOf(
                        VideoItem(
                            videoId = directId,
                            channelId = "",
                            channelTitle = "직접 입력한 영상",
                            title = "YouTube 영상 ($directId)",
                            thumbnailUrl = "https://i.ytimg.com/vi/$directId/hqdefault.jpg",
                            publishedAtMillis = System.currentTimeMillis()
                        )
                    )
                }

                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://www.youtube.com/results?search_query=$encoded"
                val request = Request.Builder()
                    .url(url)
                    // Desktop UA returns raw ytInitialData JSON with videoRenderer nodes reliably.
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                    )
                    .header("Accept-Language", "ko-KR,ko;q=0.9,en-US;q=0.8,en;q=0.7")
                    .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+417")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("검색 HTTP ${response.code}")
                    val html = response.body?.string().orEmpty()
                    val rawJson = extractYtInitialData(html)
                        ?: error("검색 결과를 파싱할 수 없었어. 잠시 후 다시 시도해줘.")
                    parseSearchResults(rawJson, limit)
                }
            }
        }

    internal fun extractYtInitialData(html: String): String? {
        val markers = listOf(
            "var ytInitialData = ",
            "window[\"ytInitialData\"] = ",
            "ytInitialData = "
        )
        for (marker in markers) {
            val startIdx = html.indexOf(marker)
            if (startIdx == -1) continue
            val valueStart = startIdx + marker.length
            val endIdx = html.indexOf(";</script>", valueStart)
            if (endIdx <= valueStart) continue
            val raw = html.substring(valueStart, endIdx).trim()

            // Mobile YouTube wraps ytInitialData in a JS single-quoted hex-escaped string: '\x7b\x22...'
            if (raw.startsWith("'") && raw.endsWith("'") && raw.length >= 2) {
                return decodeJsString(raw.substring(1, raw.length - 1))
            }
            if (raw.startsWith("{")) {
                return raw
            }
        }
        return null
    }

    internal fun decodeJsString(input: String): String {
        val out = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '\\' && i + 1 < input.length) {
                val next = input[i + 1]
                when (next) {
                    'x' -> if (i + 3 < input.length) {
                        val hex = input.substring(i + 2, i + 4)
                        val code = hex.toIntOrNull(16)
                        if (code != null) {
                            out.append(code.toChar())
                            i += 4
                            continue
                        }
                    }
                    'u' -> if (i + 5 < input.length) {
                        val hex = input.substring(i + 2, i + 6)
                        val code = hex.toIntOrNull(16)
                        if (code != null) {
                            out.append(code.toChar())
                            i += 6
                            continue
                        }
                    }
                    'n' -> { out.append('\n'); i += 2; continue }
                    'r' -> { out.append('\r'); i += 2; continue }
                    't' -> { out.append('\t'); i += 2; continue }
                    '\'' -> { out.append('\''); i += 2; continue }
                    '"' -> { out.append('"'); i += 2; continue }
                    '\\' -> { out.append('\\'); i += 2; continue }
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }

    internal fun parseSearchResults(jsonText: String, limit: Int): List<VideoItem> {
        val root = json.parseToJsonElement(jsonText)
        val results = mutableListOf<VideoItem>()
        val seenIds = mutableSetOf<String>()

        fun walk(element: JsonElement) {
            if (results.size >= limit) return
            when (element) {
                is JsonObject -> {
                    val renderer = element["videoRenderer"]?.jsonObject
                    if (renderer != null) {
                        val videoId = renderer["videoId"]?.jsonPrimitive?.content.orEmpty()
                        if (videoId.isNotBlank() && seenIds.add(videoId)) {
                            val title = renderer["title"]?.let { readRunsOrSimpleText(it) }.orEmpty()
                            val channel = renderer["ownerText"]?.let { readRunsOrSimpleText(it) }
                                ?: renderer["longBylineText"]?.let { readRunsOrSimpleText(it) }
                                ?: "YouTube"
                            val channelId = extractBrowseId(renderer["ownerText"])
                                ?: extractBrowseId(renderer["longBylineText"])
                                ?: ""
                            val lengthText = renderer["lengthText"]?.let { readRunsOrSimpleText(it) }.orEmpty()
                            val durationSec = parseDurationText(lengthText)
                            val thumb = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                            if (title.isNotBlank()) {
                                results.add(
                                    VideoItem(
                                        videoId = videoId,
                                        channelId = channelId,
                                        channelTitle = channel,
                                        title = title,
                                        thumbnailUrl = thumb,
                                        publishedAtMillis = System.currentTimeMillis(),
                                        durationSec = durationSec,
                                        isShort = durationSec in 1..60 ||
                                            title.contains("#shorts", ignoreCase = true)
                                    )
                                )
                            }
                        }
                    }
                    element.values.forEach(::walk)
                }
                is JsonArray -> element.forEach(::walk)
                else -> Unit
            }
        }

        walk(root)
        return results
    }

    private fun extractBrowseId(ownerText: JsonElement?): String? {
        val obj = ownerText as? JsonObject ?: return null
        val runs = obj["runs"] as? JsonArray ?: return null
        val firstRun = runs.firstOrNull() as? JsonObject ?: return null
        val browseId = firstRun["navigationEndpoint"]
            ?.let { it as? JsonObject }
            ?.get("browseEndpoint")
            ?.let { it as? JsonObject }
            ?.get("browseId")
            ?.jsonPrimitive
            ?.content
        return browseId?.takeIf { it.startsWith("UC") }
    }

    private fun readRunsOrSimpleText(element: JsonElement): String {
        val obj = element as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.content?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return runs.mapNotNull {
            (it as? JsonObject)?.get("text")?.jsonPrimitive?.content
        }.joinToString("")
    }

    private fun parseDurationText(text: String): Int {
        if (text.isBlank() || !text.contains(":")) return 0
        val parts = text.trim().split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0
        }
    }
}
