package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.BackgroundSettings
import com.example.data.model.NotificationSettings
import com.example.data.model.NotificationToneOption
import com.example.data.model.SonvaThemeMode
import com.example.playback.NewAudioNotificationHelper
import com.example.ui.components.GlassAppBar
import com.example.ui.components.GlassCard
import com.example.ui.components.SonvaActionPillShape
import com.example.ui.components.SonvaOuterGlassFrame
import com.example.ui.components.findActivity
import com.example.ui.components.openAppDetailsSettings
import com.example.ui.components.rememberSonvaBevelGlassStyle
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaGlassTokens
import java.io.File
import kotlin.math.roundToInt

@Immutable
internal data class SettingsChromePalette(
  val cardFill: Color,
  val innerPillFill: Color,
  val border: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val accentOnPrimary: Color,
  val dialogSurface: Color,
  val secondaryButtonFill: Color,
  val cardSheenBrush: Brush,
  val cardBorderBrush: Brush,
  val iconBadgeFill: Color,
  val iconBadgeBorder: Color,
  val mutedChevron: Color,
  val auraBorderBrush: Brush,
  val auraSheenBrush: Brush,
)

internal fun resolveSettingsChromePalette(
  glass: SonvaGlassTokens,
  accent: Color,
): SettingsChromePalette {
  val onAccent = if (accent.luminance() > 0.52f) Color(0xFF0F172A) else Color.White
  return when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> SettingsChromePalette(
      cardFill = Color(0xFFFFFFFF).copy(alpha = 0.80f),
      innerPillFill = Color(0xFFEEF1F6).copy(alpha = 0.78f),
      border = glass.cardBorder,
      textPrimary = glass.textPrimary,
      textSecondary = Color(0xFF475569),
      accentOnPrimary = onAccent,
      dialogSurface = Color(0xFFF8FAFC),
      secondaryButtonFill = Color(0xFFE6EBF3).copy(alpha = 0.82f),
      cardSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.56f),
          0.45f to Color.Transparent,
          1.00f to Color(0xFF0F172A).copy(alpha = 0.03f),
        ),
      ),
      cardBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color(0xFF0F172A).copy(alpha = 0.14f),
          0.50f to Color(0xFF0F172A).copy(alpha = 0.09f),
          1.00f to Color(0xFF0F172A).copy(alpha = 0.06f),
        ),
      ),
      iconBadgeFill = accent.copy(alpha = 0.12f),
      iconBadgeBorder = accent.copy(alpha = 0.28f),
      mutedChevron = Color(0xFF64748B),
      auraBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraViolet.copy(alpha = 0.42f),
          0.55f to SonvaAuraViolet.copy(alpha = 0.24f),
          1.00f to SonvaAuraViolet.copy(alpha = 0.16f),
        ),
      ),
      auraSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraViolet.copy(alpha = 0.08f),
          0.55f to Color.Transparent,
          1.00f to SonvaAuraViolet.copy(alpha = 0.02f),
        ),
      ),
    )
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> SettingsChromePalette(
      cardFill = Color(0xFF14171F).copy(alpha = 0.44f),
      innerPillFill = Color(0xFF1B1F28).copy(alpha = 0.46f),
      border = Color.White.copy(alpha = 0.11f),
      textPrimary = Color(0xFFF6F7FB),
      textSecondary = Color(0xFFB3BBC9),
      accentOnPrimary = onAccent,
      dialogSurface = Color(0xFF14171F),
      secondaryButtonFill = Color(0xFF1B1F28).copy(alpha = 0.56f),
      cardSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.04f),
          0.42f to Color.Transparent,
          1.00f to Color.Black.copy(alpha = 0.12f),
        ),
      ),
      cardBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.17f),
          0.50f to Color.White.copy(alpha = 0.085f),
          1.00f to Color.White.copy(alpha = 0.055f),
        ),
      ),
      iconBadgeFill = accent.copy(alpha = 0.13f),
      iconBadgeBorder = accent.copy(alpha = 0.34f),
      mutedChevron = Color(0xFF94A0B4),
      auraBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraViolet.copy(alpha = 0.40f),
          0.52f to SonvaAuraViolet.copy(alpha = 0.22f),
          1.00f to SonvaAuraViolet.copy(alpha = 0.12f),
        ),
      ),
      auraSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraViolet.copy(alpha = 0.07f),
          0.48f to Color.Transparent,
          1.00f to Color.Black.copy(alpha = 0.10f),
        ),
      ),
    )
    SonvaThemeMode.COLORFUL -> SettingsChromePalette(
      cardFill = Color(0xFF0E1424).copy(alpha = 0.38f),
      innerPillFill = Color(0xFF151E34).copy(alpha = 0.46f),
      border = glass.cardBorder,
      textPrimary = glass.textPrimary,
      textSecondary = glass.textSecondary,
      accentOnPrimary = onAccent,
      dialogSurface = Color(0xFF131B2E),
      secondaryButtonFill = Color.White.copy(alpha = 0.12f),
      cardSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.08f),
          0.44f to Color.Transparent,
          1.00f to Color.Black.copy(alpha = 0.10f),
        ),
      ),
      cardBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.24f),
          0.55f to Color.White.copy(alpha = 0.12f),
          1.00f to Color.White.copy(alpha = 0.08f),
        ),
      ),
      iconBadgeFill = accent.copy(alpha = 0.16f),
      iconBadgeBorder = accent.copy(alpha = 0.34f),
      mutedChevron = glass.textSecondary.copy(alpha = 0.80f),
      auraBorderBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraVioletSoft.copy(alpha = 0.44f),
          0.52f to SonvaAuraViolet.copy(alpha = 0.24f),
          1.00f to SonvaAuraViolet.copy(alpha = 0.12f),
        ),
      ),
      auraSheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to SonvaAuraViolet.copy(alpha = 0.10f),
          0.50f to Color.Transparent,
          1.00f to Color.Black.copy(alpha = 0.08f),
        ),
      ),
    )
  }
}

