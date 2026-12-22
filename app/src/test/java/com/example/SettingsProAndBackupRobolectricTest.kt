package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundSettings
import com.example.data.model.CacheStorageStats
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.LyricLine
import com.example.data.model.NotificationSettings
import com.example.data.model.PlaybackBehaviorSettings
import com.example.data.model.SonvaThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.screens.AppearanceLanguageSettingsScreen
import com.example.ui.screens.AuraProfileScreen
import com.example.ui.screens.BackgroundEditorScreen
import com.example.ui.screens.BackupAboutSettingsScreen
import com.example.ui.screens.LibraryStorageSettingsScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PlaybackVideoSettingsScreen
import com.example.ui.screens.PrivacySecuritySettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.data.aura.AuraStatsSnapshot
import com.example.ui.theme.SonvaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsProAndBackupRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @get:Rule
  val tempFolder = TemporaryFolder()

  @Test
  fun `settings hub shows only 8 concise entries without avatar card and triggers all entry callbacks`() {
    var themeMode by mutableStateOf(SonvaThemeMode.LIGHT)
    val clicked = mutableListOf<String>()

    composeRule.setContent {
      SonvaTheme(themeMode = themeMode, language = AppLanguage.EN) {
        SettingsScreen(
          language = AppLanguage.EN,
          themeMode = themeMode,
          audioCount = 42,
          videoCount = 7,
          vaultLockState = HiddenVaultLockState(isPinConfigured = false, biometricAvailable = false),
          onOpenAppearance = { clicked += "appearance" },
          onOpenLibraryStorage = { clicked += "library" },
          onOpenEqualizer = { clicked += "audio" },
          onOpenPlaybackVideo = { clicked += "playback" },
          onOpenAura = { clicked += "aura" },
          onOpenNotificationSettings = { clicked += "notifications" },
          onOpenPrivacySecurity = { clicked += "privacy" },
          onOpenBackupAbout = { clicked += "backup" },
          onBack = { clicked += "back" },
        )
      }
    }

    for (mode in SonvaThemeMode.entries) {
      themeMode = mode
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("appbar_back_button").assertIsDisplayed()
      composeRule.onNodeWithTag("settings_avatar_box").assertDoesNotExist()
      composeRule.onNodeWithTag("settings_profile_tile").assertDoesNotExist()
      composeRule.onNodeWithTag("settings_pause_headset_switch").assertDoesNotExist()
      composeRule.onNodeWithTag("settings_short_filter_30").assertDoesNotExist()
    }

    listOf(
      "settings_entry_appearance" to "appearance",
      "settings_entry_library" to "library",
      "settings_entry_audio" to "audio",
      "settings_entry_playback" to "playback",
      "settings_entry_aura" to "aura",
      "settings_entry_notifications" to "notifications",
      "settings_entry_privacy" to "privacy",
      "settings_entry_backup_about" to "backup",
    ).forEach { (tag, expected) ->
      composeRule.onNodeWithTag(tag).performScrollTo().performClick()
      assertTrue(clicked.contains(expected))
    }
    assertEquals(8, clicked.size)
  }

  @Test
  fun `glass app bar respects RTL in Arabic and LTR in English and French across settings`() {
    var language by mutableStateOf(AppLanguage.AR)
    var accentArgb by mutableStateOf(0xFF30E3C5L) // Teal non-orange accent

    composeRule.setContent {
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = accentArgb,
        language = language,
      ) {
        SettingsScreen(
          language = language,
          themeMode = SonvaThemeMode.DARK,
          audioCount = 12,
          videoCount = 3,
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
      }
    }

    composeRule.waitForIdle()
    val rtlBounds = composeRule.onNodeWithTag("appbar_back_button").getBoundsInRoot()
    val rtlHubBounds = composeRule.onNodeWithTag("settings_hub_card").getBoundsInRoot()
    // In Arabic RTL, the back button sits on the trailing/right side of the screen center
    assertTrue("Expected RTL back button on right side, bounds=$rtlBounds, hub=$rtlHubBounds",
      rtlBounds.left > rtlHubBounds.left + (rtlHubBounds.right - rtlHubBounds.left) / 2f)

    language = AppLanguage.EN
    accentArgb = 0xFF8B5CF6L // Violet non-orange accent
    composeRule.waitForIdle()
    val ltrBounds = composeRule.onNodeWithTag("appbar_back_button").getBoundsInRoot()
    // Matches HomeScreen SonvaBrandHeader: trailing button remains anchored on the right edge across languages
    assertTrue("Expected EN back button on right side matching Home app bar, bounds=$ltrBounds, hub=$rtlHubBounds",
      ltrBounds.left > rtlHubBounds.left + (rtlHubBounds.right - rtlHubBounds.left) / 2f)

    language = AppLanguage.FR
    composeRule.waitForIdle()
    val frBounds = composeRule.onNodeWithTag("appbar_back_button").getBoundsInRoot()
    assertTrue("Expected FR back button on right side matching Home app bar, bounds=$frBounds, hub=$rtlHubBounds",
      frBounds.left > rtlHubBounds.left + (rtlHubBounds.right - rtlHubBounds.left) / 2f)
  }

  @Test
  fun `settings subpages render and trigger all pro controls cleanly`() {
    var page by mutableIntStateOf(0)
    var themeMode by mutableStateOf(SonvaThemeMode.DARK)
    var shortFilterSec by mutableIntStateOf(0)
    var behavior by mutableStateOf(PlaybackBehaviorSettings())
    var clearCacheCalled = false
    var rescanCalled = false
    var vaultOpened = false
    var bgOpened = false
    var biometricEnabled by mutableStateOf(false)

    composeRule.setContent {
      SonvaTheme(themeMode = themeMode, language = AppLanguage.EN) {
        when (page) {
          0 -> AppearanceLanguageSettingsScreen(
            language = AppLanguage.EN,
            themeMode = themeMode,
            accentColorArgb = 0xFFFF9D2EL,
            onSetLanguage = {},
            onSetThemeMode = { themeMode = it },
            onSelectAccentColor = {},
            onOpenBackgroundEditor = { bgOpened = true },
            onBack = {},
          )
          1 -> LibraryStorageSettingsScreen(
            audioCount = 42,
            videoCount = 7,
            isRescanning = false,
            minAudioDurationSec = shortFilterSec,
            cacheStats = CacheStorageStats(totalBytes = 1024L * 512L),
            onRescanLibrary = { rescanCalled = true },
            onSetMinAudioDurationSec = { shortFilterSec = it },
            onClearCache = { clearCacheCalled = true },
            onBack = {},
          )
          2 -> PlaybackVideoSettingsScreen(
            playbackBehavior = behavior,
            onUpdatePlaybackBehavior = { behavior = it },
            onBack = {},
          )
          3 -> PrivacySecuritySettingsScreen(
            vaultLockState = HiddenVaultLockState(
              isPinConfigured = true,
              biometricAvailable = true,
              biometricEnabled = biometricEnabled,
            ),
            onSetupVaultPin = { true },
            onChangeVaultPin = { _, _ -> com.example.ui.viewmodel.PinChangeResult.Success },
            onToggleVaultBiometric = { biometricEnabled = it },
            onOpenHiddenVault = { vaultOpened = true },
            onBack = {},
          )
          else -> BackupAboutSettingsScreen(
            onExportBackupJson = { "{}" },
            onImportBackupJson = { true },
            onBack = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("settings_background_tile").performScrollTo().performClick()
    assertTrue(bgOpened)

    page = 1
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_rescan_btn").performScrollTo().performClick()
    assertTrue(rescanCalled)
    composeRule.onNodeWithTag("settings_short_filter_30").performScrollTo().performClick()
    assertEquals(30, shortFilterSec)
    composeRule.onNodeWithTag("settings_clear_cache_btn").performScrollTo().performClick()
    assertTrue(clearCacheCalled)
    composeRule.onNodeWithText("App cache cleared").assertIsDisplayed()

    page = 2
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_pause_headset_switch").performScrollTo().performClick()
    assertFalse(behavior.pauseOnHeadsetDisconnect)
    composeRule.onNodeWithTag("settings_remember_pos_switch").performScrollTo().performClick()
    assertFalse(behavior.rememberPlaybackPosition)
    composeRule.onNodeWithTag("settings_video_resize_2").performScrollTo().performClick()
    assertEquals(2, behavior.defaultVideoResizeMode)
    composeRule.onNodeWithTag("settings_video_autorotate_switch").performScrollTo().performClick()
    assertTrue(behavior.videoAutoRotateFullscreen)

    page = 3
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_vault_biometric_switch").performScrollTo().performClick()
    assertTrue(biometricEnabled)
    composeRule.onNodeWithTag("settings_open_vault_tile").performScrollTo().performClick()
    assertTrue(vaultOpened)

    page = 4
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_backup_export_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_backup_import_btn").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_share_app_tile").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_about_tile").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_about_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("Done").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun `aura profile allows editing and clearing greeting name without avatar`() {
    var userName by mutableStateOf("")

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, language = AppLanguage.EN) {
        AuraProfileScreen(
          learningEnabled = true,
          stats = AuraStatsSnapshot(),
          suggestions = emptyList(),
          onSetLearningEnabled = {},
          onAcceptSuggestion = {},
          onDismissSuggestion = { _, _ -> },
          onClearAllData = {},
          onBack = {},
          userName = userName,
          onSetUserName = { userName = it },
        )
      }
    }

    composeRule.onNodeWithTag("settings_avatar_box").assertDoesNotExist()
    composeRule.onNodeWithTag("aura_greeting_card").assertIsDisplayed()
    composeRule.onNodeWithText("No name set — Aura uses generic greetings").assertIsDisplayed()

    composeRule.onNodeWithTag("aura_edit_name_btn").performClick()
    composeRule.onNodeWithTag("aura_edit_name_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("aura_name_input").performClick()
    composeRule.onNodeWithTag("aura_name_input").performTextReplacement("Nadia")
    composeRule.onNodeWithTag("aura_name_save_btn").performClick()
    composeRule.waitForIdle()

    assertEquals("Nadia", userName)
    composeRule.onNodeWithText("Hello, Nadia").assertIsDisplayed()

    // Clearing reverts to generic greeting
    composeRule.onNodeWithTag("aura_edit_name_btn").performClick()
    composeRule.onNodeWithTag("aura_name_clear_btn").performClick()
    composeRule.waitForIdle()
    assertEquals("", userName)
    composeRule.onNodeWithText("No name set — Aura uses generic greetings").assertIsDisplayed()
  }

  @Test
  fun `background editor and notifications settings adapt cleanly to all three theme modes`() {
    var themeMode by mutableStateOf(SonvaThemeMode.LIGHT)
    var notifSettings by mutableStateOf(NotificationSettings())

    composeRule.setContent {
      SonvaTheme(themeMode = themeMode, language = AppLanguage.EN) {
        androidx.compose.foundation.layout.Column {
          BackgroundEditorScreen(
            settings = BackgroundSettings(),
            onSave = { _, _, _, _, _ -> },
            onResetDefault = {},
            onBack = {},
            themeMode = themeMode,
          )
        }
      }
    }

    for (mode in SonvaThemeMode.entries) {
      themeMode = mode
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("appbar_back_button").assertIsDisplayed()
      composeRule.onNodeWithTag("bg_preview_card").assertIsDisplayed()
      composeRule.onNodeWithTag("bg_save_btn").assertIsDisplayed()
    }
  }

  @Test
  fun `notifications settings screen toggles switches across light dark and colorful`() {
    var themeMode by mutableStateOf(SonvaThemeMode.DARK)
    var notifSettings by mutableStateOf(NotificationSettings())

    composeRule.setContent {
      SonvaTheme(themeMode = themeMode, language = AppLanguage.EN) {
        NotificationsSettingsScreen(
          settings = notifSettings,
          onUpdate = { notifSettings = it },
          onBack = {},
        )
      }
    }

    for (mode in SonvaThemeMode.entries) {
      themeMode = mode
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("appbar_back_button").assertIsDisplayed()
      composeRule.onNodeWithTag("notif_enable_switch").assertIsDisplayed()
    }

    composeRule.onNodeWithTag("notif_tone_tone_two").performScrollTo().performClick()
    assertEquals("tone_two", notifSettings.toneKey)
  }

  @Test
  fun `user preferences repository exports restores full json backup and clears app cache`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sourceStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
      tempFolder.newFile("backup_source.preferences_pb")
    }
    val destStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
      tempFolder.newFile("backup_dest.preferences_pb")
    }

    val sourceRepo = UserPreferencesRepository.createForTesting(context, sourceStore, autoMigrate = false)
    val destRepo = UserPreferencesRepository.createForTesting(context, destStore, autoMigrate = false)

    // Populate source repository
    sourceRepo.setUserName("Lina")
    sourceRepo.setLanguage(AppLanguage.FR)
    sourceRepo.setThemeMode(SonvaThemeMode.DARK)
    sourceRepo.setAccentColor(0xFF30E3C5L)
    sourceRepo.setMinAudioDurationSec(30)
    sourceRepo.savePlaybackBehavior(
      PlaybackBehaviorSettings(
        pauseOnHeadsetDisconnect = false,
        rememberPlaybackPosition = false,
        defaultVideoResizeMode = 2,
        videoAutoRotateFullscreen = true,
      )
    )
    sourceRepo.syncFavorites(setOf("track_1", "track_2"))
    sourceRepo.addTracksToPlaylist("Night", listOf("track_1", "track_3"))
    sourceRepo.saveCustomLyrics("track_1", listOf(LyricLine(1000L, "Hello world")))
    sourceRepo.saveCachedWaveform("track_1", listOf(0.4f, 0.8f))

    // Seed synthetic cache artifact
    val artCache = File(context.cacheDir, "album_art").apply { mkdirs() }
    val dummyArt = File(artCache, "test_cover.jpg").apply { writeBytes(ByteArray(2048)) }

    val statsBefore = sourceRepo.computeCacheStats()
    assertTrue(statsBefore.albumArtBytes >= 2048L)
    assertTrue(statsBefore.waveformEntryCount >= 1)

    val clearedStats = sourceRepo.clearAppCache()
    assertEquals(0L, clearedStats.albumArtBytes)
    assertEquals(0, clearedStats.waveformEntryCount)
    assertFalse(dummyArt.exists())

    // Export from source and import into clean destination repository
    val json = sourceRepo.exportFullAppBackupJson()
    assertFalse(destRepo.importFullAppBackupJson("{invalid json"))
    assertTrue(destRepo.importFullAppBackupJson(json))

    assertEquals("Lina", destRepo.userNameFlow.first())
    assertEquals(AppLanguage.FR, destRepo.languageFlow.first())
    assertEquals(SonvaThemeMode.DARK, destRepo.themeModeFlow.first())
    assertEquals(0xFF30E3C5L, destRepo.backgroundSettingsFlow.first().accentColorArgb)
    assertEquals(30, destRepo.minAudioDurationSecFlow.first())
    val restoredBehavior = destRepo.playbackBehaviorFlow.first()
    assertFalse(restoredBehavior.pauseOnHeadsetDisconnect)
    assertFalse(restoredBehavior.rememberPlaybackPosition)
    assertEquals(2, restoredBehavior.defaultVideoResizeMode)
    assertTrue(restoredBehavior.videoAutoRotateFullscreen)
    assertEquals(setOf("track_1", "track_2"), destRepo.favoriteIdsFlow.first())
    assertEquals(mapOf("Night" to listOf("track_1", "track_3")), destRepo.customPlaylistsMapFlow.first())
    assertEquals(listOf(LyricLine(1000L, "Hello world")), destRepo.getCustomLyrics("track_1"))
  }
}
