package com.veyra.launcher.feature.home

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.veyra.launcher.domain.gesture.GestureAction
import com.veyra.launcher.domain.gesture.GestureId
import kotlin.math.abs

/**
 * Home-screen gesture host. Attached to the background layer so tiles and the
 * scroll container keep their own gestures. Detection never blocks scrolling or
 * normal touch — taps, long-press, double-tap, swipes and pinch are classified.
 */
fun Modifier.homeGestures(
    actionFor: (GestureId) -> GestureAction,
    onAction: (GestureAction) -> Unit,
): Modifier {
    val swipeSlop = 120f
    return this
        .pointerInput(actionFor) {
            detectTapGestures(
                onDoubleTap = { onAction(actionFor(GestureId.DoubleTap)) },
                onLongPress = { onAction(actionFor(GestureId.LongPress)) },
                onTap = {},
            )
        }
        .pointerInput(actionFor, swipeSlop) {
            var total = Offset.Zero
            detectDragGestures(
                onDragStart = { total = Offset.Zero },
                onDrag = { change, drag -> change.consume(); total += drag },
                onDragEnd = {
                    val gesture = when {
                        abs(total.y) > abs(total.x) && total.y < -swipeSlop -> GestureId.SwipeUp
                        abs(total.y) > abs(total.x) && total.y > swipeSlop -> GestureId.SwipeDown
                        abs(total.x) > abs(total.y) && total.x < -swipeSlop -> GestureId.SwipeLeft
                        abs(total.x) > abs(total.y) && total.x > swipeSlop -> GestureId.SwipeRight
                        else -> null
                    }
                    gesture?.let { onAction(actionFor(it)) }
                },
            )
        }
        .pointerInput(actionFor) {
            var zoomTotal = 0f
            var panVec = Offset.Zero
            var fired = false
            detectTransformGestures { _, pan, zoom, _ ->
                if (fired) return@detectTransformGestures
                zoomTotal += zoom
                panVec += pan
                val pinchIn = zoomTotal < -0.35f
                val pinchOut = zoomTotal > 0.35f
                val twoFinger = abs(panVec.y) > 140f
                when {
                    pinchIn -> { onAction(actionFor(GestureId.PinchIn)); fired = true }
                    pinchOut -> { onAction(actionFor(GestureId.PinchOut)); fired = true }
                    twoFinger && panVec.y > 0 -> {
                        onAction(actionFor(GestureId.TwoFingerSwipeDown)); fired = true
                    }
                }
            }
        }
}