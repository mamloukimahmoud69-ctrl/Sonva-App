package com.example.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal enum class SubtitleEncoding {
  UTF_8,
  WINDOWS_1256,
  UNKNOWN,
}

internal data class SubtitleInspectionResult(
  val encoding: SubtitleEncoding,
  val containsArabic: Boolean,
  val exceedsSizeLimit: Boolean,
)

internal data class PreparedExternalSubtitle(
  val uri: Uri,
  val language: String,
  val transcodedTempFile: File? = null,
)

/**
 * Streams external subtitle files using bounded buffers to distinguish valid UTF-8
 * (kept untouched at its original [Uri]) from legacy Windows-1256 (CP1256) Arabic
 * subtitles (transcoded to a private UTF-8 cache file without mutating the source).
 */
internal object SubtitleEncodingHelper {
  private const val TAG = "SubtitleEncodingHelper"
  private const val CACHE_DIR_NAME = "sonva_subtitles"
  private const val BUFFER_BYTES = 8 * 1024
  private const val SAMPLE_CHAR_LIMIT = 16 * 1024
  internal const val MAX_SUBTITLE_BYTES: Long = 16L * 1024L * 1024L // 16 MiB safety cap

  private val WINDOWS_1256_CHARSET: Charset = Charset.forName("windows-1256")

  fun inspectStream(
    input: InputStream,
    maxBytes: Long = MAX_SUBTITLE_BYTES,
  ): SubtitleInspectionResult {
    val buffered = BufferedInputStream(input, BUFFER_BYTES)
    val decoder = StandardCharsets.UTF_8.newDecoder()
      .onMalformedInput(CodingErrorAction.REPORT)
      .onUnmappableCharacter(CodingErrorAction.REPORT)

    val rawBuf = ByteArray(BUFFER_BYTES)
    val inBuf = ByteBuffer.allocate(BUFFER_BYTES + 16)
    val outBuf = CharBuffer.allocate(BUFFER_BYTES)

    var totalBytes = 0L
    var isFirstChunk = true
    var validUtf8 = true
    var containsArabic = false
    var sampledChars = 0

    while (true) {
      val read = buffered.read(rawBuf)
      if (read < 0) break
      totalBytes += read
      if (totalBytes > maxBytes) {
        return SubtitleInspectionResult(
          encoding = SubtitleEncoding.UNKNOWN,
          containsArabic = false,
          exceedsSizeLimit = true,
        )
      }

      var offset = 0
      var count = read
      if (isFirstChunk) {
        isFirstChunk = false
        // Skip UTF-8 BOM (EF BB BF) if present; still validate remaining stream.
        if (count >= 3 &&
          rawBuf[0] == 0xEF.toByte() &&
          rawBuf[1] == 0xBB.toByte() &&
          rawBuf[2] == 0xBF.toByte()
        ) {
          offset = 3
          count -= 3
        }
      }

      if (count <= 0) continue

      inBuf.put(rawBuf, offset, count)
      inBuf.flip()
      while (true) {
        outBuf.clear()
        val result = decoder.decode(inBuf, outBuf, false)
        outBuf.flip()
        if (!containsArabic && sampledChars < SAMPLE_CHAR_LIMIT) {
          val remaining = SAMPLE_CHAR_LIMIT - sampledChars
          val scanCount = minOf(outBuf.remaining(), remaining)
          for (i in 0 until scanCount) {
            if (isArabicChar(outBuf.get(i))) {
              containsArabic = true
              break
            }
          }
          sampledChars += scanCount
        }
        if (result.isError) {
          validUtf8 = false
          break
        }
        if (result.isUnderflow) break
      }
      if (!validUtf8) break
      inBuf.compact()
    }

    if (validUtf8) {
      inBuf.flip()
      outBuf.clear()
      val endResult = decoder.decode(inBuf, outBuf, true)
      outBuf.flip()
      if (!containsArabic && outBuf.hasRemaining()) {
        for (i in 0 until outBuf.remaining()) {
          if (isArabicChar(outBuf.get(i))) {
            containsArabic = true
            break
          }
        }
      }
      if (endResult.isError) {
        validUtf8 = false
      } else {
        outBuf.clear()
        if (decoder.flush(outBuf).isError) {
          validUtf8 = false
        }
      }
    }

    return if (validUtf8) {
      SubtitleInspectionResult(
        encoding = SubtitleEncoding.UTF_8,
        containsArabic = containsArabic,
        exceedsSizeLimit = false,
      )
    } else {
      SubtitleInspectionResult(
        encoding = SubtitleEncoding.WINDOWS_1256,
        containsArabic = false,
        exceedsSizeLimit = false,
      )
    }
  }

