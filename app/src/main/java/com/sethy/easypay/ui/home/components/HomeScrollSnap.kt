package com.sethy.easypay.ui.home.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
internal fun rememberHomeFlingBehavior(
    scrollState: ScrollState,
    greetingHeight: () -> Int
): FlingBehavior {
    val defaultFling = ScrollableDefaults.flingBehavior()
    val currentGreetingHeight by rememberUpdatedState(greetingHeight)

    return remember(scrollState, defaultFling) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val remainingVelocity = with(defaultFling) { performFling(initialVelocity) }
                val collapsedOffset = currentGreetingHeight().coerceAtMost(scrollState.maxValue)
                val offset = scrollState.value
                if (offset > 0 && offset < collapsedOffset) {
                    val target = if (offset < collapsedOffset / 2f) 0 else collapsedOffset
                    var consumed = 0f

                    animate(
                        initialValue = 0f,
                        targetValue = (target - offset).toFloat(),
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ) { position, _ ->
                        consumed += scrollBy(position - consumed)
                    }
                }
                return remainingVelocity
            }
        }
    }
}
