package com.example.data.media

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.model.AudioTrack
import java.io.File

sealed interface AudioDeleteResult {
  data object Deleted : AudioDeleteResult
  data class RequiresUserConsent(val intentSender: IntentSender) : AudioDeleteResult
  data object Failed : AudioDeleteResult
}

object AudioDeletionHelper {

  fun resolveAudioContentUri(track: AudioTrack): Uri? {
    val parsed = runCatching { Uri.parse(track.uri) }.getOrNull()
    if (parsed != null && parsed.scheme == "content") return parsed
    val numericId = track.id.toLongOrNull()
    if (numericId != null && numericId > 0L) {
      return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, numericId)
    }
    return null
  }

  /**
   * Google Play policy-compliant device audio deletion (zero broad storage permissions).
   * - API 30+: uses MediaStore.createDeleteRequest() system consent sheet.
   * - API 29: attempts ContentResolver.delete(); surfaces RecoverableSecurityException IntentSender.
   * - API <= 28: attempts ContentResolver.delete() directly.
   */
  fun requestDeleteFromDevice(context: Context, track: AudioTrack): AudioDeleteResult {
    val resolver = context.contentResolver
    val contentUri = resolveAudioContentUri(track)

    if (contentUri == null) {
      val path = track.path?.takeIf { it.isNotBlank() } ?: return AudioDeleteResult.Failed
      return if (runCatching { File(path).delete() }.getOrDefault(false)) {
        AudioDeleteResult.Deleted
      } else {
        AudioDeleteResult.Failed
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      return runCatching {
        val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(contentUri))
        AudioDeleteResult.RequiresUserConsent(pendingIntent.intentSender)
      }.getOrElse { AudioDeleteResult.Failed }
    }

    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
      return try {
        val deleted = resolver.delete(contentUri, null, null)
        if (deleted > 0) AudioDeleteResult.Deleted else AudioDeleteResult.Failed
      } catch (rse: RecoverableSecurityException) {
        AudioDeleteResult.RequiresUserConsent(rse.userAction.actionIntent.intentSender)
      } catch (_: Throwable) {
        AudioDeleteResult.Failed
      }
    }

    return runCatching {
      val deleted = resolver.delete(contentUri, null, null)
      if (deleted > 0) AudioDeleteResult.Deleted else AudioDeleteResult.Failed
    }.getOrDefault(AudioDeleteResult.Failed)
  }

  fun retryDeleteAfterConsentQ(context: Context, track: AudioTrack): Boolean {
    val contentUri = resolveAudioContentUri(track) ?: return false
    return runCatching {
      context.contentResolver.delete(contentUri, null, null) > 0
    }.getOrDefault(false)
  }
}
