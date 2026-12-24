package com.example.data.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

data class VideoMetadataInfo(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val framePreview: Bitmap?
)

class VideoStudioEngine(private val context: Context) {

    private val mediaDir: File
        get() = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }

    suspend fun inspectVideo(uri: Uri): Result<VideoMetadataInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "video/mp4"
                val frame = retriever.getFrameAtTime(minOf(1000_000L, duration * 500L), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                VideoMetadataInfo(duration, width, height, mime, frame)
            } finally {
                retriever.release()
            }
        }
    }

    suspend fun extractFrameToPng(uri: Uri, timeMs: Long): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val bmp = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: error("Could not extract frame at ${timeMs / 1000}s")
                val outFile = File(mediaDir, "NOVA_FRAME_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
                outFile
            } finally {
                retriever.release()
            }
        }
    }

    suspend fun trimOrExtractAudio(
        uri: Uri,
        startMs: Long,
        endMs: Long,
        audioOnly: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = MediaExtractor()
            val outExt = if (audioOnly) "m4a" else "mp4"
            val prefix = if (audioOnly) "NOVA_AUDIO_" else "NOVA_TRIM_"
            val outFile = File(mediaDir, "$prefix${System.currentTimeMillis()}.$outExt")
            var muxer: MediaMuxer? = null
            try {
                extractor.setDataSource(context, uri, null)
                val muxerFormat = if (audioOnly) MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                muxer = MediaMuxer(outFile.absolutePath, muxerFormat)

                val trackMap = HashMap<Int, Int>()
                var maxBufSize = 256 * 1024
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    val keep = if (audioOnly) mime.startsWith("audio/")
                    else mime.startsWith("video/") || mime.startsWith("audio/")
                    if (keep) {
                        extractor.selectTrack(i)
                        val destTrack = muxer.addTrack(format)
                        trackMap[i] = destTrack
                        if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            maxBufSize = maxOf(maxBufSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                        }
                    }
                }
                require(trackMap.isNotEmpty()) {
                    if (audioOnly) "No audio track found in this video." else "No compatible video/audio track found."
                }
                muxer.start()
                val startUs = startMs.coerceAtLeast(0L) * 1000L
                val endUs = endMs.coerceAtLeast(startMs + 500L) * 1000L
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                val buf = ByteBuffer.allocate(maxBufSize)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = extractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val timeUs = extractor.sampleTime
                    if (timeUs > endUs) break
                    val srcTrack = extractor.sampleTrackIndex
                    val dstTrack = trackMap[srcTrack]
                    if (dstTrack != null && timeUs >= startUs - 100_000L) {
                        info.offset = 0
                        info.size = sampleSize
                        info.presentationTimeUs = (timeUs - startUs).coerceAtLeast(0L)
                        info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                            MediaCodec.BUFFER_FLAG_KEY_FRAME
                        } else 0
                        muxer.writeSampleData(dstTrack, buf, info)
                    }
                    extractor.advance()
                }
                outFile
            } catch (t: Throwable) {
                if (outFile.exists()) outFile.delete()
                throw t
            } finally {
                runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
        }
    }

    fun shareMedia(file: File, mimeType: String): Result<String> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        "Sharing ${file.name}"
    }
}
