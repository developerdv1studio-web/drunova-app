package com.music.bitchord.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Drunova: which tracks are known to be in which of the account's playlists,
 * so the star stays marked for a track saved to one of them.
 *
 * YouTube has no quick way to ask, so this is what the app has seen: tracks it
 * filed itself, and those on the playlist pages that have been opened. Playlist
 * id to video ids, kept on the device.
 */
object AccountSaved {
    private lateinit var prefs: SharedPreferences
    private val _songs = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val songs = _songs.asStateFlow()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("drunova_account_saved", Context.MODE_PRIVATE)
        _songs.value = prefs.all.mapNotNull { (id, value) ->
            (value as? String)?.split(' ')?.filterTo(HashSet()) { it.isNotEmpty() }?.let { id to it }
        }.toMap()
    }

    fun add(playlistId: String, videoIds: Collection<String>) {
        val known = _songs.value[playlistId].orEmpty()
        if (!known.containsAll(videoIds)) put(playlistId, known + videoIds)
    }

    fun remove(playlistId: String, videoId: String) {
        val known = _songs.value[playlistId] ?: return
        if (videoId in known) put(playlistId, known - videoId)
    }

    fun clear() {
        _songs.value = emptyMap()
        if (::prefs.isInitialized) prefs.edit().clear().apply()
    }

    @Synchronized
    private fun put(playlistId: String, ids: Set<String>) {
        _songs.value = _songs.value + (playlistId to ids)
        if (::prefs.isInitialized) prefs.edit().putString(playlistId, ids.joinToString(" ")).apply()
    }
}
