package com.sethy.easypay.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.Lucide
import com.sethy.easypay.design.AccentAmber
import com.sethy.easypay.design.EasyPaySpacing
import com.sethy.easypay.design.EasyPayTheme
import com.sethy.easypay.design.EasyPayTypography
import com.sethy.easypay.design.Error
import com.sethy.easypay.design.Hairline
import com.sethy.easypay.design.Muted
import com.sethy.easypay.design.Success

@Composable
fun PasswordStrengthBar(
    strength: PasswordStrength?,
    requirements: PasswordRequirements,
    modifier: Modifier = Modifier
) {
    val (trackColor, label) = when (strength) {
        null -> Muted to "Password strength"
        PasswordStrength.WEAK -> Error to "Password strength: Weak"
        PasswordStrength.MEDIUM -> AccentAmber to "Password strength: Medium"
        PasswordStrength.STRONG -> Success to "Password strength: Strong"
    }
    val filledSegments = when (strength) {
        null -> 0
        PasswordStrength.WEAK -> 1
        PasswordStrength.MEDIUM -> 2
        PasswordStrength.STRONG -> 4
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = EasyPayTypography.caption, color = trackColor)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            if (index < filledSegments) trackColor else Hairline,
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
        if (strength != null) {
            PasswordRequirementItem("At least 8 characters", requirements.minLength)
            PasswordRequirementItem("One uppercase letter", requirements.hasUppercase)
            PasswordRequirementItem("One lowercase letter", requirements.hasLowercase)
            PasswordRequirementItem("One number", requirements.hasNumber)
        }
    }
}

@Composable
private fun PasswordRequirementItem(label: String, met: Boolean) {
    val color = if (met) Success else Muted
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (met) Lucide.Check else Lucide.Circle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(EasyPaySpacing.xs))
        Text(text = label, style = EasyPayTypography.bodySM, color = color)
    }
}

@Preview
@Composable
private fun PasswordStrengthBarPreview() {
    EasyPayTheme {
        PasswordStrengthBar(
            strength = PasswordStrength.MEDIUM,
            requirements = PasswordRequirements(
                minLength = true,
                hasUppercase = true,
                hasLowercase = true,
                hasNumber = false
            )
        )
    }
}
