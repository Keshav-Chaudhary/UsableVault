package com.usablevault.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usablevault.app.ui.theme.DangerRedDark
import com.usablevault.app.ui.theme.SuccessGreenDark
import com.usablevault.app.ui.theme.WarningAmberDark

enum class BadgeStatus {
    SUCCESS,
    WARNING,
    DANGER,
    INFO
}

@Composable
fun UsableVaultBadge(
    text: String,
    modifier: Modifier = Modifier,
    status: BadgeStatus = BadgeStatus.INFO,
    icon: ImageVector? = null,
    iconContentDescription: String? = null
) {
    val (contentColor, defaultIcon) = when (status) {
        BadgeStatus.SUCCESS -> SuccessGreenDark to Icons.Rounded.CheckCircle
        BadgeStatus.WARNING -> WarningAmberDark to Icons.Rounded.Warning
        BadgeStatus.DANGER -> DangerRedDark to Icons.Rounded.Shield
        BadgeStatus.INFO -> MaterialTheme.colorScheme.primary to Icons.Rounded.Shield
    }

    val displayIcon = icon ?: defaultIcon

    Surface(
        shape = RoundedCornerShape(50.dp),
        color = contentColor.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = displayIcon,
                contentDescription = iconContentDescription,
                modifier = Modifier.size(14.dp),
                tint = contentColor
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                letterSpacing = 0.5.sp
            )
        }
    }
}
