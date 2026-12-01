package com.sethy.easypay.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sethy.easypay.design.Hairline

internal val WalletSheetBackground = Color(0xFFF2F2F2)
internal val WalletSheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
internal val WalletSheetScrim = Color.Black.copy(alpha = 0.60f)

@Composable
internal fun WalletSheetHandle() {
    Box(
        Modifier.padding(vertical = 8.dp)
            .size(width = 40.dp, height = 4.dp)
            .background(Hairline, CircleShape)
            .semantics { contentDescription = "Drag handle" }
    )
}
