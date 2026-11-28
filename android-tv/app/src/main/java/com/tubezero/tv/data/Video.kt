package com.tubezero.tv.data

import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

data class Video(
    val url: String,
    val title: String,
    val channel: String,
    val thumbnail: String?,
    val durationSeconds: Long,
    val views: Long,
    val published: String?,
    val isLive: Boolean,
) {
    val meta: String
        get() = listOfNotNull(
            channel.takeIf { it.isNotBlank() },
            if (isLive) "LIVE" else views.takeIf { it >= 0 }?.let { formatViews(it) },
            published,
        ).joinToString(" • ")

    val durationLabel: String?
        get() = if (isLive || durationSeconds <= 0) null else formatDuration(durationSeconds)

    companion object {
        fun from(item: StreamInfoItem) = Video(
            url = item.url,
            title = item.name,
            channel = item.uploaderName.orEmpty(),
            // Largest thumbnail is fine on a TV; YouTube's are at most 720p.
            thumbnail = item.thumbnails.maxByOrNull { it.height }?.url,
            durationSeconds = item.duration,
            views = item.viewCount,
            published = item.textualUploadDate,
            isLive = item.streamType == StreamType.LIVE_STREAM,
        )
    }
}

fun formatDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatViews(views: Long): String = when {
    views >= 1_000_000_000 -> "%.1fB views".format(views / 1e9)
    views >= 1_000_000 -> "%.1fM views".format(views / 1e6)
    views >= 1_000 -> "%.0fK views".format(views / 1e3)
    views == 1L -> "1 view"
    else -> "$views views"
}.replace(".0", "")
