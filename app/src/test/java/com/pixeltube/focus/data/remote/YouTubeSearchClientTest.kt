package com.pixeltube.focus.data.remote

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class YouTubeSearchClientTest {

    private val client = YouTubeSearchClient(
        okHttpClient = OkHttpClient(),
        json = Json { ignoreUnknownKeys = true; isLenient = true }
    )

    @Test
    fun `decodes mobile hex-escaped ytInitialData string`() {
        val fakeHtml = """
            <html><script>var ytInitialData = '\x7b\x22videoRenderer\x22:\x7b\x22videoId\x22:\x22dQw4w9WgXcQ\x22,\x22title\x22:\x7b\x22runs\x22:\x5b\x7b\x22text\x22:\x22Test Video\x22\x7d\x5d\x7d,\x22ownerText\x22:\x7b\x22runs\x22:\x5b\x7b\x22text\x22:\x22Test Channel\x22,\x22navigationEndpoint\x22:\x7b\x22browseEndpoint\x22:\x7b\x22browseId\x22:\x22UC1234567890abcdef\x22\x7d\x7d\x7d\x5d\x7d\x7d\x7d';</script></html>
        """.trimIndent()

        val extracted = client.extractYtInitialData(fakeHtml)
        assertNotNull(extracted)
        val parsed = client.parseSearchResults(extracted!!, limit = 10)
        assertEquals(1, parsed.size)
        assertEquals("dQw4w9WgXcQ", parsed[0].videoId)
        assertEquals("Test Video", parsed[0].title)
        assertEquals("UC1234567890abcdef", parsed[0].channelId)
    }

    @Test
    fun `extracts videoId from youtu be and watch urls`() {
        assertEquals("M7lc1UVf-VE", client.extractVideoId("https://youtu.be/M7lc1UVf-VE?t=10"))
        assertEquals("M7lc1UVf-VE", client.extractVideoId("https://www.youtube.com/watch?v=M7lc1UVf-VE"))
        assertEquals("M7lc1UVf-VE", client.extractVideoId("M7lc1UVf-VE"))
    }
}
