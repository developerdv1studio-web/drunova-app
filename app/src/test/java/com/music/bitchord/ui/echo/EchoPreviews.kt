package com.music.bitchord.ui.echo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.MoodGenre
import com.music.bitchord.data.model.MoodGenreSection
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.ui.components.FrostedTopBar
import com.music.bitchord.ui.theme.BitChordTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the Echo screens to PNG with sample data, so the design can be
 * reviewed without a device. Output: build/echo-previews/.
 *
 * ./gradlew :app:testDevDebugUnitTest --tests "*EchoPreviews*"
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app's conscrypt-android shadows Robolectric's desktop Conscrypt build.
@org.robolectric.annotation.ConscryptMode(org.robolectric.annotation.ConscryptMode.Mode.OFF)
// A bare Application: the real one installs Conscrypt, whose native library
// exists only on Android.
@Config(sdk = [35], application = android.app.Application::class)
class EchoPreviews {

    private val out = System.getProperty("echo.previews.dir") ?: "build/echo-previews"

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun wide() = captureRoboImage("$out/echo-tablet.png") { Shell(wide = true) }

    @Test
    @Config(qualifiers = "w400dp-h860dp-xhdpi")
    fun phone() = captureRoboImage("$out/echo-phone.png") { Shell(wide = false) }

    @Test
    @Config(qualifiers = "w400dp-h860dp-xhdpi")
    fun phoneMenu() = captureRoboImage("$out/echo-phone-menu.png") {
        Theme {
            Box(Modifier.fillMaxSize()) {
                Shell(wide = false)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
                EchoSidebar(
                    selected = EchoNavItem.HOME,
                    onSelect = {},
                    onCreatePlaylist = {},
                    modifier = Modifier.width(EchoSidebarWidth + 40.dp).padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun Theme(content: @Composable () -> Unit) = BitChordTheme(darkTheme = true, content = content)

@Composable
private fun Shell(wide: Boolean) = Theme {
    val position = PlaybackPosition().apply { report(25_000) }
    val bar: @Composable (Modifier) -> Unit = { m ->
        EchoPlayerBar(
            song = Sample.nowPlaying,
            isPlaying = true,
            isLoading = false,
            position = position,
            durationMs = 195_000,
            liked = false,
            shuffleEnabled = false,
            repeatMode = 0,
            wide = wide,
            onPlayPause = {}, onNext = {}, onPrevious = {}, onSeek = {}, onExpand = {},
            onToggleLike = {}, onToggleShuffle = {}, onCycleRepeat = {},
            modifier = m,
        )
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (wide) {
                EchoSidebar(
                    selected = EchoNavItem.HOME,
                    onSelect = {},
                    onCreatePlaylist = {},
                    modifier = Modifier.width(EchoSidebarWidth).padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                EchoHomeScreen(
                    state = UiState.Success(Sample.shelves),
                    moods = UiState.Success(Sample.moods),
                    topPicks = null,
                    listState = rememberLazyListState(),
                    wide = wide,
                    contentPadding = PaddingValues(top = if (wide) 12.dp else 64.dp, bottom = 120.dp),
                    loadingMore = false,
                    onSearchClick = {}, onMoodClick = {}, onItemClick = { _, _ -> },
                    onItemLongPress = null, onTopPickClick = null, onRetry = {}, onLoadMore = {},
                )
                if (!wide) {
                    FrostedTopBar(
                        title = "",
                        scrolled = { false },
                        transparentBackdrop = true,
                        onMenu = {},
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    bar(Modifier.align(Alignment.BottomCenter).padding(10.dp))
                }
            }
            if (wide) {
                EchoNowPlayingPanel(
                    song = Sample.nowPlaying,
                    queue = Sample.queue,
                    queueIndex = 0,
                    onExpand = {},
                    onJumpTo = {},
                    modifier = Modifier.width(EchoNowPlayingWidth).padding(start = 8.dp, top = 12.dp, bottom = 12.dp, end = 16.dp),
                )
            }
        }
        if (wide) bar(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp).fillMaxWidth())
    }
}

private object Sample {
    private fun song(title: String, artist: String, duration: String) =
        Song(videoId = title.hashCode().toString(), title = title, artist = artist, thumbnailUrl = null, durationText = duration)

    private fun track(title: String, artist: String) =
        ShelfItem(title = title, subtitle = artist, thumbnailUrl = null, videoId = title.hashCode().toString(), browseId = null)

    private fun artist(name: String) =
        ShelfItem(title = name, subtitle = "Artist", thumbnailUrl = null, videoId = null, browseId = "UC${name.hashCode()}")

    private fun album(title: String, artist: String) =
        ShelfItem(title = title, subtitle = artist, thumbnailUrl = null, videoId = null, browseId = "MPRE${title.hashCode()}")

    val nowPlaying = song("It Ain't Me", "Kygo & Selena Gomez", "3:15")

    val queue = listOf(
        nowPlaying,
        song("Shivers", "Ed Sheeran", "3:20"),
        song("Sunflower", "Post Malone", "2:46"),
        song("Ghost", "Justin Bieber", "3:20"),
        song("Positions", "Ariana Grande", "3:20"),
    )

    val shelves = listOf(
        HomeShelf(
            title = "Quick picks",
            items = (1..28).map { track("Track $it", "Various artists") },
            layout = ShelfLayout.LIST,
        ),
        HomeShelf(
            title = "Your favorite artists",
            items = listOf(artist("Drake"), artist("Sabrina Carpenter"), artist("Bruno Mars"), artist("Taylor Swift")),
        ),
        HomeShelf(
            title = "New releases",
            items = listOf(track("Setting Fires", "The Chainsmokers"), track("Shivers", "Ed Sheeran")),
            layout = ShelfLayout.LIST,
        ),
        HomeShelf(
            title = "Mixed for you",
            items = listOf(album("Supermix", "Kygo, Avicii"), album("Chill Mix", "Lofi"), album("Discover Mix", "New for you"), album("Replay Mix", "Your favorites")),
        ),
    )

    val moods = listOf(
        MoodGenreSection(
            title = "Moods & moments",
            items = listOf("Workout", "Feel good", "Energize", "Party", "Relax", "Focus").map {
                MoodGenre(title = it, browseId = "FE$it", params = null)
            },
        ),
    )
}
