package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ImageUtils
import com.example.core.UiState
import com.example.data.AuditLogEntry
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.WorkerApplication
import com.example.data.WorkerApplicationStatus
import com.example.data.WorkerBankAccount
import com.example.ui.components.AiConfidenceGauge
import com.example.ui.components.AiRecommendationPill
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoAmberContainer
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoCrimsonContainer
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoIndigoContainer
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WorkerApplicationStatusPill(status: WorkerApplicationStatus, modifier: Modifier = Modifier) {
    val (bg, fg, pulse) = when (status) {
        WorkerApplicationStatus.PENDING_VERIFICATION -> Triple(FixivoAmberContainer, FixivoAmber, true)
        WorkerApplicationStatus.AI_PROCESSING -> Triple(FixivoIndigoContainer, FixivoIndigo, true)
        WorkerApplicationStatus.PENDING_ADMIN -> Triple(FixivoAmberContainer, FixivoAmber, true)
        WorkerApplicationStatus.CORRECTION_REQUIRED -> Triple(FixivoGoldContainer, FixivoOnGoldContainer, false)
        WorkerApplicationStatus.APPROVED -> Triple(FixivoTealContainer, FixivoTeal, false)
        WorkerApplicationStatus.REJECTED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
        WorkerApplicationStatus.SUSPENDED -> Triple(FixivoCrimsonContainer, FixivoCrimson, false)
    }
    StatusPill(label = status.label, containerColor = bg, contentColor = fg, pulsing = pulse, modifier = modifier)
}

