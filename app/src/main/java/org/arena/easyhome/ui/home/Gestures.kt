package org.arena.easyhome.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * One gesture engine for every activation style.
 * - TAP / SPEAK_THEN_TAP: [onTap] on release inside the tile.
 * - HOLD: [onHoldStart] on touch, [onHoldComplete] once held for [holdMillis], [onHoldCancel] if let go early.
 * The touch is consumed so the screen-level dead-tap counter does not see it.
 */
fun Modifier.easyGestures(
    key: Any,
    hold: Boolean,
    holdMillis: Long,
    onPress: () -> Unit,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldComplete: () -> Unit,
    onHoldCancel: () -> Unit,
    enabled: Boolean = true,
): Modifier = if (!enabled) this else pointerInput(key, hold, holdMillis) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        onPress()
        if (hold) {
            onHoldStart()
            // null = held long enough; 1 = released early; 2 = finger slid off the tile.
            val early = withTimeoutOrNull(holdMillis) { if (waitForUpOrCancellation() != null) 1 else 2 }
            if (early == null) {
                onHoldComplete()
                waitForUpOrCancellation()
            } else {
                onHoldCancel()
            }
        } else {
            val up = waitForUpOrCancellation()
            if (up != null) {
                up.consume()
                onTap()
            }
        }
    }
}

/** Counts taps that land on nothing: a sign the layout is confusing or targets are too small. */
fun Modifier.deadTaps(enabled: Boolean, onDeadTap: () -> Unit): Modifier = if (!enabled) this else pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
        if (!down.isConsumed) onDeadTap()
    }
}
