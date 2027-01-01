package com.videograbber.app.ui.navigation

import kotlin.math.abs

/**
 * Two-way crossfade for page content: exactly the two tabs on either side of
 * the continuous position are visible.
 */
internal fun pageCrossfadeAlpha(position: Float, index: Int): Float =
    (1f - abs(position - index)).coerceIn(0f, 1f)

/**
 * Large titles fade out through the first half and the new one fades in during
 * the second half, so two big titles are never readable at the same time.
 */
internal fun titleCrossfadeAlpha(position: Float, index: Int): Float =
    (1f - 2f * abs(position - index)).coerceIn(0f, 1f)
