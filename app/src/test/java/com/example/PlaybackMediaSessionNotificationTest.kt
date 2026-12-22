package com.example

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaBrowser
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AudioTrack
import com.example.data.model.QueueSource
import com.example.data.model.VideoItem
import com.example.playback.MediaEngineHolder
import com.example.playback.PlaybackService
import com.example.playback.SonvaMediaBitmapLoader
import com.example.playback.VideoPlaybackEngine
import com.example.playback.VideoPlaybackService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.Future

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(UnstableApi::class)
class PlaybackMediaSessionNotificationTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("media_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    MediaEngineHolder.resetForTesting()
    MediaEngineHolder.prepareForAppLaunch(context)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
  }

  @After
  fun tearDown() {
    MediaEngineHolder.resetForTesting()
    VideoPlaybackEngine.stopAndReleaseSession(context)
    context.getSharedPreferences("media_prefs", Context.MODE_PRIVATE).edit().clear().commit()
  }

  private fun <T> awaitWithLooper(future: Future<T>): T {
    val mainLooper = Shadows.shadowOf(Looper.getMainLooper())
    var attempts = 0
    while (!future.isDone && attempts < 200) {
      mainLooper.idle()
      Thread.sleep(5)
      attempts++
    }
    assertTrue("Timed out waiting for Media3 future on main looper", future.isDone)
    return future.get()
  }

  @Test
  fun `trackArtworkUri prefers cached art file, then albumArtUri, then sonva-art URI`() {
    val cachedFile = File(File(context.cacheDir, "album_art").apply { mkdirs() }, "audio_art_901.jpg")
    cachedFile.writeBytes(byteArrayOf(1, 2, 3))

    val fromCache = SonvaMediaBitmapLoader.trackArtworkUri(context, "901", "content://media/external/audio/albumart/9")
    assertEquals(Uri.fromFile(cachedFile), fromCache)

    cachedFile.delete()
    val fromMediaStore = SonvaMediaBitmapLoader.trackArtworkUri(context, "901", "content://media/external/audio/albumart/9")
    assertEquals(Uri.parse("content://media/external/audio/albumart/9"), fromMediaStore)

    val fromScheme = SonvaMediaBitmapLoader.trackArtworkUri(context, "901", "")
    assertEquals("sonva-art", fromScheme.scheme)
    assertEquals("901", fromScheme.lastPathSegment)
  }

  @Test
  fun `MediaEngineHolder populates MediaMetadata artworkUri, durationMs, playable flags, and music fields on active track`() {
    val track = AudioTrack(
      id = "track-art-1",
      uri = "content://media/external/audio/media/42",
      title = "Desert Pulse",
      artist = "Sonva Artist",
      album = "Midnight Session",
      albumArtUri = "content://media/external/audio/albumart/42",
      durationMs = 185_000L,
    )

    MediaEngineHolder.loadQueue(
      tracks = listOf(track),
      source = QueueSource.ALL_SONGS,
      startIndex = 0,
      autoPlay = false,
    )

    val player = MediaEngineHolder.player
    assertNotNull(player)
    val item = player!!.getMediaItemAt(0)
    assertEquals("Desert Pulse", item.mediaMetadata.title?.toString())
    assertEquals("Sonva Artist", item.mediaMetadata.artist?.toString())
    assertEquals("Midnight Session", item.mediaMetadata.albumTitle?.toString())
    assertEquals(Uri.parse("content://media/external/audio/albumart/42"), item.mediaMetadata.artworkUri)
    assertEquals(MediaMetadata.MEDIA_TYPE_MUSIC, item.mediaMetadata.mediaType)
    assertEquals(185_000L, item.mediaMetadata.durationMs)
    assertEquals(false, item.mediaMetadata.isBrowsable)
    assertEquals(true, item.mediaMetadata.isPlayable)
  }

  @Test
  fun `PlaybackService exposes Favorite and Repeat CommandButtons and handles custom commands`() {
    val track = AudioTrack(
      id = "track-cmd-1",
      uri = "content://media/external/audio/media/77",
      title = "Night Sky",
      artist = "Artist X",
      album = "Album Y",
      durationMs = 200_000L,
    )
    MediaEngineHolder.loadQueue(listOf(track), QueueSource.ALL_SONGS, 0, autoPlay = false)

    val controller = Robolectric.buildService(PlaybackService::class.java).create().startCommand(0, 0)
    val service = controller.get()
    val session = service.getSessions().firstOrNull()
    assertNotNull(session)

    val prefs = session!!.mediaButtonPreferences
    assertEquals(2, prefs.size)
    assertEquals(CommandButton.ICON_HEART_UNFILLED, prefs[0].icon)
    assertEquals(PlaybackService.ACTION_TOGGLE_FAVORITE, prefs[0].sessionCommand?.customAction)
    assertEquals(CommandButton.ICON_REPEAT_OFF, prefs[1].icon)
    assertEquals(PlaybackService.ACTION_CYCLE_REPEAT, prefs[1].sessionCommand?.customAction)

    MediaEngineHolder.toggleFavoriteForCurrent()
    MediaEngineHolder.cycleRepeatMode()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    val updated = session.mediaButtonPreferences
    assertEquals(CommandButton.ICON_HEART_FILLED, updated[0].icon)
    assertEquals(CommandButton.ICON_REPEAT_ONE, updated[1].icon)
    controller.destroy()
  }

  @Test
  fun `PlaybackService implements MediaLibraryService, advertises browse actions, and serves root and queue items`() {
    val track = AudioTrack(
      id = "track-browse-1",
      uri = "content://media/external/audio/media/88",
      title = "Sahara Wind",
      artist = "Sonva Artist",
      album = "Horizons",
      albumArtUri = "content://media/external/audio/albumart/88",
      durationMs = 242_000L,
    )
    MediaEngineHolder.loadQueue(listOf(track), QueueSource.ALL_SONGS, 0, autoPlay = false)

    val pm = context.packageManager
    val libraryMatches = pm.queryIntentServices(Intent(MediaLibraryService.SERVICE_INTERFACE), 0)
    val sessionMatches = pm.queryIntentServices(Intent(MediaSessionService.SERVICE_INTERFACE), 0)
    val legacyBrowseMatches = pm.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
    assertTrue(libraryMatches.any { it.serviceInfo.name == PlaybackService::class.java.name })
    assertTrue(sessionMatches.any { it.serviceInfo.name == PlaybackService::class.java.name })
    assertTrue(legacyBrowseMatches.any { it.serviceInfo.name == PlaybackService::class.java.name })

    val controller = Robolectric.buildService(PlaybackService::class.java).create().startCommand(0, 0)
    val service = controller.get()
    assertTrue(service is MediaLibraryService)

    assertNotNull(service.onBind(Intent(MediaLibraryService.SERVICE_INTERFACE)))
    assertNotNull(service.onBind(Intent(MediaSessionService.SERVICE_INTERFACE)))
    assertNotNull(service.onBind(Intent("android.media.browse.MediaBrowserService")))

    val session = service.getSessions().firstOrNull()
    assertNotNull(session)
    assertTrue(session is MediaLibraryService.MediaLibrarySession)

    val browser = awaitWithLooper(MediaBrowser.Builder(context, session!!.token).buildAsync())
    try {
      val rootResult = awaitWithLooper(browser.getLibraryRoot(null))
      assertEquals(LibraryResult.RESULT_SUCCESS, rootResult.resultCode)
      val rootItem = rootResult.value
      assertNotNull(rootItem)
      assertEquals(PlaybackService.ROOT_MEDIA_ID, rootItem!!.mediaId)
      assertEquals(true, rootItem.mediaMetadata.isBrowsable)
      assertFalse(rootItem.mediaMetadata.isPlayable == true)

      val childrenResult = awaitWithLooper(browser.getChildren(PlaybackService.ROOT_MEDIA_ID, 0, 20, null))
      assertEquals(LibraryResult.RESULT_SUCCESS, childrenResult.resultCode)
      val children = childrenResult.value
      assertNotNull(children)
      assertEquals(1, children!!.size)
      val child = children[0]
      assertEquals("Sahara Wind", child.mediaMetadata.title?.toString())
      assertEquals("Sonva Artist", child.mediaMetadata.artist?.toString())
      assertEquals("Horizons", child.mediaMetadata.albumTitle?.toString())
      assertEquals(242_000L, child.mediaMetadata.durationMs)
      assertEquals(true, child.mediaMetadata.isPlayable)

      val itemResult = awaitWithLooper(browser.getItem(child.mediaId))
      assertEquals(LibraryResult.RESULT_SUCCESS, itemResult.resultCode)
      assertEquals(child.mediaId, itemResult.value?.mediaId)

      assertEquals(
        SessionToken(context, ComponentName(context, PlaybackService::class.java)).serviceName,
        PlaybackService::class.java.name,
      )
    } finally {
      browser.release()
      controller.destroy()
    }
  }

  @Test
  fun `VideoPlaybackEngine populates video MediaMetadata and VideoPlaybackService creates session`() {
    val video = VideoItem(
      id = "vid-10",
      uri = "content://media/external/video/media/10",
      title = "Sample Clip",
      displayName = "sample.mp4",
      width = 1920,
      height = 1080,
      durationMs = 60_000L,
    )
    VideoPlaybackEngine.openAndPlay(context, video)

    val controller = Robolectric.buildService(VideoPlaybackService::class.java).create().startCommand(0, 0)
    val service = controller.get()
    val session = service.getSessions().firstOrNull()
    assertNotNull(session)
    val item = session!!.player.currentMediaItem
    assertNotNull(item)
    assertEquals("Sample Clip", item!!.mediaMetadata.title?.toString())
    assertEquals("1920x1080", item.mediaMetadata.subtitle?.toString())
    assertEquals(MediaMetadata.MEDIA_TYPE_VIDEO, item.mediaMetadata.mediaType)
    assertEquals("sonva-video", item.mediaMetadata.artworkUri?.scheme)
    controller.destroy()
  }
}
