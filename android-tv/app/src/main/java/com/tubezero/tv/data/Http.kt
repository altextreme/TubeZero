package com.tubezero.tv.data

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import java.util.concurrent.TimeUnit

object Http {
    // Desktop Firefox UA, the same one NewPipe sends; YouTube serves its web clients to it.
    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /** Client for googlevideo.com media requests. Shares the connection pool with [client]. */
    val streamClient: OkHttpClient by lazy {
        client.newBuilder()
            .addNetworkInterceptor(VideoPlaybackInterceptor())
            .build()
    }
}

/**
 * Makes /videoplayback requests look like the YouTube client that issued the URL, as NewPipe's
 * YoutubeHttpDataSource does: a POST with the body "x\0", web Origin/Referer headers for web-client
 * URLs, a visionOS user agent for visionOS-client URLs, and an incrementing rn parameter.
 * It's a network interceptor so it also applies after each redirect hop.
 */
private class VideoPlaybackInterceptor : Interceptor {
    private var requestNumber = 0
    private val postBody = byteArrayOf(0x78, 0)
    private val octetStream = "application/octet-stream".toMediaType()

    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        if (!request.url.encodedPath.startsWith("/videoplayback")) return chain.proceed(request)

        val urlString = request.url.toString()
        val url = if (request.url.queryParameter("rn") == null) {
            request.url.newBuilder().addQueryParameter("rn", (requestNumber++).toString()).build()
        } else {
            request.url
        }

        val builder = request.newBuilder()
            .url(url)
            .post(postBody.toRequestBody(octetStream))
            .header("TE", "trailers")

        if (YoutubeParsingHelper.isWebStreamingUrl(urlString)) {
            builder.header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com")
                .header("Sec-Fetch-Dest", "empty")
                .header("Sec-Fetch-Mode", "cors")
                .header("Sec-Fetch-Site", "cross-site")
        }
        builder.header(
            "User-Agent",
            if (YoutubeParsingHelper.isVisionOsStreamingUrl(urlString)) {
                YoutubeParsingHelper.getVisionOsUserAgent(null)
            } else {
                Http.USER_AGENT
            },
        )
        return chain.proceed(builder.build())
    }
}
