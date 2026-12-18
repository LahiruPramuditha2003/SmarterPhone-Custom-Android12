package co.smarterphone.custom.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

data class PagerMessage(
    val key: String,
    val pkg: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

data class MediaNowPlaying(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val packageName: String = ""
)

object LiveNotificationBus {
    private val _messages = MutableStateFlow<List<PagerMessage>>(emptyList())
    val messages: StateFlow<List<PagerMessage>> = _messages

    private val _todayCount = MutableStateFlow(0)
    val todayCount: StateFlow<Int> = _todayCount
    private var countDate: LocalDate = LocalDate.now()

    private val _media = MutableStateFlow(MediaNowPlaying())
    val media: StateFlow<MediaNowPlaying> = _media

    @Volatile
    var activeController: MediaController? = null

    fun updateMessages(list: List<PagerMessage>) {
        _messages.value = list
    }

    fun incrementCount() {
        val today = LocalDate.now()
        if (today != countDate) {
            countDate = today
            _todayCount.value = 1
        } else {
            _todayCount.value = _todayCount.value + 1
        }
    }

    fun ensureDateCurrent() {
        val today = LocalDate.now()
        if (today != countDate) {
            countDate = today
            _todayCount.value = 0
        }
    }

    fun updateMedia(m: MediaNowPlaying, ctrl: MediaController?) {
        _media.value = m
        activeController = ctrl
    }

    fun togglePlayPause() {
        val c = activeController ?: return
        val state = c.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun nextTrack() { activeController?.transportControls?.skipToNext() }
    fun prevTrack() { activeController?.transportControls?.skipToPrevious() }
}

class NotificationMonitorService : NotificationListenerService() {
    private var observedController: MediaController? = null
    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            observedController?.let { publishController(it) }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            observedController?.let { publishController(it) }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        registerMediaSessionListener()
        refreshAll()
    }

    override fun onListenerDisconnected() {
        unregisterMediaSessionListener()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        unregisterMediaSessionListener()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null && !sbn.isOngoing) {
            LiveNotificationBus.incrementCount()
        }
        refreshAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshAll()
    }

    private fun registerMediaSessionListener() {
        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val cn = ComponentName(this, NotificationMonitorService::class.java)
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                bindBestController(controllers.orEmpty())
            }
            sessionsListener?.let { runCatching { msm.removeOnActiveSessionsChangedListener(it) } }
            sessionsListener = listener
            msm.addOnActiveSessionsChangedListener(listener, cn)
        }
    }

    private fun unregisterMediaSessionListener() {
        runCatching {
            observedController?.unregisterCallback(controllerCallback)
            observedController = null
            sessionsListener?.let { listener ->
                val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
                msm.removeOnActiveSessionsChangedListener(listener)
            }
            sessionsListener = null
        }
    }

    private fun bindBestController(sessions: List<MediaController>) {
        val ctrl = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        if (observedController?.sessionToken != ctrl?.sessionToken) {
            runCatching { observedController?.unregisterCallback(controllerCallback) }
            observedController = ctrl
            runCatching { ctrl?.registerCallback(controllerCallback) }
        }
        if (ctrl != null) {
            publishController(ctrl)
        } else {
            LiveNotificationBus.updateMedia(MediaNowPlaying(), null)
        }
    }

    private fun publishController(ctrl: MediaController) {
        val meta = ctrl.metadata
        LiveNotificationBus.updateMedia(
            MediaNowPlaying(
                title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                isPlaying = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING,
                packageName = ctrl.packageName
            ),
            ctrl
        )
    }

    private fun refreshAll() {
        LiveNotificationBus.ensureDateCurrent()
        val pm = packageManager
        val items = runCatching {
            activeNotifications?.filter { !it.isOngoing }?.map { sbn ->
                val extras = sbn.notification.extras
                val appLabel = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                }.getOrDefault(sbn.packageName)
                PagerMessage(
                    key = sbn.key,
                    pkg = sbn.packageName,
                    appName = appLabel,
                    title = extras.getCharSequence("android.title")?.toString().orEmpty(),
                    text = extras.getCharSequence("android.text")?.toString().orEmpty(),
                    postTime = sbn.postTime
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())
        LiveNotificationBus.updateMessages(items)

        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = msm.getActiveSessions(ComponentName(this, NotificationMonitorService::class.java))
            bindBestController(sessions)
        }
    }
}
