package com.example.data.pegel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val INVALID_FILE_CHARS = Regex("""[\\/:*?"<>|]""")

fun readDocument(context: Context, uri: Uri): String? = runCatching {
  context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
}.getOrNull()

fun writeDocument(context: Context, uri: Uri, text: String): Boolean = runCatching {
  val out = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
  out.bufferedWriter().use { it.write(text) }
  true
}.getOrDefault(false)

fun shareProfileIntent(context: Context, name: String, text: String): Intent {
  val dir = File(context.cacheDir, "shared_profiles").apply { mkdirs() }
  val file = File(dir, shareFileName(name))
  file.writeText(text)
  val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  return Intent(Intent.ACTION_SEND).apply {
    type = "application/json"
    putExtra(Intent.EXTRA_STREAM, uri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  }
}

fun shareFileName(name: String): String {
  val clean = name.trim().replace(INVALID_FILE_CHARS, "-").ifEmpty { "profile" }
  return "$clean.sonva.json"
}

fun backupFileName(nowMillis: Long = System.currentTimeMillis()): String {
  val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
  return "sonva-audio-backup-$date.json"
}
