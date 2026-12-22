package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.CacheStorageStats
import com.example.data.model.SonvaThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.rememberSonvaBevelGlassStyle
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaAccentTeal
import kotlin.math.roundToInt

/**
 * Distributes child blocks evenly across available height on tall viewports while keeping a
 * guaranteed minimum gap when the container shrinks and scrolls on compact screens.
 */
internal fun sonvaFillOrScrollArrangement(minGap: Dp = 12.dp): Arrangement.Vertical =
  object : Arrangement.Vertical {
    override val spacing: Dp = minGap

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
      if (sizes.isEmpty()) return
      if (sizes.size == 1) {
        outPositions[0] = 0
        return
      }
      val minGapPx = minGap.roundToPx()
      var contentSum = 0
      for (i in sizes.indices) contentSum += sizes[i]
      val minTotal = contentSum + minGapPx * (sizes.size - 1)
      val gap = if (totalSize > minTotal) {
        (totalSize - contentSum).toFloat() / (sizes.size - 1)
      } else {
        minGapPx.toFloat()
      }
      var cursor = 0f
      for (i in sizes.indices) {
        outPositions[i] = cursor.roundToInt()
        cursor += sizes[i] + gap
      }
    }
  }

internal data class SettingsSubpageCopy(
  val previewBadge: String,
  val previewTitle: String,
  val previewSubtitle: String,
  val audioTracksLabel: String,
  val videosLabel: String,
  val allClipsShown: String,
  val cacheAlbumArt: String,
  val cacheVideoThumbs: String,
  val cacheTrimTemp: String,
  val cacheWaveforms: String,
  val cacheWaveformsCountFmt: String,
  val audioSectionLabel: String,
  val videoSectionLabel: String,
  val stateOn: String,
  val stateOff: String,
  val vaultAesTitle: String,
  val vaultAesSubtitle: String,
  val vaultOfflineTitle: String,
  val vaultOfflineSubtitle: String,
  val backupIncludesLabel: String,
  val backupChipTheme: String,
  val backupChipPlaylists: String,
  val backupChipFavorites: String,
  val backupChipLyrics: String,
  val backupChipPlayback: String,
  val notifEchoTip: String,
)

internal fun settingsSubpageCopyFor(language: AppLanguage): SettingsSubpageCopy = when (language) {
  AppLanguage.AR -> SettingsSubpageCopy(
    previewBadge = "معاينة مباشرة",
    previewTitle = "مظهر SONVA",
    previewSubtitle = "تحديث فوري للألوان والسمة واللغة",
    audioTracksLabel = "مقاطع صوتية",
    videosLabel = "فيديوهات",
    allClipsShown = "جميع المقاطع معروضة حالياً",
    cacheAlbumArt = "أغلفة الألبومات",
    cacheVideoThumbs = "مصغّرات الفيديو",
    cacheTrimTemp = "ملفات القص المؤقتة",
    cacheWaveforms = "الموجات الصوتية",
    cacheWaveformsCountFmt = "%d محفوظة",
    audioSectionLabel = "تشغيل الصوت",
    videoSectionLabel = "تشغيل الفيديو",
    stateOn = "مفعّل",
    stateOff = "متوقف",
    vaultAesTitle = "تشفير AES محلي",
    vaultAesSubtitle = "مفاتيح الحماية تُحفظ داخل Android Keystore",
    vaultOfflineTitle = "خصوصية 100% محلية",
    vaultOfflineSubtitle = "بدون سحابة أو تتبّع أو رفع ملفات",
    backupIncludesLabel = "تشمل النسخة الاحتياطية",
    backupChipTheme = "المظهر واللون",
    backupChipPlaylists = "قوائم التشغيل",
    backupChipFavorites = "المفضلة",
    backupChipLyrics = "الكلمات",
    backupChipPlayback = "التشغيل",
    notifEchoTip = "يرسل Echo تنبيهاً محلياً فقط عند إضافة ملفات صوتية جديدة إلى جهازك.",
  )
  AppLanguage.EN -> SettingsSubpageCopy(
    previewBadge = "Live Preview",
    previewTitle = "SONVA Look",
    previewSubtitle = "Instant theme, accent & language feedback",
    audioTracksLabel = "Audio Tracks",
    videosLabel = "Videos",
    allClipsShown = "All clips are currently shown",
    cacheAlbumArt = "Album artwork",
    cacheVideoThumbs = "Video thumbnails",
    cacheTrimTemp = "Trim temp files",
    cacheWaveforms = "Waveforms",
    cacheWaveformsCountFmt = "%d cached",
    audioSectionLabel = "Audio Playback",
    videoSectionLabel = "Video Playback",
    stateOn = "On",
    stateOff = "Off",
    vaultAesTitle = "Local AES Encryption",
    vaultAesSubtitle = "Protected inside Android Keystore",
    vaultOfflineTitle = "100% On-Device",
    vaultOfflineSubtitle = "No cloud, no tracking, no uploads",
    backupIncludesLabel = "Backup includes",
    backupChipTheme = "Theme & Accent",
    backupChipPlaylists = "Playlists",
    backupChipFavorites = "Favorites",
    backupChipLyrics = "Lyrics",
    backupChipPlayback = "Playback",
    notifEchoTip = "Echo only notifies locally when new audio files are added to your device.",
  )
  AppLanguage.FR -> SettingsSubpageCopy(
    previewBadge = "Aperçu en direct",
    previewTitle = "Style SONVA",
    previewSubtitle = "Mise à jour immédiate du thème et de la langue",
    audioTracksLabel = "Pistes audio",
    videosLabel = "Vidéos",
    allClipsShown = "Tous les clips sont affichés",
    cacheAlbumArt = "Pochettes d'album",
    cacheVideoThumbs = "Miniatures vidéo",
    cacheTrimTemp = "Fichiers temporaires",
    cacheWaveforms = "Formes d'onde",
    cacheWaveformsCountFmt = "%d en cache",
    audioSectionLabel = "Lecture audio",
    videoSectionLabel = "Lecture vidéo",
    stateOn = "Activé",
    stateOff = "Désactivé",
    vaultAesTitle = "Chiffrement AES local",
    vaultAesSubtitle = "Clés protégées par Android Keystore",
    vaultOfflineTitle = "100 % hors ligne",
    vaultOfflineSubtitle = "Sans cloud, sans suivi ni envoi",
    backupIncludesLabel = "Contenu de la sauvegarde",
    backupChipTheme = "Thème et couleur",
    backupChipPlaylists = "Listes",
    backupChipFavorites = "Favoris",
    backupChipLyrics = "Paroles",
    backupChipPlayback = "Lecture",
    notifEchoTip = "Echo envoie uniquement une alerte locale lors de l'ajout de nouveaux fichiers audio.",
  )
}

