package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.DeviceCategory
import com.example.data.ExpertProfile
import com.example.data.FIXIVO_ADVANCE_FEE_INR
import com.example.data.RepairUrgency
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.VerifiedBadgeRow
import com.example.ui.components.deviceCategoryIcon
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import java.util.Locale

private val EXPERT_SKILL_FILTERS = listOf(
    "All",
    "Electrical",
    "Plumbing",
    "CCTV",
    "AC Repair",
    "Carpentry",
    "Electronics"
)

@Composable
fun SmartDiagnosisScreen(
    initialCategory: DeviceCategory = DeviceCategory.ELECTRICAL,
    onBack: () -> Unit,
    onProceedToBooking: (DeviceCategory, String, RepairUrgency) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedIssue by remember(selectedCategory) { mutableStateOf<String?>(null) }
    var urgency by remember { mutableStateOf(RepairUrgency.EXPRESS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text(
                    text = "Smart Diagnosis",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pinpoint the problem in 2 quick taps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Step 1: Service Category
        Text(
            text = "1. What service do you need?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        val categories = DeviceCategory.primaryServices
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            categories.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("diag_cat_${cat.name.lowercase()}"),
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) FixivoGoldContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) FixivoGoldRich else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) FixivoGold else MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = deviceCategoryIcon(cat),
                                        contentDescription = cat.label,
                                        tint = FixivoCharcoal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FixivoCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "from ₹${cat.baseEstimateInr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) FixivoOnGoldContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Step 2: Sub-Issue Diagnosis
        Text(
            text = "2. What seems to be the issue?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            selectedCategory.subIssues.forEach { issue ->
                val active = selectedIssue == issue
                Surface(
                    onClick = { selectedIssue = issue },
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) FixivoGoldRich else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = issue,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (active) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected issue",
                                tint = FixivoGoldRich,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Step 3: Urgency selector
        Text(
            text = "3. How soon do you need an expert?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RepairUrgency.entries.forEach { option ->
                val active = urgency == option
                val isEmergency = option == RepairUrgency.SAME_DAY
                Surface(
                    onClick = { urgency = option },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        active && isEmergency -> FixivoGold
                        active -> FixivoGoldContainer
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) FixivoGoldRich else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) FixivoCharcoal else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = option.etaWindow,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) FixivoCharcoal.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (option.surchargeInr == 0) "Standard" else "+₹${option.surchargeInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) FixivoOnGoldContainer else FixivoGoldRich,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedIssue != null) {
            FixivoInvoiceCard(
                category = selectedCategory,
                urgency = urgency,
                ticketCode = null
            )
        }

        Button(
            onClick = {
                onProceedToBooking(
                    selectedCategory,
                    selectedIssue ?: selectedCategory.subIssues.first(),
                    urgency
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FixivoCharcoal,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("diagnosis_proceed_button")
        ) {
            if (urgency == RepairUrgency.SAME_DAY) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = FixivoGold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text("Continue to Booking", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun OurExpertsTab(
    expertsState: UiState<List<ExpertProfile>>,
    onBookWithSkill: (DeviceCategory) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSkill by remember { mutableStateOf("All") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Our Verified Experts",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Every technician passes AI ID screening & Fixivo admin approval.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search experts") },
                placeholder = { Text("Search by name or specialty...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("experts_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EXPERT_SKILL_FILTERS) { skill ->
                    FilterChip(
                        selected = selectedSkill == skill,
                        onClick = { selectedSkill = skill },
                        label = { Text(skill) }
                    )
                }
            }
        }

        when (expertsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FixivoGoldRich)
                    }
                }
            }

            is UiState.Error -> {
                item { ErrorBanner(message = expertsState.message) }
            }

            is UiState.Success -> {
                val filtered = expertsState.data.filter { expert ->
                    val matchesSkill = selectedSkill == "All" ||
                        expert.skillTag.equals(selectedSkill, ignoreCase = true) ||
                        expert.specialty.contains(selectedSkill, ignoreCase = true)
                    val q = searchQuery.trim()
                    val matchesQuery = q.isBlank() ||
                        expert.displayName.contains(q, ignoreCase = true) ||
                        expert.specialty.contains(q, ignoreCase = true) ||
                        expert.skillTag.contains(q, ignoreCase = true)
                    matchesSkill && matchesQuery
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyIllustrationState(
                            title = if (expertsState.data.isEmpty()) "No verified experts yet" else "No matching experts",
                            subtitle = if (expertsState.data.isEmpty()) {
                                "Once an expert completes AI verification and admin approval, they appear live in this directory."
                            } else {
                                "Try clearing your search or selecting another skill filter."
                            },
                            showIllustration = false
                        )
                    }
                } else {
                    items(filtered, key = { it.id.ifBlank { it.uid } }) { expert ->
                        ExpertDirectoryCard(
                            expert = expert,
                            onBook = {
                                val category = skillTagToCategory(expert.skillTag)
                                onBookWithSkill(category)
                            }
                        )
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun ExpertDirectoryCard(
    expert: ExpertProfile,
    onBook: () -> Unit
) {
    val initials = remember(expert.displayName) {
        expert.displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "FX" }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expert_card_${expert.uid}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(FixivoCharcoal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = FixivoGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(if (expert.online) FixivoTeal else Color.Gray)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = expert.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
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
                        text = expert.specialty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FixivoGoldContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = FixivoGoldRich, modifier = Modifier.size(14.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", expert.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = FixivoOnGoldContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = expert.skillTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${expert.experienceYears}+ yrs exp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                VerifiedBadgeRow(label = if (expert.online) "Available Now" else "Offline")
            }

            Button(
                onClick = onBook,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FixivoCharcoal,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Book ${expert.skillTag} Expert", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun FixivoInvoiceCard(
    category: DeviceCategory,
    urgency: RepairUrgency,
    ticketCode: String?,
    overrideTotalInr: Int? = null,
    modifier: Modifier = Modifier
) {
    val total = overrideTotalInr ?: (category.baseEstimateInr + urgency.surchargeInr)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, FixivoGoldRich.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fixivo Invoice Summary",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                if (ticketCode != null) {
                    Text(
                        text = "#$ticketCode",
                        style = MaterialTheme.typography.labelSmall,
                        color = FixivoGoldRich,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Surface(shape = RoundedCornerShape(999.dp), color = FixivoGoldContainer) {
                        Text(
                            text = "ESTIMATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = FixivoOnGoldContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            InvoiceRow(label = "${category.label} base visit", value = "₹${category.baseEstimateInr}")
            InvoiceRow(
                label = "${urgency.label} dispatch (${urgency.etaWindow})",
                value = if (urgency.surchargeInr == 0) "Included" else "+₹${urgency.surchargeInr}"
            )
            InvoiceRow(
                label = "Advance booking fee (adjusted)",
                value = "₹$FIXIVO_ADVANCE_FEE_INR"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estimated Total",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₹$total",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FixivoTeal,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun InvoiceRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun skillTagToCategory(skillTag: String): DeviceCategory = when (skillTag.lowercase()) {
    "electrical" -> DeviceCategory.ELECTRICAL
    "plumbing" -> DeviceCategory.PLUMBING
    "cctv" -> DeviceCategory.CCTV
    "ac repair" -> DeviceCategory.AC_REPAIR
    "carpentry" -> DeviceCategory.CARPENTRY
    "electronics" -> DeviceCategory.SMARTPHONE
    else -> DeviceCategory.ELECTRICAL
}
