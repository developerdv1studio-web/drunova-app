package com.music.bitchord.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.abs
import kotlin.math.roundToInt

data class BottomTab(
    val label: String,
    val icon: ImageVector,
)

/**
 * The gap between the pill's glass edge and the tabs inside it.
 *
 * Apple's selection sits about 4pt in from its tab bar's edge, measured off
 * the WWDC Liquid Glass frames; it was 8 here, then 6.
 *
 * Shared with [GlassNavBar], which is meant to measure the same as this bar
 * rather than merely near it.
 */
internal val PILL_INSET = 4.dp

/**
 * The tab bar's margin at either side of the screen: Apple's is 19pt, wider
 * than the page's own [BAR_GUTTER].
 */
internal val NAV_BAR_GUTTER = 19.dp

/**
 * How far above [floatingBarInsets] the bar sits: on a gesture inset of 15dp
 * this puts its foot 21dp off the screen's edge, where Apple's is.
 */
internal val NAV_BAR_LIFT = 6.dp

/**
 * How far the floating bars stand off the bottom edge: the system navigation
 * bar's inset, but never less than a gesture bar's.
 *
 * With the gesture hint (or the navigation bar itself) switched off that inset
 * is zero, and the tab bar dropped onto the screen's very edge. It keeps the
 * height it has with the hint showing instead. Three-button navigation is
 * taller than the floor, so it still wins there.
 */
internal val floatingBarInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets(bottom = GESTURE_BAR_FLOOR))

/** A gesture bar's inset — 45px at the test phone's 3x density. */
private val GESTURE_BAR_FLOOR = 15.dp

/**
 * Each tab's own vertical padding, and the counterweight to [PILL_INSET].
 *
 * The pill has no height of its own — it is whatever its contents come to — so
 * taking 2dp off the inset above would have shortened the whole bar by 4. The
 * same 2dp is added back here instead, which leaves the bar's outer height
 * exactly where it was and moves the boundary rather than the bar. The two
 * numbers are a pair: change one and the bar's height moves unless the other
 * moves against it.
 */
internal val TAB_VERTICAL_PADDING = 6.5.dp

/** The gap between a tab's glyph and its label, in both bars. */
internal val TAB_ICON_LABEL_GAP = 1.dp

/**
 * A tab's glyph box. Apple's glyphs stand 21 to 24pt in a bar 61pt tall, a
 * larger share of it than these had at 25dp in 70; at 28 they come out at
 * Apple's sizes, and with the padding above the bar is 62dp.
 */
internal val TAB_ICON_SIZE = 28.dp

/** A tab's label: Apple's 10pt, letter-spaced as SF Pro Text sets it. */
@Composable
internal fun tabLabelStyle(): TextStyle =
    MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp)

/**
 * The spring the selection indicator and the tab glyphs both travel on.
 *
 * Damping 0.72 rather than the 0.5 it was: half-damped overshoots two or three
 * times, and a run of diminishing bounces is what makes a control read as a
 * spring rather than as a material. This settles on the second approach — one
 * soft pass beyond the mark and done — which is the difference between bouncy
 * and alive.
 *
 * Stiffness 320 puts the whole movement at roughly a third of a second, quick
 * enough that the tap and the arrival feel like one event.
 */
internal val GlassSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)

/**
 * How far the indicator elongates along its travel, at full stride.
 *
 * This is the part that reads as liquid rather than as a sliding rectangle. A
 * shape crossing a gap under its own momentum does not stay the shape it was:
 * it draws out along the direction it is going and gathers itself back at the
 * end. Driven off how far there is still to go, so it is widest in the middle
 * of the trip and exactly itself once it arrives — no state to keep, and it
 * falls out of a drag for free, since dragging is nothing but a long way still
 * to go.
 *
 * Sixteen percent is enough to be felt and not enough to be caught at: past
 * about a fifth the pill starts reading as a stretched image of itself.
 */
internal const val STRETCH = 0.16f

/**
 * How much of the stretch is taken back out of the indicator's height.
 *
 * Half, not all. Conserving area exactly is what a drop of water does, and it
 * is too much here — the indicator sits behind a glyph that is not deforming
 * with it, and a full counter-squash reads as the pill being crushed rather
 * than drawn. Half keeps the sense of something with a volume to redistribute
 * while leaving the glyph its ground.
 */
internal const val SQUASH = 0.5f


/** Echo "bubble" bar: the height of each tab, and the width of a collapsed (icon-only) tab. */
private val BUBBLE_TAB_HEIGHT = 50.dp
private val BUBBLE_COLLAPSED_WIDTH = 52.dp
private val BUBBLE_GAP = 4.dp

