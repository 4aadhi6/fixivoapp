package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocationHelper
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.DeviceCategory
import com.example.data.ExpertProfile
import com.example.data.RepairBooking
import com.example.data.RepairUrgency
import com.example.data.UserProfile
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.EmptyIllustrationState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FixivoBrandBadge
import com.example.ui.components.FixivoWordmark
import com.example.ui.components.LiveMapTracker
import com.example.ui.components.RepairStageStepper
import com.example.ui.components.VerifiedBadgeRow
import com.example.ui.components.deviceCategoryIcon
import com.example.ui.theme.FixivoCharcoal
import com.example.ui.theme.FixivoCrimson
import com.example.ui.theme.FixivoGold
import com.example.ui.theme.FixivoGoldContainer
import com.example.ui.theme.FixivoGoldDark
import com.example.ui.theme.FixivoGoldRich
import com.example.ui.theme.FixivoGoldSoft
import com.example.ui.theme.FixivoOnGoldContainer
import com.example.ui.theme.FixivoTeal
import com.example.ui.theme.FixivoTealContainer
import com.example.ui.theme.SlateMutedLight
import com.example.ui.theme.SlateSurfaceVariantLight
import com.example.data.BookingSecret
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentType
import com.example.data.WorkerReview
import com.example.viewmodel.CustomerViewModel
import com.example.viewmodel.CustomerWorkflowViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private sealed interface CustomerRoute {
    data object Hub : CustomerRoute
    data class Diagnose(val initialCategory: DeviceCategory) : CustomerRoute
    data class Book(
        val initialCategory: DeviceCategory,
        val initialIssue: String = "",
        val initialUrgency: RepairUrgency = RepairUrgency.EXPRESS
    ) : CustomerRoute
    data class Track(val bookingId: String) : CustomerRoute
}

