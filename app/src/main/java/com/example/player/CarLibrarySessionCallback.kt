package com.example.player

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.example.R
import com.example.data.remote.PiFlixConfig
import com.example.data.repository.PiFlixRepository
import com.example.domain.model.SmartMix
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Implements a Spotify-style Android Auto browse tree for Pflix Music.
 *
 * Root exposes 4 top tabs: Home, Library, Playlists, Offline.
 * Unauthenticated sessions return ERROR_SESSION_AUTHENTICATION_EXPIRED with
 * a clear "Sign in on phone" message (no offline bypass).
 * Voice/text search is intentionally omitted (browse only).
 */
@OptIn(UnstableApi::class)
class CarLibrarySessionCallback(
    private val context: Context,
    private val repository: PiFlixRepository,
    private val controller: MusicPlayerController,
    private val serviceScope: CoroutineScope,
    private val launchAppPendingIntent: PendingIntent
) : MediaLibrarySession.Callback {

    private val contextTrackCache = ConcurrentHashMap<String, List<Track>>()
    private val resumePositionByTrackId = ConcurrentHashMap<Int, Long>()
    private val smartMixCache = ConcurrentHashMap<String, SmartMix>()
    private val playlistCache = ConcurrentHashMap<Int, UserPlaylist>()

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        return super.onConnect(session, controller)
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> = launchFuture {
        if (!repository.initTokenFromStore()) {
            return@launchFuture errorResult(buildAuthExpiredError(), params)
        }
        val rootExtras = Bundle().apply {
            putBoolean(EXTRA_CONTENT_STYLE_SUPPORTED, true)
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            )
            putInt(
                MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE,
                MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM
            )
        }
        val rootItem = buildFolderItem(
            mediaId = ROOT_ID,
            title = context.getString(R.string.app_name),
            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
        )
        LibraryResult.ofItem(rootItem, LibraryParams.Builder().setExtras(rootExtras).build())
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = launchFuture {
        if (!repository.initTokenFromStore()) {
            return@launchFuture errorResult(buildAuthExpiredError(), params)
        }
        try {
            val items = when {
                parentId == ROOT_ID -> buildRootTabs()
                parentId == TAB_HOME -> buildHomeChildren()
                parentId == TAB_LIBRARY -> buildLibraryChildren()
                parentId == TAB_PLAYLISTS -> buildPlaylistsTabChildren()
                parentId == TAB_OFFLINE -> buildOfflineChildren()
                parentId == FOLDER_LIKED -> buildLikedChildren()
                parentId.startsWith(PREFIX_SMART) -> {
                    val slug = parentId.removePrefix(PREFIX_SMART)
                    buildSmartMixChildren(slug)
                }
                parentId.startsWith(PREFIX_PLAYLIST) -> {
                    val playlistId = parentId.removePrefix(PREFIX_PLAYLIST).toIntOrNull()
                    if (playlistId != null) buildPlaylistChildren(playlistId) else emptyList()
                }
                else -> emptyList()
            }
            val paged = paginate(items, page, pageSize)
            LibraryResult.ofItemList(ImmutableList.copyOf(paged), params)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Throwable) {
            errorResult(
                SessionError(
                    SessionError.ERROR_IO,
                    context.getString(R.string.car_load_error)
                ),
                params
            )
        }
    }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> = launchFuture {
        if (!repository.initTokenFromStore()) {
            return@launchFuture LibraryResult.ofError(buildAuthExpiredError())
        }
        val item = when {
            mediaId == ROOT_ID -> buildFolderItem(
                ROOT_ID,
                context.getString(R.string.app_name),
                MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            )
            mediaId == TAB_HOME -> buildFolderItem(
                TAB_HOME,
                context.getString(R.string.car_tab_home),
                MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            )
            mediaId == TAB_LIBRARY -> buildFolderItem(
                TAB_LIBRARY,
                context.getString(R.string.car_tab_library),
                MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            )
            mediaId == TAB_PLAYLISTS -> buildFolderItem(
                TAB_PLAYLISTS,
                context.getString(R.string.car_tab_playlists),
                MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
            )
            mediaId == TAB_OFFLINE -> buildFolderItem(
                TAB_OFFLINE,
                context.getString(R.string.car_tab_offline),
                MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            )
            mediaId == FOLDER_LIKED -> buildFolderItem(
                FOLDER_LIKED,
                context.getString(R.string.car_liked_songs),
                MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            )
            mediaId.startsWith(PREFIX_SMART) -> {
                val slug = mediaId.removePrefix(PREFIX_SMART)
                val mix = smartMixCache[slug]
                    ?: repository.getSmartMixes().getOrNull()?.firstOrNull { it.slug == slug }
                        ?.also { smartMixCache[it.slug] = it }
                if (mix != null) buildSmartMixItem(mix, groupTitle = null) else null
            }
            mediaId.startsWith(PREFIX_PLAYLIST) -> {
                val id = mediaId.removePrefix(PREFIX_PLAYLIST).toIntOrNull()
                val pl = id?.let { target ->
                    playlistCache[target]
                        ?: repository.getPlaylists().getOrNull()?.firstOrNull { it.id == target }
                            ?.also { playlistCache[it.id] = it }
                }
                if (pl != null) buildPlaylistItem(pl, groupTitle = null) else null
            }
            mediaId.startsWith(PREFIX_TRACK) -> {
                val parsed = parseTrackMediaId(mediaId)
                if (parsed != null) {
                    val tracks = loadContextTracks(parsed.contextKey)
                    val track = tracks.firstOrNull { it.id == parsed.trackId }
                    if (track != null) {
                        buildPlayableTrackItem(track, parsed.contextKey, groupTitle = null, includeUri = true)
                    } else null
                } else null
            }
            else -> null
        }

        if (item != null) {
            LibraryResult.ofItem(item, null)
        } else {
            LibraryResult.ofError(
                SessionError(SessionError.ERROR_BAD_VALUE, context.getString(R.string.car_item_not_found))
            )
        }
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>
    ): ListenableFuture<MutableList<MediaItem>> = launchFuture {
        if (!repository.initTokenFromStore()) {
            throw IllegalStateException(context.getString(R.string.car_sign_in_prompt))
        }
        val resolved = mutableListOf<MediaItem>()
        for (req in mediaItems) {
            val parsed = parseTrackMediaId(req.mediaId)
            if (parsed != null) {
                val track = loadContextTracks(parsed.contextKey).firstOrNull { it.id == parsed.trackId }
                if (track != null) {
                    resolved.add(buildPlayableTrackItem(track, parsed.contextKey, groupTitle = null, includeUri = true))
                    continue
                }
            }
            resolved.add(req)
        }
        resolved
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = launchFuture {
        if (!repository.initTokenFromStore()) {
            throw IllegalStateException(context.getString(R.string.car_sign_in_prompt))
        }
        val safeStart = startIndex.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))
        val requested = mediaItems.getOrNull(safeStart)
            ?: return@launchFuture MediaSession.MediaItemsWithStartPosition(
                emptyList(),
                0,
                startPositionMs.coerceAtLeast(0L)
            )

        val parsed = parseTrackMediaId(requested.mediaId)
        if (parsed != null) {
            val isShuffleAll = parsed.contextKey == CTX_SHUFFLE_ALL
            val isShuffleOffline = parsed.contextKey == CTX_SHUFFLE_OFFLINE
            val baseKey = when {
                isShuffleAll -> CTX_ALL
                isShuffleOffline -> CTX_OFFLINE
                else -> parsed.contextKey
            }
            val contextTracks = loadContextTracks(baseKey).map { repository.resolvePlayableTrack(it) }
            val targetIdx = if (isShuffleAll || isShuffleOffline) {
                if (contextTracks.isNotEmpty()) contextTracks.indices.random() else -1
            } else {
                contextTracks.indexOfFirst { it.id == parsed.trackId }
            }
            if (targetIdx >= 0) {
                val track = contextTracks[targetIdx]
                val effectivePosMs = when {
                    startPositionMs > 0L -> startPositionMs
                    parsed.contextKey == CTX_RESUME -> resumePositionByTrackId[track.id] ?: 0L
                    else -> 0L
                }
                val playList = if (isShuffleAll || isShuffleOffline) contextTracks.shuffled() else contextTracks
                val startPlayIdx = if (isShuffleAll || isShuffleOffline) 0 else targetIdx
                val activeTrack = playList[startPlayIdx]
                withContext(Dispatchers.Main) {
                    this@CarLibrarySessionCallback.controller.playQueue(
                        tracks = playList,
                        startIndex = startPlayIdx,
                        startPositionMs = effectivePosMs
                    )
                }
                val item = buildPlayableTrackItem(activeTrack, baseKey, groupTitle = null, includeUri = true)
                return@launchFuture MediaSession.MediaItemsWithStartPosition(
                    listOf(item),
                    0,
                    effectivePosMs
                )
            }
        }

        // Fallback if a raw/non-prefixed mediaItem was supplied
        MediaSession.MediaItemsWithStartPosition(
            mediaItems,
            safeStart,
            startPositionMs.coerceAtLeast(0L)
        )
    }

    private fun buildRootTabs(): List<MediaItem> = listOf(
        buildFolderItem(
            mediaId = TAB_HOME,
            title = context.getString(R.string.car_tab_home),
            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
        ),
        buildFolderItem(
            mediaId = TAB_LIBRARY,
            title = context.getString(R.string.car_tab_library),
            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
        ),
        buildFolderItem(
            mediaId = TAB_PLAYLISTS,
            title = context.getString(R.string.car_tab_playlists),
            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
        ),
        buildFolderItem(
            mediaId = TAB_OFFLINE,
            title = context.getString(R.string.car_tab_offline),
            mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
        )
    )

    private suspend fun buildHomeChildren(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()

        // 1. Continue Listening (when server resume track exists)
        val resume = repository.getAudioResume()
        val resumeTrackId = resume?.trackId
        if (resume != null && resumeTrackId != null) {
            val resumeTrack = Track(
                id = resumeTrackId,
                title = resume.title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.car_continue_listening),
                artist = resume.artist?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name),
                album = "",
                durationSec = resume.duration.coerceAtLeast(0.0),
                posterUrl = PiFlixConfig.resolveUrl(resume.poster) ?: PiFlixConfig.posterUrl(resumeTrackId, 360)
            )
            resumePositionByTrackId[resumeTrackId] = (resume.position * 1000.0).toLong().coerceAtLeast(0L)
            contextTrackCache[CTX_RESUME] = listOf(resumeTrack)
            result.add(
                buildPlayableTrackItem(
                    track = resumeTrack,
                    contextKey = CTX_RESUME,
                    groupTitle = context.getString(R.string.car_continue_listening),
                    includeUri = false
                )
            )
        }

        // 2. Smart Mixes (grid tiles)
        val mixes = repository.getSmartMixes().getOrDefault(emptyList())
        mixes.forEach { mix ->
            smartMixCache[mix.slug] = mix
            result.add(
                buildSmartMixItem(
                    mix = mix,
                    groupTitle = context.getString(R.string.car_smart_mixes)
                )
            )
        }

        // 3. Recently Added
        val recent = repository.getAudioTracks(tab = "audio", sort = "added", limit = 20)
            .getOrDefault(emptyList())
        if (recent.isNotEmpty()) {
            contextTrackCache[CTX_RECENT] = recent
            recent.forEach { track ->
                result.add(
                    buildPlayableTrackItem(
                        track = track,
                        contextKey = CTX_RECENT,
                        groupTitle = context.getString(R.string.car_recently_added),
                        includeUri = false
                    )
                )
            }
        }

        // 4. Popular Songs (Heavy Rotation)
        val heavy = repository.getAudioTracks(tab = "heavy", sort = "plays", limit = 16)
            .getOrDefault(emptyList())
        if (heavy.isNotEmpty()) {
            contextTrackCache[CTX_HEAVY] = heavy
            heavy.forEach { track ->
                result.add(
                    buildPlayableTrackItem(
                        track = track,
                        contextKey = CTX_HEAVY,
                        groupTitle = context.getString(R.string.car_popular_songs),
                        includeUri = false
                    )
                )
            }
        }

        return result
    }

    private suspend fun buildLibraryChildren(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        result.add(
            buildFolderItem(
                mediaId = FOLDER_LIKED,
                title = context.getString(R.string.car_liked_songs),
                mediaType = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
                subtitle = context.getString(R.string.module_liked_songs_sub)
            )
        )

        val allTracks = repository.getAudioTracks(tab = "audio", sort = "added")
            .getOrDefault(emptyList())
            .map { repository.resolvePlayableTrack(it) }
        contextTrackCache[CTX_ALL] = allTracks
        if (allTracks.isNotEmpty()) {
            result.add(
                buildQuickShuffleItem(
                    contextKey = CTX_SHUFFLE_ALL,
                    seedTrackId = allTracks.first().id,
                    title = context.getString(R.string.car_shuffle_all),
                    subtitle = context.getString(R.string.car_track_count, allTracks.size),
                    groupTitle = context.getString(R.string.car_quick_play)
                )
            )
        }
        allTracks.forEach { track ->
            result.add(
                buildPlayableTrackItem(
                    track = track,
                    contextKey = CTX_ALL,
                    groupTitle = context.getString(R.string.car_all_songs),
                    includeUri = false
                )
            )
        }
        return result
    }

    private suspend fun buildPlaylistsTabChildren(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()

        val mixes = repository.getSmartMixes().getOrDefault(emptyList())
        mixes.forEach { mix ->
            smartMixCache[mix.slug] = mix
            result.add(
                buildSmartMixItem(
                    mix = mix,
                    groupTitle = context.getString(R.string.car_smart_mixes)
                )
            )
        }

        val playlists = repository.getPlaylists().getOrDefault(emptyList())
        playlists.forEach { playlist ->
            playlistCache[playlist.id] = playlist
            result.add(
                buildPlaylistItem(
                    playlist = playlist,
                    groupTitle = context.getString(R.string.car_user_playlists)
                )
            )
        }

        if (result.isEmpty()) {
            result.add(
                buildInfoItem(
                    mediaId = INFO_PLAYLISTS_EMPTY,
                    title = context.getString(R.string.car_playlists_empty)
                )
            )
        }
        return result
    }

    private suspend fun buildOfflineChildren(): List<MediaItem> {
        val offlineTracks = repository.offlineTracksFlow.first()
        contextTrackCache[CTX_OFFLINE] = offlineTracks
        if (offlineTracks.isEmpty()) {
            return listOf(
                buildInfoItem(
                    mediaId = INFO_OFFLINE_EMPTY,
                    title = context.getString(R.string.car_offline_empty)
                )
            )
        }
        val items = mutableListOf<MediaItem>()
        items.add(
            buildQuickShuffleItem(
                contextKey = CTX_SHUFFLE_OFFLINE,
                seedTrackId = offlineTracks.first().id,
                title = context.getString(R.string.car_shuffle_offline),
                subtitle = context.getString(R.string.car_track_count, offlineTracks.size),
                groupTitle = context.getString(R.string.car_quick_play)
            )
        )
        offlineTracks.forEach { track ->
            items.add(
                buildPlayableTrackItem(
                    track = repository.resolvePlayableTrack(track),
                    contextKey = CTX_OFFLINE,
                    groupTitle = context.getString(R.string.car_tab_offline),
                    includeUri = false
                )
            )
        }
        return items
    }

    private suspend fun buildLikedChildren(): List<MediaItem> {
        val liked = repository.getAudioTracks(tab = "favorites").getOrDefault(emptyList())
        contextTrackCache[CTX_LIKED] = liked
        if (liked.isEmpty()) {
            return listOf(
                buildInfoItem(
                    mediaId = INFO_LIKED_EMPTY,
                    title = context.getString(R.string.car_liked_empty)
                )
            )
        }
        return liked.map { track ->
            buildPlayableTrackItem(
                track = track,
                contextKey = CTX_LIKED,
                groupTitle = null,
                includeUri = false
            )
        }
    }

    private suspend fun buildSmartMixChildren(slug: String): List<MediaItem> {
        val tracks = repository.getSmartMixDetail(slug).getOrNull()?.second ?: emptyList()
        val ctxKey = "$CTX_SMART_PREFIX$slug"
        contextTrackCache[ctxKey] = tracks
        return tracks.map { track ->
            buildPlayableTrackItem(
                track = track,
                contextKey = ctxKey,
                groupTitle = null,
                includeUri = false
            )
        }
    }

    private suspend fun buildPlaylistChildren(playlistId: Int): List<MediaItem> {
        val tracks = repository.getPlaylistTracks(playlistId).getOrNull()?.second ?: emptyList()
        val ctxKey = "$CTX_PLAYLIST_PREFIX$playlistId"
        contextTrackCache[ctxKey] = tracks
        return tracks.map { track ->
            buildPlayableTrackItem(
                track = track,
                contextKey = ctxKey,
                groupTitle = null,
                includeUri = false
            )
        }
    }

    private suspend fun loadContextTracks(contextKey: String): List<Track> {
        contextTrackCache[contextKey]?.takeIf { it.isNotEmpty() }?.let { return it }

        val loaded = when {
            contextKey == CTX_OFFLINE -> repository.offlineTracksFlow.first()
            contextKey == CTX_ALL -> repository.getAudioTracks(tab = "audio", sort = "added").getOrDefault(emptyList())
            contextKey == CTX_RECENT -> repository.getAudioTracks(tab = "audio", sort = "added", limit = 20).getOrDefault(emptyList())
            contextKey == CTX_HEAVY -> repository.getAudioTracks(tab = "heavy", sort = "plays", limit = 16).getOrDefault(emptyList())
            contextKey == CTX_LIKED -> repository.getAudioTracks(tab = "favorites").getOrDefault(emptyList())
            contextKey == CTX_RESUME -> {
                val resume = repository.getAudioResume()
                val trackId = resume?.trackId
                if (resume != null && trackId != null) {
                    resumePositionByTrackId[trackId] = (resume.position * 1000.0).toLong().coerceAtLeast(0L)
                    listOf(
                        Track(
                            id = trackId,
                            title = resume.title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.car_continue_listening),
                            artist = resume.artist?.takeIf { it.isNotBlank() } ?: context.getString(R.string.app_name),
                            album = "",
                            durationSec = resume.duration.coerceAtLeast(0.0),
                            posterUrl = PiFlixConfig.resolveUrl(resume.poster) ?: PiFlixConfig.posterUrl(trackId, 360)
                        )
                    )
                } else emptyList()
            }
            contextKey.startsWith(CTX_SMART_PREFIX) -> {
                val slug = contextKey.removePrefix(CTX_SMART_PREFIX)
                repository.getSmartMixDetail(slug).getOrNull()?.second ?: emptyList()
            }
            contextKey.startsWith(CTX_PLAYLIST_PREFIX) -> {
                val id = contextKey.removePrefix(CTX_PLAYLIST_PREFIX).toIntOrNull()
                if (id != null) repository.getPlaylistTracks(id).getOrNull()?.second ?: emptyList() else emptyList()
            }
            else -> emptyList()
        }

        if (loaded.isNotEmpty()) {
            contextTrackCache[contextKey] = loaded
        }
        return loaded
    }

    private fun buildFolderItem(
        mediaId: String,
        title: String,
        mediaType: Int,
        subtitle: String? = null,
        artworkUrl: String? = null,
        groupTitle: String? = null,
        useGridStyle: Boolean = false
    ): MediaItem {
        val extras = Bundle().apply {
            if (!groupTitle.isNullOrBlank()) {
                putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, groupTitle)
            }
            if (useGridStyle) {
                putInt(
                    MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE,
                    MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_GRID_ITEM
                )
            }
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setArtworkUri(artworkUrl?.let { Uri.parse(it) })
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(mediaType)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildSmartMixItem(mix: SmartMix, groupTitle: String?): MediaItem = buildFolderItem(
        mediaId = "$PREFIX_SMART${mix.slug}",
        title = mix.name,
        mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
        subtitle = context.getString(R.string.car_track_count, mix.count),
        artworkUrl = mix.posterUrls.firstOrNull(),
        groupTitle = groupTitle,
        useGridStyle = true
    )

    private fun buildPlaylistItem(playlist: UserPlaylist, groupTitle: String?): MediaItem = buildFolderItem(
        mediaId = "$PREFIX_PLAYLIST${playlist.id}",
        title = playlist.name,
        mediaType = MediaMetadata.MEDIA_TYPE_PLAYLIST,
        subtitle = context.getString(R.string.car_track_count, playlist.count),
        artworkUrl = playlist.posterUrls.firstOrNull(),
        groupTitle = groupTitle,
        useGridStyle = true
    )

    private fun buildQuickShuffleItem(
        contextKey: String,
        seedTrackId: Int,
        title: String,
        subtitle: String,
        groupTitle: String?
    ): MediaItem {
        val extras = Bundle().apply {
            if (!groupTitle.isNullOrBlank()) {
                putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, groupTitle)
            }
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId("$PREFIX_TRACK$contextKey:$seedTrackId")
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildPlayableTrackItem(
        track: Track,
        contextKey: String,
        groupTitle: String?,
        includeUri: Boolean
    ): MediaItem {
        val resolved = repository.resolvePlayableTrack(track)
        val extras = Bundle().apply {
            if (!groupTitle.isNullOrBlank()) {
                putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, groupTitle)
            }
            if (resolved.isOfflineCached) {
                putLong(
                    MediaConstants.EXTRAS_KEY_DOWNLOAD_STATUS,
                    VALUE_DOWNLOAD_STATUS_DOWNLOADED
                )
            }
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(resolved.title)
            .setArtist(resolved.artist)
            .setAlbumTitle(resolved.album)
            .setArtworkUri(resolved.artworkModel?.let { Uri.parse(it) })
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId("$PREFIX_TRACK$contextKey:${resolved.id}")
            .setMediaMetadata(metadata)
            .apply {
                if (includeUri) {
                    setUri(resolved.playbackUri)
                }
            }
            .build()
    }

    private fun buildInfoItem(mediaId: String, title: String): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setIsBrowsable(false)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun buildAuthExpiredError(): SessionError {
        val msg = context.getString(R.string.car_sign_in_prompt)
        val extras = Bundle().apply {
            putString(
                EXTRA_ERROR_RESOLUTION_ACTION_LABEL,
                context.getString(R.string.car_sign_in_action)
            )
            putParcelable(
                EXTRA_ERROR_RESOLUTION_ACTION_INTENT,
                launchAppPendingIntent
            )
        }
        return SessionError(SessionError.ERROR_SESSION_AUTHENTICATION_EXPIRED, msg, extras)
    }

    private fun <T : Any> errorResult(error: SessionError, params: LibraryParams?): LibraryResult<T> {
        return if (params != null) {
            LibraryResult.ofError(error, params)
        } else {
            LibraryResult.ofError(error)
        }
    }

    private fun paginate(items: List<MediaItem>, page: Int, pageSize: Int): List<MediaItem> {
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return items
        val start = page.coerceAtLeast(0) * pageSize
        if (start >= items.size) return emptyList()
        return items.subList(start, (start + pageSize).coerceAtMost(items.size))
    }

    private data class ParsedTrackId(val contextKey: String, val trackId: Int)

    private fun parseTrackMediaId(mediaId: String): ParsedTrackId? {
        if (!mediaId.startsWith(PREFIX_TRACK)) return null
        val remainder = mediaId.removePrefix(PREFIX_TRACK)
        val lastColon = remainder.lastIndexOf(':')
        if (lastColon <= 0 || lastColon >= remainder.lastIndex) return null
        val contextKey = remainder.substring(0, lastColon)
        val trackId = remainder.substring(lastColon + 1).toIntOrNull() ?: return null
        return ParsedTrackId(contextKey, trackId)
    }

    private fun <T> launchFuture(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        serviceScope.launch(Dispatchers.IO) {
            try {
                future.set(block())
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    companion object {
        const val ROOT_ID = "root"
        const val TAB_HOME = "tab:home"
        const val TAB_LIBRARY = "tab:library"
        const val TAB_PLAYLISTS = "tab:playlists"
        const val TAB_OFFLINE = "tab:offline"
        const val FOLDER_LIKED = "library:liked"

        private const val PREFIX_SMART = "smart:"
        private const val PREFIX_PLAYLIST = "playlist:"
        private const val PREFIX_TRACK = "track:"

        private const val CTX_RESUME = "resume"
        private const val CTX_RECENT = "recent"
        private const val CTX_HEAVY = "heavy"
        private const val CTX_ALL = "all"
        private const val CTX_LIKED = "liked"
        private const val CTX_OFFLINE = "offline"
        private const val CTX_SHUFFLE_ALL = "shuffle_all"
        private const val CTX_SHUFFLE_OFFLINE = "shuffle_offline"
        private const val CTX_SMART_PREFIX = "smart:"
        private const val CTX_PLAYLIST_PREFIX = "playlist:"

        private const val INFO_OFFLINE_EMPTY = "info:offline_empty"
        private const val INFO_PLAYLISTS_EMPTY = "info:playlists_empty"
        private const val INFO_LIKED_EMPTY = "info:liked_empty"

        // Canonical Android Auto / MediaCompat extras keys
        private const val EXTRA_CONTENT_STYLE_SUPPORTED =
            "android.media.browse.CONTENT_STYLE_SUPPORTED"
        private const val EXTRA_ERROR_RESOLUTION_ACTION_LABEL =
            "android.media.extras.ERROR_RESOLUTION_ACTION_LABEL"
        private const val EXTRA_ERROR_RESOLUTION_ACTION_INTENT =
            "android.media.extras.ERROR_RESOLUTION_ACTION_INTENT"
        private const val VALUE_DOWNLOAD_STATUS_DOWNLOADED = 2L

        fun extractNumericTrackId(mediaId: String?): Int? {
            if (mediaId.isNullOrBlank()) return null
            if (mediaId.startsWith(PREFIX_TRACK)) {
                val lastColon = mediaId.lastIndexOf(':')
                return if (lastColon >= 0 && lastColon < mediaId.lastIndex) {
                    mediaId.substring(lastColon + 1).toIntOrNull()
                } else null
            }
            return mediaId.toIntOrNull()
        }
    }
}
