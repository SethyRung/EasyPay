package com.sethy.easypay.ui.home.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import coil3.compose.AsyncImage
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircleMore
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.User as UserIcon
import com.sethy.easypay.data.model.User
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.PrimaryDisabled
import java.time.LocalTime

internal val HomeToolbarHeight = 48.dp
private val ExpandedAvatarSize = 50.dp
private val CompactAvatarSize = 34.dp
private val GreetingTopPadding = 4.dp

@Composable
internal fun HomeToolbar(
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onOpenSidebar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(HomeToolbarHeight).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMessages) {
            Icon(Lucide.MessageCircleMore, contentDescription = "Messages", tint = Ink)
        }
        IconButton(onClick = onNotifications) {
            Icon(Lucide.Bell, contentDescription = "Notifications", tint = Ink)
        }
        IconButton(onClick = onOpenSidebar) {
            Icon(Lucide.Settings, contentDescription = "Open settings", tint = Ink)
        }
        IconButton(onClick = {}, enabled = false) {
            Icon(
                Lucide.QrCode,
                contentDescription = "QR payments",
                modifier = Modifier.size(32.dp)
                    .background(PrimaryDisabled, RoundedCornerShape(8.dp))
                    .padding(5.dp)
            )
        }
    }
}

@Composable
internal fun WalletGreeting(
    user: User?,
    collapseProgress: () -> Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var greeting by remember { mutableStateOf(greetingForHour(LocalTime.now().hour)) }
    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                greeting = greetingForHour(LocalTime.now().hour)
            }
        }
        val filter = IntentFilter(Intent.ACTION_TIME_TICK).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        greeting = greetingForHour(LocalTime.now().hour)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }

    val pivot = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 0f else 1f
    Column(
        modifier = modifier.fillMaxWidth()
            .padding(start = 8.dp + ExpandedAvatarSize + 12.dp, top = GreetingTopPadding)
            .heightIn(min = ExpandedAvatarSize)
            .graphicsLayer {
                val progress = collapseProgress()
                val scale = 1f - 0.22f * progress
                alpha = 1f - progress
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(pivot, 0.5f)
            },
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = greeting,
            style = EasyPayTypography.homeDisplay.copy(fontSize = 15.sp, lineHeight = 20.sp),
            color = Muted
        )
        Text(
            text = user?.name?.takeIf { it.isNotBlank() } ?: "Your wallet",
            style = EasyPayTypography.homeDisplay.copy(fontSize = 24.sp, lineHeight = 30.sp),
            color = Ink,
            modifier = Modifier.semantics { heading() }
        )
    }
}

internal fun greetingForHour(hour: Int): String = when {
    hour < 12 -> "Good morning!"
    hour < 17 -> "Good afternoon!"
    else -> "Good evening!"
}

@Composable
internal fun HomeProfileAvatar(
    avatarUrl: String?,
    greetingHeight: Dp,
    collapseProgress: () -> Float,
    onClick: () -> Unit
) {
    val progress = collapseProgress()
    val diameter = lerp(ExpandedAvatarSize, CompactAvatarSize, progress)
    val hitSize = maxOf(diameter, 48.dp)
    val measuredHeight = maxOf(greetingHeight, ExpandedAvatarSize + GreetingTopPadding)
    val expandedCenter = HomeToolbarHeight + (measuredHeight + GreetingTopPadding) / 2
    val center = lerp(expandedCenter, HomeToolbarHeight / 2, progress)

    Surface(
        onClick = onClick,
        modifier = Modifier.offset(x = 24.dp + (diameter - hitSize) / 2, y = center - hitSize / 2)
            .size(hitSize).semantics { contentDescription = "Account settings" },
        shape = CircleShape,
        color = Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.size(diameter).border(2.dp, Primary, CircleShape),
                shape = CircleShape,
                color = Color.White,
                contentColor = Ink
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Lucide.UserIcon, contentDescription = null, modifier = Modifier.size(24.dp))
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }
        }
    }
}
