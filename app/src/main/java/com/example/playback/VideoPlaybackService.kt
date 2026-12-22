package com.example.playback

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.i18n.stringsFor
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

@OptIn(UnstableApi::class)
class VideoPlaybackService : MediaSessionService() {

  companion object {
    const val CHANNEL_ID = "sonva_video_playback_v1"
    const val NOTIFICATION_ID = 1002
    private val nextSessionSeq = AtomicInteger(0)
  }

  private var player: ExoPlayer? = null
  private var mediaSession: MediaSession? = null
  private val serviceJob = SupervisorJob()
  private val serviceScope = CoroutineScope(serviceJob + Dispatchers.Main.immediate)

  @Volatile
  private var currentLanguage: AppLanguage = AppLanguage.EN
  private var hasPostedStandbyNotification = false

  override fun onCreate() {
    super.onCreate()
    currentLanguage = EchoNotificationLocalizer.resolveLanguageImmediate(this)
    createChannel()

    val notificationProvider = SonvaVideoMediaNotificationProvider(
      context = this,
      languageProvider = { currentLanguage },
    ).apply {
      setSmallIcon(R.drawable.ic_notification)
    }
    setMediaNotificationProvider(notificationProvider)

    val videoPlayer = VideoPlaybackEngine.getOrCreatePlayer(this)
    player = videoPlayer

    if (!VideoPlaybackEngine.isCurrentSessionHiddenVault()) {
      mediaSession = createAndAttachMediaSession(videoPlayer)
    }

    serviceScope.launch {
      UserPreferencesRepository.getInstance(this@VideoPlaybackService)
        .languageFlow
        .distinctUntilChanged()
        .collect { lang ->
          EchoNotificationLocalizer.updateCachedLanguage(this@VideoPlaybackService, lang)
          if (lang != currentLanguage) {
            currentLanguage = lang
            createChannel()
            refreshNotificationForLanguageChange()
          }
        }
    }
  }

  private fun createAndAttachMediaSession(videoPlayer: ExoPlayer): MediaSession {
    val openIntent = PendingIntent.getActivity(
      this,
      20,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val session = MediaSession.Builder(this, videoPlayer)
      .setId("sonva_video_session_${nextSessionSeq.incrementAndGet()}")
      .setCallback(SonvaVideoSessionCallback())
      .setSessionActivity(openIntent)
      .setBitmapLoader(CacheBitmapLoader(SonvaMediaBitmapLoader(this)))
      .build()
    addSession(session)
    VideoPlaybackEngine.attachSession(session)
    return session
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (VideoPlaybackEngine.isCurrentSessionHiddenVault()) {
      mediaSession?.let { session ->
        VideoPlaybackEngine.detachSession(session)
        if (session in getSessions()) {
          runCatching { removeSession(session) }
        }
        runCatching { session.release() }
      }
      mediaSession = null
      hasPostedStandbyNotification = false
      stopSelf()
      return START_NOT_STICKY
    }

    val videoPlayer = VideoPlaybackEngine.getOrCreatePlayer(this)
    player = videoPlayer
    val existingLocal = mediaSession
    val activeEngineSession = VideoPlaybackEngine.mediaSession
    val needsFreshSession = existingLocal == null ||
      activeEngineSession !== existingLocal ||
      existingLocal.player !== videoPlayer
    if (needsFreshSession) {
      existingLocal?.let { stale ->
        VideoPlaybackEngine.detachSession(stale)
        if (stale in getSessions()) {
          runCatching { removeSession(stale) }
        }
        runCatching { stale.release() }
      }
      mediaSession = createAndAttachMediaSession(videoPlayer)
    }

    if (videoPlayer.mediaItemCount == 0) {
      tryStartForegroundStandby()
    }
    val result = super.onStartCommand(intent, flags, startId)
    mediaSession?.let { session ->
      if (videoPlayer.mediaItemCount > 0) {
        hasPostedStandbyNotification = false
        onUpdateNotification(session, videoPlayer.playWhenReady)
      }
    }
    return result
  }

  private fun tryStartForegroundStandby(): Boolean {
    return runCatching {
      val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
      } else {
        0
      }
      ServiceCompat.startForeground(
        this,
        NOTIFICATION_ID,
        buildStandbyNotification(),
        fgType,
      )
      hasPostedStandbyNotification = true
      true
    }.getOrDefault(false)
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
    if (VideoPlaybackEngine.isCurrentSessionHiddenVault()) return null
    return mediaSession
  }

  override fun onTaskRemoved(rootIntent: Intent?) {
    VideoPlaybackEngine.flushPlaybackPosition(this)
    super.onTaskRemoved(rootIntent)
  }

  override fun onDestroy() {
    serviceJob.cancel()
    VideoPlaybackEngine.flushPlaybackPosition(this)
    val localSession = mediaSession
    VideoPlaybackEngine.detachSession(localSession)
    localSession?.let { session ->
      if (session in getSessions()) {
        runCatching { removeSession(session) }
      }
      runCatching { session.release() }
    }
    hasPostedStandbyNotification = false
    mediaSession = null
    player = null
    super.onDestroy()
  }

