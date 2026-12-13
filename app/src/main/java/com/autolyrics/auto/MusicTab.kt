package com.autolyrics.auto

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.session.MediaControllerCompat
import androidx.media.MediaBrowserServiceCompat
import com.autolyrics.media.MediaTracker

/**
 * Test tab: finds out how much of Spotify's music this app is allowed to show.
 * It lists the up-next queue and tries to browse Spotify's library.
 */
class MusicTab(private val context: Context, private val tracker: MediaTracker) {

    private val handler = Handler(Looper.getMainLooper())
    private var browser: MediaBrowserCompat? = null
    private val waiting = mutableListOf<(String?) -> Unit>()

    fun handles(parentId: String): Boolean = parentId == ROOT || parentId.startsWith(LIBRARY_PREFIX)

    fun load(parentId: String, result: MediaBrowserServiceCompat.Result<MutableList<MediaBrowserCompat.MediaItem>>) {
        if (parentId == ROOT) {
            result.sendResult(rootItems())
            return
        }
        result.detach()
        var sent = false
        fun send(items: List<MediaBrowserCompat.MediaItem>) {
            if (sent) return
            sent = true
            result.sendResult(items.toMutableList())
        }
        handler.postDelayed({ send(listOf(note("Spotify did not answer"))) }, TIMEOUT_MS)

        connect { error ->
            val spotify = browser
            if (error != null || spotify == null) {
                send(listOf(note(error ?: "Spotify is not connected")))
                return@connect
            }
            val remoteId = parentId.removePrefix(LIBRARY_PREFIX).ifEmpty { spotify.root }
            spotify.subscribe(remoteId, object : MediaBrowserCompat.SubscriptionCallback() {
                override fun onChildrenLoaded(id: String, children: MutableList<MediaBrowserCompat.MediaItem>) {
                    val items = children.take(MAX_ITEMS).map { relabel(it) }
                    send(items.ifEmpty { listOf(note("Spotify sent no items")) })
                    spotify.unsubscribe(id)
                }

                override fun onError(id: String) {
                    send(listOf(note("Spotify refused to list this")))
                }
            })
        }
    }

    /** Returns true when [mediaId] belongs to this tab. */
    fun play(mediaId: String): Boolean {
        if (mediaId.startsWith(QUEUE_PREFIX)) {
            val queueId = mediaId.removePrefix(QUEUE_PREFIX).toLongOrNull() ?: return true
            tracker.activeController()?.transportControls?.skipToQueueItem(queueId)
            return true
        }
        if (mediaId.startsWith(SPOTIFY_PREFIX)) {
            val spotify = browser?.takeIf { it.isConnected } ?: return true
            MediaControllerCompat(context, spotify.sessionToken)
                .transportControls.playFromMediaId(mediaId.removePrefix(SPOTIFY_PREFIX), null)
            return true
        }
        return false
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        browser?.disconnect()
        browser = null
        waiting.clear()
    }

    private fun rootItems(): MutableList<MediaBrowserCompat.MediaItem> {
        val items = mutableListOf(folder(LIBRARY_PREFIX, "Spotify library"))
        val controller = tracker.activeController()
        val queue = controller?.queue.orEmpty()
        val activeId = controller?.playbackState?.activeQueueItemId
        val start = queue.indexOfFirst { it.queueId == activeId } + 1
        val upNext = queue.drop(start).take(MAX_QUEUE)
        if (upNext.isEmpty()) {
            items.add(note("Spotify is not sharing an up-next queue"))
        }
        for (entry in upNext) {
            items.add(
                song(
                    QUEUE_PREFIX + entry.queueId,
                    entry.description.title?.toString() ?: "Unknown song",
                    entry.description.subtitle?.toString()
                )
            )
        }
        return items
    }

    private fun connect(done: (String?) -> Unit) {
        if (browser?.isConnected == true) {
            done(null)
            return
        }
        waiting.add(done)
        if (browser != null) return

        val service = context.packageManager
            .queryIntentServices(Intent(SERVICE_ACTION).setPackage(SPOTIFY_PACKAGE), 0)
            .firstOrNull()?.serviceInfo
        if (service == null) {
            finish("Spotify's music browser was not found")
            return
        }
        val callback = object : MediaBrowserCompat.ConnectionCallback() {
            override fun onConnected() = finish(null)
            override fun onConnectionFailed() {
                browser = null
                finish("Spotify refused (connection failed)")
            }
            override fun onConnectionSuspended() {
                browser = null
                finish("Spotify closed the connection")
            }
        }
        browser = MediaBrowserCompat(
            context, ComponentName(service.packageName, service.name), callback, null
        ).also { it.connect() }
    }

    private fun finish(error: String?) {
        val callbacks = waiting.toList()
        waiting.clear()
        callbacks.forEach { it(error) }
    }

    private fun relabel(item: MediaBrowserCompat.MediaItem): MediaBrowserCompat.MediaItem {
        val source = item.description
        val prefix = if (item.isBrowsable) LIBRARY_PREFIX else SPOTIFY_PREFIX
        val description = MediaDescriptionCompat.Builder()
            .setMediaId(prefix + source.mediaId)
            .setTitle(source.title)
            .setSubtitle(source.subtitle)
            .build()
        val flag = if (item.isBrowsable) MediaBrowserCompat.MediaItem.FLAG_BROWSABLE
        else MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
        return MediaBrowserCompat.MediaItem(description, flag)
    }

    private fun folder(id: String, title: String) = MediaBrowserCompat.MediaItem(
        MediaDescriptionCompat.Builder().setMediaId(id).setTitle(title).build(),
        MediaBrowserCompat.MediaItem.FLAG_BROWSABLE
    )

    private fun song(id: String, title: String, subtitle: String?) = MediaBrowserCompat.MediaItem(
        MediaDescriptionCompat.Builder().setMediaId(id).setTitle(title).setSubtitle(subtitle).build(),
        MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
    )

    private fun note(text: String) = song("music_note", text, null)

    companion object {
        const val ROOT = "music_tab"
        private const val LIBRARY_PREFIX = "lib:"
        private const val SPOTIFY_PREFIX = "sp:"
        private const val QUEUE_PREFIX = "queue:"
        private const val SPOTIFY_PACKAGE = "com.spotify.music"
        private const val SERVICE_ACTION = "android.media.browse.MediaBrowserService"
        private const val TIMEOUT_MS = 6000L
        private const val MAX_ITEMS = 30
        private const val MAX_QUEUE = 10
    }
}
