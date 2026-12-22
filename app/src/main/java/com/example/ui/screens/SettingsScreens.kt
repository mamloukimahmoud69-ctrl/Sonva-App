package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.HiddenVaultLockState
import com.example.data.model.SonvaThemeMode
import com.example.security.HiddenVaultCrypto
import com.example.ui.components.GlassCard
import com.example.ui.components.SonvaBrandHeader
import com.example.ui.components.rememberSonvaBevelGlassStyle
import com.example.ui.components.sonvaActionPillFill
import com.example.ui.components.sonvaBackButtonBorder
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.pegel.PegelWrapRow
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaAccentTeal
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
  language: AppLanguage,
  themeMode: SonvaThemeMode,
  audioCount: Int = 0,
  videoCount: Int = 0,
  vaultLockState: HiddenVaultLockState = HiddenVaultLockState(),
  onOpenAppearance: () -> Unit,
  onOpenLibraryStorage: () -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenPlaybackVideo: () -> Unit,
  onOpenAura: () -> Unit,
  onOpenNotificationSettings: () -> Unit,
  onOpenPrivacySecurity: () -> Unit,
  onOpenBackupAbout: () -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }
  val meta = remember(language) { settingsHubMetaCopyFor(language) }

  val themeLabel = when (themeMode) {
    SonvaThemeMode.SYSTEM -> strings.themeSystem
    SonvaThemeMode.DARK -> strings.themeDark
    SonvaThemeMode.LIGHT -> strings.themeLight
    SonvaThemeMode.COLORFUL -> strings.themeColorfulShort
  }

  SonvaSettingsThemeScope(isArabic = strings.isArabic) {
    SettingsAmbientBackdrop {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding(),
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.CenterHorizontally)
            .verticalScroll(rememberScrollState())
            .testTag("settings_hub_card"),
        ) {
          SonvaBrandHeader(
            subtitle = meta.heroSubtitle,
            greeting = strings.settings,
            trailingIcon = if (strings.isArabic) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
            trailingContentDescription = stringResource(R.string.cd_back),
            trailingTestTag = "appbar_back_button",
            trailingBorder = sonvaBackButtonBorder(glass),
            onTrailingClick = onBack,
          )

          BoxWithConstraints(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            val isCompactScreen = maxWidth < 330.dp
            val cardGap = if (isCompactScreen) 8.dp else 10.dp

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Row 1: Two side-by-side compact Bento cards (1. Appearance & Language, 2. Library & Storage)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(cardGap),
              ) {
                // 1. Appearance & Language
                SettingsCompactBentoCard(
                  icon = Icons.Rounded.Palette,
                  title = strings.pro.settingsEntryAppearanceTitle,
                  subtitle = "$themeLabel • ${meta.appearanceCompactDesc}",
                  palette = palette,
                  accent = accent,
                  testTag = "settings_entry_appearance",
                  onClick = onOpenAppearance,
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                ) {
                  PegelWrapRow(
                    horizontalSpacing = 5.dp,
                    verticalSpacing = 5.dp,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                      modifier = Modifier.padding(vertical = 3.dp),
                    ) {
                      MiniColorSwatchDot(color = accent, isPrimary = true)
                      MiniColorSwatchDot(color = SonvaAuraViolet, isPrimary = false)
                      MiniColorSwatchDot(color = SonvaAccentTeal, isPrimary = false)
                    }
                    SonvaSettingsMiniPill(
                      text = language.displayLabel,
                      palette = palette,
                    )
                  }
                }

                // 2. Library & Storage
                SettingsCompactBentoCard(
                  icon = Icons.Rounded.FolderCopy,
                  title = strings.pro.settingsEntryLibraryTitle,
                  subtitle = meta.libraryCompactDesc,
                  palette = palette,
                  accent = accent,
                  testTag = "settings_entry_library",
                  onClick = onOpenLibraryStorage,
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                ) {
                  if (isCompactScreen) {
                    SonvaSettingsMiniPill(
                      text = "$audioCount • $videoCount",
                      palette = palette,
                      leadingContent = {
                        Icon(
                          imageVector = Icons.Rounded.MusicNote,
                          contentDescription = null,
                          tint = palette.textSecondary,
                          modifier = Modifier.size(12.dp),
                        )
                      },
                    )
                  } else {
                    SonvaSettingsMiniPill(
                      text = String.format(
                        Locale.getDefault(),
                        meta.libraryCountPillFmt,
                        audioCount,
                        videoCount,
                      ),
                      palette = palette,
                      leadingContent = {
                        Icon(
                          imageVector = Icons.Rounded.Videocam,
                          contentDescription = null,
                          tint = palette.textSecondary,
                          modifier = Modifier.size(12.dp),
                        )
                      },
                    )
                  }
                }
              }

              // 3. Audio & Sound Effects — Featured Hero Card with Dual Waveform Visual
              SettingsAudioHeroCard(
                title = strings.pro.settingsEntryAudioTitle,
                subtitle = strings.pro.settingsEqShortcutSubtitle,
                palette = palette,
                accent = accent,
                testTag = "settings_entry_audio",
                onClick = onOpenEqualizer,
              )

              // 4. Playback & Video
              SettingsHubEntryCard(
                icon = Icons.Rounded.PlayCircleOutline,
                title = strings.pro.settingsEntryPlaybackTitle,
                subtitle = strings.pro.settingsEntryPlaybackSubtitle,
                palette = palette,
                accent = accent,
                testTag = "settings_entry_playback",
                onClick = onOpenPlaybackVideo,
                badgeContent = {
                  PegelWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    SonvaSettingsMiniPill(
                      text = meta.playbackResumeBadge,
                      palette = palette,
                      leadingContent = {
                        Icon(
                          imageVector = Icons.Rounded.PlayArrow,
                          contentDescription = null,
                          tint = accent,
                          modifier = Modifier.size(12.dp),
                        )
                      },
                    )
                    SonvaSettingsMiniPill(
                      text = meta.playbackHeadsetBadge,
                      palette = palette,
                      leadingContent = {
                        Icon(
                          imageVector = Icons.Rounded.Headset,
                          contentDescription = null,
                          tint = accent,
                          modifier = Modifier.size(12.dp),
                        )
                      },
                    )
                  }
                },
              )

              // 5. Aura & Personalization — Subtle Violet Distinction (no user avatar card)
              SettingsHubEntryCard(
                icon = Icons.Rounded.AutoAwesome,
                title = strings.pro.settingsEntryAuraTitle,
                subtitle = strings.pro.settingsEntryAuraSubtitle,
                palette = palette,
                accent = SonvaAuraViolet,
                borderBrushOverride = palette.auraBorderBrush,
                overlayBrushOverride = palette.auraSheenBrush,
                testTag = "settings_entry_aura",
                onClick = onOpenAura,
                badgeContent = {
                  SonvaSettingsMiniPill(
                    text = meta.auraLocalBadge,
                    palette = palette,
                    tint = SonvaAuraVioletSoft,
                  )
                },
              )

              // 6. Notifications
              SettingsHubEntryCard(
                icon = Icons.Rounded.Notifications,
                title = strings.notificationsTitle,
                subtitle = strings.pro.settingsEntryNotificationsSubtitle,
                palette = palette,
                accent = accent,
                testTag = "settings_entry_notifications",
                onClick = onOpenNotificationSettings,
                badgeContent = {
                  SonvaSettingsMiniPill(
                    text = meta.notifBadge,
                    palette = palette,
                    leadingContent = {
                      Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp),
                      )
                    },
                  )
                },
              )

              // 7. Privacy & Security
              val isPinSet = vaultLockState.isPinConfigured
              SettingsHubEntryCard(
                icon = Icons.Rounded.Lock,
                title = strings.pro.settingsEntryPrivacyTitle,
                subtitle = if (isPinSet) {
                  strings.pro.settingsVaultStatusConfigured
                } else {
                  strings.pro.settingsVaultStatusUnset
                },
                palette = palette,
                accent = accent,
                testTag = "settings_entry_privacy",
                onClick = onOpenPrivacySecurity,
                badgeContent = {
                  SonvaSettingsMiniPill(
                    text = if (isPinSet) meta.privacySetBadge else meta.privacyUnsetBadge,
                    palette = palette,
                    tint = if (isPinSet) SonvaSuccessGreen else accent,
                  )
                },
              )

              // 8. Backup & About
              SettingsHubEntryCard(
                icon = Icons.Rounded.Backup,
                title = strings.pro.settingsEntryBackupAboutTitle,
                subtitle = strings.pro.settingsEntryBackupAboutSubtitle,
                palette = palette,
                accent = accent,
                testTag = "settings_entry_backup_about",
                onClick = onOpenBackupAbout,
                badgeContent = {
                  SonvaSettingsMiniPill(
                    text = String.format(
                      Locale.getDefault(),
                      meta.versionBadgeFmt,
                      BuildConfig.VERSION_NAME,
                      BuildConfig.VERSION_CODE,
                    ),
                    palette = palette,
                  )
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniColorSwatchDot(
  color: Color,
  isPrimary: Boolean,
) {
  Box(
    modifier = Modifier
      .width(if (isPrimary) 18.dp else 14.dp)
      .height(10.dp)
      .clip(RoundedCornerShape(4.dp))
      .background(color)
      .border(
        width = 0.8.dp,
        color = Color.White.copy(alpha = if (isPrimary) 0.45f else 0.16f),
        shape = RoundedCornerShape(4.dp),
      ),
  )
}

@Composable
private fun SettingsCompactBentoCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  palette: SettingsChromePalette,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  footer: @Composable () -> Unit,
) {
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = palette.cardBorderBrush,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    modifier = modifier
      .heightIn(min = 148.dp)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 13.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        SonvaSettingsIconBadge(
          icon = icon,
          accent = accent,
          boxSize = 46.dp,
          iconSize = 22.dp,
          cornerRadius = 14.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(10.dp))
      footer()
    }
  }
}