@Composable
fun BackgroundEditorScreen(
  settings: BackgroundSettings,
  onSave: (pickedUri: Uri?, keepExisting: Boolean, opacity: Float, blur: Float, accentArgb: Long) -> Unit,
  onResetDefault: () -> Unit,
  onBack: () -> Unit,
  themeMode: SonvaThemeMode = LocalSonvaGlass.current.themeMode,
  onActivateColorfulMode: () -> Unit = {},
  onSaveAwait: (suspend (pickedUri: Uri?, keepExisting: Boolean, opacity: Float, blur: Float, accentArgb: Long) -> Boolean)? = null,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  var isSaving by remember { mutableStateOf(false) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var previewBitmapEntry by remember { mutableStateOf<Pair<Any, ImageBitmap>?>(null) }
  var keepExisting by remember(settings.imagePath) { mutableStateOf(settings.imagePath != null) }
  var opacity by remember(settings.opacity) { mutableFloatStateOf(settings.opacity) }
  var blur by remember(settings.blur) { mutableFloatStateOf(settings.blur) }

  // Zero-permission Android Photo Picker (Google Play policy compliant)
  val photoPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      pickedUri = uri
      keepExisting = true
    }
  }

  val existingFile = remember(settings.imagePath, keepExisting) {
    if (keepExisting) {
      settings.imagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    } else null
  }
  val activeImageModel: Any? = pickedUri ?: existingFile
  val hasCustomImage = activeImageModel != null
  val showDefaultColorfulBackdrop = !hasCustomImage && themeMode == SonvaThemeMode.COLORFUL

  LaunchedEffect(activeImageModel) {
    val model = activeImageModel
    if (model == null) {
      previewBitmapEntry = null
      return@LaunchedEffect
    }
    val decoded = withContext(Dispatchers.IO) {
      when (model) {
        is Uri -> runCatching {
          val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          context.contentResolver.openInputStream(model)?.use { BitmapFactory.decodeStream(it, null, bounds) }
          val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
          var sample = 1
          while (maxDim / sample > 1280) sample *= 2
          val opts = BitmapFactory.Options().apply { inSampleSize = sample }
          context.contentResolver.openInputStream(model)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?.asImageBitmap()
        }.getOrNull()
        is File -> runCatching {
          val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          BitmapFactory.decodeFile(model.absolutePath, bounds)
          val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
          var sample = 1
          while (maxDim / sample > 1280) sample *= 2
          BitmapFactory.decodeFile(
            model.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
          )?.asImageBitmap()
        }.getOrNull()
        else -> null
      }
    }
    if (decoded != null) {
      previewBitmapEntry = model to decoded
    }
  }

  val localPreviewBitmap = if (previewBitmapEntry?.first == activeImageModel) {
    previewBitmapEntry?.second
  } else {
    null
  }

  SonvaSettingsThemeScope(isArabic = strings.isArabic) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Live full-bleed reflection of the selected photo (and sliders) directly on the editor page backdrop
      if (hasCustomImage || showDefaultColorfulBackdrop) {
        val backdropMod = Modifier
          .fillMaxSize()
          .let { base -> if (blur > 0.5f) base.blur(blur.dp) else base }
          .testTag("bg_live_page_backdrop")

        if (hasCustomImage) {
          LiveBackgroundImageContent(
            imageModel = activeImageModel,
            localBitmap = localPreviewBitmap,
            contentDescription = null,
            modifier = backdropMod,
          )
        } else {
          Image(
            painter = painterResource(R.drawable.sonva_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = backdropMod,
          )
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = opacity.coerceIn(0.05f, 0.85f))),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  accent.copy(alpha = 0.16f),
                  Color.Transparent,
                  Color.Black.copy(alpha = 0.45f),
                )
              )
            ),
        )
      }

      SettingsAmbientBackdrop {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        ) {
          GlassAppBar(
            title = strings.backgroundEditorTitle,
            subtitle = if (themeMode != SonvaThemeMode.COLORFUL) strings.settingsBgColorfulNote else strings.settings,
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
        val useScrollFallback = maxHeight < 440.dp
        Column(
          modifier = if (useScrollFallback) {
            Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(14.dp)
          } else {
            Modifier
              .fillMaxSize()
              .padding(14.dp)
          },
        ) {
          // Large Rounded Background Preview Box (tap to pick image)
          val previewShape = RoundedCornerShape(20.dp)
          Box(
            modifier = Modifier
              .then(
                if (useScrollFallback) Modifier.height(180.dp) else Modifier.weight(1f)
              )
              .fillMaxWidth()
              .clip(previewShape)
              .border(1.dp, palette.cardBorderBrush, previewShape)
              .clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              }
              .testTag("bg_preview_card"),
            contentAlignment = Alignment.Center,
          ) {
      if (hasCustomImage) {
        val previewMod = Modifier
          .fillMaxSize()
          .let { base -> if (blur > 0.5f) base.blur(blur.dp) else base }
          .testTag("bg_preview_image")
        LiveBackgroundImageContent(
          imageModel = activeImageModel,
          localBitmap = localPreviewBitmap,
          contentDescription = strings.backgroundPreviewTitle,
          modifier = previewMod,
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = opacity.coerceIn(0f, 0.85f))),
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.60f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 16.dp),
        ) {
          Text(
            text = strings.backgroundTapToChange,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
      } else {
        if (showDefaultColorfulBackdrop) {
          Image(
            painter = painterResource(R.drawable.sonva_background),
            contentDescription = strings.backgroundPreviewTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .let { base -> if (blur > 0.5f) base.blur(blur.dp) else base },
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(Color.Black.copy(alpha = opacity.coerceIn(0.05f, 0.85f))),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                if (glass.isLight) {
                  palette.innerPillFill.copy(alpha = (0.85f - opacity * 0.25f).coerceIn(0.45f, 0.96f))
                } else {
                  Color.Black.copy(alpha = (0.58f + opacity * 0.35f).coerceIn(0.45f, 0.92f))
                }
              ),
          )
        }
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.padding(horizontal = 24.dp),
        ) {
          Text(
            text = strings.backgroundPreviewTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (showDefaultColorfulBackdrop) Color.White else palette.textPrimary,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = strings.backgroundPreviewSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (showDefaultColorfulBackdrop) Color.White.copy(alpha = 0.82f) else palette.textSecondary,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    // Opacity & Blur Sliders with theme-aware bevel glass card
    GlassCard(
      fillColor = palette.cardFill,
      borderBrush = palette.cardBorderBrush,
      overlayBrush = palette.cardSheenBrush,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.opacityShort,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            modifier = Modifier.widthIn(min = 64.dp),
          )
          Slider(
            value = opacity,
            onValueChange = { opacity = it },
            valueRange = 0f..0.85f,
            colors = SliderDefaults.colors(
              thumbColor = accent,
              activeTrackColor = accent,
              inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("bg_opacity_slider"),
          )
          Text(
            text = "${(opacity * 100f).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 42.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.blurShort,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            modifier = Modifier.widthIn(min = 64.dp),
          )
          Slider(
            value = blur,
            onValueChange = { blur = it },
            valueRange = 0f..20f,
            colors = SliderDefaults.colors(
              thumbColor = accent,
              activeTrackColor = accent,
              inactiveTrackColor = palette.textSecondary.copy(alpha = 0.25f),
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("bg_blur_slider"),
          )
          Text(
            text = "${((blur / 20f) * 100f).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 42.dp),
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))

    // Bottom Action Buttons: Save + Remove
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        enabled = !isSaving,
        onClick = {
          if (isSaving) return@Button
          if (onSaveAwait != null) {
            isSaving = true
            scope.launch {
              val saved = runCatching {
                onSaveAwait(pickedUri, keepExisting, opacity, blur, settings.accentColorArgb)
              }.getOrDefault(false)
              isSaving = false
              if (saved) {
                if (hasCustomImage && themeMode != SonvaThemeMode.COLORFUL) {
                  onActivateColorfulMode()
                }
                onBack()
              } else {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(strings.backgroundSaveFailedMsg)
              }
            }
          } else {
            onSave(pickedUri, keepExisting, opacity, blur, settings.accentColorArgb)
            if (hasCustomImage && themeMode != SonvaThemeMode.COLORFUL) {
              onActivateColorfulMode()
            }
            onBack()
          }
        },
        shape = SonvaActionPillShape,
        colors = ButtonDefaults.buttonColors(
          containerColor = accent,
          contentColor = palette.accentOnPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("bg_save_btn"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            color = palette.accentOnPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
        } else {
          Text(
            text = strings.save,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      OutlinedButton(
        enabled = !isSaving,
        onClick = {
          pickedUri = null
          previewBitmapEntry = null
          keepExisting = false
          opacity = 0.28f
          blur = 0f
          onResetDefault()
        },
        shape = SonvaActionPillShape,
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = palette.secondaryButtonFill,
          contentColor = palette.textPrimary,
        ),
        border = BorderStroke(1.dp, palette.cardBorderBrush),
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("bg_reset_image_btn"),
      ) {
        Text(
          text = strings.removeShort,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
        }
      }
    }
    }
    }
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      ) { data ->
        Snackbar(
          snackbarData = data,
          containerColor = palette.dialogSurface,
          contentColor = palette.textPrimary,
          shape = RoundedCornerShape(16.dp),
        )
      }
    }
  }
}

