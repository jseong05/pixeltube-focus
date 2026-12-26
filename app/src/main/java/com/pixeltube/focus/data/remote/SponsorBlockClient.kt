package com.pixeltube.focus.data.remote

import com.pixeltube.focus.data.model.SponsorSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class SponsorBlockResponseDto(
    val segment: List<Double> = emptyList(),
    val category: String = "",
    val actionType: String = "skip"
)

/**
 * Queries SponsorBlock public API for skip segments (sponsor, intro, outro, selfpromo).
 */
@Singleton
class SponsorBlockClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    suspend fun fetchSkipSegments(
        videoId: String,
        categories: List<String> = listOf("sponsor", "intro", "outro", "selfpromo", "interaction")
    ): Result<List<SponsorSegment>> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedCategories = categories.joinToString(
                prefix = "[",
                postfix = "]",
                separator = ","
            ) { "\"$it\"" }
            val url =
                "https://sponsor.ajay.app/api/skipSegments?videoID=$videoId&categories=$encodedCategories"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PixelTubeFocus/0.1")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.code == 404) return@use emptyList()
                if (!response.isSuccessful) {
                    error("SponsorBlock HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                json.decodeFromString<List<SponsorBlockResponseDto>>(body)
                    .filter { it.segment.size >= 2 }
                    .map {
                        SponsorSegment(
                            startSec = it.segment[0],
                            endSec = it.segment[1],
                            category = it.category,
                            actionType = it.actionType
                        )
                    }
                    .sortedBy { it.startSec }
            }
        }
    }
}
