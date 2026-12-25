package com.music.bitchord.ui.echo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.MoodGenre
import com.music.bitchord.data.model.MoodGenreSection
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.TopPick
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.theme.EchoAccent
import com.music.bitchord.ui.theme.EchoMuted
import com.music.bitchord.ui.theme.EchoPanel
import com.music.bitchord.ui.theme.EchoPanelRaised
import kotlin.math.PI
import kotlin.math.sin

private val ArtistGradients = listOf(
    listOf(Color(0xFF5B1A7A), Color(0xFFE8418F)),
    listOf(Color(0xFFF472B6), Color(0xFFFACC15)),
    listOf(Color(0xFF0E7490), Color(0xFF312E81)),
    listOf(Color(0xFF14B8A6), Color(0xFFA5F3FC)),
)

private fun ShelfItem.isArtist(): Boolean =
    videoId == null && browseId?.startsWith("UC") == true

/**
 * Echo's Home: search pill, mood chips, a hero for the lead track shelf, Top
 * Artists, New Releases, and then every remaining shelf of the YouTube Music
 * feed, so nothing the old Home showed is lost.
 */
@Composable
fun EchoHomeScreen(
    state: UiState<List<HomeShelf>>,
    moods: UiState<List<MoodGenreSection>>,
    topPicks: List<TopPick>?,
    listState: LazyListState,
    wide: Boolean,
    contentPadding: PaddingValues,
    loadingMore: Boolean,
    onSearchClick: () -> Unit,
    onMoodClick: (MoodGenre) -> Unit,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    onTopPickClick: ((TopPick, String) -> Unit)?,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gutter = if (wide) 4.dp else 16.dp
    val topPicksTitle = stringResource(R.string.echo_top_picks)

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "search") {
            SearchPill(onSearchClick, Modifier.padding(horizontal = gutter, vertical = 6.dp))
        }
        item(key = "chips") {
            MoodChips(moods, onMoodClick, Modifier.padding(vertical = 8.dp), gutter)
        }

        when (state) {
            is UiState.Loading -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EchoAccent)
                }
            }
            is UiState.Error -> item(key = "error") {
                Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.message, color = EchoMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.echo_retry), color = EchoAccent)
                    }
                }
            }
            is UiState.Success -> {
                val shelves = state.data
                val heroShelf = shelves.firstOrNull { it.layout == ShelfLayout.LIST && it.items.any { i -> i.videoId != null } }
                    ?: shelves.firstOrNull { it.items.any { i -> i.videoId != null } }
                val artists = shelves.flatMap { it.items }.filter { it.isArtist() }.distinctBy { it.browseId }.take(if (wide) 4 else 10)
                val releasesShelf = shelves.firstOrNull {
                    it.title.contains("release", ignoreCase = true) || it.title.contains("novedad", ignoreCase = true)
                } ?: shelves.firstOrNull { it != heroShelf && it.layout == ShelfLayout.LIST }

                heroShelf?.let { shelf ->
                    item(key = "hero") {
                        Hero(
                            count = shelf.items.count { it.videoId != null },
                            onPlay = { shelf.items.firstOrNull { it.videoId != null }?.let { onItemClick(it, shelf.title) } },
                            modifier = Modifier.padding(horizontal = gutter, vertical = 8.dp),
                        )
                    }
                }

                if (!topPicks.isNullOrEmpty() && onTopPickClick != null) {
                    item(key = "toppicks") {
                        SectionTitle(topPicksTitle, gutter)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = gutter),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(topPicks) { pick ->
                                Card(
                                    image = pick.images.firstOrNull(),
                                    title = pick.title.ifBlank { pick.artistName.orEmpty() },
                                    subtitle = pick.subtitle,
                                    onClick = { onTopPickClick(pick, topPicksTitle) },
                                    onLongPress = null,
                                )
                            }
                        }
                    }
                }

                if (artists.size >= 2) {
                    item(key = "artists") {
                        SectionTitle(stringResource(R.string.echo_top_artists), gutter)
                        // Phones: one swipeable row of smaller tiles instead of a
                        // grid of half-screen squares.
                        if (!wide) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = gutter),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(artists.size) { i ->
                                    val artist = artists[i]
                                    ArtistTile(
                                        artist = artist,
                                        gradient = ArtistGradients[i % ArtistGradients.size],
                                        onClick = { onItemClick(artist, "") },
                                        onLongPress = onItemLongPress?.let { { it(artist) } },
                                        modifier = Modifier.width(132.dp),
                                    )
                                }
                            }
                            return@item
                        }
                        val columns = 4
                        Column(
                            Modifier.padding(horizontal = gutter),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            artists.chunked(columns).forEachIndexed { rowIndex, row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    row.forEachIndexed { i, artist ->
                                        ArtistTile(
                                            artist = artist,
                                            gradient = ArtistGradients[(rowIndex * columns + i) % ArtistGradients.size],
                                            onClick = { onItemClick(artist, "") },
                                            onLongPress = onItemLongPress?.let { { it(artist) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                releasesShelf?.let { shelf ->
                    item(key = "releases") {
                        SectionTitle(stringResource(R.string.echo_new_releases), gutter)
                        Column(Modifier.padding(horizontal = gutter)) {
                            shelf.items.take(6).forEach { entry ->
                                TrackRow(
                                    item = entry,
                                    onClick = { onItemClick(entry, shelf.title) },
                                    onLongPress = onItemLongPress?.let { { it(entry) } },
                                )
                            }
                        }
                    }
                }

                // Everything else the feed carries, as Echo card rows.
                shelves.filter { it != releasesShelf }.forEachIndexed { index, shelf ->
                    item(key = "shelf:$index:${shelf.title}") {
                        SectionTitle(shelf.title, gutter)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = gutter),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(shelf.items) { entry ->
                                Card(
                                    image = entry.thumbnailUrl,
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    circle = entry.isArtist(),
                                    wideArt = entry.isVideo,
                                    onClick = { onItemClick(entry, shelf.title) },
                                    onLongPress = onItemLongPress?.let { { it(entry) } },
                                )
                            }
                        }
                    }
                }

                item(key = "more") {
                    LaunchedEffect(shelves.size) { onLoadMore() }
                    if (loadingMore) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EchoAccent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(EchoPanel)
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = EchoMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.echo_search_hint), color = EchoMuted, fontSize = 13.sp)
    }
}

@Composable
private fun MoodChips(
    moods: UiState<List<MoodGenreSection>>,
    onMoodClick: (MoodGenre) -> Unit,
    modifier: Modifier,
    gutter: androidx.compose.ui.unit.Dp,
) {
    val items = (moods as? UiState.Success)?.data?.firstOrNull()?.items.orEmpty().take(10)
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = gutter),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Text(stringResource(R.string.echo_for_you), color = EchoAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        items(items) { mood ->
            Text(
                mood.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { onMoodClick(mood) },
            )
        }
    }
}

