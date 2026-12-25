package com.music.bitchord.ui.echo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.theme.EchoAccent
import com.music.bitchord.ui.theme.EchoMuted
import com.music.bitchord.ui.theme.EchoPanel
import com.music.bitchord.ui.theme.EchoPanelRaised

/** Width from which Echo lays out sidebar, page and Now Playing side by side. */
val EchoWideBreakpoint: Dp = 840.dp

val EchoSidebarWidth: Dp = 210.dp
val EchoNowPlayingWidth: Dp = 280.dp

/** Where a sidebar row leads. */
enum class EchoNavItem { HOME, EXPLORE, SEARCH, FAVORITES, ARTISTS, DOWNLOADS, FOLDERS, PLAYLISTS, SETTINGS }

private val PanelShape = RoundedCornerShape(16.dp)

// ---------------------------------------------------------------------------
// Sidebar
// ---------------------------------------------------------------------------

@Composable
fun EchoSidebar(
    selected: EchoNavItem?,
    onSelect: (EchoNavItem) -> Unit,
    onCreatePlaylist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxHeight()
            .clip(PanelShape)
            .background(EchoPanel)
            .padding(horizontal = 14.dp, vertical = 20.dp),
    ) {
        EchoWordmark()
        Spacer(Modifier.height(28.dp))

        SidebarHeading(stringResource(R.string.echo_section_main))
        SidebarRow(Icons.Rounded.Home, stringResource(R.string.echo_home), selected == EchoNavItem.HOME) { onSelect(EchoNavItem.HOME) }
        SidebarRow(Icons.Rounded.Explore, stringResource(R.string.echo_explore), selected == EchoNavItem.EXPLORE) { onSelect(EchoNavItem.EXPLORE) }
        SidebarRow(Icons.Rounded.Search, stringResource(R.string.echo_search), selected == EchoNavItem.SEARCH) { onSelect(EchoNavItem.SEARCH) }

        Spacer(Modifier.height(18.dp))
        SidebarHeading(stringResource(R.string.echo_section_library))
        SidebarRow(Icons.Rounded.Favorite, stringResource(R.string.echo_favorites), selected == EchoNavItem.FAVORITES) { onSelect(EchoNavItem.FAVORITES) }
        SidebarRow(Icons.Rounded.Person, stringResource(R.string.echo_artists), selected == EchoNavItem.ARTISTS) { onSelect(EchoNavItem.ARTISTS) }
        SidebarRow(Icons.Rounded.Download, stringResource(R.string.echo_downloads), selected == EchoNavItem.DOWNLOADS) { onSelect(EchoNavItem.DOWNLOADS) }
        SidebarRow(Icons.Rounded.Folder, stringResource(R.string.echo_folders), selected == EchoNavItem.FOLDERS) { onSelect(EchoNavItem.FOLDERS) }
        SidebarRow(Icons.Rounded.LibraryMusic, stringResource(R.string.echo_playlists), selected == EchoNavItem.PLAYLISTS) { onSelect(EchoNavItem.PLAYLISTS) }

        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.echo_create_playlist),
            color = EchoAccent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCreatePlaylist)
                .padding(horizontal = 6.dp, vertical = 6.dp),
        )

        Spacer(Modifier.weight(1f))
        SidebarRow(Icons.Rounded.Settings, stringResource(R.string.echo_settings), selected == EchoNavItem.SETTINGS) { onSelect(EchoNavItem.SETTINGS) }
    }
}

