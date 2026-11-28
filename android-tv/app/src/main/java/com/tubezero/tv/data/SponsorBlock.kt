package com.tubezero.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.json.JSONArray

data class Segment(val startMs: Long, val endMs: Long, val category: String)

/** SponsorBlock segments for a video. Failure returns an empty list: skipping is best-effort. */
object SponsorBlock {
    private val categories = listOf("sponsor", "selfpromo", "interaction", "intro", "outro")

    suspend fun segments(videoId: String): List<Segment> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://sponsor.ajay.app/api/skipSegments".toHttpUrl().newBuilder()
                .addQueryParameter("videoID", videoId)
                .addQueryParameter("categories", JSONArray(categories).toString())
                .build()
            Http.client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                // 404 means the video has no segments.
                if (!response.isSuccessful) return@use emptyList()
                val array = JSONArray(response.body?.string() ?: "[]")
                (0 until array.length()).map { i ->
                    val obj = array.getJSONObject(i)
                    val seg = obj.getJSONArray("segment")
                    Segment(
                        startMs = (seg.getDouble(0) * 1000).toLong(),
                        endMs = (seg.getDouble(1) * 1000).toLong(),
                        category = obj.optString("category"),
                    )
                }.filter { it.endMs > it.startMs }
            }
        }.getOrDefault(emptyList())
    }

    fun label(category: String) = when (category) {
        "sponsor" -> "sponsor"
        "selfpromo" -> "self-promotion"
        "interaction" -> "subscribe reminder"
        "intro" -> "intro"
        "outro" -> "outro"
        else -> category
    }
}
