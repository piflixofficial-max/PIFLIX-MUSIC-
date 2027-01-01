package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "piflix_music_prefs")

enum class RepeatModePref {
    OFF,
    ALL,
    ONE
}

data class UserSession(
    val token: String = "",
    val username: String = "",
    val role: String = "member",
    val cookiesJson: String = "",
    val csrfToken: String = ""
) {
    val isLoggedIn: Boolean get() = token.isNotBlank()
}

data class PlayerPreferences(
    val isDarkTheme: Boolean = true,
    val automixEnabled: Boolean = false,
    val automixSeconds: Float = 6f,
    val sameAlbumGapless: Boolean = true,
    val normalizeVolume: Boolean = true,
    val vibeEnabled: Boolean = true,
    val eqBassDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqTrebleDb: Float = 0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModePref = RepeatModePref.OFF,
    val autoDownloadLikedOnWifi: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val smartPrecacheNext: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("auth_token")
        val USERNAME = stringPreferencesKey("auth_username")
        val ROLE = stringPreferencesKey("auth_role")
        val COOKIES_JSON = stringPreferencesKey("auth_cookies_json")
        val CSRF_TOKEN = stringPreferencesKey("auth_csrf_token")
        val LAST_ACTIVE_HOST = stringPreferencesKey("last_active_host")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val AUTOMIX_ENABLED = booleanPreferencesKey("automix_enabled")
        val AUTOMIX_SECONDS = floatPreferencesKey("automix_seconds")
        val SAME_ALBUM_GAPLESS = booleanPreferencesKey("same_album_gapless")
        val NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
        val VIBE_ENABLED = booleanPreferencesKey("vibe_enabled")
        val EQ_BASS = floatPreferencesKey("eq_bass_db")
        val EQ_MID = floatPreferencesKey("eq_mid_db")
        val EQ_TREBLE = floatPreferencesKey("eq_treble_db")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_csv")
        val AUTO_DOWNLOAD_LIKED = booleanPreferencesKey("auto_download_liked_wifi")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val SMART_PRECACHE_NEXT = booleanPreferencesKey("smart_precache_next")
        val PINNED_PLAYLISTS = stringPreferencesKey("pinned_playlists_csv")

        val LEGACY_DPDNS_TOKEN = stringPreferencesKey("auth_token_piflixofficial_dpdns_org")
        val LEGACY_DPDNS_COOKIES = stringPreferencesKey("auth_cookies_piflixofficial_dpdns_org")
        val LEGACY_DPDNS_CSRF = stringPreferencesKey("auth_csrf_piflixofficial_dpdns_org")
        val VERCEL_TOKEN = stringPreferencesKey("auth_token_piflix-one_vercel_app")
        val VERCEL_COOKIES = stringPreferencesKey("auth_cookies_piflix-one_vercel_app")
        val VERCEL_CSRF = stringPreferencesKey("auth_csrf_piflix-one_vercel_app")
    }

    /**
     * Clears any legacy session saved for piflixofficial.dpdns.org so the user
     * signs in fresh once on piflix-one.vercel.app.
     */
    suspend fun clearLegacyNonVercelSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_DPDNS_TOKEN)
            prefs.remove(Keys.LEGACY_DPDNS_COOKIES)
            prefs.remove(Keys.LEGACY_DPDNS_CSRF)
            val savedHost = prefs[Keys.LAST_ACTIVE_HOST].orEmpty()
            val hasOldSession = prefs[Keys.TOKEN]?.isNotBlank() == true ||
                prefs[Keys.COOKIES_JSON]?.isNotBlank() == true
            if (savedHost != VERCEL_HOST && (hasOldSession || savedHost.isNotBlank())) {
                prefs.remove(Keys.TOKEN)
                prefs.remove(Keys.USERNAME)
                prefs.remove(Keys.ROLE)
                prefs.remove(Keys.COOKIES_JSON)
                prefs.remove(Keys.CSRF_TOKEN)
                prefs.remove(Keys.VERCEL_TOKEN)
                prefs.remove(Keys.VERCEL_COOKIES)
                prefs.remove(Keys.VERCEL_CSRF)
                prefs[Keys.LAST_ACTIVE_HOST] = VERCEL_HOST
            }
        }
    }

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            token = prefs[Keys.TOKEN].orEmpty(),
            username = prefs[Keys.USERNAME].orEmpty(),
            role = prefs[Keys.ROLE] ?: "member",
            cookiesJson = prefs[Keys.COOKIES_JSON].orEmpty(),
            csrfToken = prefs[Keys.CSRF_TOKEN].orEmpty()
        )
    }

    val preferencesFlow: Flow<PlayerPreferences> = context.dataStore.data.map { prefs ->
        val repeatOrdinal = (prefs[Keys.REPEAT_MODE] ?: 0).coerceIn(0, RepeatModePref.entries.lastIndex)
        PlayerPreferences(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            automixEnabled = prefs[Keys.AUTOMIX_ENABLED] ?: false,
            automixSeconds = (prefs[Keys.AUTOMIX_SECONDS] ?: 6f).coerceIn(1f, 12f),
            sameAlbumGapless = prefs[Keys.SAME_ALBUM_GAPLESS] ?: true,
            normalizeVolume = prefs[Keys.NORMALIZE_VOLUME] ?: true,
            vibeEnabled = prefs[Keys.VIBE_ENABLED] ?: true,
            eqBassDb = (prefs[Keys.EQ_BASS] ?: 0f).coerceIn(-20f, 20f),
            eqMidDb = (prefs[Keys.EQ_MID] ?: 0f).coerceIn(-20f, 20f),
            eqTrebleDb = (prefs[Keys.EQ_TREBLE] ?: 0f).coerceIn(-20f, 20f),
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = RepeatModePref.entries[repeatOrdinal],
            autoDownloadLikedOnWifi = prefs[Keys.AUTO_DOWNLOAD_LIKED] ?: false,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            smartPrecacheNext = prefs[Keys.SMART_PRECACHE_NEXT] ?: true
        )
    }

    suspend fun saveSession(
        token: String,
        username: String,
        role: String,
        cookiesJson: String = "",
        csrfToken: String = ""
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USERNAME] = username
            prefs[Keys.ROLE] = role
            prefs[Keys.LAST_ACTIVE_HOST] = VERCEL_HOST
            if (cookiesJson.isNotBlank()) prefs[Keys.COOKIES_JSON] = cookiesJson else prefs.remove(Keys.COOKIES_JSON)
            if (csrfToken.isNotBlank()) prefs[Keys.CSRF_TOKEN] = csrfToken else prefs.remove(Keys.CSRF_TOKEN)
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.TOKEN)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.COOKIES_JSON)
            prefs.remove(Keys.CSRF_TOKEN)
            prefs.remove(Keys.LEGACY_DPDNS_TOKEN)
            prefs.remove(Keys.LEGACY_DPDNS_COOKIES)
            prefs.remove(Keys.LEGACY_DPDNS_CSRF)
            prefs.remove(Keys.VERCEL_TOKEN)
            prefs.remove(Keys.VERCEL_COOKIES)
            prefs.remove(Keys.VERCEL_CSRF)
            prefs[Keys.LAST_ACTIVE_HOST] = VERCEL_HOST
        }
    }

    companion object {
        private const val VERCEL_HOST = "piflix-one.vercel.app"
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setAutomixEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOMIX_ENABLED] = enabled }
    }

    suspend fun setAutomixSeconds(seconds: Float) {
        context.dataStore.edit { it[Keys.AUTOMIX_SECONDS] = seconds.coerceIn(1f, 12f) }
    }

    suspend fun setSameAlbumGapless(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SAME_ALBUM_GAPLESS] = enabled }
    }

    suspend fun setNormalizeVolume(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NORMALIZE_VOLUME] = enabled }
    }

    suspend fun setVibeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBE_ENABLED] = enabled }
    }

    suspend fun setEqBands(bass: Float, mid: Float, treble: Float) {
        context.dataStore.edit {
            it[Keys.EQ_BASS] = bass.coerceIn(-20f, 20f)
            it[Keys.EQ_MID] = mid.coerceIn(-20f, 20f)
            it[Keys.EQ_TREBLE] = treble.coerceIn(-20f, 20f)
        }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModePref) {
        context.dataStore.edit { it[Keys.REPEAT_MODE] = mode.ordinal }
    }

    suspend fun setAutoDownloadLikedOnWifi(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DOWNLOAD_LIKED] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setSmartPrecacheNext(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SMART_PRECACHE_NEXT] = enabled }
    }

    val recentSearchesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.RECENT_SEARCHES]?.split("|||")?.filter { it.isNotBlank() } ?: emptyList()
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.split("|||")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|||")
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]?.split("|||")?.filter { it.isNotBlank() } ?: emptyList()
            val updated = current.filterNot { it.equals(query.trim(), ignoreCase = true) }
            if (updated.isEmpty()) prefs.remove(Keys.RECENT_SEARCHES)
            else prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|||")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    val pinnedPlaylistsFlow: Flow<Set<Int>> = context.dataStore.data.map { prefs ->
        prefs[Keys.PINNED_PLAYLISTS]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    suspend fun togglePinPlaylist(playlistId: Int): Boolean {
        var isNowPinned = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PLAYLISTS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toMutableSet()
                ?: mutableSetOf()
            isNowPinned = if (playlistId in current) {
                current.remove(playlistId)
                false
            } else {
                current.add(playlistId)
                true
            }
            if (current.isEmpty()) {
                prefs.remove(Keys.PINNED_PLAYLISTS)
            } else {
                prefs[Keys.PINNED_PLAYLISTS] = current.sorted().joinToString(",")
            }
        }
        return isNowPinned
    }

    suspend fun getPlaylistOrder(playlistId: Int): List<Int> {
        val key = stringPreferencesKey("playlist_order_$playlistId")
        val raw = context.dataStore.data.first()[key].orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    suspend fun savePlaylistOrder(playlistId: Int, trackIds: List<Int>) {
        val key = stringPreferencesKey("playlist_order_$playlistId")
        context.dataStore.edit { prefs ->
            if (trackIds.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = trackIds.distinct().joinToString(",")
            }
        }
    }

    suspend fun getPlaylistTitleOverride(playlistId: Int): String? {
        val key = stringPreferencesKey("playlist_title_$playlistId")
        return context.dataStore.data.first()[key]?.takeIf { it.isNotBlank() }
    }

    suspend fun savePlaylistTitleOverride(playlistId: Int, title: String) {
        val clean = title.trim()
        val key = stringPreferencesKey("playlist_title_$playlistId")
        context.dataStore.edit { prefs ->
            if (clean.isBlank()) prefs.remove(key) else prefs[key] = clean
        }
    }

    suspend fun clearPlaylistOverrides(playlistId: Int) {
        val orderKey = stringPreferencesKey("playlist_order_$playlistId")
        val titleKey = stringPreferencesKey("playlist_title_$playlistId")
        context.dataStore.edit { prefs ->
            prefs.remove(orderKey)
            prefs.remove(titleKey)
        }
    }
}
