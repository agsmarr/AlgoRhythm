package com.example.algorhythm

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock

internal data class DecodedRecordingFrame(val bitmap: Bitmap, val presentationTimeUs: Long)

internal class RecordingFrameDecoder(context: Context, video: Uri) : AutoCloseable {
    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private val rotation: Int
    val durationMillis: Long?
    private var endedInput = false
    private var previousTimeUs = -1L
    private var firstTimeUs = 0L

    init {
        var initializedCodec: MediaCodec? = null
        try {
            extractor.setDataSource(context, video, null)
            val track = (0 until extractor.trackCount).first { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("video/") == true
            }
            val format = extractor.getTrackFormat(track)
            extractor.selectTrack(track)
            firstTimeUs = extractor.sampleTime.coerceAtLeast(0L)
            durationMillis = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                (format.getLong(MediaFormat.KEY_DURATION) / 1_000).takeIf { it > 0 }
            } else null
            rotation = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                format.getInteger(MediaFormat.KEY_ROTATION)
            } else 0
            format.setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
            )
            val mime = requireNotNull(format.getString(MediaFormat.KEY_MIME))
            val softwareDecoder = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { info ->
                !info.isEncoder &&
                    (info.name.startsWith("c2.android.") || info.name.startsWith("OMX.google.")) &&
                    info.supportedTypes.any { it.equals(mime, ignoreCase = true) } &&
                    info.getCapabilitiesForType(mime).isFormatSupported(format)
            }
            codec = if (softwareDecoder != null) MediaCodec.createByCodecName(softwareDecoder.name)
            else MediaCodec.createDecoderByType(mime)
            initializedCodec = codec
            codec.configure(format, null, null, 0)
            codec.start()
        } catch (exception: Exception) {
            try {
                initializedCodec?.release()
            } finally {
                extractor.release()
            }
            throw exception
        }
    }

    fun frameAt(positionMillis: Long): DecodedRecordingFrame? {
        val targetUs = firstTimeUs + positionMillis * 1_000
        if (targetUs <= previousTimeUs || targetUs - previousTimeUs > 1_000_000) {
            extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            codec.flush()
            endedInput = false
        }
        val info = MediaCodec.BufferInfo()
        val deadline = SystemClock.elapsedRealtime() + 5_000
        while (SystemClock.elapsedRealtime() < deadline) {
            if (!endedInput) queueNextSample()
            val output = codec.dequeueOutputBuffer(info, 10_000)
            if (output < 0) continue
            try {
                if (info.size > 0 && info.presentationTimeUs >= targetUs) {
                    val image = codec.getOutputImage(output) ?: return null
                    val bitmap = image.use { it.toPreviewBitmap(rotation) }
                    previousTimeUs = info.presentationTimeUs
                    return DecodedRecordingFrame(bitmap, info.presentationTimeUs - firstTimeUs)
                }
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return null
            } finally {
                codec.releaseOutputBuffer(output, false)
            }
        }
        return null
    }

    private fun queueNextSample() {
        val index = codec.dequeueInputBuffer(0)
        if (index < 0) return
        val buffer = requireNotNull(codec.getInputBuffer(index))
        buffer.clear()
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) {
            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            endedInput = true
        } else {
            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    override fun close() {
        try {
            codec.release()
        } finally {
            extractor.release()
        }
    }
}

private fun Image.toPreviewBitmap(rotation: Int): Bitmap {
    require(format == ImageFormat.YUV_420_888)
    val crop = cropRect
    val longestSide = maxOf(crop.width(), crop.height(), 480)
    val width = (crop.width() * 480 / longestSide).coerceAtLeast(1)
    val height = (crop.height() * 480 / longestSide).coerceAtLeast(1)
    val (yPlane, uPlane, vPlane) = planes
    val yBuffer = yPlane.buffer
    val uBuffer = uPlane.buffer
    val vBuffer = vPlane.buffer
    val pixels = IntArray(width * height)
    for (row in 0 until height) {
        val y = crop.top + row * crop.height() / height
        for (column in 0 until width) {
            val x = crop.left + column * crop.width() / width
            val luma = (yBuffer.get(y * yPlane.rowStride + x * yPlane.pixelStride).toInt() and 255) - 16
            val u = (uBuffer.get(y / 2 * uPlane.rowStride + x / 2 * uPlane.pixelStride).toInt() and 255) - 128
            val v = (vBuffer.get(y / 2 * vPlane.rowStride + x / 2 * vPlane.pixelStride).toInt() and 255) - 128
            val red = ((298 * luma + 409 * v + 128) shr 8).coerceIn(0, 255)
            val green = ((298 * luma - 100 * u - 208 * v + 128) shr 8).coerceIn(0, 255)
            val blue = ((298 * luma + 516 * u + 128) shr 8).coerceIn(0, 255)
            pixels[row * width + column] =
                (255 shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }
    val bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    if (rotation == 0) return bitmap
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, width, height, Matrix().apply {
        postRotate(rotation.toFloat())
    }, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}
