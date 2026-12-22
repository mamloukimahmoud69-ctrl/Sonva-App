package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.model.AudioTrack
import com.example.data.model.SonvaThemeMode
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.LocalSonvaGlass
import com.example.ui.theme.SonvaAccentPalette
import com.example.ui.theme.SonvaGlassTokens
import java.io.File
import java.util.Locale
import java.util.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val SonvaActionPillCornerRadius = 14.dp
val SonvaActionPillShape = RoundedCornerShape(SonvaActionPillCornerRadius)

@Composable
fun sonvaActionPillFill(glass: SonvaGlassTokens = LocalSonvaGlass.current): Color {
  return when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> Color.White
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> Color(0xFF121215)
    SonvaThemeMode.COLORFUL -> Color(0xFF1F2238).copy(alpha = 0.86f)
  }
}

@Composable
fun RowScope.SonvaPlayShuffleButtons(
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  playTestTag: String,
  shuffleTestTag: String,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val actionPillFill = sonvaActionPillFill(glass)

  GlassCard(
    shape = SonvaActionPillShape,
    fillColor = actionPillFill,
    borderColor = glass.cardBorder,
    onClick = onPlayAll,
    modifier = Modifier
      .weight(1f)
      .heightIn(min = 48.dp)
      .testTag(playTestTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .padding(horizontal = 12.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = strings.playAll,
        style = MaterialTheme.typography.labelLarge,
        color = accent,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  GlassCard(
    shape = SonvaActionPillShape,
    fillColor = actionPillFill,
    borderColor = glass.cardBorder,
    onClick = onShuffleAll,
    modifier = Modifier
      .weight(1f)
      .heightIn(min = 48.dp)
      .testTag(shuffleTestTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .padding(horizontal = 12.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Shuffle,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = strings.shuffleAll,
        style = MaterialTheme.typography.labelLarge,
        color = accent,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Immutable
data class SonvaBevelGlassStyle(
  val baseFill: Color,
  val bevelBrush: Brush,
  val borderBrush: Brush,
)

@Composable
fun rememberSonvaBevelGlassStyle(
  glass: SonvaGlassTokens = LocalSonvaGlass.current,
): SonvaBevelGlassStyle {
  return remember(glass.isLight) {
    SonvaBevelGlassStyle(
      baseFill = if (glass.isLight) {
        Color(0xFFD9DDE5).copy(alpha = 0.44f)
      } else {
        Color(0xFF282A30).copy(alpha = 0.40f)
      },
      bevelBrush = Brush.verticalGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = if (glass.isLight) 0.40f else 0.18f),
          0.34f to Color.Transparent,
          0.72f to Color.Black.copy(alpha = if (glass.isLight) 0.04f else 0.14f),
          1.00f to Color.Black.copy(alpha = if (glass.isLight) 0.10f else 0.28f),
        ),
      ),
      borderBrush = Brush.verticalGradient(
        listOf(
          Color.White.copy(alpha = if (glass.isLight) 0.72f else 0.34f),
          Color.Black.copy(alpha = if (glass.isLight) 0.16f else 0.32f),
        ),
      ),
    )
  }
}

@Immutable
data class ConcavePlayPauseSemanticsSpec(
  val sizeDp: Float,
  val isRecessedConcave: Boolean,
  val innerShadowAlpha: Float,
  val oppositeHighlightAlpha: Float,
  val playing: Boolean,
)

val ConcavePlayPauseSpecKey =
  SemanticsPropertyKey<ConcavePlayPauseSemanticsSpec>("ConcavePlayPauseSpec")
var SemanticsPropertyReceiver.concavePlayPauseSpec by ConcavePlayPauseSpecKey

@Composable
fun SonvaConcavePlayPauseButton(
  playing: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 68.dp,
  iconSize: Dp = 32.dp,
  accent: Color = MaterialTheme.colorScheme.primary,
  testTag: String? = null,
  contentDescription: String? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressProgress by animateFloatAsState(
    targetValue = if (isPressed) 1f else 0f,
    animationSpec = tween(durationMillis = 110),
    label = "concave_play_pause_press_progress",
  )
  val pressScale = lerp(1f, 0.94f, pressProgress)

  val innerShadowAlpha = lerp(0.58f, 0.72f, pressProgress)
  val bounceLightAlpha = lerp(0.24f, 0.14f, pressProgress)
  val grainShader = remember { createGrainImageShader(sizePx = 128, alpha = 14) }
  val iconTint = remember(accent) {
    if (lerp(accent, Color.Black, 0.22f).luminance() > 0.54f) {
      Color(0xFF0A0D14)
    } else {
      Color.White
    }
  }

  val baseMod = modifier
    .size(size)
    .graphicsLayer {
      scaleX = pressScale
      scaleY = pressScale
    }
    .drawBehind {
      // 0. الظل الخارجي الناعم أسفل اليمين (Drop Shadow)
      val r = this.size.minDimension / 2f
      if (r > 0f) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawIntoCanvas { canvas ->
          val shadowPaint = Paint().apply {
            color = Color.Black.copy(alpha = lerp(0.55f, 0.35f, pressProgress))
            asFrameworkPaint().maskFilter = BlurMaskFilter(
              (r * lerp(0.16f, 0.08f, pressProgress)).coerceAtLeast(0.5f),
              BlurMaskFilter.Blur.NORMAL,
            )
          }
          val shadowOffset = r * lerp(0.075f, 0.03f, pressProgress)
          canvas.drawCircle(
            center = Offset(cx + shadowOffset, cy + shadowOffset),
            radius = r * 0.98f,
            paint = shadowPaint,
          )
        }
      }
    }
    .clip(CircleShape)
    .clickable(
      interactionSource = interactionSource,
      indication = LocalIndication.current,
      role = Role.Button,
      onClick = onClick,
    )
    .semantics {
      concavePlayPauseSpec = ConcavePlayPauseSemanticsSpec(
        sizeDp = size.value,
        isRecessedConcave = true,
        innerShadowAlpha = innerShadowAlpha,
        oppositeHighlightAlpha = bounceLightAlpha,
        playing = playing,
      )
    }
    .let { if (testTag != null) it.testTag(testTag) else it }

  Box(
    modifier = baseMod,
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      drawSonvaConcaveAccentCircle(
        accent = accent,
        grainShader = grainShader,
        pressProgress = pressProgress,
        innerShadowAlpha = innerShadowAlpha,
        bounceLightAlpha = bounceLightAlpha,
      )
    }

    AnimatedContent(
      targetState = playing,
      transitionSpec = {
        (fadeIn(tween(180)) + scaleIn(initialScale = 0.80f, animationSpec = tween(180)))
          .togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.80f, animationSpec = tween(130)))
      },
      label = "concave_play_pause_icon",
    ) { isPlaying ->
      Icon(
        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
        contentDescription = contentDescription ?: stringResource(R.string.cd_play_pause),
        tint = iconTint,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

private fun DrawScope.drawSonvaConcaveAccentCircle(
  accent: Color,
  grainShader: Shader,
  pressProgress: Float = 0f,
  innerShadowAlpha: Float = 0.58f,
  bounceLightAlpha: Float = 0.24f,
) {
  val radius = this.size.minDimension / 2f
  if (radius <= 0f) return
  val center = Offset(this.size.width / 2f, this.size.height / 2f)
  val cx = center.x
  val cy = center.y

  val bezelWidth = radius * 0.135f
  val dishRadius = (radius - bezelWidth).coerceAtLeast(1f)
  val chamferStroke = (radius * 0.014f).coerceAtLeast(0.75.dp.toPx())

  // 1. الحلقة الخارجية باللون المتغير الغامق (Darkened Dynamic Accent Bezel)
  val bezelTopLeft = lerp(accent, Color.Black, 0.48f)
  val bezelMid = lerp(accent, Color.Black, 0.60f)
  val bezelBottomRight = lerp(accent, Color.Black, 0.44f)
  drawCircle(
    radius = radius,
    center = center,
    brush = Brush.linearGradient(
      colorStops = arrayOf(
        0.00f to bezelTopLeft,
        0.52f to bezelMid,
        1.00f to bezelBottomRight,
      ),
      start = Offset(cx - radius, cy - radius),
      end = Offset(cx + radius, cy + radius),
    ),
  )

  // 2. التدرج الرئيسي المقعّر للقرص الداخلي (Concave Dish Base)
  val topLeftSlope = lerp(accent, Color.Black, lerp(0.46f, 0.58f, pressProgress))
  val bowlMid = lerp(accent, Color.Black, lerp(0.22f, 0.32f, pressProgress))
  val bottomRightSlope = lerp(accent, Color.White, lerp(0.14f, 0.07f, pressProgress))
  drawCircle(
    radius = dishRadius,
    center = center,
    brush = Brush.linearGradient(
      colorStops = arrayOf(
        0.00f to topLeftSlope,
        0.48f to bowlMid,
        0.82f to accent,
        1.00f to bottomRightSlope,
      ),
      start = Offset(cx - dishRadius, cy - dishRadius),
      end = Offset(cx + dishRadius, cy + dishRadius),
    ),
  )

  // 3. تدرج الظل الشعاعي الداخلي (أعلى اليسار لإبراز العمق المقعّر)
  drawCircle(
    radius = dishRadius,
    center = center,
    brush = Brush.radialGradient(
      colorStops = arrayOf(
        0.00f to Color.Transparent,
        0.50f to Color.Transparent,
        0.82f to Color.Black.copy(alpha = innerShadowAlpha * 0.52f),
        1.00f to Color.Black.copy(alpha = innerShadowAlpha),
      ),
      center = Offset(cx + dishRadius * 0.24f, cy + dishRadius * 0.24f),
      radius = dishRadius * 1.14f,
    ),
  )

  // 4. تدرج الانعكاس الضوئي المنتشر (أسفل اليمين)
  drawCircle(
    radius = dishRadius,
    center = center,
    brush = Brush.radialGradient(
      colorStops = arrayOf(
        0.00f to lerp(accent, Color.White, 0.32f).copy(alpha = bounceLightAlpha),
        0.60f to lerp(accent, Color.White, 0.18f).copy(alpha = bounceLightAlpha * 0.35f),
        1.00f to Color.Transparent,
      ),
      center = Offset(cx + dishRadius * 0.38f, cy + dishRadius * 0.38f),
      radius = dishRadius * 0.90f,
    ),
  )

  // 5. الحافة اللامعة الفاصلة (Chamfer Highlight)
  drawCircle(
    radius = dishRadius,
    center = center,
    brush = Brush.linearGradient(
      colorStops = arrayOf(
        0.00f to Color.White.copy(alpha = lerp(0.52f, 0.32f, pressProgress)),
        0.35f to lerp(accent, Color.White, 0.38f).copy(alpha = 0.28f),
        0.70f to Color.Black.copy(alpha = 0.35f),
        1.00f to lerp(accent, Color.White, 0.20f).copy(alpha = 0.14f),
      ),
      start = Offset(cx - dishRadius, cy - dishRadius),
      end = Offset(cx + dishRadius, cy + dishRadius),
    ),
    style = Stroke(width = chamferStroke),
  )

  // 6. طبقة الحبيبات الدقيقة (Grain Overlay) لإعطاء الملمس المطفي الواقعي
  drawCircle(
    radius = radius,
    center = center,
    brush = ShaderBrush(grainShader),
    blendMode = BlendMode.Overlay,
  )
}

/**
 * Exact concave glossy accent pill style derived from [SonvaConcavePlayPauseButton].
 * Reused on active tabs in HomeScreen and Appearance & Language for unified tactile identity.
 */
@Composable
fun rememberSonvaConcaveAccentContentTint(
  accent: Color = MaterialTheme.colorScheme.primary,
): Color = remember(accent) {
  if (lerp(accent, Color.Black, 0.22f).luminance() > 0.54f) {
    Color(0xFF0A0D14)
  } else {
    Color.White
  }
}

@Composable
fun Modifier.sonvaConcaveAccentPill(
  shape: Shape = SonvaActionPillShape,
  accent: Color = MaterialTheme.colorScheme.primary,
): Modifier {
  val grainShader = remember { createGrainImageShader(sizePx = 96, alpha = 12) }
  return this
    .clip(shape)
    .drawWithCache {
      val w = size.width.coerceAtLeast(1f)
      val h = size.height.coerceAtLeast(1f)
      val radius = minOf(w, h) / 2f
      val outline = shape.createOutline(size, layoutDirection, this)
      val cornerPx = when (outline) {
        is androidx.compose.ui.graphics.Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
        else -> radius
      }
      val cr = CornerRadius(cornerPx, cornerPx)

      val bezelBrush = Brush.linearGradient(
        colorStops = arrayOf(
          0.00f to lerp(accent, Color.Black, 0.48f),
          0.52f to lerp(accent, Color.Black, 0.60f),
          1.00f to lerp(accent, Color.Black, 0.44f),
        ),
        start = Offset(0f, 0f),
        end = Offset(w, h),
      )
      val dishBrush = Brush.linearGradient(
        colorStops = arrayOf(
          0.00f to lerp(accent, Color.Black, 0.46f),
          0.48f to lerp(accent, Color.Black, 0.22f),
          0.82f to accent,
          1.00f to lerp(accent, Color.White, 0.14f),
        ),
        start = Offset(0f, 0f),
        end = Offset(w, h),
      )
      val innerShadowBrush = Brush.radialGradient(
        colorStops = arrayOf(
          0.00f to Color.Transparent,
          0.46f to Color.Transparent,
          0.82f to Color.Black.copy(alpha = 0.28f),
          1.00f to Color.Black.copy(alpha = 0.48f),
        ),
        center = Offset(w * 0.58f, h * 0.62f),
        radius = maxOf(w, h) * 0.72f,
      )
      val bounceLightBrush = Brush.radialGradient(
        colorStops = arrayOf(
          0.00f to lerp(accent, Color.White, 0.34f).copy(alpha = 0.28f),
          0.58f to lerp(accent, Color.White, 0.18f).copy(alpha = 0.10f),
          1.00f to Color.Transparent,
        ),
        center = Offset(w * 0.72f, h * 0.78f),
        radius = maxOf(w, h) * 0.65f,
      )
      val chamferBrush = Brush.linearGradient(
        colorStops = arrayOf(
          0.00f to Color.White.copy(alpha = 0.52f),
          0.35f to lerp(accent, Color.White, 0.38f).copy(alpha = 0.30f),
          0.70f to Color.Black.copy(alpha = 0.36f),
          1.00f to lerp(accent, Color.White, 0.20f).copy(alpha = 0.18f),
        ),
        start = Offset(0f, 0f),
        end = Offset(w, h),
      )
      val bezelInset = (minOf(w, h) * 0.045f).coerceIn(1.2.dp.toPx(), 2.6.dp.toPx())
      val innerCorner = CornerRadius(
        (cornerPx - bezelInset).coerceAtLeast(2f),
        (cornerPx - bezelInset).coerceAtLeast(2f),
      )
      val chamferWidth = 1.dp.toPx()

      onDrawBehind {
        // 1. Darkened outer accent bezel
        drawRoundRect(brush = bezelBrush, cornerRadius = cr)
        // 2. Concave dynamic accent dish fill
        val innerTopLeft = Offset(bezelInset, bezelInset)
        val innerSize = Size(
          (w - bezelInset * 2f).coerceAtLeast(1f),
          (h - bezelInset * 2f).coerceAtLeast(1f),
        )
        drawRoundRect(
          brush = dishBrush,
          topLeft = innerTopLeft,
          size = innerSize,
          cornerRadius = innerCorner,
        )
        // 3. Recessed inner shadow
        drawRoundRect(
          brush = innerShadowBrush,
          topLeft = innerTopLeft,
          size = innerSize,
          cornerRadius = innerCorner,
        )
        // 4. Specular bounce light (bottom-right)
        drawRoundRect(
          brush = bounceLightBrush,
          topLeft = innerTopLeft,
          size = innerSize,
          cornerRadius = innerCorner,
        )
        // 5. Glossy chamfer highlight stroke
        drawRoundRect(
          brush = chamferBrush,
          topLeft = innerTopLeft,
          size = innerSize,
          cornerRadius = innerCorner,
          style = Stroke(width = chamferWidth),
        )
        // 6. Subtle matte grain
        drawRoundRect(
          brush = ShaderBrush(grainShader),
          cornerRadius = cr,
          blendMode = BlendMode.Overlay,
        )
      }
    }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.medium,
  fillColor: Color? = null,
  borderColor: Color? = null,
  borderBrush: Brush? = null,
  overlayBrush: Brush? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val glass = LocalSonvaGlass.current
  val effectiveFill = fillColor ?: glass.cardFill
  val effectiveBorder = borderColor ?: glass.cardBorder
  val stroke = if (borderBrush != null) BorderStroke(1.dp, borderBrush) else BorderStroke(1.dp, effectiveBorder)
  val clickMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier

  Surface(
    modifier = clickMod,
    shape = shape,
    color = effectiveFill,
    border = stroke,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
  ) {
    Column(
      modifier = if (overlayBrush != null) Modifier.background(overlayBrush) else Modifier,
      content = content,
    )
  }
}

@Composable
fun AccentSwatchRow(
  selectedAccentArgb: Long,
  onSelectAccent: (Long) -> Unit,
  modifier: Modifier = Modifier,
  colors: List<Color> = SonvaAccentPalette,
  tagPrefix: String = "accent_swatch_",
  useSignedIntTag: Boolean = false,
  ringBorderColor: Color? = null,
) {
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val count = colors.size.coerceAtLeast(1)
    val horizontalInset = 4.dp
    val availableWidth = (maxWidth - horizontalInset * 2).coerceAtLeast(0.dp)
    val minGap = 4.dp
    val minFittingSlot = 34.dp
    val maxSlot = 48.dp
    val requiredMinWidth = minFittingSlot * count + minGap * (count - 1).coerceAtLeast(0)
    val fitsInSingleView = availableWidth >= requiredMinWidth

    val slotWidth = if (fitsInSingleView) {
      ((availableWidth - minGap * (count - 1).coerceAtLeast(0)) / count).coerceIn(minFittingSlot, maxSlot)
    } else {
      42.dp
    }
    val selectedCircle = if (fitsInSingleView) {
      (slotWidth - 4.dp).coerceIn(30.dp, 40.dp)
    } else {
      36.dp
    }
    val unselectedCircle = if (fitsInSingleView) {
      (selectedCircle - 4.dp).coerceIn(26.dp, 34.dp)
    } else {
      32.dp
    }
    val scrollGap = 8.dp
    val defaultRingColor = ringBorderColor ?: Color.White.copy(alpha = 0.18f)
    val grainShader = remember { createGrainImageShader(sizePx = 128, alpha = 14) }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .then(if (fitsInSingleView) Modifier.width(maxWidth) else Modifier)
        .padding(horizontal = horizontalInset, vertical = 4.dp),
      horizontalArrangement = if (fitsInSingleView) {
        Arrangement.SpaceBetween
      } else {
        Arrangement.spacedBy(scrollGap)
      },
      verticalAlignment = Alignment.CenterVertically,
    ) {
      colors.forEach { swatchColor ->
        val argb = swatchColor.toArgb().toLong() and 0xFFFFFFFFL
        val selected = (argb and 0xFFFFFFFFL) == (selectedAccentArgb and 0xFFFFFFFFL)
        val checkTint = rememberSonvaConcaveAccentContentTint(swatchColor)
        val tagId = if (useSignedIntTag) swatchColor.toArgb().toString() else argb.toString()
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val pressProgress by animateFloatAsState(
          targetValue = if (isPressed) 1f else 0f,
          animationSpec = tween(durationMillis = 110),
          label = "accent_swatch_press_progress",
        )
        val pressScale = lerp(1f, 0.94f, pressProgress)
        val innerShadowAlpha = lerp(0.58f, 0.72f, pressProgress)
        val bounceLightAlpha = lerp(0.24f, 0.14f, pressProgress)

        Box(
          modifier = Modifier
            .width(slotWidth)
            .height(48.dp)
            .clickable(
              interactionSource = interactionSource,
              indication = LocalIndication.current,
              role = Role.RadioButton,
              onClick = { onSelectAccent(argb) },
            )
            .testTag("$tagPrefix$tagId"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(if (selected) selectedCircle else unselectedCircle)
              .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
              }
              .drawBehind {
                val r = this.size.minDimension / 2f
                if (r > 0f) {
                  val cx = this.size.width / 2f
                  val cy = this.size.height / 2f
                  drawIntoCanvas { canvas ->
                    val shadowPaint = Paint().apply {
                      color = (if (selected) swatchColor else Color.Black).copy(
                        alpha = if (selected) lerp(0.45f, 0.28f, pressProgress) else lerp(0.52f, 0.34f, pressProgress),
                      )
                      asFrameworkPaint().maskFilter = BlurMaskFilter(
                        (r * if (selected) 0.26f else lerp(0.16f, 0.08f, pressProgress)).coerceAtLeast(0.5f),
                        BlurMaskFilter.Blur.NORMAL,
                      )
                    }
                    val shadowOffset = if (selected) 0f else r * lerp(0.075f, 0.03f, pressProgress)
                    canvas.drawCircle(
                      center = Offset(cx + shadowOffset, cy + shadowOffset),
                      radius = r * (if (selected) 1.02f else 0.98f),
                      paint = shadowPaint,
                    )
                  }
                }
              }
              .clip(CircleShape)
              .then(
                if (selected) {
                  Modifier.border(
                    width = 1.5.dp,
                    color = checkTint.copy(alpha = 0.82f),
                    shape = CircleShape,
                  )
                } else {
                  Modifier.border(
                    width = 0.75.dp,
                    color = defaultRingColor,
                    shape = CircleShape,
                  )
                }
              ),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.matchParentSize()) {
              drawSonvaConcaveAccentCircle(
                accent = swatchColor,
                grainShader = grainShader,
                pressProgress = pressProgress,
                innerShadowAlpha = innerShadowAlpha,
                bounceLightAlpha = bounceLightAlpha,
              )
            }
            if (selected) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size((selectedCircle.value * 0.46f).dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun sonvaBackButtonBorder(glass: SonvaGlassTokens = LocalSonvaGlass.current): BorderStroke {
  return BorderStroke(
    width = 1.dp,
    color = glass.cardBorder.copy(
      alpha = when (glass.themeMode) {
        SonvaThemeMode.LIGHT -> 0.18f
        SonvaThemeMode.SYSTEM,
        SonvaThemeMode.DARK -> 0.22f
        SonvaThemeMode.COLORFUL -> 0.30f
      },
    ),
  )
}

@Composable
fun SonvaBrandHeader(
  subtitle: String,
  modifier: Modifier = Modifier,
  greeting: String? = null,
  trailingIcon: ImageVector? = null,
  trailingContentDescription: String? = null,
  trailingTestTag: String? = null,
  trailingBorder: BorderStroke? = null,
  onTrailingClick: (() -> Unit)? = null,
  extraTrailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
      modifier = modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(13.dp),
        color = glass.cardFill,
        border = BorderStroke(1.dp, glass.cardBorder),
        modifier = Modifier.size(44.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.circle_logo),
          contentDescription = stringResource(R.string.cd_sonva_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .padding(5.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            painter = painterResource(if (glass.isLight) R.drawable.sonva_b else R.drawable.sonva_w),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
            modifier = Modifier.height(21.dp),
          )
          if (!greeting.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
              text = greeting,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = glass.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f, fill = false)
                .testTag("header_greeting_text"),
            )
          }
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (extraTrailingContent != null) {
        Spacer(Modifier.width(8.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          content = extraTrailingContent,
        )
      }

      if (trailingIcon != null && onTrailingClick != null) {
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = glass.cardFill,
          border = trailingBorder ?: BorderStroke(1.dp, glass.cardBorder),
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTrailingClick)
            .let { if (trailingTestTag != null) it.testTag(trailingTestTag) else it },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = trailingIcon,
              contentDescription = trailingContentDescription,
              tint = glass.textPrimary,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SonvaOuterGlassFrame(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(28.dp),
  content: @Composable () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  Surface(
    shape = shape,
    color = when (glass.themeMode) {
      SonvaThemeMode.LIGHT -> Color(0xFFF1F3F7).copy(alpha = 0.86f)
      SonvaThemeMode.SYSTEM,
      SonvaThemeMode.DARK -> Color(0xFF0A0C10).copy(alpha = 0.42f)
      SonvaThemeMode.COLORFUL -> Color(0xFF0A0F1A).copy(alpha = 0.30f)
    },
    border = BorderStroke(1.dp, glass.cardBorder),
    tonalElevation = 0.dp,
    modifier = modifier,
    content = content,
  )
}

@Composable
fun GlassAppBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  showBack: Boolean = false,
  onBackClick: () -> Unit = {},
  bevelChrome: Boolean = false,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val bevelStyle = if (bevelChrome) rememberSonvaBevelGlassStyle(glass) else null
  val backFill = glass.cardFill
  val backBorder = sonvaBackButtonBorder(glass)
  val horizontalPadding = if (bevelChrome) 14.dp else 16.dp

  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = horizontalPadding, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showBack) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = backFill,
        border = backBorder,
        tonalElevation = 0.dp,
        onClick = onBackClick,
        modifier = Modifier
          .size(48.dp)
          .testTag("appbar_back_button"),
      ) {
        Box(
          modifier = if (bevelStyle != null) {
            Modifier
              .fillMaxSize()
              .background(bevelStyle.bevelBrush)
          } else {
            Modifier.fillMaxSize()
          },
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
      Spacer(Modifier.width(12.dp))
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = glass.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = accent,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      content = actions,
    )
  }
}

private const val ALBUM_ART_SIG_CACHE_SIZE = 512
private val albumArtFileSignatureCache = LruCache<String, String>(ALBUM_ART_SIG_CACHE_SIZE)

@androidx.annotation.VisibleForTesting
internal fun clearAlbumArtSignatureCacheForTesting() {
  albumArtFileSignatureCache.evictAll()
}

internal fun extractLocalArtworkFilePath(artUri: String?): String? {
  val clean = artUri?.trim().orEmpty()
  if (clean.isEmpty()) return null
  if (clean.startsWith("/")) return clean
  val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return null
  return if (parsed.scheme.equals("file", ignoreCase = true)) {
    parsed.path?.takeIf { it.isNotBlank() }
  } else {
    null
  }
}

internal fun readLocalArtworkFileSignature(filePath: String): String {
  val file = File(filePath)
  return if (file.exists()) {
    "${file.length()}:${file.lastModified()}"
  } else {
    "missing"
  }
}

@Composable
fun AlbumArtImage(
  artUri: String?,
  modifier: Modifier = Modifier,
  size: Dp = 52.dp,
  cornerRadius: Dp = 12.dp,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val shape = RoundedCornerShape(cornerRadius)
  val targetPx = remember(size, density.density) {
    with(density) { size.roundToPx().coerceIn(64, 1024) }
  }
  val cleanUri = remember(artUri) { artUri?.trim().orEmpty() }
  val localFilePath = remember(cleanUri) { extractLocalArtworkFilePath(cleanUri) }
  var fileSignature by remember(localFilePath) {
    mutableStateOf(localFilePath?.let { albumArtFileSignatureCache.get(it) })
  }

  LaunchedEffect(localFilePath) {
    if (localFilePath == null) return@LaunchedEffect
    val freshSignature = withContext(Dispatchers.IO) {
      readLocalArtworkFileSignature(localFilePath)
    }
    albumArtFileSignatureCache.put(localFilePath, freshSignature)
    if (fileSignature != freshSignature) {
      fileSignature = freshSignature
    }
  }

  val modelData: ImageRequest? = remember(cleanUri, localFilePath, fileSignature, targetPx, context) {
    if (cleanUri.isEmpty()) {
      null
    } else if (localFilePath != null && fileSignature == null) {
      null
    } else {
      val data: Any = if (localFilePath != null) File(localFilePath) else Uri.parse(cleanUri)
      val cacheKey = if (fileSignature != null) {
        "art:$cleanUri:$targetPx:$fileSignature"
      } else {
        "art:$cleanUri:$targetPx"
      }
      ImageRequest.Builder(context)
        .data(data)
        .size(targetPx, targetPx)
        .precision(Precision.INEXACT)
        .memoryCacheKey(cacheKey)
        .apply {
          if (fileSignature != null) {
            diskCacheKey("art:$cleanUri:$fileSignature")
          }
        }
        .build()
    }
  }

  SubcomposeAsyncImage(
    model = modelData,
    contentDescription = stringResource(R.string.cd_album_art),
    contentScale = ContentScale.Crop,
    modifier = modifier
      .size(size)
      .clip(shape),
    loading = {
      Image(
        painter = painterResource(R.drawable.albume),
        contentDescription = stringResource(R.string.cd_album_art),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
    },
    error = {
      Image(
        painter = painterResource(R.drawable.albume),
        contentDescription = stringResource(R.string.cd_album_art),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
    },
  )
}

fun isValidArtistName(rawArtist: String): Boolean {
  val trimmed = rawArtist.trim()
  if (trimmed.isEmpty()) return false
  if (trimmed.equals("<unknown>", ignoreCase = true)) return false
  if (trimmed.equals("Unknown Artist", ignoreCase = true)) return false
  return true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsBottomSheet(
  track: AudioTrack,
  isFavorite: Boolean,
  onDismiss: () -> Unit,
  onPlayNow: () -> Unit = {},
  onPlayNext: () -> Unit = {},
  onAddToQueue: () -> Unit = {},
  onToggleFavorite: () -> Unit,
  onAddToPlaylist: () -> Unit,
  onOpenLyrics: () -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenCutter: () -> Unit,
  onShare: () -> Unit,
  onGoToArtist: ((String) -> Unit)? = null,
  onDeleteClick: (() -> Unit)? = null,
  onEditTrackMetadata: ((com.example.data.model.TrackMetadataEditRequest) -> Unit)? = null,
) {
  val glass = LocalSonvaGlass.current
  val strings = LocalSonvaStrings.current
  val accent = MaterialTheme.colorScheme.primary
  var showTrackInfo by remember { mutableStateOf(false) }
  var showEditDetails by remember { mutableStateOf(false) }
  var localEditedTrack by remember(track.id) { mutableStateOf<AudioTrack?>(null) }
  LaunchedEffect(track) {
    localEditedTrack = null
  }
  val displayTrack = localEditedTrack ?: track

  when {
    showEditDetails && onEditTrackMetadata != null -> {
      EditTrackDetailsDialog(
        track = displayTrack,
        onDismiss = {
          showEditDetails = false
          showTrackInfo = true
        },
        onSave = { request ->
          localEditedTrack = displayTrack.copy(
            title = request.title.trim().ifBlank { displayTrack.title },
            artist = request.artist.trim(),
            album = request.album.trim(),
            albumArtUri = when {
              !request.pickedArtworkUri.isNullOrBlank() -> request.pickedArtworkUri
              request.clearCustomArtwork -> ""
              else -> displayTrack.albumArtUri
            },
          )
          showEditDetails = false
          showTrackInfo = true
          onEditTrackMetadata(request)
        },
      )
    }

    showTrackInfo -> {
      AlertDialog(
        onDismissRequest = { showTrackInfo = false },
        modifier = Modifier.testTag("track_info_dialog"),
        title = { Text(strings.trackDetails, fontWeight = FontWeight.Bold) },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              AlbumArtImage(
                artUri = displayTrack.albumArtUri,
                size = 58.dp,
                cornerRadius = 12.dp,
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = displayTrack.displayTitle,
                  fontWeight = FontWeight.SemiBold,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = displayTrack.displayArtist,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (displayTrack.album.isNotBlank()) {
              Text("${strings.albumLabel}: ${displayTrack.album}")
            }
            Text("${strings.durationLabel}: ${formatDurationMs(displayTrack.durationMs)}")
            if (!displayTrack.path.isNullOrBlank()) {
              Text(
                text = "${strings.folderLabel}: ${displayTrack.path}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        dismissButton = if (onEditTrackMetadata != null) {
          {
            TextButton(
              onClick = {
                showTrackInfo = false
                showEditDetails = true
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("track_info_edit_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(strings.editTrackDetails)
            }
          }
        } else {
          null
        },
        confirmButton = {
          TextButton(
            onClick = { showTrackInfo = false; onDismiss() },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("track_info_done_btn"),
          ) {
            Text(strings.done)
          }
        },
      )
    }

    else -> {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = when (glass.themeMode) {
      SonvaThemeMode.LIGHT -> Color(0xFFFDFEFF)
      SonvaThemeMode.SYSTEM,
      SonvaThemeMode.DARK -> Color(0xFF0B0B0D)
      SonvaThemeMode.COLORFUL -> Color(0xFF141B29)
    },
    contentColor = glass.textPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp),
    ) {
      SheetActionRow(
        icon = Icons.Rounded.PlayArrow,
        label = strings.playNow,
        testTag = "sheet_play_now_btn",
        onClick = { onDismiss(); onPlayNow() },
      )
      SheetActionRow(
        icon = Icons.Rounded.QueuePlayNext,
        label = strings.playNext,
        testTag = "sheet_play_next_btn",
        onClick = { onDismiss(); onPlayNext() },
      )
      SheetActionRow(
        icon = Icons.AutoMirrored.Rounded.QueueMusic,
        label = strings.addToQueue,
        testTag = "sheet_add_queue_btn",
        onClick = { onDismiss(); onAddToQueue() },
      )
      SheetActionRow(
        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        label = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
        tint = if (isFavorite) accent else glass.textPrimary,
        testTag = "sheet_favorite_btn",
        onClick = { onToggleFavorite(); onDismiss() },
      )
      SheetActionRow(
        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        label = strings.addToPlaylist,
        testTag = "sheet_add_playlist_btn",
        onClick = { onDismiss(); onAddToPlaylist() },
      )
      SheetActionRow(
        icon = Icons.Rounded.Share,
        label = strings.shareTrack,
        testTag = "sheet_share_btn",
        onClick = { onDismiss(); onShare() },
      )
      SheetActionRow(
        icon = Icons.Rounded.Info,
        label = strings.trackDetails,
        testTag = "sheet_info_btn",
        onClick = { showTrackInfo = true },
      )
      if (onGoToArtist != null && isValidArtistName(track.artist)) {
        SheetActionRow(
          icon = Icons.Rounded.Person,
          label = strings.goToArtist,
          testTag = "sheet_go_to_artist_btn",
          onClick = {
            val targetArtist = track.displayArtist
            onDismiss()
            onGoToArtist(targetArtist)
          },
        )
      }
      HorizontalDivider(color = glass.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
      SheetActionRow(
        icon = Icons.Rounded.Lyrics,
        label = strings.lyrics,
        testTag = "sheet_lyrics_btn",
        onClick = { onDismiss(); onOpenLyrics() },
      )
      SheetActionRow(
        icon = Icons.Rounded.GraphicEq,
        label = strings.equalizer,
        testTag = "sheet_eq_btn",
        onClick = { onDismiss(); onOpenEqualizer() },
      )
      SheetActionRow(
        icon = Icons.Rounded.ContentCut,
        label = strings.audioCutter,
        testTag = "sheet_cutter_btn",
        onClick = { onDismiss(); onOpenCutter() },
      )
      if (onDeleteClick != null) {
        HorizontalDivider(color = glass.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
        SheetActionRow(
          icon = Icons.Rounded.DeleteOutline,
          label = strings.pro.deleteSongAction,
          tint = Color(0xFFFF6B6B),
          testTag = "sheet_delete_btn",
          onClick = { onDismiss(); onDeleteClick() },
        )
      }
    }
  }
  }
  }
}

@Composable
fun DeleteSongChoiceDialog(
  track: AudioTrack,
  onDismiss: () -> Unit,
  onDeleteFromApp: (() -> Unit)?,
  onDeleteFromDevice: (() -> Unit)?,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val dangerColor = Color(0xFFFF6B6B)
  val dialogBg = when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> Color(0xFFF8FAFC)
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> Color(0xFF14171E)
    SonvaThemeMode.COLORFUL -> Color(0xFF131B2E)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(26.dp),
    containerColor = dialogBg,
    titleContentColor = glass.textPrimary,
    textContentColor = glass.textSecondary,
    modifier = Modifier.testTag("delete_song_dialog"),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = strings.pro.deleteSongDialogTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${track.displayTitle} • ${track.displayArtist}",
          style = MaterialTheme.typography.bodySmall,
          color = glass.textMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (onDeleteFromApp != null) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = accent.copy(alpha = if (glass.isLight) 0.10f else 0.14f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
            onClick = onDeleteFromApp,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 60.dp)
              .testTag("delete_song_from_app_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = strings.pro.deleteSongFromAppTitle,
                tint = accent,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.pro.deleteSongFromAppTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = glass.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = strings.pro.deleteSongFromAppDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = glass.textSecondary,
                )
              }
            }
          }
        }

        if (onDeleteFromDevice != null) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = dangerColor.copy(alpha = if (glass.isLight) 0.09f else 0.13f),
            border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.36f)),
            onClick = onDeleteFromDevice,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 60.dp)
              .testTag("delete_song_from_device_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = strings.pro.deleteSongFromDeviceTitle,
                tint = dangerColor,
                modifier = Modifier.size(22.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.pro.deleteSongFromDeviceTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = dangerColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = strings.pro.deleteSongFromDeviceDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = glass.textSecondary,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("delete_song_cancel_btn"),
      ) {
        Text(strings.cancel, color = glass.textSecondary, fontWeight = FontWeight.SemiBold)
      }
    },
  )
}

@Composable
fun EditTrackDetailsDialog(
  track: AudioTrack,
  onDismiss: () -> Unit,
  onSave: (com.example.data.model.TrackMetadataEditRequest) -> Unit,
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  val dialogBg = when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> Color(0xFFF8FAFC)
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> Color(0xFF14171E)
    SonvaThemeMode.COLORFUL -> Color(0xFF131B2E)
  }

  var titleText by remember(track.id, track.title) { mutableStateOf(track.title.ifBlank { track.displayTitle }) }
  var artistText by remember(track.id, track.artist) {
    mutableStateOf(
      if (track.artist.trim().equals("<unknown>", ignoreCase = true)) "" else track.artist
    )
  }
  var albumText by remember(track.id, track.album) { mutableStateOf(track.album) }
  var pickedArtUri by remember(track.id) { mutableStateOf<String?>(null) }
  var clearCustomArt by remember(track.id) { mutableStateOf(false) }

  val hasCustomArt = track.albumArtUri.trim().startsWith("file://") &&
    track.albumArtUri.contains("/custom_album_art/")

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      pickedArtUri = uri.toString()
      clearCustomArt = false
    }
  }

  val previewArtUri = when {
    !pickedArtUri.isNullOrBlank() -> pickedArtUri
    clearCustomArt -> ""
    else -> track.albumArtUri
  }
  val canSave = titleText.trim().isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(26.dp),
    containerColor = dialogBg,
    titleContentColor = glass.textPrimary,
    textContentColor = glass.textSecondary,
    modifier = Modifier.testTag("edit_track_details_dialog"),
    title = {
      Text(
        text = strings.editTrackDetails,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
            .testTag("edit_track_cover_preview"),
        ) {
          AlbumArtImage(
            artUri = previewArtUri,
            size = 112.dp,
            cornerRadius = 18.dp,
          )
          Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.60f),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(6.dp)
              .size(30.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = strings.editTrackCover,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("edit_track_pick_cover_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PhotoLibrary,
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = strings.editTrackCover,
              color = accent,
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (pickedArtUri != null || (hasCustomArt && !clearCustomArt)) {
            IconButton(
              onClick = {
                pickedArtUri = null
                clearCustomArt = hasCustomArt
              },
              modifier = Modifier
                .size(48.dp)
                .testTag("edit_track_reset_cover_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Restore,
                contentDescription = strings.resetTrackCover,
                tint = glass.textSecondary,
              )
            }
          }
        }

        OutlinedTextField(
          value = titleText,
          onValueChange = { titleText = it },
          label = { Text(strings.trackTitleLabel) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_track_title_input"),
        )
        OutlinedTextField(
          value = artistText,
          onValueChange = { artistText = it },
          label = { Text(strings.artistLabel) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_track_artist_input"),
        )
        OutlinedTextField(
          value = albumText,
          onValueChange = { albumText = it },
          label = { Text(strings.albumLabel) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_track_album_input"),
        )

        Text(
          text = strings.editTrackLocalNotice,
          style = MaterialTheme.typography.bodySmall,
          color = glass.textMuted,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("edit_track_cancel_btn"),
      ) {
        Text(strings.cancel, color = glass.textSecondary)
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          onSave(
            com.example.data.model.TrackMetadataEditRequest(
              track = track,
              title = titleText.trim(),
              artist = artistText.trim(),
              album = albumText.trim(),
              pickedArtworkUri = pickedArtUri,
              clearCustomArtwork = clearCustomArt,
            )
          )
        },
        enabled = canSave,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("edit_track_save_btn"),
      ) {
        Text(
          text = strings.save,
          fontWeight = FontWeight.Bold,
          color = if (canSave) accent else glass.textMuted,
        )
      }
    },
  )
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  testTag: String,
  tint: Color = LocalSonvaGlass.current.textPrimary,
  onClick: () -> Unit,
) {
  val glass = LocalSonvaGlass.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 13.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(Modifier.width(16.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = glass.textPrimary,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
fun AddToPlaylistDialog(
  playlistNames: List<String>,
  onDismiss: () -> Unit,
  onSelectPlaylist: (String) -> Unit,
  onCreateNewPlaylist: (String) -> Unit,
  playlistCounts: Map<String, Int> = emptyMap(),
  includeFavorites: Boolean = false,
  isFavorite: Boolean = false,
  favoritesCount: Int? = null,
  onSelectFavorites: (() -> Unit)? = null,
  alreadyInPlaylists: Set<String> = emptySet(),
) {
  val strings = LocalSonvaStrings.current
  val glass = LocalSonvaGlass.current
  val accent = MaterialTheme.colorScheme.primary
  var showCreate by remember { mutableStateOf(false) }
  var newPlaylistName by remember { mutableStateOf("") }

  val containerBg = when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> Color(0xFFF7F8FC)
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> Color(0xFF0F0F12)
    SonvaThemeMode.COLORFUL -> Color(0xFF141B29)
  }
  val borderCol = when (glass.themeMode) {
    SonvaThemeMode.LIGHT -> glass.cardBorder
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> Color.White.copy(alpha = 0.12f)
    SonvaThemeMode.COLORFUL -> Color.White.copy(alpha = 0.20f)
  }

  Dialog(
    onDismissRequest = {
      if (showCreate) showCreate = false else onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = containerBg,
      border = BorderStroke(1.dp, borderCol),
      tonalElevation = 0.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .widthIn(max = 420.dp)
        .testTag("add_to_playlist_dialog"),
    ) {
      if (showCreate) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        ) {
          Text(
            text = strings.createPlaylist,
            style = MaterialTheme.typography.titleLarge,
            color = glass.textPrimary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(14.dp))
          OutlinedTextField(
            value = newPlaylistName,
            onValueChange = { newPlaylistName = it },
            singleLine = true,
            label = { Text(strings.playlistNameHint) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("playlist_name_input"),
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(
              onClick = {
                newPlaylistName = ""
                showCreate = false
              },
            ) {
              Text(strings.cancel, color = glass.textSecondary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
              onClick = {
                val clean = newPlaylistName.trim()
                if (clean.isNotEmpty()) {
                  showCreate = false
                  newPlaylistName = ""
                  onCreateNewPlaylist(clean)
                  onDismiss()
                }
              },
              modifier = Modifier.testTag("playlist_dialog_confirm"),
            ) {
              Text(strings.save, color = accent, fontWeight = FontWeight.Bold)
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp),
        ) {
          Text(
            text = strings.addToPlaylist,
            style = MaterialTheme.typography.titleLarge,
            color = glass.textPrimary,
            fontWeight = FontWeight.Bold,
          )

          Spacer(Modifier.height(14.dp))

          if (!includeFavorites && playlistNames.isEmpty()) {
            Text(
              text = strings.playlistNameHint,
              style = MaterialTheme.typography.bodyMedium,
              color = glass.textSecondary,
              modifier = Modifier.padding(vertical = 8.dp),
            )
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp)
                .testTag("add_to_playlist_list"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (includeFavorites) {
                item(key = "__smart_favorites__") {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .clickable {
                        onSelectFavorites?.invoke()
                        onDismiss()
                      }
                      .padding(horizontal = 8.dp, vertical = 10.dp)
                      .testTag("pick_playlist_favorites"),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                      contentDescription = null,
                      tint = if (isFavorite) Color(0xFFFF4D6D) else accent,
                      modifier = Modifier.size(26.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = strings.favoritesPlaylist,
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (favoritesCount != null) {
                        Text(
                          text = "$favoritesCount ${strings.songCountLabel}",
                          style = MaterialTheme.typography.bodySmall,
                          color = glass.textSecondary,
                        )
                      }
                    }
                    if (isFavorite) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                          .size(20.dp)
                          .testTag("pick_playlist_favorites_added"),
                      )
                    }
                  }
                }
              }

              items(playlistNames, key = { "custom_$it" }) { name ->
                val itemCount = playlistCounts[name]
                val alreadyAdded = alreadyInPlaylists.contains(name)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                      onSelectPlaylist(name)
                      onDismiss()
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("pick_playlist_$name"),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = glass.textSecondary,
                    modifier = Modifier.size(26.dp),
                  )
                  Spacer(Modifier.width(14.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = name,
                      style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                      color = glass.textPrimary,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (itemCount != null) {
                      Text(
                        text = "$itemCount ${strings.songCountLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary,
                      )
                    }
                  }
                  if (alreadyAdded) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = accent,
                      modifier = Modifier
                        .size(20.dp)
                        .testTag("pick_playlist_${name}_added"),
                    )
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          OutlinedButton(
            onClick = { showCreate = true },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, glass.cardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("dialog_new_playlist_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
              text = strings.createNewPlaylistBtn,
              color = accent,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = onDismiss) {
              Text(strings.cancel, color = accent, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun PlaylistNameDialog(
  title: String,
  initialValue: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val strings = LocalSonvaStrings.current
  var text by remember { mutableStateOf(initialValue) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        label = { Text(strings.playlistNameHint) },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("playlist_name_input"),
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          val clean = text.trim()
          if (clean.isNotEmpty()) onConfirm(clean)
        },
        modifier = Modifier.testTag("playlist_dialog_confirm"),
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@Composable
fun SonvaLrcBadge(
  modifier: Modifier = Modifier,
) {
  val accent = MaterialTheme.colorScheme.primary
  Surface(
    shape = RoundedCornerShape(5.dp),
    color = accent.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    modifier = modifier,
  ) {
    Text(
      text = "LRC",
      fontSize = 9.sp,
      lineHeight = 11.sp,
      letterSpacing = 0.4.sp,
      fontWeight = FontWeight.Bold,
      color = accent,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
    )
  }
}

fun Set<String>.hasLyricsForTrack(trackId: String): Boolean {
  val normalized = trackId.trim()
  if (normalized.isEmpty()) return false
  return contains(normalized) || contains(normalized.lowercase(Locale.ROOT))
}

fun formatDurationMs(ms: Long): String {
  val totalSec = (ms.coerceAtLeast(0L) / 1000L)
  val hours = totalSec / 3600L
  val min = (totalSec % 3600L) / 60L
  val sec = totalSec % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, min, sec)
  } else {
    String.format(Locale.US, "%02d:%02d", min, sec)
  }
}

fun formatDurationTenthsMs(ms: Long): String {
  val safeMs = ms.coerceAtLeast(0L)
  val tenths = (safeMs % 1000L) / 100L
  return "${formatDurationMs(safeMs)}.$tenths"
}

tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

fun Context.openAppDetailsSettings(errorMessage: String? = null): Boolean {
  val ok = runCatching {
    startActivity(
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }.isSuccess
  if (!ok && !errorMessage.isNullOrBlank()) {
    Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
  }
  return ok
}

fun shareAudioTrack(
  context: Context,
  track: AudioTrack,
  errorMessage: String? = null,
): Boolean {
  val ok = runCatching {
    val file = track.path?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val shareUri = if (file != null) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } else {
      Uri.parse(track.uri)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "audio/*"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      putExtra(Intent.EXTRA_SUBJECT, track.displayTitle)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
      Intent.createChooser(intent, track.displayTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }.isSuccess
  if (!ok && !errorMessage.isNullOrBlank()) {
    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
  }
  return ok
}

fun shareVideoItem(
  context: Context,
  uriString: String,
  title: String,
  path: String?,
  errorMessage: String? = null,
): Boolean {
  val ok = runCatching {
    val file = path?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val shareUri = if (file != null) {
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } else {
      Uri.parse(uriString)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "video/*"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
      Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }.isSuccess
  if (!ok && !errorMessage.isNullOrBlank()) {
    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
  }
  return ok
}

private fun createGrainImageShader(sizePx: Int, alpha: Int): Shader {
  val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val random = Random(42)
  val pixels = IntArray(sizePx * sizePx)
  for (i in pixels.indices) {
    val v = if (random.nextBoolean()) 255 else 0
    pixels[i] = android.graphics.Color.argb(alpha, v, v, v)
  }
  bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
  return ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)
}

@Composable
fun AlbumArtBackdropReflection(
  artUri: String?,
  themeMode: SonvaThemeMode,
  accent: Color,
  modifier: Modifier = Modifier,
  hasFallbackWallpaper: Boolean = true,
) {
  val context = LocalContext.current
  val effectiveThemeMode = themeMode.resolveEffective(isSystemInDarkTheme())
  val cleanUri = remember(artUri) { artUri?.trim().orEmpty() }
  val localFilePath = remember(cleanUri) { extractLocalArtworkFilePath(cleanUri) }
  var fileSignature by remember(localFilePath) {
    mutableStateOf(localFilePath?.let { albumArtFileSignatureCache.get(it) })
  }

  LaunchedEffect(localFilePath) {
    if (localFilePath == null) return@LaunchedEffect
    val freshSignature = withContext(Dispatchers.IO) {
      readLocalArtworkFileSignature(localFilePath)
    }
    albumArtFileSignatureCache.put(localFilePath, freshSignature)
    if (fileSignature != freshSignature) {
      fileSignature = freshSignature
    }
  }

  val modelData: ImageRequest? = remember(cleanUri, localFilePath, fileSignature, context) {
    if (cleanUri.isEmpty()) {
      null
    } else if (localFilePath != null && fileSignature == null) {
      null
    } else {
      val data: Any = if (localFilePath != null) File(localFilePath) else Uri.parse(cleanUri)
      val cacheKey = if (fileSignature != null) {
        "backdrop:$cleanUri:$fileSignature"
      } else {
        "backdrop:$cleanUri"
      }
      ImageRequest.Builder(context)
        .data(data)
        .size(512, 512)
        .precision(Precision.INEXACT)
        .memoryCacheKey(cacheKey)
        .apply {
          if (fileSignature != null) {
            diskCacheKey("backdrop:$cleanUri:$fileSignature")
          }
        }
        .build()
    }
  }

  val primaryArtAlpha = when (effectiveThemeMode) {
    SonvaThemeMode.LIGHT -> 0.42f
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> 0.56f
    SonvaThemeMode.COLORFUL -> 0.64f
  }
  val mirrorArtAlpha = when (effectiveThemeMode) {
    SonvaThemeMode.LIGHT -> 0.24f
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> 0.34f
    SonvaThemeMode.COLORFUL -> 0.38f
  }
  val washColors = when (effectiveThemeMode) {
    SonvaThemeMode.LIGHT -> listOf(
      Color(0xFFF8FAFF).copy(alpha = 0.56f),
      accent.copy(alpha = 0.10f),
      Color(0xFFF1F5FB).copy(alpha = 0.64f),
    )
    SonvaThemeMode.SYSTEM,
    SonvaThemeMode.DARK -> listOf(
      Color.Black.copy(alpha = 0.44f),
      Color(0xFF0A0B10).copy(alpha = 0.54f),
      Color.Black.copy(alpha = 0.72f),
    )
    SonvaThemeMode.COLORFUL -> listOf(
      accent.copy(alpha = 0.14f),
      Color(0xFF0B101C).copy(alpha = 0.24f),
      Color(0xFF070A12).copy(alpha = 0.44f),
    )
  }

  Box(modifier = modifier.fillMaxSize()) {
    if (modelData != null) {
      SubcomposeAsyncImage(
        model = modelData,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = 1.18f
            scaleY = 1.18f
          }
          .blur(28.dp)
          .alpha(primaryArtAlpha),
      )

      // Inverted lower reflection layer creating a subtle mirror-glass glow of the album art
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .fillMaxHeight(0.60f),
      ) {
        SubcomposeAsyncImage(
          model = modelData,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              scaleX = 1.16f
              scaleY = -1.16f
            }
            .blur(22.dp)
            .alpha(mirrorArtAlpha),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Transparent,
                  accent.copy(alpha = if (effectiveThemeMode == SonvaThemeMode.LIGHT) 0.08f else 0.14f),
                  Color.Transparent,
                )
              )
            ),
        )
      }
    } else if (hasFallbackWallpaper && effectiveThemeMode != SonvaThemeMode.DARK) {
      Image(
        painter = painterResource(R.drawable.sonva_background),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .blur(32.dp)
          .alpha(if (effectiveThemeMode == SonvaThemeMode.LIGHT) 0.12f else 0.20f),
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(washColors)),
    )
  }
}

@Composable
fun SonvaRadiantSeekThumb(
  accent: Color,
  isInteracting: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .width(18.dp)
      .height(48.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(18.dp)
        .testTag(testTag),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerGlowRadius = if (isInteracting) 18.dp.toPx() else 14.5.dp.toPx()
        val innerBloomRadius = if (isInteracting) 10.5.dp.toPx() else 8.5.dp.toPx()
        val coreRadius = if (isInteracting) 6.6.dp.toPx() else 5.2.dp.toPx()

        // Outer radiant aura
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              lerp(accent, Color.White, 0.55f).copy(alpha = if (isInteracting) 0.62f else 0.48f),
              accent.copy(alpha = if (isInteracting) 0.28f else 0.18f),
              Color.Transparent,
            ),
            center = center,
            radius = outerGlowRadius,
          ),
          radius = outerGlowRadius,
          center = center,
        )

        // Bright inner bloom
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White.copy(alpha = 0.90f),
              lerp(accent, Color.White, 0.35f).copy(alpha = 0.58f),
              Color.Transparent,
            ),
            center = center,
            radius = innerBloomRadius,
          ),
          radius = innerBloomRadius,
          center = center,
        )

        // Luminous jewel core
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              Color.White,
              lerp(accent, Color.White, 0.42f),
              accent,
            ),
            center = Offset(
              center.x - coreRadius * 0.28f,
              center.y - coreRadius * 0.28f,
            ),
            radius = coreRadius * 1.45f,
          ),
          radius = coreRadius,
          center = center,
        )

        // Crisp luminous rim
        drawCircle(
          color = Color.White.copy(alpha = 0.90f),
          radius = coreRadius,
          center = center,
          style = Stroke(width = 0.9.dp.toPx()),
        )

        // Subtle starlight sparkle at the top-left highlight
        val sparkleCenter = Offset(
          center.x - coreRadius * 0.32f,
          center.y - coreRadius * 0.32f,
        )
        val rayLen = if (isInteracting) 4.2.dp.toPx() else 3.2.dp.toPx()
        drawLine(
          color = Color.White.copy(alpha = 0.85f),
          start = Offset(sparkleCenter.x - rayLen, sparkleCenter.y),
          end = Offset(sparkleCenter.x + rayLen, sparkleCenter.y),
          strokeWidth = 0.9.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = Color.White.copy(alpha = 0.85f),
          start = Offset(sparkleCenter.x, sparkleCenter.y - rayLen),
          end = Offset(sparkleCenter.x, sparkleCenter.y + rayLen),
          strokeWidth = 0.9.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = Color.White,
          radius = 1.4.dp.toPx(),
          center = sparkleCenter,
        )
      }
    }
  }
}
