package com.sethy.easypay.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sethy.easypay.R
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Geist
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OverlayBackground
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimaryActive

@Composable
internal fun HomePromotions(
    onOpenMiniApps: () -> Unit,
    onTopUp: () -> Unit,
    onSendMoney: () -> Unit
) {
    val promotions = listOf(
        Promotion(
            title = "Discover Glitch Store",
            description = "Browse games in Mini Apps and check out with your EasyPay wallet.",
            actionLabel = "Explore Mini Apps",
            artwork = R.drawable.promo_glitch,
            background = Brush.horizontalGradient(listOf(Color(0xFF27132F), Color(0xFF41234A))),
            onAction = onOpenMiniApps
        ),
        Promotion(
            title = "Top up your wallet",
            description = "Add funds to your EasyPay balance for your next payment or transfer.",
            actionLabel = "Top up",
            artwork = R.drawable.promo_top_up,
            background = Brush.horizontalGradient(listOf(Color(0xFFF8F1E8), Color(0xFFECE0D4))),
            contentColor = Ink,
            onAction = onTopUp
        ),
        Promotion(
            title = "Send money",
            description = "Review the recipient and enter the amount you want to send.",
            actionLabel = "Make a transfer",
            artwork = R.drawable.promo_send,
            background = Brush.horizontalGradient(listOf(PrimaryActive, Color(0xFF8C1424))),
            actionColor = Color(0xFFF8F1E8),
            actionContentColor = Ink,
            onAction = onSendMoney
        )
    )
    val pagerState = rememberPagerState { promotions.size }
    var selectedPage by rememberSaveable { mutableStateOf<Int?>(null) }

    HorizontalPager(state = pagerState, pageSpacing = 12.dp) { page ->
        val promotion = promotions[page]
        Surface(
            onClick = { selectedPage = page },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            contentColor = promotion.contentColor
        ) {
            Row(
                modifier = Modifier.background(promotion.background).heightIn(min = 144.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.2f).padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        promotion.title,
                        style = EasyPayTypography.titleLG.copy(fontFamily = Geist, fontWeight = FontWeight.SemiBold)
                    )
                    Button(
                        onClick = promotion.onAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = promotion.actionColor,
                            contentColor = promotion.actionContentColor
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(promotion.actionLabel)
                    }
                }
                Image(
                    painter = painterResource(promotion.artwork),
                    contentDescription = null,
                    modifier = Modifier.weight(0.85f).height(144.dp).padding(vertical = 5.dp)
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Promotion ${pagerState.currentPage + 1} of ${promotions.size}"
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        repeat(promotions.size) { page ->
            val color = if (pagerState.currentPage == page) Muted else Hairline
            Box(Modifier.size(6.dp).background(color, CircleShape))
        }
    }

    selectedPage?.let(promotions::getOrNull)?.let { promotion ->
        AlertDialog(
            onDismissRequest = { selectedPage = null },
            containerColor = OverlayBackground,
            title = { Text(promotion.title) },
            text = { Text(promotion.description) },
            confirmButton = {
                TextButton(onClick = {
                    selectedPage = null
                    promotion.onAction()
                }) { Text(promotion.actionLabel) }
            },
            dismissButton = { TextButton(onClick = { selectedPage = null }) { Text("Close") } }
        )
    }
}

private data class Promotion(
    val title: String,
    val description: String,
    val actionLabel: String,
    @param:DrawableRes val artwork: Int,
    val background: Brush,
    val onAction: () -> Unit,
    val contentColor: Color = Color.White,
    val actionColor: Color = Primary,
    val actionContentColor: Color = Color.White
)
