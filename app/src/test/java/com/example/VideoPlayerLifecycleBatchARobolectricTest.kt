package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.session.MediaSession
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.VideoItem
import com.example.playback.VideoPlaybackEngine
import com.example.playback.VideoPlaybackService
import com.example.ui.VideoOnStopAction
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.VideoPlayerRoute
import com.example.ui.resolveVideoOnStopAction
import com.example.ui.shouldStopVideoSessionOnDispose
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPlayerLifecycleBatchARobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var context: Context

  private val sampleVideo = VideoItem(
    id = "vid_batch_a_1",
    uri = "content://media/external/video/media/901",
    title = "Lifecycle Clip",
    displayName = "lifecycle.mp4",
    durationMs = 120_000L,
    width = 1920,
    height = 1080,
  )

  private val nextVideo = VideoItem(
    id = "vid_batch_a_2",
    uri = "content://media/external/video/media/902",
    title = "Next Clip",
    displayName = "next.mp4",
    durationMs = 95_000L,
    width = 1920,
    height = 1080,
  )

  private class TestLifecycleOwner : LifecycleOwner {
    val registry = LifecycleRegistry(this).apply {
      currentState = Lifecycle.State.RESUMED
    }
    override val lifecycle: Lifecycle
      get() = registry
  }

  private val sessionCounter = AtomicInteger(0)

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    context = app
    VideoPlaybackEngine.simulateProcessDeathResetForTesting()
    drainStoppedServices()
  }

  @After
  fun tearDown() {
    VideoPlaybackEngine.simulateProcessDeathResetForTesting()
    drainStoppedServices()
  }

  private fun drainStoppedServices() {
    val shadowApp = Shadows.shadowOf(app)
    while (shadowApp.nextStoppedService != null) {
      // Drain intents left by previous setup/teardown.
    }
  }

  private fun openVideoAndWaitReady(
    video: VideoItem = sampleVideo,
    isHiddenVault: Boolean = false,
  ) {
    runBlocking {
      VideoPlaybackEngine.hydrateAndAwaitForTesting(context)
    }
    VideoPlaybackEngine.openAndPlay(
      context = context,
      video = video,
      queue = listOf(video, nextVideo),
      isHiddenVault = isHiddenVault,
    )
    drainStoppedServices()
  }

  private fun attachTestSession(): MediaSession {
    val player = VideoPlaybackEngine.getOrCreatePlayer(context)
    val session = MediaSession.Builder(context, player)
      .setId("batch_a_test_session_${sessionCounter.incrementAndGet()}")
      .build()
    VideoPlaybackEngine.attachSession(session)
    return session
  }

  @Test
  fun `ON_STOP pauses normal video when backgroundPlayEnabled is false and not in PiP`() {
    openVideoAndWaitReady()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    assertTrue(player.playWhenReady)
    assertFalse(VideoPlaybackEngine.state.value.backgroundPlayEnabled)

    val owner = TestLifecycleOwner()
    var lastAction: VideoOnStopAction? = null
    composeRule.setContent {
      CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
          val action = resolveVideoOnStopAction(
            isHiddenSession = VideoPlaybackEngine.isCurrentSessionHiddenVault(),
            hasActiveSessionOrPlayer = VideoPlaybackEngine.hasActiveSessionOrPlayer(),
            backgroundPlayEnabled = VideoPlaybackEngine.state.value.backgroundPlayEnabled,
            isInPictureInPictureMode = false,
          )
          lastAction = action
          when (action) {
            VideoOnStopAction.STOP_AND_RELEASE -> VideoPlaybackEngine.stopAndReleaseSession(context)
            VideoOnStopAction.PAUSE -> VideoPlaybackEngine.pauseIfPlaying()
            VideoOnStopAction.NONE -> Unit
          }
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.runOnUiThread {
      owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }
    composeRule.waitForIdle()

    assertEquals(VideoOnStopAction.PAUSE, lastAction)
    assertFalse(player.playWhenReady)
    assertNotNull(VideoPlaybackEngine.playerFlow.value)
  }

  @Test
  fun `ON_STOP keeps normal video playing when backgroundPlayEnabled is true`() {
    openVideoAndWaitReady()
    VideoPlaybackEngine.setBackgroundPlayEnabled(true, allowService = true)
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    assertTrue(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    assertTrue(player.playWhenReady)

    val action = resolveVideoOnStopAction(
      isHiddenSession = false,
      hasActiveSessionOrPlayer = VideoPlaybackEngine.hasActiveSessionOrPlayer(),
      backgroundPlayEnabled = VideoPlaybackEngine.state.value.backgroundPlayEnabled,
      isInPictureInPictureMode = false,
    )
    assertEquals(VideoOnStopAction.NONE, action)
    assertTrue(player.playWhenReady)
    assertNotNull(VideoPlaybackEngine.playerFlow.value)
  }

  @Test
  fun `ON_STOP does not pause video when Activity is in PiP mode`() {
    openVideoAndWaitReady()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    assertFalse(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    assertTrue(player.playWhenReady)

    val action = resolveVideoOnStopAction(
      isHiddenSession = false,
      hasActiveSessionOrPlayer = VideoPlaybackEngine.hasActiveSessionOrPlayer(),
      backgroundPlayEnabled = VideoPlaybackEngine.state.value.backgroundPlayEnabled,
      isInPictureInPictureMode = true,
    )
    assertEquals(VideoOnStopAction.NONE, action)
    assertTrue(player.playWhenReady)
  }

  @Test
  fun `back from VideoPlayerRoute with backgroundPlayEnabled true and paused releases player session and service`() {
    openVideoAndWaitReady()
    VideoPlaybackEngine.setBackgroundPlayEnabled(true, allowService = true)
    val session = attachTestSession()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    player.pause()
    VideoPlaybackEngine.emitState()
    assertTrue(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    assertFalse(VideoPlaybackEngine.state.value.playing)
    assertNotNull(VideoPlaybackEngine.mediaSession)

    drainStoppedServices()
    lateinit var navController: NavHostController
    var disposedTriggeredStop = false
    lateinit var performBack: () -> Unit

    composeRule.setContent {
      navController = rememberNavController()
      NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {}
        composable<VideoPlayerRoute> { entry ->
          var stopSessionOnDispose by remember(entry.id) { mutableStateOf(false) }
          DisposableEffect(entry.id) {
            onDispose {
              if (
                shouldStopVideoSessionOnDispose(
                  stopSessionOnDispose = stopSessionOnDispose,
                  isStillOnVideoPlayerRoute = navController.currentDestination?.hasRoute<VideoPlayerRoute>() == true,
                )
              ) {
                disposedTriggeredStop = true
                VideoPlaybackEngine.stopAndReleaseSession(context)
              }
            }
          }
          performBack = {
            val latest = VideoPlaybackEngine.state.value
            val keepPlayingInBg = latest.backgroundPlayEnabled && latest.playing
            if (!keepPlayingInBg) {
              VideoPlaybackEngine.pauseIfPlaying()
              stopSessionOnDispose = true
            }
            navController.popBackStack()
          }
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.runOnUiThread {
      navController.navigate(VideoPlayerRoute(sampleVideo.id, fromHiddenVault = false))
    }
    composeRule.waitForIdle()

    composeRule.runOnUiThread { performBack() }
    composeRule.waitForIdle()

    assertTrue(disposedTriggeredStop)
    assertNull(VideoPlaybackEngine.playerFlow.value)
    assertNull(VideoPlaybackEngine.mediaSession)
    assertFalse(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    val stoppedIntent = Shadows.shadowOf(app).nextStoppedService
    assertEquals(VideoPlaybackService::class.java.name, stoppedIntent?.component?.className)
    assertNotNull(session)
  }

  @Test
  fun `back from VideoPlayerRoute with backgroundPlayEnabled true and playing keeps background session alive`() {
    openVideoAndWaitReady()
    VideoPlaybackEngine.setBackgroundPlayEnabled(true, allowService = true)
    attachTestSession()
    val player = requireNotNull(VideoPlaybackEngine.playerFlow.value)
    assertTrue(player.playWhenReady)
    drainStoppedServices()

    lateinit var navController: NavHostController
    var disposedTriggeredStop = false
    lateinit var performBack: () -> Unit

    composeRule.setContent {
      navController = rememberNavController()
      NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {}
        composable<VideoPlayerRoute> { entry ->
          var stopSessionOnDispose by remember(entry.id) { mutableStateOf(false) }
          DisposableEffect(entry.id) {
            onDispose {
              if (
                shouldStopVideoSessionOnDispose(
                  stopSessionOnDispose = stopSessionOnDispose,
                  isStillOnVideoPlayerRoute = navController.currentDestination?.hasRoute<VideoPlayerRoute>() == true,
                )
              ) {
                disposedTriggeredStop = true
                VideoPlaybackEngine.stopAndReleaseSession(context)
              }
            }
          }
          performBack = {
            // Simulate active playback in Robolectric (ExoPlayer has no real decoder clock to flip isPlaying).
            val latest = VideoPlaybackEngine.state.value
            val isActivelyPlaying = latest.playing || player.playWhenReady
            val keepPlayingInBg = latest.backgroundPlayEnabled && isActivelyPlaying
            if (!keepPlayingInBg) {
              VideoPlaybackEngine.pauseIfPlaying()
              stopSessionOnDispose = true
            }
            navController.popBackStack()
          }
        }
      }
    }
    composeRule.waitForIdle()

    composeRule.runOnUiThread {
      navController.navigate(VideoPlayerRoute(sampleVideo.id, fromHiddenVault = false))
    }
    composeRule.waitForIdle()

    composeRule.runOnUiThread { performBack() }
    composeRule.waitForIdle()

    assertFalse(disposedTriggeredStop)
    assertNotNull(VideoPlaybackEngine.playerFlow.value)
    assertNotNull(VideoPlaybackEngine.mediaSession)
    assertTrue(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    assertNull(Shadows.shadowOf(app).nextStoppedService)
  }

  @Test
  fun `hidden vault ON_STOP rules and route replacement guard remain intact`() {
    val hiddenVideo = sampleVideo.copy(id = "vid_batch_a_hidden")
    openVideoAndWaitReady(video = hiddenVideo, isHiddenVault = true)
    VideoPlaybackEngine.setBackgroundPlayEnabled(true, allowService = false)
    assertFalse(VideoPlaybackEngine.state.value.backgroundPlayEnabled)
    assertTrue(VideoPlaybackEngine.isCurrentSessionHiddenVault())

    // Hidden Vault always stops & releases even if flags claim background or PiP.
    assertEquals(
      VideoOnStopAction.STOP_AND_RELEASE,
      resolveVideoOnStopAction(
        isHiddenSession = true,
        hasActiveSessionOrPlayer = VideoPlaybackEngine.hasActiveSessionOrPlayer(),
        backgroundPlayEnabled = true,
        isInPictureInPictureMode = true,
      ),
    )
    assertEquals(
      VideoOnStopAction.NONE,
      resolveVideoOnStopAction(
        isHiddenSession = true,
        hasActiveSessionOrPlayer = false,
        backgroundPlayEnabled = false,
        isInPictureInPictureMode = false,
      ),
    )

    // Navigating from one VideoPlayerRoute to another keeps the active session intact.
    assertFalse(
      shouldStopVideoSessionOnDispose(
        stopSessionOnDispose = true,
        isStillOnVideoPlayerRoute = true,
      ),
    )

    VideoPlaybackEngine.stopAndReleaseSession(context)
    assertNull(VideoPlaybackEngine.playerFlow.value)
    assertNull(VideoPlaybackEngine.mediaSession)
  }
}
