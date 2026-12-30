package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.ExpertProfile
import com.example.data.RepairBooking
import com.example.data.WorkerLeaderboardEntry
import com.example.data.WorkerReview
import com.example.data.buildWorkerLeaderboard
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight
import java.util.Locale

private val LEADERBOARD_SKILL_FILTERS = listOf(
    "All",
    "Electrical",
    "Plumbing",
    "CCTV",
    "AC Repair",
    "Carpentry",
    "Electronics"
)

@Composable
fun CustomerReviewCard(
    booking: RepairBooking,
    existingReview: WorkerReview?,
    onSubmitReview: (rating: Int, feedback: String) -> Unit
) {
    if (booking.parsedStatus != BookingStatus.COMPLETED || booking.technicianId.isNullOrBlank()) return

    var selectedStars by remember(booking.id) { mutableIntStateOf(5) }
    var feedbackText by remember(booking.id) { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.5.dp, if (existingReview != null) FixivoTeal else FixivoGold)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (existingReview != null) FixivoTeal else FixivoGoldDark,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (existingReview != null) "Your Verified Review" else "Rate Your Expert",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = FixivoCharcoal
                )
            }

            if (existingReview != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FixivoTealContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val stars = existingReview.rating.toInt().coerceIn(1, 5)
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = if (idx < stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (idx < stars) FixivoGoldRich else SlateMutedLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$stars.0 / 5",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FixivoCharcoal
                            )
                        }
                        if (existingReview.feedback.isNotBlank()) {
                            Text(
                                text = "\"${existingReview.feedback}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = FixivoCharcoal
                            )
                        }
                        Text(
                            text = "Thanks! Your rating counts toward ${existingReview.workerName}'s leaderboard rank.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FixivoTeal,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                Text(
                    text = "How was ${booking.technicianName ?: "your Fixivo expert"}'s service on ${booking.deviceModel}? Your star rating powers our live worker leaderboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        val filled = star <= selectedStars
                        IconButton(
                            onClick = { selectedStars = star },
                            modifier = Modifier.testTag("review_star_$star")
                        ) {
                            Icon(
                                imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "Rate $star stars",
                                tint = if (filled) FixivoGoldRich else Color(0xFFD1D5DB),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Text(
                    text = when (selectedStars) {
                        5 -> "Excellent service!"
                        4 -> "Very good experience"
                        3 -> "Good / Satisfactory"
                        2 -> "Needs improvement"
                        else -> "Poor experience"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = FixivoGoldDark,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it.take(600) },
                    label = { Text("Share feedback (optional)") },
                    placeholder = { Text("Punctual, neat work, solved the issue quickly...") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_feedback_input")
                )

                Button(
                    onClick = { onSubmitReview(selectedStars, feedbackText.trim()) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FixivoGold,
                        contentColor = FixivoCharcoal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_review_button")
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Submit $selectedStars-Star Review", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun WorkerLeaderboardTab(
    expertsState: UiState<List<ExpertProfile>>,
    reviewsState: UiState<List<WorkerReview>>,
    highlightWorkerUid: String? = null,
    title: String = "Star Leaderboard"
) {
    var selectedSkill by remember { mutableStateOf("All") }

    val experts = (expertsState as? UiState.Success)?.data.orEmpty()
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val entries = remember(experts, reviews, selectedSkill) {
        buildWorkerLeaderboard(experts, reviews, selectedSkill)
    }
    val myEntry = remember(entries, highlightWorkerUid) {
        if (highlightWorkerUid.isNullOrBlank()) null else entries.firstOrNull { it.workerId == highlightWorkerUid }
    }
    val totalReviews = reviews.size
    val isLoading = expertsState is UiState.Loading || reviewsState is UiState.Loading
    val errorMsg = (reviewsState as? UiState.Error)?.message ?: (expertsState as? UiState.Error)?.message

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(28.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                }
                Text(
                    text = "Ranked strictly by verified customer star ratings & feedback ($totalReviews reviews total).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )
            }
        }

        if (myEntry != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = FixivoCharcoal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_leaderboard_rank_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "YOUR CURRENT RANK",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "#${myEntry.rank} • ${myEntry.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = if (myEntry.reviewCount > 0) {
                                    "${formatStarAvg(myEntry.averageRating)} ★ across ${myEntry.reviewCount} review(s) • ${myEntry.fiveStarCount} five-star"
                                } else {
                                    "No customer reviews yet — complete OTP jobs to earn stars!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Surface(shape = CircleShape, color = FixivoGold) {
                            Text(
                                text = "#${myEntry.rank}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = FixivoCharcoal,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LEADERBOARD_SKILL_FILTERS) { skill ->
                    FilterChip(
                        selected = selectedSkill == skill,
                        onClick = { selectedSkill = skill },
                        label = { Text(skill, maxLines = 1) },
                        modifier = Modifier.testTag("leaderboard_filter_${skill.lowercase().replace(" ", "_")}")
                    )
                }
            }
        }

        when {
            isLoading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FixivoGoldRich)
                    }
                }
            }
            errorMsg != null -> {
                item { ErrorBanner(errorMsg) }
            }
            entries.isEmpty() -> {
                item {
                    EmptyIllustrationState(
                        title = "No ranked experts yet",
                        subtitle = "Approved experts and verified customer star reviews will appear here.",
                        showIllustration = false
                    )
                }
            }
            else -> {
                // Top 3 Podium Showcase (only when top worker has at least 1 real review)
                val podiumEntries = entries.take(3).filter { it.reviewCount > 0 }
                if (podiumEntries.isNotEmpty()) {
                    item {
                        LeaderboardPodiumCard(podiumEntries = podiumEntries)
                    }
                }

                items(entries, key = { it.workerId }) { entry ->
                    LeaderboardRankRow(
                        entry = entry,
                        isHighlighted = entry.workerId == highlightWorkerUid
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardPodiumCard(podiumEntries: List<WorkerLeaderboardEntry>) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FixivoGoldSoft,
        border = BorderStroke(1.5.dp, FixivoGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(20.dp))
                Text(
                    text = "Top Rated Experts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = FixivoCharcoal
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                podiumEntries.forEach { entry ->
                    val badgeBg = when (entry.rank) {
                        1 -> FixivoGold
                        2 -> Color(0xFFE5E7EB)
                        else -> Color(0xFFFED7AA)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(
                            width = if (entry.rank == 1) 2.dp else 1.dp,
                            color = if (entry.rank == 1) FixivoGoldRich else Color(0xFFE5E7EB)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(shape = CircleShape, color = badgeBg) {
                                Text(
                                    text = "#${entry.rank}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = FixivoCharcoal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = FixivoCharcoal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = FixivoGoldRich, modifier = Modifier.size(16.dp))
                                Text(
                                    text = formatStarAvg(entry.averageRating),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Black,
                                    color = FixivoCharcoal
                                )
                            }
                            Text(
                                text = "${entry.reviewCount} review${if (entry.reviewCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMutedLight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRankRow(
    entry: WorkerLeaderboardEntry,
    isHighlighted: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (isHighlighted || entry.rank == 1 && entry.reviewCount > 0) 2.dp else 1.dp,
            color = when {
                isHighlighted -> FixivoGoldRich
                entry.rank == 1 && entry.reviewCount > 0 -> FixivoGold
                else -> Color(0xFFE5E7EB)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.workerId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                entry.reviewCount == 0 -> Color(0xFFF3F4F6)
                                entry.rank == 1 -> FixivoGold
                                entry.rank == 2 -> Color(0xFFE5E7EB)
                                entry.rank == 3 -> Color(0xFFFED7AA)
                                else -> FixivoGoldSoft
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${entry.rank}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = FixivoCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Verified expert",
                            tint = FixivoTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${entry.skillTag} • ${entry.experienceYears} yrs • ${if (entry.online) "Online" else "Offline"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.online) FixivoTeal else SlateMutedLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (entry.reviewCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = FixivoGoldRich, modifier = Modifier.size(18.dp))
                            Text(
                                text = formatStarAvg(entry.averageRating),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = FixivoCharcoal
                            )
                        }
                        Text(
                            text = "${entry.reviewCount} rev • ${entry.fiveStarCount}×5★",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedLight
                        )
                    } else {
                        Surface(shape = RoundedCornerShape(999.dp), color = FixivoGoldContainer) {
                            Text(
                                text = "No reviews",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoOnGoldContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            val topFeedback = entry.recentFeedback.firstOrNull { it.feedback.isNotBlank() }
            if (topFeedback != null) {
                HorizontalDivider(color = Color(0xFFF3F4F6))
                Text(
                    text = "\"${topFeedback.feedback}\" — ${topFeedback.customerName} (${topFeedback.rating}★)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatStarAvg(avg: Double): String = String.format(Locale.US, "%.1f", avg)