@Composable
private fun Hero(count: Int, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF0B2B6E), Color(0xFF0E4A9C), Color(0xFF082152))),
            )
            .clickable(onClick = onPlay),
    ) {
        // Flowing line waves, as on the design's banner.
        Canvas(Modifier.fillMaxSize()) {
            val lines = 26
            for (l in 0 until lines) {
                val path = Path()
                val baseY = size.height * (0.15f + l * 0.035f)
                val amp = size.height * 0.12f
                var x = 0f
                path.moveTo(0f, baseY)
                while (x <= size.width) {
                    val y = baseY + amp * sin((x / size.width) * 2f * PI.toFloat() + l * 0.18f).toFloat()
                    path.lineTo(x, y)
                    x += 12f
                }
                drawPath(path, Color(0xFF7FB2FF).copy(alpha = 0.10f + (l % 4) * 0.025f), style = Stroke(width = 1.2f))
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 22.dp),
        ) {
            Text(stringResource(R.string.echo_hero_title), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.echo_hero_subtitle), color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.echo_hero_count, count), color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp)
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .size(32.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, gutter: androidx.compose.ui.unit.Dp) {
    Text(
        text,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = gutter, end = gutter, top = 18.dp, bottom = 10.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistTile(
    artist: ShelfItem,
    gradient: List<Color>,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(gradient))
                .combinedClickable(onClick = onClick, onLongClick = onLongPress),
            contentAlignment = Alignment.Center,
        ) {
            val art = artist.thumbnailUrl.artworkAt(400)
            if (art != null) {
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize(0.5f)
                        .clip(CircleShape),
                )
            } else {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(artist.title, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(item: ShelfItem, onClick: () -> Unit, onLongPress: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(item.thumbnailUrl, size = 44.dp, corner = 8.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = EchoMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Card(
    image: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    circle: Boolean = false,
    wideArt: Boolean = false,
) {
    val width = if (wideArt) 220.dp else 140.dp
    Column(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (wideArt) 16f / 9f else 1f)
                .clip(if (circle) CircleShape else RoundedCornerShape(12.dp))
                .background(EchoPanelRaised),
        ) {
            image.artworkAt(400)?.let {
                AsyncImage(model = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotBlank()) {
            Text(subtitle, color = EchoMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