  /**
   * Streams [input] decoded with [sourceCharset] into [output] encoded as UTF-8.
   * Returns `Pair(success, containsArabic)` without loading the entire file into RAM.
   */
  fun transcodeStreamToUtf8(
    input: InputStream,
    output: OutputStream,
    sourceCharset: Charset = WINDOWS_1256_CHARSET,
    maxBytes: Long = MAX_SUBTITLE_BYTES,
  ): Pair<Boolean, Boolean> {
    val bounded = BoundedInputStream(BufferedInputStream(input, BUFFER_BYTES), maxBytes)
    val decoder = sourceCharset.newDecoder()
      .onMalformedInput(CodingErrorAction.REPLACE)
      .onUnmappableCharacter(CodingErrorAction.REPLACE)
    val reader = BufferedReader(InputStreamReader(bounded, decoder), BUFFER_BYTES)
    val writer = BufferedWriter(OutputStreamWriter(BufferedOutputStream(output, BUFFER_BYTES), StandardCharsets.UTF_8), BUFFER_BYTES)
    val charBuf = CharArray(BUFFER_BYTES)
    var containsArabic = false
    var sampledChars = 0

    while (true) {
      val read = reader.read(charBuf)
      if (read < 0) break
      if (bounded.limitExceeded) {
        return false to false
      }
      if (!containsArabic && sampledChars < SAMPLE_CHAR_LIMIT) {
        val scanCount = minOf(read, SAMPLE_CHAR_LIMIT - sampledChars)
        for (i in 0 until scanCount) {
          if (isArabicChar(charBuf[i])) {
            containsArabic = true
            break
          }
        }
        sampledChars += scanCount
      }
      writer.write(charBuf, 0, read)
    }
    writer.flush()
    return true to containsArabic
  }

  fun resolvePlayableSubtitle(
    context: Context,
    sourceUri: Uri,
    fileName: String,
    cacheKeySeed: String = sourceUri.toString(),
    maxBytes: Long = MAX_SUBTITLE_BYTES,
  ): PreparedExternalSubtitle {
    val resolver = context.contentResolver
    val inspection = runCatching {
      resolver.openInputStream(sourceUri)?.use { stream ->
        inspectStream(stream, maxBytes = maxBytes)
      }
    }.getOrNull() ?: return PreparedExternalSubtitle(uri = sourceUri, language = "und")

    if (inspection.exceedsSizeLimit) {
      Log.w(TAG, "External subtitle exceeded ${maxBytes}B safety cap; passing original URI.")
      return PreparedExternalSubtitle(uri = sourceUri, language = "und")
    }

    if (inspection.encoding == SubtitleEncoding.UTF_8) {
      // Preserve valid UTF-8 source URI untouched — zero unnecessary copying or transcoding.
      return PreparedExternalSubtitle(
        uri = sourceUri,
        language = if (inspection.containsArabic) "ar" else "und",
      )
    }

    // Legacy non-UTF-8 subtitle (Windows-1256 / CP1256 for Arabic SRT files).
    val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
    val safeExt = fileName.substringAfterLast('.', "").lowercase()
      .takeIf { it in setOf("srt", "vtt", "ass", "ssa", "ttml", "xml") } ?: "srt"
    val tempFile = File(dir, "sub_${shortHash(cacheKeySeed)}.$safeExt")
    val stagingFile = File(dir, "${tempFile.name}.tmp")

    val transcodedResult = runCatching {
      resolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(stagingFile).use { output ->
          transcodeStreamToUtf8(
            input = input,
            output = output,
            sourceCharset = WINDOWS_1256_CHARSET,
            maxBytes = maxBytes,
          )
        }
      }
    }.getOrNull()

    return if (transcodedResult != null && transcodedResult.first && stagingFile.exists()) {
      if (tempFile.exists()) tempFile.delete()
      val finalFile = if (stagingFile.renameTo(tempFile)) tempFile else stagingFile
      PreparedExternalSubtitle(
        uri = Uri.fromFile(finalFile),
        language = if (transcodedResult.second) "ar" else "und",
        transcodedTempFile = finalFile,
      )
    } else {
      runCatching { stagingFile.delete() }
      PreparedExternalSubtitle(uri = sourceUri, language = "und")
    }
  }

  fun cleanupTempFiles(files: Collection<File>) {
    files.forEach { file ->
      runCatching { if (file.exists()) file.delete() }
    }
  }

  private fun isArabicChar(ch: Char): Boolean {
    val code = ch.code
    return code in 0x0600..0x06FF ||
      code in 0x0750..0x077F ||
      code in 0x08A0..0x08FF ||
      code in 0xFB50..0xFDFF ||
      code in 0xFE70..0xFEFF
  }

  private fun shortHash(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
    return digest.take(8).joinToString("") { "%02x".format(it) }
  }

  private class BoundedInputStream(
    private val delegate: InputStream,
    private val maxBytes: Long,
  ) : InputStream() {
    var bytesRead: Long = 0L
      private set
    var limitExceeded: Boolean = false
      private set

    override fun read(): Int {
      val b = delegate.read()
      if (b >= 0) {
        bytesRead++
        if (bytesRead > maxBytes) {
          limitExceeded = true
          return -1
        }
      }
      return b
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
      val n = delegate.read(b, off, len)
      if (n > 0) {
        bytesRead += n
        if (bytesRead > maxBytes) {
          limitExceeded = true
          return -1
        }
      }
      return n
    }

    override fun close() = delegate.close()
  }
}
