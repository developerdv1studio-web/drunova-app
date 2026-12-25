package com.music.bitchord.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.AccountSaved
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.spotify.LocalPlaylist
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.ui.MainViewModel
import com.music.bitchord.data.OfflinePlaylist
import com.music.bitchord.data.OfflinePlaylists

// The save panel over each place a track can be kept. Every one saves on the
// tap; only a new list, which needs a name, opens a form.

private fun Context.songCount(n: Int): String = resources.getQuantityString(R.plurals.song_count_plural, n, n)

/** Where a track is saved: the library's lists (device or account), the offline player's, or neither. */
class SavedPlaces(val library: Boolean, val offline: Boolean) {
    val any: Boolean get() = library || offline
}

/** Answers, for any track, which kinds of playlist hold it; follows every change to them. */
@Composable
fun rememberSavedPlaces(viewModel: MainViewModel): (Song) -> SavedPlaces {
    val local by LocalPlaylistStore.playlists.collectAsStateWithLifecycle()
    val offline by OfflinePlaylists.playlists.collectAsStateWithLifecycle()
    val account by AccountSaved.songs.collectAsStateWithLifecycle()
    val accountLists by viewModel.playlists.collectAsStateWithLifecycle()
    return remember(local, offline, account, accountLists) {
        // Once the account's lists are in, one that isn't among them is gone
        // or belongs to another account.
        val ids = accountLists.mapTo(HashSet()) { it.playlistId }
        val library = HashSet<String>()
        local.forEach { list -> list.songs.mapTo(library) { it.videoId } }
        account.forEach { (id, songs) -> if (ids.isEmpty() || id in ids) library += songs }
        val files = offline.flatMapTo(HashSet()) { list -> list.songs.mapNotNull { it.localUri } }
        val answer: (Song) -> SavedPlaces = { song ->
            SavedPlaces(library = song.videoId in library, offline = song.localUri?.let { it in files } == true)
        }
        answer
    }
}

