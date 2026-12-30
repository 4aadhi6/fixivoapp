package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ImageUtils
import com.example.core.UiState
import com.example.data.AdminReviewStatus
import com.example.data.RepairBooking
import com.example.data.UserProfile
import com.example.data.VerificationRequest
import com.example.data.VerificationStatus
import com.example.ui.components.AdminReviewPill
import com.example.ui.components.AiConfidenceGauge
import com.example.ui.components.AiRecommendationPill
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LiveMapTracker
import com.example.ui.components.MapPinData
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCobalt
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoTeal
import com.example.data.WorkerApplication
import com.example.data.WorkerApplicationStatus
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.AdminWorkflowViewModel
import kotlin.math.roundToInt

private enum class AdminFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    RESUBMIT("Resubmit"),
    REJECTED("Rejected")
}

@Composable
fun AdminDashboardScreen(
    isMasterAdmin: Boolean,
    viewModel: AdminViewModel,
    workflowVm: AdminWorkflowViewModel,
    onMessageShown: (String) -> Unit
) {
    val verificationsState by viewModel.verificationsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val workerAppsState by workflowVm.applicationsState.collectAsStateWithLifecycle()
    val paymentsState by workflowVm.paymentsState.collectAsStateWithLifecycle()
    val auditLogsState by workflowVm.auditLogsState.collectAsStateWithLifecycle()
    val wfExpertsState by workflowVm.expertsState.collectAsStateWithLifecycle()
    val wfReviewsState by workflowVm.reviewsState.collectAsStateWithLifecycle()
    val workflowProcessing by workflowVm.isProcessing.collectAsStateWithLifecycle()
    val workflowMessage by workflowVm.message.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(message) {
        message?.let {
            onMessageShown(it)
            viewModel.clearMessage()
        }
    }
    androidx.compose.runtime.LaunchedEffect(workflowMessage) {
        workflowMessage?.let {
            onMessageShown(it)
            workflowVm.clearMessage()
        }
    }

    var selectedRequest by remember { mutableStateOf<VerificationRequest?>(null) }
    var selectedWorkerApp by remember { mutableStateOf<WorkerApplication?>(null) }
    var tabIndex by remember { mutableIntStateOf(0) }
    var activeFilter by remember { mutableStateOf(AdminFilter.ALL) }

    val detailKey: Any? = selectedWorkerApp ?: selectedRequest
    AnimatedContent(targetState = detailKey, label = "adminDetail") { inspecting ->
        when (inspecting) {
            is WorkerApplication -> {
                BackHandler { selectedWorkerApp = null }
                val latest = (workerAppsState as? UiState.Success)?.data
                    ?.firstOrNull { it.uid == inspecting.uid } ?: inspecting
                val bankAccount by remember(latest.uid) {
                    workflowVm.observeBankAccount(latest.uid)
                }.collectAsStateWithLifecycle(initialValue = null)
                AdminWorkerApplicationDetailScreen(
                    app = latest,
                    bankAccount = bankAccount,
                    isProcessing = workflowProcessing,
                    onBack = { selectedWorkerApp = null },
                    onDecision = { decision, notes ->
                        workflowVm.reviewWorker(latest, decision, notes) {
                            selectedWorkerApp = null
                        }
                    }
                )
            }
            is VerificationRequest -> {
                BackHandler { selectedRequest = null }
                val latest = (verificationsState as? UiState.Success)?.data
                    ?.firstOrNull { it.id == inspecting.id } ?: inspecting
                AdminAuditDetailScreen(
                    request = latest,
                    isProcessing = isProcessing,
                    onBack = { selectedRequest = null },
                    onDecision = { decision, notes ->
                        viewModel.submitReview(latest, decision, notes) {
                            selectedRequest = null
                        }
                    }
                )
            }
            else -> {
            val verifications = (verificationsState as? UiState.Success)?.data.orEmpty()
            val workerApps = (workerAppsState as? UiState.Success)?.data.orEmpty()
            val users = (usersState as? UiState.Success)?.data.orEmpty()
            val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()

            val pendingWorkerApps = workerApps.count {
                it.parsedStatus == WorkerApplicationStatus.PENDING_VERIFICATION ||
                    it.parsedStatus == WorkerApplicationStatus.AI_PROCESSING ||
                    it.parsedStatus == WorkerApplicationStatus.PENDING_ADMIN
            }
            val pendingCount = verifications.count { it.parsedAdminStatus == AdminReviewStatus.PENDING } + pendingWorkerApps
            val verifiedTechs = users.count { it.parsedVerificationStatus == VerificationStatus.APPROVED && it.role == "TECHNICIAN" }
            val activeRepairs = bookings.count { !it.isTerminal }
            val avgConfidence = verifications.mapNotNull { it.aiConfidenceScore }
                .takeIf { it.isNotEmpty() }
                ?.average()
                ?.roundToInt() ?: 0

            val filtered = verifications.filter { req ->
                when (activeFilter) {
                    AdminFilter.ALL -> true
                    AdminFilter.PENDING -> req.parsedAdminStatus == AdminReviewStatus.PENDING
                    AdminFilter.APPROVED -> req.parsedAdminStatus == AdminReviewStatus.APPROVED
                    AdminFilter.RESUBMIT -> req.parsedAdminStatus == AdminReviewStatus.RESUBMIT_REQUIRED
                    AdminFilter.REJECTED -> req.parsedAdminStatus == AdminReviewStatus.REJECTED
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ScrollableTabRow(
                    selectedTabIndex = tabIndex,
                    edgePadding = 8.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = FixivoCharcoal,
                    indicator = { tabPositions ->
                        if (tabIndex < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
                                color = FixivoGoldRich
                            )
                        }
                    }
                ) {
                    Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Approvals", maxLines = 1) })
                    Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Payments", maxLines = 1) }, modifier = Modifier.testTag("admin_tab_payments"))
                    Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Live Ops", maxLines = 1) })
                    Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 }, text = { Text("Rankings", maxLines = 1) }, modifier = Modifier.testTag("admin_tab_rankings"))
                    Tab(selected = tabIndex == 4, onClick = { tabIndex = 4 }, text = { Text("Staff", maxLines = 1) }, modifier = Modifier.testTag("admin_tab_staff"))
                }

                when (tabIndex) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text(
                                text = "Admin Command Center",
                                style = MaterialTheme.typography.headlineLarge
                            )
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiMetricCard(
                                        title = "Pending Reviews",
                                        value = "$pendingCount",
                                        subtitle = "Awaiting decision",
                                        accentColor = FixivoAmber,
                                        icon = Icons.Filled.PendingActions,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KpiMetricCard(
                                        title = "Verified Techs",
                                        value = "$verifiedTechs",
                                        subtitle = "Approved providers",
                                        accentColor = FixivoTeal,
                                        icon = Icons.Filled.VerifiedUser,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    KpiMetricCard(
                                        title = "Active Repairs",
                                        value = "$activeRepairs",
                                        subtitle = "${bookings.size} total tickets",
                                        accentColor = FixivoCobalt,
                                        icon = Icons.Filled.FactCheck,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KpiMetricCard(
                                        title = "Avg AI Score",
                                        value = "$avgConfidence%",
                                        subtitle = "Confidence index",
                                        accentColor = FixivoIndigo,
                                        icon = Icons.Filled.Speed,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        item {
                            StatusDistributionBar(verifications = verifications)
                        }

                        if (workerApps.isNotEmpty()) {
                            item {
                                Text("Worker KYC Applications (${workerApps.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                            }
                            items(workerApps, key = { "wa_${it.uid}" }) { app ->
                                WorkerApplicationQueueCard(
                                    app = app,
                                    onClick = { selectedWorkerApp = app }
                                )
                            }
                        }

                        item {
                            Text("Document Scan Queue", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AdminFilter.entries) { filter ->
                                    FilterChip(
                                        selected = activeFilter == filter,
                                        onClick = { activeFilter = filter },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }
                        }

                        when (val vs = verificationsState) {
                            is UiState.Loading -> item { CircularProgressIndicator() }
                            is UiState.Error -> item { ErrorBanner(vs.message) }
                            is UiState.Success -> {
                                if (filtered.isEmpty()) {
                                    item {
                                        EmptyIllustrationState(
                                            title = "No verification requests",
                                            subtitle = "Technician AI document scans will appear here for approval.",
                                            showIllustration = false
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { req ->
                                        VerificationQueueCard(
                                            request = req,
                                            onClick = { selectedRequest = req }
                                        )
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
                1 -> {
                    AdminPaymentsAndAuditTab(
                        paymentsState = paymentsState,
                        auditLogsState = auditLogsState,
                        isProcessing = workflowProcessing,
                        onVerifyPayment = { payment, status, notes ->
                            workflowVm.verifyPayment(payment, status, notes)
                        }
                    )
                }
                2 -> {
                    AdminLiveOpsTab(bookings = bookings, users = users)
                }
                3 -> {
                    WorkerLeaderboardTab(
                        expertsState = wfExpertsState,
                        reviewsState = wfReviewsState,
                        title = "Worker Leaderboard"
                    )
                }
                else -> {
                    AdminStaffTab(
                        isMasterAdmin = isMasterAdmin,
                        staffState = staffState,
                        isProcessing = isProcessing,
                        onAddStaff = { email, name, role, onSuccess ->
                            viewModel.addStaff(email, name, role, onSuccess)
                        },
                        onUpdateAccess = { member, newRole, active ->
                            viewModel.updateStaffAccess(member, newRole, active)
                        },
                        onRemoveStaff = { member ->
                            viewModel.removeStaff(member)
                        }
                    )
                }
                }
            }
            }
        }
    }
}

@Composable
private fun StatusDistributionBar(verifications: List<VerificationRequest>) {
    val total = verifications.size.coerceAtLeast(1)
    val approved = verifications.count { it.parsedAdminStatus == AdminReviewStatus.APPROVED }
    val pending = verifications.count { it.parsedAdminStatus == AdminReviewStatus.PENDING }
    val flagged = verifications.count {
        it.parsedAdminStatus == AdminReviewStatus.REJECTED ||
            it.parsedAdminStatus == AdminReviewStatus.RESUBMIT_REQUIRED
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Verification Breakdown", style = MaterialTheme.typography.titleSmall)
                Text("${verifications.size} total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (approved > 0) Box(Modifier.weight(approved.toFloat() / total).fillMaxSize().background(FixivoTeal))
                if (pending > 0) Box(Modifier.weight(pending.toFloat() / total).fillMaxSize().background(FixivoAmber))
                if (flagged > 0) Box(Modifier.weight(flagged.toFloat() / total).fillMaxSize().background(FixivoCrimson))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Approved $approved", style = MaterialTheme.typography.labelSmall, color = FixivoTeal)
                Text("Pending $pending", style = MaterialTheme.typography.labelSmall, color = FixivoAmber)
                Text("Flagged $flagged", style = MaterialTheme.typography.labelSmall, color = FixivoCrimson)
            }
        }
    }
}

@Composable
private fun VerificationQueueCard(
    request: VerificationRequest,
    onClick: () -> Unit
) {
    val score = request.aiConfidenceScore?.roundToInt() ?: 0
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("admin_verify_card_${request.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    Text(request.applicantName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    AdminReviewPill(request.parsedAdminStatus)
                }
                Text(
                    "${request.parsedDocType.label} • ${request.applicantEmail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                request.parsedRecommendation?.let { rec ->
                    AiRecommendationPill(rec)
                }
            }
        }
    }
}

@Composable
private fun AdminAuditDetailScreen(
    request: VerificationRequest,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onDecision: (AdminReviewStatus, String) -> Unit
) {
    var notes by remember { mutableStateOf(request.adminNotes.orEmpty()) }
    val thumb = remember(request.thumbnailBase64) {
        ImageUtils.decodeBase64Thumbnail(request.thumbnailBase64)
    }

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
            Text("Credential Audit", style = MaterialTheme.typography.headlineMedium)
        }

        if (thumb != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().height(220.dp)
            ) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = "Submitted credential preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AiConfidenceGauge(score = request.aiConfidenceScore?.roundToInt() ?: 0, size = 80.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(request.applicantName, style = MaterialTheme.typography.titleLarge)
                        Text(request.applicantEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AdminReviewPill(request.parsedAdminStatus)
                            request.parsedRecommendation?.let { AiRecommendationPill(it) }
                        }
                    }
                }

                AuditFieldRow("Document Type", request.aiDocTypeDetected ?: request.parsedDocType.label)
                AuditFieldRow("Extracted Name", request.aiHolderName ?: "—")
                AuditFieldRow("Document #", request.aiDocumentNumber ?: "—")
                AuditFieldRow("Authority", request.aiIssuingAuthority ?: "—")
                AuditFieldRow("Expiry", request.aiExpiryDate ?: "—")
                AuditFieldRow("Legible", when (request.aiLegible) { true -> "Yes"; false -> "No"; null -> "—" })

                request.aiSummary?.let { summary ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(summary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }

                if (request.aiRiskFlags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AI Risk Flags", style = MaterialTheme.typography.labelLarge, color = FixivoAmber)
                        request.aiRiskFlags.forEach { flag ->
                            Text("• $flag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Admin reviewer notes") },
            placeholder = { Text("Add verification comments or resubmission instructions...") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onDecision(AdminReviewStatus.APPROVED, notes) },
                enabled = !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = FixivoTeal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp).testTag("admin_approve_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Approve")
            }
            OutlinedButton(
                onClick = { onDecision(AdminReviewStatus.RESUBMIT_REQUIRED, notes) },
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Resubmit")
            }
        }

        OutlinedButton(
            onClick = { onDecision(AdminReviewStatus.REJECTED, notes) },
            enabled = !isProcessing,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoCrimson),
            border = BorderStroke(1.dp, FixivoCrimson.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_reject_button")
        ) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reject Application")
        }
    }
}

