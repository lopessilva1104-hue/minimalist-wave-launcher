package com.minimalist.wavelauncher.data.system

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalist.wavelauncher.data.local.db.AppMetadataDao
import com.minimalist.wavelauncher.data.local.db.NotificationSummaryDao
import com.minimalist.wavelauncher.data.local.db.NotificationSummaryEntity
import com.minimalist.wavelauncher.domain.model.DirectReplyHandle
import com.minimalist.wavelauncher.domain.model.InlineAppNotification
import com.minimalist.wavelauncher.domain.model.MediaPlaybackState
import com.minimalist.wavelauncher.domain.model.NotificationSummaryDigestItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationAndMediaBridge @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val appMetadataDao: AppMetadataDao,
    private val notificationSummaryDao: NotificationSummaryDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var serviceRef: WaveNotificationListenerService? = null

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    private val _notificationsByPackage = MutableStateFlow<Map<String, InlineAppNotification>>(emptyMap())
    val notificationsByPackage: StateFlow<Map<String, InlineAppNotification>> = _notificationsByPackage.asStateFlow()

    private val _mediaState = MutableStateFlow<MediaPlaybackState?>(null)
    val mediaState: StateFlow<MediaPlaybackState?> = _mediaState.asStateFlow()

    private var activeMediaController: MediaController? = null
    private var dismissedMediaPackage: String? = null

    val summaryDigestFlow: Flow<List<NotificationSummaryDigestItem>> =
        notificationSummaryDao.observeSummaryItems().map { list ->
            list.map {
                NotificationSummaryDigestItem(
                    key = it.notificationKey,
                    packageName = it.packageName,
                    appName = it.appName,
                    title = it.title,
                    text = it.text,
                    postedAt = it.postedAt
                )
            }
        }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            refreshMediaSnapshot()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            refreshMediaSnapshot()
        }

        override fun onSessionDestroyed() {
            refreshActiveMediaSessions()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindBestController(controllers)
        }

    fun isNotificationAccessEnabled(): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val myComponent = ComponentName(context, WaveNotificationListenerService::class.java).flattenToString()
        return flat.contains(myComponent)
    }

    fun attachService(service: WaveNotificationListenerService) {
        serviceRef = service
        _isListenerConnected.value = true
        registerMediaListener()
        syncAllActiveNotifications()
    }

    fun detachService() {
        unregisterMediaListener()
        serviceRef = null
        _isListenerConnected.value = false
        _notificationsByPackage.value = emptyMap()
        _mediaState.value = null
    }

    fun onNotificationPosted(sbn: StatusBarNotification) {
        scope.launch {
            processIncomingForSummaryIfNeeded(sbn)
            syncAllActiveNotifications()
        }
    }

    fun onNotificationRemoved() {
        scope.launch {
            syncAllActiveNotifications()
        }
    }

    private suspend fun processIncomingForSummaryIfNeeded(sbn: StatusBarNotification) {
        if (sbn.packageName == context.packageName || sbn.isOngoing) return
        val noisyPackages = appMetadataDao.getAllSnapshot()
            .asSequence()
            .filter { it.isNoisyMuted }
            .map { it.packageName }
            .toSet()

        if (sbn.packageName !in noisyPackages) return

        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val appName = runCatching {
            val info = context.packageManager.getApplicationInfo(sbn.packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)

        notificationSummaryDao.upsert(
            NotificationSummaryEntity(
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifBlank { appName },
                text = text,
                postedAt = sbn.postTime
            )
        )
    }

    fun syncAllActiveNotifications() {
        val service = serviceRef ?: return
        scope.launch {
            val sbns = runCatching { service.activeNotifications }.getOrNull() ?: return@launch
            val noisyPackages = appMetadataDao.getAllSnapshot()
                .asSequence()
                .filter { it.isNoisyMuted }
                .map { it.packageName }
                .toSet()

            val grouped = LinkedHashMap<String, MutableList<StatusBarNotification>>()
            for (sbn in sbns) {
                val pkg = sbn.packageName ?: continue
                if (pkg == context.packageName) continue
                // Skip muted noisy apps (they go to Scheduled Summary) and media transport notifications
                if (pkg in noisyPackages) continue
                val notif = sbn.notification ?: continue
                if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
                if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true) continue

                val title = notif.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (notif.extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: notif.extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) continue

                grouped.getOrPut(pkg) { ArrayList() }.add(sbn)
            }

            val mapped = LinkedHashMap<String, InlineAppNotification>()
            for ((pkg, list) in grouped) {
                val latest = list.maxByOrNull { it.postTime } ?: continue
                val notif = latest.notification
                val extras = notif.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()

                val replyHandle = extractDirectReplyHandle(notif)
                mapped[pkg] = InlineAppNotification(
                    key = latest.key,
                    packageName = pkg,
                    title = title,
                    text = text,
                    postedAt = latest.postTime,
                    count = list.size,
                    contentIntent = notif.contentIntent,
                    directReply = replyHandle
                )
            }
            _notificationsByPackage.value = mapped
        }
    }

    private fun extractDirectReplyHandle(notification: Notification): DirectReplyHandle? {
        val actions = notification.actions ?: return null
        for (action in actions) {
            val inputs = action.remoteInputs ?: continue
            val textInput = inputs.firstOrNull { it.allowFreeFormInput } ?: inputs.firstOrNull() ?: continue
            val intent = action.actionIntent ?: continue
            return DirectReplyHandle(
                actionIntent = intent,
                remoteInputs = inputs.toList(),
                resultKey = textInput.resultKey,
                placeholder = textInput.label?.toString()?.takeIf { it.isNotBlank() } ?: "Responder…"
            )
        }
        return null
    }

    fun dismissNotification(notificationKey: String) {
        runCatching {
            serviceRef?.cancelNotification(notificationKey)
        }
        _notificationsByPackage.value = _notificationsByPackage.value
            .filterValues { it.key != notificationKey }
    }

    fun openNotificationContent(notification: InlineAppNotification): Boolean {
        val pending = notification.contentIntent ?: return false
        return sendPendingIntentSafely(pending)
    }

    fun sendInlineReply(notification: InlineAppNotification, replyText: String): Boolean {
        val handle = notification.directReply ?: return false
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return false

        return runCatching {
            val fillInIntent = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            val resultsBundle = Bundle().apply {
                putCharSequence(handle.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(
                handle.remoteInputs.toTypedArray(),
                fillInIntent,
                resultsBundle
            )
            sendPendingIntentWithFillIn(handle.actionIntent, fillInIntent)
            dismissNotification(notification.key)
            true
        }.getOrDefault(false)
    }

    suspend fun clearSummaryDigest() {
        notificationSummaryDao.clearAll()
    }

    suspend fun removeSummaryItem(key: String) {
        notificationSummaryDao.deleteByKey(key)
    }

    // MediaSessionManager Integration
    private fun registerMediaListener() {
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return
        val component = ComponentName(context, WaveNotificationListenerService::class.java)
        runCatching {
            msm.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
            refreshActiveMediaSessions()
        }
    }

    private fun unregisterMediaListener() {
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        runCatching {
            msm?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            activeMediaController?.unregisterCallback(mediaCallback)
            activeMediaController = null
        }
    }

    fun refreshActiveMediaSessions() {
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return
        val component = ComponentName(context, WaveNotificationListenerService::class.java)
        val controllers = runCatching { msm.getActiveSessions(component) }.getOrNull()
        bindBestController(controllers)
    }

    private fun bindBestController(controllers: List<MediaController>?) {
        activeMediaController?.let { old ->
            runCatching { old.unregisterCallback(mediaCallback) }
        }

        val chosen = controllers?.firstOrNull { ctrl ->
            ctrl.playbackState?.state == PlaybackState.STATE_PLAYING ||
                ctrl.playbackState?.state == PlaybackState.STATE_BUFFERING
        } ?: controllers?.firstOrNull { ctrl ->
            ctrl.playbackState?.state == PlaybackState.STATE_PAUSED &&
                ctrl.metadata != null
        }

        activeMediaController = chosen
        if (chosen != null) {
            runCatching { chosen.registerCallback(mediaCallback, mainHandler) }
        }
        refreshMediaSnapshot()
    }

    private fun refreshMediaSnapshot() {
        val controller = activeMediaController
        if (controller == null) {
            _mediaState.value = null
            return
        }
        val state = controller.playbackState?.state
        val isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        if (isPlaying && dismissedMediaPackage == controller.packageName) {
            dismissedMediaPackage = null
        }
        if (!isPlaying && dismissedMediaPackage == controller.packageName) {
            _mediaState.value = null
            return
        }

        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?.takeIf { it.isNotBlank() }

        if (title.isNullOrBlank() && !isPlaying) {
            _mediaState.value = null
            return
        }

        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: controller.packageName

        val artBitmap: Bitmap? = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val scaledArt = artBitmap?.let { bmp ->
            runCatching {
                val scaled = if (bmp.width > 256 || bmp.height > 256) {
                    Bitmap.createScaledBitmap(bmp, 192, 192, true)
                } else {
                    bmp
                }
                scaled.asImageBitmap()
            }.getOrNull()
        }

        _mediaState.value = MediaPlaybackState(
            packageName = controller.packageName,
            title = title ?: "Reproduzindo áudio",
            artist = artist,
            isPlaying = isPlaying,
            albumArt = scaledArt,
            sessionActivity = controller.sessionActivity
        )
    }

    fun toggleMediaPlayPause() {
        val ctrl = activeMediaController ?: return
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
        }
    }

    fun skipMediaNext() {
        runCatching { activeMediaController?.transportControls?.skipToNext() }
    }

    fun skipMediaPrevious() {
        runCatching { activeMediaController?.transportControls?.skipToPrevious() }
    }

    fun openActiveMediaApp() {
        val current = _mediaState.value ?: return
        val openedViaPending = current.sessionActivity?.let { sendPendingIntentSafely(it) } ?: false
        if (!openedViaPending) {
            val launch = context.packageManager.getLaunchIntentForPackage(current.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                runCatching { context.startActivity(launch) }
            }
        }
    }

    fun dismissMediaPlayerCard() {
        val ctrl = activeMediaController ?: return
        if (ctrl.playbackState?.state == PlaybackState.STATE_PLAYING) {
            runCatching { ctrl.transportControls.pause() }
        }
        dismissedMediaPackage = ctrl.packageName
        _mediaState.value = null
    }

    private fun sendPendingIntentSafely(pendingIntent: PendingIntent): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }
                pendingIntent.send(
                    context,
                    0,
                    null,
                    null,
                    null,
                    null,
                    options.toBundle()
                )
            } else {
                pendingIntent.send()
            }
            true
        }.getOrDefault(false)
    }

    private fun sendPendingIntentWithFillIn(pendingIntent: PendingIntent, fillIn: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeBasic().apply {
                setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
            }
            pendingIntent.send(
                context,
                0,
                fillIn,
                null,
                null,
                null,
                options.toBundle()
            )
        } else {
            pendingIntent.send(context, 0, fillIn)
        }
    }
}
