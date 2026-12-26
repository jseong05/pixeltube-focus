package com.pixeltube.focus.data.remote

import android.util.Xml
import com.pixeltube.focus.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches latest channel uploads via YouTube's public Atom RSS feed (0 Data API quota).
 */
@Singleton
class YouTubeRssClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchChannelVideos(
        channelId: String,
        fallbackChannelTitle: String
    ): Result<List<VideoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "PixelTubeFocus/0.1")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("RSS HTTP ${response.code} for $channelId")
                }
                val xml = response.body?.string().orEmpty()
                parseAtomFeed(xml, channelId, fallbackChannelTitle)
            }
        }
    }

    internal fun parseAtomFeed(
        xml: String,
        channelId: String,
        fallbackChannelTitle: String
    ): List<VideoItem> {
        val items = mutableListOf<VideoItem>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xml))

        var inEntry = false
        var videoId = ""
        var title = ""
        var author = fallbackChannelTitle
        var publishedMillis = System.currentTimeMillis()
        var thumbnailUrl = ""
        var linkHref = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name
                    when {
                        name == "entry" -> {
                            inEntry = true
                            videoId = ""
                            title = ""
                            author = fallbackChannelTitle
                            publishedMillis = System.currentTimeMillis()
                            thumbnailUrl = ""
                            linkHref = ""
                        }
                        inEntry && name == "videoId" -> videoId = parser.nextText().trim()
                        inEntry && name == "title" -> title = parser.nextText().trim()
                        inEntry && name == "name" -> author = parser.nextText().trim()
                        inEntry && name == "published" -> {
                            val raw = parser.nextText().trim()
                            publishedMillis = runCatching { Instant.parse(raw).toEpochMilli() }
                                .getOrDefault(System.currentTimeMillis())
                        }
                        inEntry && name == "thumbnail" -> {
                            thumbnailUrl = parser.getAttributeValue(null, "url").orEmpty()
                        }
                        inEntry && name == "link" -> {
                            val rel = parser.getAttributeValue(null, "rel")
                            if (rel == "alternate" || rel == null) {
                                linkHref = parser.getAttributeValue(null, "href").orEmpty()
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        inEntry = false
                        if (videoId.isNotBlank() && title.isNotBlank()) {
                            val isShort = linkHref.contains("/shorts/") ||
                                title.contains("#shorts", ignoreCase = true)
                            val finalThumb = thumbnailUrl.ifBlank {
                                "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                            }
                            items.add(
                                VideoItem(
                                    videoId = videoId,
                                    channelId = channelId,
                                    channelTitle = author.ifBlank { fallbackChannelTitle },
                                    title = title,
                                    thumbnailUrl = finalThumb,
                                    publishedAtMillis = publishedMillis,
                                    isShort = isShort
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return items
    }
}
