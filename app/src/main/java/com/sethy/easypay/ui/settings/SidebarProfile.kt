package com.sethy.easypay.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserRound
import com.sethy.easypay.data.model.User
import com.sethy.easypay.design.Body
import com.sethy.easypay.design.EasyPayRadius
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.HairlineSoft
import com.sethy.easypay.design.Ink
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.OnPrimary
import com.sethy.easypay.design.Primary
import com.sethy.easypay.design.OverlayBackground
import com.sethy.easypay.design.PrimarySoft
import com.sethy.easypay.design.SurfaceCard

@Composable
internal fun SidebarProfile(
    title: String,
    state: ProfileUiState,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = OverlayBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .heightIn(min = 56.dp).padding(horizontal = EasyPaySpacing.md)
                    .padding(bottom = EasyPaySpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Lucide.ChevronLeft, contentDescription = "Back", tint = Body)
                }
                Text(
                    title,
                    style = EasyPayTypography.titleLG,
                    fontWeight = FontWeight.Bold,
                    color = Body,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
    ) { insets ->
        Box(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets),
            contentAlignment = Alignment.TopCenter
        ) {
            val user = state.user
            when {
                user != null -> Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(EasyPaySpacing.md),
                    verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.lg)
                ) {
                    val phone = user.phone.orEmpty().filter(Char::isDigit)
                    ProfileIdentity(user)
                    ProfileSection(
                        "Contact information",
                        "Registered phone number" to if (phone.isEmpty()) "Unavailable" else phone.maskedProfileValue(),
                        "Email" to user.email
                    )
                    ProfileSection(
                        "Personal details",
                        "Full name" to user.name,
                        "Date of birth" to "Unavailable",
                        "Cambodian national ID" to "Unavailable",
                        "Currency" to "USD"
                    )
                    ProfileSection("Residential address")
                    ProfileSection("Employment details")
                }
                state.isLoading -> CircularProgressIndicator(Modifier.padding(EasyPaySpacing.md))
                else -> Text(
                    state.errorMessage ?: "Profile unavailable",
                    modifier = Modifier.padding(EasyPaySpacing.md),
                    style = EasyPayTypography.bodyMD,
                    color = Muted
                )
            }
        }
    }
}

@Composable
private fun ProfileIdentity(user: User) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EasyPayRadius.lg),
        color = PrimarySoft
    ) {
        Row(
            modifier = Modifier.padding(EasyPaySpacing.md),
            horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountPortrait(
                user = user,
                modifier = Modifier.size(72.dp).clip(CircleShape).background(Primary),
                color = OnPrimary,
                initialsStyle = EasyPayTypography.displaySM,
                iconSize = 30.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xxs)
            ) {
                Text(user.name, style = EasyPayTypography.titleLG, color = Ink)
                Text("App ID ${user.id.maskedProfileValue()}", style = EasyPayTypography.bodySM, color = Muted)
            }
        }
    }
}

@Composable
private fun ProfileSection(title: String, vararg fields: Pair<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(EasyPaySpacing.xs)) {
        Text(title, style = EasyPayTypography.titleMD, color = Ink, modifier = Modifier.semantics { heading() })
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(EasyPayRadius.md),
            border = BorderStroke(1.dp, HairlineSoft),
            color = SurfaceCard
        ) {
            Column(modifier = Modifier.padding(horizontal = EasyPaySpacing.sm)) {
                if (fields.isEmpty()) {
                    Text(
                        "Unavailable",
                        modifier = Modifier.padding(vertical = EasyPaySpacing.sm),
                        style = EasyPayTypography.bodySM,
                        color = Muted
                    )
                }
                fields.forEachIndexed { index, (label, value) ->
                    if (index > 0) HorizontalDivider(color = HairlineSoft)
                    InfoRow(label, value)
                }
            }
        }
    }
}

private fun String.maskedProfileValue() = if (length > 4) "•••• ${takeLast(4)}" else "••••"

@Composable
internal fun SidebarPortrait(user: User?, modifier: Modifier = Modifier) {
    AccountPortrait(
        user = user,
        modifier = modifier.size(110.dp).border(3.dp, Color.White, CircleShape)
            .padding(3.dp).clip(CircleShape).background(PrimarySoft),
        color = Ink,
        initialsStyle = EasyPayTypography.pixelDisplay,
        iconSize = 40.dp
    )
}

@Composable
private fun AccountPortrait(
    user: User?,
    modifier: Modifier,
    color: Color,
    initialsStyle: TextStyle,
    iconSize: Dp
) {
    val initials = user?.name.orEmpty()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (initials.isBlank()) {
            Icon(Lucide.UserRound, contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
        } else {
            Text(initials, style = initialsStyle, color = color)
        }
        user?.avatarUrl?.takeIf { it.isNotBlank() }?.let { avatarUrl ->
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = EasyPaySpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(EasyPaySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = EasyPayTypography.bodySM, color = Muted, modifier = Modifier.weight(1f))
        Text(
            value,
            style = EasyPayTypography.bodySM.copy(fontWeight = FontWeight.SemiBold),
            color = Ink,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun LogoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OverlayBackground,
        title = {
            Text(
                text = "Log out?",
                style = EasyPayTypography.titleMD,
                color = Ink
            )
        },
        text = {
            Text(
                text = "You'll need to sign in again to access your wallet.",
                style = EasyPayTypography.bodyMD,
                color = Muted
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = "Log out",
                    style = EasyPayTypography.button,
                    color = Error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    style = EasyPayTypography.button,
                    color = Ink
                )
            }
        }
    )
}
