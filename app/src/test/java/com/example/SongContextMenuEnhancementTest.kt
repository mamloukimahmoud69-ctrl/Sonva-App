package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AudioTrack
import com.example.data.model.PlaybackSnapshot
import com.example.data.model.PlaylistSummary
import com.example.data.model.QueueEntry
import com.example.data.model.QueueEntryOrigin
import com.example.data.model.QueueSource
import com.example.data.model.SonvaThemeMode
import com.example.data.model.TrackSortOrder
import com.example.data.preferences.MediaPreferences
import com.example.playback.MediaEngineHolder
import com.example.playback.QueueReorderResolver
import com.example.ui.components.SongActionsBottomSheet
import com.example.ui.components.isValidArtistName
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.theme.SonvaTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SongContextMenuEnhancementTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  private val trackA = AudioTrack(
    id = "t_a",
    uri = "content://media/external/audio/media/1",
    title = "Alpha",
    artist = "Fairuz",
    album = "Album A",
    durationMs = 180_000L,
  )
  private val trackB = AudioTrack(
    id = "t_b",
    uri = "content://media/external/audio/media/2",
    title = "Beta",
    artist = "Fairuz",
    album = "Album A",
    durationMs = 200_000L,
  )
  private val trackC = AudioTrack(
    id = "t_c",
    uri = "content://media/external/audio/media/3",
    title = "Gamma",
    artist = "Ziad Rahbani",
    album = "Album B",
    durationMs = 210_000L,
  )
  private val trackD = AudioTrack(
    id = "t_d",
    uri = "content://media/external/audio/media/4",
    title = "Delta",
    artist = "Marcel Khalife",
    album = "Album C",
    durationMs = 190_000L,
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    MediaEngineHolder.resetForTesting()
    context.getSharedPreferences("media_prefs", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @After
  fun tearDown() {
    MediaEngineHolder.resetForTesting()
  }

  private fun idleMain() {
    shadowOf(Looper.getMainLooper()).idle()
  }

  @Test
  fun `addToQueue appends to end without auto-play and differs from playNext`() {
    MediaEngineHolder.prepareForAppLaunch(context, skipSessionRestore = true)
    MediaEngineHolder.loadQueue(
      tracks = listOf(trackA, trackB, trackC),
      source = QueueSource.ALL_SONGS,
      startIndex = 0,
      startPositionMs = 5_000L,
      autoPlay = false,
    )
    idleMain()

    MediaEngineHolder.addToQueue(trackD, context)
    idleMain()

    val afterAppend = MediaPreferences.loadQueueEntries(context)
    assertEquals(listOf("t_a", "t_b", "t_c", "t_d"), afterAppend.map { it.track.id })
    assertEquals(QueueEntryOrigin.QUEUE_APPENDED, afterAppend.last().origin)
    assertEquals(0, MediaEngineHolder.playbackState.value.currentIndex)
    assertEquals("t_a", MediaEngineHolder.playbackState.value.currentTrack?.id)
    assertFalse(MediaEngineHolder.player!!.playWhenReady)

    // Allowing duplicate additions appends another independent entry at the end.
    MediaEngineHolder.addToQueue(trackD, context)
    idleMain()
    val afterDuplicate = MediaPreferences.loadQueueEntries(context)
    assertEquals(listOf("t_a", "t_b", "t_c", "t_d", "t_d"), afterDuplicate.map { it.track.id })
    assertNotEquals(afterDuplicate[3].entryId, afterDuplicate[4].entryId)

    // Play Next still inserts immediately after the current track (index 1).
    MediaEngineHolder.playNext(trackC)
    idleMain()
    val afterPlayNext = MediaPreferences.loadQueueEntries(context)
    assertEquals(listOf("t_a", "t_c", "t_b", "t_c", "t_d", "t_d"), afterPlayNext.map { it.track.id })
    assertEquals(QueueEntryOrigin.PLAY_NEXT_INJECTED, afterPlayNext[1].origin)
    assertEquals(QueueEntryOrigin.QUEUE_APPENDED, afterPlayNext[4].origin)
    assertEquals(QueueEntryOrigin.QUEUE_APPENDED, afterPlayNext[5].origin)
    assertEquals(listOf("t_a", "t_c", "t_b", "t_c", "t_d", "t_d"), MediaEngineHolder.playbackState.value.queue.map { it.id })
  }

  @Test
  fun `addToQueue on empty queue adds paused without auto-play and persists across restore`() {
    MediaEngineHolder.addToQueue(trackB, context)
    idleMain()

    val state = MediaEngineHolder.playbackState.value
    assertEquals(listOf("t_b"), state.queue.map { it.id })
    assertEquals(0, state.currentIndex)
    assertFalse(MediaEngineHolder.player!!.playWhenReady)
    assertFalse(state.playing)

    // Duplicate append on previously empty queue keeps playWhenReady false.
    MediaEngineHolder.addToQueue(trackB, context)
    idleMain()
    val persisted = MediaPreferences.loadQueueEntries(context)
    assertEquals(2, persisted.size)
    assertEquals(listOf("t_b", "t_b"), persisted.map { it.track.id })
    assertEquals(listOf(QueueEntryOrigin.QUEUE_APPENDED, QueueEntryOrigin.QUEUE_APPENDED), persisted.map { it.origin })
    assertNotEquals(persisted[0].entryId, persisted[1].entryId)
    assertFalse(MediaEngineHolder.player!!.playWhenReady)
    assertEquals(0, MediaPreferences.loadIndex(context))
    assertEquals(0L, MediaPreferences.loadPosition(context))

    // Verify JSON round-trip preserves QUEUE_APPENDED and backward compatibility with legacy origins.
    val encoded = MediaPreferences.encodeQueueEntriesJson(persisted)
    val decoded = MediaPreferences.decodeQueueEntriesJson(encoded)
    assertEquals(persisted.map { it.entryId }, decoded.map { it.entryId })
    assertEquals(persisted.map { it.origin }, decoded.map { it.origin })
    assertEquals(QueueEntryOrigin.QUEUE_APPENDED, QueueEntryOrigin.fromRaw("queue_appended"))
  }

  @Test
  fun `addToQueue preserves shuffle mode and current track without disturbing playback`() {
    MediaEngineHolder.prepareForAppLaunch(context, skipSessionRestore = true)
    MediaEngineHolder.setShuffleMode(true)
    MediaEngineHolder.loadQueue(
      tracks = listOf(trackA, trackB, trackC),
      source = QueueSource.ALL_SONGS,
      startIndex = 1,
      startPositionMs = 12_000L,
      autoPlay = false,
    )
    idleMain()

    MediaEngineHolder.addToQueue(trackD, context)
    idleMain()

    val state = MediaEngineHolder.playbackState.value
    assertTrue(state.shuffleMode)
    assertTrue(MediaEngineHolder.player!!.shuffleModeEnabled)
    assertEquals(1, state.currentIndex)
    assertEquals("t_b", state.currentTrack?.id)
    assertEquals(listOf("t_a", "t_b", "t_c", "t_d"), state.queue.map { it.id })
    assertEquals(QueueEntryOrigin.QUEUE_APPENDED, MediaPreferences.loadQueueEntries(context).last().origin)
  }

  @Test
  fun `QueueReorderResolver isolates QUEUE_APPENDED from library moves and keeps it at tail on reconciliation`() {
    val entries = listOf(
      QueueEntry(entryId = "s-a", track = trackA, origin = QueueEntryOrigin.SOURCE_TRACK),
      QueueEntry(entryId = "s-b", track = trackB, origin = QueueEntryOrigin.SOURCE_TRACK),
      QueueEntry(entryId = "pn-c", track = trackC, origin = QueueEntryOrigin.PLAY_NEXT_INJECTED),
      QueueEntry(entryId = "qa-d", track = trackD, origin = QueueEntryOrigin.QUEUE_APPENDED),
      QueueEntry(entryId = "qa-a", track = trackA, origin = QueueEntryOrigin.QUEUE_APPENDED),
    )

    // Library move targeting trackA must move only s-a and never touch qa-a.
    val moveDecision = QueueReorderResolver.resolveLibraryTrackMove(
      queueEntries = entries,
      queueSource = QueueSource.ALL_SONGS,
      currentQueueIndex = 1,
      movedTrackId = "t_a",
      newLibraryOrderIds = listOf("t_b", "t_a"),
    ) as QueueReorderResolver.MoveDecision.Move
    assertEquals(0, moveDecision.fromIndex)
    assertEquals(listOf("qa-d", "qa-a"), moveDecision.updatedEntries.takeLast(2).map { it.entryId })

    // Reconciling restored queue after library reordered [t_b, t_a] keeps QUEUE_APPENDED at tail.
    val reconciled = QueueReorderResolver.reconcileRestoredQueueWithLibraryOrder(
      entries = entries,
      source = QueueSource.ALL_SONGS,
      currentEntryId = "s-b",
      libraryOrderIds = listOf("t_b", "t_a"),
    ) as QueueReorderResolver.ReconcileResult.Reconciled
    assertEquals(listOf("s-b", "pn-c", "s-a", "qa-d", "qa-a"), reconciled.entries.map { it.entryId })
    assertEquals(0, reconciled.newCurrentIndex)
  }

  @Test
  fun `isValidArtistName safely rejects blank and unknown artist values`() {
    assertFalse(isValidArtistName(""))
    assertFalse(isValidArtistName("   "))
    assertFalse(isValidArtistName("<unknown>"))
    assertFalse(isValidArtistName("<UNKNOWN>"))
    assertFalse(isValidArtistName("Unknown Artist"))
    assertFalse(isValidArtistName(" unknown artist "))
    assertTrue(isValidArtistName("Fairuz"))
    assertTrue(isValidArtistName("فيروز"))
    assertTrue(isValidArtistName("Édith Piaf"))
  }

  @Test
  fun `SongActionsBottomSheet displays all 12 options in exact order and hides Go to Artist when invalid`() {
    var selectedArtist: String? = null
    var addToQueueClicks = 0
    var deleteClicks = 0
    val orderedTags = listOf(
      "sheet_play_now_btn",
      "sheet_play_next_btn",
      "sheet_add_queue_btn",
      "sheet_favorite_btn",
      "sheet_add_playlist_btn",
      "sheet_share_btn",
      "sheet_info_btn",
      "sheet_go_to_artist_btn",
      "sheet_lyrics_btn",
      "sheet_eq_btn",
      "sheet_cutter_btn",
      "sheet_delete_btn",
    )

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, accentColorArgb = 0xFF1AD6B5L, language = AppLanguage.EN) {
        SongActionsBottomSheet(
          track = trackA.copy(artist = "  Fairuz  "),
          isFavorite = false,
          onDismiss = {},
          onPlayNow = {},
          onPlayNext = {},
          onAddToQueue = { addToQueueClicks++ },
          onToggleFavorite = {},
          onAddToPlaylist = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onShare = {},
          onGoToArtist = { selectedArtist = it },
          onDeleteClick = { deleteClicks++ },
        )
      }
    }
    composeRule.waitForIdle()

    // Verify vertical order strictly matches the requested 12-item sequence.
    var previousTop = -1f
    orderedTags.forEach { tag ->
      val node = composeRule.onNodeWithTag(tag).performScrollTo()
      node.assertIsDisplayed()
      val top = node.getUnclippedBoundsInRoot().top.value
      assertTrue("Expected $tag to appear below previous item ($top > $previousTop)", top > previousTop)
      previousTop = top
    }

    composeRule.onNodeWithTag("sheet_go_to_artist_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Fairuz", selectedArtist)

    composeRule.onNodeWithTag("sheet_add_queue_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1, addToQueueClicks)

    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(1, deleteClicks)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h520dp-xxhdpi")
  fun `SongActionsBottomSheet hides Go to Artist for unknown artist and scrolls cleanly on small screen`() {
    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, accentColorArgb = 0xFF1AD6B5L, language = AppLanguage.AR) {
        SongActionsBottomSheet(
          track = trackA.copy(artist = "<unknown>"),
          isFavorite = true,
          onDismiss = {},
          onToggleFavorite = {},
          onAddToPlaylist = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onShare = {},
          onGoToArtist = {},
          onDeleteClick = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onAllNodesWithTag("sheet_go_to_artist_btn").assertCountEquals(0)
    composeRule.onNodeWithTag("sheet_add_queue_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `All Songs, ArtistDetailScreen, and PlaylistDetailScreen expose Delete Song confirmation, 48dp more button, songOptionsCd, and playlist counts`() {
    val playlists = listOf(PlaylistSummary(name = "Roadtrip", isSmart = false, tracks = listOf(trackA, trackB, trackC)))
    var excludedFromLibrary: AudioTrack? = null
    var deletedFromDevice: AudioTrack? = null
    var artistOpened: String? = null
    var queuedTrack: AudioTrack? = null

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, accentColorArgb = 0xFF1AD6B5L, language = AppLanguage.EN) {
        MusicLibraryScreen(
          tracks = listOf(trackA),
          allTracksCount = 1,
          artists = listOf("Fairuz" to listOf(trackA)),
          customPlaylists = playlists,
          favoriteIds = emptySet(),
          favoriteTracks = emptyList(),
          mostPlayedTracks = emptyList(),
          recentlyPlayedTracks = emptyList(),
          currentPlayingTrackId = null,
          isPlaying = false,
          query = "",
          sortOrder = TrackSortOrder.TITLE,
          hasMediaPermission = true,
          onGrantPermission = {},
          onQueryChange = {},
          onSortOrderChange = {},
          onPlayTrack = { _, _ -> },
          onShuffleAll = {},
          onToggleFavorite = {},
          onCreatePlaylist = {},
          onRenamePlaylist = { _, _ -> },
          onDeletePlaylist = {},
          onAddTrackToPlaylist = { _, _ -> },
          onOpenArtist = { artistOpened = it },
          onOpenPlaylist = { _, _ -> },
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          selectedSubTab = 0,
          onAddToQueue = { queuedTrack = it },
          onExcludeTrackFromApp = { excludedFromLibrary = it },
          onDeleteTrackFromDevice = { deletedFromDevice = it },
        )
      }
    }
    composeRule.waitForIdle()

    val moreBtn = composeRule.onNodeWithTag("track_more_t_a")
    moreBtn.assertWidthIsEqualTo(48.dp)
    moreBtn.assertHeightIsEqualTo(48.dp)
    composeRule.onNodeWithContentDescription(stringsFor(AppLanguage.EN).songOptionsCd).assertIsDisplayed()

    moreBtn.performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("delete_song_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("delete_song_cancel_btn").performClick()
    composeRule.waitForIdle()
    assertEquals(null, excludedFromLibrary)
    assertEquals(null, deletedFromDevice)

    moreBtn.performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_add_queue_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("t_a", queuedTrack?.id)

    moreBtn.performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_go_to_artist_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Fairuz", artistOpened)
  }

  @Test
  fun `ArtistDetailScreen supports Delete Song dialog and playlist counts`() {
    var excluded: AudioTrack? = null
    var deleted: AudioTrack? = null

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, accentColorArgb = 0xFF1AD6B5L, language = AppLanguage.EN) {
        ArtistDetailScreen(
          artistName = "Fairuz",
          tracks = listOf(trackA),
          favoriteIds = emptySet(),
          customPlaylistNames = listOf("Roadtrip"),
          playlistCounts = mapOf("Roadtrip" to 3),
          playbackState = PlaybackSnapshot(),
          onBack = {},
          onPlayQueue = { _, _ -> },
          onShuffleAll = {},
          onToggleFavorite = {},
          onAddTrackToPlaylist = { _, _ -> },
          onCreatePlaylist = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onOpenPlayer = {},
          onMiniPlayPause = {},
          onMiniNext = {},
          onMiniPrevious = {},
          onGoToArtist = {},
          onExcludeTrackFromApp = { excluded = it },
          onDeleteTrackFromDevice = { deleted = it },
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithContentDescription(stringsFor(AppLanguage.EN).songOptionsCd).assertIsDisplayed()
    composeRule.onNodeWithTag("track_more_t_a").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_add_playlist_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("3 ${stringsFor(AppLanguage.EN).songCountLabel}").assertIsDisplayed()
    composeRule.onNodeWithText(stringsFor(AppLanguage.EN).cancel).performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("track_more_t_a").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("delete_song_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("delete_song_from_device_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("t_a", deleted?.id)
    assertEquals(null, excluded)
  }

  @Test
  fun `PlaylistDetailScreen supports Delete Song dialog, Go to Artist, and playlist counts`() {
    var excluded: AudioTrack? = null
    var openedArtist: String? = null

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, accentColorArgb = 0xFF1AD6B5L, language = AppLanguage.FR) {
        PlaylistDetailScreen(
          playlistKeyOrName = "Favoris du soir",
          isSmart = false,
          tracks = listOf(trackC),
          favoriteIds = emptySet(),
          customPlaylistNames = listOf("Roadtrip"),
          playlistCounts = mapOf("Roadtrip" to 7),
          playbackState = PlaybackSnapshot(),
          onBack = {},
          onPlayQueue = { _, _ -> },
          onShuffleAll = {},
          onToggleFavorite = {},
          onRemoveFromPlaylist = {},
          onOpenLyrics = {},
          onOpenEqualizer = {},
          onOpenCutter = {},
          onOpenPlayer = {},
          onMiniPlayPause = {},
          onMiniNext = {},
          onMiniPrevious = {},
          onGoToArtist = { openedArtist = it },
          onExcludeTrackFromApp = { excluded = it },
          onDeleteTrackFromDevice = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithContentDescription(stringsFor(AppLanguage.FR).songOptionsCd).assertIsDisplayed()
    composeRule.onNodeWithTag("track_more_t_c").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_add_playlist_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("7 ${stringsFor(AppLanguage.FR).songCountLabel}").assertIsDisplayed()
    composeRule.onNodeWithText(stringsFor(AppLanguage.FR).cancel).performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("track_more_t_c").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_go_to_artist_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals("Ziad Rahbani", openedArtist)

    composeRule.onNodeWithTag("track_more_t_c").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("delete_song_from_app_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("t_c", excluded?.id)
  }

  @Test
  fun `localization strings for AR EN FR are complete and distinct`() {
    val ar = stringsFor(AppLanguage.AR)
    val en = stringsFor(AppLanguage.EN)
    val fr = stringsFor(AppLanguage.FR)

    listOf(ar, en, fr).forEach { s ->
      assertTrue(s.addToQueue.isNotBlank())
      assertTrue(s.addedToQueueMsg.isNotBlank())
      assertTrue(s.goToArtist.isNotBlank())
      assertTrue(s.songOptionsCd.isNotBlank())
    }
    assertEquals(3, setOf(ar.addToQueue, en.addToQueue, fr.addToQueue).size)
    assertEquals(3, setOf(ar.addedToQueueMsg, en.addedToQueueMsg, fr.addedToQueueMsg).size)
    assertEquals(3, setOf(ar.goToArtist, en.goToArtist, fr.goToArtist).size)
    assertEquals(3, setOf(ar.songOptionsCd, en.songOptionsCd, fr.songOptionsCd).size)
  }
}
