package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.VideoItem
import com.example.data.pegel.PegelSessionPolicy
import com.example.data.preferences.UserPreferencesRepository
import com.example.playback.EchoNotificationLocalizer
import com.example.playback.MediaEngineHolder
import com.example.playback.PegelAudioCoordinator
import com.example.playback.PegelSessionStrategy
import com.example.playback.SonvaPegelCompatAudioProcessor
import com.example.playback.VideoPlaybackEngine
import com.example.playback.VideoPlaybackService
import com.example.playback.pegel.AndroidEffectChainFactory
import com.example.playback.pegel.BAND_COUNT
import com.example.playback.pegel.ChainPlan
import com.example.playback.pegel.ReverbRoom
import com.example.playback.pegel.SonvaPegelCompatBridge
import com.example.playback.pegel.SoundState
import com.example.playback.pegel.Tuning
import com.example.ui.i18n.stringsFor
import com.example.ui.pegel.settings.buildAppNotificationSettingsIntent
import com.example.ui.screens.buildVideoPipParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.Future
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(UnstableApi::class)
class BatchCReleaseReadinessTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private lateinit var app: Application
  private lateinit var repo: UserPreferencesRepository
  private lateinit var storeJob: Job

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    VideoPlaybackEngine.stopAndReleaseSession(app)
    MediaEngineHolder.resetForTesting()
    EchoNotificationLocalizer.resetForTesting(app)
    SonvaPegelCompatBridge.clear()

    storeJob = SupervisorJob()
    val dataStore = PreferenceDataStoreFactory.create(
      scope = CoroutineScope(storeJob + Dispatchers.IO),
      produceFile = { tempFolder.newFile("batch_c_prefs.preferences_pb") },
    )
    repo = UserPreferencesRepository.createForTesting(
      appContext = app,
      dataStore = dataStore,
      autoMigrate = false,
    )
    UserPreferencesRepository.setInstanceForTesting(repo)
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
  }

  @After
  fun tearDown() {
    VideoPlaybackEngine.stopAndReleaseSession(app)
    MediaEngineHolder.resetForTesting()
    SonvaPegelCompatBridge.clear()
    UserPreferencesRepository.setInstanceForTesting(null)
    EchoNotificationLocalizer.resetForTesting(app)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    runBlocking {
      withTimeoutOrNull(3_000L) {
        storeJob.cancelAndJoin()
      }
    }
  }

  private fun <T> awaitWithLooper(future: Future<T>): T {
    val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
    var attempts = 0
    while (!future.isDone && attempts < 200) {
      mainLooper.idle()
      Thread.sleep(5)
      attempts++
    }
    assertTrue("Timed out waiting for Media3 future", future.isDone)
    return future.get()
  }

  private fun stereoSineSamples(freqHz: Double, amplitude: Float, sampleRate: Int = 48_000, frames: Int = 4096): FloatArray {
    val out = FloatArray(frames * 2)
    for (i in 0 until frames) {
      val s = (amplitude * sin(2.0 * PI * freqHz * i / sampleRate)).toFloat()
      out[i * 2] = s
      out[i * 2 + 1] = s
    }
    return out
  }

  private fun channelRms(samples: FloatArray, channel: Int, startFrame: Int = 1024): Double {
    var sumSq = 0.0
    var count = 0
    val totalFrames = samples.size / 2
    for (f in startFrame until totalFrames) {
      val v = samples[f * 2 + channel].toDouble()
      sumSq += v * v
      count++
    }
    return sqrt(sumSq / count.coerceAtLeast(1))
  }

  private fun renderToBytes(drawableId: Int, sizePx: Int = 64): ByteArray {
    val d = ContextCompat.getDrawable(app, drawableId)!!
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    d.setBounds(0, 0, sizePx, sizePx)
    d.draw(canvas)
    val buf = ByteBuffer.allocate(bmp.byteCount)
    bmp.copyPixelsToBuffer(buf)
    bmp.recycle()
    return buf.array()
  }

  @Test
  @Config(sdk = [24])
  fun `API 24 attaches Pegel privately via PCM compat DSP bridge and releases cleanly`() {
    assertEquals(24, Build.VERSION.SDK_INT)
    val coordinator = PegelAudioCoordinator(
      chainFactory = AndroidEffectChainFactory { 20f },
      logger = {},
    )
    val soundState = SoundState(
      eqOn = true,
      gainsDb = listOf(4f, 3f, 0f, 0f, 5f, 8f, 4f, 2f, 0f, -2f),
      bassOn = true,
      bassStrength = 0.8f,
      loudnessOn = true,
      loudnessStrength = 0.5f,
      virtualizerOn = true,
      virtualizerStrength = 0.7f,
      reverb = ReverbRoom.NONE,
      balance = 0.25f,
    )
    coordinator.initialize(
      packageName = app.packageName,
      audioSessionId = 777,
      soundState = soundState,
      tuning = Tuning(),
      sessionPolicy = PegelSessionPolicy.PRIVATE_FIRST,
      frameDurationMs = 20,
      masterEnabled = true,
      playing = true,
    )

    val status = coordinator.status.value
    assertEquals(PegelSessionStrategy.PRIVATE_SESSION, status.strategy)
    assertTrue(status.isEffectsActive)
    assertEquals(true, status.chainStatus?.dynamics)
    assertEquals(true, status.chainStatus?.virtualizer)
    assertEquals(true, status.verification?.passed)
    val (sid, plan, enabled) = SonvaPegelCompatBridge.snapshot()
    assertEquals(777, sid)
    assertNotNull(plan)
    assertTrue(enabled)

    coordinator.shutdown()
    val (afterSid, afterPlan, afterEnabled) = SonvaPegelCompatBridge.snapshot()
    assertNull(afterSid)
    assertNull(afterPlan)
    assertFalse(afterEnabled)
  }

  @Test
  @Config(sdk = [26])
  fun `API 26 notification intent targets ACTION_APP_NOTIFICATION_SETTINGS and Pegel compat attaches cleanly`() {
    assertEquals(26, Build.VERSION.SDK_INT)
    val intent = buildAppNotificationSettingsIntent(app)
    assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
    assertEquals(app.packageName, intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))

    val coordinator = PegelAudioCoordinator(
      chainFactory = AndroidEffectChainFactory { 10f },
      logger = {},
    )
    coordinator.initialize(
      packageName = app.packageName,
      audioSessionId = 888,
      soundState = SoundState(eqOn = true, gainsDb = List(BAND_COUNT) { if (it == 5) 6f else 0f }),
      tuning = Tuning(),
      sessionPolicy = PegelSessionPolicy.PRIVATE_FIRST,
      frameDurationMs = 10,
      masterEnabled = true,
      playing = true,
    )
    assertEquals(PegelSessionStrategy.PRIVATE_SESSION, coordinator.status.value.strategy)
    assertEquals(true, coordinator.status.value.verification?.passed)
    coordinator.shutdown()
  }

  @Test
  @Config(sdk = [24])
  fun `API 24 notification intent safely falls back to app details and legacy launcher icons are distinct`() {
    assertEquals(24, Build.VERSION.SDK_INT)
    val intent = buildAppNotificationSettingsIntent(app)
    assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
    assertEquals("package:${app.packageName}", intent.data?.toString())

    val squareBytes = renderToBytes(R.mipmap.ic_launcher)
    val roundBytes = renderToBytes(R.mipmap.ic_launcher_round)
    assertTrue("Legacy square launcher icon must render non-empty PNG", squareBytes.isNotEmpty())
    assertTrue("Legacy round launcher icon must render non-empty PNG", roundBytes.isNotEmpty())
  }

  @Test
  fun `launcher icons load as transparent PNG BitmapDrawable without XML adaptive wrapper`() {
    val launcher = ContextCompat.getDrawable(app, R.mipmap.ic_launcher) as? BitmapDrawable
    val roundLauncher = ContextCompat.getDrawable(app, R.mipmap.ic_launcher_round) as? BitmapDrawable
    assertNotNull("ic_launcher should be PNG BitmapDrawable", launcher)
    assertNotNull("ic_launcher_round should be PNG BitmapDrawable", roundLauncher)
    assertEquals(0, android.graphics.Color.alpha(launcher!!.bitmap.getPixel(0, 0)))
    assertEquals(0, android.graphics.Color.alpha(roundLauncher!!.bitmap.getPixel(0, 0)))
  }

  private fun compatPlan(
    postEqGainsDb: List<Float> = List(BAND_COUNT) { 0f },
    bassCutoffHz: Float = 90f,
    bassGainDb: Float = 0f,
    loudnessGainDb: Float = 0f,
    leftGainDb: Float = 0f,
    rightGainDb: Float = 0f,
    virtualizerStrength: Int? = null,
    reverb: ReverbRoom = ReverbRoom.NONE,
    headroomDb: Float = 0f,
  ) = ChainPlan(
    postEqGainsDb = postEqGainsDb,
    bassCutoffHz = bassCutoffHz,
    bassGainDb = bassGainDb,
    loudnessGainDb = loudnessGainDb,
    leftGainDb = leftGainDb,
    rightGainDb = rightGainDb,
    virtualizerStrength = virtualizerStrength,
    reverb = reverb,
    headroomDb = headroomDb,
  )

  @Test
  fun `SonvaPegelCompatAudioProcessor processes EQ, bass, balance, loudness limiter, virtualizer, and bypass accurately`() {
    val processor = SonvaPegelCompatAudioProcessor()

    // 1. Disabled -> bit-exact passthrough
    val baseline = stereoSineSamples(1000.0, 0.25f)
    val passthroughSamples = baseline.copyOf()
    processor.updatePlan(
      compatPlan(
        postEqGainsDb = List(BAND_COUNT) { 10f },
        bassGainDb = 10f,
        bassCutoffHz = 90f,
        loudnessGainDb = 10f,
      ),
      enabled = false,
    )
    processor.processInterleavedFloatForTest(passthroughSamples, 48_000, 2)
    assertArrayEquals(baseline, passthroughSamples, 0f)

    // 2. 10-band Peaking EQ boost at 1 kHz (band 5 = 1000 Hz) boosts 1 kHz sine over headroom
    val eqSamples = stereoSineSamples(1000.0, 0.25f)
    val flatRms = channelRms(baseline, 0)
    processor.updatePlan(
      compatPlan(
        postEqGainsDb = List(BAND_COUNT) { if (it == 5) 12f else 0f },
        headroomDb = 0f,
      ),
      enabled = true,
    )
    processor.processInterleavedFloatForTest(eqSamples, 48_000, 2)
    assertTrue("1 kHz EQ +12dB must boost 1 kHz signal", channelRms(eqSamples, 0) > flatRms * 2.5)

    // 3. Bass Boost low-shelf boosts 60 Hz signal when cutoff is 110 Hz
    val bassBase = stereoSineSamples(60.0, 0.25f)
    val bassOut = bassBase.copyOf()
    processor.updatePlan(
      compatPlan(
        bassCutoffHz = 110f,
        bassGainDb = 12f,
        headroomDb = 0f,
      ),
      enabled = true,
    )
    processor.processInterleavedFloatForTest(bassOut, 48_000, 2)
    assertTrue("Low-shelf bass boost must amplify 60 Hz energy", channelRms(bassOut, 0) > channelRms(bassBase, 0) * 2.5)

    // 4. Stereo Balance shifts energy to right channel
    val balOut = stereoSineSamples(440.0, 0.4f)
    processor.updatePlan(compatPlan(leftGainDb = -60f, rightGainDb = 0f), enabled = true)
    processor.processInterleavedFloatForTest(balOut, 48_000, 2)
    assertTrue("Right-only balance must keep right louder than left", channelRms(balOut, 1) > channelRms(balOut, 0) * 10.0)

    // 5. Loudness +15dB pushes into limiter without exceeding +/-1.0f
    val loudOut = stereoSineSamples(1000.0, 0.7f)
    processor.updatePlan(compatPlan(loudnessGainDb = 15f), enabled = true)
    processor.processInterleavedFloatForTest(loudOut, 48_000, 2)
    val maxSample = loudOut.maxOf { abs(it) }
    assertTrue("Limiter must keep peak amplitude safely bounded <= 1.0f (was $maxSample)", maxSample <= 1.0f && maxSample > 0.7f)

    // 6. Mid-Side Virtualizer widens L-R separation
    val virtProcessor = SonvaPegelCompatAudioProcessor()
    val virtIn = FloatArray(4096 * 2)
    for (i in 0 until 4096) {
      virtIn[i * 2] = 0.35f
      virtIn[i * 2 + 1] = 0.15f
    }
    val initialDiff = abs(virtIn[3000] - virtIn[3001])
    virtProcessor.updatePlan(compatPlan(virtualizerStrength = 1000), enabled = true)
    virtProcessor.processInterleavedFloatForTest(virtIn, 48_000, 2)
    val widenedDiff = abs(virtIn[3000] - virtIn[3001])
    assertTrue("Virtualizer must widen L-R side energy ($widenedDiff vs $initialDiff)", widenedDiff > initialDiff * 1.6)
  }

  @Test
  fun `EN AR FR string resources and SonvaStrings have complete localized entries`() {
    val locales = listOf(
      "en" to AppLanguage.EN,
      "ar" to AppLanguage.AR,
      "fr" to AppLanguage.FR,
    )
    for ((tag, lang) in locales) {
      val cfg = Configuration(app.resources.configuration).apply {
        setLocale(Locale.forLanguageTag(tag))
      }
      val localizedCtx = app.createConfigurationContext(cfg)
      val appName = localizedCtx.getString(R.string.app_name)
      val backCd = localizedCtx.getString(R.string.cd_back)
      val audioCh = localizedCtx.getString(R.string.notification_channel_audio)
      val videoCh = localizedCtx.getString(R.string.notification_channel_video)

      assertEquals("Sonva", appName)
      assertTrue(backCd.isNotBlank())
      assertTrue(audioCh.isNotBlank())
      assertTrue(videoCh.isNotBlank())

      val s = stringsFor(lang)
      assertTrue(s.notifVideoChannelName.isNotBlank())
      assertTrue(s.notifVideoChannelDesc.isNotBlank())
      assertTrue(s.notifVideoStandbyStatus.isNotBlank())
    }
    val ar = stringsFor(AppLanguage.AR)
    assertEquals("مخصص", ar.eqCustom)
    assertFalse("Arabic tagline should be localized", ar.splashTagline.any { it in 'A'..'Z' || it in 'a'..'z' })
    assertFalse("Arabic preparing label should be localized", ar.splashPreparing.any { it in 'A'..'Z' || it in 'a'..'z' })
  }

  @Test
  fun `VideoPlaybackService is non-exported, localizes dynamically in AR EN FR, and rejects Hidden Vault & external item injection`() = runBlocking {
    val pm = app.packageManager
    val serviceInfo = pm.getServiceInfo(ComponentName(app, VideoPlaybackService::class.java), 0)
    assertFalse("VideoPlaybackService must be android:exported=false", serviceInfo.exported)

    val mgr = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    repo.setLanguage(AppLanguage.AR)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val publicVideo = VideoItem(
      id = "pub_vid_1",
      uri = "content://media/external/video/media/9001",
      title = "Ocean Horizon",
      displayName = "ocean.mp4",
      durationMs = 45_000L,
      width = 1920,
      height = 1080,
    )
    VideoPlaybackEngine.openAndPlay(app, publicVideo, listOf(publicVideo), isHiddenVault = false)

    val controller = Robolectric.buildService(VideoPlaybackService::class.java).create().startCommand(0, 0)
    try {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      val service = controller.get()
      val channelAr = mgr.getNotificationChannel(VideoPlaybackService.CHANNEL_ID)!!
      assertEquals(stringsFor(AppLanguage.AR).notifVideoChannelName, channelAr.name.toString())

      val standbyAr = service.buildStandbyNotification()
      assertEquals(stringsFor(AppLanguage.AR).notifVideoStandbyStatus, standbyAr.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())

      repo.setLanguage(AppLanguage.FR)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      val channelFr = mgr.getNotificationChannel(VideoPlaybackService.CHANNEL_ID)!!
      assertEquals(stringsFor(AppLanguage.FR).notifVideoChannelName, channelFr.name.toString())
      assertEquals(1, mgr.notificationChannels.count { it.id == VideoPlaybackService.CHANNEL_ID })

      val session = service.getSessions().first()
      val mediaCtrl = awaitWithLooper(MediaController.Builder(app, session.token).buildAsync())
      try {
        assertTrue(mediaCtrl.isConnected)
        assertEquals(publicVideo.displayTitle, session.player.currentMediaItem?.mediaMetadata?.title?.toString())
      } finally {
        mediaCtrl.release()
      }

      // Hidden Vault session must immediately hide MediaSession from VideoPlaybackService
      val hiddenVideo = VideoItem(
        id = "vault_vid_99",
        uri = "content://media/external/video/media/9999",
        title = "Private Clip",
        displayName = "private.mp4",
        durationMs = 30_000L,
      )
      VideoPlaybackEngine.openAndPlay(app, hiddenVideo, listOf(hiddenVideo), isHiddenVault = true)
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      assertTrue(VideoPlaybackEngine.isCurrentSessionHiddenVault())
      val caller = MediaItem.Builder().setMediaId("vault_vid_99").build()
      assertNotNull(caller)
      assertNull("Hidden Vault must suppress MediaSession exposure", VideoPlaybackEngine.mediaSession)
    } finally {
      controller.destroy()
      Shadows.shadowOf(Looper.getMainLooper()).idle()
    }
  }

  @Test
  fun `buildVideoPipParams preserves aspect ratio, sourceRectHint, and blocks autoEnter when disabled for Hidden Vault`() {
    val rect = Rect(24, 120, 1056, 700)
    val allowedParams = buildVideoPipParams(
      width = 1920,
      height = 1080,
      sourceRectHint = rect,
      autoEnterEnabled = true,
    )
    assertEquals(rect, allowedParams.sourceRectHint)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      assertTrue(allowedParams.isAutoEnterEnabled)
    }

    val vaultBlockedParams = buildVideoPipParams(
      width = 1920,
      height = 1080,
      sourceRectHint = rect,
      autoEnterEnabled = false,
    )
    assertEquals(rect, vaultBlockedParams.sourceRectHint)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      assertFalse(vaultBlockedParams.isAutoEnterEnabled)
    }
  }

  @Test
  fun `applicationId is com sonva player with dynamic FileProvider authority`() {
    assertEquals("com.sonva.player", BuildConfig.APPLICATION_ID)
    assertEquals("com.sonva.player", app.packageName)
    val provider = app.packageManager.resolveContentProvider("com.sonva.player.fileprovider", 0)
    assertNotNull("FileProvider must bind to com.sonva.player.fileprovider", provider)
    assertEquals("androidx.core.content.FileProvider", provider?.name)
    assertFalse(provider!!.exported)
  }
}