@Composable
private fun SettingsAudioHeroCard(
  title: String,
  subtitle: String,
  palette: SettingsChromePalette,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val heroBorder = remember(palette.cardBorderBrush, accent) {
    Brush.verticalGradient(
      colorStops = arrayOf(
        0.00f to accent.copy(alpha = 0.28f),
        0.55f to Color.White.copy(alpha = 0.09f),
        1.00f to SonvaAuraViolet.copy(alpha = 0.16f),
      ),
    )
  }
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = heroBorder,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(22.dp),
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 136.dp)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 15.dp, bottom = 10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        SonvaSettingsIconBadge(
          icon = Icons.Rounded.GraphicEq,
          accent = accent,
          boxSize = 50.dp,
          iconSize = 24.dp,
          cornerRadius = 15.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(3.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        SonvaTrailingChevronBadge(palette = palette)
      }
      Spacer(Modifier.height(10.dp))
      SonvaAudioWaveformBanner(
        primaryAccent = accent,
        secondaryAccent = SonvaAuraVioletSoft,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .padding(horizontal = 6.dp),
      )
    }
  }
}

@Composable
internal fun SonvaSettingsIconBadge(
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
  boxSize: Dp = 44.dp,
  iconSize: Dp = 21.dp,
  cornerRadius: Dp = 14.dp,
) {
  val glass = LocalSonvaGlass.current
  val bevelStyle = rememberSonvaBevelGlassStyle(glass)
  val badgeShape = RoundedCornerShape(cornerRadius)
  val innerShape = RoundedCornerShape((cornerRadius - 4.dp).coerceAtLeast(8.dp))
  Box(
    modifier = modifier
      .size(boxSize)
      .clip(badgeShape)
      .background(sonvaActionPillFill(glass))
      .background(accent.copy(alpha = if (glass.isLight) 0.11f else 0.13f))
      .background(bevelStyle.bevelBrush)
      .border(1.dp, accent.copy(alpha = if (glass.isLight) 0.28f else 0.36f), badgeShape),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size((boxSize - 10.dp).coerceAtLeast(24.dp))
        .border(0.75.dp, accent.copy(alpha = if (glass.isLight) 0.16f else 0.20f), innerShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
internal fun SonvaTrailingChevronBadge(
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.size(28.dp),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = palette.mutedChevron,
      modifier = Modifier.size(23.dp),
    )
  }
}

@Composable
private fun SettingsHubEntryCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  palette: SettingsChromePalette,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  borderBrushOverride: Brush? = null,
  overlayBrushOverride: Brush? = null,
  badgeContent: (@Composable () -> Unit)? = null,
) {
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = borderBrushOverride ?: palette.cardBorderBrush,
    overlayBrush = overlayBrushOverride ?: palette.cardSheenBrush,
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 82.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 15.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      SonvaSettingsIconBadge(
        icon = icon,
        accent = accent,
        boxSize = 48.dp,
        iconSize = 22.dp,
        cornerRadius = 14.dp,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (badgeContent != null) {
          Spacer(Modifier.height(8.dp))
          badgeContent()
        }
      }
      SonvaTrailingChevronBadge(palette = palette)
    }
  }
}

