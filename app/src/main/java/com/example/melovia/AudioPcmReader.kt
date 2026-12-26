package xyz.amayadori.melovia

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.min

object AudioPcmReader {

    data class PcmData(
        val samples: FloatArray,
        val sampleRate: Int
    )

    /**
     * 音楽ファイルの先頭部分をデコードしてPCMデータに変換します。
     * この関数は時間がかかるため、メインスレッドでは実行しないでください。
     */
    fun read(
        context: Context,
        uri: Uri,
        maxSeconds: Int = 10
    ): PcmData? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(context, uri, null)

            var audioTrack = -1
            var inputFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue

                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    inputFormat = format
                    break
                }
            }

            if (audioTrack < 0 || inputFormat == null) {
                return null
            }

            extractor.selectTrack(audioTrack)

            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: return null

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            val output = ByteArrayOutputStream()

            var outputRate = inputFormat.getInteger(
                MediaFormat.KEY_SAMPLE_RATE
            )
            var outputChannels = inputFormat.getInteger(
                MediaFormat.KEY_CHANNEL_COUNT
            )
            var pcmEncoding = 2 // PCM 16-bit の値
            var inputEnded = false
            var outputEnded = false

            val maxBytes = maxSeconds.coerceAtLeast(1) *
                    outputRate * outputChannels * 4

            while (!outputEnded && output.size() < maxBytes) {

                if (!inputEnded) {
                    val inputIndex = codec.dequeueInputBuffer(10_000)

                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)

                        if (inputBuffer != null) {
                            val size = extractor.readSampleData(
                                inputBuffer, 0
                            )

                            if (size < 0) {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputEnded = true
                            } else {
                                codec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    size,
                                    extractor.sampleTime,
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                when (
                    val outputIndex = codec.dequeueOutputBuffer(
                        info, 10_000
                    )
                ) {
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val format = codec.outputFormat

                        outputRate = format.getInteger(
                            MediaFormat.KEY_SAMPLE_RATE
                        )
                        outputChannels = format.getInteger(
                            MediaFormat.KEY_CHANNEL_COUNT
                        )

                        if (Build.VERSION.SDK_INT >= 24 &&
                            format.containsKey(
                                MediaFormat.KEY_PCM_ENCODING
                            )
                        ) {
                            pcmEncoding = format.getInteger(
                                MediaFormat.KEY_PCM_ENCODING
                            )
                        }
                    }

                    MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        // 次のループで再試行します
                    }

                    else -> {
                        if (outputIndex >= 0) {
                            val buffer = codec.getOutputBuffer(outputIndex)

                            if (buffer != null && info.size > 0) {
                                buffer.position(info.offset)
                                buffer.limit(info.offset + info.size)

                                val remaining = min(
                                    buffer.remaining(),
                                    maxBytes - output.size()
                                )

                                if (remaining > 0) {
                                    val bytes = ByteArray(remaining)
                                    buffer.get(bytes)
                                    output.write(bytes)
                                }
                            }

                            if (
                                info.flags and
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            ) {
                                outputEnded = true
                            }

                            codec.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
            }

            val bytes = output.toByteArray()
            if (bytes.isEmpty()) return null

            val bytesPerSample = when (pcmEncoding) {
                4 -> 4 // PCM float
                else -> 2 // PCM 16-bit
            }

            val totalSamples = bytes.size / bytesPerSample
            val channels = outputChannels.coerceAtLeast(1)
            val monoCount = totalSamples / channels

            if (monoCount == 0) return null

            val samples = FloatArray(monoCount)

            for (i in 0 until monoCount) {
                var sum = 0f

                for (channel in 0 until channels) {
                    val index = (i * channels + channel) *
                            bytesPerSample

                    val value = if (pcmEncoding == 4) {
                        val bits =
                            (bytes[index].toInt() and 0xff) or
                                    ((bytes[index + 1].toInt() and 0xff) shl 8) or
                                    ((bytes[index + 2].toInt() and 0xff) shl 16) or
                                    ((bytes[index + 3].toInt() and 0xff) shl 24)

                        Float.fromBits(bits).coerceIn(-1f, 1f)
                    } else {
                        val low = bytes[index].toInt() and 0xff
                        val high = bytes[index + 1].toInt()
                        val value16 = (high shl 8) or low

                        value16.toShort().toFloat() / 32768f
                    }

                    sum += value
                }

                samples[i] = sum / channels
            }

            return PcmData(samples, outputRate)

        } catch (e: Exception) {
            return null
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {
            }

            codec?.release()
            extractor.release()
        }
    }
}