@Composable
fun EchoWordmark(modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.echo_brand), color = EchoAccent, fontSize = 22.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SidebarHeading(text: String) {
    Text(
        text = text,
        color = EchoMuted,
        fontSize = 11.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun SidebarRow(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) EchoAccent else Color.White
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) EchoAccent.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// Player bar
// ---------------------------------------------------------------------------

/**
 * The bar along the foot of every page: the track, the transport and a seek
 * line. [wide] lays it out as the desktop design does — track, centred
 * transport with times, and the toggles at the end; otherwise it is a compact
 * phone bar whose tap opens the full player.
 */
@Composable
fun EchoPlayerBar(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    liked: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    wide: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onExpand: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(EchoPanel)
            .clickable(onClick = onExpand),
    ) {
        if (wide) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackSummary(song, Modifier.weight(1f))
                Column(Modifier.weight(1.6f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Transport(isPlaying, isLoading, onPlayPause, onNext, onPrevious)
                    SeekLine(position, durationMs, onSeek, showTimes = true)
                }
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BarToggle(
                        icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        active = repeatMode != Player.REPEAT_MODE_OFF,
                        onClick = onCycleRepeat,
                    )
                    BarToggle(Icons.Rounded.Shuffle, shuffleEnabled, onToggleShuffle)
                    BarToggle(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, liked, onToggleLike)
                    BarToggle(Icons.Rounded.GraphicEq, false, onExpand)
                }
            }
        } else {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TrackSummary(song, Modifier.weight(1f))
                    BarToggle(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, liked, onToggleLike)
                    Transport(isPlaying, isLoading, onPlayPause, onNext, onPrevious, compact = true)
                }
                SeekLine(
                    position,
                    durationMs,
                    onSeek,
                    showTimes = false,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackSummary(song: Song, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Artwork(song.thumbnailUrl, size = 44.dp, corner = 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                song.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist,
                color = EchoMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Transport(
    isPlaying: Boolean,
    isLoading: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    compact: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White)
        }
        if (!compact) Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(if (compact) 38.dp else 34.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        if (!compact) Spacer(Modifier.width(10.dp))
        IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White)
        }
    }
}

@Composable
private fun BarToggle(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(icon, contentDescription = null, tint = if (active) EchoAccent else Color.White, modifier = Modifier.size(20.dp))
    }
}

/** The thin turquoise seek line; reads the playhead itself so only it recomposes per tick. */
@Composable
private fun SeekLine(
    position: PlaybackPosition,
    durationMs: Long,
    onSeek: (Float) -> Unit,
    showTimes: Boolean,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val playhead = if (durationMs > 0) (position.positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shown = if (dragging) dragFraction else playhead

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (showTimes) {
            Text(formatTime((shown * durationMs).toLong()), color = EchoMuted, fontSize = 10.sp)
            Spacer(Modifier.width(10.dp))
        }
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(16.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0) onSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            if (durationMs > 0) onSeek(dragFraction)
                            dragging = false
                        },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
            )
            Box(
                Modifier
                    .width(maxWidth * shown)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(EchoAccent),
            )
        }
        if (showTimes) {
            Spacer(Modifier.width(10.dp))
            Text(formatTime(durationMs), color = EchoMuted, fontSize = 10.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// Now Playing panel
// ---------------------------------------------------------------------------

@Composable
fun EchoNowPlayingPanel(
    song: Song?,
    queue: List<Song>,
    queueIndex: Int,
    onExpand: () -> Unit,
    onJumpTo: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxHeight()
            .clip(PanelShape)
            .background(EchoPanel)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.echo_now_playing), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.4f)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.radialGradient(listOf(Color(0xFF0F4C55), Color(0xFF0A1C24))),
                )
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center,
        ) {
            val art = song?.thumbnailUrl.artworkAt(544)
            if (art != null) {
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = EchoAccent, modifier = Modifier.size(40.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            song?.title.orEmpty(),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(song?.artist.orEmpty(), color = EchoMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.echo_up_next), color = EchoMuted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        val upcoming = queue.withIndex().drop(queueIndex + 1).take(30)
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(upcoming, key = { _, entry -> "${entry.index}:${entry.value.videoId}" }) { _, entry ->
                QueueRow(entry.value) { onJumpTo(entry.index) }
            }
        }
    }
}

@Composable
private fun QueueRow(song: Song, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(song.thumbnailUrl, size = 30.dp, corner = 6.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = EchoMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        song.durationText?.let { Text(it, color = EchoMuted, fontSize = 10.sp) }
    }
}

// ---------------------------------------------------------------------------
// Shared bits
// ---------------------------------------------------------------------------

@Composable
internal fun Artwork(url: String?, size: Dp, corner: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(EchoPanelRaised),
        contentAlignment = Alignment.Center,
    ) {
        val art = url.artworkAt(240)
        if (art != null) {
            AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = EchoMuted, modifier = Modifier.size(size / 2))
        }
    }
}

internal fun formatTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000).toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
