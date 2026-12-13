package com.autolyrics.auto

import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import com.autolyrics.media.MediaTracker

/**
 * The "Up next" tab: the player's queue, so a song can be picked without leaving
 * the lyrics app. Spotify refuses to let this app browse its library.
 */
class MusicTab(private val tracker: MediaTracker) {

    /**
     * [asFolders]: rows open a page instead of "playing". The car shows an error
     * for a playable row when this app's own session never starts playing.
     */
    fun items(asFolders: Boolean): MutableList<MediaBrowserCompat.MediaItem> {
        val controller = tracker.activeController()
        val queue = controller?.queue.orEmpty()
        val activeId = controller?.playbackState?.activeQueueItemId
        val start = queue.indexOfFirst { it.queueId == activeId } + 1
        val items = queue.drop(start).take(MAX_QUEUE).map { entry ->
            song(
                QUEUE_PREFIX + entry.queueId,
                entry.description.title?.toString() ?: "Unknown song",
                entry.description.subtitle?.toString(),
                if (asFolders) MediaBrowserCompat.MediaItem.FLAG_BROWSABLE
                else MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
            )
        }.toMutableList()
        if (items.isEmpty()) items.add(song("queue_empty", "Nothing queued", null))
        return items
    }

    fun isQueueEntry(id: String) = id.startsWith(QUEUE_PREFIX)

    /** Skips to the picked song and describes it on the page that opens. */
    fun open(id: String): MutableList<MediaBrowserCompat.MediaItem> {
        val queueId = id.removePrefix(QUEUE_PREFIX).toLongOrNull()
        val entry = tracker.activeController()?.queue.orEmpty().firstOrNull { it.queueId == queueId }
        play(id)
        val title = entry?.description?.title?.toString() ?: "Song picked"
        return mutableListOf(song("queue_picked", title, "Go back for the lyrics"))
    }

    /** Returns true when [mediaId] belongs to this tab. */
    fun play(mediaId: String): Boolean {
        if (!mediaId.startsWith(QUEUE_PREFIX)) return false
        val queueId = mediaId.removePrefix(QUEUE_PREFIX).toLongOrNull() ?: return true
        tracker.activeController()?.transportControls?.skipToQueueItem(queueId)
        return true
    }

    private fun song(
        id: String,
        title: String,
        subtitle: String?,
        flags: Int = MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
    ) = MediaBrowserCompat.MediaItem(
        MediaDescriptionCompat.Builder().setMediaId(id).setTitle(title).setSubtitle(subtitle).build(),
        flags
    )

    companion object {
        const val ROOT = "music_tab"
        private const val QUEUE_PREFIX = "queue:"
        private const val MAX_QUEUE = 10
    }
}
