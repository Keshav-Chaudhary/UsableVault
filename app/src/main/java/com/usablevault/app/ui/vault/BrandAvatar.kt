package com.usablevault.app.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usablevault.app.ui.theme.BrandAmazon
import com.usablevault.app.ui.theme.BrandChase
import com.usablevault.app.ui.theme.BrandDefault
import com.usablevault.app.ui.theme.BrandGitHub
import com.usablevault.app.ui.theme.BrandGoogle
import com.usablevault.app.ui.theme.BrandInstagram
import com.usablevault.app.ui.theme.BrandNetflix
import com.usablevault.app.ui.theme.BrandReddit
import com.usablevault.app.ui.theme.BrandSpotify
import com.usablevault.app.ui.theme.CyanAccent

@Composable
fun BrandAvatar(
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    fontSize: Int = 16,
    isRoundedSquare: Boolean = false,
    isServerVm: Boolean = false
) {
    val shape = if (isRoundedSquare) RoundedCornerShape(12.dp) else CircleShape

    if (isServerVm) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Computer,
                contentDescription = "Server VM Icon",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size((size.value * 0.55f).dp)
            )
        }
    } else {
        val (initials, bg) = getBrandDetails(title)
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize.sp
            )
        }
    }
}

private fun getBrandDetails(title: String): Pair<String, Color> {
    val clean = title.trim()
    val lower = clean.lowercase()

    return when {
        lower.contains("google") -> "G" to BrandGoogle
        lower.contains("github") -> "GH" to BrandGitHub
        lower.contains("instagram") -> "IG" to BrandInstagram
        lower.contains("netflix") -> "N" to BrandNetflix
        lower.contains("amazon") -> "A" to BrandAmazon
        lower.contains("spotify") -> "SP" to BrandSpotify
        lower.contains("reddit") -> "RD" to BrandReddit
        lower.contains("chase") -> "CS" to BrandChase
        lower.contains("okta") -> "OK" to CyanAccent
        lower.contains("ethereum") || lower.contains("seed") -> "ETH" to Color(0xFF627EEA)
        else -> {
            val parts = clean.split(" ").filter { it.isNotBlank() }
            val init = if (parts.size >= 2) {
                "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            } else if (clean.length >= 2) {
                clean.take(2).uppercase()
            } else if (clean.isNotEmpty()) {
                clean.take(1).uppercase()
            } else {
                "V"
            }
            init to BrandDefault
        }
    }
}
