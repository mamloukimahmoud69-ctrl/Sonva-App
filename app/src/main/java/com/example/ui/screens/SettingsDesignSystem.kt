package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.SonvaThemeMode
import com.example.ui.components.rememberSonvaBevelGlassStyle
import com.example.ui.components.sonvaBackButtonBorder
import com.example.ui.theme.LocalSonvaGlass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal val SonvaAuraViolet = Color(0xFF9B72FF)
internal val SonvaAuraVioletSoft = Color(0xFFC48AFF)
internal val SonvaSuccessGreen = Color(0xFF34D399)

internal val IbmPlexSansArabicFamily = FontFamily(
  Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
  Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
  Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
  Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

internal fun sonvaSettingsTypography(isArabic: Boolean): Typography {
  val family = IbmPlexSansArabicFamily
  val bodySmallSize = if (isArabic) 13.sp else 12.5.sp
  val bodySmallLine = if (isArabic) 19.sp else 18.sp
  val labelSmallSize = if (isArabic) 11.5.sp else 11.sp
  val labelSmallLine = if (isArabic) 16.sp else 15.sp
  return Typography(
    displayLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 42.sp,
    ),
    headlineLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 30.sp,
      lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 23.sp,
      lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 21.sp,
      lineHeight = 29.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Bold,
      fontSize = 17.sp,
      lineHeight = 25.sp,
    ),
    titleSmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.5.sp,
      lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = 15.sp,
      lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = 13.5.sp,
      lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Normal,
      fontSize = bodySmallSize,
      lineHeight = bodySmallLine,
    ),
    labelLarge = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.5.sp,
      lineHeight = 19.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = family,
      fontWeight = FontWeight.Medium,
      fontSize = labelSmallSize,
      lineHeight = labelSmallLine,
    ),
  )
}

@Composable
internal fun SonvaSettingsThemeScope(
  isArabic: Boolean,
  content: @Composable () -> Unit,
) {
  val typography = remember(isArabic) { sonvaSettingsTypography(isArabic) }
  MaterialTheme(
    colorScheme = MaterialTheme.colorScheme,
    shapes = MaterialTheme.shapes,
    typography = typography,
    content = content,
  )
}

@Composable
internal fun SettingsAmbientBackdrop(
  modifier: Modifier = Modifier,
  auraEmphasis: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(modifier = modifier.fillMaxSize()) {
    content()
  }
}

