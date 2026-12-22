package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.data.aura.AuraStatsSnapshot
import com.example.data.aura.AuraTimeBucket
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundSettings
import com.example.data.model.CacheStorageStats
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.NotificationSettings
import com.example.data.model.PlaybackBehaviorSettings
import com.example.data.model.SonvaThemeMode
import com.example.ui.components.AppBackgroundLayer
import com.example.ui.screens.AppearanceLanguageSettingsScreen
import com.example.ui.screens.AuraProfileScreen
import com.example.ui.screens.BackgroundEditorScreen
import com.example.ui.screens.BackupAboutSettingsScreen
import com.example.ui.screens.LibraryStorageSettingsScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PlaybackVideoSettingsScreen
import com.example.ui.screens.PrivacySecuritySettingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SonvaTheme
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
class SettingsScreenshotCaptureTest {

  @get:Rule
  val composeRule = createComposeRule()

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

  @Test
  fun `render settings hub and subpages to png`() {
    var screenIndex by mutableIntStateOf(0)
    var language by mutableStateOf(AppLanguage.AR)
    var themeMode by mutableStateOf(SonvaThemeMode.DARK)
    var accentArgb by mutableStateOf(0xFFFF9D2EL)
    var pinConfigured by mutableStateOf(false)
    var rootViewRef: View? = null

    composeRule.setContent {
      rootViewRef = LocalView.current
      SonvaTheme(
        themeMode = themeMode,
        accentColorArgb = accentArgb,
        language = language,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .testTag("capture_root"),
        ) {
          AppBackgroundLayer(
            backgroundSettings = BackgroundSettings(),
            themeMode = themeMode,
          )
          when (screenIndex) {
            0 -> SettingsScreen(
              language = language,
              themeMode = themeMode,
              audioCount = 128,
              videoCount = 14,
              vaultLockState = HiddenVaultLockState(
                isPinConfigured = pinConfigured,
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
              cacheStats = CacheStorageStats(totalBytes = 1024L * 1024L * 12L),
              onRescanLibrary = {},
              onSetMinAudioDurationSec = {},
              onClearCache = {},
              onBack = {},
            )
            3 -> PlaybackVideoSettingsScreen(
              playbackBehavior = PlaybackBehaviorSettings(),
              onUpdatePlaybackBehavior = {},
              onBack = {},
            )
            4 -> PrivacySecuritySettingsScreen(
              vaultLockState = HiddenVaultLockState(
                isPinConfigured = true,
                biometricAvailable = true,
                biometricEnabled = true,
              ),
              onSetupVaultPin = { true },
              onChangeVaultPin = { _, _ -> com.example.ui.viewmodel.PinChangeResult.Success },
              onToggleVaultBiometric = {},
              onOpenHiddenVault = {},
              onBack = {},
            )
            5 -> BackupAboutSettingsScreen(
              onExportBackupJson = { "{}" },
              onImportBackupJson = { true },
              onBack = {},
            )
            6 -> NotificationsSettingsScreen(
              settings = NotificationSettings(),
              onUpdate = {},
              onBack = {},
            )
            7 -> BackgroundEditorScreen(
              settings = BackgroundSettings(),
              onSave = { _, _, _, _, _ -> },
              onResetDefault = {},
              onBack = {},
              themeMode = themeMode,
            )
            8 -> AuraProfileScreen(
              learningEnabled = true,
              stats = AuraStatsSnapshot(
                totalListeningMinutes = 185,
                totalVideoMinutes = 42,
                totalSessions = 14,
                completedTracksCount = 38,
                skippedTracksCount = 5,
                bucketMinutes = mapOf(
                  AuraTimeBucket.MORNING to 28,
                  AuraTimeBucket.AFTERNOON to 44,
                  AuraTimeBucket.EVENING to 76,
                  AuraTimeBucket.NIGHT to 37,
                ),
                peakTimeBucket = AuraTimeBucket.EVENING,
                weekdayMinutes = 132,
                weekendMinutes = 53,
              ),
              suggestions = emptyList(),
              onSetLearningEnabled = {},
              onAcceptSuggestion = {},
              onDismissSuggestion = { _, _ -> },
              onClearAllData = {},
              onBack = {},
              userName = "",
              onSetUserName = {},
            )
          }
        }
      }
    }

    fun capture(name: String) {
      composeRule.waitForIdle()
      captureView(checkNotNull(rootViewRef) { "root view not attached" }, name)
    }

    // Arabic Dark (Default Amber Accent)
    capture("01_settings_main_ar_dark.png")
    composeRule.onNodeWithTag("settings_entry_backup_about").performScrollTo()
    capture("01b_settings_main_ar_dark_bottom.png")
    screenIndex = 1; capture("02_appearance_ar_dark.png")
    screenIndex = 2; capture("03_library_ar_dark.png")
    screenIndex = 3; capture("04_playback_ar_dark.png")
    screenIndex = 4; capture("05_privacy_ar_dark.png")
    screenIndex = 5; capture("06_backup_about_ar_dark.png")
    screenIndex = 6; capture("07_notifications_ar_dark.png")
    screenIndex = 7; capture("08_background_editor_ar_dark.png")
    screenIndex = 8; capture("09_aura_ar_dark.png")

    // English LTR Dark with Teal Dynamic Accent
    language = AppLanguage.EN
    accentArgb = 0xFF1AD6B5L
    pinConfigured = true
    screenIndex = 0
    capture("10_settings_main_en_teal_dark.png")

    // French LTR Dark with Cyan Dynamic Accent
    language = AppLanguage.FR
    accentArgb = 0xFF2575FCL
    screenIndex = 0
    capture("11_settings_main_fr_cyan_dark.png")

    // Arabic Light Mode Check
    language = AppLanguage.AR
    themeMode = SonvaThemeMode.LIGHT
    accentArgb = 0xFFFF9D2EL
    screenIndex = 0
    capture("12_settings_main_ar_light.png")
  }

  @Test
  @Config(qualifiers = "w320dp-h640dp-xxhdpi")
  fun `render narrow 320dp arabic settings hub and appearance`() {
    var screenIndex by mutableIntStateOf(0)
    var rootViewRef: View? = null

    composeRule.setContent {
      rootViewRef = LocalView.current
      SonvaTheme(
        themeMode = SonvaThemeMode.DARK,
        accentColorArgb = 0xFFFF9D2EL,
        language = AppLanguage.AR,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          AppBackgroundLayer(
            backgroundSettings = BackgroundSettings(),
            themeMode = SonvaThemeMode.DARK,
          )
          when (screenIndex) {
            0 -> SettingsScreen(
              language = AppLanguage.AR,
              themeMode = SonvaThemeMode.DARK,
              audioCount = 128,
              videoCount = 14,
              vaultLockState = HiddenVaultLockState(isPinConfigured = false, biometricAvailable = true),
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
            else -> AppearanceLanguageSettingsScreen(
              language = AppLanguage.AR,
              themeMode = SonvaThemeMode.DARK,
              accentColorArgb = 0xFFFF9D2EL,
              onSetLanguage = {},
              onSetThemeMode = {},
              onSelectAccentColor = {},
              onOpenBackgroundEditor = {},
              onBack = {},
            )
          }
        }
      }
    }

    composeRule.waitForIdle()
    captureView(checkNotNull(rootViewRef), "13_settings_main_ar_narrow_320.png")
    screenIndex = 1
    composeRule.waitForIdle()
    captureView(checkNotNull(rootViewRef), "14_appearance_ar_narrow_320.png")
  }
}
