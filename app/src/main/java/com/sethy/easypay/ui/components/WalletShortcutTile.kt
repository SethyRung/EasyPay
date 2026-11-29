package com.sethy.easypay.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.IconInk
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.design.components.dotTexture

@Composable
internal fun WalletShortcutTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier,
    iconTint: Color = IconInk,
    onClick: (() -> Unit)? = null
) {
    val interaction = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Surface(modifier = modifier, shape = RoundedCornerShape(EasyPayRadius.tile), color = SurfaceCard) {
        Column(
            modifier = interaction.fillMaxWidth().heightIn(min = 82.dp)
                .dotTexture().padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(30.dp))
            Text(
                text = label,
                style = EasyPayTypography.button,
                fontSize = 15.sp,
                color = IconInk,
                textAlign = TextAlign.Center
            )
        }
    }
}