@Composable
internal fun SettingsHeroHeader(
  title: String,
  subtitle: String,
  brandTagline: String,
  palette: SettingsChromePalette,
  accent: Color,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = LocalSonvaGlass.current
  val bevelStyle = rememberSonvaBevelGlassStyle(glass)
  val backFill = glass.cardFill
  val wordmarkTint = if (glass.isLight) Color(0xFF0F172A) else Color.White

  Column(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = backFill,
        border = sonvaBackButtonBorder(glass),
        tonalElevation = 0.dp,
        onClick = onBackClick,
        modifier = Modifier
          .size(48.dp)
          .testTag("appbar_back_button"),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(bevelStyle.bevelBrush),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.cd_back),
            tint = glass.textPrimary,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "SONVA",
            style = MaterialTheme.typography.titleMedium.copy(
              letterSpacing = 1.6.sp,
            ),
            fontWeight = FontWeight.Bold,
            color = wordmarkTint,
            maxLines = 1,
          )
          SonvaPulseBrandMark(
            accent = accent,
            modifier = Modifier
              .width(22.dp)
              .height(10.dp),
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = palette.innerPillFill.copy(alpha = if (glass.isLight) 0.92f else 0.80f),
          border = BorderStroke(1.dp, palette.cardBorderBrush),
          tonalElevation = 0.dp,
        ) {
          Text(
            text = brandTagline,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(16.dp))

    Text(
      text = title,
      style = MaterialTheme.typography.headlineLarge,
      fontWeight = FontWeight.Bold,
      color = palette.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = palette.textSecondary,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun SonvaPulseBrandMark(
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val cy = size.height / 2f
    val leftX = size.width * 0.22f
    val rightX = size.width * 0.78f
    val r = size.height * 0.34f
    drawLine(
      color = accent.copy(alpha = 0.85f),
      start = Offset(leftX, cy),
      end = Offset(rightX, cy),
      strokeWidth = size.height * 0.22f,
      cap = StrokeCap.Round,
    )
    drawCircle(color = accent, radius = r, center = Offset(leftX, cy))
    drawCircle(color = lerp(accent, Color.White, 0.22f), radius = r, center = Offset(rightX, cy))
  }
}

@Composable
internal fun SonvaSettingsMiniPill(
  text: String,
  palette: SettingsChromePalette,
  modifier: Modifier = Modifier,
  tint: Color? = null,
  leadingContent: (@Composable () -> Unit)? = null,
) {
  val glass = LocalSonvaGlass.current
  val bg = when {
    tint != null -> tint.copy(alpha = if (glass.isLight) 0.12f else 0.14f)
    else -> palette.innerPillFill.copy(alpha = if (glass.isLight) 0.95f else 0.88f)
  }
  val border = if (tint != null) {
    BorderStroke(1.dp, tint.copy(alpha = if (glass.isLight) 0.30f else 0.38f))
  } else {
    BorderStroke(1.dp, palette.cardBorderBrush)
  }
  val labelColor = tint ?: palette.textSecondary

  Surface(
    shape = RoundedCornerShape(50),
    color = bg,
    border = border,
    tonalElevation = 0.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (leadingContent != null) {
        leadingContent()
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        color = labelColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun SonvaAudioWaveformBanner(
  primaryAccent: Color,
  secondaryAccent: Color = SonvaAuraVioletSoft,
  modifier: Modifier = Modifier,
) {
  val glass = LocalSonvaGlass.current
  val barAlphaBase = if (glass.isLight) 0.16f else 0.22f
  Canvas(modifier = modifier.fillMaxWidth()) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas
    val cy = h * 0.56f

    // Subtle equalizer vertical spectrum bars
    val barCount = 34
    val slotW = w / barCount
    val barW = (slotW * 0.34f).coerceAtLeast(1.5.dp.toPx())
    for (i in 0 until barCount) {
      val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val env = sin(t * PI).toFloat().coerceAtLeast(0.12f)
      val harm = 0.35f + 0.65f * abs(sin(t * PI * 4.5 + 0.4)).toFloat()
      val barH = (h * 0.72f * env * harm).coerceAtLeast(4.dp.toPx())
      val x = i * slotW + (slotW - barW) / 2f
      val barColor = lerp(primaryAccent, secondaryAccent, t).copy(alpha = barAlphaBase * (0.55f + 0.45f * env))
      drawRoundRect(
        color = barColor,
        topLeft = Offset(x, cy - barH / 2f),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
      )
    }

    // Smooth dual sinusoidal waves fading from dynamic accent to Aura violet
    val waveBrush = Brush.horizontalGradient(
      colorStops = arrayOf(
        0.00f to primaryAccent.copy(alpha = 0.35f),
        0.22f to primaryAccent,
        0.58f to lerp(primaryAccent, secondaryAccent, 0.55f),
        0.82f to secondaryAccent,
        1.00f to secondaryAccent.copy(alpha = 0.35f),
      ),
    )

    val steps = 72
    val mainPath = Path()
    val echoPath = Path()
    for (i in 0..steps) {
      val t = i.toFloat() / steps
      val x = t * w
      val env = sin(t * PI).toFloat()
      val y1 = cy + sin(t * PI * 5.2) .toFloat() * (h * 0.28f * (0.45f + 0.55f * env))
      val y2 = cy + sin(t * PI * 4.4 + 1.5).toFloat() * (h * 0.18f * (0.35f + 0.65f * env))
      if (i == 0) {
        mainPath.moveTo(x, y1)
        echoPath.moveTo(x, y2)
      } else {
        mainPath.lineTo(x, y1)
        echoPath.lineTo(x, y2)
      }
    }

    drawPath(
      path = echoPath,
      brush = waveBrush,
      alpha = 0.36f,
      style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
      path = mainPath,
      brush = waveBrush,
      style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

internal data class SettingsHubMetaCopy(
  val heroSubtitle: String,
  val appearanceCompactDesc: String,
  val libraryCompactDesc: String,
  val libraryCountPillFmt: String,
  val playbackResumeBadge: String,
  val playbackHeadsetBadge: String,
  val auraLocalBadge: String,
  val notifBadge: String,
  val privacySetBadge: String,
  val privacyUnsetBadge: String,
  val versionBadgeFmt: String,
)

internal fun settingsHubMetaCopyFor(language: AppLanguage): SettingsHubMetaCopy = when (language) {
  AppLanguage.AR -> SettingsHubMetaCopy(
    heroSubtitle = "تخصيص المظهر والصوت والتشغيل",
    appearanceCompactDesc = "السمة والألوان واللغة",
    libraryCompactDesc = "الفحص والكاش والتصفية",
    libraryCountPillFmt = "%d صوت • %d فيديو",
    playbackResumeBadge = "استكمال تلقائي",
    playbackHeadsetBadge = "السماعة",
    auraLocalBadge = "محلي 100% بدون إنترنت",
    notifBadge = "تنبيهات Echo",
    privacySetBadge = "محمي برمز PIN",
    privacyUnsetBadge = "غير محمي - اضبط PIN",
    versionBadgeFmt = "الإصدار %s (Build %d)",
  )
  AppLanguage.EN -> SettingsHubMetaCopy(
    heroSubtitle = "Tune theme, audio & playback",
    appearanceCompactDesc = "Theme, accent & language",
    libraryCompactDesc = "Scan, cache & filter",
    libraryCountPillFmt = "%d audio • %d videos",
    playbackResumeBadge = "Auto-Resume",
    playbackHeadsetBadge = "Headset",
    auraLocalBadge = "100% On-Device • Offline",
    notifBadge = "Echo Alerts",
    privacySetBadge = "PIN Protected",
    privacyUnsetBadge = "Unset — Set PIN",
    versionBadgeFmt = "Version %s (Build %d)",
  )
  AppLanguage.FR -> SettingsHubMetaCopy(
    heroSubtitle = "Réglages thème, son et lecture",
    appearanceCompactDesc = "Thème, couleur et langue",
    libraryCompactDesc = "Analyse, cache et filtre",
    libraryCountPillFmt = "%d titres • %d vidéos",
    playbackResumeBadge = "Reprise auto",
    playbackHeadsetBadge = "Casque",
    auraLocalBadge = "100 % local • Hors ligne",
    notifBadge = "Alertes Echo",
    privacySetBadge = "Protégé par PIN",
    privacyUnsetBadge = "Non défini — Créer PIN",
    versionBadgeFmt = "Version %s (Build %d)",
  )
}
