package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Wraps the active dual-deck ExoPlayer so Android Auto and steering-wheel
 * Previous / Next controls operate against [MusicPlayerController]'s full queue,
 * shuffle plan, and repeat settings rather than the single MediaItem loaded on the deck.
 */
@OptIn(UnstableApi::class)
class QueueAwareForwardingPlayer(
    player: Player,
    private val controller: MusicPlayerController
) : ForwardingPlayer(player) {

    private val commandListeners = CopyOnWriteArraySet<Player.Listener>()

    private fun hasQueueNext(): Boolean {
        val st = controller.state.value
        return st.resolvedNextIndex != null || st.queue.size > 1
    }

    private fun hasQueuePrevious(): Boolean {
        val st = controller.state.value
        return st.queue.isNotEmpty()
    }

    private fun matchesActiveTrack(mediaItems: List<MediaItem>): Boolean {
        if (mediaItems.size != 1) return false
        val activeTrackId = controller.state.value.currentTrack?.id ?: return false
        val requestedId = CarLibrarySessionCallback.extractNumericTrackId(mediaItems[0].mediaId)
        return requestedId == activeTrackId && super.getMediaItemCount() > 0
    }

    fun notifyAvailableCommandsChanged() {
        val cmds = availableCommands
        for (listener in commandListeners) {
            listener.onAvailableCommandsChanged(cmds)
        }
    }

    override fun addListener(listener: Player.Listener) {
        commandListeners.add(listener)
        super.addListener(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        commandListeners.remove(listener)
        super.removeListener(listener)
    }

    override fun getAvailableCommands(): Player.Commands {
        val builder = super.getAvailableCommands().buildUpon()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_GET_METADATA)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
        if (hasQueueNext()) {
            builder.add(Player.COMMAND_SEEK_TO_NEXT)
            builder.add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        } else {
            builder.remove(Player.COMMAND_SEEK_TO_NEXT)
            builder.remove(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        }
        if (hasQueuePrevious()) {
            builder.add(Player.COMMAND_SEEK_TO_PREVIOUS)
            builder.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        } else {
            builder.remove(Player.COMMAND_SEEK_TO_PREVIOUS)
            builder.remove(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        }
        return builder.build()
    }

    override fun isCommandAvailable(command: Int): Boolean {
        return availableCommands.contains(command)
    }

    override fun setMediaItem(mediaItem: MediaItem) {
        if (matchesActiveTrack(listOf(mediaItem))) return
        super.setMediaItem(mediaItem)
    }

    override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) {
        if (matchesActiveTrack(listOf(mediaItem))) return
        super.setMediaItem(mediaItem, startPositionMs)
    }

    override fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean) {
        if (matchesActiveTrack(listOf(mediaItem))) return
        super.setMediaItem(mediaItem, resetPosition)
    }

    override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) {
        if (matchesActiveTrack(mediaItems)) return
        super.setMediaItems(mediaItems, resetPosition)
    }

    override fun setMediaItems(
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ) {
        if (matchesActiveTrack(mediaItems)) return
        super.setMediaItems(mediaItems, startIndex, startPositionMs)
    }

    override fun hasNextMediaItem(): Boolean = hasQueueNext()

    override fun hasPreviousMediaItem(): Boolean = hasQueuePrevious()

    override fun seekToNext() {
        controller.skipToNext()
    }

    override fun seekToNextMediaItem() {
        controller.skipToNext()
    }

    override fun seekToPrevious() {
        controller.skipToPrevious()
    }

    override fun seekToPreviousMediaItem() {
        controller.skipToPrevious()
    }

    override fun seekTo(positionMs: Long) {
        controller.seekTo(positionMs)
    }
}
