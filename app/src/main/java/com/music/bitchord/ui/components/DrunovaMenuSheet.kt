package com.music.bitchord.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.artworkAt
import kotlin.math.roundToInt

/**
 * Drunova: a menu that slides up from the bottom of the screen instead of
 * floating over the page — a dimmed backdrop, a navy panel with a grab handle,
 * an optional [header], then the menu's own rows.
 *
 * Closes on a tap outside, a drag down on the handle or header, or back. Kept
 * composed through its exit, like the popover it replaces, so [item] can go
 * null while the panel is still sliding away.
 */
@Composable
fun <T : Any> DrunovaMenuSheet(
    item: T?,
    onDismiss: () -> Unit,
    header: (@Composable (T) -> Unit)? = null,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    // What the panel shows while it slides out after [item] has gone null.
    var shown by remember { mutableStateOf<T?>(null) }
    if (item != null) shown = item
    val visible = item != null
    val colors = iosMenuColors()
    val density = LocalDensity.current
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.86f
    var drag by remember { mutableFloatStateOf(0f) }
    val dismissPx = with(density) { 110.dp.toPx() }

    BackHandler(enabled = visible) { onDismiss() }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(200)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(280)) { it },
            exit = slideOutVertically(tween(220)) { it },
        ) {
            val current = shown ?: return@AnimatedVisibility
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            val dragState = rememberDraggableState { delta -> drag = (drag + delta).coerceAtLeast(0f) }
            Column(
                Modifier
                    .offset { IntOffset(0, drag.roundToInt()) }
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .clip(shape)
                    .background(colors.fill)
                    .border(1.dp, colors.rim, shape)
                    // Swallows taps so they don't fall through to the scrim.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding(),
            ) {
                // The handle and header are the drag-to-close area; the rows
                // below scroll instead.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            onDragStopped = {
                                if (drag > dismissPx) onDismiss()
                                drag = 0f
                            },
                        ),
                ) {
                    Box(
                        Modifier
                            .padding(top = 10.dp, bottom = 8.dp)
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.label.copy(alpha = 0.30f)),
                    )
                    header?.invoke(current)
                }
                // Bounded by the panel's max height, not scrolled here: menu
                // bodies scroll themselves, and a scroll inside a scroll fails.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(bottom = 14.dp),
                ) {
                    content(current)
                }
            }
        }
    }
}

/** The song menu's header: its cover, title and artist. */
@Composable
fun DrunovaSongMenuHeader(song: Song) {
    val colors = iosMenuColors()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.separator),
        ) {
            song.thumbnailUrl.artworkAt(160)?.let {
                AsyncImage(
                    model = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = colors.label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                song.artist,
                color = colors.secondaryLabel,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
