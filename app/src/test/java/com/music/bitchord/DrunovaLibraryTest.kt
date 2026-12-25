package com.music.bitchord

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.spotify.LocalPlaylistStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The Spotify-style library on the device: Me gusta, own playlists, moving and reordering. */
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
@org.robolectric.annotation.ConscryptMode(org.robolectric.annotation.ConscryptMode.Mode.OFF)
class DrunovaLibraryTest {

    private fun song(id: String) = Song(videoId = id, title = "Song $id", artist = "Artist", thumbnailUrl = null)

    @Test
    fun likesPlaylistsMovesAndReordersSurviveRestart() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LocalPlaylistStore.init(context)
        LocalPlaylistStore.ensureLiked("Me gusta")

        // Like files into Me gusta, which is first.
        assertTrue(LocalPlaylistStore.toggleLike(song("a")))
        assertTrue(LocalPlaylistStore.isLiked("a"))
        assertEquals(LocalPlaylistStore.LIKED_ID, LocalPlaylistStore.userPlaylists().first().id)

        // Own playlists come after Me gusta; duplicates are refused.
        val gym = LocalPlaylistStore.createPlaylist("Gym")
        val chill = LocalPlaylistStore.createPlaylist("Chill", listOf(song("b")))
        assertEquals(LocalPlaylistStore.LIKED_ID, LocalPlaylistStore.userPlaylists().first().id)
        assertTrue(LocalPlaylistStore.addSong(gym.browseId, song("c")))
        assertTrue(LocalPlaylistStore.addSong(gym.browseId, song("d")))
        assertFalse(LocalPlaylistStore.addSong(gym.browseId, song("c")))

        // Move a track from one playlist to another.
        assertTrue(LocalPlaylistStore.moveSong(gym.browseId, chill.browseId, song("c")))
        assertEquals(listOf("d"), LocalPlaylistStore.getPlaylist(gym.browseId)!!.songs.map { it.videoId })
        assertEquals(listOf("b", "c"), LocalPlaylistStore.getPlaylist(chill.browseId)!!.songs.map { it.videoId })

        // Reorder.
        LocalPlaylistStore.reorder(chill.browseId, listOf(song("c"), song("b")))
        assertEquals(listOf("c", "b"), LocalPlaylistStore.getPlaylist(chill.browseId)!!.songs.map { it.videoId })

        // Me gusta cannot be deleted or renamed.
        LocalPlaylistStore.deletePlaylist(LocalPlaylistStore.LIKED_BROWSE_ID)
        LocalPlaylistStore.renamePlaylist(LocalPlaylistStore.LIKED_BROWSE_ID, "x")
        assertEquals("Me gusta", LocalPlaylistStore.getPlaylist(LocalPlaylistStore.LIKED_BROWSE_ID)!!.title)

        // Everything is still there after a restart.
        LocalPlaylistStore.init(context)
        LocalPlaylistStore.ensureLiked("Me gusta")
        assertTrue(LocalPlaylistStore.isLiked("a"))
        assertEquals(listOf("c", "b"), LocalPlaylistStore.getPlaylist(chill.browseId)!!.songs.map { it.videoId })
        assertEquals(listOf("Me gusta", "Chill", "Gym"), LocalPlaylistStore.userPlaylists().map { it.title })

        // Unlike.
        assertFalse(LocalPlaylistStore.toggleLike(song("a")))
        assertFalse(LocalPlaylistStore.isLiked("a"))
    }
}