@Composable
internal fun SettingsSectionLabel(title: String, color: Color) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = color,
    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
  )
}

@Composable
internal fun SettingsSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  palette: SettingsChromePalette,
  accent: Color,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  val glass = LocalSonvaGlass.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    SonvaSettingsIconBadge(
      icon = icon,
      accent = accent,
      boxSize = 42.dp,
      iconSize = 20.dp,
      cornerRadius = 13.dp,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = palette.accentOnPrimary,
        checkedTrackColor = accent,
        checkedBorderColor = accent,
        uncheckedThumbColor = palette.textSecondary,
        uncheckedTrackColor = palette.innerPillFill,
        uncheckedBorderColor = glass.cardBorder,
      ),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
internal fun SettingsRowItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  palette: SettingsChromePalette,
  testTag: String,
  isBusy: Boolean = false,
  onClick: () -> Unit,
) {
  val accent = MaterialTheme.colorScheme.primary
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(enabled = !isBusy, onClick = onClick)
      .padding(vertical = 4.dp, horizontal = 2.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SonvaSettingsIconBadge(
      icon = icon,
      accent = accent,
      boxSize = 42.dp,
      iconSize = 20.dp,
      cornerRadius = 13.dp,
    )
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary,
      )
    }
    Spacer(Modifier.width(8.dp))
    if (isBusy) {
      CircularProgressIndicator(
        color = accent,
        strokeWidth = 2.dp,
        modifier = Modifier.size(18.dp),
      )
    } else {
      SonvaTrailingChevronBadge(palette = palette)
    }
  }
}

