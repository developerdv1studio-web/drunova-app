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
            // account's when one is signed in. What an account list holds
            // isn't known without fetching each, so those start with a plus.
            val likeStatuses by viewModel.likeStatuses.collectAsStateWithLifecycle()
            var addedToAccount by remember(target.videoId) { mutableStateOf(emptySet<String>()) }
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
                        saved = it.playlistId in addedToAccount,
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
                    } else if (!row.saved) {
                        accountPlaylists.firstOrNull { it.playlistId == row.id }?.let { list ->
                            // Ticked at once; taken back if YouTube refuses.
                            addedToAccount = addedToAccount + row.id
                            viewModel.addToPlaylists(listOf(list), target) { _, _, failed ->
                                if (failed > 0) {
                                    addedToAccount = addedToAccount - row.id
                                    android.widget.Toast.makeText(context, R.string.failed, android.widget.Toast.LENGTH_SHORT).show()
                                }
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
