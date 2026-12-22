package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration as WorkConfiguration
import androidx.work.WorkManager
import com.example.data.model.AppLanguage
import com.example.data.model.SonvaThemeMode
import com.example.data.preferences.LegacyFlutterPrefsMigrator
import com.example.data.preferences.UserPreferencesRepository
import com.example.playback.MediaEngineHolder
import com.example.ui.SonvaApp
import com.example.ui.i18n.stringsFor
import com.example.ui.navigation.SettingsRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsReorgNavigationRobolectricTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private var storeJob: Job? = null

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    if (!WorkManager.isInitialized()) {
      WorkManager.initialize(app, WorkConfiguration.Builder().build())
    }
    MediaEngineHolder.resetForTesting()
    UserPreferencesRepository.setInstanceForTesting(null)
    app.getSharedPreferences("media_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    app.getSharedPreferences(LegacyFlutterPrefsMigrator.LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @After
  fun tearDown() {
    runBlocking { storeJob?.cancelAndJoin() }
    UserPreferencesRepository.setInstanceForTesting(null)
    MediaEngineHolder.resetForTesting()
  }

  private fun createIsolatedRepo(fileName: String): UserPreferencesRepository {
    val job = SupervisorJob()
    storeJob = job
    val repo = UserPreferencesRepository.createForTesting(
      appContext = app,
      dataStore = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(job + Dispatchers.IO),
      ) { File(tempFolder.root, fileName) },
      autoMigrate = false,
    )
    runBlocking {
      repo.setWelcomeCompleted("", AppLanguage.EN, 0xFFFF9D2EL)
    }
    UserPreferencesRepository.setInstanceForTesting(repo)
    return repo
  }

  private fun awaitTag(tag: String) {
    composeRule.waitUntil(timeoutMillis = 5000L) {
      composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }
  }

  @Test
  fun `navigation compose routes through all 8 settings entries preserve state across backstack`() {
    val repo = createIsolatedRepo("settings_nav_roundtrip.preferences_pb")

    composeRule.setContent {
      SonvaApp(testStartDestination = SettingsRoute)
    }

    awaitTag("settings_hub_card")
    composeRule.onNodeWithTag("settings_avatar_box").assertDoesNotExist()
    composeRule.onNodeWithTag("settings_profile_tile").assertDoesNotExist()

    // 1. Appearance & Language -> BackgroundEditor -> Back -> Change theme -> Back
    composeRule.onNodeWithTag("settings_entry_appearance").performScrollTo().performClick()
    awaitTag("settings_background_tile")
    composeRule.onNodeWithTag("theme_light").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_background_tile").performScrollTo().performClick()
    awaitTag("bg_preview_card")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_background_tile")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")
    assertEquals(SonvaThemeMode.LIGHT, runBlocking { repo.themeModeFlow.first() })

    // 2. Library & Storage -> select 60s filter -> Back
    composeRule.onNodeWithTag("settings_entry_library").performScrollTo().performClick()
    awaitTag("settings_short_filter_60")
    composeRule.onNodeWithTag("settings_short_filter_60").performScrollTo().performClick()
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")
    assertEquals(60, runBlocking { repo.minAudioDurationSecFlow.first() })

    // 4. Playback & Video -> toggle pause on headset disconnect -> Back
    composeRule.onNodeWithTag("settings_entry_playback").performScrollTo().performClick()
    awaitTag("settings_pause_headset_switch")
    composeRule.onNodeWithTag("settings_pause_headset_switch").performScrollTo().performClick()
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")
    assertFalse(runBlocking { repo.playbackBehaviorFlow.first().pauseOnHeadsetDisconnect })

    // 5. Aura & Personalization -> edit greeting name -> Back
    composeRule.onNodeWithTag("settings_entry_aura").performScrollTo().performClick()
    awaitTag("aura_greeting_card")
    composeRule.onNodeWithTag("aura_edit_name_btn").performClick()
    awaitTag("aura_name_input")
    composeRule.onNodeWithTag("aura_name_input").performTextReplacement("Samira")
    composeRule.onNodeWithTag("aura_name_save_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Hello, Samira").assertIsDisplayed()
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")
    assertEquals("Samira", runBlocking { repo.userNameFlow.first() })

    // 6. Notifications -> Back
    composeRule.onNodeWithTag("settings_entry_notifications").performScrollTo().performClick()
    awaitTag("notif_enable_switch")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")

    // 7. Privacy & Security -> Hidden Vault -> Back -> Back
    composeRule.onNodeWithTag("settings_entry_privacy").performScrollTo().performClick()
    awaitTag("settings_open_vault_tile")
    composeRule.onNodeWithTag("settings_open_vault_tile").performScrollTo().performClick()
    awaitTag("appbar_back_button")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_open_vault_tile")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")

    // 8. Backup & About -> Back
    composeRule.onNodeWithTag("settings_entry_backup_about").performScrollTo().performClick()
    awaitTag("settings_backup_export_btn")
    composeRule.onNodeWithTag("appbar_back_button").performClick()
    awaitTag("settings_hub_card")

    // 3. Audio & Sound Effects -> SonvaAudioScreen
    composeRule.onNodeWithTag("settings_entry_audio").performScrollTo().performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun `all 8 settings entries and aura greeting strings are localized across AR EN and FR`() {
    AppLanguage.entries.forEach { lang ->
      val p = stringsFor(lang).pro
      assertTrue(p.settingsEntryAppearanceTitle.isNotBlank())
      assertTrue(p.settingsEntryAppearanceSubtitle.isNotBlank())
      assertTrue(p.settingsEntryLibraryTitle.isNotBlank())
      assertTrue(p.settingsEntryAudioTitle.isNotBlank())
      assertTrue(p.settingsEntryPlaybackTitle.isNotBlank())
      assertTrue(p.settingsEntryPlaybackSubtitle.isNotBlank())
      assertTrue(p.settingsEntryAuraTitle.isNotBlank())
      assertTrue(p.settingsEntryAuraSubtitle.isNotBlank())
      assertTrue(p.settingsEntryNotificationsSubtitle.isNotBlank())
      assertTrue(p.settingsEntryPrivacyTitle.isNotBlank())
      assertTrue(p.settingsEntryBackupAboutTitle.isNotBlank())
      assertTrue(p.settingsEntryBackupAboutSubtitle.isNotBlank())
      assertTrue(p.auraGreetingCardTitle.isNotBlank())
      assertTrue(p.auraGreetingNamedFmt.contains("%s"))
      assertTrue(p.auraGreetingGenericSubtitle.isNotBlank())
      assertTrue(p.auraGreetingClearAction.isNotBlank())
    }
  }
}
