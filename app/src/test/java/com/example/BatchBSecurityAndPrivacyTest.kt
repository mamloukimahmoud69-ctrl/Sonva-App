package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaBrowser
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AudioTrack
import com.example.data.model.QueueSource
import com.example.data.pegel.shareProfileIntent
import com.example.playback.AndroidVisualizerEngine
import com.example.playback.EchoNotificationActionReceiver
import com.example.playback.ExternalAudioErrorReason
import com.example.playback.ExternalAudioProbeMetadata
import com.example.playback.ExternalAudioResolution
import com.example.playback.ExternalAudioResolver
import com.example.playback.MediaActionReceiver
import com.example.playback.MediaEngineHolder
import com.example.playback.PlaybackService
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.concurrent.Future

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(UnstableApi::class)
class BatchBSecurityAndPrivacyTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    ExternalAudioResolver.metadataProbeForTesting = null
    MediaEngineHolder.resetForTesting()
    clearFileProviderPathCache()
  }

  @After
  fun tearDown() {
    ExternalAudioResolver.metadataProbeForTesting = null
    MediaEngineHolder.resetForTesting()
    clearFileProviderPathCache()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  private fun clearFileProviderPathCache() {
    runCatching {
      val field = FileProvider::class.java.getDeclaredField("sCache")
      field.isAccessible = true
      val cache = field.get(null) as? MutableMap<*, *>
      cache?.clear()
    }
  }

  private fun parseExcludesBySection(xmlResId: Int): Map<String, Set<Pair<String, String>>> {
    val result = mutableMapOf<String, MutableSet<Pair<String, String>>>()
    val sectionStack = ArrayDeque<String>()
    context.resources.getXml(xmlResId).use { parser: XmlResourceParser ->
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
          XmlPullParser.START_TAG -> {
            val tag = parser.name
            if (tag == "exclude") {
              val section = sectionStack.lastOrNull() ?: "root"
              val domain = parser.getAttributeValue(null, "domain").orEmpty()
              val path = parser.getAttributeValue(null, "path").orEmpty()
              result.getOrPut(section) { mutableSetOf() }.add(domain to path)
            } else {
              sectionStack.addLast(tag)
            }
          }
          XmlPullParser.END_TAG -> {
            if (parser.name != "exclude" && sectionStack.isNotEmpty()) {
              sectionStack.removeLast()
            }
          }
        }
        event = parser.next()
      }
    }
    return result
  }

  private fun <T> awaitWithLooper(future: Future<T>): T {
    val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
    var attempts = 0
    while (!future.isDone && attempts < 200) {
      mainLooper.idle()
      Thread.sleep(5)
      attempts++
    }
    assertTrue("Timed out waiting for Media3 future", future.isDone)
    return future.get()
  }

  @Test
  fun `manifest removes RECORD_AUDIO and retains required playback media and notification permissions`() {
    val pm = context.packageManager
    val pkgInfo = pm.getPackageInfo(
      context.packageName,
      PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
    )
    val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()

    assertFalse("Unused RECORD_AUDIO permission must be removed", Manifest.permission.RECORD_AUDIO in requested)
    assertTrue(Manifest.permission.READ_MEDIA_AUDIO in requested)
    assertTrue(Manifest.permission.READ_MEDIA_VIDEO in requested)
    assertTrue(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in requested)
    assertTrue(Manifest.permission.MODIFY_AUDIO_SETTINGS in requested)
    assertTrue(Manifest.permission.FOREGROUND_SERVICE in requested)
    assertTrue(Manifest.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK in requested)
    assertTrue(Manifest.permission.WAKE_LOCK in requested)
    assertTrue(Manifest.permission.POST_NOTIFICATIONS in requested)
    assertTrue(Manifest.permission.INTERNET in requested)
  }

  @Test
  fun `visualizer engine attaches without RECORD_AUDIO and never triggers mic prompt`() {
    val engine = AndroidVisualizerEngine().apply {
      hasPcmPipeline = true
      setActive(true)
    }
    engine.attach(42)
    assertFalse(engine.permissionRequired.value)
    engine.release()
  }

  @Test
  fun `backup_rules and data_extraction_rules exclude Hidden Vault DataStore, Aura, Echo, and local caches in both cloud and device transfer`() {
    val expectedSensitiveExcludes = setOf(
      "file" to "datastore",
      "file" to "sonva_media_cache",
      "database" to "sonva_aura.db",
      "database" to "sonva_aura.db-wal",
      "database" to "sonva_aura.db-shm",
      "database" to "sonva_aura.db-journal",
      "database" to "androidx.work.workdb",
      "sharedpref" to "sonva_echo_adaptive_v1.xml",
      "sharedpref" to "media_prefs.xml",
      "sharedpref" to "sonva_audio_baseline_v1.xml",
      "sharedpref" to "sonva_thumb_sigs_v1.xml",
      "sharedpref" to "FlutterSharedPreferences.xml",
    )

    val backupRules = parseExcludesBySection(R.xml.backup_rules)
    val fullBackupExcludes = backupRules["full-backup-content"].orEmpty()
    expectedSensitiveExcludes.forEach { rule ->
      assertTrue("backup_rules.xml missing exclude $rule", rule in fullBackupExcludes)
    }
    assertFalse("Non-sensitive sonva_pegel.db should remain restorable", ("database" to "sonva_pegel.db") in fullBackupExcludes)

    val extractionRules = parseExcludesBySection(R.xml.data_extraction_rules)
    val cloudExcludes = extractionRules["cloud-backup"].orEmpty()
    val d2dExcludes = extractionRules["device-transfer"].orEmpty()
    expectedSensitiveExcludes.forEach { rule ->
      assertTrue("cloud-backup missing exclude $rule", rule in cloudExcludes)
      assertTrue("device-transfer missing exclude $rule", rule in d2dExcludes)
    }
    assertFalse("Non-sensitive sonva_pegel.db should remain restorable in cloud-backup", ("database" to "sonva_pegel.db") in cloudExcludes)
    assertFalse("Non-sensitive sonva_pegel.db should remain restorable in device-transfer", ("database" to "sonva_pegel.db") in d2dExcludes)
  }

  @Test
  fun `network_security_config enforces HTTPS-only and receivers plus FileProvider stay non-exported`() {
    var cleartextPermitted: String? = null
    context.resources.getXml(R.xml.network_security_config).use { parser ->
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name == "base-config") {
          cleartextPermitted = parser.getAttributeValue(null, "cleartextTrafficPermitted")
        }
        event = parser.next()
      }
    }
    assertEquals("false", cleartextPermitted)

    val pm = context.packageManager
    val mediaReceiver = pm.getReceiverInfo(ComponentName(context, MediaActionReceiver::class.java), 0)
    val echoReceiver = pm.getReceiverInfo(ComponentName(context, EchoNotificationActionReceiver::class.java), 0)
    assertFalse(mediaReceiver.exported)
    assertFalse(echoReceiver.exported)

    val provider = pm.resolveContentProvider("${context.packageName}.fileprovider", 0)
    assertNotNull(provider)
    assertFalse(provider!!.exported)
    assertTrue(provider.grantUriPermissions)
  }

  @Test
  fun `FileProvider blocks internal filesDir and datastore exposure while allowing scoped share paths`() {
    val entries = mutableListOf<Triple<String, String, String>>()
    context.resources.getXml(R.xml.file_paths).use { parser ->
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name != "paths") {
          entries += Triple(
            parser.name,
            parser.getAttributeValue(null, "name").orEmpty(),
            parser.getAttributeValue(null, "path").orEmpty(),
          )
        }
        event = parser.next()
      }
    }
    assertFalse(
      "file_paths.xml must never expose root filesDir via path='.'",
      entries.any { (tag, _, path) -> tag == "files-path" && (path == "." || path.isEmpty()) },
    )
    assertFalse(
      "file_paths.xml must never expose root cacheDir via path='.'",
      entries.any { (tag, _, path) -> tag == "cache-path" && (path == "." || path.isEmpty()) },
    )

    val datastoreDir = File(context.filesDir, "datastore").apply { mkdirs() }
    val secretPrefsFile = File(datastoreDir, "sonva_prefs.preferences_pb").apply {
      writeBytes(byteArrayOf(1, 2, 3))
    }
    assertThrows(IllegalArgumentException::class.java) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", secretPrefsFile)
    }

    val arbitraryCacheFile = File(context.cacheDir, "secret_cache.bin").apply { writeBytes(byteArrayOf(1)) }
    assertThrows(IllegalArgumentException::class.java) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", arbitraryCacheFile)
    }

    val shareProfile = shareProfileIntent(context, "Studio", "{\"bands\":[]}")
    @Suppress("DEPRECATION")
    val profileUri = shareProfile.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
    assertNotNull(profileUri)
    assertTrue(profileUri.toString().contains("${context.packageName}.fileprovider"))

    val savedClip = File(File(context.filesDir, "sonva_clips").apply { mkdirs() }, "clip.m4a").apply {
      writeBytes(byteArrayOf(1, 2, 3))
    }
    val clipUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", savedClip)
    assertTrue(clipUri.toString().contains("${context.packageName}.fileprovider"))
  }

  @Test
  fun `ExternalAudioResolver rejects file URIs targeting SONVA private sandbox while allowing external files`() = runBlocking {
    val datastoreDir = File(context.filesDir, "datastore").apply { mkdirs() }
    val fakeMp3InSandbox = File(datastoreDir, "sonva_prefs.mp3").apply {
      writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00))
    }
    val sandboxResult = ExternalAudioResolver.resolve(
      context,
      Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(fakeMp3InSandbox), "audio/mpeg"),
    )
    assertTrue(sandboxResult is ExternalAudioResolution.Error)
    assertEquals(
      ExternalAudioErrorReason.PERMISSION_DENIED,
      (sandboxResult as ExternalAudioResolution.Error).reason,
    )

    val externalAudio = File(tempFolder.root, "public_song.mp3").apply {
      writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00))
    }
    ExternalAudioResolver.metadataProbeForTesting = { _, _, _ ->
      ExternalAudioProbeMetadata(title = "Public Song", artist = "Artist", durationMs = 120_000L, hasAudio = true)
    }
    val externalResult = ExternalAudioResolver.resolve(
      context,
      Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(externalAudio), "audio/mpeg"),
    )
    assertTrue(externalResult is ExternalAudioResolution.Success)
  }

  @Test
  fun `PlaybackService MediaLibrarySession resolves library mediaItems cleanly`() {
    MediaEngineHolder.prepareForAppLaunch(context)
    val track = AudioTrack(
      id = "lib-track-1",
      uri = "content://media/external/audio/media/501",
      title = "Echo Ridge",
      artist = "Sonva",
      album = "Horizon",
      durationMs = 190_000L,
    )
    MediaEngineHolder.loadQueue(listOf(track), QueueSource.ALL_SONGS, 0, autoPlay = false)

    val controller = Robolectric.buildService(PlaybackService::class.java).create().startCommand(0, 0)
    val service = controller.get()
    val session = service.getSessions().first()
    val browser = awaitWithLooper(MediaBrowser.Builder(context, session.token).buildAsync())
    try {
      val children = awaitWithLooper(browser.getChildren(PlaybackService.ROOT_MEDIA_ID, 0, 10, null)).value!!
      assertEquals(1, children.size)
      val mediaId = children[0].mediaId
      browser.setMediaItem(MediaItem.Builder().setMediaId(mediaId).build())
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      assertEquals(1, session.player.mediaItemCount)
      assertEquals("Echo Ridge", session.player.currentMediaItem?.mediaMetadata?.title?.toString())
    } finally {
      browser.release()
      controller.destroy()
    }
  }
}
