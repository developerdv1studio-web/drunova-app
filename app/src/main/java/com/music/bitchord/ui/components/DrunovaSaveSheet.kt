package com.music.bitchord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.launch

/** One playlist as [DrunovaSaveSheet] lists it. */
data class SaveRow(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Up to four covers: four make a mosaic, fewer show the first. */
    val covers: List<String>,
    /** Me gusta: the default list, drawn with a heart. */
    val liked: Boolean = false,
    /** Whether the track is in it now. */
    val saved: Boolean = false,
)

/**
 * Drunova: where a track is saved. Me gusta and the lists that hold it come
 * first, ticked; the rest follow with a plus. A tap files the track there and
 * then: there is nothing to confirm, and the mark on the row is the answer.
 *
 * [closeOnPick] is for moving a track, where one tap is the whole job.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrunovaSaveSheet(
    rows: List<SaveRow>,
    onToggle: (SaveRow) -> Unit,
    onNewList: () -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
    loading: Boolean = false,
    closeOnPick: Boolean = false,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    // Which side of the line a row sits on is settled when the sheet opens, so
    // a row never jumps away from under the finger that has just tapped it.
    val savedAtOpen = remember { HashMap<String, Boolean>() }
    rows.forEach { savedAtOpen.getOrPut(it.id) { it.saved } }
    val (inside, others) = rows.partition { it.liked || savedAtOpen[it.id] == true }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val panel = if (dark) Color(0xFF1C1C1F) else Color.White
    val ink = if (dark) Color.White else Color(0xFF18181B)
    val muted = if (dark) Color(0xFFA1A1AA) else Color(0xFF71717A)

    val pick: (SaveRow) -> Unit = { row ->
        if (!closing) {
            onToggle(row)
            if (closeOnPick) {
                closing = true
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = panel,
        contentColor = ink,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(muted.copy(alpha = 0.6f)),
            )
        },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.72f),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title ?: stringResource(
                        if (rows.any { it.saved }) R.string.drunova_saved_in else R.string.drunova_save_in,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.new_playlist),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onNewList)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(
                    bottom = 12.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
            ) {
                items(inside, key = { it.id }) { SaveRowView(it, ink, muted, panel, closeOnPick) { pick(it) } }
                if (inside.isNotEmpty() && others.isNotEmpty()) {
                    item(key = "line") {
                        HorizontalDivider(
                            Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            thickness = 1.dp,
                            color = muted.copy(alpha = 0.25f),
                        )
                    }
                }
                items(others, key = { it.id }) { SaveRowView(it, ink, muted, panel, closeOnPick) { pick(it) } }
                if (loading) {
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = muted, strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveRowView(
    row: SaveRow,
    ink: Color,
    muted: Color,
    panel: Color,
    moving: Boolean,
    onClick: () -> Unit,
) {
    val savedText = stringResource(R.string.selected)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (row.saved) stateDescription = savedText }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SaveCover(row, ink, muted)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (row.liked) {
                Text(
                    stringResource(R.string.drunova_default_list),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
            Text(
                row.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (row.subtitle.isNotBlank()) {
                Text(
                    row.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (!moving) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .then(
                        if (row.saved) Modifier.background(ink) else Modifier.border(1.5.dp, muted, CircleShape),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (row.saved) SfIcons.Check else SfIcons.Add,
                    contentDescription = null,
                    tint = if (row.saved) panel else muted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SaveCover(row: SaveRow, ink: Color, muted: Color) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(muted.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            row.liked -> Icon(SfIcons.HeartFill, null, Modifier.size(24.dp), tint = ink)
            row.covers.size >= 4 -> Column(Modifier.fillMaxSize()) {
                row.covers.take(4).chunked(2).forEach { pair ->
                    Row(Modifier.weight(1f)) {
                        pair.forEach { url ->
                            AsyncImage(
                                model = url.artworkAt(ROW_ART_PX),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxSize(),
                            )
                        }
                    }
                }
            }
            row.covers.isNotEmpty() -> AsyncImage(
                model = row.covers.first().artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            else -> Icon(SfIcons.LibraryMusic, null, Modifier.size(22.dp), tint = muted)
        }
    }
}