@Composable
fun WorkerApplicationQueueCard(
    app: WorkerApplication,
    onClick: () -> Unit
) {
    val score = app.aiOverallMatchScore?.toInt() ?: 0
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("admin_worker_app_${app.uid}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (app.parsedStatus == WorkerApplicationStatus.APPROVED) FixivoTeal.copy(alpha = 0.5f) else FixivoGold.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AiConfidenceGauge(score = score, size = 60.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(app.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    WorkerApplicationStatusPill(app.parsedStatus)
                }
                Text(
                    "${app.applicationId} • ${app.parsedCategory.label} • ${app.yearsExperience} yrs",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )
                if (app.skills.isNotEmpty()) {
                    Text(
                        app.skills.take(4).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = FixivoGoldDark,
                        maxLines = 1
                    )
                }
                app.parsedRecommendation?.let { AiRecommendationPill(it) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminWorkerApplicationDetailScreen(
    app: WorkerApplication,
    bankAccount: WorkerBankAccount?,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onDecision: (WorkerApplicationStatus, String) -> Unit
) {
    var notes by remember(app.uid) { mutableStateOf(app.adminNotes ?: app.requestedCorrections ?: app.rejectionReason.orEmpty()) }
    var actionError by remember { mutableStateOf<String?>(null) }

    val profileBitmap = remember(app.profilePhotoBase64) { ImageUtils.decodeBase64Thumbnail(app.profilePhotoBase64) }
    val idBitmap = remember(app.idProofBase64) { ImageUtils.decodeBase64Thumbnail(app.idProofBase64) }
    val addressBitmap = remember(app.addressProofBase64) { ImageUtils.decodeBase64Thumbnail(app.addressProofBase64) }
    val certBitmap = remember(app.certProofBase64) { ImageUtils.decodeBase64Thumbnail(app.certProofBase64) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Worker KYC & Review", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(app.applicationId, style = MaterialTheme.typography.labelSmall, color = FixivoGoldDark)
            }
        }

        // Advisory AI Matching Report Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.5.dp, FixivoIndigo.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AiConfidenceGauge(score = app.aiOverallMatchScore?.toInt() ?: 0, size = 76.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AI Advisory Match Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        WorkerApplicationStatusPill(app.parsedStatus)
                        app.parsedRecommendation?.let { AiRecommendationPill(it) }
                    }
                }

                Surface(shape = RoundedCornerShape(10.dp), color = FixivoIndigoContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Advisory only: Gemini never auto-approves or permanently rejects workers. Final approval requires admin review.",
                        style = MaterialTheme.typography.labelSmall,
                        color = FixivoIndigo,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Name Match: ${app.aiNameMatchScore ?: 0}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("Overall Match: ${app.aiOverallMatchScore ?: 0}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }

                app.aiExtractedName?.takeIf { it.isNotBlank() }?.let { DetailKvRow("Extracted Name", it) }
                app.aiExtractedAddress?.takeIf { it.isNotBlank() }?.let { DetailKvRow("Extracted Address", it) }
                app.aiDocumentTypeDetected?.takeIf { it.isNotBlank() }?.let { DetailKvRow("Detected Document", it) }
                DetailKvRow("Legible", when (app.aiLegible) { true -> "Yes"; false -> "No"; null -> "Pending" })
                DetailKvRow("Expired", when (app.aiDocumentExpired) { true -> "Yes"; false -> "No"; null -> "Unknown" })

                app.aiSummary?.takeIf { it.isNotBlank() }?.let { summary ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(summary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }

                if (app.aiMatchingFields.isNotEmpty()) {
                    Text("Matching Fields", style = MaterialTheme.typography.labelMedium, color = FixivoTeal, fontWeight = FontWeight.Bold)
                    app.aiMatchingFields.forEach { Text("✓ $it", style = MaterialTheme.typography.bodySmall, color = FixivoTeal) }
                }
                if (app.aiNonMatchingFields.isNotEmpty()) {
                    Text("Non-Matching Fields", style = MaterialTheme.typography.labelMedium, color = FixivoCrimson, fontWeight = FontWeight.Bold)
                    app.aiNonMatchingFields.forEach { Text("✕ $it", style = MaterialTheme.typography.bodySmall, color = FixivoCrimson) }
                }
                if (app.aiMissingFields.isNotEmpty()) {
                    Text("Missing Fields", style = MaterialTheme.typography.labelMedium, color = FixivoAmber, fontWeight = FontWeight.Bold)
                    app.aiMissingFields.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = FixivoAmber) }
                }
                if (app.aiQualityWarnings.isNotEmpty()) {
                    Text("Document Quality Warnings", style = MaterialTheme.typography.labelMedium, color = FixivoAmber, fontWeight = FontWeight.Bold)
                    app.aiQualityWarnings.forEach { Text("⚠ $it", style = MaterialTheme.typography.bodySmall, color = SlateMutedLight) }
                }
            }
        }

        // Applicant Profile & Skills
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Applicant Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                DetailKvRow("Full Name", app.fullName)
                DetailKvRow("Email", app.email)
                DetailKvRow("Phone", app.contactNumber)
                DetailKvRow("Address", app.address)
                DetailKvRow("Category", app.parsedCategory.label)
                DetailKvRow("Experience", "${app.yearsExperience} years")
                DetailKvRow("Submissions", "${app.submissionCount}")
                if (app.skills.isNotEmpty()) {
                    Text("Skills", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        app.skills.forEach { skill ->
                            Surface(shape = RoundedCornerShape(999.dp), color = FixivoGoldSoft, border = BorderStroke(1.dp, FixivoGold)) {
                                Text(skill, style = MaterialTheme.typography.labelSmall, color = FixivoOnGoldContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // Uploaded Documents
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Uploaded Verification Documents", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                DocumentPreviewBlock("Profile Photo", profileBitmap)
                DocumentPreviewBlock("Identity Proof (Required)", idBitmap)
                DocumentPreviewBlock("Address Proof", addressBitmap)
                DocumentPreviewBlock("Certificates / Experience Proof", certBitmap)
            }
        }

        // Private Bank Details (Admin-only collection)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FixivoGoldSoft),
            border = BorderStroke(1.dp, FixivoGold)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(20.dp))
                    Text("Protected Bank Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = FixivoCharcoal)
                }
                if (bankAccount != null) {
                    DetailKvRow("Account Holder", bankAccount.accountHolderName)
                    DetailKvRow("Bank Name", bankAccount.bankName)
                    DetailKvRow("Account Number", bankAccount.accountNumber)
                    DetailKvRow("IFSC Code", bankAccount.ifscCode)
                } else {
                    Text(
                        if (app.bankAccountPresent) "Bank account on file (ending ••••${app.bankLast4}) — loading..." else "No bank account stored yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight
                    )
                }
            }
        }

        if (app.history.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Application Audit History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    app.history.takeLast(8).forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = {
                notes = it
                actionError = null
            },
            label = { Text("Admin notes / reason / correction instructions") },
            placeholder = { Text("Required for Reject or Request Correction...") },
            minLines = 2,
            isError = actionError != null,
            supportingText = actionError?.let { msg -> { Text(msg) } },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onDecision(WorkerApplicationStatus.APPROVED, notes.trim()) },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = FixivoTeal, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp).testTag("admin_worker_approve_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Approve")
            }
            OutlinedButton(
                onClick = {
                    if (notes.trim().length < 5) {
                        actionError = "Add correction details so the worker knows what to fix."
                    } else {
                        onDecision(WorkerApplicationStatus.CORRECTION_REQUIRED, notes.trim())
                    }
                },
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Correction")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (notes.trim().length < 5) {
                        actionError = "Provide a clear rejection reason."
                    } else {
                        onDecision(WorkerApplicationStatus.REJECTED, notes.trim())
                    }
                },
                enabled = !isProcessing,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoCrimson),
                border = BorderStroke(1.dp, FixivoCrimson.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reject")
            }
            OutlinedButton(
                onClick = { onDecision(WorkerApplicationStatus.SUSPENDED, notes.trim().ifBlank { "Suspended by admin" }) },
                enabled = !isProcessing,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoAmber),
                border = BorderStroke(1.dp, FixivoAmber.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Suspend")
            }
        }
    }
}

