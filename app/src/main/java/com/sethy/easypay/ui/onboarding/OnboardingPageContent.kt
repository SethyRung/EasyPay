package com.sethy.easypay.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sethy.easypay.design.Canvas
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Primary
import com.sethy.easypay.ui.components.WalletShortcutTile

internal data class OnboardingPage(
    val title: String,
    val body: String,
    val shortcuts: List<Pair<String, ImageVector>>
)

@Composable
internal fun OnboardingPageContent(page: OnboardingPage) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(text = page.body, style = EasyPayTypography.bodyMD, color = Ink)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Canvas
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                page.shortcuts.forEach { (label, icon) ->
                    WalletShortcutTile(label, icon, Modifier.weight(1f), iconTint = Primary)
                }
            }
        }
    }
}
