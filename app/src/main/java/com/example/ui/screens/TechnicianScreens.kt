package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.ImageUtils
import com.example.core.LocationHelper
import com.example.core.UiState
import com.example.data.AiVerificationResult
import com.example.data.BookingStatus
import com.example.data.DocumentType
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
import com.example.ui.components.LiveMapTracker
import com.example.ui.components.RepairStageStepper
import com.example.ui.components.VerificationStatusPill
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoAmberContainer
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoTeal
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.data.PaymentMethod
import com.example.viewmodel.TechnicianViewModel
import com.example.viewmodel.WorkerWorkflowViewModel
import kotlinx.coroutines.launch

@Composable
fun TechnicianPortalScreen(
    profile: UserProfile,
    viewModel: TechnicianViewModel,
    workerWorkflowVm: WorkerWorkflowViewModel,
    onMessageShown: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openJobsState by viewModel.openJobsState.collectAsStateWithLifecycle()
    val myJobsState by viewModel.myJobsState.collectAsStateWithLifecycle()
    val activeBroadcastId by viewModel.activeBroadcastBookingId.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val workerAppState by workerWorkflowVm.applicationState.collectAsStateWithLifecycle()
    val workerBank by workerWorkflowVm.bankState.collectAsStateWithLifecycle()
    val workerSubmitStatus by workerWorkflowVm.submitStatus.collectAsStateWithLifecycle()
    val wfExpertsState by workerWorkflowVm.expertsState.collectAsStateWithLifecycle()
    val wfReviewsState by workerWorkflowVm.reviewsState.collectAsStateWithLifecycle()
    val workerActionMessage by workerWorkflowVm.actionMessage.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(message) {
        message?.let {
            onMessageShown(it)
            viewModel.clearMessage()
        }
    }
    androidx.compose.runtime.LaunchedEffect(workerActionMessage) {
        workerActionMessage?.let {
            onMessageShown(it)
            workerWorkflowVm.clearMessage()
        }
    }

    var tabIndex by remember {
        mutableIntStateOf(if (profile.parsedVerificationStatus == VerificationStatus.APPROVED) 0 else 1)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header strip with verification badge & online toggle
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Expert Console",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    VerificationStatusPill(profile.parsedVerificationStatus)
                }
                if (profile.parsedVerificationStatus == VerificationStatus.APPROVED) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (profile.online) "Online" else "Offline",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (profile.online) FixivoTeal else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = profile.online,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    val loc = if (checked && hasLocationPerm(context)) {
                                        LocationHelper.getCurrentLocation(context)
                                    } else null
                                    viewModel.toggleOnline(checked, loc)
                                }
                            },
                            modifier = Modifier.testTag("tech_online_switch")
                        )
                    }
                }
            }
        }

        TabRow(
            selectedTabIndex = tabIndex,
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
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text("Jobs", maxLines = 1) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text("Profile & KYC", maxLines = 1) },
                modifier = Modifier.testTag("tech_tab_kyc")
            )
            Tab(
                selected = tabIndex == 2,
                onClick = { tabIndex = 2 },
                text = { Text("Rankings", maxLines = 1) },
                modifier = Modifier.testTag("tech_tab_rankings")
            )
        }

        when (tabIndex) {
            0 -> TechnicianJobsTab(
                profile = profile,
                openJobsState = openJobsState,
                myJobsState = myJobsState,
                activeBroadcastId = activeBroadcastId,
                onAcceptJob = { booking ->
                    scope.launch {
                        val loc = if (hasLocationPerm(context)) LocationHelper.getCurrentLocation(context) else null
                        viewModel.acceptJob(booking, profile.displayName, loc)
                    }
                },
                onAdvanceStage = { booking, next ->
                    scope.launch {
                        val loc = if (hasLocationPerm(context)) LocationHelper.getCurrentLocation(context) else null
                        viewModel.advanceStage(booking, next, loc)
                    }
                },
                onRequestCustomerOtp = { booking ->
                    workerWorkflowVm.requestCustomerCompletion(booking)
                },
                onSubmitBill = { booking, serviceFee, additional, materials, discount, notes, method ->
                    workerWorkflowVm.submitFinalBill(booking, serviceFee, additional, materials, discount, notes, method)
                },
                onRecordCollection = { booking, method, amountInr, ref, proofUri, notes ->
                    workerWorkflowVm.recordCollection(context, booking, method, amountInr, ref, proofUri, notes)
                },
                onToggleBroadcast = { booking, enable ->
                    if (enable) {
                        if (hasLocationPerm(context)) {
                            viewModel.startLocationBroadcast(context, booking)
                        } else {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                            onMessageShown("Grant location permission, then tap Share Live GPS again.")
                        }
                    } else {
                        viewModel.stopLocationBroadcast()
                    }
                },
                onGoToVerification = { tabIndex = 1 }
            )
            1 -> WorkerRegistrationTab(
                profile = profile,
                applicationState = workerAppState,
                bankAccount = workerBank,
                submitStatus = workerSubmitStatus,
                onSubmit = { fullName, contactNumber, email, address, yearsExperience, category, skills,
                             profilePhotoUri, idProofUri, addressProofUri, certProofUri,
                             bankHolder, bankAcct, bankIfsc, bankName, existing ->
                    workerWorkflowVm.submitApplication(
                        context = context,
                        fullName = fullName,
                        contactNumber = contactNumber,
                        email = email,
                        address = address,
                        yearsExperience = yearsExperience,
                        category = category,
                        skills = skills,
                        profilePhotoUri = profilePhotoUri,
                        idProofUri = idProofUri,
                        addressProofUri = addressProofUri,
                        certProofUri = certProofUri,
                        bankHolderName = bankHolder,
                        bankAccountNumber = bankAcct,
                        bankIfscCode = bankIfsc,
                        bankName = bankName,
                        existing = existing
                    )
                },
                onResetSubmitStatus = { workerWorkflowVm.resetSubmitStatus() }
            )
            else -> WorkerLeaderboardTab(
                expertsState = wfExpertsState,
                reviewsState = wfReviewsState,
                highlightWorkerUid = profile.uid,
                title = "Expert Rankings"
            )
        }
    }
}

