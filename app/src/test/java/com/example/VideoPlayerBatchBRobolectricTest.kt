package com.example

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.VideoItem
import com.example.playback.SubtitleEncoding
import com.example.playback.SubtitleEncodingHelper
import com.example.playback.VideoPlaybackEngine
import com.example.ui.screens.applyVideoSurfaceTransform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPlayerBatchBRobolectricTest {

  private lateinit var context: Context
  private lateinit var tempDir: File

  private val video1 = VideoItem(
    id = "vid_batch_b_1",
    uri = "content://media/external/video/media/951",
    title = "Batch B Clip 1",
    displayName = "clip1.mp4",
    durationMs = 120_000L,
    width = 1920,
    height = 1080,
  )

  private val video2 = VideoItem(
    id = "vid_batch_b_2",
    uri = "content://media/external/video/media/952",
    title = "Batch B Clip 2",
    displayName = "clip2.mp4",
    durationMs = 150_000L,
    width = 1920,
    height = 1080,
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "batch_b_test_subs").apply {
      deleteRecursively()
      mkdirs()
    }
    VideoPlaybackEngine.simulateProcessDeathResetForTesting()
    VideoPlaybackEngine.subtitleIoDispatcher = Dispatchers.Unconfined
  }

  @After
  fun tearDown() {
    VideoPlaybackEngine.simulateProcessDeathResetForTesting()
    VideoPlaybackEngine.subtitleIoDispatcher = Dispatchers.IO
    tempDir.deleteRecursively()
  }

  private fun openReadyVideo(video: VideoItem = video1) {
    runBlocking {
      VideoPlaybackEngine.hydrateAndAwaitForTesting(context)
    }
    VideoPlaybackEngine.openAndPlay(
      context = context,
      video = video,
      queue = listOf(video1, video2),
      isHiddenVault = false,
    )
  }

  private fun writeSubtitleFile(name: String, content: String, charset: Charset, bom: Boolean = false): File {
    val file = File(tempDir, name)
    val bytes = content.toByteArray(charset)
    if (bom) {
      val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + bytes
      file.writeBytes(withBom)
    } else {
      file.writeBytes(bytes)
    }
    return file
  }

  private fun inflateSonvaPlayerView(): PlayerView {
    return LayoutInflater.from(context)
      .inflate(R.layout.view_sonva_player, FrameLayout(context), false) as PlayerView
  }

  @Test
  fun `mirror transform flips videoSurfaceView only and keeps SubtitleView unmirrored`() {
    val playerView = inflateSonvaPlayerView()
    val surfaceView = requireNotNull(playerView.videoSurfaceView)
    val subtitleView = requireNotNull(playerView.subtitleView)

    applyVideoSurfaceTransform(playerView, scaleX = -1f, scaleY = 1f)

    assertEquals(-1f, surfaceView.scaleX, 0.001f)
    assertEquals(1f, surfaceView.scaleY, 0.001f)
    assertEquals(1f, subtitleView.scaleX, 0.001f)
    assertEquals(1f, subtitleView.scaleY, 0.001f)
    assertEquals(1f, playerView.scaleX, 0.001f)
    assertEquals(1f, playerView.scaleY, 0.001f)
    assertTrue(playerView.clipChildren)
    assertTrue((surfaceView.parent as ViewGroup).clipChildren)
  }

  @Test
  fun `zoom transform scales videoSurfaceView only and keeps SubtitleView independent and clipped`() {
    val playerView = inflateSonvaPlayerView()
    val surfaceView = requireNotNull(playerView.videoSurfaceView)
    val subtitleView = requireNotNull(playerView.subtitleView)

    applyVideoSurfaceTransform(playerView, scaleX = 2.25f, scaleY = 2.25f)

    assertEquals(2.25f, surfaceView.scaleX, 0.001f)
    assertEquals(2.25f, surfaceView.scaleY, 0.001f)
    assertEquals(1f, subtitleView.scaleX, 0.001f)
    assertEquals(1f, subtitleView.scaleY, 0.001f)
    assertEquals(1f, playerView.scaleX, 0.001f)
    assertEquals(1f, playerView.scaleY, 0.001f)
    assertTrue(playerView.clipChildren)
    assertTrue(playerView.clipToPadding)
    assertTrue((surfaceView.parent as ViewGroup).clipChildren)
  }

  @Test
  fun `adding external subtitle clears prior TEXT override while preserving AUDIO override`() {
    openReadyVideo()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)

    val audioGroup = TrackGroup(
      "audio_0",
      Format.Builder().setId("a0").setSampleMimeType(MimeTypes.AUDIO_AAC).setLanguage("ar").build(),
    )
    val textGroup = TrackGroup(
      "text_0",
      Format.Builder().setId("t0").setSampleMimeType(MimeTypes.APPLICATION_SUBRIP).setLanguage("en").build(),
    )
    player.trackSelectionParameters = player.trackSelectionParameters
      .buildUpon()
      .setOverrideForType(TrackSelectionOverride(audioGroup, 0))
      .setOverrideForType(TrackSelectionOverride(textGroup, 0))
      .build()
    assertTrue(player.trackSelectionParameters.overrides.containsKey(audioGroup))
    assertTrue(player.trackSelectionParameters.overrides.containsKey(textGroup))

    val srtFile = writeSubtitleFile(
      name = "external_ar.srt",
      content = "1\n00:00:01,000 --> 00:00:03,000\nمرحباً بالعالم!\n",
      charset = StandardCharsets.UTF_8,
    )
    runBlocking {
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(srtFile))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
    }

    assertTrue(player.trackSelectionParameters.overrides.containsKey(audioGroup))
    assertFalse(player.trackSelectionParameters.overrides.containsKey(textGroup))
    val configs = VideoPlaybackEngine.getExternalSubtitleConfigsForTesting()
    assertEquals(1, configs.size)
    assertEquals(C.SELECTION_FLAG_DEFAULT, configs[0].selectionFlags)
    assertEquals("ar", configs[0].language)
    assertEquals(configs[0].id, VideoPlaybackEngine.getPendingExternalSubtitleIdForTesting())
  }

  @Test
  fun `adding second external subtitle promotes it as sole default and pending selection`() {
    openReadyVideo()
    val first = writeSubtitleFile(
      name = "sub_first.srt",
      content = "1\n00:00:01,000 --> 00:00:03,000\nFirst subtitle\n",
      charset = StandardCharsets.UTF_8,
    )
    val second = writeSubtitleFile(
      name = "sub_second.srt",
      content = "1\n00:00:01,000 --> 00:00:03,000\nالترجمة الثانية\n",
      charset = StandardCharsets.UTF_8,
    )

    runBlocking {
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(first))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(second))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
    }

    val configs = VideoPlaybackEngine.getExternalSubtitleConfigsForTesting()
    assertEquals(2, configs.size)
    assertEquals(0, configs[0].selectionFlags)
    assertEquals(C.SELECTION_FLAG_DEFAULT, configs[1].selectionFlags)
    assertEquals("ar", configs[1].language)
    assertEquals(configs[1].id, VideoPlaybackEngine.getPendingExternalSubtitleIdForTesting())
    assertNotEquals(configs[0].id, configs[1].id)
  }

  @Test
  fun `switching to next video clears stale AUDIO and TEXT track overrides and external subtitles`() {
    openReadyVideo(video1)
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)

    val audioGroup = TrackGroup(
      "audio_old",
      Format.Builder().setId("ao").setSampleMimeType(MimeTypes.AUDIO_AAC).setLanguage("fr").build(),
    )
    val textGroup = TrackGroup(
      "text_old",
      Format.Builder().setId("to").setSampleMimeType(MimeTypes.APPLICATION_SUBRIP).setLanguage("en").build(),
    )
    player.trackSelectionParameters = player.trackSelectionParameters
      .buildUpon()
      .setOverrideForType(TrackSelectionOverride(audioGroup, 0))
      .setOverrideForType(TrackSelectionOverride(textGroup, 0))
      .build()

    val sub = writeSubtitleFile(
      name = "old_video_sub.srt",
      content = "1\n00:00:01,000 --> 00:00:03,000\nOld video line\n",
      charset = StandardCharsets.UTF_8,
    )
    runBlocking {
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(sub))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
    }

    assertTrue(VideoPlaybackEngine.playNextVideo())
    assertEquals(video2.id, VideoPlaybackEngine.state.value.currentVideo?.id)
    assertTrue(player.trackSelectionParameters.overrides.isEmpty())
    assertTrue(VideoPlaybackEngine.getExternalSubtitleConfigsForTesting().isEmpty())
    assertNull(VideoPlaybackEngine.getPendingExternalSubtitleIdForTesting())
  }

  @Test
  fun `adding external subtitle while paused at 42000ms never flips playWhenReady to true and preserves position`() {
    openReadyVideo()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    player.seekTo(42_000L)
    player.pause()
    assertFalse(player.playWhenReady)

    val observedPlayWhenReady = mutableListOf<Boolean>()
    val listener = object : Player.Listener {
      override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        observedPlayWhenReady.add(playWhenReady)
      }
    }
    player.addListener(listener)

    val sub = writeSubtitleFile(
      name = "paused_sub.srt",
      content = "1\n00:00:40,000 --> 00:00:45,000\nنص أثناء الإيقاف المؤقت\n",
      charset = StandardCharsets.UTF_8,
    )
    runBlocking {
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(sub))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
    }
    player.removeListener(listener)

    assertFalse(player.playWhenReady)
    assertTrue("playWhenReady unexpectedly flipped to true: $observedPlayWhenReady", observedPlayWhenReady.none { it })
    assertEquals(42_000L, player.currentPosition)
  }

  @Test
  fun `adding external subtitle while playing preserves active playback intent and current position`() {
    openReadyVideo()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    player.seekTo(18_500L)
    assertTrue(player.playWhenReady)

    val sub = writeSubtitleFile(
      name = "playing_sub.srt",
      content = "1\n00:00:18,000 --> 00:00:22,000\nاستمرار التشغيل\n",
      charset = StandardCharsets.UTF_8,
    )
    runBlocking {
      VideoPlaybackEngine.addExternalSubtitle(context, Uri.fromFile(sub))
      VideoPlaybackEngine.awaitPendingSubtitleLoadForTesting()
    }

    assertTrue(player.playWhenReady)
    assertEquals(18_500L, player.currentPosition)
  }

  @Test
  fun `arabic UTF-8 SRT keeps original URI untouched while Windows-1256 SRT transcodes cleanly to UTF-8 cache`() {
    val arabicSample = "1\n00:00:01,000 --> 00:00:04,500\nمرحباً بكم في سونفا، كيف حالكم؟ 2026!\n"

    // 1. UTF-8 without BOM
    val utf8File = writeSubtitleFile("ar_utf8.srt", arabicSample, StandardCharsets.UTF_8, bom = false)
    val utf8Uri = Uri.fromFile(utf8File)
    val utf8Result = SubtitleEncodingHelper.resolvePlayableSubtitle(context, utf8Uri, utf8File.name)
    assertEquals(utf8Uri, utf8Result.uri)
    assertNull(utf8Result.transcodedTempFile)
    assertEquals("ar", utf8Result.language)

    // 2. UTF-8 with BOM
    val bomFile = writeSubtitleFile("ar_utf8_bom.srt", arabicSample, StandardCharsets.UTF_8, bom = true)
    val bomUri = Uri.fromFile(bomFile)
    val bomInspection = bomFile.inputStream().use { SubtitleEncodingHelper.inspectStream(it) }
    assertEquals(SubtitleEncoding.UTF_8, bomInspection.encoding)
    assertTrue(bomInspection.containsArabic)
    val bomResult = SubtitleEncodingHelper.resolvePlayableSubtitle(context, bomUri, bomFile.name)
    assertEquals(bomUri, bomResult.uri)
    assertNull(bomResult.transcodedTempFile)

    // 3. Windows-1256 (CP1256)
    val cp1256 = Charset.forName("windows-1256")
    val cp1256File = writeSubtitleFile("ar_cp1256.srt", arabicSample, cp1256, bom = false)
    val originalBytes = cp1256File.readBytes()
    val cp1256Uri = Uri.fromFile(cp1256File)

    val cp1256Inspection = cp1256File.inputStream().use { SubtitleEncodingHelper.inspectStream(it) }
    assertEquals(SubtitleEncoding.WINDOWS_1256, cp1256Inspection.encoding)

    val cp1256Result = SubtitleEncodingHelper.resolvePlayableSubtitle(context, cp1256Uri, cp1256File.name)
    val transcodedFile = requireNotNull(cp1256Result.transcodedTempFile)
    assertTrue(transcodedFile.exists())
    assertNotEquals(cp1256Uri, cp1256Result.uri)
    assertEquals("ar", cp1256Result.language)
    assertEquals(arabicSample, transcodedFile.readText(StandardCharsets.UTF_8))
    // Original source file must remain byte-for-byte untouched.
    assertArrayEquals(originalBytes, cp1256File.readBytes())

    // 4. Size-limit guard (streaming, never buffers unbounded files)
    val oversized = ByteArrayInputStream(ByteArray(128) { 'A'.code.toByte() })
    val capped = SubtitleEncodingHelper.inspectStream(oversized, maxBytes = 64L)
    assertTrue(capped.exceedsSizeLimit)
  }
}
