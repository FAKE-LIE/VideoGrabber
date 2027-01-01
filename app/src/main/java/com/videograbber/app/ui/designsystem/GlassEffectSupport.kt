package com.videograbber.app.ui.designsystem

import com.videograbber.app.domain.model.GlassEffectMode

/**
 * Resolves the glass level that can actually render on this device.
 *
 * Liquid glass needs Android 13 for its RuntimeShader highlight. Frosted
 * glass needs Android 12 for RenderEffect/window blur. Low-memory devices
 * use the plain fallback to avoid expensive extra graphics layers.
 */
internal fun resolveGlassEffectMode(
    requested: GlassEffectMode,
    sdkInt: Int,
    lowRam: Boolean,
): GlassEffectMode {
    if (requested == GlassEffectMode.OFF || lowRam) {
        return GlassEffectMode.OFF
    }
    if (sdkInt >= 33) {
        return requested
    }
    if (sdkInt >= 31) {
        return GlassEffectMode.FROSTED
    }
    return GlassEffectMode.OFF
}
