package com.example

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.aura.AuraDatabase
import com.example.data.aura.AuraEventEntity
import com.example.data.aura.AuraEventTypes
import com.example.data.aura.AuraFeedbackEntity
import com.example.data.aura.AuraHabitStateEntity
import com.example.data.aura.AuraRepository
import com.example.data.aura.AuraSessionEntity
import com.example.data.backup.AuraBackupData
import com.example.data.backup.BackupRestoreScope
import com.example.data.backup.SonvaUnifiedBackup
import com.example.data.backup.UnifiedBackupError
import com.example.data.backup.UnifiedBackupException
import com.example.data.backup.UnifiedBackupFormat
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundSettings
import com.example.data.model.CacheStorageStats
import com.example.data.model.LyricLine
import com.example.data.model.NotificationSettings
import com.example.data.model.NotificationToneOption
import com.example.data.model.PlaybackBehaviorSettings
import com.example.data.model.SonvaThemeMode
import com.example.data.pegel.PegelSessionPolicy
import com.example.data.pegel.PegelSettings
import com.example.data.pegel.PegelSettingsStore
import com.example.data.pegel.SonvaPegelDatabase
import com.example.data.pegel.SonvaPegelRepository
import com.example.data.preferences.UserPrefKeys
import com.example.data.preferences.UserPreferencesRepository
import com.example.playback.pegel.SoundState
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.BackgroundEditorScreen
import com.example.ui.screens.LibraryStorageSettingsScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.theme.SonvaTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsReliabilityAndUnifiedBackupTest {

  @get:Rule
  val composeRule = createComposeRule()

  private class TestEnv(val context: Context) {
    val suffix = UUID.randomUUID().toString()
    val dsFile = File(context.cacheDir, "test_prefs_$suffix.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(produceFile = { dsFile })
    val prefsRepo = UserPreferencesRepository.createForTesting(context, dataStore)
    val auraDb = Room.inMemoryDatabaseBuilder(context, AuraDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val auraRepo = AuraRepository(
      db = auraDb,
      prefs = prefsRepo,
      dispatcher = UnconfinedTestDispatcher(),
    )
    val pegelDb = Room.inMemoryDatabaseBuilder(context, SonvaPegelDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val pegelStore = PegelSettingsStore(dataStore)
    val pegelRepo = SonvaPegelRepository(pegelDb, pegelStore)

    fun close() {
      auraDb.close()
      pegelDb.close()
      dsFile.delete()
    }
  }

  private fun createEnv(): TestEnv {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    return TestEnv(ctx)
  }

  private fun sampleAuraData(tag: String): AuraBackupData = AuraBackupData(
    learningEnabled = tag == "src",
    dismissedSuggestions = listOf("hint_$tag"),
    firstUseTimestampMs = if (tag == "src") 1700000000000L else 1710000000000L,
    events = listOf(
      AuraEventEntity(
        eventType = AuraEventTypes.TRACK_SESSION,
        mediaId = "track_$tag",
        artist = "Artist $tag",
        title = "Song $tag",
        reasonOrDetail = "completed",
        listenedMs = 120_000L,
        durationMs = 180_000L,
        completionRatio = 0.67f,
        timestampMs = 1700000100000L,
        hourOfDay = 20,
        dayOfWeek = 5,
        isWeekend = false,
      )
    ),
    sessions = listOf(
      AuraSessionEntity(
        startedAtMs = 1700000000000L,
        endedAtMs = 1700000600000L,
        totalListenedMs = 600_000L,
        tracksPlayed = 3,
        tracksCompleted = 2,
        tracksSkipped = 1,
        hourOfDay = 20,
        isWeekend = false,
      )
    ),
    feedback = listOf(
      AuraFeedbackEntity(
        suggestionKey = "sug_$tag",
        suggestionKind = "DOMAIN_HINT",
        outcome = "ACCEPTED",
        timestampMs = 1700000200000L,
      )
    ),
    habitStates = listOf(
      AuraHabitStateEntity(
        domain = "TIME_OF_DAY",
        habitKey = "night_$tag",
        longTermScore = 0.8f,
        recentScore = 0.9f,
        sampleCount = 4,
        lastUpdatedMs = 1700000300000L,
        metadata = "meta_$tag",
      )
    ),
  )

  @Test
  fun `1 and 2 - unified backup creates single json with three independent versioned sections`() = runTest {
    val env = createEnv()
    try {
      env.prefsRepo.setUserName("Omar")
      env.prefsRepo.setLanguage(AppLanguage.AR)
      env.prefsRepo.setThemeMode(SonvaThemeMode.SYSTEM)
      env.prefsRepo.syncFavorites(setOf("t1", "t2"))
      env.prefsRepo.addTracksToPlaylist("FavoritesMix", listOf("t1"))
      env.prefsRepo.saveCustomLyrics("t1", listOf(LyricLine(500L, "Salam")))
      env.auraRepo.restoreBackupData(sampleAuraData("src"))
      env.pegelRepo.createProfile("Studio", SoundState(eqOn = true, gainsDb = List(10) { 2f }))
      env.pegelRepo.store.writeSettings(
        PegelSettings(
          enabled = true,
          sessionPolicy = PegelSessionPolicy.PLAYERS_ONLY,
          showReverb = true,
          showBalance = true,
          masterVolumePercent = 135,
        )
      )

      val encoded = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = env.prefsRepo.exportGeneralBackupSectionJson(),
        auraData = env.auraRepo.exportBackupData(),
        resonanceJsonString = env.pegelRepo.backupText(),
      )

      val root = JSONObject(encoded)
      assertEquals("Sonva", root.getString("app"))
      assertEquals(2, root.getInt("schemaVersion"))
      assertEquals("unified", root.getString("format"))

      val sections = root.getJSONObject("sections")
      assertTrue(sections.has("general"))
      assertTrue(sections.has("aura"))
      assertTrue(sections.has("resonance"))

      assertEquals(1, sections.getJSONObject("general").getInt("schemaVersion"))
      assertEquals(1, sections.getJSONObject("aura").getInt("schemaVersion"))
      assertEquals(1, sections.getJSONObject("resonance").getInt("schemaVersion"))

      assertEquals("Omar", sections.getJSONObject("general").getJSONObject("data").getString("userName"))
      assertEquals(1, sections.getJSONObject("aura").getJSONObject("data").getJSONArray("events").length())
      assertEquals("pegel", sections.getJSONObject("resonance").getJSONObject("data").getString("app"))
    } finally {
      env.close()
    }
  }

  @Test
  fun `3 - full restore restores general aura and resonance completely`() = runTest {
    val src = createEnv()
    val dst = createEnv()
    try {
      src.prefsRepo.setUserName("Sara")
      src.prefsRepo.setLanguage(AppLanguage.FR)
      src.prefsRepo.setThemeMode(SonvaThemeMode.COLORFUL)
      src.prefsRepo.setMinAudioDurationSec(30)
      src.prefsRepo.syncFavorites(setOf("a1", "a2"))
      src.prefsRepo.addTracksToPlaylist("Road", listOf("a1", "a3"))
      src.prefsRepo.saveCustomLyrics("a1", listOf(LyricLine(1200L, "Bonjour")))
      src.prefsRepo.savePlaybackBehavior(
        PlaybackBehaviorSettings(
          pauseOnHeadsetDisconnect = false,
          rememberPlaybackPosition = true,
          defaultVideoResizeMode = 1,
          videoAutoRotateFullscreen = true,
        )
      )
      src.auraRepo.restoreBackupData(sampleAuraData("src"))
      src.pegelRepo.createProfile("Warm", SoundState(eqOn = true, gainsDb = List(10) { 3f }))
      src.pegelRepo.createCustomPreset("MyPreset", List(10) { -1f })
      src.pegelRepo.store.writeSettings(
        PegelSettings(
          enabled = true,
          sessionPolicy = PegelSessionPolicy.AUTO,
          showBalance = true,
          masterVolumePercent = 120,
        )
      )

      val json = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = src.prefsRepo.exportGeneralBackupSectionJson(),
        auraData = src.auraRepo.exportBackupData(),
        resonanceJsonString = src.pegelRepo.backupText(),
      )

      // Seed different data in destination
      dst.prefsRepo.setUserName("OldUser")
      dst.prefsRepo.addTracksToPlaylist("StalePlaylist", listOf("old1"))

      val parsed = SonvaUnifiedBackup.decodeUnifiedBackupJson(json).getOrThrow()
      val outcome = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.FULL_APP,
        parsed = parsed,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { data -> dst.prefsRepo.applyGeneralBackupSection(data, replacePlaylists = true, replaceLyrics = true) },
        rollbackGeneral = { dst.prefsRepo.restoreGeneralFromRollback(it) },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { dst.auraRepo.restoreBackupData(it) },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { dst.pegelRepo.importAll(it) },
        rollbackResonance = { dst.pegelRepo.restoreRollbackSnapshot(it) },
      )

      assertTrue(outcome.success)
      assertEquals(listOf("general", "aura", "resonance"), outcome.restoredSections)

      // Verify General
      assertEquals("Sara", dst.prefsRepo.userNameFlow.first())
      assertEquals(AppLanguage.FR, dst.prefsRepo.languageFlow.first())
      assertEquals(SonvaThemeMode.COLORFUL, dst.prefsRepo.themeModeFlow.first())
      assertEquals(30, dst.prefsRepo.minAudioDurationSecFlow.first())
      assertEquals(setOf("a1", "a2"), dst.prefsRepo.favoriteIdsFlow.first())
      assertEquals(mapOf("Road" to listOf("a1", "a3")), dst.prefsRepo.customPlaylistsMapFlow.first())
      assertEquals(listOf(LyricLine(1200L, "Bonjour")), dst.prefsRepo.getCustomLyrics("a1"))

      // Verify Aura
      val dstAura = dst.auraRepo.exportBackupData()
      assertEquals(true, dstAura.learningEnabled)
      assertEquals(listOf("hint_src"), dstAura.dismissedSuggestions)
      assertEquals(1700000000000L, dstAura.firstUseTimestampMs)
      assertEquals("track_src", dstAura.events.single().mediaId)
      assertEquals(1, dstAura.sessions.size)
      assertEquals(1, dstAura.feedback.size)
      assertEquals("night_src", dstAura.habitStates.single().habitKey)

      // Verify Resonance
      val profiles = dst.pegelRepo.profilesFlow.first()
      val presets = dst.pegelRepo.customPresetsFlow.first()
      val pegelSettings = dst.pegelRepo.store.readSnapshot().settings
      assertEquals(listOf("Warm"), profiles.map { it.name })
      assertEquals(listOf("MyPreset"), presets.map { it.name })
      assertEquals(PegelSessionPolicy.AUTO, pegelSettings.sessionPolicy)
      assertEquals(120, pegelSettings.masterVolumePercent)
    } finally {
      src.close()
      dst.close()
    }
  }

  @Test
  fun `4 and 5 - aura only restore updates aura without touching general or resonance`() = runTest {
    val src = createEnv()
    val dst = createEnv()
    try {
      src.prefsRepo.setUserName("SourceUser")
      src.prefsRepo.setLanguage(AppLanguage.FR)
      src.auraRepo.restoreBackupData(sampleAuraData("src"))
      src.pegelRepo.createProfile("SourceProfile", SoundState(eqOn = true, gainsDb = List(10) { 4f }))

      val json = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = src.prefsRepo.exportGeneralBackupSectionJson(),
        auraData = src.auraRepo.exportBackupData(),
        resonanceJsonString = src.pegelRepo.backupText(),
      )

      // Set distinct destination state
      dst.prefsRepo.setUserName("DestUser")
      dst.prefsRepo.setLanguage(AppLanguage.EN)
      dst.prefsRepo.syncFavorites(setOf("dest_fav"))
      dst.auraRepo.restoreBackupData(sampleAuraData("dst"))
      dst.pegelRepo.createProfile("DestProfile", SoundState(eqOn = false, gainsDb = List(10) { -2f }))
      dst.pegelRepo.store.writeSettings(PegelSettings(masterVolumePercent = 88))

      val parsed = SonvaUnifiedBackup.decodeUnifiedBackupJson(json).getOrThrow()
      val outcome = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.AURA_ONLY,
        parsed = parsed,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { error("Must NOT touch general during AURA_ONLY restore!") },
        rollbackGeneral = { },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { dst.auraRepo.restoreBackupData(it) },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { error("Must NOT touch resonance during AURA_ONLY restore!") },
        rollbackResonance = { },
      )

      assertTrue(outcome.success)
      assertEquals(listOf("aura"), outcome.restoredSections)

      // Aura updated
      val dstAura = dst.auraRepo.exportBackupData()
      assertEquals(true, dstAura.learningEnabled)
      assertEquals(listOf("hint_src"), dstAura.dismissedSuggestions)
      assertEquals("track_src", dstAura.events.single().mediaId)

      // General completely untouched
      assertEquals("DestUser", dst.prefsRepo.userNameFlow.first())
      assertEquals(AppLanguage.EN, dst.prefsRepo.languageFlow.first())
      assertEquals(setOf("dest_fav"), dst.prefsRepo.favoriteIdsFlow.first())

      // Resonance completely untouched
      assertEquals(listOf("DestProfile"), dst.pegelRepo.profilesFlow.first().map { it.name })
      assertEquals(88, dst.pegelRepo.store.readSnapshot().settings.masterVolumePercent)
    } finally {
      src.close()
      dst.close()
    }
  }

  @Test
  fun `6 - hidden vault keys cache keys and sensitive aura rows are excluded from backup`() = runTest {
    val env = createEnv()
    try {
      env.dataStore.edit { p ->
        p[UserPrefKeys.HIDDEN_VAULT_PIN_ENVELOPE] = "SECRET_PIN_HASH"
        p[UserPrefKeys.HIDDEN_VAULT_BIOMETRIC_ENABLED] = true
        p[UserPrefKeys.HIDDEN_VAULT_LOCKOUT_JSON] = "{\"fails\":3}"
        p[UserPrefKeys.HIDDEN_VIDEO_VIEW_MODE] = "GRID"
        p[UserPrefKeys.VIDEO_IDENTITY_RECORDS_JSON] = "[{\"id\":\"secret\"}]"
        p[UserPrefKeys.VIDEO_PLAYBACK_POSITIONS_JSON] = "{\"v1\":999}"
        p[stringPreferencesKey("waveform_peaks_abc")] = "[0.1,0.2]"
        p[booleanPreferencesKey("hidden_custom_flag")] = true
      }

      // Insert a normal event and a hidden/private event directly in Room
      env.auraDb.eventDao().insert(
        AuraEventEntity(
          eventType = AuraEventTypes.TRACK_SESSION,
          mediaId = "normal_song",
          title = "Morning Jazz",
          timestampMs = 1000L,
          hourOfDay = 9,
          dayOfWeek = 1,
          isWeekend = false,
        )
      )
      env.auraDb.eventDao().insert(
        AuraEventEntity(
          eventType = AuraEventTypes.VIDEO_SESSION,
          mediaId = "hidden_video_99",
          title = "Vault Clip",
          reasonOrDetail = "opened from private vault",
          timestampMs = 2000L,
          hourOfDay = 23,
          dayOfWeek = 2,
          isWeekend = false,
        )
      )

      val encoded = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = env.prefsRepo.exportGeneralBackupSectionJson(),
        auraData = env.auraRepo.exportBackupData(),
        resonanceJsonString = env.pegelRepo.backupText(),
      )

      assertFalse(encoded.contains("SECRET_PIN_HASH"))
      assertFalse(encoded.contains("hidden_vault"))
      assertFalse(encoded.contains("hidden_video_99"))
      assertFalse(encoded.contains("Vault Clip"))
      assertFalse(encoded.contains("waveform_peaks_"))
      assertFalse(encoded.contains("video_identity_records"))
      assertTrue(encoded.contains("normal_song"))
    } finally {
      env.close()
    }
  }

  @Test
  fun `7 - corrupted empty wrong-identity and missing-section backups are rejected`() = runTest {
    val env = createEnv()
    try {
      assertTrue(SonvaUnifiedBackup.decodeUnifiedBackupJson("").isFailure)
      assertTrue(SonvaUnifiedBackup.decodeUnifiedBackupJson("{broken").isFailure)
      assertTrue(
        SonvaUnifiedBackup.decodeUnifiedBackupJson("""{"app":"OtherApp","schemaVersion":1}""").isFailure
      )
      assertTrue(
        SonvaUnifiedBackup.decodeUnifiedBackupJson("""{"app":"Sonva","schemaVersion":2,"sections":{"general":{"schemaVersion":1,"data":{}}}}""").isFailure
      )
      // Wrong nested type in general
      val badGeneral = """{"app":"Sonva","schemaVersion":1,"favoriteIds":"not-an-array"}"""
      assertTrue(SonvaUnifiedBackup.decodeUnifiedBackupJson(badGeneral).isFailure)
      assertFalse(env.prefsRepo.importFullAppBackupJson(badGeneral))

      // Corrupted resonance section
      val badResonance = JSONObject().apply {
        put("app", "Sonva")
        put("schemaVersion", 2)
        put("sections", JSONObject().apply {
          put("general", JSONObject().apply { put("schemaVersion", 1); put("data", JSONObject()) })
          put("aura", JSONObject().apply {
            put("schemaVersion", 1)
            put("data", SonvaUnifiedBackup.encodeAuraSectionData(AuraBackupData()))
          })
          put("resonance", JSONObject().apply {
            put("schemaVersion", 1)
            put("data", JSONObject().apply { put("app", "wrong") })
          })
        })
      }.toString()
      assertTrue(SonvaUnifiedBackup.decodeUnifiedBackupJson(badResonance).isFailure)
    } finally {
      env.close()
    }
  }

  @Test
  fun `8 - future schema version and future section version are rejected`() {
    val futureRoot = """{"app":"Sonva","schemaVersion":99,"sections":{}}"""
    val rootErr = (SonvaUnifiedBackup.decodeUnifiedBackupJson(futureRoot).exceptionOrNull() as? UnifiedBackupException)?.error
    assertTrue(rootErr is UnifiedBackupError.UnsupportedSchemaVersion)

    val futureSection = JSONObject().apply {
      put("app", "Sonva")
      put("schemaVersion", 2)
      put("sections", JSONObject().apply {
        put("general", JSONObject().apply { put("schemaVersion", 5); put("data", JSONObject()) })
        put("aura", JSONObject().apply {
          put("schemaVersion", 1)
          put("data", SonvaUnifiedBackup.encodeAuraSectionData(AuraBackupData()))
        })
        put("resonance", JSONObject().apply {
          put("schemaVersion", 1)
          put("data", JSONObject().apply {
            put("app", "pegel")
            put("format", 1)
            put("kind", "backup")
          })
        })
      })
    }.toString()
    val secErr = (SonvaUnifiedBackup.decodeUnifiedBackupJson(futureSection).exceptionOrNull() as? UnifiedBackupException)?.error
    assertTrue(secErr is UnifiedBackupError.UnsupportedSectionVersion)
  }

  @Test
  fun `9 - restore rolls back general and aura on failure and rejects aura-only on legacy v1`() = runTest {
    val src = createEnv()
    val dst = createEnv()
    try {
      src.prefsRepo.setUserName("NewName")
      src.auraRepo.restoreBackupData(sampleAuraData("src"))
      val v2Json = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = src.prefsRepo.exportGeneralBackupSectionJson(),
        auraData = src.auraRepo.exportBackupData(),
        resonanceJsonString = src.pegelRepo.backupText(),
      )

      dst.prefsRepo.setUserName("OriginalName")
      dst.auraRepo.restoreBackupData(sampleAuraData("dst"))

      val parsedV2 = SonvaUnifiedBackup.decodeUnifiedBackupJson(v2Json).getOrThrow()
      val failedOutcome = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.FULL_APP,
        parsed = parsedV2,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { dst.prefsRepo.applyGeneralBackupSection(it) },
        rollbackGeneral = { dst.prefsRepo.restoreGeneralFromRollback(it) },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { dst.auraRepo.restoreBackupData(it) },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { throw RuntimeException("Simulated Resonance write failure") },
        rollbackResonance = { dst.pegelRepo.restoreRollbackSnapshot(it) },
      )

      assertFalse(failedOutcome.success)
      assertTrue(failedOutcome.error is UnifiedBackupError.RestoreRolledBack)
      assertEquals("OriginalName", dst.prefsRepo.userNameFlow.first())
      assertEquals("track_dst", dst.auraRepo.exportBackupData().events.single().mediaId)

      // Legacy v1 allows FULL_APP (general only) and rejects AURA_ONLY
      val legacyJson = src.prefsRepo.exportFullAppBackupJson()
      val parsedLegacy = SonvaUnifiedBackup.decodeUnifiedBackupJson(legacyJson).getOrThrow()
      assertEquals(UnifiedBackupFormat.LEGACY_GENERAL_V1, parsedLegacy.format)
      assertFalse(parsedLegacy.hasAuraSection)

      val auraOnLegacy = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.AURA_ONLY,
        parsed = parsedLegacy,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { true },
        rollbackGeneral = { },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { },
        rollbackAura = { },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { },
        rollbackResonance = { },
      )
      assertFalse(auraOnLegacy.success)
      assertEquals(UnifiedBackupError.AuraSectionNotAvailable, auraOnLegacy.error)

      // Background save with invalid URI returns false (never silent success)
      val invalidSaved = dst.prefsRepo.saveBackgroundSettingsWithResult(
        pickedImageUri = Uri.parse("content://invalid.sonva.test/missing.jpg"),
        keepExistingImage = false,
        opacity = 0.5f,
        blur = 5f,
        accentColorArgb = 0xFFFF9D2EL,
      )
      assertFalse(invalidSaved)
    } finally {
      src.close()
      dst.close()
    }
  }

  @Test
  fun `10 - library rescan cache clear and background save await completion before reporting success`() {
    val strings = stringsFor(AppLanguage.EN)
    val rescanDeferred = CompletableDeferred<Boolean>()
    val cacheDeferred = CompletableDeferred<Boolean>()
    var showBg by mutableStateOf(false)
    val bgSaveDeferred = CompletableDeferred<Boolean>()
    var bgBackCalled = false

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, language = AppLanguage.EN) {
        if (!showBg) {
          LibraryStorageSettingsScreen(
            audioCount = 10,
            videoCount = 2,
            isRescanning = false,
            minAudioDurationSec = 0,
            cacheStats = CacheStorageStats(totalBytes = 1024L, albumArtBytes = 1024L),
            onRescanLibrary = {},
            onSetMinAudioDurationSec = {},
            onClearCache = {},
            onBack = {},
            onRescanLibraryAwait = { rescanDeferred.await() },
            onClearCacheAwait = { cacheDeferred.await() },
          )
        } else {
          BackgroundEditorScreen(
            settings = BackgroundSettings(),
            onSave = { _, _, _, _, _ -> },
            onResetDefault = {},
            onBack = { bgBackCalled = true },
            onSaveAwait = { _, _, _, _, _ -> bgSaveDeferred.await() },
          )
        }
      }
    }

    // Rescan must NOT show success before await completes
    composeRule.onNodeWithTag("settings_rescan_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(strings.pro.settingsRescanSuccess).assertDoesNotExist()
    rescanDeferred.complete(false)
    composeRule.waitForIdle()
    composeRule.onNodeWithText(strings.settingsRescanFailedMsg).assertIsDisplayed()

    // Clear cache must NOT show success before await completes
    composeRule.onNodeWithTag("settings_clear_cache_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(strings.pro.settingsCacheClearedMsg).assertDoesNotExist()
    cacheDeferred.complete(true)
    composeRule.waitForIdle()
    composeRule.onNodeWithText(strings.pro.settingsCacheClearedMsg).assertIsDisplayed()

    // Background save must NOT call onBack() before await completes, and stays open on failure
    showBg = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("bg_save_btn").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse(bgBackCalled)
    bgSaveDeferred.complete(false)
    composeRule.waitForIdle()
    assertFalse(bgBackCalled)
    composeRule.onNodeWithText(strings.backgroundSaveFailedMsg).assertIsDisplayed()
  }

  @Test
  fun `11 - echo notifications and sound toggles disable and re-enable tone cards and previews`() {
    var settings by mutableStateOf(
      NotificationSettings(
        enabled = true,
        soundEnabled = true,
        toneKey = NotificationToneOption.TONE_ONE.key,
      )
    )

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.DARK, language = AppLanguage.EN) {
        NotificationsSettingsScreen(
          settings = settings,
          onUpdate = { settings = it },
          onBack = {},
        )
      }
    }

    val toneKey = NotificationToneOption.TONE_ONE.key
    val otherKey = NotificationToneOption.TONE_TWO.key

    // Enabled + sound ON -> controls active
    composeRule.onNodeWithTag("notif_tone_$toneKey").assertIsEnabled()
    composeRule.onNodeWithTag("notif_preview_$toneKey").assertIsEnabled()

    // Sound OFF -> tone cards & preview disabled, hint visible
    composeRule.onNodeWithTag("notif_sound_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse(settings.soundEnabled)
    composeRule.onNodeWithTag("notif_tone_disabled_hint").assertIsDisplayed()
    composeRule.onNodeWithTag("notif_tone_$otherKey").assertIsNotEnabled()
    composeRule.onNodeWithTag("notif_preview_$otherKey").assertIsNotEnabled()

    // Re-enable sound -> controls immediately active again
    composeRule.onNodeWithTag("notif_sound_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(settings.soundEnabled)
    composeRule.onNodeWithTag("notif_tone_$otherKey").assertIsEnabled()
    composeRule.onNodeWithTag("notif_preview_$otherKey").assertIsEnabled()

    // Master notifications OFF -> sound switch, tone cards, and previews disabled
    composeRule.onNodeWithTag("notif_enable_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertFalse(settings.enabled)
    composeRule.onNodeWithTag("notif_sound_switch").assertIsNotEnabled()
    composeRule.onNodeWithTag("notif_tone_$toneKey").assertIsNotEnabled()
    composeRule.onNodeWithTag("notif_preview_$toneKey").assertIsNotEnabled()
    assertNotNull(settings.toneKey)
  }

  @Test
  fun `12 - partial general failure cleans up newly written background and artwork files`() = runTest {
    val env = createEnv()
    val bgDir = File(env.context.filesDir, "sonva_backgrounds").apply { mkdirs() }
    val artDir = File(env.context.filesDir, "custom_album_art").apply { mkdirs() }
    val beforeBg = bgDir.listFiles()?.map { it.name }?.toSet().orEmpty()
    val beforeArt = artDir.listFiles()?.map { it.name }?.toSet().orEmpty()
    try {
      env.prefsRepo.setUserName("KeepMe")
      val validBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4)
      val validB64 = Base64.encodeToString(validBytes, Base64.NO_WRAP)

      val badGeneral = JSONObject().apply {
        put("userName", "ShouldNotApply")
        put("customBackgroundImageBase64", validB64)
        put("trackMetadataOverrides", JSONObject().apply {
          put("track_ok", JSONObject().apply {
            put("title", "Good Track")
            put("albumArtBase64", validB64)
            put("updatedAtMs", 100L)
          })
          put("track_bad", JSONObject().apply {
            put("title", "Bad Art")
            put("albumArtBase64", "!!!NOT_VALID_BASE64!!!")
            put("updatedAtMs", 200L)
          })
        })
      }

      val snap = env.prefsRepo.snapshotGeneralForRollback()
      val applied = env.prefsRepo.applyGeneralBackupSection(badGeneral, rollbackTarget = snap)
      assertFalse(applied)
      assertTrue(snap.createdFilesDuringRestore.isEmpty())

      val afterBg = bgDir.listFiles()?.map { it.name }?.toSet().orEmpty()
      val afterArt = artDir.listFiles()?.map { it.name }?.toSet().orEmpty()
      assertEquals(beforeBg, afterBg)
      assertEquals(beforeArt, afterArt)
      assertEquals("KeepMe", env.prefsRepo.userNameFlow.first())
    } finally {
      env.close()
    }
  }

  @Test
  fun `13 - rollback restores original background and artwork bytes and deletes new files on downstream failure`() = runTest {
    val src = createEnv()
    val dst = createEnv()
    val bgDir = File(dst.context.filesDir, "sonva_backgrounds").apply { mkdirs() }
    val artDir = File(dst.context.filesDir, "custom_album_art").apply { mkdirs() }
    val origBgBytes = byteArrayOf(10, 20, 30, 40, 50)
    val origArtBytes = byteArrayOf(11, 22, 33, 44, 55)
    val newBgBytes = byteArrayOf(90, 80, 70, 60, 50, 40)
    val newArtBytes = byteArrayOf(91, 81, 71, 61, 51, 41)
    val origBgFile = File(bgDir, "orig_bg_${UUID.randomUUID()}.jpg").apply { writeBytes(origBgBytes) }
    val origArtFile = File(artDir, "orig_art_${UUID.randomUUID()}.jpg").apply { writeBytes(origArtBytes) }
    val beforeBg = bgDir.listFiles()?.map { it.name }?.toSet().orEmpty()
    val beforeArt = artDir.listFiles()?.map { it.name }?.toSet().orEmpty()
    try {
      // Seed destination with original files + prefs
      dst.prefsRepo.setUserName("OrigUser")
      dst.prefsRepo.syncFavorites(setOf("orig_fav"))
      dst.prefsRepo.addTracksToPlaylist("OrigList", listOf("orig_track"))
      dst.dataStore.edit { p ->
        p[UserPrefKeys.BACKGROUND_IMAGE_PATH] = origBgFile.absolutePath
        p[UserPrefKeys.TRACK_METADATA_OVERRIDES_JSON] =
          """{"t_orig":{"title":"Orig Title","albumArtUri":"${Uri.fromFile(origArtFile)}","updatedAtMs":1000}}"""
      }
      dst.auraRepo.restoreBackupData(sampleAuraData("dst"))

      // Build valid v2 backup with new bg + artwork bytes
      val srcGeneral = src.prefsRepo.exportGeneralBackupSectionJson().apply {
        put("userName", "NewUser")
        put("favoriteIds", JSONArray(listOf("new_fav")))
        put("customPlaylists", JSONObject().apply { put("NewList", JSONArray(listOf("new_track"))) })
        put("customBackgroundImageBase64", Base64.encodeToString(newBgBytes, Base64.NO_WRAP))
        put("trackMetadataOverrides", JSONObject().apply {
          put("t_new", JSONObject().apply {
            put("title", "New Title")
            put("albumArtBase64", Base64.encodeToString(newArtBytes, Base64.NO_WRAP))
            put("updatedAtMs", 2000L)
          })
        })
      }
      src.auraRepo.restoreBackupData(sampleAuraData("src"))
      val v2Json = SonvaUnifiedBackup.encodeUnifiedBackupJson(
        generalData = srcGeneral,
        auraData = src.auraRepo.exportBackupData(),
        resonanceJsonString = src.pegelRepo.backupText(),
      )
      val parsed = SonvaUnifiedBackup.decodeUnifiedBackupJson(v2Json).getOrThrow()

      var createdDuringApply: List<File> = emptyList()
      val outcome = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.FULL_APP,
        parsed = parsed,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { data ->
          // Verify snapshot reference works by capturing created files via outer holder
          false
        },
        rollbackGeneral = { dst.prefsRepo.restoreGeneralFromRollback(it) },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { dst.auraRepo.restoreBackupData(it) },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { throw RuntimeException("fail") },
        rollbackResonance = { dst.pegelRepo.restoreRollbackSnapshot(it) },
      )
      assertFalse(outcome.success)

      // Now run with the exact rollback snapshot passed into applyGeneral (same as ViewModel)
      val snapHolder = arrayOfNulls<UserPreferencesRepository.GeneralRollbackSnapshot>(1)
      val outcome2 = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.FULL_APP,
        parsed = parsed,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback().also { snapHolder[0] = it } },
        applyGeneral = { data ->
          val ok = dst.prefsRepo.applyGeneralBackupSection(
            rawSection = data,
            rollbackTarget = snapHolder[0],
            replacePlaylists = true,
            replaceLyrics = true,
          )
          createdDuringApply = snapHolder[0]?.createdFilesDuringRestore?.toList().orEmpty()
          ok
        },
        rollbackGeneral = { dst.prefsRepo.restoreGeneralFromRollback(it) },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { dst.auraRepo.restoreBackupData(it) },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = {
          // Simulate corruption/deletion of original owned files before throwing
          origBgFile.delete()
          origArtFile.writeBytes(byteArrayOf(1, 2, 3))
          throw RuntimeException("Simulated mid-Resonance failure")
        },
        rollbackResonance = { dst.pegelRepo.restoreRollbackSnapshot(it) },
      )

      assertFalse(outcome2.success)
      assertEquals(UnifiedBackupError.RestoreRolledBack("resonance", "Simulated mid-Resonance failure"), outcome2.error)
      assertEquals(2, createdDuringApply.size)
      createdDuringApply.forEach { assertFalse("Created file should be deleted: ${it.name}", it.exists()) }

      assertTrue(origBgFile.exists())
      assertTrue(origBgFile.readBytes().contentEquals(origBgBytes))
      assertTrue(origArtFile.exists())
      assertTrue(origArtFile.readBytes().contentEquals(origArtBytes))

      assertEquals(beforeBg, bgDir.listFiles()?.map { it.name }?.toSet().orEmpty())
      assertEquals(beforeArt, artDir.listFiles()?.map { it.name }?.toSet().orEmpty())
      assertEquals("OrigUser", dst.prefsRepo.userNameFlow.first())
      assertEquals(setOf("orig_fav"), dst.prefsRepo.favoriteIdsFlow.first())
      assertEquals(mapOf("OrigList" to listOf("orig_track")), dst.prefsRepo.customPlaylistsMapFlow.first())
      assertEquals(origBgFile.absolutePath, dst.dataStore.data.first()[UserPrefKeys.BACKGROUND_IMAGE_PATH])
      assertEquals("track_dst", dst.auraRepo.exportBackupData().events.single().mediaId)
    } finally {
      origBgFile.delete()
      origArtFile.delete()
      src.close()
      dst.close()
    }
  }

  @Test
  fun `14 - strict validation rejects invalid aura profileId non-string arrays and corrupt verseTrackPreferences`() = runTest {
    val env = createEnv()
    try {
      // Invalid profileId in Aura event
      val badAuraJson = JSONObject().apply {
        put("app", "Sonva")
        put("schemaVersion", 2)
        put("sections", JSONObject().apply {
          put("general", JSONObject().apply { put("schemaVersion", 1); put("data", JSONObject()) })
          put("aura", JSONObject().apply {
            put("schemaVersion", 1)
            put("data", SonvaUnifiedBackup.encodeAuraSectionData(sampleAuraData("src")).apply {
              getJSONArray("events").getJSONObject(0).put("profileId", "not_a_number")
            })
          })
          put("resonance", JSONObject().apply {
            put("schemaVersion", 1)
            put("data", JSONObject(env.pegelRepo.backupText()))
          })
        })
      }.toString()
      assertTrue(SonvaUnifiedBackup.decodeUnifiedBackupJson(badAuraJson).isFailure)

      // Non-string element in favoriteIds, excludedAudioIds, allTracksOrder, customPlaylists
      assertFalse(
        SonvaUnifiedBackup.validateGeneralSectionData(
          JSONObject().apply { put("favoriteIds", JSONArray(listOf("ok", 123))) }
        )
      )
      assertFalse(
        SonvaUnifiedBackup.validateGeneralSectionData(
          JSONObject().apply { put("excludedAudioIds", JSONArray(listOf(true))) }
        )
      )
      assertFalse(
        SonvaUnifiedBackup.validateGeneralSectionData(
          JSONObject().apply { put("allTracksOrder", JSONArray(listOf(JSONObject()))) }
        )
      )
      assertFalse(
        SonvaUnifiedBackup.validateGeneralSectionData(
          JSONObject().apply {
            put("customPlaylists", JSONObject().apply { put("Mix", JSONArray(listOf("t1", 42))) })
          }
        )
      )

      // Non-empty corrupt verseTrackPreferences must return false instead of silently succeeding
      env.prefsRepo.setUserName("BeforeBadVerse")
      val badVerseSection = JSONObject().apply {
        put("userName", "AfterBadVerse")
        put("verseTrackPreferences", JSONObject().apply {
          put("track_1", "not_an_object")
        })
      }
      assertFalse(env.prefsRepo.applyGeneralBackupSection(badVerseSection))
      assertEquals("BeforeBadVerse", env.prefsRepo.userNameFlow.first())
    } finally {
      env.close()
    }
  }

  @Test
  fun `15 - pegel rollback and mid-apply aura failure restore exact prior state`() = runTest {
    val src = createEnv()
    val dst = createEnv()
    try {
      // Seed destination Pegel state
      val origProfileId = dst.pegelRepo.createProfile("OrigWarm", SoundState(eqOn = true, gainsDb = List(10) { 1.5f })).getOrThrow().id
      dst.pegelRepo.createCustomPreset("OrigPreset", List(10) { -0.5f })
      dst.pegelRepo.store.writeSettings(
        PegelSettings(
          enabled = true,
          sessionPolicy = PegelSessionPolicy.PLAYERS_ONLY,
          showReverb = true,
          showBalance = true,
          masterVolumePercent = 115,
        )
      )
      val origWorking = SoundState(eqOn = true, gainsDb = List(10) { 2.0f })
      dst.pegelRepo.store.writeWorking(origWorking, activeProfileId = origProfileId)
      dst.pegelRepo.store.writeLastDeviceKey("bt:orig-headset")
      val pegelSnap = dst.pegelRepo.snapshotForRollback()

      // Overwrite Pegel with source backup
      src.pegelRepo.createProfile("SrcBright", SoundState(eqOn = false, gainsDb = List(10) { -3.0f }))
      src.pegelRepo.createCustomPreset("SrcPreset", List(10) { 4.0f })
      src.pegelRepo.store.writeSettings(PegelSettings(enabled = false, masterVolumePercent = 60))
      val srcBackup = SonvaUnifiedBackup.decodeUnifiedBackupJson(
        SonvaUnifiedBackup.encodeUnifiedBackupJson(
          generalData = src.prefsRepo.exportGeneralBackupSectionJson(),
          auraData = sampleAuraData("src"),
          resonanceJsonString = src.pegelRepo.backupText(),
        )
      ).getOrThrow()

      dst.pegelRepo.importAll(srcBackup.resonanceData!!)
      assertEquals(listOf("SrcBright"), dst.pegelRepo.profilesFlow.first().map { it.name })

      // Roll back Pegel and verify full fidelity
      dst.pegelRepo.restoreRollbackSnapshot(pegelSnap)
      val restoredProfiles = dst.pegelRepo.profilesFlow.first()
      assertEquals(listOf("OrigWarm"), restoredProfiles.map { it.name })
      assertEquals(origProfileId, restoredProfiles.single().id)
      assertEquals(listOf("OrigPreset"), dst.pegelRepo.customPresetsFlow.first().map { it.name })
      val restoredPegelSnap = dst.pegelRepo.store.readSnapshot()
      assertTrue(restoredPegelSnap.settings.enabled)
      assertEquals(PegelSessionPolicy.PLAYERS_ONLY, restoredPegelSnap.settings.sessionPolicy)
      assertEquals(115, restoredPegelSnap.settings.masterVolumePercent)
      assertEquals(origWorking.gainsDb, restoredPegelSnap.working.gainsDb)
      assertEquals(origProfileId, restoredPegelSnap.activeProfileId)
      assertEquals("bt:orig-headset", restoredPegelSnap.lastDeviceKey)

      // Mid-apply Aura failure: mutates Aura DB then throws before returning -> must still roll back Aura!
      dst.auraRepo.restoreBackupData(sampleAuraData("dst"))
      val midFailOutcome = SonvaUnifiedBackup.performUnifiedRestore(
        scope = BackupRestoreScope.FULL_APP,
        parsed = srcBackup,
        snapshotGeneral = { dst.prefsRepo.snapshotGeneralForRollback() },
        applyGeneral = { dst.prefsRepo.applyGeneralBackupSection(it) },
        rollbackGeneral = { dst.prefsRepo.restoreGeneralFromRollback(it) },
        snapshotAura = { dst.auraRepo.exportBackupData() },
        applyAura = { data ->
          dst.auraRepo.restoreBackupData(data)
          throw RuntimeException("Simulated prefs write failure after Room commit")
        },
        rollbackAura = { dst.auraRepo.restoreBackupData(it) },
        snapshotResonance = { dst.pegelRepo.snapshotForRollback() },
        applyResonance = { dst.pegelRepo.importAll(it) },
        rollbackResonance = { dst.pegelRepo.restoreRollbackSnapshot(it) },
      )
      assertFalse(midFailOutcome.success)
      assertEquals("aura", (midFailOutcome.error as UnifiedBackupError.RestoreRolledBack).section)
      assertEquals("track_dst", dst.auraRepo.exportBackupData().events.single().mediaId)
      assertEquals(listOf("hint_dst"), dst.auraRepo.exportBackupData().dismissedSuggestions)
    } finally {
      src.close()
      dst.close()
    }
  }
}