@Composable
internal fun SetupVaultPinDialog(
  palette: SettingsChromePalette,
  accent: Color,
  onDismiss: () -> Unit,
  onConfirmPin: suspend (String) -> Boolean,
) {
  val strings = LocalSonvaStrings.current
  val scope = rememberCoroutineScope()
  var newPin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var busy by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(26.dp),
    containerColor = palette.dialogSurface,
    titleContentColor = palette.textPrimary,
    textContentColor = palette.textSecondary,
    modifier = Modifier.testTag("settings_setup_pin_dialog"),
    title = { Text(strings.vaultSetupTitle, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.vaultSetupSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        OutlinedTextField(
          value = newPin,
          onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
          label = { Text(strings.vaultNewPinLabel) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth().testTag("settings_setup_pin_input"),
        )
        OutlinedTextField(
          value = confirmPin,
          onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
          label = { Text(strings.vaultConfirmNewPinLabel) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth().testTag("settings_setup_pin_confirm"),
        )
        if (errorMsg != null) {
          Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = !busy,
        onClick = {
          if (!HiddenVaultCrypto.isValidPinFormat(newPin)) {
            errorMsg = strings.vaultSetupSubtitle
            return@TextButton
          }
          if (newPin != confirmPin) {
            errorMsg = strings.vaultPinMismatch
            return@TextButton
          }
          busy = true
          scope.launch {
            val ok = onConfirmPin(newPin)
            busy = false
            if (!ok) errorMsg = strings.vaultKeystoreCorruptedTitle
          }
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("settings_setup_pin_save"),
      ) {
        Text(strings.save, color = accent, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(strings.cancel, color = palette.textSecondary)
      }
    },
  )
}
