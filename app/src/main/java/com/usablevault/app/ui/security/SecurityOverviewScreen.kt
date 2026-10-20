package com.usablevault.app.ui.security

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usablevault.app.ui.components.BadgeStatus
import com.usablevault.app.ui.components.UsableVaultBadge
import com.usablevault.app.ui.components.UsableVaultButton
import com.usablevault.app.ui.components.UsableVaultCard
import com.usablevault.app.ui.theme.CyanAccent
import com.usablevault.app.ui.theme.DarkBackground
import com.usablevault.app.ui.theme.DarkBorder
import com.usablevault.app.ui.theme.DarkSurface
import com.usablevault.app.ui.theme.EmeraldContainer
import com.usablevault.app.ui.theme.EmeraldOnContainer
import com.usablevault.app.ui.theme.EmeraldPrimary
import com.usablevault.app.ui.theme.InfoBlue
import com.usablevault.app.ui.theme.SuccessGreen
import com.usablevault.app.ui.theme.TextMutedDark
import com.usablevault.app.ui.theme.TextPrimaryDark
import com.usablevault.app.ui.theme.TextSecondaryDark
import com.usablevault.app.ui.theme.UsableVaultTheme
import com.usablevault.app.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityOverviewScreen(
    viewModel: SecurityViewModel,
    onBackClicked: () -> Unit,
    onNavigateToWeakPasswords: () -> Unit
) {
    val auditReport by viewModel.auditReport.collectAsState()
    val isReAnalyzing by viewModel.isReAnalyzing.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    val rotationAngle by rememberInfiniteTransition(label = "rotation").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing)
        ),
        label = "angle"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Security Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back navigation arrow",
                            tint = TextPrimaryDark
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AD",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldOnContainer
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Shield Header Card
            UsableVaultCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = DarkSurface,
                borderColor = DarkBorder
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Protection Shield Header Graphic",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (auditReport.overallScore >= 80) "Good - PROTECTED" else "Attention Required",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (auditReport.overallScore >= 80) SuccessGreen else WarningAmber
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${auditReport.overallScore}% vault security score",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { auditReport.overallScore / 100f },
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = EmeraldPrimary,
                        trackColor = DarkBackground,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    UsableVaultBadge(
                        text = "Security Overview",
                        status = BadgeStatus.INFO,
                        icon = Icons.Rounded.Shield,
                        iconContentDescription = "Security Overview Badge Icon"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "AUDIT METRICS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMutedDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2x2 Grid Metrics
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Strong",
                        count = "${auditReport.strongCount}",
                        subtitle = "Strong passwords",
                        icon = Icons.Rounded.CheckCircle,
                        tint = SuccessGreen,
                        iconContentDescription = "Strong Checkmark Icon"
                    )
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Weak",
                        count = "${auditReport.weakCount}",
                        subtitle = "Needs upgrade",
                        icon = Icons.Rounded.Warning,
                        tint = WarningAmber,
                        iconContentDescription = "Weak Warning Icon"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Reused",
                        count = "${auditReport.reusedCount}",
                        subtitle = if (auditReport.reusedCount == 0) "No duplicates" else "Duplicates found",
                        icon = Icons.Rounded.CopyAll,
                        tint = CyanAccent,
                        iconContentDescription = "Reused Copy Icon"
                    )
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "Exposed",
                        count = "—",
                        subtitle = "Not checked in this version",
                        icon = Icons.Rounded.Radar,
                        tint = InfoBlue,
                        iconContentDescription = "Exposed Radar Icon"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // RECOMMENDATIONS Section
            Text(
                text = "RECOMMENDATIONS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextMutedDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            RecommendationItem(
                title = "Review weak passwords",
                subtitle = "${auditReport.weakCount} accounts vulnerable",
                onClick = onNavigateToWeakPasswords
            )

            if (auditReport.olderCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))

                RecommendationItem(
                    title = "Update older credentials",
                    subtitle = "${auditReport.olderCount} credential(s) unchanged for over 90 days",
                    onClick = onNavigateToWeakPasswords
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Re-analyze Primary Button
            UsableVaultButton(
                text = if (isReAnalyzing) "Re-analyzing vault safety..." else "Re-analyze vault safety",
                onClick = { viewModel.reAnalyzeVault() },
                icon = Icons.Rounded.Refresh,
                iconContentDescription = "Refresh Icon",
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isReAnalyzing) Modifier.rotate(rotationAngle) else Modifier)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    count: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    iconContentDescription: String? = null
) {
    UsableVaultCard(
        modifier = modifier,
        containerColor = DarkSurface,
        borderColor = DarkBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondaryDark
                )
                Icon(
                    imageVector = icon,
                    contentDescription = iconContentDescription,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = count,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimaryDark
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedDark
            )
        }
    }
}

@Composable
private fun RecommendationItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    UsableVaultCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        containerColor = DarkSurface,
        borderColor = DarkBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimaryDark
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Recommendation Chevron Arrow",
                tint = EmeraldPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SecurityOverviewScreenPreview() {
    UsableVaultTheme {
        SecurityOverviewScreen(
            viewModel = remember { SecurityViewModel() },
            onBackClicked = {},
            onNavigateToWeakPasswords = {}
        )
    }
}