@Composable
fun CustomerPortalScreen(
    profile: UserProfile,
    viewModel: CustomerViewModel,
    workflowVm: CustomerWorkflowViewModel,
    showBookingTrigger: Int,
    onMessageShown: (String) -> Unit
) {
    val context = LocalContext.current
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val expertsState by viewModel.expertsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val paymentsState by workflowVm.paymentsState.collectAsStateWithLifecycle()
    val wfExpertsState by workflowVm.expertsState.collectAsStateWithLifecycle()
    val wfReviewsState by workflowVm.reviewsState.collectAsStateWithLifecycle()
    val wfMessage by workflowVm.message.collectAsStateWithLifecycle()
    var route by remember { mutableStateOf<CustomerRoute>(CustomerRoute.Hub) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(message) {
        message?.let {
            onMessageShown(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(wfMessage) {
        wfMessage?.let {
            onMessageShown(it)
            workflowVm.clearMessage()
        }
    }

    var lastTrigger by remember { mutableIntStateOf(showBookingTrigger) }
    if (showBookingTrigger != lastTrigger) {
        lastTrigger = showBookingTrigger
        route = CustomerRoute.Diagnose(DeviceCategory.ELECTRICAL)
    }

    AnimatedContent(targetState = route, label = "customerRoute") { current ->
        when (current) {
            CustomerRoute.Hub -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.White,
                        contentColor = FixivoCharcoal,
                        indicator = { tabPositions ->
                            if (selectedTab < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    height = 3.dp,
                                    color = FixivoGold
                                )
                            }
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Home", maxLines = 1, fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier.testTag("customer_tab_services")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Experts", maxLines = 1, fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier.testTag("customer_tab_experts")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Rankings", maxLines = 1, fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium) },
                            modifier = Modifier.testTag("customer_tab_leaderboard")
                        )
                    }

                    when (selectedTab) {
                        0 -> CustomerWebStyleHomeContent(
                            profile = profile,
                            bookingsState = bookingsState,
                            expertsState = expertsState,
                            paymentsState = paymentsState,
                            onOpenDiagnosis = { cat -> route = CustomerRoute.Diagnose(cat) },
                            onEmergencyBook = {
                                route = CustomerRoute.Book(
                                    initialCategory = DeviceCategory.ELECTRICAL,
                                    initialIssue = "Urgent emergency service needed",
                                    initialUrgency = RepairUrgency.SAME_DAY
                                )
                            },
                            onBrowseExperts = { selectedTab = 1 },
                            onOpenTracking = { id -> route = CustomerRoute.Track(id) }
                        )
                        1 -> OurExpertsTab(
                            expertsState = expertsState,
                            onBookWithSkill = { cat -> route = CustomerRoute.Diagnose(cat) }
                        )
                        else -> WorkerLeaderboardTab(
                            expertsState = wfExpertsState,
                            reviewsState = wfReviewsState,
                            title = "Star Leaderboard"
                        )
                    }
                }
            }

            is CustomerRoute.Diagnose -> {
                BackHandler { route = CustomerRoute.Hub }
                SmartDiagnosisScreen(
                    initialCategory = current.initialCategory,
                    onBack = { route = CustomerRoute.Hub },
                    onProceedToBooking = { cat, issue, urgency ->
                        route = CustomerRoute.Book(cat, issue, urgency)
                    }
                )
            }

            is CustomerRoute.Book -> {
                BackHandler { route = CustomerRoute.Hub }
                BookingWizardScreen(
                    profile = profile,
                    initialCategory = current.initialCategory,
                    initialIssue = current.initialIssue,
                    initialUrgency = current.initialUrgency,
                    isSubmitting = isSubmitting,
                    onBack = { route = CustomerRoute.Hub },
                    onSubmit = { cat, model, issue, urgency, address, lat, lng ->
                        viewModel.submitBooking(
                            customerName = profile.displayName,
                            category = cat,
                            deviceModel = model,
                            issueDescription = issue,
                            urgency = urgency,
                            addressLabel = address,
                            lat = lat,
                            lng = lng,
                            onCreated = { createdId -> route = CustomerRoute.Track(createdId) }
                        )
                    }
                )
            }

            is CustomerRoute.Track -> {
                BackHandler { route = CustomerRoute.Hub }
                val booking = (bookingsState as? UiState.Success)?.data
                    ?.firstOrNull { it.id == current.bookingId }
                val secret by remember(current.bookingId) {
                    workflowVm.observeBookingOtp(current.bookingId)
                }.collectAsStateWithLifecycle(initialValue = null)
                val allPayments = (paymentsState as? UiState.Success)?.data.orEmpty()
                val bookingPayments = allPayments.filter { it.bookingId == current.bookingId }
                val existingReview = (wfReviewsState as? UiState.Success)?.data
                    ?.firstOrNull { it.bookingId == current.bookingId }
                BookingTrackingScreen(
                    booking = booking,
                    secret = secret,
                    bookingPayments = bookingPayments,
                    existingReview = existingReview,
                    onBack = { route = CustomerRoute.Hub },
                    onCancel = { target -> viewModel.cancelBooking(target) },
                    onConfirmOtp = { target, entered, expected ->
                        workflowVm.confirmCompletionOtp(target, entered, expected)
                    },
                    onLogAdvanceIntent = { target ->
                        workflowVm.recordAdvanceRazorpayIntent(target)
                    },
                    onConfirmCash = { pay ->
                        workflowVm.confirmCashPaid(pay)
                    },
                    onSubmitUpiProof = { target, existing, amount, utr, uri ->
                        workflowVm.submitUpiProof(context, target, existing, amount, utr, uri)
                    },
                    onSubmitReview = { target, rating, feedback ->
                        workflowVm.submitReview(target, rating, feedback)
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomerWebStyleHomeContent(
    profile: UserProfile,
    bookingsState: UiState<List<RepairBooking>>,
    expertsState: UiState<List<ExpertProfile>>,
    paymentsState: UiState<List<PaymentRecord>>,
    onOpenDiagnosis: (DeviceCategory) -> Unit,
    onEmergencyBook: () -> Unit,
    onBrowseExperts: () -> Unit,
    onOpenTracking: (String) -> Unit
) {
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val activeBookings = bookings.filterNot { it.isTerminal }
    val pastBookings = bookings.filter { it.isTerminal }
    val topExpert = (expertsState as? UiState.Success)?.data?.firstOrNull()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_fixivo_hero_clean_1798637384119)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. PURE WHITE + VIBRANT YELLOW HERO SECTION (mirrors fixivo.vercel.app LandingPage)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Serving Kannur 24/7 Yellow Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FixivoGoldSoft,
                    border = BorderStroke(1.dp, FixivoGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = FixivoGoldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Serving Kannur 24/7",
                            style = MaterialTheme.typography.labelLarge,
                            color = FixivoOnGoldContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Exact Web Stacked Headline: Emergency / Home Services (Yellow) / Anytime.
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = FixivoCharcoal, fontWeight = FontWeight.Black)) {
                            append("Emergency\n")
                        }
                        withStyle(SpanStyle(color = FixivoGoldRich, fontWeight = FontWeight.Black)) {
                            append("Home Services\n")
                        }
                        withStyle(SpanStyle(color = FixivoCharcoal, fontWeight = FontWeight.Black)) {
                            append("Anytime.")
                        }
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-1.2).sp
                    )
                )

                Text(
                    text = "Fixivo brings trusted home services with skilled professionals — made simple, made reliable.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SlateMutedLight,
                    fontWeight = FontWeight.Medium
                )

                // Dual Web CTAs: Book Now (Black) + Emergency Booking (Vibrant Yellow)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenDiagnosis(DeviceCategory.ELECTRICAL) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FixivoCharcoal,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("book_now_hero_cta")
                    ) {
                        Text("Book Now", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }

                    Button(
                        onClick = onEmergencyBook,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FixivoGold,
                            contentColor = FixivoCharcoal
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("emergency_booking_cta")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Emergency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Bright Editorial Hero Image Card with Floating Frosted White Trust Badges
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        shadowElevation = 6.dp,
                        border = BorderStroke(2.dp, FixivoGoldSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = R.drawable.img_fixivo_hero_clean_1798637384119,
                            contentDescription = "Fixivo home service professional",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                        )
                    }

                    // Top-Right Floating Badge: Verified Workers
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 5.dp,
                        border = BorderStroke(1.dp, Color(0xFFF3F4F6)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FixivoTealContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = FixivoTeal, modifier = Modifier.size(16.dp))
                            }
                            Column {
                                Text("Verified Pros", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FixivoCharcoal)
                                Text("AI ID Screened", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                            }
                        }
                    }

                    // Bottom-Left Floating Badge: 24/7 Availability
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 5.dp,
                        border = BorderStroke(1.dp, FixivoGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FixivoGoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = FixivoGoldDark, modifier = Modifier.size(16.dp))
                            }
                            Column {
                                Text("24/7 Dispatch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = FixivoCharcoal)
                                Text("Instant Response", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                            }
                        }
                    }
                }
            }
        }

        // 2. ACTIVE LIVE TRACKING (Shown immediately if customer has an open job)
        if (activeBookings.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FixivoGoldSoft)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Tracking",
                            style = MaterialTheme.typography.titleLarge,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.Black
                        )
                        Surface(shape = RoundedCornerShape(999.dp), color = FixivoGold) {
                            Text(
                                text = "${activeBookings.size} Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoCharcoal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    activeBookings.forEach { booking ->
                        BookingSummaryCard(
                            booking = booking,
                            highlighted = true,
                            onClick = { onOpenTracking(booking.id) }
                        )
                    }
                }
            }
        }

        // 3. OUR PREMIUM SERVICES SECTION (mirrors web #services band)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateSurfaceVariantLight)
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = FixivoCharcoal, fontWeight = FontWeight.Black)) {
                            append("Our ")
                        }
                        withStyle(SpanStyle(color = FixivoGoldRich, fontWeight = FontWeight.Black)) {
                            append("Premium ")
                        }
                        withStyle(SpanStyle(color = FixivoCharcoal, fontWeight = FontWeight.Black)) {
                            append("Services")
                        }
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Expert solutions handled by background-verified professionals in Kannur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedLight,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                // 2-Column Crisp White Service Grid
                val services = DeviceCategory.primaryServices
                services.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { category ->
                            WebServiceCard(
                                category = category,
                                onClick = { onOpenDiagnosis(category) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("category_${category.name.lowercase()}")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. VIBRANT YELLOW SPOTLIGHT BAND (mirrors web "bg-yellow-500" Top Expert section)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FixivoGold)
                    .padding(horizontal = 20.dp, vertical = 28.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FixivoGoldContainer
                        ) {
                            Text(
                                text = if (topExpert != null) "TOP VERIFIED EXPERT" else "VERIFIED NETWORK",
                                style = MaterialTheme.typography.labelSmall,
                                color = FixivoOnGoldContainer,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Box(contentAlignment = Alignment.BottomEnd) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(FixivoGoldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "Verified expert",
                                    tint = FixivoGoldDark,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FixivoGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = topExpert?.displayName ?: "Background-Verified Experts",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (topExpert != null) {
                                "${topExpert.specialty} • Rated ${String.format(Locale.US, "%.1f", topExpert.rating)} ★ • ${topExpert.experienceYears}+ years experience."
                            } else {
                                "Every Fixivo technician passes Gemini AI ID verification and manual admin approval before serving homes."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMutedLight,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TrustStatPill(label = "24/7", subtitle = "Available", modifier = Modifier.weight(1f))
                            TrustStatPill(label = "₹99", subtitle = "Advance Fee", modifier = Modifier.weight(1f))
                            TrustStatPill(label = "AI KYC", subtitle = "Verified", modifier = Modifier.weight(1f))
                        }

                        Button(
                            onClick = onBrowseExperts,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FixivoCharcoal,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("browse_all_experts_cta")
                        ) {
                            Text("Browse All Experts", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 5. BOOKINGS LOADING / ERROR / HISTORY
        when (bookingsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = FixivoGoldRich)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Box(modifier = Modifier.padding(20.dp)) {
                        ErrorBanner(message = bookingsState.message)
                    }
                }
            }

            is UiState.Success -> {
                if (pastBookings.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Service History",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = FixivoCharcoal
                            )
                            pastBookings.forEach { booking ->
                                BookingSummaryCard(
                                    booking = booking,
                                    highlighted = false,
                                    onClick = { onOpenTracking(booking.id) }
                                )
                            }
                        }
                    }
                }
            }

            else -> Unit
        }

        // 5b. PAYMENT HISTORY SECTION
        item {
            CustomerPaymentHistorySection(paymentsState = paymentsState)
        }

        // 6. CLEAN WHITE TRUST FOOTER STRIP (matches web footer branding)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FixivoBrandBadge(size = 38.dp)
                    FixivoWordmark(fontSize = 22.sp, primaryColor = FixivoCharcoal, goldColor = FixivoGoldRich)
                }
                Text(
                    text = "Kannur, Kerala, India • 24/7 Home Services",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )
                Text(
                    text = "© 2026 Fixivo – 24/7 SERVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMutedLight
                )
            }
        }
    }
}

