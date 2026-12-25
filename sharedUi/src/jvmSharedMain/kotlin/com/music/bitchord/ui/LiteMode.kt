package com.music.bitchord.ui

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Drunova: light mode, for older phones, budget tablets and car head units.
 *
 * Decorative motion rests, so the graphics chip is free when a song starts or
 * the player opens. Turned on by itself on a weak device and switchable in
 * Settings; the app writes [on], everything that draws reads it.
 */
object LiteMode {
    val on = MutableStateFlow(false)
}