@Composable
private fun DocumentPreviewBlock(title: String, bitmap: android.graphics.Bitmap?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = FixivoCharcoal)
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Not uploaded",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun DetailKvRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
        Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = FixivoCharcoal)
    }
}

private enum class PaymentFilter(val label: String) {
    ALL("All"),
    PENDING("Pending / Review"),
    SUCCESS("Verified"),
    CASH("Cash"),
    UPI("UPI"),
    DISPUTED("Disputed / Refund")
}

@Composable
fun AdminPaymentsAndAuditTab(
    paymentsState: UiState<List<PaymentRecord>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    isProcessing: Boolean,
    onVerifyPayment: (PaymentRecord, PaymentStatus, String) -> Unit
) {
    var activeFilter by remember { mutableStateOf(PaymentFilter.ALL) }
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val logs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val verifiedRevenue = payments.filter { it.parsedStatus == PaymentStatus.SUCCESS }.sumOf { it.amountInr }
    val pendingCount = payments.count {
        it.parsedStatus == PaymentStatus.PENDING || it.parsedStatus == PaymentStatus.AWAITING_VERIFICATION
    }
    val cashTotal = payments.filter { it.parsedMethod == PaymentMethod.CASH }.sumOf { it.amountInr }
    val disputedCount = payments.count {
        it.parsedStatus == PaymentStatus.DISPUTED || it.parsedStatus == PaymentStatus.REFUNDED || it.parsedStatus == PaymentStatus.REFUND_PENDING
    }

    val filtered = payments.filter { p ->
        when (activeFilter) {
            PaymentFilter.ALL -> true
            PaymentFilter.PENDING -> p.parsedStatus == PaymentStatus.PENDING || p.parsedStatus == PaymentStatus.AWAITING_VERIFICATION
            PaymentFilter.SUCCESS -> p.parsedStatus == PaymentStatus.SUCCESS
            PaymentFilter.CASH -> p.parsedMethod == PaymentMethod.CASH
            PaymentFilter.UPI -> p.parsedMethod == PaymentMethod.UPI
            PaymentFilter.DISPUTED -> p.parsedStatus == PaymentStatus.DISPUTED || p.parsedStatus == PaymentStatus.REFUNDED || p.parsedStatus == PaymentStatus.REFUND_PENDING
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Payments & Billing Ledger", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Verified Revenue",
                        value = "₹$verifiedRevenue",
                        subtitle = "Confirmed paid",
                        accentColor = FixivoTeal,
                        icon = Icons.Filled.VerifiedUser,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Pending Review",
                        value = "$pendingCount",
                        subtitle = "Needs verification",
                        accentColor = FixivoAmber,
                        icon = Icons.Filled.PendingActions,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "Cash Total",
                        value = "₹$cashTotal",
                        subtitle = "Recorded collections",
                        accentColor = FixivoGoldDark,
                        icon = Icons.Filled.Payments,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Disputed/Refund",
                        value = "$disputedCount",
                        subtitle = "Escalated items",
                        accentColor = FixivoCrimson,
                        icon = Icons.Filled.ReportProblem,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(12.dp), color = FixivoGoldSoft, border = BorderStroke(1.dp, FixivoGold)) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(18.dp))
                    Text(
                        "Razorpay live order creation, HMAC signature verification, and webhook reconciliation run on the external Express backend server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FixivoOnGoldContainer
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaymentFilter.entries) { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        when (paymentsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { ErrorBanner(paymentsState.message) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        EmptyIllustrationState(
                            title = "No matching payments",
                            subtitle = "Advance intents, cash collections, and UPI payment proofs will appear here.",
                            showIllustration = false
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { payment ->
                        AdminPaymentCard(
                            payment = payment,
                            isProcessing = isProcessing,
                            onVerifyPayment = onVerifyPayment
                        )
                    }
                }
            }
            else -> Unit
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.History, contentDescription = null, tint = FixivoIndigo, modifier = Modifier.size(20.dp))
                Text("Immutable Admin Audit Log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            }
        }

        when (auditLogsState) {
            is UiState.Loading -> item { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
            is UiState.Error -> item { ErrorBanner(auditLogsState.message) }
            is UiState.Success -> {
                if (logs.isEmpty()) {
                    item {
                        Text(
                            "Admin approval, payment verification, and refund events are logged here permanently.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedLight
                        )
                    }
                } else {
                    items(logs.take(15), key = { it.id }) { entry ->
                        val dateText = remember(entry.createdAt) {
                            entry.createdAt?.toDate()?.let {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(it)
                            } ?: "Just now"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(entry.action, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FixivoIndigo)
                                    Text(dateText, style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                                }
                                Text(entry.summary, style = MaterialTheme.typography.bodySmall, color = FixivoCharcoal)
                                Text("Actor: ${entry.actorEmail}", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun AdminPaymentCard(
    payment: PaymentRecord,
    isProcessing: Boolean,
    onVerifyPayment: (PaymentRecord, PaymentStatus, String) -> Unit
) {
    val proofBitmap = remember(payment.proofBase64) {
        ImageUtils.decodeBase64Thumbnail(payment.proofBase64)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${payment.parsedType.label} — ₹${payment.amountInr}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = FixivoCharcoal
                    )
                    Text(
                        "${payment.workCode.ifBlank { payment.bookingId.take(6) }} • ${payment.customerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight
                    )
                }
                PaymentStatusPill(payment.parsedStatus)
            }

            DetailKvRow("Method", payment.parsedMethod.label)
            DetailKvRow("Assigned Worker", payment.workerName ?: "Unassigned")
            DetailKvRow("Customer Confirmed", if (payment.customerConfirmed) "Yes" else "No")
            payment.transactionRef?.takeIf { it.isNotBlank() }?.let { DetailKvRow("Ref / UTR", it) }
            payment.notes?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = SlateMutedLight)
            }

            if (proofBitmap != null) {
                Text("Payment Proof Screenshot", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Image(
                    bitmap = proofBitmap.asImageBitmap(),
                    contentDescription = "Uploaded payment proof",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onVerifyPayment(payment, PaymentStatus.SUCCESS, "Verified by admin") },
                    enabled = !isProcessing && payment.parsedStatus != PaymentStatus.SUCCESS,
                    colors = ButtonDefaults.buttonColors(containerColor = FixivoTeal, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Verify Paid", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onVerifyPayment(payment, PaymentStatus.DISPUTED, "Flagged as disputed by admin") },
                    enabled = !isProcessing && payment.parsedStatus != PaymentStatus.DISPUTED,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Dispute", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onVerifyPayment(payment, PaymentStatus.REFUNDED, "Marked refunded by admin") },
                    enabled = !isProcessing && payment.parsedStatus != PaymentStatus.REFUNDED,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Refund", maxLines = 1)
                }
            }
        }
    }
}
