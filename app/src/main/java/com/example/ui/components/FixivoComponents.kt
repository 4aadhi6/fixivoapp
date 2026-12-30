package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdminReviewStatus
import com.example.data.AiRecommendation
import com.example.data.BookingStatus
import com.example.data.DeviceCategory
import com.example.data.VerificationStatus
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoAmberContainer
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCobalt
import com.example.ui.theme.FixivoCobaltContainer
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoCrimsonContainer
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoIndigoContainer
import com.example.ui.theme.FixivoSplashSurface
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer

@Composable
fun FixivoBrandBadge(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = FixivoSplashSurface,
        border = BorderStroke(1.dp, FixivoGold.copy(alpha = 0.5f)),
        shadowElevation = 3.dp
    ) {
        Image(
            painter = painterResource(R.drawable.ic_fixivo_official_sq),
            contentDescription = "Fixivo official logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(size * 0.08f)
                .clip(RoundedCornerShape(size * 0.2f))
        )
    }
}

@Composable
fun FixivoWordmark(
    fontSize: TextUnit = 24.sp,
    primaryColor: Color = MaterialTheme.colorScheme.onSurface,
    goldColor: Color = FixivoGoldRich,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.ExtraBold)) {
                append("FIX")
            }
            withStyle(SpanStyle(color = goldColor, fontWeight = FontWeight.ExtraBold)) {
                append("IVO")
            }
        },
        style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = fontSize,
            letterSpacing = (-0.5).sp
        ),
        modifier = modifier
    )
}

fun deviceCategoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.ELECTRICAL -> Icons.Filled.Bolt
    DeviceCategory.PLUMBING -> Icons.Filled.Plumbing
    DeviceCategory.CCTV -> Icons.Filled.Videocam
    DeviceCategory.AC_REPAIR -> Icons.Filled.AcUnit
    DeviceCategory.CARPENTRY -> Icons.Filled.Carpenter
    DeviceCategory.SMARTPHONE -> Icons.Filled.Smartphone
    DeviceCategory.LAPTOP -> Icons.Filled.Laptop
    DeviceCategory.TABLET -> Icons.Filled.TabletMac
    DeviceCategory.CONSOLE -> Icons.Filled.SportsEsports
    DeviceCategory.WEARABLE -> Icons.Filled.Watch
    DeviceCategory.AUDIO -> Icons.Filled.Headphones
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dotAlpha = if (pulsing) {
        val infinite = rememberInfiniteTransition(label = "statusPulse")
        val alpha by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        alpha
    } else {
        1f
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = dotAlpha))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BookingStatusPill(status: BookingStatus, modifier: Modifier = Modifier) {
    val (bg, fg, pulse) = when (status) {
        BookingStatus.REQUESTED -> Triple(FixivoAmberContainer, FixivoAmber, true)
        BookingStatus.ASSIGNED -> Triple(FixivoCobaltContainer, FixivoCobalt, false)
        BookingStatus.EN_ROUTE -> Triple(FixivoCobaltContainer, FixivoCobalt, true)
        BookingStatus.DIAGNOSING -> Triple(FixivoIndigoContainer, FixivoIndigo, true)
        BookingStatus.REPAIRING -> Triple(FixivoIndigoContainer, FixivoIndigo, true)
        BookingStatus.COMPLETED -> Triple(FixivoTealContainer, FixivoTeal, false)
        BookingStatus.CANCELLED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, pulsing = pulse, modifier = modifier)
}

@Composable
fun VerificationStatusPill(status: VerificationStatus, modifier: Modifier = Modifier) {
    val (bg, fg, pulse) = when (status) {
        VerificationStatus.UNVERIFIED -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, false)
        VerificationStatus.PENDING_AI -> Triple(FixivoIndigoContainer, FixivoIndigo, true)
        VerificationStatus.PENDING_ADMIN -> Triple(FixivoAmberContainer, FixivoAmber, true)
        VerificationStatus.APPROVED -> Triple(FixivoTealContainer, FixivoTeal, false)
        VerificationStatus.RESUBMIT_REQUIRED -> Triple(FixivoAmberContainer, FixivoAmber, false)
        VerificationStatus.REJECTED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
        VerificationStatus.SUSPENDED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, pulsing = pulse, modifier = modifier)
}

@Composable
fun AdminReviewPill(status: AdminReviewStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        AdminReviewStatus.PENDING -> FixivoAmberContainer to FixivoAmber
        AdminReviewStatus.APPROVED -> FixivoTealContainer to FixivoTeal
        AdminReviewStatus.RESUBMIT_REQUIRED -> FixivoIndigoContainer to FixivoIndigo
        AdminReviewStatus.REJECTED -> FixivoCrimsonContainer to FixivoCrimson
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun AiRecommendationPill(recommendation: AiRecommendation, modifier: Modifier = Modifier) {
    val (bg, fg) = when (recommendation) {
        AiRecommendation.APPROVE -> FixivoTealContainer to FixivoTeal
        AiRecommendation.MANUAL_REVIEW -> FixivoAmberContainer to FixivoAmber
        AiRecommendation.REJECT -> FixivoCrimsonContainer to FixivoCrimson
    }
    StatusPill(label = recommendation.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RepairStageStepper(
    currentStatus: BookingStatus,
    modifier: Modifier = Modifier
) {
    val steps = BookingStatus.activeSteps
    val activeIndex = currentStatus.stepIndex.coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, step ->
                val isCompleted = currentStatus != BookingStatus.CANCELLED && index < activeIndex
                val isCurrent = currentStatus != BookingStatus.CANCELLED && index == activeIndex
                val nodeColor by animateColorAsState(
                    targetValue = when {
                        isCompleted -> FixivoTeal
                        isCurrent -> FixivoGoldRich
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = spring(),
                    label = "nodeColor"
                )
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 24.dp else 18.dp)
                        .clip(CircleShape)
                        .background(nodeColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "${step.label} done",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    } else if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
                if (index < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (currentStatus != BookingStatus.CANCELLED && index < activeIndex) {
                                    FixivoTeal
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            steps.forEachIndexed { index, step ->
                val active = currentStatus != BookingStatus.CANCELLED && index <= activeIndex
                Text(
                    text = step.label.split(" ").first(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (index == activeIndex) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AiConfidenceGauge(
    score: Int,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "confidenceSweep"
    )
    val gaugeColor = when {
        clamped >= 78 -> FixivoTeal
        clamped >= 48 -> FixivoAmber
        else -> FixivoCrimson
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = 9.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = gaugeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleLarge,
                color = gaugeColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "AI Score",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyIllustrationState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_repair_illustration_1798635232578)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showIllustration) {
            AsyncImage(
                model = R.drawable.img_repair_illustration_1798635232578,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.height(16.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = FixivoCharcoal,
                    contentColor = Color.White
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = FixivoCrimsonContainer,
        border = BorderStroke(1.dp, FixivoCrimson.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Error",
                tint = FixivoCrimson,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = FixivoCrimson,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                Surface(
                    onClick = onDismiss,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Dismiss",
                        style = MaterialTheme.typography.labelMedium,
                        color = FixivoCrimson,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedBadgeRow(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = label,
            tint = FixivoTeal,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = FixivoTeal,
            fontWeight = FontWeight.SemiBold
        )
    }
}
