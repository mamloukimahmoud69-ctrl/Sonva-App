package com.example

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.media.MediaStoreRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecorderFolderExclusionRobolectricTest {

  private lateinit var app: Application
  private lateinit var provider: FakeRecorderMediaProvider

  private data class AudioRow(
    val id: Long,
    val title: String,
    val artist: String = "Unknown Artist",
    val album: String = "Album",
    val albumId: Long = 0L,
    val durationMs: Long,
    val displayName: String,
    val data: String?,
    val relativePath: String? = null,
    val bucketName: String? = null,
    val isMusic: Int = 1,
    val isRecording: Int = 0,
    val isAlarm: Int = 0,
    val isNotification: Int = 0,
    val isRingtone: Int = 0,
    val dateAddedSec: Long = 1_700_000_000L,
    val sizeBytes: Long = 100_000L,
  )

  private class FakeRecorderMediaProvider : ContentProvider() {
    var rows: List<AudioRow> = emptyList()

    override fun onCreate(): Boolean = true

    override fun query(
      uri: Uri,
      projection: Array<out String>?,
      selection: String?,
      selectionArgs: Array<out String>?,
      sortOrder: String?,
    ): Cursor? {
      if (!uri.path.orEmpty().contains("/audio/media")) return null
      val cols = projection ?: arrayOf(MediaStore.Audio.Media._ID)
      val cursor = MatrixCursor(cols, rows.size)
      for (row in rows) {
        val values = Array<Any?>(cols.size) { idx ->
          when (cols[idx]) {
            MediaStore.Audio.Media._ID -> row.id
            MediaStore.Audio.Media.TITLE -> row.title
            MediaStore.Audio.Media.ARTIST -> row.artist
            MediaStore.Audio.Media.ALBUM -> row.album
            MediaStore.Audio.Media.ALBUM_ID -> row.albumId
            MediaStore.Audio.Media.DURATION -> row.durationMs
            MediaStore.Audio.Media.DISPLAY_NAME -> row.displayName
            MediaStore.Audio.Media.DATA -> row.data
            MediaStore.Audio.Media.DATE_ADDED -> row.dateAddedSec
            MediaStore.Audio.Media.SIZE -> row.sizeBytes
            MediaStore.Audio.Media.IS_MUSIC -> row.isMusic
            MediaStore.Audio.Media.IS_ALARM -> row.isAlarm
            MediaStore.Audio.Media.IS_NOTIFICATION -> row.isNotification
            MediaStore.Audio.Media.IS_RINGTONE -> row.isRingtone
            MediaStore.Audio.Media.RELATIVE_PATH -> row.relativePath
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME -> row.bucketName
            MediaStore.Audio.AudioColumns.IS_RECORDING -> row.isRecording
            else -> null
          }
        }
        cursor.addRow(values)
      }
      return cursor
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
  }

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_AUDIO)
    val info = ProviderInfo().apply { authority = MediaStore.AUTHORITY }
    provider = Robolectric.buildContentProvider(FakeRecorderMediaProvider::class.java).create(info).get()
    MediaStoreRepository.resetRuntimeCachesForTesting(app)
    File(app.filesDir, "sonva_media_cache").deleteRecursively()
  }

  @After
  fun tearDown() {
    MediaStoreRepository.resetRuntimeCachesForTesting(app)
  }

  @Test
  fun `isExcludedRecorderAudio excludes recorder folders buckets and flag without false positives`() {
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Recordings/البريد الصوتي بنتي_261218_225.m4a",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/MIUI/sound_recorder/call_rec/call_1.mp3",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/Recordings/clip.m4a",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Voice Recorder/memo.m4a",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Sounds/CallRecord/rec.mp3",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/التسجيلات/voice.m4a",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = null,
        relativePath = "Recordings/",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = null,
        relativePath = "Recordings",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = null,
        bucketName = "Recorder",
      )
    )
    assertTrue(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/normal_name.m4a",
        isRecording = true,
      )
    )

    // Normal music files must stay visible
    assertFalse(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/Broken Record.mp3",
        relativePath = "Music/",
        bucketName = "Music",
      )
    )
    assertFalse(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/Golden Records/hit.mp3",
        relativePath = "Music/Golden Records/",
        bucketName = "Golden Records",
      )
    )
    assertFalse(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/Record Label/track.mp3",
        relativePath = "Music/Record Label/",
        bucketName = "Record Label",
      )
    )
    assertFalse(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Download/song.mp3",
        relativePath = "Download/",
        bucketName = "Download",
      )
    )
    assertFalse(
      MediaStoreRepository.isExcludedRecorderAudio(
        path = "/storage/emulated/0/Music/Sonva/trimmed_123.m4a",
        relativePath = "Music/Sonva/",
        bucketName = "Sonva",
      )
    )
  }

  @Test
  fun `scanAudioWithResult excludes recorder and alert clips even when IS_MUSIC is set`() = runBlocking {
    provider.rows = listOf(
      AudioRow(
        id = 1L,
        title = "Real Song",
        artist = "Artist",
        durationMs = 210_000L,
        displayName = "real_song.mp3",
        data = "/storage/emulated/0/Music/real_song.mp3",
        relativePath = "Music/",
        bucketName = "Music",
        isMusic = 1,
      ),
      AudioRow(
        id = 2L,
        title = "Broken Record",
        artist = "Artist",
        durationMs = 180_000L,
        displayName = "Broken Record.mp3",
        data = "/storage/emulated/0/Music/Broken Record.mp3",
        relativePath = "Music/",
        bucketName = "Music",
        isMusic = 1,
      ),
      AudioRow(
        id = 3L,
        title = "البريد الصوتي بنتي_261218_225",
        durationMs = 5_000L,
        displayName = "البريد الصوتي بنتي_261218_225.m4a",
        data = "/storage/emulated/0/Recordings/البريد الصوتي بنتي_261218_225.m4a",
        relativePath = "Recordings/",
        bucketName = "Recordings",
        isMusic = 1,
      ),
      AudioRow(
        id = 4L,
        title = "Voice Memo Scoped",
        durationMs = 9_000L,
        displayName = "memo.m4a",
        data = null,
        relativePath = "Recordings/Voice Recorder/",
        bucketName = "Voice Recorder",
        isMusic = 0,
      ),
      AudioRow(
        id = 5L,
        title = "Flagged Recording",
        durationMs = 12_000L,
        displayName = "rec_5.m4a",
        data = "/storage/emulated/0/Music/rec_5.m4a",
        relativePath = "Music/",
        bucketName = "Music",
        isMusic = 1,
        isRecording = 1,
      ),
      AudioRow(
        id = 6L,
        title = "Alarm Tone",
        durationMs = 8_000L,
        displayName = "alarm.ogg",
        data = "/storage/emulated/0/Alarms/alarm.ogg",
        relativePath = "Alarms/",
        bucketName = "Alarms",
        isMusic = 0,
        isAlarm = 1,
      ),
      AudioRow(
        id = 7L,
        title = "Ringtone",
        durationMs = 10_000L,
        displayName = "ring.ogg",
        data = "/storage/emulated/0/Ringtones/ring.ogg",
        relativePath = "Ringtones/",
        bucketName = "Ringtones",
        isMusic = 0,
        isRingtone = 1,
      ),
      AudioRow(
        id = 8L,
        title = "Notification",
        durationMs = 6_000L,
        displayName = "notif.ogg",
        data = "/storage/emulated/0/Notifications/notif.ogg",
        relativePath = "Notifications/",
        bucketName = "Notifications",
        isMusic = 0,
        isNotification = 1,
      ),
    )

    val result = MediaStoreRepository.scanAudioWithResult(app, forceFullScan = true)
    assertEquals(listOf("1", "2"), result.tracks.map { it.id })
  }

  @Test
  fun `loadCachedAudio strips stale recorder entries from existing cache`() = runBlocking {
    val cacheDir = File(app.filesDir, "sonva_media_cache").apply { mkdirs() }
    File(cacheDir, "audio_tracks_v1.json").writeText(
      """
      [
        {
          "id": "10",
          "uri": "content://media/external/audio/media/10",
          "title": "Good Song",
          "artist": "Singer",
          "album": "Album",
          "albumId": "",
          "albumArtUri": "",
          "durationMs": 180000,
          "displayName": "good_song.mp3",
          "path": "/storage/emulated/0/Music/good_song.mp3",
          "dateAddedSec": 1700000000,
          "sizeBytes": 3000000
        },
        {
          "id": "11",
          "uri": "content://media/external/audio/media/11",
          "title": "البريد الصوتي بنتي_261218_225",
          "artist": "Unknown Artist",
          "album": "Recordings",
          "albumId": "",
          "albumArtUri": "",
          "durationMs": 5000,
          "displayName": "البريد الصوتي بنتي_261218_225.m4a",
          "path": "/storage/emulated/0/Recordings/البريد الصوتي بنتي_261218_225.m4a",
          "dateAddedSec": 1700000001,
          "sizeBytes": 50000
        }
      ]
      """.trimIndent()
    )

    val cached = MediaStoreRepository.loadCachedAudio(app)
    assertEquals(listOf("10"), cached.map { it.id })
  }
}
