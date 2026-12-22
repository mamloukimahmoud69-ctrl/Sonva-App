package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.AudioTrack
import com.example.data.model.BackgroundSettings
import com.example.data.model.CacheStorageStats
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.LibraryPreparationState
import com.example.data.model.PlaybackSnapshot
import com.example.data.model.SonvaThemeMode
import com.example.data.model.TrackSortOrder
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.components.AppBackgroundLayer
import com.example.ui.screens.AppearanceLanguageSettingsScreen
import com.example.ui.screens.BackgroundEditorScreen
import com.example.ui.screens.BackupAboutSettingsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryStorageSettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.SonvaTheme
import com.example.ui.viewmodel.SonvaLibraryViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AudioFilterAndDeleteRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private val sampleTracks = listOf(
    AudioTrack(
      id = "t_vn_5",
      uri = "content://media/external/audio/media/5",
      title = "البريد الصوتي بنتي_261218_225",
      artist = "Unknown Artist",
      album = "Voice",
      durationMs = 5_000L,
    ),
    AudioTrack(
      id = "t_vn_9",
      uri = "content://media/external/audio/media/9",
      title = "البريد الصوتي بنتي_261218_222",
      artist = "Unknown Artist",
      album = "Voice",
      durationMs = 9_000L,
    ),
    AudioTrack(
      id = "t_39",
      uri = "content://media/external/audio/media/39",
      title = "D'amour ou d'amitié (Clip)",
      artist = "Céline Dion",
      album = "Singles",
      durationMs = 39_000L,
    ),
    AudioTrack(
      id = "t_60",
      uri = "content://media/external/audio/media/60",
      title = "Short Video Audio",
      artist = "abdou.moustafa47",
      album = "Clips",
      durationMs = 60_000L,
    ),
    AudioTrack(
      id = "t_111",
      uri = "content://media/external/audio/media/111",
      title = "Epic Drama",
      artist = "ImpulseRook94",
      album = "OST",
      durationMs = 111_000L,
    ),
  )

  private fun captureView(view: View, name: String) {
    val outDir = File("build/renders")
    outDir.mkdirs()
    val width = view.width.coerceAtLeast(1)
    val height = view.height.coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    view.draw(canvas)
    FileOutputStream(File(outDir, name)).use { fos ->
      bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
  }

  private fun createSampleWallpaperFile(context: Context): File {
    val file = File(context.cacheDir, "test_colorful_wallpaper.png")
    val w = 360
    val h = 720
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        w.toFloat(),
        h.toFloat(),
        intArrayOf(
          Color.rgb(20, 90, 145),
          Color.rgb(120, 40, 165),
          Color.rgb(220, 95, 65),
        ),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(140, 26, 214, 181)
    }
    canvas.drawCircle(w * 0.25f, h * 0.30f, 110f, glow)
    FileOutputStream(file).use { out ->
      bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    return file
  }

  @Test
  fun `filterVisibleAudioTracks hides short clips and excluded tracks accurately`() {
    val at0 = SonvaLibraryViewModel.filterVisibleAudioTracks(sampleTracks, 0, emptySet())
    assertEquals(5, at0.size)

    val at15 = SonvaLibraryViewModel.filterVisibleAudioTracks(sampleTracks, 15, emptySet())
    assertEquals(listOf("t_39", "t_60", "t_111"), at15.map { it.id })
    assertEquals(2, sampleTracks.size - at15.size)

    val at45 = SonvaLibraryViewModel.filterVisibleAudioTracks(sampleTracks, 45, emptySet())
    assertEquals(listOf("t_60", "t_111"), at45.map { it.id })

    val at60 = SonvaLibraryViewModel.filterVisibleAudioTracks(sampleTracks, 60, emptySet())
    assertEquals(listOf("t_60", "t_111"), at60.map { it.id })

    val excluded = SonvaLibraryViewModel.filterVisibleAudioTracks(
      tracks = sampleTracks,
      minDurationSec = 15,
      excludedKeys = setOf("t_60", "content://media/external/audio/media/39"),
    )
    assertEquals(listOf("t_111"), excluded.map { it.id })
  }

  @Test
  fun `excludeAudioTrackKeys and removeAudioTrackReferences persist cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = UserPreferencesRepository.getInstance(context)

    repo.toggleFavorite("t_111")
    repo.createPlaylist("Mix")
    repo.addTracksToPlaylist("Mix", listOf("t_111"))
    repo.saveAllTracksOrder(listOf("t_111", "t_39"))
    repo.excludeAudioTrackKeys(setOf("t_vn_5", "content://media/external/audio/media/5"))

    val excludedAfterAdd = repo.excludedAudioKeysFlow.first()
    assertTrue(excludedAfterAdd.contains("t_vn_5"))
    assertTrue(excludedAfterAdd.contains("content://media/external/audio/media/5"))

    // Verify excluding a track hides it from visible list
    val visible = SonvaLibraryViewModel.filterVisibleAudioTracks(sampleTracks, 0, excludedAfterAdd)
    assertFalse(visible.any { it.id == "t_vn_5" })

    // Verify device delete removes references everywhere
    repo.excludeAudioTrackKeys(setOf("t_111"))
    repo.removeAudioTrackReferences("t_111", "content://media/external/audio/media/111")
    assertFalse(repo.excludedAudioKeysFlow.first().contains("t_111"))
    assertFalse(repo.favoriteIdsFlow.first().contains("t_111"))
    assertFalse((repo.customPlaylistsMapFlow.first()["Mix"] ?: emptyList()).contains("t_111"))
    assertFalse(repo.allTracksCustomOrderFlow.first().contains("t_111"))
  }

  @Test
  fun `render turn4 home tabs and delete song choice dialog`() {
    var excludedFromApp: AudioTrack? = null
    var rootViewRef: View? = null
    val visibleTracks = sampleTracks.filter { it.durationMs >= 15_000L }

    composeRule.setContent {
      rootViewRef = LocalView.current
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = 0xFF1AD6B5L,
        language = AppLanguage.AR,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          AppBackgroundLayer(
            backgroundSettings = BackgroundSettings(),
            themeMode = SonvaThemeMode.DARK,
          )
          HomeScreen(
            userName = "محمود",
            allTracks = visibleTracks,
            filteredTracks = visibleTracks,
            artists = visibleTracks.groupBy { it.displayArtist }.toList(),
            customPlaylists = emptyList(),
            favoriteIds = emptySet(),
            favoriteTracks = emptyList(),
            mostPlayedTracks = emptyList(),
            recentlyPlayedTracks = emptyList(),
            videos = emptyList(),
            audioQuery = "",
            videoQuery = "",
            sortOrder = TrackSortOrder.TITLE,
            hasMediaPermission = true,
            playbackState = PlaybackSnapshot(currentTrack = visibleTracks.first()),
            onGrantPermission = {},
            onAudioQueryChange = {},
            onVideoQueryChange = {},
            onSortOrderChange = {},
            onPlayQueue = { _, _ -> },
            onShuffleAll = {},
            onToggleFavorite = {},
            onCreatePlaylist = {},
            onRenamePlaylist = { _, _ -> },
            onDeletePlaylist = {},
            onAddTrackToPlaylist = { _, _ -> },
            onOpenArtist = {},
            onOpenPlaylist = { _, _ -> },
            onOpenVideo = {},
            onOpenFullPlayer = {},
            onOpenLyrics = {},
            onOpenEqualizer = {},
            onOpenCutter = {},
            onOpenSettings = {},
            onMiniPlayPause = {},
            onMiniNext = {},
            onMiniPrevious = {},
            onExcludeTrackFromApp = { excludedFromApp = it },
            onDeleteTrackFromDevice = {},
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tab_all_tracks").performClick()
    composeRule.waitForIdle()
    captureView(checkNotNull(rootViewRef), "turn4_home_tabs_dark_teal.png")

    composeRule.onNodeWithTag("track_more_t_111").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("sheet_delete_btn").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("delete_song_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("delete_song_from_app_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("delete_song_from_device_btn").assertIsDisplayed()
    captureView(checkNotNull(rootViewRef), "turn4_delete_song_dialog_ar.png")

    composeRule.onNodeWithTag("delete_song_from_app_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("t_111", excludedFromApp?.id)
  }

  @Test
  fun `render turn4 settings screens with translucent glass and about dialog`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val wallpaperFile = createSampleWallpaperFile(context)

    var screenIndex by mutableIntStateOf(0)
    var language by mutableStateOf(AppLanguage.AR)
    var themeMode by mutableStateOf(SonvaThemeMode.DARK)
    var accentArgb by mutableStateOf(0xFF1AD6B5L)
    var bgSettings by mutableStateOf(BackgroundSettings())
    var rootViewRef: View? = null

    composeRule.setContent {
      rootViewRef = LocalView.current
      SonvaTheme(
        themeMode = themeMode,
        accentColorArgb = accentArgb,
        language = language,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          AppBackgroundLayer(
            backgroundSettings = bgSettings,
            themeMode = themeMode,
          )
          when (screenIndex) {
            0 -> SettingsScreen(
              language = language,
              themeMode = themeMode,
              audioCount = 128,
              videoCount = 14,
              vaultLockState = HiddenVaultLockState(
                isPinConfigured = false,
                biometricAvailable = true,
              ),
              onOpenAppearance = {},
              onOpenLibraryStorage = {},
              onOpenEqualizer = {},
              onOpenPlaybackVideo = {},
              onOpenAura = {},
              onOpenNotificationSettings = {},
              onOpenPrivacySecurity = {},
              onOpenBackupAbout = {},
              onBack = {},
            )
            1 -> AppearanceLanguageSettingsScreen(
              language = language,
              themeMode = themeMode,
              accentColorArgb = accentArgb,
              onSetLanguage = {},
              onSetThemeMode = {},
              onSelectAccentColor = {},
              onOpenBackgroundEditor = {},
              onBack = {},
            )
            2 -> LibraryStorageSettingsScreen(
              audioCount = 128,
              videoCount = 14,
              isRescanning = false,
              minAudioDurationSec = 30,
              hiddenShortClipsCount = 2,
              cacheStats = CacheStorageStats(totalBytes = 1024L * 1024L * 12L),
              onRescanLibrary = {},
              onSetMinAudioDurationSec = {},
              onClearCache = {},
              onBack = {},
            )
            3 -> BackupAboutSettingsScreen(
              onExportBackupJson = { "{}" },
              onImportBackupJson = { true },
              onBack = {},
            )
            4 -> WelcomeScreen(
              initialLanguage = language,
              initialName = "محمود",
              initialAccentArgb = accentArgb,
              prepState = LibraryPreparationState(),
              onLanguagePreviewChange = {},
              onAccentPreviewChange = {},
              onComplete = { _, _, _ -> },
            )
          }
        }
      }
    }

    fun capture(name: String) {
      composeRule.waitForIdle()
      captureView(checkNotNull(rootViewRef), name)
    }

    // 1. Settings hub Dark Teal (no radial gradient + exact Home BrandHeader)
    capture("turn4_settings_hub_dark_teal.png")

    // 2. Settings hub English LTR Dark Teal
    language = AppLanguage.EN
    capture("turn4_settings_hub_en_teal.png")

    // 3. Appearance & Language Dark Teal (concave active Theme/Lang tabs)
    language = AppLanguage.AR
    screenIndex = 1
    capture("turn4_appearance_dark_teal.png")

    // 4. Appearance & Language Colorful with wallpaper showing through translucent cards
    themeMode = SonvaThemeMode.COLORFUL
    bgSettings = BackgroundSettings(imagePath = wallpaperFile.absolutePath, opacity = 0.65f)
    capture("turn4_appearance_colorful_translucent.png")

    // 5. Library & Storage short-clip filter status pill
    themeMode = SonvaThemeMode.DARK
    bgSettings = BackgroundSettings()
    screenIndex = 2
    composeRule.onNodeWithTag("settings_short_filter_status").assertIsDisplayed()
    capture("turn4_library_short_filter_ar.png")

    // 6. About card + dialog
    screenIndex = 3
    composeRule.onNodeWithTag("settings_about_tile").performScrollTo().assertIsDisplayed()
    capture("turn4_about_card_ar.png")
    composeRule.onNodeWithTag("settings_about_tile").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_about_dialog").assertIsDisplayed()
    capture("turn4_about_dialog_ar.png")

    // 7. Welcome screen language buttons & favorite color card (shared concave glossy style)
    screenIndex = 4
    composeRule.onNodeWithTag("welcome_colors_card").performScrollTo().assertIsDisplayed()
    capture("turn4_welcome_colors_dark_teal.png")
    composeRule.onNodeWithTag("welcome_next_button").performScrollTo().assertIsDisplayed()
    capture("turn5_welcome_continue_dark_teal.png")
  }

  @Test
  fun `render background editor live reflection on frame and full page backdrop`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val wallpaperFile = createSampleWallpaperFile(context)

    var themeMode by mutableStateOf(SonvaThemeMode.COLORFUL)
    var bgSettings by mutableStateOf(BackgroundSettings(imagePath = null, opacity = 0.28f, blur = 0f))
    var rootViewRef: View? = null

    composeRule.setContent {
      rootViewRef = LocalView.current
      SonvaTheme(
        themeMode = themeMode,
        accentColorArgb = 0xFFFF9D2EL,
        language = AppLanguage.AR,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          AppBackgroundLayer(
            backgroundSettings = bgSettings,
            themeMode = themeMode,
          )
          BackgroundEditorScreen(
            settings = bgSettings,
            onSave = { _, _, _, _, _ -> },
            onResetDefault = {},
            onBack = {},
            themeMode = themeMode,
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bg_live_page_backdrop").assertIsDisplayed()
    captureView(checkNotNull(rootViewRef), "turn6_bg_editor_default_colorful.png")

    bgSettings = BackgroundSettings(imagePath = wallpaperFile.absolutePath, opacity = 0.28f, blur = 0f)
    composeRule.waitForIdle()
    // Allow IO coroutine bitmap decode to finish cleanly
    Thread.sleep(150)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bg_live_page_backdrop").assertIsDisplayed()
    composeRule.onNodeWithTag("bg_preview_image", useUnmergedTree = true).assertIsDisplayed()
    captureView(checkNotNull(rootViewRef), "turn6_bg_editor_custom_colorful.png")

    themeMode = SonvaThemeMode.DARK
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bg_live_page_backdrop").assertIsDisplayed()
    composeRule.onNodeWithTag("bg_preview_image", useUnmergedTree = true).assertIsDisplayed()
    captureView(checkNotNull(rootViewRef), "turn6_bg_editor_dark_with_custom.png")
  }
}
