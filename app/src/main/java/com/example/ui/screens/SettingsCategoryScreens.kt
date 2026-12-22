package com.example.ui.screens

import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.backup.BackupRestoreScope
import com.example.data.backup.ParsedUnifiedBackup
import com.example.data.backup.UnifiedBackupError
import com.example.data.backup.UnifiedBackupException
import com.example.data.backup.UnifiedBackupFormat
import com.example.data.backup.UnifiedBackupRestoreOutcome
import com.example.data.media.AppApkShareHelper
import com.example.data.model.AppLanguage
import com.example.data.model.CacheStorageStats
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.PlaybackBehaviorSettings
import com.example.data.model.SonvaThemeMode
import com.example.ui.components.AccentSwatchRow
import com.example.ui.components.GlassAppBar
import com.example.ui.components.GlassCard
import com.example.ui.components.SonvaActionPillShape
import com.example.ui.components.SonvaOuterGlassFrame
import com.example.ui.components.rememberSonvaBevelGlassStyle
import com.example.ui.components.rememberSonvaConcaveAccentContentTint
import com.example.ui.components.sonvaActionPillFill
import com.example.ui.components.sonvaConcaveAccentPill
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.pegel.PegelWrapRow
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.viewmodel.PinChangeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
private fun SettingsSubpageScaffold(
  title: String,
  onBack: () -> Unit,
  snackbarHostState: SnackbarHostState? = null,
  content: @Composable ColumnScope.(SettingsChromePalette) -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }

  SonvaSettingsThemeScope(isArabic = strings.isArabic) {
    SettingsAmbientBackdrop {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding(),
      ) {
        GlassAppBar(
          title = title,
          subtitle = strings.settings,
          showBack = true,
          bevelChrome = true,
          onBackClick = onBack,
        )

        SonvaOuterGlassFrame(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.CenterHorizontally)
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
        ) {
          BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val minContentHeight = (maxHeight - 24.dp).coerceAtLeast(0.dp)
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = minContentHeight),
                verticalArrangement = sonvaFillOrScrollArrangement(minGap = 12.dp),
              ) {
                content(palette)
              }
            }
          }
        }

        if (snackbarHostState != null) {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 640.dp)
              .align(Alignment.CenterHorizontally),
          ) { data ->
            Snackbar(
              snackbarData = data,
              shape = RoundedCornerShape(16.dp),
              containerColor = palette.cardFill,
              contentColor = palette.textPrimary,
              actionColor = accent,
              modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SonvaSubpageCard(
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = palette.cardBorderBrush,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      content = content,
    )
  }
}

