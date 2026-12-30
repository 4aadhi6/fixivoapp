package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.ImageUtils
import com.example.core.UiState
import com.example.data.DeviceCategory
import com.example.data.UserProfile
import com.example.data.WorkerApplication
import com.example.data.WorkerApplicationStatus
import com.example.data.WorkerBankAccount
import com.example.data.parseCommaSeparatedSkills
import com.example.ui.components.AiConfidenceGauge
import com.example.ui.components.AiRecommendationPill
import com.example.ui.components.ErrorBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.FixivoAmber
import com.example.ui.theme.FixivoAmberContainer
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoIndigo
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkerRegistrationTab(
    profile: UserProfile,
    applicationState: UiState<WorkerApplication?>,
    bankAccount: WorkerBankAccount?,
    submitStatus: UiState<String>,
    onSubmit: (
        fullName: String,
        contactNumber: String,
        email: String,
        address: String,
        yearsExperience: Int,
        category: DeviceCategory,
        skills: List<String>,
        profilePhotoUri: Uri?,
        idProofUri: Uri?,
        addressProofUri: Uri?,
        certProofUri: Uri?,
        bankHolder: String,
        bankAccount: String,
        bankIfsc: String,
        bankName: String,
        existing: WorkerApplication?
    ) -> Unit,
    onResetSubmitStatus: () -> Unit
) {
    when (applicationState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FixivoGoldRich)
            }
        }
        is UiState.Error -> {
            Box(Modifier.padding(16.dp)) { ErrorBanner(applicationState.message) }
        }
        is UiState.Success -> {
            val existing = applicationState.data
            val canEdit = existing == null || existing.parsedStatus == WorkerApplicationStatus.CORRECTION_REQUIRED

            if (!canEdit && existing != null) {
                WorkerApplicationStatusView(app = existing)
            } else {
                WorkerRegistrationForm(
                    profile = profile,
                    existing = existing,
                    existingBank = bankAccount,
                    submitStatus = submitStatus,
                    onSubmit = onSubmit,
                    onResetSubmitStatus = onResetSubmitStatus
                )
            }
        }
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerApplicationStatusView(app: WorkerApplication) {
    val photoBitmap = remember(app.profilePhotoBase64) { ImageUtils.decodeBase64Thumbnail(app.profilePhotoBase64) }
    val statusColors = when (app.parsedStatus) {
        WorkerApplicationStatus.APPROVED -> FixivoTealContainer to FixivoTeal
        WorkerApplicationStatus.REJECTED, WorkerApplicationStatus.SUSPENDED -> Color(0xFFFEE2E2) to FixivoCrimson
        else -> FixivoGoldContainer to FixivoOnGoldContainer
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = if (app.parsedStatus == WorkerApplicationStatus.APPROVED) Color(0xFFF0FDFA) else FixivoGoldSoft),
                border = BorderStroke(1.5.dp, if (app.parsedStatus == WorkerApplicationStatus.APPROVED) FixivoTeal else FixivoGold)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap.asImageBitmap(),
                                contentDescription = app.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(60.dp).clip(CircleShape).background(FixivoCharcoal),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (app.parsedStatus == WorkerApplicationStatus.APPROVED) Icons.Filled.VerifiedUser else Icons.Filled.HourglassTop,
                                    contentDescription = null,
                                    tint = FixivoGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(app.fullName, style = MaterialTheme.typography.titleLarge, color = FixivoCharcoal, fontWeight = FontWeight.Black)
                            Text("App ID: ${app.applicationId}", style = MaterialTheme.typography.labelMedium, color = FixivoGoldDark, fontWeight = FontWeight.Bold)
                            StatusPill(app.parsedStatus.label, statusColors.first, statusColors.second)
                        }
                    }

                    Text(
                        text = when (app.parsedStatus) {
                            WorkerApplicationStatus.APPROVED -> "Your profile is manually verified and active. You can accept bookings and issue digital invoices."
                            WorkerApplicationStatus.REJECTED -> "Application rejected: ${app.rejectionReason ?: app.adminNotes ?: "Contact support for details."}"
                            WorkerApplicationStatus.SUSPENDED -> "Account suspended by admin. You cannot receive new bookings."
                            else -> "One-time submission locked to prevent duplicate entries. Our team reviews every application manually."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FixivoCharcoal
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SlateMutedLight, modifier = Modifier.size(16.dp))
                        Text(
                            "Payout Bank linked: ••••${app.bankLast4.ifBlank { "XXXX" }} (encrypted & admin-only)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedLight
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Registered Profile & Skills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ProfileDetailLine("Category", app.parsedCategory.label)
                    ProfileDetailLine("Experience", "${app.yearsExperience} years")
                    ProfileDetailLine("Phone", app.contactNumber)
                    ProfileDetailLine("Email", app.email)
                    ProfileDetailLine("Address", app.address)
                    ProfileDetailLine("Submissions", "#${app.submissionCount}")

                    if (app.skills.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            app.skills.forEach { skill ->
                                Surface(shape = RoundedCornerShape(999.dp), color = FixivoGoldContainer) {
                                    Text(
                                        text = skill,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FixivoOnGoldContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (app.aiOverallMatchScore != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, FixivoIndigo.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            AiConfidenceGauge(score = app.aiOverallMatchScore.toInt(), size = 68.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("AI Pre-Check Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                app.parsedRecommendation?.let { AiRecommendationPill(it) }
                                Text(
                                    "Advisory assistance only — final approval is manual.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMutedLight
                                )
                            }
                        }
                        app.aiSummary?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FixivoCharcoal) }
                    }
                }
            }
        }

        if (app.history.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FAFB)),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Submission & Review History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        app.history.reversed().forEach { entry ->
                            Text("• $entry", style = MaterialTheme.typography.bodySmall, color = SlateMutedLight)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerRegistrationForm(
    profile: UserProfile,
    existing: WorkerApplication?,
    existingBank: WorkerBankAccount?,
    submitStatus: UiState<String>,
    onSubmit: (
        String, String, String, String, Int, DeviceCategory, List<String>,
        Uri?, Uri?, Uri?, Uri?, String, String, String, String, WorkerApplication?
    ) -> Unit,
    onResetSubmitStatus: () -> Unit
) {
    val isCorrection = existing?.parsedStatus == WorkerApplicationStatus.CORRECTION_REQUIRED

    var fullName by remember(existing) { mutableStateOf(existing?.fullName ?: profile.displayName) }
    var contactNumber by remember(existing) { mutableStateOf(existing?.contactNumber.orEmpty()) }
    var email by remember(existing) { mutableStateOf(existing?.email ?: profile.email) }
    var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
    var yearsText by remember(existing) { mutableStateOf(existing?.yearsExperience?.toString() ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.parsedCategory ?: DeviceCategory.ELECTRICAL) }
    var skillsText by remember(existing) {
        mutableStateOf(existing?.skills?.joinToString(", ") ?: profile.specialty.orEmpty())
    }

    var bankHolder by remember(existingBank) { mutableStateOf(existingBank?.accountHolderName ?: fullName) }
    var bankAccount by remember(existingBank) { mutableStateOf(existingBank?.accountNumber.orEmpty()) }
    var bankIfsc by remember(existingBank) { mutableStateOf(existingBank?.ifscCode.orEmpty()) }
    var bankName by remember(existingBank) { mutableStateOf(existingBank?.bankName.orEmpty()) }

    var profilePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var idProofUri by remember { mutableStateOf<Uri?>(null) }
    var addressProofUri by remember { mutableStateOf<Uri?>(null) }
    var certProofUri by remember { mutableStateOf<Uri?>(null) }

    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) profilePhotoUri = it }
    val idPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) idProofUri = it }
    val addrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) addressProofUri = it }
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) certProofUri = it }

    val parsedSkills = remember(skillsText) { parseCommaSeparatedSkills(skillsText) }
    val isBusy = submitStatus is UiState.Streaming || submitStatus is UiState.Loading

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isCorrection) "Update Requested Corrections" else "Worker Registration",
                    style = MaterialTheme.typography.headlineMedium,
                    color = FixivoCharcoal,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "One-time submission for AI document matching and manual Fixivo admin approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )
            }
        }

        if (isCorrection && !existing?.requestedCorrections.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FixivoAmberContainer,
                    border = BorderStroke(1.dp, FixivoAmber.copy(alpha = 0.5f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = FixivoAmber)
                        Column {
                            Text("Admin Requested Corrections", style = MaterialTheme.typography.labelLarge, color = FixivoAmber, fontWeight = FontWeight.Bold)
                            Text(existing!!.requestedCorrections!!, style = MaterialTheme.typography.bodySmall, color = FixivoCharcoal)
                        }
                    }
                }
            }
        }

        // Section 1: Basic Info
        item {
            FormSectionCard(title = "1. Basic Information", icon = Icons.Filled.Person) {
                OutlinedButton(
                    onClick = { profilePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (profilePhotoUri != null) "Profile Photo Selected" else "Upload Profile Photo (Optional)")
                }

                OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("worker_name_input"))
                OutlinedTextField(contactNumber, { contactNumber = it }, label = { Text("Contact Number *") }, placeholder = { Text("9876543210") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(address, { address = it }, label = { Text("Address *") }, minLines = 2, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(yearsText, { yearsText = it.filter(Char::isDigit).take(2) }, label = { Text("Years of Experience *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                Text("Service Category *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DeviceCategory.primaryServices) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }

                OutlinedTextField(
                    value = skillsText,
                    onValueChange = { skillsText = it },
                    label = { Text("Skills (comma-separated) *") },
                    placeholder = { Text("Electrical Wiring, Fan Repair, Installation") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("worker_skills_input")
                )

                if (parsedSkills.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        parsedSkills.forEach { skill ->
                            Surface(shape = RoundedCornerShape(999.dp), color = FixivoGoldContainer) {
                                Text(skill, style = MaterialTheme.typography.labelSmall, color = FixivoOnGoldContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Verification Documents
        item {
            FormSectionCard(title = "2. Verification Documents", icon = Icons.Filled.Badge) {
                DocumentUploadSlot(
                    label = "Identity Proof * (Aadhaar / DL / Passport)",
                    uri = idProofUri,
                    alreadyUploaded = !existing?.idProofBase64.isNullOrBlank(),
                    onPick = { idPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
                DocumentUploadSlot(
                    label = "Address Proof (Utility bill / Voter ID)",
                    uri = addressProofUri,
                    alreadyUploaded = !existing?.addressProofBase64.isNullOrBlank(),
                    onPick = { addrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
                DocumentUploadSlot(
                    label = "Skill Certificate / Experience Proof (Optional)",
                    uri = certProofUri,
                    alreadyUploaded = !existing?.certProofBase64.isNullOrBlank(),
                    onPick = { certPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                )
            }
        }

        // Section 3: Private Bank Account Details
        item {
            FormSectionCard(title = "3. Bank Account Details (Admin-Only)", icon = Icons.Filled.AccountBalance) {
                Text(
                    "Stored privately in a restricted bank collection for payout processing. Never shown to customers.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMutedLight
                )
                OutlinedTextField(bankHolder, { bankHolder = it }, label = { Text("Account Holder Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bankAccount, { bankAccount = it.filter(Char::isDigit).take(18) }, label = { Text("Bank Account Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bankIfsc, { bankIfsc = it.uppercase().take(11) }, label = { Text("IFSC Code *") }, placeholder = { Text("SBIN0001234") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bankName, { bankName = it }, label = { Text("Bank Name *") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            AnimatedVisibility(visible = submitStatus is UiState.Streaming) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = FixivoGoldDark)
                    Text((submitStatus as? UiState.Streaming)?.message.orEmpty(), style = MaterialTheme.typography.labelMedium, color = FixivoCharcoal)
                }
            }
            if (submitStatus is UiState.Error) {
                ErrorBanner(message = submitStatus.message, onDismiss = onResetSubmitStatus)
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    onSubmit(
                        fullName, contactNumber, email, address, yearsText.toIntOrNull() ?: 0,
                        category, parsedSkills, profilePhotoUri, idProofUri, addressProofUri, certProofUri,
                        bankHolder, bankAccount, bankIfsc, bankName, existing
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = FixivoCharcoal, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("submit_worker_application_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = FixivoGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FixivoGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isCorrection) "Resubmit Corrected Application" else "Submit Worker Application", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = FixivoCharcoal, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = Color(0xFFF3F4F6))
            content()
        }
    }
}

@Composable
private fun DocumentUploadSlot(
    label: String,
    uri: Uri?,
    alreadyUploaded: Boolean,
    onPick: () -> Unit
) {
    Surface(
        onClick = onPick,
        shape = RoundedCornerShape(14.dp),
        color = if (uri != null || alreadyUploaded) FixivoTealContainer.copy(alpha = 0.35f) else Color(0xFFF9FAFB),
        border = BorderStroke(1.dp, if (uri != null || alreadyUploaded) FixivoTeal else Color(0xFFD1D5DB)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uri != null) {
                AsyncImage(
                    model = uri,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(
                    if (alreadyUploaded) Icons.Filled.CheckCircle else Icons.Filled.CloudUpload,
                    contentDescription = null,
                    tint = if (alreadyUploaded) FixivoTeal else FixivoGoldDark,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = FixivoCharcoal, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        uri != null -> "New photo ready — tap to replace"
                        alreadyUploaded -> "Previously uploaded — tap to replace"
                        else -> "Tap to select image from gallery"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMutedLight
                )
            }
        }
    }
}

@Composable
private fun ProfileDetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SlateMutedLight)
        Text(value, style = MaterialTheme.typography.bodySmall, color = FixivoCharcoal, fontWeight = FontWeight.SemiBold)
    }
}