/**
 * Echo's tab bar, "bubble" style: a floating pill in which the selected tab
 * stretches into a filled capsule in the brand colour, icon and label side by
 * side, while every other tab shrinks to its icon. Changing tab animates the
 * widths on the same spring the old indicator used, a horizontal swipe across
 * the bar still steps between tabs, and the bar keeps its frosted (or liquid
 * glass) material.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun FloatingBottomBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(percent = 50)
    val container = MaterialTheme.colorScheme.surface
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentLastIndex by rememberUpdatedState(tabs.lastIndex)

    var rowWidthPx by remember { mutableIntStateOf(0) }
    val n = tabs.size
    // What the selected capsule gets: everything the collapsed tabs and the
    // gaps between them leave over.
    val expandedWidth = with(density) {
        val row = rowWidthPx.toDp()
        (row - BUBBLE_COLLAPSED_WIDTH * (n - 1) - BUBBLE_GAP * (n - 1)).coerceAtLeast(BUBBLE_COLLAPSED_WIDTH)
    }
    // A swipe moves one tab per this much travel.
    val stepPx = if (n > 0 && rowWidthPx > 0) rowWidthPx.toFloat() / n else 0f
    val currentStepPx by rememberUpdatedState(stepPx)
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }
    LaunchedEffect(selectedIndex) { lastHapticTab = selectedIndex }

    // Unselected glyphs: on real glass, black or white by the luminance behind
    // it (see glassContentColor); otherwise the theme's text colour.
    val glassTint = glassContentColor()
    val idleTint = if (useGlass) glassTint.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)

    // Drunova: the Spotify-style bar of the new interface — full width on a
    // fade to the deep navy, icon over label, the selected tab in white.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to DrunovaDeep.copy(alpha = 0f),
                    0.22f to DrunovaDeep,
                    1f to DrunovaDeep,
                ),
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 14.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                // The bar fills a wide screen; its tabs stay within reach.
                .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                .fillMaxWidth()
                .onSizeChanged { rowWidthPx = it.width }
                .pointerInput(Unit) {
                    var totalDrag = 0f
                    var startIndex = currentSelectedIndex
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalDrag = 0f
                            startIndex = currentSelectedIndex
                        },
                        onDragEnd = {
                            val step = currentStepPx
                            if (step > 0f) {
                                val target = (startIndex + (totalDrag / step).roundToInt())
                                    .coerceIn(0, currentLastIndex)
                                if (target != currentSelectedIndex) currentOnTabSelected(target)
                            }
                        },
                        onHorizontalDrag = { _, delta ->
                            totalDrag += delta
                            val step = currentStepPx
                            if (step > 0f) {
                                val approx = (startIndex + (totalDrag / step).roundToInt())
                                    .coerceIn(0, currentLastIndex)
                                if (approx != lastHapticTab) {
                                    haptics.play(Haptic.Tick)
                                    lastHapticTab = approx
                                }
                            }
                        },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                SpotifyTab(
                    tab = tab,
                    selected = index == selectedIndex,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (index != selectedIndex) haptics.play(Haptic.Select)
                        onTabSelected(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun BubbleTab(
    tab: BottomTab,
    selected: Boolean,
    width: Dp,
    idleTint: Color,
    reduceAnimation: Boolean,
    onClick: () -> Unit,
) {
    val animatedWidth by animateDpAsState(
        targetValue = width,
        animationSpec = if (reduceAnimation) snap() else spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "bubbleWidth",
    )
    val fill by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(220),
        label = "bubbleFill",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else idleTint,
        animationSpec = tween(220),
        label = "bubbleTint",
    )
    Row(
        modifier = Modifier
            .width(animatedWidth)
            .height(BUBBLE_TAB_HEIGHT)
            .clip(RoundedCornerShape(percent = 50))
            .background(fill)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        // The label only fits once the capsule has grown, so it is shown for
        // the selected tab and only while there is room for it.
        if (selected && animatedWidth > BUBBLE_COLLAPSED_WIDTH + 36.dp) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Drunova: the deep navy behind the new interface's bars. */
private val DrunovaDeep = Color(0xFF080E1C)

/** Drunova: one tab of the Spotify-style bar — icon over label, white when selected. */
@Composable
private fun SpotifyTab(
    tab: BottomTab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else Color(0xFF9AA8C2),
        animationSpec = tween(200),
        label = "tabTint",
    )
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, tween(200), label = "tabScale")
    Column(
        modifier = modifier
            .height(BUBBLE_TAB_HEIGHT + 6.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(26.dp).graphicsLayer { scaleX = scale; scaleY = scale },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tab.label,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
