package com.example

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AudioTrack
import com.example.data.model.PlaybackSnapshot
import com.example.data.model.QueueSource
import com.example.data.model.SonvaThemeMode
import com.example.data.model.TrackMetadataEditRequest
import com.example.data.model.TrackMetadataOverride
import com.example.data.model.applyMetadataOverride
import com.example.data.preferences.MediaPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.playback.MediaEngineHolder
import com.example.playback.SonvaMediaBitmapLoader
import com.example.ui.components.EditTrackDetailsDialog
import com.example.ui.components.SongActionsBottomSheet
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.LyricsScreen
import com.example.ui.theme.SonvaTheme
import com.example.ui.viewmodel.LyricsUiState
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class TrackMetadataEditTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  private val baseTrack = AudioTrack(
    id = "track_meta_1",
    uri = "content://media/external/audio/media/42",
    title = "Original Song",
    artist = "Original Artist",
    album = "Original Album",
    albumArtUri = "content://media/external/audio/albumart/1",
    durationMs = 215_000L,
    sizeBytes = 4_200_000L,
    path = "/storage/emulated/0/Music/original.mp3",
  )

  private val secondTrack = AudioTrack(
    id = "track_meta_2",
    uri = "content://media/external/audio/media/43",
    title = "Second Song",
    artist = "Second Artist",
    album = "Second Album",
    durationMs = 180_000L,
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    MediaEngineHolder.resetForTesting()
    context.getSharedPreferences("media_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    File(context.filesDir, "custom_album_art").deleteRecursively()
    File(context.cacheDir, "album_art").deleteRecursively()
  }

  @After
  fun tearDown() {
    MediaEngineHolder.resetForTesting()
    File(context.filesDir, "custom_album_art").deleteRecursively()
    File(context.cacheDir, "album_art").deleteRecursively()
  }

  private fun idleMain() {
    shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun `applyMetadataOverride updates fields clears blank album and ignores empty override`() {
    val updated = baseTrack.applyMetadataOverride(
      TrackMetadataOverride(
        title = "New Title",
        artist = "New Artist",
        album = "",
        albumArtUri = "file:///tmp/custom.jpg",
        updatedAtMs = 100L,
      )
    )
    assertEquals("New Title", updated.title)
    assertEquals("New Artist", updated.artist)
    assertEquals("", updated.album)
    assertEquals("file:///tmp/custom.jpg", updated.albumArtUri)

    assertEquals(baseTrack, baseTrack.applyMetadataOverride(null))
    assertEquals(baseTrack, baseTrack.applyMetadataOverride(TrackMetadataOverride()))
  }

  @Test
  fun `saveTrackMetadataOverride copies artwork replaces old file and cleans up on delete`() = runBlocking {
    val repo = UserPreferencesRepository.getInstance(context)
    val src1 = File(context.cacheDir, "pick_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
    val src2 = File(context.cacheDir, "pick_2.jpg").apply { writeBytes(byteArrayOf(5, 6, 7, 8, 9)) }

    val saved1 = repo.saveTrackMetadataOverride(
      trackId = baseTrack.id,
      title = "Edited One",
      artist = "Artist One",
      album = "Album One",
      pickedArtworkUri = Uri.fromFile(src1),
    )
    assertNotNull(saved1)
    assertNotNull(saved1!!.albumArtUri)
    val artFile1 = File(Uri.parse(saved1.albumArtUri!!).path!!)
    assertTrue(artFile1.exists())
    assertTrue(artFile1.absolutePath.contains("custom_album_art"))
    assertEquals(4L, artFile1.length())

    val loaded1 = repo.trackMetadataOverridesFlow.first()[baseTrack.id]
    assertEquals("Edited One", loaded1?.title)
    assertEquals("Artist One", loaded1?.artist)
    assertEquals("Album One", loaded1?.album)
    assertEquals(saved1.albumArtUri, loaded1?.albumArtUri)

    Thread.sleep(5)
    val saved2 = repo.saveTrackMetadataOverride(
      trackId = baseTrack.id,
      title = "Edited Two",
      artist = "Artist Two",
      album = "Album Two",
      pickedArtworkUri = Uri.fromFile(src2),
    )
    assertNotNull(saved2)
    val artFile2 = File(Uri.parse(saved2!!.albumArtUri!!).path!!)
    assertTrue(artFile2.exists())
    assertFalse("Old custom cover must be deleted when replaced", artFile1.exists())
    assertNotEquals(saved1.albumArtUri, saved2.albumArtUri)

    // Deleting track removes override and custom artwork file.
    repo.removeAudioTrackReferences(baseTrack.id, baseTrack.uri)
    assertNull(repo.trackMetadataOverridesFlow.first()[baseTrack.id])
    assertFalse(artFile2.exists())
  }

  @Test
  fun `trackArtworkUri prefers existing custom file URI over cached album art`() {
    val cachedDir = File(context.cacheDir, "album_art").apply { mkdirs() }
    val cachedFile = File(cachedDir, "audio_art_${baseTrack.id}.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    assertTrue(cachedFile.exists())

    val customDir = File(context.filesDir, "custom_album_art").apply { mkdirs() }
    val customFile = File(customDir, "art_${baseTrack.id}_999.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
    val customUri = Uri.fromFile(customFile)

    val resolved = SonvaMediaBitmapLoader.trackArtworkUri(
      context = context,
      trackId = baseTrack.id,
      albumArtUri = customUri.toString(),
    )
    assertEquals(customUri, resolved)
  }

  @Test
  fun `MediaEngineHolder applyTrackMetadataUpdate updates queue currentTrack and persists session`() {
    MediaEngineHolder.prepareForAppLaunch(context, skipSessionRestore = true)
    MediaEngineHolder.loadQueue(
      tracks = listOf(baseTrack, secondTrack),
      source = QueueSource.ALL_SONGS,
      startIndex = 0,
      startPositionMs = 0L,
      autoPlay = false,
    )
    idleMain()

    val edited = baseTrack.copy(
      title = "Live Updated Title",
      artist = "Live Updated Artist",
      album = "Live Updated Album",
      albumArtUri = "file:///data/user/0/com.sonva.player/files/custom_album_art/live.jpg",
    )
    MediaEngineHolder.applyTrackMetadataUpdate(edited)
    idleMain()

    val snapshot = MediaEngineHolder.playbackState.value
    assertEquals("Live Updated Title", snapshot.currentTrack?.title)
    assertEquals("Live Updated Artist", snapshot.currentTrack?.artist)
    assertEquals("Live Updated Album", snapshot.currentTrack?.album)
    assertEquals(edited.albumArtUri, snapshot.currentTrack?.albumArtUri)
    assertEquals("Live Updated Title", snapshot.queue.first().title)

    val persisted = MediaPreferences.loadQueueEntries(context)
    assertTrue(persisted.isNotEmpty())
    assertEquals("Live Updated Title", persisted.first().track.title)
    assertEquals(edited.albumArtUri, persisted.first().track.albumArtUri)
  }

  @Test
  fun `localized edit track strings are non-blank and distinct across AR EN FR`() {
    val ar = stringsFor(AppLanguage.AR)
    val en = stringsFor(AppLanguage.EN)
    val fr = stringsFor(AppLanguage.FR)

    listOf(ar, en, fr).forEach { s ->
      assertTrue(s.editTrackDetails.isNotBlank())
      assertTrue(s.editTrackCover.isNotBlank())
      assertTrue(s.resetTrackCover.isNotBlank())
      assertTrue(s.trackTitleLabel.isNotBlank())
      assertTrue(s.trackDetailsSavedMsg.isNotBlank())
      assertTrue(s.trackDetailsSaveFailedMsg.isNotBlank())
      assertTrue(s.editTrackLocalNotice.isNotBlank())
      assertTrue(s.resetTrackDetails.isNotBlank())
    }
    assertNotEquals(ar.editTrackDetails, en.editTrackDetails)
    assertNotEquals(en.editTrackDetails, fr.editTrackDetails)
  }

  private fun pumpUi(frames: Int = 5) {
    repeat(frames) {
      composeRule.mainClock.advanceTimeByFrame()
      idleMain()
    }
  }

  @Test
  fun `Track Info dialog opens EditTrackDetailsDialog and updates displayed details immediately`() {
    val strings = stringsFor(AppLanguage.EN)
    var savedRequest: TrackMetadataEditRequest? = null
    composeRule.mainClock.autoAdvance = false

    composeRule.setContent {
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = 0xFF38BDF8L,
        language = AppLanguage.EN,
      ) {
        SongActionsBottomSheet(
          track = baseTrack,
          isFavorite = false,
          onDismiss = {},
          onPlayNow = {},
          onPlayNext = {},
          onAddToQueue = {},
          onToggleFavorite = {},
          onAddToPlaylist = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onShare = {},
          onEditTrackMetadata = { savedRequest = it },
        )
      }
    }

    pumpUi()
    composeRule.onNodeWithText(strings.trackDetails).performClick()
    pumpUi()
    composeRule.onNodeWithTag("track_info_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("track_info_edit_btn").performClick()
    pumpUi()
    composeRule.onNodeWithTag("edit_track_details_dialog").assertIsDisplayed()

    composeRule.onNodeWithTag("edit_track_title_input").performTextClearance()
    pumpUi()
    composeRule.onNodeWithTag("edit_track_save_btn").assertIsNotEnabled()
    composeRule.onNodeWithTag("edit_track_title_input").performTextInput("Instant Song Title")
    composeRule.onNodeWithTag("edit_track_artist_input").performTextClearance()
    composeRule.onNodeWithTag("edit_track_artist_input").performTextInput("Instant Artist")
    composeRule.onNodeWithTag("edit_track_album_input").performTextClearance()
    composeRule.onNodeWithTag("edit_track_album_input").performTextInput("Instant Album")
    pumpUi()
    composeRule.onNodeWithTag("edit_track_save_btn").assertIsEnabled().performClick()
    pumpUi()

    assertEquals("Instant Song Title", savedRequest?.title)
    assertEquals("Instant Artist", savedRequest?.artist)
    assertEquals("Instant Album", savedRequest?.album)
    composeRule.onNodeWithTag("track_info_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("Instant Song Title").assertIsDisplayed()
    composeRule.onNodeWithText("Instant Artist").assertIsDisplayed()
    composeRule.onNodeWithText("${strings.albumLabel}: Instant Album").assertIsDisplayed()
  }

  @Test
  fun `LyricsScreen supports editing from Details tab and updates header immediately in Arabic RTL`() {
    var savedRequest: TrackMetadataEditRequest? = null
    composeRule.mainClock.autoAdvance = false

    composeRule.setContent {
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = 0xFF38BDF8L,
        language = AppLanguage.AR,
      ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          LyricsScreen(
            track = baseTrack,
            playbackState = PlaybackSnapshot(queue = listOf(baseTrack), currentIndex = 0),
            lyricsState = LyricsUiState(trackId = baseTrack.id),
            onFetchOnline = {},
            onSeekTo = {},
            onOpenEdit = {},
            onBack = {},
            onEditTrackMetadata = { savedRequest = it },
          )
        }
      }
    }

    pumpUi()
    composeRule.onNodeWithTag("lyrics_tab_details").performClick()
    pumpUi()
    composeRule.onNodeWithTag("lyrics_edit_track_details_btn").assertIsDisplayed().performClick()
    pumpUi()
    composeRule.onNodeWithTag("edit_track_details_dialog").assertIsDisplayed()

    composeRule.onNodeWithTag("edit_track_title_input").performTextClearance()
    composeRule.onNodeWithTag("edit_track_title_input").performTextInput("عنوان جديد")
    composeRule.onNodeWithTag("edit_track_artist_input").performTextClearance()
    composeRule.onNodeWithTag("edit_track_artist_input").performTextInput("فنان جديد")
    pumpUi()
    composeRule.onNodeWithTag("edit_track_save_btn").performClick()
    pumpUi()

    assertEquals("عنوان جديد", savedRequest?.title)
    assertEquals("فنان جديد", savedRequest?.artist)
    composeRule.onNodeWithTag("lyrics_cover_edit_btn").assertIsDisplayed()
    composeRule.onNodeWithText("Original Song").assertDoesNotExist()
  }

  @Test
  fun `LyricsScreen menu and cover tap both open EditTrackDetailsDialog`() {
    composeRule.mainClock.autoAdvance = false

    composeRule.setContent {
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = 0xFF38BDF8L,
        language = AppLanguage.EN,
      ) {
        LyricsScreen(
          track = baseTrack,
          playbackState = PlaybackSnapshot(queue = listOf(baseTrack), currentIndex = 0),
          lyricsState = LyricsUiState(trackId = baseTrack.id),
          onFetchOnline = {},
          onSeekTo = {},
          onOpenEdit = {},
          onBack = {},
          onEditTrackMetadata = {},
        )
      }
    }

    pumpUi()
    composeRule.onNodeWithTag("lyrics_more_button").performClick()
    pumpUi()
    composeRule.onNodeWithTag("lyrics_menu_edit_details_btn").assertIsDisplayed().performClick()
    pumpUi()
    composeRule.onNodeWithTag("edit_track_details_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("edit_track_cancel_btn").performClick()
    pumpUi()

    composeRule.onNodeWithTag("lyrics_cover_edit_btn").performClick()
    pumpUi()
    composeRule.onNodeWithTag("edit_track_details_dialog").assertIsDisplayed()
  }
}
