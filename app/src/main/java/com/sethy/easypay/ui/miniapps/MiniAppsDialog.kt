package com.sethy.easypay.ui.miniapps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.sethy.easypay.R
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.HairlineSoft
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.SurfaceCard
import com.sethy.easypay.ui.components.WalletScreen

@Composable
internal fun MiniAppsDialog(onBack: () -> Unit, onOpenGlitchStore: () -> Unit) {
    WalletScreen(
        title = "Mini Apps",
        onBack = onBack,
        containerColor = SurfaceCard,
        titleStyle = EasyPayTypography.titleLG
    ) {
        Surface(
            onClick = onOpenGlitchStore,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(EasyPayRadius.lg),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineSoft)
        ) {
            Column {
                GlitchStoreArtwork()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(EasyPaySpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)
                    ) {
                        Text("Glitch Store", style = EasyPayTypography.titleMD, color = Ink)
                        Text("Shop games with your EasyPay wallet.", style = EasyPayTypography.bodySM, color = Muted)
                    }
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = Primary)
                }
            }
        }
    }
}

@Composable
internal fun GlitchStoreArtwork(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().height(164.dp)
            .background(Brush.horizontalGradient(listOf(Color(0xFFF4EEF8), Color(0xFFE4D9F2)))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.promo_glitch),
            contentDescription = null,
            modifier = Modifier.size(148.dp)
        )
    }
}
