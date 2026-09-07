package com.veyra.launcher.core.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Tap + long-press handling for launcher tiles. The plain `clickable` overload
 * that takes both callbacks was removed in newer Compose, and we also want
 * press-scale feedback without a ripple, matching the design's tile behavior.
 */
fun Modifier.launcherClick(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier = pointerInput(onClick, onLongClick) {
    detectTapGestures(
        onTap = { onClick() },
        onLongPress = { onLongClick?.invoke() },
    )
}

/** Simple no-ripple tap for subtle interactive areas. */
fun Modifier.tapNoRipple(onClick: () -> Unit): Modifier =
    pointerInput(onClick) {
        detectTapGestures(onTap = { onClick() })
    }