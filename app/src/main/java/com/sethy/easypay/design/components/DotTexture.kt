package com.sethy.easypay.design.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.sethy.easypay.design.HairlineSoft

internal fun Modifier.dotTexture(color: Color = HairlineSoft) = drawWithCache {
    val spacing = 2.5.dp.toPx()
    val radius = 0.45.dp.toPx()
    val dots = Path().apply {
        var y = spacing / 2
        while (y < size.height) {
            var x = spacing / 2
            while (x < size.width) {
                addOval(Rect(x - radius, y - radius, x + radius, y + radius))
                x += spacing
            }
            y += spacing
        }
    }
    onDrawBehind { drawPath(dots, color) }
}