/** Me gusta, the device's own lists and the account's; or the new-list form. */
@Composable
fun AccountSavePanel(
    viewModel: MainViewModel,
    target: Song?,
    creating: Boolean,
    localPlaylists: List<LocalPlaylist>,
    accountPlaylists: List<UserPlaylist>,
    loading: Boolean,
    onClose: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    var namingList by remember { mutableStateOf(false) }
    if (target != null || creating) {
        if (target == null || namingList) {
            // Naming one: new playlists are made on the device, as
            // Spotify's are, so they work without an account.
            PlaylistPickerSheet(
                playlists = emptyList(),
                loading = false,
                song = target,
                startCreating = true,
                offline = true,
                onDismiss = {
                    namingList = false
                    if (target == null) onClose()
                },
                onAdd = {},
                onCreate = { title, _ ->
                    val created = viewModel.createDrunovaPlaylist(title, target)
                    if (target == null) onNotice(created.title)
                },
            )
        } else {
            // Me gusta first, then the device's own lists, then the
            // account's when one is signed in. What an account list holds is
            // what the app has seen of it — see [AccountSaved].
            val likeStatuses by viewModel.likeStatuses.collectAsStateWithLifecycle()
            val accountSaved by AccountSaved.songs.collectAsStateWithLifecycle()
            // Taps still on their way to YouTube, shown as if already done.
            var pending by remember(target.videoId) { mutableStateOf(emptyMap<String, Boolean>()) }
            val mine = localPlaylists.map { list ->
                val liked = LocalPlaylistStore.isLikedPlaylist(list.id)
                SaveRow(
                    id = list.browseId,
                    title = list.title,
                    subtitle = context.songCount(list.songs.size),
                    covers = list.songs.mapNotNull { it.thumbnailUrl }.distinct().take(4),
                    liked = liked,
                    saved = list.songs.any { it.videoId == target.videoId } ||
                        (liked && likeStatuses[target.videoId] == LikeStatus.LIKE),
                )
            }
            val account = if (accountPlaylists.isNotEmpty()) {
                accountPlaylists.map {
                    SaveRow(
                        id = it.playlistId,
                        title = it.title,
                        subtitle = it.subtitle,
                        covers = listOfNotNull(it.thumbnailUrl),
                        saved = pending[it.playlistId]
                            ?: (target.videoId in accountSaved[it.playlistId].orEmpty()),
                    )
                }
            } else {
                emptyList()
            }
            DrunovaSaveSheet(
                rows = (mine + account).distinctBy { it.id },
                loading = loading && accountPlaylists.isEmpty(),
                onNewList = { namingList = true },
                onDismiss = { onClose() },
                onToggle = { row ->
                    if (row.id.startsWith("local:playlist:")) {
                        viewModel.setDrunovaSaved(row.id, target, !row.saved)
                    } else if (row.id !in pending) {
                        accountPlaylists.firstOrNull { it.playlistId == row.id }?.let { list ->
                            // Marked at once; taken back if YouTube refuses.
                            pending = pending + (row.id to !row.saved)
                            val settle: (Boolean) -> Unit = { done ->
                                pending = pending - row.id
                                if (!done) {
                                    android.widget.Toast.makeText(context, R.string.failed, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                            if (row.saved) {
                                viewModel.removeFromAccountPlaylist(list, target, settle)
                            } else {
                                viewModel.addToPlaylists(listOf(list), target) { _, _, failed -> settle(failed == 0) }
                            }
                        }
                    }
                },
            )
        }
    }
}

/** One tap moves the track out of its list and into another. */
@Composable
fun MoveSongPanel(
    viewModel: MainViewModel,
    move: Pair<String, Song>?,
    localPlaylists: List<LocalPlaylist>,
    onClose: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    var namingList by remember { mutableStateOf(false) }
    move?.let { (fromId, song) ->
        if (namingList) {
            PlaylistPickerSheet(
                playlists = emptyList(),
                loading = false,
                song = song,
                startCreating = true,
                offline = true,
                onDismiss = { namingList = false },
                onAdd = {},
                onCreate = { title, _ ->
                    val created = viewModel.createDrunovaPlaylist(title, null)
                    viewModel.moveDrunovaSong(fromId, created, song)
                    onClose()
                    namingList = false
                    onNotice(context.getString(R.string.drunova_moved_to, created.title))
                },
            )
        } else {
            DrunovaSaveSheet(
                rows = localPlaylists.filterNot { it.browseId == fromId }.map { list ->
                    SaveRow(
                        id = list.browseId,
                        title = list.title,
                        subtitle = context.songCount(list.songs.size),
                        covers = list.songs.mapNotNull { it.thumbnailUrl }.distinct().take(4),
                        liked = LocalPlaylistStore.isLikedPlaylist(list.id),
                    )
                },
                title = stringResource(R.string.drunova_move_to_playlist),
                closeOnPick = true,
                onNewList = { namingList = true },
                onDismiss = { onClose() },
                onToggle = { row ->
                    viewModel.moveDrunovaSong(fromId, UserPlaylist(row.id, row.title, row.subtitle, null), song)
                    onNotice(context.getString(R.string.drunova_moved_to, row.title))
                },
            )
        }
    }
}

/** The same panel over the offline player's lists, for a file on this device. */
@Composable
fun DeviceSavePanel(
    target: Song?,
    creating: Boolean,
    playlists: List<OfflinePlaylist>,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var namingList by remember { mutableStateOf(false) }
    if (target != null || creating) {
        if (target == null || namingList) {
            PlaylistPickerSheet(
                playlists = emptyList(),
                loading = false,
                song = target,
                startCreating = true,
                offline = true,
                onDismiss = {
                    namingList = false
                    if (target == null) onClose()
                },
                onAdd = {},
                onCreate = { title, _ -> OfflinePlaylists.create(title, listOfNotNull(target)) },
            )
        } else {
            DrunovaSaveSheet(
                rows = playlists.map { list ->
                    SaveRow(
                        id = list.id,
                        title = list.title,
                        subtitle = context.songCount(list.songs.size),
                        covers = list.songs.mapNotNull { it.thumbnailUrl }.distinct().take(4),
                        liked = list.isLiked,
                        saved = list.songs.any { it.localUri == target.localUri },
                    )
                },
                onNewList = { namingList = true },
                onDismiss = { onClose() },
                onToggle = { row ->
                    if (row.saved) OfflinePlaylists.remove(row.id, target)
                    else OfflinePlaylists.add(setOf(row.id), listOf(target))
                },
            )
        }
    }
}
