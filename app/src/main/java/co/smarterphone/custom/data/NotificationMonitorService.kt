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

    private val _media = MutableStateFlow(MediaNowPlaying())
    val media: StateFlow<MediaNowPlaying> = _media

    var activeController: MediaController? = null

    fun updateMessages(list: List<PagerMessage>) {
        _messages.value = list
    }

    fun incrementCount() {
        _todayCount.value = _todayCount.value + 1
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
    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshAll()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        LiveNotificationBus.incrementCount()
        refreshAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshAll()
    }

    private fun refreshAll() {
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
            val ctrl = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            if (ctrl != null) {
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
            } else {
                LiveNotificationBus.updateMedia(MediaNowPlaying(), null)
            }
        }
    }
}