@Composable
private fun AuditFieldRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AdminLiveOpsTab(
    bookings: List<RepairBooking>,
    users: List<UserProfile>
) {
    val activePins = remember(bookings, users) {
        buildList {
            bookings.forEach { b ->
                add(MapPinData(b.id, b.deviceModel, b.parsedStatus.label, b.customerLat, b.customerLng, isTechnician = false))
                if (b.techLat != null && b.techLng != null) {
                    add(MapPinData("${b.id}_tech", b.technicianName ?: "Tech", "ETA ${b.etaMinutes ?: 0}m", b.techLat, b.techLng, isTechnician = true))
                }
            }
            users.filter { it.online && it.lastLat != null && it.lastLng != null }.forEach { u ->
                add(MapPinData("u_${u.uid}", u.displayName, "Online Technician", u.lastLat!!, u.lastLng!!, isTechnician = true))
            }
        }
    }
    val anchor = activePins.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiveMapTracker(
                customerLat = anchor?.lat ?: 11.8745,
                customerLng = anchor?.lng ?: 75.3704,
                customerLabel = anchor?.title ?: "Fixivo Kannur Operations Hub",
                extraPins = activePins,
                height = 260.dp
            )
        }
        item {
            Text("All Repair Tickets (${bookings.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (bookings.isEmpty()) {
            item {
                EmptyIllustrationState(
                    title = "No repair tickets yet",
                    subtitle = "Customer bookings and live technician routes will appear here.",
                    showIllustration = false
                )
            }
        } else {
            items(bookings, key = { it.id }) { booking ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(booking.deviceModel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${booking.displayWorkCode} • ${booking.customerName} → ${booking.technicianName ?: "Unassigned"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                if (booking.billSubmitted) "Final ₹${booking.finalBillTotalInr}" else "Est. ₹${booking.estimatedPriceUsd.toInt()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = FixivoCharcoal
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BookingStatusPill(booking.parsedStatus)
                            PaymentStatusPill(booking.parsedPaymentStatus)
                        }
                    }
                }
            }
        }
    }
}
