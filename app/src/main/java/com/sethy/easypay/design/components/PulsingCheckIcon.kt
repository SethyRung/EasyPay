package com.sethy.easypay.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.Success

@Composable
fun PulsingCheckIcon(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    iconSize: Dp = 56.dp,
    backgroundColor: Color = Success.copy(alpha = 0.12f),
    iconColor: Color = Success
) {
    val scale = remember { Animatable(0.82f) }
    LaunchedEffect(scale) { scale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 380f)) }

    Box(
        modifier = modifier
            .size(size)
            .scale(scale.value)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Lucide.Check,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Preview
@Composable
private fun PulsingCheckIconPreview() {
    EasyPayTheme {
        PulsingCheckIcon()
    }
}