@Composable
private fun WebServiceCard(
    category: DeviceCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FixivoGoldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = deviceCategoryIcon(category),
                        contentDescription = category.label,
                        tint = FixivoGoldDark,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = FixivoGoldSoft) {
                    Text(
                        text = "₹${category.baseEstimateInr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FixivoOnGoldContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = FixivoCharcoal,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "24/7 rapid response",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "GET STARTED",
                    style = MaterialTheme.typography.labelSmall,
                    color = FixivoGoldDark,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = FixivoGoldDark,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun TrustStatPill(label: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SlateSurfaceVariantLight,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = FixivoCharcoal,
                fontWeight = FontWeight.Black
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMutedLight,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BookingSummaryCard(
    booking: RepairBooking,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("booking_card_${booking.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (highlighted) FixivoGold else Color(0xFFE5E7EB)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FixivoGoldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = deviceCategoryIcon(booking.parsedCategory),
                            contentDescription = null,
                            tint = FixivoGoldDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.deviceModel,
                            style = MaterialTheme.typography.titleMedium,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${booking.displayWorkCode} • ${booking.parsedUrgency.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedLight
                        )
                    }
                }
                BookingStatusPill(booking.parsedStatus)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = booking.issueDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMutedLight,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (highlighted) {
                Spacer(Modifier.height(12.dp))
                RepairStageStepper(currentStatus = booking.parsedStatus)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SlateMutedLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = booking.addressLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = String.format(Locale.US, "₹%.0f", booking.estimatedPriceUsd),
                    style = MaterialTheme.typography.titleSmall,
                    color = FixivoCharcoal,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun BookingWizardScreen(
    profile: UserProfile,
    initialCategory: DeviceCategory,
    initialIssue: String,
    initialUrgency: RepairUrgency,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmit: (DeviceCategory, String, String, RepairUrgency, String, Double, Double) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var category by remember { mutableStateOf(initialCategory) }
    var deviceModel by remember {
        mutableStateOf(
            if (initialCategory.isPrimaryHomeService) "${initialCategory.label} Service" else ""
        )
    }
    var issue by remember { mutableStateOf(initialIssue) }
    var urgency by remember { mutableStateOf(initialUrgency) }
    var address by remember { mutableStateOf("") }
    var lat by remember { mutableDoubleStateOf(11.8745) }
    var lng by remember { mutableDoubleStateOf(75.3704) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            scope.launch {
                gpsStatus = "Fetching GPS..."
                val point = LocationHelper.getCurrentLocation(context)
                if (point != null) {
                    lat = point.latitude
                    lng = point.longitude
                    gpsStatus = String.format(Locale.US, "Pinned: %.4f, %.4f", lat, lng)
                    if (address.isBlank()) {
                        address = "Current GPS Location"
                    }
                } else {
                    gpsStatus = "GPS unavailable — enter address manually."
                }
            }
        } else {
            gpsStatus = "Location denied — enter address manually."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (urgency == RepairUrgency.SAME_DAY) "Emergency Booking" else "Confirm Booking",
                style = MaterialTheme.typography.headlineMedium,
                color = FixivoCharcoal
            )
        }

        Text("Service Category", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DeviceCategory.entries) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = {
                        category = cat
                        if (deviceModel.endsWith("Service") || deviceModel.isBlank()) {
                            deviceModel = "${cat.label} Service"
                        }
                    },
                    label = { Text(cat.label) }
                )
            }
        }

        OutlinedTextField(
            value = deviceModel,
            onValueChange = { deviceModel = it },
            label = { Text("Service / appliance / device") },
            placeholder = { Text("e.g., Main MCB Panel, Split AC 1.5T, iPhone 16") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_model_input")
        )

        OutlinedTextField(
            value = issue,
            onValueChange = { issue = it },
            label = { Text("Describe the issue") },
            placeholder = { Text("Power cut, water leak, CCTV setup, cracked screen...") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_issue_input")
        )

        Text("Dispatch Speed", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RepairUrgency.entries.forEach { option ->
                val selected = urgency == option
                Surface(
                    onClick = { urgency = option },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        selected && option == RepairUrgency.SAME_DAY -> FixivoGold
                        selected -> FixivoGoldContainer
                        else -> Color.White
                    },
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) FixivoGoldRich else Color(0xFFE5E7EB)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = FixivoCharcoal,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            option.etaWindow,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedLight
                        )
                        Text(
                            if (option.surchargeInr == 0) "Included" else "+₹${option.surchargeInr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FixivoOnGoldContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Service address") },
            placeholder = { Text("House, landmark, area (e.g., Thana, Kannur)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("booking_address_input")
        )

        OutlinedButton(
            onClick = {
                val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasFine) {
                    scope.launch {
                        gpsStatus = "Fetching GPS..."
                        val point = LocationHelper.getCurrentLocation(context)
                        if (point != null) {
                            lat = point.latitude
                            lng = point.longitude
                            gpsStatus = String.format(Locale.US, "Pinned: %.4f, %.4f", lat, lng)
                            if (address.isBlank()) address = "Current GPS Location"
                        } else {
                            gpsStatus = "GPS signal unavailable."
                        }
                    }
                } else {
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(gpsStatus ?: "Use My Live GPS Location", color = FixivoCharcoal)
        }

        LiveMapTracker(
            customerLat = lat,
            customerLng = lng,
            customerLabel = address.ifBlank { profile.displayName },
            height = 180.dp
        )

        FixivoInvoiceCard(
            category = category,
            urgency = urgency,
            ticketCode = null
        )

        Button(
            onClick = { onSubmit(category, deviceModel, issue, urgency, address, lat, lng) },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (urgency == RepairUrgency.SAME_DAY) FixivoGold else FixivoCharcoal,
                contentColor = if (urgency == RepairUrgency.SAME_DAY) FixivoCharcoal else Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_booking_button")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = if (urgency == RepairUrgency.SAME_DAY) FixivoCharcoal else Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    if (urgency == RepairUrgency.SAME_DAY) "Dispatch Emergency Expert" else "Confirm Service Request",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BookingTrackingScreen(
    booking: RepairBooking?,
    secret: BookingSecret?,
    bookingPayments: List<PaymentRecord>,
    existingReview: WorkerReview?,
    onBack: () -> Unit,
    onCancel: (RepairBooking) -> Unit,
    onConfirmOtp: (RepairBooking, String, String) -> Unit,
    onLogAdvanceIntent: (RepairBooking) -> Unit,
    onConfirmCash: (PaymentRecord) -> Unit,
    onSubmitUpiProof: (RepairBooking, PaymentRecord?, Int, String, android.net.Uri?) -> Unit,
    onSubmitReview: (RepairBooking, Int, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Live Service Tracker",
                style = MaterialTheme.typography.headlineMedium,
                color = FixivoCharcoal
            )
        }

        if (booking == null) {
            EmptyIllustrationState(
                title = "Loading service status...",
                subtitle = "Connecting to real-time updates.",
                showIllustration = false
            )
            return@Column
        }

        LiveMapTracker(
            customerLat = booking.customerLat,
            customerLng = booking.customerLng,
            customerLabel = booking.addressLabel,
            techLat = booking.techLat,
            techLng = booking.techLng,
            techLabel = booking.technicianName ?: "Fixivo Expert",
            etaMinutes = booking.etaMinutes,
            height = 270.dp
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(booking.deviceModel, style = MaterialTheme.typography.titleLarge, color = FixivoCharcoal)
                        Text(
                            "${booking.displayWorkCode} • ${booking.parsedUrgency.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FixivoGoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BookingStatusPill(booking.parsedStatus)
                }

                RepairStageStepper(currentStatus = booking.parsedStatus)

                booking.statusNote?.takeIf { it.isNotBlank() }?.let { note ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FixivoGoldSoft
                    ) {
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = FixivoOnGoldContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (booking.technicianName != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Assigned Expert", style = MaterialTheme.typography.labelSmall, color = SlateMutedLight)
                            Text(booking.technicianName, style = MaterialTheme.typography.titleSmall, color = FixivoCharcoal)
                        }
                        VerifiedBadgeRow(label = "AI Verified")
                    }
                } else if (booking.parsedStatus == BookingStatus.REQUESTED) {
                    Text(
                        "Broadcasting to nearby AI-verified Fixivo experts...",
                        style = MaterialTheme.typography.bodySmall,
                        color = FixivoGoldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Issue: ${booking.issueDescription}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMutedLight
                )

                Text(
                    text = "Address: ${booking.addressLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedLight
                )
            }
        }

        CustomerWorkCodeAndOtpCard(
            booking = booking,
            secret = secret,
            onConfirmOtp = { entered, expected -> onConfirmOtp(booking, entered, expected) }
        )

        val existingAdvance = bookingPayments.firstOrNull {
            it.parsedType == PaymentType.ADVANCE_RAZORPAY
        }
        CustomerAdvancePaymentCard(
            booking = booking,
            existingAdvancePayment = existingAdvance,
            onLogAdvanceIntent = { onLogAdvanceIntent(booking) }
        )

        CustomerFinalInvoiceAndSettlementCard(
            booking = booking,
            bookingPayments = bookingPayments,
            onConfirmCash = onConfirmCash,
            onSubmitUpiProof = { existing, amount, utr, uri ->
                onSubmitUpiProof(booking, existing, amount, utr, uri)
            }
        )

        CustomerReviewCard(
            booking = booking,
            existingReview = existingReview,
            onSubmitReview = { rating, feedback ->
                onSubmitReview(booking, rating, feedback)
            }
        )

        if (!booking.isTerminal) {
            OutlinedButton(
                onClick = { onCancel(booking) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = FixivoCrimson),
                border = BorderStroke(1.dp, FixivoCrimson.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cancel_booking_button")
            ) {
                Text("Cancel Service Request")
            }
        }
    }
}
