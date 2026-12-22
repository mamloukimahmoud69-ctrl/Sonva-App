package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.SonvaThemeMode
import com.example.data.preferences.UserPrefKeys
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AppearanceLanguageSettingsScreen
import com.example.ui.theme.LocalSonvaGlass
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemThemeAndCustomLabelTest {

  @get:Rule
  val composeRule = createComposeRule()

  @get:Rule
  val tempFolder = TemporaryFolder()

  @Test
  fun `system theme mode wire name and effective resolution`() {
    assertEquals("system", SonvaThemeMode.SYSTEM.wireName)
    assertEquals("colorful", SonvaThemeMode.COLORFUL.wireName)
    assertEquals(SonvaThemeMode.SYSTEM, SonvaThemeMode.fromWireName("system"))
    assertEquals(SonvaThemeMode.COLORFUL, SonvaThemeMode.fromWireName("colorful"))

    assertEquals(SonvaThemeMode.DARK, SonvaThemeMode.SYSTEM.resolveEffective(systemInDarkTheme = true))
    assertEquals(SonvaThemeMode.LIGHT, SonvaThemeMode.SYSTEM.resolveEffective(systemInDarkTheme = false))
    assertEquals(SonvaThemeMode.DARK, SonvaThemeMode.DARK.resolveEffective(systemInDarkTheme = false))
    assertEquals(SonvaThemeMode.LIGHT, SonvaThemeMode.LIGHT.resolveEffective(systemInDarkTheme = true))
    assertEquals(SonvaThemeMode.COLORFUL, SonvaThemeMode.COLORFUL.resolveEffective(systemInDarkTheme = true))
    assertEquals(SonvaThemeMode.COLORFUL, SonvaThemeMode.COLORFUL.resolveEffective(systemInDarkTheme = false))
  }

  @Test
  fun `localized labels show System and Custom across AR EN FR`() {
    val ar = stringsFor(AppLanguage.AR)
    assertEquals("متكيف مع النظام", ar.themeSystem)
    assertEquals("النظام", ar.themeSystemShort)
    assertEquals("مخصص", ar.themeColorful)
    assertEquals("مخصص", ar.themeColorfulShort)
    assertTrue(ar.settingsBgColorfulNote.contains("المخصص"))
    assertFalse(ar.settingsBgColorfulNote.contains("ملوّن"))
    assertFalse(ar.settingsBgColorfulNote.contains("ملون"))

    val en = stringsFor(AppLanguage.EN)
    assertEquals("System", en.themeSystem)
    assertEquals("System", en.themeSystemShort)
    assertEquals("Custom", en.themeColorful)
    assertEquals("Custom", en.themeColorfulShort)
    assertTrue(en.settingsBgColorfulNote.contains("Custom"))
    assertFalse(en.settingsBgColorfulNote.contains("Colorful"))

    val fr = stringsFor(AppLanguage.FR)
    assertEquals("Système", fr.themeSystem)
    assertEquals("Système", fr.themeSystemShort)
    assertEquals("Personnalisé", fr.themeColorful)
    assertEquals("Personnalisé", fr.themeColorfulShort)
    assertTrue(fr.settingsBgColorfulNote.contains("Personnalisé"))
    assertFalse(fr.settingsBgColorfulNote.contains("Coloré"))
  }

  @Test
  fun `persists SYSTEM theme mode in UserPreferencesRepository`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storeFile = tempFolder.newFile("sonva_system_theme.preferences_pb")
    val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { storeFile }
    val repo = UserPreferencesRepository.createForTesting(context, dataStore)

    repo.setThemeMode(SonvaThemeMode.SYSTEM)
    assertEquals(SonvaThemeMode.SYSTEM, repo.themeModeFlow.first())
    assertEquals("system", dataStore.data.first()[UserPrefKeys.THEME_MODE])
  }

  @Test
  @Config(sdk = [36], qualifiers = "night")
  fun `SonvaTheme resolves SYSTEM to DARK when system is in night mode`() {
    var resolvedMode: SonvaThemeMode? = null
    var resolvedLight: Boolean? = null

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.SYSTEM, language = AppLanguage.AR) {
        val glass = LocalSonvaGlass.current
        resolvedMode = glass.themeMode
        resolvedLight = glass.isLight
      }
    }
    composeRule.waitForIdle()

    assertEquals(SonvaThemeMode.DARK, resolvedMode)
    assertEquals(false, resolvedLight)
  }

  @Test
  @Config(sdk = [36], qualifiers = "notnight")
  fun `SonvaTheme resolves SYSTEM to LIGHT when system is in light mode`() {
    var resolvedMode: SonvaThemeMode? = null
    var resolvedLight: Boolean? = null

    composeRule.setContent {
      SonvaTheme(themeMode = SonvaThemeMode.SYSTEM, language = AppLanguage.EN) {
        val glass = LocalSonvaGlass.current
        resolvedMode = glass.themeMode
        resolvedLight = glass.isLight
      }
    }
    composeRule.waitForIdle()

    assertEquals(SonvaThemeMode.LIGHT, resolvedMode)
    assertEquals(true, resolvedLight)
  }

  @Test
  fun `appearance screen displays 4 theme options with Arabic System and Custom labels and switches modes`() {
    var currentMode by mutableStateOf(SonvaThemeMode.DARK)
    val selectedModes = mutableListOf<SonvaThemeMode>()

    composeRule.setContent {
      SonvaTheme(themeMode = currentMode, language = AppLanguage.AR) {
        AppearanceLanguageSettingsScreen(
          language = AppLanguage.AR,
          themeMode = currentMode,
          accentColorArgb = 0xFF30E3C5L,
          onSetLanguage = {},
          onSetThemeMode = {
            selectedModes += it
            currentMode = it
          },
          onSelectAccentColor = {},
          onOpenBackgroundEditor = {},
          onBack = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("theme_system")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("النظام")
    composeRule.onNodeWithTag("theme_dark")
      .performScrollTo()
      .assertIsDisplayed()
      .assertIsSelected()
    composeRule.onNodeWithTag("theme_light")
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithTag("theme_colorful")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("مخصص")

    composeRule.onNodeWithTag("theme_system").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("theme_system").assertIsSelected()

    composeRule.onNodeWithTag("theme_colorful").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("theme_colorful").assertIsSelected()

    assertEquals(listOf(SonvaThemeMode.SYSTEM, SonvaThemeMode.COLORFUL), selectedModes)
  }
}