@Composable
internal fun AppearanceLivePreviewCard(
  themeMode: SonvaThemeMode,
  themeLabel: String,
  language: AppLanguage,
  accent: Color,
  palette: SettingsChromePalette,
  copy: SettingsSubpageCopy,
) {
  val glass = LocalSonvaGlass.current
  val effectiveThemeMode = themeMode.resolveEffective(isSystemInDarkTheme())
  val previewBg = remember(effectiveThemeMode, accent) {
    when (effectiveThemeMode) {
      SonvaThemeMode.LIGHT -> Brush.linearGradient(
        listOf(Color(0xFFF6F8FC), accent.copy(alpha = 0.14f), Color(0xFFEAEFF8))
      )
      SonvaThemeMode.SYSTEM,
      SonvaThemeMode.DARK -> Brush.linearGradient(
        listOf(Color(0xFF10131C), accent.copy(alpha = 0.18f), Color(0xFF0A0D14))
      )
      SonvaThemeMode.COLORFUL -> Brush.linearGradient(
        listOf(accent.copy(alpha = 0.34f), Color(0xFF161A2E), SonvaAuraViolet.copy(alpha = 0.28f))
      )
    }
  }
  val previewTitleColor = if (effectiveThemeMode == SonvaThemeMode.LIGHT) Color(0xFF0F172A) else Color.White
  val previewMutedColor = if (effectiveThemeMode == SonvaThemeMode.LIGHT) {
    Color(0xFF334155).copy(alpha = 0.80f)
  } else {
    Color.White.copy(alpha = 0.72f)
  }

  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = palette.cardBorderBrush,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SonvaSettingsIconBadge(
            icon = Icons.Rounded.Palette,
            accent = accent,
            boxSize = 40.dp,
            iconSize = 19.dp,
            cornerRadius = 12.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = copy.previewTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = copy.previewSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = palette.textSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        SonvaSettingsMiniPill(
          text = copy.previewBadge,
          palette = palette,
          tint = accent,
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 126.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(previewBg)
          .border(1.dp, accent.copy(alpha = if (glass.isLight) 0.28f else 0.36f), RoundedCornerShape(18.dp))
          .padding(14.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.22f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "SONVA",
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 1.4.sp),
                fontWeight = FontWeight.Bold,
                color = previewTitleColor,
              )
              Text(
                text = "$themeLabel • ${language.displayLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = previewMutedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accent),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = palette.accentOnPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          SonvaAudioWaveformBanner(
            primaryAccent = accent,
            secondaryAccent = SonvaAuraVioletSoft,
            modifier = Modifier
              .fillMaxWidth()
              .height(38.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun LibraryStatBentoCard(
  icon: ImageVector,
  count: Int,
  label: String,
  accent: Color,
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = palette.cardBorderBrush,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.heightIn(min = 128.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      SonvaSettingsIconBadge(
        icon = icon,
        accent = accent,
        boxSize = 44.dp,
        iconSize = 21.dp,
        cornerRadius = 13.dp,
      )
      Spacer(Modifier.height(10.dp))
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          maxLines = 1,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = palette.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun CacheStorageBreakdownSection(
  cacheStats: CacheStorageStats,
  accent: Color,
  palette: SettingsChromePalette,
  copy: SettingsSubpageCopy,
) {
  val context = LocalContext.current
  val totalSafe = cacheStats.totalBytes.coerceAtLeast(1L).toFloat()
  val artFraction = (cacheStats.albumArtBytes / totalSafe).coerceIn(0f, 1f)
  val thumbFraction = (cacheStats.videoThumbBytes / totalSafe).coerceIn(0f, 1f)
  val tempFraction = (cacheStats.trimTempBytes / totalSafe).coerceIn(0f, 1f)

  val artText = remember(cacheStats.albumArtBytes) { Formatter.formatShortFileSize(context, cacheStats.albumArtBytes) }
  val thumbText = remember(cacheStats.videoThumbBytes) { Formatter.formatShortFileSize(context, cacheStats.videoThumbBytes) }
  val tempText = remember(cacheStats.trimTempBytes) { Formatter.formatShortFileSize(context, cacheStats.trimTempBytes) }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Proportional horizontal storage bar
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(50))
        .background(palette.innerPillFill),
    ) {
      if (cacheStats.totalBytes > 0L) {
        Row(modifier = Modifier.fillMaxSize()) {
          if (artFraction > 0.01f) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .weight(artFraction)
                .background(accent),
            )
          }
          if (thumbFraction > 0.01f) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .weight(thumbFraction)
                .background(SonvaAuraViolet),
            )
          }
          if (tempFraction > 0.01f) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .weight(tempFraction)
                .background(SonvaAccentTeal),
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CacheMiniMetricTile(
        dotColor = accent,
        label = copy.cacheAlbumArt,
        value = artText,
        palette = palette,
        modifier = Modifier.weight(1f),
      )
      CacheMiniMetricTile(
        dotColor = SonvaAuraViolet,
        label = copy.cacheVideoThumbs,
        value = thumbText,
        palette = palette,
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CacheMiniMetricTile(
        dotColor = SonvaAccentTeal,
        label = copy.cacheTrimTemp,
        value = tempText,
        palette = palette,
        modifier = Modifier.weight(1f),
      )
      CacheMiniMetricTile(
        dotColor = SonvaSuccessGreen,
        label = copy.cacheWaveforms,
        value = String.format(copy.cacheWaveformsCountFmt, cacheStats.waveformEntryCount),
        palette = palette,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun CacheMiniMetricTile(
  dotColor: Color,
  label: String,
  value: String,
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.innerPillFill,
    border = BorderStroke(1.dp, palette.cardBorderBrush),
    tonalElevation = 0.dp,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun VideoResizePreviewTile(
  modeIndex: Int,
  label: String,
  selected: Boolean,
  accent: Color,
  palette: SettingsChromePalette,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalSonvaGlass.current
  val bevelStyle = rememberSonvaBevelGlassStyle(glass)
  val tileShape = RoundedCornerShape(16.dp)
  val frameColor = if (selected) accent else palette.textSecondary.copy(alpha = 0.45f)

  Surface(
    shape = tileShape,
    color = if (selected) accent.copy(alpha = if (glass.isLight) 0.14f else 0.16f) else palette.innerPillFill,
    border = BorderStroke(
      width = if (selected) 1.5.dp else 1.dp,
      color = if (selected) accent else glass.cardBorder,
    ),
    tonalElevation = 0.dp,
    modifier = modifier
      .heightIn(min = 108.dp)
      .clip(tileShape)
      .semantics { this.selected = selected }
      .clickable(role = Role.Tab, onClick = onClick)
      .testTag(testTag),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(if (selected) Brush.verticalGradient(listOf(accent.copy(alpha = 0.10f), Color.Transparent)) else bevelStyle.bevelBrush)
        .padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Visual aspect-ratio diagram: 0=Fit (letterboxed), 1=Fill (stretched), 2=Zoom (cropped)
      Box(
        modifier = Modifier
          .width(66.dp)
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(if (glass.isLight) Color(0xFFE2E8F0) else Color.Black.copy(alpha = 0.45f))
          .border(1.dp, frameColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        when (modeIndex) {
          0 -> Box(
            modifier = Modifier
              .width(50.dp)
              .height(24.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(frameColor.copy(alpha = 0.35f))
              .border(1.dp, frameColor, RoundedCornerShape(4.dp)),
          )
          1 -> Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(3.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(frameColor.copy(alpha = 0.38f))
              .border(1.dp, frameColor, RoundedCornerShape(5.dp)),
          )
          else -> Box(
            modifier = Modifier
              .width(78.dp)
              .height(44.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(frameColor.copy(alpha = 0.38f))
              .border(1.dp, frameColor, RoundedCornerShape(4.dp)),
          )
        }
      }

      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) accent else palette.textPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun VaultSecurityHighlightCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
) {
  GlassCard(
    fillColor = palette.cardFill,
    borderBrush = palette.cardBorderBrush,
    overlayBrush = palette.cardSheenBrush,
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.heightIn(min = 132.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SonvaSettingsIconBadge(
        icon = icon,
        accent = accent,
        boxSize = 40.dp,
        iconSize = 19.dp,
        cornerRadius = 12.dp,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