@Composable
private fun SonvaSettingsChip(
  selected: Boolean,
  label: String,
  palette: SettingsChromePalette,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val bevelStyle = rememberSonvaBevelGlassStyle(glass)
  val pillFill = sonvaActionPillFill(glass)
  val selectedContentTint = rememberSonvaConcaveAccentContentTint(accent)
  Surface(
    shape = SonvaActionPillShape,
    color = if (selected) Color.Transparent else pillFill,
    border = if (selected) null else BorderStroke(1.dp, palette.cardBorderBrush),
    tonalElevation = 0.dp,
    onClick = onClick,
    modifier = Modifier
      .heightIn(min = 48.dp)
      .semantics {
        this.selected = selected
      }
      .testTag(testTag),
  ) {
    Box(
      modifier = if (selected) {
        Modifier
          .sonvaConcaveAccentPill(shape = SonvaActionPillShape, accent = accent)
          .padding(horizontal = 12.dp, vertical = 8.dp)
      } else {
        Modifier
          .background(bevelStyle.bevelBrush)
          .padding(horizontal = 12.dp, vertical = 8.dp)
      },
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) selectedContentTint else palette.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AppearanceLanguageSettingsScreen(
  language: AppLanguage,
  themeMode: SonvaThemeMode,
  accentColorArgb: Long,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetThemeMode: (SonvaThemeMode) -> Unit,
  onSelectAccentColor: (Long) -> Unit,
  onOpenBackgroundEditor: () -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val copy = remember(language) { settingsSubpageCopyFor(language) }
  val themeLabel = when (themeMode) {
    SonvaThemeMode.SYSTEM -> strings.themeSystem
    SonvaThemeMode.DARK -> strings.themeDark
    SonvaThemeMode.LIGHT -> strings.themeLight
    SonvaThemeMode.COLORFUL -> strings.themeColorfulShort
  }
  val themeHeaderIcon = when (themeMode) {
    SonvaThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    SonvaThemeMode.DARK -> Icons.Rounded.Bedtime
    SonvaThemeMode.LIGHT -> Icons.Rounded.WbSunny
    SonvaThemeMode.COLORFUL -> Icons.Rounded.Palette
  }

  SettingsSubpageScaffold(
    title = strings.pro.settingsEntryAppearanceTitle,
    onBack = onBack,
  ) { palette ->
    val bevelStyle = rememberSonvaBevelGlassStyle(glass)

    // 1. Live visual preview reflecting theme, accent & language immediately
    AppearanceLivePreviewCard(
      themeMode = themeMode,
      themeLabel = themeLabel,
      language = language,
      accent = accent,
      palette = palette,
      copy = copy,
    )

    // 2. Theme Mode & Preferred Accent Color
    SonvaSubpageCard(palette = palette) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = themeHeaderIcon,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.themeTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
          )
          Text(
            text = themeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
      }

      // Signature SONVA segmented bevel track (balanced 2x2 grid for 4 theme modes)
      Surface(
        shape = SonvaActionPillShape,
        color = bevelStyle.baseFill,
        border = BorderStroke(1.dp, bevelStyle.borderBrush),
        tonalElevation = 0.dp,
        modifier = Modifier
          .fillMaxWidth()
          .clip(SonvaActionPillShape),
      ) {
        val activeThemeTint = rememberSonvaConcaveAccentContentTint(accent)
        val themeRows = listOf(
          listOf(
            Triple(SonvaThemeMode.SYSTEM, strings.themeSystemShort to Icons.Rounded.BrightnessAuto, "theme_system"),
            Triple(SonvaThemeMode.DARK, strings.themeDark to Icons.Rounded.Bedtime, "theme_dark"),
          ),
          listOf(
            Triple(SonvaThemeMode.LIGHT, strings.themeLight to Icons.Rounded.WbSunny, "theme_light"),
            Triple(SonvaThemeMode.COLORFUL, strings.themeColorfulShort to Icons.Rounded.Palette, "theme_colorful"),
          ),
        )
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(bevelStyle.bevelBrush)
            .padding(4.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          themeRows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              rowItems.forEach { (mode, labelIcon, tag) ->
                val (label, icon) = labelIcon
                val selected = themeMode == mode
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .then(
                      if (selected) {
                        Modifier.sonvaConcaveAccentPill(shape = SonvaActionPillShape, accent = accent)
                      } else {
                        Modifier.clip(SonvaActionPillShape)
                      }
                    )
                    .semantics { this.selected = selected }
                    .clickable(role = Role.Tab) { onSetThemeMode(mode) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag(tag),
                  contentAlignment = Alignment.Center,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = if (selected) activeThemeTint else palette.textSecondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) activeThemeTint else palette.textSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.innerPillFill,
        border = BorderStroke(1.dp, palette.cardBorderBrush),
        tonalElevation = 0.dp,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_colors_card"),
      ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp)) {
          Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
              text = strings.choosePreferredColor,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = palette.textPrimary,
            )
          }
          Spacer(Modifier.height(12.dp))
          AccentSwatchRow(
            selectedAccentArgb = accentColorArgb,
            onSelectAccent = onSelectAccentColor,
            tagPrefix = "settings_accent_",
            ringBorderColor = glass.cardBorder,
            modifier = Modifier.testTag("settings_accent_row"),
          )
        }
      }
    }

    // 3. Background Editor Entry
    SonvaSubpageCard(palette = palette) {
      SettingsRowItem(
        icon = Icons.Rounded.Image,
        title = strings.backgroundRowTitle,
        subtitle = if (themeMode == SonvaThemeMode.COLORFUL) strings.backgroundRowSubtitle else strings.pro.settingsBgColorfulNote,
        palette = palette,
        testTag = "settings_background_tile",
        onClick = onOpenBackgroundEditor,
      )
    }

    // 4. Language Selection with balanced equal-width pills
    SonvaSubpageCard(palette = palette) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.Language,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(strings.languageSetting, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
          Spacer(Modifier.height(2.dp))
          Text(language.displayLabel, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val activeLangTint = rememberSonvaConcaveAccentContentTint(accent)
        AppLanguage.entries.forEach { lang ->
          val selected = language == lang
          Surface(
            shape = SonvaActionPillShape,
            color = if (selected) Color.Transparent else palette.innerPillFill,
            border = if (selected) null else BorderStroke(1.dp, palette.cardBorderBrush),
            tonalElevation = 0.dp,
            onClick = { onSetLanguage(lang) },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 52.dp)
              .semantics { this.selected = selected }
              .testTag("settings_lang_${lang.code}"),
          ) {
            Box(
              modifier = if (selected) {
                Modifier
                  .sonvaConcaveAccentPill(shape = SonvaActionPillShape, accent = accent)
                  .padding(horizontal = 8.dp, vertical = 10.dp)
              } else {
                Modifier
                  .background(bevelStyle.bevelBrush)
                  .padding(horizontal = 8.dp, vertical = 10.dp)
              },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = lang.displayLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeLangTint else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun LibraryStorageSettingsScreen(
  audioCount: Int,
  videoCount: Int,
  isRescanning: Boolean,
  minAudioDurationSec: Int,
  hiddenShortClipsCount: Int = 0,
  cacheStats: CacheStorageStats,
  onRescanLibrary: () -> Unit,
  onSetMinAudioDurationSec: (Int) -> Unit,
  onClearCache: () -> Unit,
  onBack: () -> Unit,
  onRescanLibraryAwait: (suspend () -> Boolean)? = null,
  onClearCacheAwait: (suspend () -> Boolean)? = null,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val copy = remember(strings.language) { settingsSubpageCopyFor(strings.language) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  var isAwaitingRescan by remember { mutableStateOf(false) }
  var isClearingCache by remember { mutableStateOf(false) }
  val rescanBusy = isRescanning || isAwaitingRescan

  SettingsSubpageScaffold(
    title = strings.pro.settingsEntryLibraryTitle,
    onBack = onBack,
    snackbarHostState = snackbarHostState,
  ) { palette ->
    val bevelStyle = rememberSonvaBevelGlassStyle(glass)

    // 1. Live Library Overview Bento Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      LibraryStatBentoCard(
        icon = Icons.Rounded.MusicNote,
        count = audioCount,
        label = copy.audioTracksLabel,
        accent = accent,
        palette = palette,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      LibraryStatBentoCard(
        icon = Icons.Rounded.Videocam,
        count = videoCount,
        label = copy.videosLabel,
        accent = SonvaAuraViolet,
        palette = palette,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // 2. Rescan Library Card
    SonvaSubpageCard(palette = palette) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.Refresh,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(strings.pro.settingsRescanLibrary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
          Spacer(Modifier.height(2.dp))
          Text(
            text = String.format(Locale.getDefault(), strings.pro.settingsLibraryCountsFmt, audioCount, videoCount),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
      }
      Button(
        enabled = !rescanBusy,
        onClick = {
          if (rescanBusy) return@Button
          if (onRescanLibraryAwait != null) {
            isAwaitingRescan = true
            scope.launch {
              val ok = runCatching { onRescanLibraryAwait() }.getOrDefault(false)
              isAwaitingRescan = false
              snackbarHostState.currentSnackbarData?.dismiss()
              snackbarHostState.showSnackbar(
                if (ok) strings.pro.settingsRescanSuccess else strings.settingsRescanFailedMsg
              )
            }
          } else {
            onRescanLibrary()
            scope.launch {
              snackbarHostState.currentSnackbarData?.dismiss()
              snackbarHostState.showSnackbar(strings.pro.settingsRescanSuccess)
            }
          }
        },
        shape = SonvaActionPillShape,
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.accentOnPrimary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("settings_rescan_btn"),
      ) {
        if (rescanBusy) {
          CircularProgressIndicator(
            color = palette.accentOnPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
        } else {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(strings.retryBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }

    // 3. Short-Clip Duration Filter Card
    SonvaSubpageCard(palette = palette) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.Timer,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.pro.settingsShortFilterTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = strings.pro.settingsShortFilterHint,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val selectedContentTint = rememberSonvaConcaveAccentContentTint(accent)
        listOf(0, 15, 30, 60).forEach { sec ->
          val selected = minAudioDurationSec == sec
          Surface(
            shape = SonvaActionPillShape,
            color = if (selected) Color.Transparent else palette.innerPillFill,
            border = if (selected) null else BorderStroke(1.dp, palette.cardBorderBrush),
            tonalElevation = 0.dp,
            onClick = { onSetMinAudioDurationSec(sec) },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .semantics { this.selected = selected }
              .testTag("settings_short_filter_$sec"),
          ) {
            Box(
              modifier = if (selected) {
                Modifier
                  .sonvaConcaveAccentPill(shape = SonvaActionPillShape, accent = accent)
                  .padding(horizontal = 4.dp, vertical = 8.dp)
              } else {
                Modifier
                  .background(bevelStyle.bevelBrush)
                  .padding(horizontal = 4.dp, vertical = 8.dp)
              },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (sec == 0) {
                  strings.pro.settingsShortFilterOff
                } else {
                  String.format(Locale.getDefault(), strings.pro.settingsShortFilterSecFmt, sec)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) selectedContentTint else palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
      val statusText = if (minAudioDurationSec > 0) {
        if (hiddenShortClipsCount > 0) {
          String.format(Locale.getDefault(), strings.pro.settingsShortFilterHiddenCountFmt, hiddenShortClipsCount, minAudioDurationSec)
        } else {
          String.format(Locale.getDefault(), strings.pro.settingsShortFilterNoneHidden, minAudioDurationSec)
        }
      } else {
        copy.allClipsShown
      }
      SonvaSettingsMiniPill(
        text = statusText,
        palette = palette,
        tint = if (minAudioDurationSec > 0 && hiddenShortClipsCount > 0) accent else null,
        modifier = Modifier.testTag("settings_short_filter_status"),
      )
    }

    // 4. Cache & Storage Breakdown Card
    SonvaSubpageCard(palette = palette) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.CleaningServices,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(strings.pro.settingsCacheTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
          Spacer(Modifier.height(2.dp))
          val formattedSize = remember(cacheStats.totalBytes) {
            Formatter.formatShortFileSize(context, cacheStats.totalBytes)
          }
          Text(
            text = String.format(Locale.getDefault(), strings.pro.settingsCacheSizeFmt, formattedSize),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
          )
        }
      }

      CacheStorageBreakdownSection(
        cacheStats = cacheStats,
        accent = accent,
        palette = palette,
        copy = copy,
      )

      OutlinedButton(
        enabled = !isClearingCache,
        onClick = {
          if (isClearingCache) return@OutlinedButton
          if (onClearCacheAwait != null) {
            isClearingCache = true
            scope.launch {
              val ok = runCatching { onClearCacheAwait() }.getOrDefault(false)
              isClearingCache = false
              snackbarHostState.currentSnackbarData?.dismiss()
              snackbarHostState.showSnackbar(
                if (ok) strings.pro.settingsCacheClearedMsg else strings.settingsCacheClearFailedMsg
              )
            }
          } else {
            onClearCache()
            scope.launch {
              snackbarHostState.currentSnackbarData?.dismiss()
              snackbarHostState.showSnackbar(strings.pro.settingsCacheClearedMsg)
            }
          }
        },
        shape = SonvaActionPillShape,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.secondaryButtonFill, contentColor = palette.textPrimary),
        border = BorderStroke(1.dp, palette.cardBorderBrush),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("settings_clear_cache_btn"),
      ) {
        if (isClearingCache) {
          CircularProgressIndicator(
            color = accent,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
        } else {
          Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(strings.pro.settingsClearCacheBtn, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun PlaybackVideoSettingsScreen(
  playbackBehavior: PlaybackBehaviorSettings,
  onUpdatePlaybackBehavior: (PlaybackBehaviorSettings) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary
  val copy = remember(strings.language) { settingsSubpageCopyFor(strings.language) }

  SettingsSubpageScaffold(
    title = strings.pro.settingsEntryPlaybackTitle,
    onBack = onBack,
  ) { palette ->
    // 1. Audio Playback Card
    SonvaSubpageCard(palette = palette) {
      SettingsSectionLabel(title = copy.audioSectionLabel, color = accent)
      SettingsSwitchRow(
        icon = Icons.Rounded.HeadsetOff,
        title = strings.pro.settingsPauseHeadsetTitle,
        subtitle = strings.pro.settingsPauseHeadsetSubtitle,
        checked = playbackBehavior.pauseOnHeadsetDisconnect,
        palette = palette,
        accent = accent,
        testTag = "settings_pause_headset_switch",
        onCheckedChange = { checked ->
          onUpdatePlaybackBehavior(playbackBehavior.copy(pauseOnHeadsetDisconnect = checked))
        },
      )
      SonvaSettingsMiniPill(
        text = if (playbackBehavior.pauseOnHeadsetDisconnect) copy.stateOn else copy.stateOff,
        palette = palette,
        tint = if (playbackBehavior.pauseOnHeadsetDisconnect) accent else null,
      )
    }

    // 2. Video Continuity Card
    SonvaSubpageCard(palette = palette) {
      SettingsSectionLabel(title = copy.videoSectionLabel, color = accent)
      SettingsSwitchRow(
        icon = Icons.Rounded.History,
        title = strings.pro.settingsRememberPosTitle,
        subtitle = strings.pro.settingsRememberPosSubtitle,
        checked = playbackBehavior.rememberPlaybackPosition,
        palette = palette,
        accent = accent,
        testTag = "settings_remember_pos_switch",
        onCheckedChange = { checked ->
          onUpdatePlaybackBehavior(playbackBehavior.copy(rememberPlaybackPosition = checked))
        },
      )
      SonvaSettingsMiniPill(
        text = if (playbackBehavior.rememberPlaybackPosition) copy.stateOn else copy.stateOff,
        palette = palette,
        tint = if (playbackBehavior.rememberPlaybackPosition) accent else null,
      )
    }

    // 3. Default Video Resize Mode with Live Visual Aspect-Ratio Previews
    SonvaSubpageCard(palette = palette) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.AspectRatio,
          accent = accent,
          boxSize = 44.dp,
          iconSize = 21.dp,
          cornerRadius = 13.dp,
        )
        Text(
          text = strings.pro.settingsVideoResizeTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
        )
      }
      Spacer(Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          0 to strings.pro.videoResizeFit,
          1 to strings.pro.videoResizeFill,
          2 to strings.pro.videoResizeZoom,
        ).forEach { (idx, label) ->
          VideoResizePreviewTile(
            modeIndex = idx,
            label = label,
            selected = playbackBehavior.defaultVideoResizeMode == idx,
            accent = accent,
            palette = palette,
            testTag = "settings_video_resize_$idx",
            onClick = { onUpdatePlaybackBehavior(playbackBehavior.copy(defaultVideoResizeMode = idx)) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 4. Fullscreen Auto-Rotate Card
    SonvaSubpageCard(palette = palette) {
      SettingsSwitchRow(
        icon = Icons.Rounded.ScreenRotation,
        title = strings.pro.settingsVideoAutoRotateTitle,
        subtitle = strings.pro.settingsVideoAutoRotateSubtitle,
        checked = playbackBehavior.videoAutoRotateFullscreen,
        palette = palette,
        accent = accent,
        testTag = "settings_video_autorotate_switch",
        onCheckedChange = { checked ->
          onUpdatePlaybackBehavior(playbackBehavior.copy(videoAutoRotateFullscreen = checked))
        },
      )
      SonvaSettingsMiniPill(
        text = if (playbackBehavior.videoAutoRotateFullscreen) copy.stateOn else copy.stateOff,
        palette = palette,
        tint = if (playbackBehavior.videoAutoRotateFullscreen) accent else null,
      )
    }
  }
}

@Composable
fun PrivacySecuritySettingsScreen(
  vaultLockState: HiddenVaultLockState,
  onSetupVaultPin: suspend (String) -> Boolean,
  onChangeVaultPin: suspend (String, String) -> PinChangeResult,
  onToggleVaultBiometric: (Boolean) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }
  val snackbarHostState = remember { SnackbarHostState() }

  var showSetupPinDialog by remember { mutableStateOf(false) }
  var showChangePinDialog by remember { mutableStateOf(false) }

  if (showSetupPinDialog) {
    SetupVaultPinDialog(
      palette = palette,
      accent = accent,
      onDismiss = { showSetupPinDialog = false },
      onConfirmPin = { pin ->
        val ok = onSetupVaultPin(pin)
        if (ok) {
          showSetupPinDialog = false
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(strings.vaultPinUpdatedMsg)
        }
        ok
      },
    )
  }

  if (showChangePinDialog) {
    ChangePinDialog(
      onDismiss = { showChangePinDialog = false },
      onChangePin = onChangeVaultPin,
    )
  }

  SettingsSubpageScaffold(
    title = strings.pro.settingsEntryPrivacyTitle,
    onBack = onBack,
    snackbarHostState = snackbarHostState,
  ) { subPalette ->
    val copy = remember(strings.language) { settingsSubpageCopyFor(strings.language) }
    val statusTint = if (vaultLockState.isPinConfigured) SonvaSuccessGreen else accent

    // 1. Vault Protection Status Hero Card
    SonvaSubpageCard(palette = subPalette) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = if (vaultLockState.isPinConfigured) Icons.Rounded.Shield else Icons.Rounded.Key,
          accent = statusTint,
          boxSize = 68.dp,
          iconSize = 32.dp,
          cornerRadius = 22.dp,
        )
        Text(
          text = strings.hiddenVideosTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = subPalette.textPrimary,
        )
        Text(
          text = if (vaultLockState.isPinConfigured) strings.pro.settingsVaultStatusConfigured else strings.pro.settingsVaultStatusUnset,
          style = MaterialTheme.typography.bodySmall,
          color = subPalette.textSecondary,
        )
        SonvaSettingsMiniPill(
          text = if (vaultLockState.isPinConfigured) copy.vaultAesTitle else strings.pro.settingsVaultSetupPinBtn,
          palette = subPalette,
          tint = statusTint,
        )
        Button(
          onClick = {
            if (vaultLockState.isPinConfigured) showChangePinDialog = true else showSetupPinDialog = true
          },
          shape = SonvaActionPillShape,
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = subPalette.accentOnPrimary),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("settings_vault_pin_btn"),
        ) {
          Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (vaultLockState.isPinConfigured) strings.vaultChangePinTitle else strings.pro.settingsVaultSetupPinBtn,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    // 2. Biometric Unlock Card (when available & PIN configured)
    if (vaultLockState.biometricAvailable && vaultLockState.isPinConfigured) {
      SonvaSubpageCard(palette = subPalette) {
        SettingsSwitchRow(
          icon = Icons.Rounded.Fingerprint,
          title = strings.vaultBiometricToggle,
          subtitle = strings.vaultBiometricSubtitle,
          checked = vaultLockState.biometricEnabled,
          palette = subPalette,
          accent = accent,
          testTag = "settings_vault_biometric_switch",
          onCheckedChange = onToggleVaultBiometric,
        )
      }
    }

    // 3. On-Device Security Guarantees Bento Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      VaultSecurityHighlightCard(
        icon = Icons.Rounded.Shield,
        title = copy.vaultAesTitle,
        subtitle = copy.vaultAesSubtitle,
        accent = accent,
        palette = subPalette,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
      VaultSecurityHighlightCard(
        icon = Icons.Rounded.WifiOff,
        title = copy.vaultOfflineTitle,
        subtitle = copy.vaultOfflineSubtitle,
        accent = SonvaSuccessGreen,
        palette = subPalette,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }

    // 4. Open Hidden Vault Entry Card
    SonvaSubpageCard(palette = subPalette) {
      SettingsRowItem(
        icon = Icons.Rounded.Lock,
        title = strings.pro.settingsVaultOpenBtn,
        subtitle = strings.hiddenVaultSubtitle,
        palette = subPalette,
        testTag = "settings_open_vault_tile",
        onClick = onOpenHiddenVault,
      )
    }
  }
}

@Composable
fun BackupAboutSettingsScreen(
  onExportBackupJson: (suspend () -> String)? = null,
  onImportBackupJson: (suspend (String) -> Boolean)? = null,
  onBack: () -> Unit,
  onExportUnifiedBackupJson: (suspend () -> String)? = null,
  onDecodeUnifiedBackup: ((String) -> Result<ParsedUnifiedBackup>)? = null,
  onRestoreUnifiedBackup: (suspend (ParsedUnifiedBackup, BackupRestoreScope) -> UnifiedBackupRestoreOutcome)? = null,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var showAboutDialog by remember { mutableStateOf(false) }
  var isPreparingApkShare by remember { mutableStateOf(false) }
  var isBackupBusy by remember { mutableStateOf(false) }
  var pendingRestore by remember { mutableStateOf<ParsedUnifiedBackup?>(null) }

  val exportAvailable = onExportUnifiedBackupJson != null || onExportBackupJson != null
  val importAvailable = (onDecodeUnifiedBackup != null && onRestoreUnifiedBackup != null) || onImportBackupJson != null

  fun mapDecodeErrorMessage(err: Throwable?): String {
    val typed = (err as? UnifiedBackupException)?.error
    return when (typed) {
      is UnifiedBackupError.UnsupportedSchemaVersion,
      is UnifiedBackupError.UnsupportedSectionVersion -> strings.restoreUnsupportedVersionError
      is UnifiedBackupError.AuraSectionNotAvailable -> strings.restoreAuraMissingError
      else -> strings.restoreCorruptedError
    }
  }

  fun launchApkShare() {
    if (isPreparingApkShare) return
    isPreparingApkShare = true
    scope.launch {
      val ok = runCatching {
        val chooserIntent = AppApkShareHelper.prepareShareApkIntent(
          context = context,
          chooserTitle = strings.shareApp,
          versionName = BuildConfig.VERSION_NAME,
        )
        context.startActivity(chooserIntent)
      }.isSuccess
      isPreparingApkShare = false
      if (!ok) {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(strings.pro.settingsBackupErrorMsg)
      }
    }
  }

  val exportBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null && exportAvailable) {
      isBackupBusy = true
      scope.launch {
        val ok = runCatching {
          val payload = if (onExportUnifiedBackupJson != null) {
            onExportUnifiedBackupJson()
          } else {
            onExportBackupJson?.invoke().orEmpty()
          }
          if (payload.isBlank()) return@runCatching false
          val wrote = withContext(Dispatchers.IO) {
            val out = context.contentResolver.openOutputStream(uri) ?: return@withContext false
            out.use { stream ->
              stream.write(payload.toByteArray(Charsets.UTF_8))
              stream.flush()
            }
            true
          }
          wrote
        }.getOrDefault(false)
        isBackupBusy = false
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(
          if (ok) strings.pro.settingsBackupExportSuccess else strings.backupWriteErrorMsg
        )
      }
    }
  }

  val importBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null && importAvailable) {
      isBackupBusy = true
      scope.launch {
        val rawResult = runCatching {
          withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.bufferedReader(Charsets.UTF_8).use { it.readText() }
          }
        }
        val raw = rawResult.getOrNull()
        if (raw.isNullOrBlank()) {
          isBackupBusy = false
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(strings.restoreCorruptedError)
          return@launch
        }
        if (onDecodeUnifiedBackup != null && onRestoreUnifiedBackup != null) {
          val decoded = onDecodeUnifiedBackup(raw)
          isBackupBusy = false
          decoded.onSuccess { parsed ->
            pendingRestore = parsed
          }.onFailure { err ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(mapDecodeErrorMessage(err))
          }
        } else {
          val ok = runCatching { onImportBackupJson?.invoke(raw) == true }.getOrDefault(false)
          isBackupBusy = false
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(
            if (ok) strings.pro.settingsBackupImportSuccess else strings.restoreCorruptedError
          )
        }
      }
    }
  }

  fun performRestoreChoice(choice: BackupRestoreScope) {
    val parsed = pendingRestore ?: return
    val restoreFn = onRestoreUnifiedBackup ?: return
    pendingRestore = null
    isBackupBusy = true
    scope.launch {
      val outcome = runCatching { restoreFn(parsed, choice) }.getOrElse { err ->
        UnifiedBackupRestoreOutcome(
          success = false,
          scope = choice,
          format = parsed.format,
          error = UnifiedBackupError.RestoreRolledBack("unknown", err.message),
        )
      }
      isBackupBusy = false
      snackbarHostState.currentSnackbarData?.dismiss()
      val msg = when {
        outcome.success && choice == BackupRestoreScope.AURA_ONLY -> strings.restoreAuraSuccessMsg
        outcome.success -> strings.pro.settingsBackupImportSuccess
        outcome.error is UnifiedBackupError.AuraSectionNotAvailable -> strings.restoreAuraMissingError
        outcome.error is UnifiedBackupError.RestoreRolledBack -> strings.restoreRolledBackError
        else -> strings.restoreCorruptedError
      }
      snackbarHostState.showSnackbar(msg)
    }
  }

  pendingRestore?.let { parsed ->
    AlertDialog(
      onDismissRequest = { pendingRestore = null },
      shape = RoundedCornerShape(24.dp),
      containerColor = palette.dialogSurface,
      titleContentColor = palette.textPrimary,
      textContentColor = palette.textSecondary,
      modifier = Modifier.testTag("settings_restore_choice_dialog"),
      title = {
        Text(
          text = strings.restoreDialogTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          val isLegacy = parsed.format == UnifiedBackupFormat.LEGACY_GENERAL_V1
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.innerPillFill,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            onClick = { performRestoreChoice(BackupRestoreScope.FULL_APP) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_restore_full_btn"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = strings.restoreFullAppOption,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
              )
              Text(
                text = if (isLegacy) strings.restoreFullLegacySubtitle else strings.restoreFullAppSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.innerPillFill,
            border = BorderStroke(
              1.dp,
              if (parsed.hasAuraSection) palette.cardBorderBrush else androidx.compose.ui.graphics.SolidColor(palette.textSecondary.copy(alpha = 0.2f)),
            ),
            enabled = parsed.hasAuraSection,
            onClick = { performRestoreChoice(BackupRestoreScope.AURA_ONLY) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_restore_aura_btn"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = strings.restoreAuraOnlyOption,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (parsed.hasAuraSection) palette.textPrimary else palette.textSecondary.copy(alpha = 0.6f),
              )
              Text(
                text = if (parsed.hasAuraSection) strings.restoreAuraOnlySubtitle else strings.restoreAuraMissingError,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary.copy(alpha = if (parsed.hasAuraSection) 1f else 0.7f),
              )
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(
          onClick = { pendingRestore = null },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.cancel, color = palette.textSecondary)
        }
      },
    )
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      shape = RoundedCornerShape(26.dp),
      containerColor = palette.dialogSurface,
      titleContentColor = palette.textPrimary,
      textContentColor = palette.textSecondary,
      modifier = Modifier.testTag("settings_about_dialog"),
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = palette.innerPillFill,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
            modifier = Modifier.size(48.dp),
          ) {
            Image(
              painter = painterResource(R.drawable.circle_logo),
              contentDescription = strings.appName,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .padding(4.dp)
                .clip(CircleShape),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "SONVA • ${strings.appName}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
            )
            Text(
              text = String.format(
                Locale.getDefault(),
                strings.pro.settingsAboutVersionFmt,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
              ),
              style = MaterialTheme.typography.labelMedium,
              color = accent,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.pro.settingsAboutBody,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
          )
          AboutInfoDetailBlock(
            label = strings.pro.settingsAboutPrivacyLabel,
            value = strings.pro.settingsAboutPrivacyValue,
            palette = palette,
            accent = SonvaSuccessGreen,
          )
          AboutInfoDetailBlock(
            label = strings.pro.settingsAboutAudioEngineLabel,
            value = strings.pro.settingsAboutAudioEngineValue,
            palette = palette,
            accent = accent,
          )
          AboutInfoDetailBlock(
            label = strings.pro.settingsAboutFeaturesLabel,
            value = strings.pro.settingsAboutFeaturesValue,
            palette = palette,
            accent = SonvaAuraVioletSoft,
          )
          AboutInfoDetailBlock(
            label = strings.pro.settingsAboutPlatformLabel,
            value = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • ${BuildConfig.APPLICATION_ID}",
            palette = palette,
            accent = accent,
          )
          Text(
            text = strings.pro.settingsAboutCopyright,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary.copy(alpha = 0.78f),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showAboutDialog = false
            launchApkShare()
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(strings.shareApp, color = accent, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(
          onClick = { showAboutDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.done, color = palette.textSecondary)
        }
      },
    )
  }

  SettingsSubpageScaffold(
    title = strings.pro.settingsEntryBackupAboutTitle,
    onBack = onBack,
    snackbarHostState = snackbarHostState,
  ) { subPalette ->
    val copy = remember(strings.language) { settingsSubpageCopyFor(strings.language) }

    // 1. Backup & Restore Card with included-data summary pills
    SonvaSubpageCard(palette = subPalette) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.Backup,
          accent = accent,
          boxSize = 46.dp,
          iconSize = 22.dp,
          cornerRadius = 14.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(strings.pro.settingsBackupTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = subPalette.textPrimary)
          Spacer(Modifier.height(2.dp))
          Text(strings.unifiedBackupIncludesSubtitle, style = MaterialTheme.typography.bodySmall, color = subPalette.textSecondary)
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = copy.backupIncludesLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = subPalette.textSecondary,
        )
        PegelWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
          listOf(
            copy.backupChipTheme,
            copy.backupChipPlaylists,
            copy.backupChipFavorites,
            copy.backupChipLyrics,
            copy.backupChipPlayback,
            strings.unifiedBackupChipAura,
            strings.unifiedBackupChipResonance,
          ).forEach { chipLabel ->
            SonvaSettingsMiniPill(text = chipLabel, palette = subPalette)
          }
        }
        Text(
          text = strings.unifiedBackupExcludedNote,
          style = MaterialTheme.typography.bodySmall,
          color = subPalette.textSecondary.copy(alpha = 0.85f),
          modifier = Modifier.testTag("settings_backup_excluded_note"),
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          enabled = exportAvailable && !isBackupBusy,
          onClick = {
            val fileName = "sonva_backup_${System.currentTimeMillis()}.json"
            exportBackupLauncher.launch(fileName)
          },
          colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = subPalette.accentOnPrimary),
          shape = SonvaActionPillShape,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("settings_backup_export_btn"),
        ) {
          if (isBackupBusy) {
            CircularProgressIndicator(
              color = subPalette.accentOnPrimary,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.unifiedBackupCreateBtn, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
        }
        OutlinedButton(
          enabled = importAvailable && !isBackupBusy,
          onClick = {
            importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
          },
          colors = ButtonDefaults.outlinedButtonColors(containerColor = subPalette.secondaryButtonFill, contentColor = subPalette.textPrimary),
          border = BorderStroke(1.dp, subPalette.cardBorderBrush),
          shape = SonvaActionPillShape,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("settings_backup_import_btn"),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(strings.pro.settingsImportBackupBtn, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }

    // 2. Share App Card
    SonvaSubpageCard(palette = subPalette) {
      SettingsRowItem(
        icon = Icons.Rounded.Share,
        title = strings.shareApp,
        subtitle = "SONVA • APK",
        palette = subPalette,
        testTag = "settings_share_app_tile",
        isBusy = isPreparingApkShare,
        onClick = { launchApkShare() },
      )
    }

    // 3. Expanded About SONVA Showcase Card
    SonvaSubpageCard(palette = subPalette) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .clickable { showAboutDialog = true }
          .padding(vertical = 8.dp, horizontal = 4.dp)
          .testTag("settings_about_tile"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = subPalette.innerPillFill,
          border = BorderStroke(1.2.dp, accent.copy(alpha = 0.42f)),
          modifier = Modifier.size(68.dp),
        ) {
          Image(
            painter = painterResource(R.drawable.circle_logo),
            contentDescription = strings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .padding(6.dp)
              .clip(CircleShape),
          )
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = strings.aboutSonva,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = subPalette.textPrimary,
          )
          Text(
            text = strings.pro.settingsAboutTagline,
            style = MaterialTheme.typography.bodySmall,
            color = subPalette.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        PegelWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
          SonvaSettingsMiniPill(
            text = String.format(
              Locale.getDefault(),
              strings.pro.settingsAboutVersionFmt,
              BuildConfig.VERSION_NAME,
              BuildConfig.VERSION_CODE,
            ),
            palette = subPalette,
            tint = accent,
          )
          SonvaSettingsMiniPill(
            text = strings.pro.settingsAboutChipDsp,
            palette = subPalette,
          )
          SonvaSettingsMiniPill(
            text = strings.pro.settingsAboutChipOffline,
            palette = subPalette,
            tint = SonvaSuccessGreen,
          )
          SonvaSettingsMiniPill(
            text = strings.pro.settingsAboutChipNoAds,
            palette = subPalette,
          )
        }

        AboutInfoDetailBlock(
          label = strings.pro.settingsAboutPlatformLabel,
          value = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • ${BuildConfig.APPLICATION_ID}",
          palette = subPalette,
          accent = accent,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.pro.settingsAboutCopyright,
            style = MaterialTheme.typography.labelSmall,
            color = subPalette.textSecondary.copy(alpha = 0.78f),
          )
          SonvaTrailingChevronBadge(palette = subPalette)
        }
      }
    }
  }
}

@Composable
private fun AboutInfoDetailBlock(
  label: String,
  value: String,
  palette: SettingsChromePalette,
  accent: Color,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.innerPillFill,
    border = BorderStroke(1.dp, palette.cardBorderBrush),
    tonalElevation = 0.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textPrimary.copy(alpha = 0.90f),
      )
    }
  }
}