@Composable
private fun LiveBackgroundImageContent(
  imageModel: Any?,
  localBitmap: ImageBitmap?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  if (localBitmap != null) {
    key(imageModel, localBitmap) {
      Image(
        bitmap = localBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
      )
    }
  } else {
    val request = remember(context, imageModel) {
      ImageRequest.Builder(context)
        .data(imageModel)
        .crossfade(false)
        .build()
    }
    key(imageModel) {
      AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
      )
    }
  }
}

@Composable
fun NotificationsSettingsScreen(
  settings: NotificationSettings,
  onUpdate: (NotificationSettings) -> Unit,
  onBack: () -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val palette = remember(glass.themeMode, accent) { resolveSettingsChromePalette(glass, accent) }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  var showPermSettingsDialog by remember { mutableStateOf(false) }

  var notifPermissionGranted by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val notifPermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifPermissionGranted = granted
    if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val act = context.findActivity()
      if (act != null && !ActivityCompat.shouldShowRequestPermissionRationale(act, Manifest.permission.POST_NOTIFICATIONS)) {
        showPermSettingsDialog = true
      }
    }
  }

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    notifPermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  if (showPermSettingsDialog) {
    AlertDialog(
      onDismissRequest = { showPermSettingsDialog = false },
      containerColor = palette.dialogSurface,
      titleContentColor = palette.textPrimary,
      textContentColor = palette.textSecondary,
      title = { Text(strings.notificationsTitle, fontWeight = FontWeight.Bold) },
      text = { Text(strings.openAppSettingsHint) },
      confirmButton = {
        TextButton(onClick = {
          showPermSettingsDialog = false
          context.openAppDetailsSettings(strings.actionUnavailableMsg)
        }) {
          Text(strings.openSettings, color = accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showPermSettingsDialog = false }) {
          Text(strings.cancel, color = palette.textSecondary)
        }
      },
    )
  }

  val bevelStyle = rememberSonvaBevelGlassStyle(glass)
  SonvaSettingsThemeScope(isArabic = strings.isArabic) {
    SettingsAmbientBackdrop {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding(),
      ) {
        GlassAppBar(
          title = strings.notificationsTitle,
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
      val subCopy = remember(strings.language) { settingsSubpageCopyFor(strings.language) }
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minContentHeight = (maxHeight - 28.dp).coerceAtLeast(0.dp)
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = minContentHeight),
            verticalArrangement = sonvaFillOrScrollArrangement(minGap = 12.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Live Android 13+ POST_NOTIFICATIONS permission status card
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                GlassCard(
                  fillColor = if (notifPermissionGranted) palette.cardFill else accent.copy(alpha = 0.14f),
                  borderColor = if (notifPermissionGranted) null else accent.copy(alpha = 0.55f),
                  borderBrush = if (notifPermissionGranted) palette.cardBorderBrush else null,
                  overlayBrush = palette.cardSheenBrush,
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier.fillMaxWidth().testTag("notif_permission_card"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    SonvaSettingsIconBadge(
                      icon = if (notifPermissionGranted) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                      accent = if (notifPermissionGranted) Color(0xFF22C55E) else accent,
                      boxSize = 40.dp,
                      iconSize = 20.dp,
                      cornerRadius = 12.dp,
                    )
                    Text(
                      text = if (notifPermissionGranted) strings.notifPermGrantedLabel else strings.notifPermMissingLabel,
                      style = MaterialTheme.typography.bodyMedium,
                      color = palette.textPrimary,
                      modifier = Modifier.weight(1f),
                    )
                    if (!notifPermissionGranted) {
                      Button(
                        onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = SonvaActionPillShape,
                        colors = ButtonDefaults.buttonColors(
                          containerColor = accent,
                          contentColor = palette.accentOnPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("notif_grant_perm_btn"),
                      ) {
                        Text(strings.notifPermGrantBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                      }
                    }
                  }
                }
              }

              GlassCard(
                fillColor = palette.cardFill,
                borderBrush = palette.cardBorderBrush,
                overlayBrush = palette.cardSheenBrush,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      strings.enableNewSongNotif,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.textPrimary,
                      modifier = Modifier.weight(1f),
                    )
                    Switch(
                      checked = settings.enabled,
                      onCheckedChange = { onUpdate(settings.copy(enabled = it)) },
                      colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.accentOnPrimary,
                        checkedTrackColor = accent,
                        checkedBorderColor = accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.innerPillFill,
                        uncheckedBorderColor = glass.cardBorder,
                      ),
                      modifier = Modifier.testTag("notif_enable_switch"),
                    )
                  }

                  val soundRowEnabled = settings.enabled
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .alpha(if (soundRowEnabled) 1f else 0.5f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      strings.notifSoundEnabled,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.textPrimary,
                      modifier = Modifier.weight(1f),
                    )
                    Switch(
                      checked = settings.soundEnabled,
                      enabled = soundRowEnabled,
                      onCheckedChange = { onUpdate(settings.copy(soundEnabled = it)) },
                      colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.accentOnPrimary,
                        checkedTrackColor = accent,
                        checkedBorderColor = accent,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.innerPillFill,
                        uncheckedBorderColor = glass.cardBorder,
                      ),
                      modifier = Modifier.testTag("notif_sound_switch"),
                    )
                  }
                }
              }

              val toneControlsEnabled = settings.enabled && settings.soundEnabled

              SettingsSectionLabel(
                title = strings.chooseNotifTone,
                color = if (toneControlsEnabled) accent else palette.textSecondary,
              )

              if (!toneControlsEnabled) {
                Text(
                  text = if (!settings.enabled) strings.notifDisabledHint else strings.notifSoundOffHint,
                  style = MaterialTheme.typography.bodySmall,
                  color = palette.textSecondary,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .testTag("notif_tone_disabled_hint"),
                )
              }

              NotificationToneOption.entries.forEach { option ->
                val selected = settings.toneKey == option.key
                GlassCard(
                  fillColor = if (selected && toneControlsEnabled) accent.copy(alpha = 0.14f) else palette.cardFill,
                  borderColor = if (selected && toneControlsEnabled) accent.copy(alpha = 0.72f) else null,
                  borderBrush = if (selected && toneControlsEnabled) null else palette.cardBorderBrush,
                  overlayBrush = palette.cardSheenBrush,
                  shape = RoundedCornerShape(18.dp),
                  onClick = if (toneControlsEnabled) {
                    { onUpdate(settings.copy(toneKey = option.key)) }
                  } else {
                    null
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (toneControlsEnabled) 1f else 0.45f)
                    .semantics { if (!toneControlsEnabled) disabled() }
                    .testTag("notif_tone_${option.key}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = option.titleFor(strings.language),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected && toneControlsEnabled) accent else palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Spacer(Modifier.height(2.dp))
                      Text(
                        text = option.subtitleFor(strings.language),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = palette.innerPillFill,
                      border = if (selected && toneControlsEnabled) {
                        BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                      } else {
                        BorderStroke(1.dp, bevelStyle.borderBrush)
                      },
                      tonalElevation = 0.dp,
                      enabled = toneControlsEnabled,
                      onClick = { NewAudioNotificationHelper.previewTone(context, option.key) },
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("notif_preview_${option.key}"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                          contentDescription = strings.testTone,
                          tint = if (toneControlsEnabled) accent else palette.textSecondary,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }
                }
              }
            }

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.innerPillFill,
                border = BorderStroke(1.dp, palette.cardBorderBrush),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = subCopy.notifEchoTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                  )
                }
              }

              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                      putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching {
                      context.startActivity(intent)
                    }.onFailure {
                      scope.launch { snackbarHostState.showSnackbar(strings.actionUnavailableMsg) }
                    }
                  },
                  shape = SonvaActionPillShape,
                  colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.secondaryButtonFill,
                    contentColor = palette.textPrimary,
                  ),
                  border = BorderStroke(1.dp, palette.cardBorderBrush),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("notif_os_settings_btn"),
                ) {
                  Text(strings.openSettings, color = accent, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    }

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
