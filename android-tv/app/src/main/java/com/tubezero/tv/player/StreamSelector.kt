package com.tubezero.tv.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeProgressiveDashManifestCreator
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.ByteArrayInputStream

/** Picks streams from a [StreamInfo] and builds the Media3 source for them. */
@OptIn(UnstableApi::class)
class StreamSelector(private val dataSourceFactory: DataSource.Factory) {

    class NoPlayableStream : Exception("No playable stream for this video")

    fun build(info: StreamInfo, maxHeight: Int): MediaSource {
        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM
        if (live) {
            info.hlsUrl?.takeIf { it.isNotBlank() }?.let {
                return HlsMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(it))
            }
            info.dashMpdUrl?.takeIf { it.isNotBlank() }?.let {
                return DashMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(it))
            }
        }

        val video = pickVideoOnly(info.videoOnlyStreams, maxHeight)
        val audio = pickAudio(info.audioStreams)
        if (video != null && audio != null) {
            return MergingMediaSource(source(video, info.duration), source(audio, info.duration))
        }

        // Muxed streams top out at 360p on YouTube, but they're a working fallback.
        val muxed = info.videoStreams
            .filter { it.isPlayable() }
            .maxByOrNull { it.height }
        if (muxed != null) return source(muxed, info.duration)

        throw NoPlayableStream()
    }

    private fun Stream.isPlayable() = isUrl && deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP

    /** Highest resolution up to [maxHeight]; H.264 (MP4) wins ties since every TV decodes it in hardware. */
    private fun pickVideoOnly(streams: List<VideoStream>, maxHeight: Int): VideoStream? =
        streams
            .filter { it.isPlayable() && it.height in 1..maxHeight }
            .filter { it.format == MediaFormat.MPEG_4 || it.format == MediaFormat.WEBM }
            .sortedWith(
                compareByDescending<VideoStream> { it.height }
                    .thenByDescending { it.format == MediaFormat.MPEG_4 && it.codec?.startsWith("avc") == true }
                    .thenByDescending { it.format == MediaFormat.MPEG_4 },
            )
            .firstOrNull()

    /** Original-language track (not dubbed or described), preferring AAC, highest bitrate. */
    private fun pickAudio(streams: List<AudioStream>): AudioStream? {
        val playable = streams.filter { it.isPlayable() }
        val original = playable.filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }
            .ifEmpty { playable }
        return original.sortedWith(
            compareByDescending<AudioStream> { it.format == MediaFormat.M4A }
                .thenByDescending { it.averageBitrate },
        ).firstOrNull()
    }

    /**
     * YouTube progressive streams play best as single-representation DASH (seeking uses the
     * index ranges, like NewPipe does). Falls back to plain progressive if the manifest fails.
     */
    private fun source(stream: Stream, durationSeconds: Long): MediaSource {
        val url = stream.content
        val itag = stream.itagItem
        if (itag != null) {
            runCatching {
                val xml = YoutubeProgressiveDashManifestCreator.fromProgressiveStreamingUrl(url, itag, durationSeconds)
                val manifest = DashManifestParser().parse(Uri.parse(url), ByteArrayInputStream(xml.toByteArray()))
                return DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(manifest, MediaItem.Builder().setUri(url).setMediaId(stream.id).build())
            }
        }
        return ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(url))
    }
}