@Composable
private fun TechnicianJobsTab(
    profile: UserProfile,
    openJobsState: UiState<List<RepairBooking>>,
    myJobsState: UiState<List<RepairBooking>>,
    activeBroadcastId: String?,
    onAcceptJob: (RepairBooking) -> Unit,
    onAdvanceStage: (RepairBooking, BookingStatus) -> Unit,
    onRequestCustomerOtp: (RepairBooking) -> Unit,
    onSubmitBill: (RepairBooking, Int, Int, Int, Int, String, PaymentMethod) -> Unit,
    onRecordCollection: (RepairBooking, PaymentMethod, Int, String?, Uri?, String?) -> Unit,
    onToggleBroadcast: (RepairBooking, Boolean) -> Unit,
    onGoToVerification: () -> Unit
) {
    val isApproved = profile.parsedVerificationStatus == VerificationStatus.APPROVED
    val myJobs = (myJobsState as? UiState.Success)?.data.orEmpty()
    val activeMyJobs = myJobs.filterNot { it.isTerminal }
    val openJobs = (openJobsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!isApproved) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = FixivoAmberContainer,
                    border = BorderStroke(1.dp, FixivoAmber.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = FixivoAmber)
                            Text("Verification Required", style = MaterialTheme.typography.titleSmall, color = FixivoAmber)
                        }
                        Text(
                            text = "Complete AI document verification and await admin approval before claiming repair tickets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(onClick = onGoToVerification) {
                            Text("Open AI Verification")
                        }
                    }
                }
            }
        }

        if (activeMyJobs.isNotEmpty()) {
            item {
                Text("My Active Repairs", style = MaterialTheme.typography.titleLarge)
            }
            items(activeMyJobs, key = { it.id }) { job ->
                val isBroadcasting = activeBroadcastId == job.id
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, FixivoGoldRich.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(job.deviceModel, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${job.customerName} • ${job.addressLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BookingStatusPill(job.parsedStatus)
                        }

                        RepairStageStepper(currentStatus = job.parsedStatus)

                        LiveMapTracker(
                            customerLat = job.customerLat,
                            customerLng = job.customerLng,
                            customerLabel = job.addressLabel,
                            techLat = job.techLat,
                            techLng = job.techLng,
                            techLabel = profile.displayName,
                            etaMinutes = job.etaMinutes,
                            height = 190.dp
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onToggleBroadcast(job, !isBroadcasting) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = if (isBroadcasting) {
                                    ButtonDefaults.outlinedButtonColors(contentColor = FixivoTeal)
                                } else {
                                    ButtonDefaults.outlinedButtonColors()
                                }
                            ) {
                                Icon(
                                    imageVector = if (isBroadcasting) Icons.Filled.GpsFixed else Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBroadcasting) "GPS Live" else "Share GPS", maxLines = 1)
                            }

                            val nextStage = job.parsedStatus.nextTechnicianStage()
                            val blockedByOtp = nextStage == BookingStatus.COMPLETED && !job.customerConfirmedCompletion
                            if (nextStage != null && !blockedByOtp) {
                                Button(
                                    onClick = { onAdvanceStage(job, nextStage) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Mark ${nextStage.label}", maxLines = 1)
                                }
                            } else if (blockedByOtp) {
                                OutlinedButton(
                                    onClick = { onRequestCustomerOtp(job) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Await OTP", maxLines = 1)
                                }
                            }
                        }

                        WorkerWorkCodeAndBillingCard(
                            booking = job,
                            onRequestCustomerOtp = { onRequestCustomerOtp(job) },
                            onSubmitBill = { serviceFee, additional, materials, discount, notes, method ->
                                onSubmitBill(job, serviceFee, additional, materials, discount, notes, method)
                            },
                            onRecordCollection = { method, amountInr, ref, proofUri, notes ->
                                onRecordCollection(job, method, amountInr, ref, proofUri, notes)
                            }
                        )
                    }
                }
            }
        }

        item {
            Text("Open Dispatch Queue", style = MaterialTheme.typography.titleLarge)
        }

        when (openJobsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { ErrorBanner(openJobsState.message) }
            is UiState.Success -> {
                if (openJobs.isEmpty()) {
                    item {
                        EmptyIllustrationState(
                            title = "Queue is clear",
                            subtitle = "New customer repair requests appear here in real time.",
                            showIllustration = false
                        )
                    }
                } else {
                    items(openJobs, key = { it.id }) { booking ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(booking.deviceModel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Text(
                                        "₹${booking.estimatedPriceUsd.toInt()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FixivoTeal,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    booking.issueDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${booking.addressLabel} • ${booking.parsedUrgency.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { onAcceptJob(booking) },
                                    enabled = isApproved,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(if (isApproved) "Accept Dispatch" else "Verify Account to Accept")
                                }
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
private fun TechnicianVerificationTab(
    profile: UserProfile,
    verificationsState: UiState<List<VerificationRequest>>,
    aiScanState: UiState<AiVerificationResult>,
    onVerify: (Uri, DocumentType, String?) -> Unit,
    onResetScan: () -> Unit
) {
    var selectedDocType by remember { mutableStateOf(DocumentType.GOVERNMENT_ID) }
    var specialty by remember { mutableStateOf(profile.specialty.orEmpty()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            onResetScan()
        }
    }

    val history = (verificationsState as? UiState.Success)?.data.orEmpty()
    val scanBeamTransition = rememberInfiniteTransition(label = "aiBeam")
    val beamPos by scanBeamTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "beamPos"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = FixivoIndigo)
                        Column {
                            Text("AI Document Verification", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Upload your ID or repair certification for instant Gemini audit & admin approval.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DocumentType.entries.forEach { docType ->
                            FilterChip(
                                selected = selectedDocType == docType,
                                onClick = { selectedDocType = docType },
                                label = { Text(docType.label.split(" ").first(), maxLines = 1) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = specialty,
                        onValueChange = { specialty = it },
                        label = { Text("Primary specialty") },
                        placeholder = { Text("Electrical, Plumbing, CCTV, AC Repair, Electronics") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.5.dp, FixivoGoldRich.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .testTag("pick_document_surface")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (pickedUri != null) {
                                AsyncImage(
                                    model = pickedUri,
                                    contentDescription = "Selected verification document",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (aiScanState is UiState.Streaming || aiScanState is UiState.Loading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0x660F172A))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .align(Alignment.TopCenter)
                                                .padding(top = (beamPos * 180f).dp.coerceAtMost(180.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color.Transparent, FixivoTeal, Color.Transparent)
                                                    )
                                                )
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        tint = FixivoGoldRich,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Tap to choose ${selectedDocType.label}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = selectedDocType.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = aiScanState is UiState.Streaming) {
                        val statusMsg = (aiScanState as? UiState.Streaming)?.message.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = FixivoIndigo)
                            Text(statusMsg, style = MaterialTheme.typography.labelMedium, color = FixivoIndigo)
                        }
                    }

                    if (aiScanState is UiState.Error) {
                        ErrorBanner(message = aiScanState.message, onDismiss = onResetScan)
                    }

                    Button(
                        onClick = {
                            val uri = pickedUri ?: return@Button
                            onVerify(uri, selectedDocType, specialty)
                        },
                        enabled = pickedUri != null && aiScanState !is UiState.Streaming && aiScanState !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("run_ai_verify_button")
                    ) {
                        Text("Run AI Document Verification", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        if (aiScanState is UiState.Success) {
            item {
                val report = aiScanState.data
                AiReportResultCard(report = report)
            }
        }

        if (history.isNotEmpty()) {
            item { Text("Submission History", style = MaterialTheme.typography.titleLarge) }
            items(history, key = { it.id }) { req ->
                val thumbBitmap = remember(req.thumbnailBase64) {
                    ImageUtils.decodeBase64Thumbnail(req.thumbnailBase64)
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap.asImageBitmap(),
                                contentDescription = req.parsedDocType.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(req.parsedDocType.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                req.aiSummary ?: "Awaiting review",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AdminReviewPill(req.parsedAdminStatus)
                                req.aiConfidenceScore?.let { score ->
                                    Text(
                                        "${score.toInt()}% AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FixivoIndigo,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                            req.adminNotes?.takeIf { it.isNotBlank() }?.let { note ->
                                Text(
                                    "Admin note: $note",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiReportResultCard(report: AiVerificationResult) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, FixivoIndigo.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AiConfidenceGauge(score = report.confidenceScore, size = 84.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AI Verification Report", style = MaterialTheme.typography.titleMedium)
                    AiRecommendationPill(report.recommendation)
                    Text(
                        report.documentTypeDetected,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(report.summary, style = MaterialTheme.typography.bodyMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Holder: ${report.holderName}", style = MaterialTheme.typography.labelSmall)
                Text("Expires: ${report.expiryDate}", style = MaterialTheme.typography.labelSmall)
            }
            if (report.riskFlags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Risk Flags", style = MaterialTheme.typography.labelMedium, color = FixivoAmber)
                    report.riskFlags.forEach { flag ->
                        Text("• $flag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun hasLocationPerm(context: android.content.Context): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
}
