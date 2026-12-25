package com.music.bitchord.data.spotify

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalPlaylist(
    val id: String,
    val title: String,
    val songs: List<Song>,
) {
    val browseId: String get() = "local:playlist:$id"
}

object LocalPlaylistStore {
    private const val PREF_NAME = "bitchord_local_playlists"
    private const val KEY_PLAYLISTS = "playlists_json"

    private lateinit var prefs: SharedPreferences

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())
    val playlists = _playlists.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        if (!this::prefs.isInitialized) return
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return
        runCatching {
            val list = mutableListOf<LocalPlaylist>()
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                val title = obj.getString("title")
                val songsArray = obj.getJSONArray("songs")
                val songs = mutableListOf<Song>()
                for (j in 0 until songsArray.length()) {
                    val sObj = songsArray.getJSONObject(j)
                    val song = Song(
                        videoId = sObj.optString("videoId", ""),
                        title = sObj.optString("title", ""),
                        artist = sObj.optString("artist", ""),
                        thumbnailUrl = sObj.optString("thumbnailUrl", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        durationText = sObj.optString("durationText", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        artistId = sObj.optString("artistId", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        albumId = sObj.optString("albumId", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        albumName = sObj.optString("albumName", null).takeIf { !it.isNullOrBlank() && it != "null" },
                        isVideo = sObj.optBoolean("isVideo", false),
                    )
                    songs.add(song)
                }
                list.add(LocalPlaylist(id, title, songs))
            }
            _playlists.value = list
        }
    }

    fun savePlaylist(title: String, songs: List<Song>): LocalPlaylist {
        val id = "sp_local_" + System.currentTimeMillis()
        val playlist = LocalPlaylist(id = id, title = title, songs = songs)
        val others = _playlists.value.filterNot { it.id == id }
        // Me gusta stays first.
        val updated = others.filter { it.id == LIKED_ID } + playlist + others.filterNot { it.id == LIKED_ID }
        publish(updated)
        persist(updated)
        return playlist
    }

    fun deletePlaylist(id: String) {
        if (isLikedPlaylist(id)) return
        val updated = _playlists.value.filterNot { it.id == id || it.browseId == id || it.id == id.removePrefix("local:playlist:") }
        publish(updated)
        persist(updated)
    }

    fun renamePlaylist(id: String, newTitle: String) {
        if (isLikedPlaylist(id)) return
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        val updated = _playlists.value.map {
            if (it.id == cleanId || it.id == id || it.browseId == id) {
                it.copy(title = newTitle)
            } else it
        }
        _playlists.value = updated
        persist(updated)
    }

    // ---- Drunova: Spotify-style library on the device ------------------------
    // "Me gusta" is a playlist like any other here, always present and always
    // first; a heart files a track into it, with or without an account.

    const val LIKED_ID = "dv_liked"
    const val LIKED_BROWSE_ID = "local:playlist:$LIKED_ID"

    private var likedTitle = "Me gusta"

    /** The video ids in Me gusta, for the hearts. */
    val liked = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())

    fun isLikedPlaylist(id: String?): Boolean =
        id != null && (id == LIKED_ID || id == LIKED_BROWSE_ID)

    fun isLiked(videoId: String): Boolean = videoId in liked.value

    /** Hearts or un-hearts [song]; returns whether it is now liked. */
    fun toggleLike(song: Song): Boolean {
        val nowLiked = !isLiked(song.videoId)
        if (nowLiked) {
            mutate { list ->
                list.map { if (it.id == LIKED_ID) it.copy(songs = listOf(song.stored()) + it.songs.filterNot { s -> s.videoId == song.videoId }) else it }
            }
        } else {
            removeSong(LIKED_ID, song.videoId)
        }
        return nowLiked
    }

    /** A new, empty (or seeded) playlist of the user's own, placed after Me gusta. */
    fun createPlaylist(title: String, songs: List<Song> = emptyList()): LocalPlaylist {
        val playlist = LocalPlaylist(id = "dv_" + System.currentTimeMillis(), title = title, songs = songs.map { it.stored() })
        mutate { list ->
            val likedList = list.filter { it.id == LIKED_ID }
            likedList + playlist + list.filterNot { it.id == LIKED_ID }
        }
        return playlist
    }

    /** Adds [song] to the playlist; false when it was already there. */
    fun addSong(id: String, song: Song): Boolean {
        val playlist = getPlaylist(id) ?: return false
        if (playlist.songs.any { it.videoId == song.videoId }) return false
        mutate { list -> list.map { if (it.id == playlist.id) it.copy(songs = it.songs + song.stored()) else it } }
        return true
    }

    fun removeSong(id: String, videoId: String) {
        val playlist = getPlaylist(id) ?: return
        mutate { list -> list.map { if (it.id == playlist.id) it.copy(songs = it.songs.filterNot { s -> s.videoId == videoId }) else it } }
    }

    /** Puts the playlist's tracks in [order] (the same tracks, rearranged). */
    fun reorder(id: String, order: List<Song>) {
        val playlist = getPlaylist(id) ?: return
        val byId = playlist.songs.associateBy { it.videoId }
        val rearranged = order.mapNotNull { byId[it.videoId] }
        val rest = playlist.songs.filterNot { s -> rearranged.any { it.videoId == s.videoId } }
        mutate { list -> list.map { if (it.id == playlist.id) it.copy(songs = rearranged + rest) else it } }
    }

    /** Moves [song] out of one playlist and into another; false when the target already had it. */
    fun moveSong(fromId: String, toId: String, song: Song): Boolean {
        val added = addSong(toId, song)
        removeSong(fromId, song.videoId)
        return added
    }

    /** The playlists a track can be filed into: Me gusta first, then the user's own. */
    fun userPlaylists(): List<LocalPlaylist> = _playlists.value

    private fun Song.stored(): Song = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationText = durationText,
        artistId = artistId,
        albumId = albumId,
        albumName = albumName,
        isVideo = isVideo,
    )

    private inline fun mutate(change: (List<LocalPlaylist>) -> List<LocalPlaylist>) {
        val updated = change(_playlists.value)
        publish(updated)
        persist(updated)
    }

    private fun publish(list: List<LocalPlaylist>) {
        _playlists.value = list
        liked.value = list.firstOrNull { it.id == LIKED_ID }?.songs?.mapTo(HashSet()) { it.videoId }.orEmpty()
    }

    /** Called once at start-up, after [init]: makes sure Me gusta exists, named for the device's language. */
    fun ensureLiked(title: String) {
        likedTitle = title
        val list = _playlists.value
        val existing = list.firstOrNull { it.id == LIKED_ID }
        val updated = if (existing == null) {
            listOf(LocalPlaylist(LIKED_ID, title, emptyList())) + list
        } else {
            listOf(existing.copy(title = title)) + list.filterNot { it.id == LIKED_ID }
        }
        publish(updated)
        if (existing == null || existing.title != title) persist(updated)
    }

    fun getPlaylist(id: String): LocalPlaylist? {
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        return _playlists.value.firstOrNull { it.id == cleanId || it.id == id || it.browseId == id }
    }

    private fun persist(list: List<LocalPlaylist>) {
        if (!this::prefs.isInitialized) return
        runCatching {
            val jsonArray = JSONArray()
            for (playlist in list) {
                val pObj = JSONObject()
                pObj.put("id", playlist.id)
                pObj.put("title", playlist.title)
                val songsArray = JSONArray()
                for (song in playlist.songs) {
                    val sObj = JSONObject()
                    sObj.put("videoId", song.videoId)
                    sObj.put("title", song.title)
                    sObj.put("artist", song.artist)
                    sObj.put("thumbnailUrl", song.thumbnailUrl)
                    sObj.put("durationText", song.durationText)
                    sObj.put("artistId", song.artistId)
                    sObj.put("albumId", song.albumId)
                    sObj.put("albumName", song.albumName)
                    sObj.put("isVideo", song.isVideo)
                    songsArray.put(sObj)
                }
                pObj.put("songs", songsArray)
                jsonArray.put(pObj)
            }
            prefs.edit().putString(KEY_PLAYLISTS, jsonArray.toString()).apply()
        }
    }
}