  private fun refreshNotificationForLanguageChange() {
    val session = mediaSession ?: return
    if (VideoPlaybackEngine.isCurrentSessionHiddenVault()) return
    val videoPlayer = player
    if (videoPlayer != null && videoPlayer.mediaItemCount > 0) {
      hasPostedStandbyNotification = false
      onUpdateNotification(session, videoPlayer.playWhenReady)
    } else if (hasPostedStandbyNotification) {
      val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      mgr?.notify(NOTIFICATION_ID, buildStandbyNotification())
    }
  }

  internal fun buildStandbyNotification(): Notification {
    val lang = currentLanguage
    val openIntent = PendingIntent.getActivity(
      this,
      20,
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification)
      .setContentTitle(EchoNotificationLocalizer.standbyTitle(lang))
      .setContentText(EchoNotificationLocalizer.videoStandbyStatus(lang))
      .setContentIntent(openIntent)
      .setOnlyAlertOnce(true)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .build()
  }

  private fun createChannel() {
    EchoNotificationLocalizer.ensureVideoPlaybackChannel(this, currentLanguage)
  }

  private inner class SonvaVideoSessionCallback : MediaSession.Callback {

    override fun onConnect(
      session: MediaSession,
      controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult {
      if (VideoPlaybackEngine.isCurrentSessionHiddenVault()) {
        return MediaSession.ConnectionResult.reject()
      }
      val isOwnApp = controller.packageName == packageName
      if (isOwnApp) {
        return MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
      }
      // Allow external system media controllers (SystemUI/Bluetooth) to control active
      // playback without permitting external media queue injection or replacement.
      val restrictedPlayerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
        .buildUpon()
        .remove(Player.COMMAND_SET_MEDIA_ITEM)
        .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
        .build()
      return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
        .setAvailablePlayerCommands(restrictedPlayerCommands)
        .build()
    }

    override fun onAddMediaItems(
      mediaSession: MediaSession,
      controller: MediaSession.ControllerInfo,
      mediaItems: List<MediaItem>,
    ): ListenableFuture<List<MediaItem>> {
      if (VideoPlaybackEngine.isCurrentSessionHiddenVault() || controller.packageName != packageName) {
        return Futures.immediateFuture(emptyList())
      }
      return Futures.immediateFuture(mediaItems)
    }
  }

  private class SonvaVideoMediaNotificationProvider(
    context: Context,
    private val languageProvider: () -> AppLanguage,
  ) : DefaultMediaNotificationProvider(
    context,
    NotificationIdProvider { NOTIFICATION_ID },
    CHANNEL_ID,
    R.string.notification_channel_video,
  ) {

    override fun getMediaButtons(
      session: MediaSession,
      playerCommands: Player.Commands,
      customLayout: ImmutableList<CommandButton>,
      showPauseButton: Boolean,
    ): ImmutableList<CommandButton> {
      val baseButtons = super.getMediaButtons(session, playerCommands, customLayout, showPauseButton)
      val strings = stringsFor(languageProvider())
      val localized = ImmutableList.builder<CommandButton>()
      for (button in baseButtons) {
        if (button.sessionCommand != null) {
          localized.add(button)
          continue
        }
        val localizedName = when (button.playerCommand) {
          Player.COMMAND_PLAY_PAUSE ->
            if (showPauseButton) strings.notifActionPause else strings.notifActionPlay
          Player.COMMAND_SEEK_TO_PREVIOUS,
          Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> strings.notifActionPrevious
          Player.COMMAND_SEEK_TO_NEXT,
          Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> strings.notifActionNext
          else -> button.displayName
        }
        val builder = CommandButton.Builder(button.icon)
          .setPlayerCommand(button.playerCommand)
          .setDisplayName(localizedName)
          .setEnabled(button.isEnabled)
          .setExtras(button.extras)
        val slotArr = button.slots.toArray()
        if (slotArr.isNotEmpty()) {
          builder.setSlots(*slotArr)
        }
        localized.add(builder.build())
      }
      return localized.build()
    }

    override fun addNotificationActions(
      mediaSession: MediaSession,
      mediaButtons: ImmutableList<CommandButton>,
      builder: NotificationCompat.Builder,
      actionFactory: MediaNotification.ActionFactory,
    ): IntArray {
      val lang = languageProvider()
      val player = mediaSession.player
      builder.setSubText(
        EchoNotificationLocalizer.playbackStatus(
          isPlaying = player.isPlaying,
          playWhenReady = player.playWhenReady,
          playbackState = player.playbackState,
          language = lang,
        )
      )
      return super.addNotificationActions(mediaSession, mediaButtons, builder, actionFactory)
    }

    override fun getNotificationContentTitle(metadata: MediaMetadata): CharSequence {
      return EchoNotificationLocalizer.resolveMediaTitle(metadata.title, languageProvider())
    }
  }
}
