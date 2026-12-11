package com.newjourney.core.designsystem.component

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Where the parts of the screen are that the app tour points at, by name ("home_start",
 * "tab_explore" …). Filled by [tourTarget]; read by the tour overlay at the top of the app.
 */
class TourTargets {
    /** Bounds in the root of the window, updated whenever a target moves. */
    val bounds = mutableStateMapOf<String, Rect>()
}

/** Provided once at the top of the app; null in previews and tests, where [tourTarget] does nothing. */
val LocalTourTargets = staticCompositionLocalOf<TourTargets?> { null }

/** Marks this element as a stop of the app tour, under [key]. */
fun Modifier.tourTarget(key: String): Modifier = composed {
    val targets = LocalTourTargets.current ?: return@composed Modifier
    DisposableEffect(targets, key) { onDispose { targets.bounds.remove(key) } }
    Modifier.onGloballyPositioned { targets.bounds[key] = it.boundsInRoot() }
}
