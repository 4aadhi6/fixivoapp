package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.util.Calendar

const val ADMIN_BOOTSTRAP_EMAIL = "adithyanr350@gmail.com"
const val FIXIVO_ADVANCE_FEE_INR = 99

private val EMAIL_ADDRESS_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")
private val PHONE_NUMBER_REGEX = Regex("^\\+?[0-9]{10,13}$")
private val IFSC_CODE_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
private val BANK_ACCOUNT_REGEX = Regex("^[0-9]{9,18}$")
private val secureRandom = SecureRandom()

fun isValidEmailAddress(raw: String): Boolean {
    val normalized = raw.trim().lowercase()
    return normalized.length in 5..120 && EMAIL_ADDRESS_REGEX.matches(normalized)
}

fun isValidPhoneNumber(raw: String): Boolean {
    val cleaned = raw.replace(Regex("[\\s\\-()]"), "")
    return PHONE_NUMBER_REGEX.matches(cleaned)
}

fun isValidIfscCode(raw: String): Boolean =
    IFSC_CODE_REGEX.matches(raw.trim().uppercase())

fun isValidBankAccountNumber(raw: String): Boolean =
    BANK_ACCOUNT_REGEX.matches(raw.replace(Regex("\\s"), ""))

fun parseCommaSeparatedSkills(raw: String): List<String> =
    raw.split(",")
        .map { it.trim().replace(Regex("\\s+"), " ").take(48) }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(16)

fun generateSecureWorkCode(prefix: String = "FIX-WK"): String {
    val year = Calendar.getInstance().get(Calendar.YEAR)
    val digits = 100000 + secureRandom.nextInt(900000)
    return "$prefix-$year-$digits"
}

fun generateSecureOtp(length: Int = 6): String {
    val safeLen = length.coerceIn(4, 8)
    return buildString(safeLen) {
        repeat(safeLen) {
            append(secureRandom.nextInt(10))
        }
    }
}

fun calculateFinalBillTotal(
    serviceFeeInr: Int,
    additionalChargesInr: Int,
    materialsChargesInr: Int,
    discountInr: Int
): Int {
    val safeService = serviceFeeInr.coerceAtLeast(0)
    val safeAdditional = additionalChargesInr.coerceAtLeast(0)
    val safeMaterials = materialsChargesInr.coerceAtLeast(0)
    val gross = safeService.toLong() + safeAdditional.toLong() + safeMaterials.toLong()
    val safeDiscount = discountInr.coerceAtLeast(0).toLong().coerceAtMost(gross)
    return (gross - safeDiscount).coerceIn(0L, 1_000_000L).toInt()
}

fun calculateRemainingBalance(finalBillTotalInr: Int, confirmedAdvanceInr: Int): Int {
    return (finalBillTotalInr - confirmedAdvanceInr.coerceAtLeast(0)).coerceAtLeast(0)
}

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    TECHNICIAN("Expert"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class VerificationStatus(val label: String) {
    UNVERIFIED("Not Verified"),
    PENDING_AI("AI Scanning"),
    PENDING_ADMIN("Pending Review"),
    APPROVED("Verified"),
    RESUBMIT_REQUIRED("Resubmit Needed"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

enum class WorkerApplicationStatus(val label: String) {
    PENDING_VERIFICATION("Pending Verification"),
    AI_PROCESSING("AI Processing"),
    PENDING_ADMIN("Pending Admin Review"),
    CORRECTION_REQUIRED("Correction Required"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): WorkerApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    AWAITING_VERIFICATION("Awaiting Verification"),
    SUCCESS("Verified Paid"),
    FAILED("Failed"),
    DISPUTED("Disputed"),
    REFUND_PENDING("Refund Pending"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String) {
    RAZORPAY("Razorpay Advance"),
    CASH("Cash"),
    UPI("UPI");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentType(val label: String) {
    ADVANCE_RAZORPAY("Advance Payment"),
    FINAL_CASH("Final Cash Collection"),
    FINAL_UPI("Final UPI Payment"),
    REFUND("Refund");

    companion object {
        fun fromRaw(raw: String?): PaymentType =
            entries.firstOrNull { it.name == raw } ?: FINAL_CASH
    }
}

enum class DocumentType(val label: String, val subtitle: String) {
    GOVERNMENT_ID("Government ID", "Aadhaar, driver's license, passport, or ID"),
    REPAIR_CERTIFICATION("Skill Certificate", "Trade, electrical, HVAC, or repair cert"),
    BUSINESS_LICENSE("Business License", "Registered service or contractor license");

    companion object {
        fun fromRaw(raw: String?): DocumentType =
            entries.firstOrNull { it.name == raw } ?: GOVERNMENT_ID
    }
}

enum class AiAnalysisStatus(val label: String) {
    ANALYZING("Analyzing"),
    COMPLETED("Completed"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String?): AiAnalysisStatus =
            entries.firstOrNull { it.name == raw } ?: ANALYZING
    }
}

enum class AiRecommendation(val label: String) {
    APPROVE("Recommended for Approval"),
    MANUAL_REVIEW("Manual Review Required"),
    REJECT("Recommended for Rejection");

    companion object {
        fun fromRaw(raw: String?): AiRecommendation =
            entries.firstOrNull { it.name == raw } ?: MANUAL_REVIEW
    }
}

enum class AdminReviewStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    RESUBMIT_REQUIRED("Correction"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): AdminReviewStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DeviceCategory(
    val label: String,
    val baseEstimateInr: Int,
    val subIssues: List<String>,
    val isPrimaryHomeService: Boolean = false
) {
    ELECTRICAL(
        "Electrical",
        349,
        listOf("Full Power Cut", "Short Circuit", "Appliance Repair", "New Wiring / Fitting"),
        isPrimaryHomeService = true
    ),
    PLUMBING(
        "Plumbing",
        299,
        listOf("Bathroom Leak", "Kitchen Sink / Pipe", "Water Tank Issue", "External Piping"),
        isPrimaryHomeService = true
    ),
    CCTV(
        "CCTV",
        499,
        listOf("New Installation", "CCTV Repair & Service", "Mobile / Online Viewing Setup"),
        isPrimaryHomeService = true
    ),
    AC_REPAIR(
        "AC Repair",
        449,
        listOf("Not Cooling", "Gas Refill", "Water Leakage", "Routine Servicing"),
        isPrimaryHomeService = true
    ),
    CARPENTRY(
        "Carpentry",
        349,
        listOf("Door / Lock Repair", "Furniture Assembly", "Hinge & Cabinet Fix", "Custom Fitting"),
        isPrimaryHomeService = true
    ),
    SMARTPHONE(
        "Electronics",
        599,
        listOf("Cracked Screen", "Battery Replacement", "Charging Port", "Diagnostics"),
        isPrimaryHomeService = true
    ),
    LAPTOP(
        "Laptop",
        799,
        listOf("Screen / Hinge", "Battery & Power", "SSD / RAM Upgrade", "Overheating")
    ),
    TABLET("Tablet", 549, listOf("Display Crack", "Battery Issue", "Charging Port")),
    CONSOLE("Console", 699, listOf("HDMI Port", "Overheating", "Disc / Storage")),
    WEARABLE("Wearable", 399, listOf("Screen Fix", "Battery Drain", "Sensor Issue")),
    AUDIO("Audio", 349, listOf("Speaker Distortion", "Battery Issue", "Charging Case"));

    val baseEstimateUsd: Int get() = baseEstimateInr

    companion object {
        val primaryServices: List<DeviceCategory> = entries.filter { it.isPrimaryHomeService }

        fun fromRaw(raw: String?): DeviceCategory =
            entries.firstOrNull { it.name == raw } ?: ELECTRICAL
    }
}

enum class RepairUrgency(val label: String, val etaWindow: String, val surchargeInr: Int) {
    STANDARD("Scheduled", "Pick your slot", 0),
    EXPRESS("Express", "Within 4 hrs", 149),
    SAME_DAY("Emergency", "30–60 mins", 249);

    val surchargeUsd: Int get() = surchargeInr

    companion object {
        fun fromRaw(raw: String?): RepairUrgency =
            entries.firstOrNull { it.name == raw } ?: EXPRESS
    }
}

enum class BookingStatus(val label: String, val stepIndex: Int) {
    REQUESTED("Requested", 0),
    ASSIGNED("Assigned", 1),
    EN_ROUTE("En Route", 2),
    DIAGNOSING("Diagnosing", 3),
    REPAIRING("Working", 4),
    COMPLETED("Completed", 5),
    CANCELLED("Cancelled", -1);

    companion object {
        val activeSteps = listOf(
            REQUESTED,
            ASSIGNED,
            EN_ROUTE,
            DIAGNOSING,
            REPAIRING,
            COMPLETED
        )

        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }

    fun nextTechnicianStage(): BookingStatus? = when (this) {
        ASSIGNED -> EN_ROUTE
        EN_ROUTE -> DIAGNOSING
        DIAGNOSING -> REPAIRING
        REPAIRING -> COMPLETED
        else -> null
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.CUSTOMER.name,
    val verificationStatus: String = VerificationStatus.UNVERIFIED.name,
    val specialty: String? = null,
    val online: Boolean = false,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedVerificationStatus: VerificationStatus get() = VerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class WorkerApplication(
    @DocumentId val id: String = "",
    val uid: String = "",
    val applicationId: String = "",
    val fullName: String = "",
    val contactNumber: String = "",
    val email: String = "",
    val address: String = "",
    val yearsExperience: Long = 0L,
    val serviceCategory: String = DeviceCategory.ELECTRICAL.name,
    val skills: List<String> = emptyList(),
    val profilePhotoBase64: String? = null,
    val idProofBase64: String? = null,
    val addressProofBase64: String? = null,
    val certProofBase64: String? = null,
    val bankAccountPresent: Boolean = false,
    val bankLast4: String = "",
    val status: String = WorkerApplicationStatus.PENDING_VERIFICATION.name,
    val submissionCount: Long = 1L,
    val requestedCorrections: String? = null,
    val rejectionReason: String? = null,
    val adminNotes: String? = null,
    val reviewedByUid: String? = null,
    val history: List<String> = emptyList(),
    // AI-assisted matching report
    val aiStatus: String = AiAnalysisStatus.ANALYZING.name,
    val aiDocumentTypeDetected: String? = null,
    val aiExtractedName: String? = null,
    val aiExtractedAddress: String? = null,
    val aiNameMatchScore: Long? = null,
    val aiOverallMatchScore: Long? = null,
    val aiMatchingFields: List<String> = emptyList(),
    val aiNonMatchingFields: List<String> = emptyList(),
    val aiMissingFields: List<String> = emptyList(),
    val aiQualityWarnings: List<String> = emptyList(),
    val aiLegible: Boolean? = null,
    val aiDocumentExpired: Boolean? = null,
    val aiRecommendation: String? = null,
    val aiSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: WorkerApplicationStatus get() = WorkerApplicationStatus.fromRaw(status)
    val parsedCategory: DeviceCategory get() = DeviceCategory.fromRaw(serviceCategory)
    val parsedAiStatus: AiAnalysisStatus get() = AiAnalysisStatus.fromRaw(aiStatus)
    val parsedRecommendation: AiRecommendation?
        get() = aiRecommendation?.let { AiRecommendation.fromRaw(it) }
}

@Keep
@IgnoreExtraProperties
data class WorkerBankAccount(
    @DocumentId val id: String = "",
    val uid: String = "",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingSecret(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val completionOtp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val workCode: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val workerId: String? = null,
    val workerName: String? = null,
    val paymentType: String = PaymentType.FINAL_CASH.name,
    val method: String = PaymentMethod.CASH.name,
    val amountInr: Long = 0L,
    val status: String = PaymentStatus.PENDING.name,
    val transactionRef: String? = null,
    val proofBase64: String? = null,
    val notes: String? = null,
    val customerConfirmed: Boolean = false,
    val adminVerifiedByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PaymentStatus get() = PaymentStatus.fromRaw(status)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
    val parsedType: PaymentType get() = PaymentType.fromRaw(paymentType)
}

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpertProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val specialty: String = "Multi-service Specialist",
    val skillTag: String = "Electrical",
    val skills: List<String> = emptyList(),
    val experienceYears: Long = 3L,
    val rating: Double = 4.9,
    val online: Boolean = true,
    val verified: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class StaffRole(val label: String, val subtitle: String) {
    STAFF("Staff Member", "Can review AI verifications & monitor live ops"),
    CO_ADMIN("Co-Admin", "Full approval & dispatch operations access");

    companion object {
        fun fromRaw(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: STAFF
    }
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = StaffRole.STAFF.name,
    val active: Boolean = true,
    val addedByEmail: String = ADMIN_BOOTSTRAP_EMAIL,
    val addedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: StaffRole get() = StaffRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class VerificationRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val applicantName: String = "",
    val applicantEmail: String = "",
    val documentType: String = DocumentType.GOVERNMENT_ID.name,
    val thumbnailBase64: String? = null,
    val aiStatus: String = AiAnalysisStatus.ANALYZING.name,
    val aiDocTypeDetected: String? = null,
    val aiHolderName: String? = null,
    val aiDocumentNumber: String? = null,
    val aiIssuingAuthority: String? = null,
    val aiExpiryDate: String? = null,
    val aiDocumentExpired: Boolean? = null,
    val aiLegible: Boolean? = null,
    val aiConfidenceScore: Double? = null,
    val aiRiskFlags: List<String> = emptyList(),
    val aiRecommendation: String? = null,
    val aiSummary: String? = null,
    val adminStatus: String = AdminReviewStatus.PENDING.name,
    val adminNotes: String? = null,
    val reviewedByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDocType: DocumentType get() = DocumentType.fromRaw(documentType)
    val parsedAiStatus: AiAnalysisStatus get() = AiAnalysisStatus.fromRaw(aiStatus)
    val parsedRecommendation: AiRecommendation?
        get() = aiRecommendation?.let { AiRecommendation.fromRaw(it) }
    val parsedAdminStatus: AdminReviewStatus get() = AdminReviewStatus.fromRaw(adminStatus)
}

@Keep
@IgnoreExtraProperties
data class RepairBooking(
    @DocumentId val id: String = "",
    val workCode: String? = null,
    val customerId: String = "",
    val customerName: String = "",
    val technicianId: String? = null,
    val technicianName: String? = null,
    val deviceCategory: String = DeviceCategory.ELECTRICAL.name,
    val deviceModel: String = "",
    val issueDescription: String = "",
    val urgency: String = RepairUrgency.STANDARD.name,
    val estimatedPriceUsd: Double = 0.0,
    val status: String = BookingStatus.REQUESTED.name,
    val addressLabel: String = "",
    val customerLat: Double = 11.8745,
    val customerLng: Double = 75.3704,
    val techLat: Double? = null,
    val techLng: Double? = null,
    val etaMinutes: Long? = null,
    val statusNote: String? = null,
    val statusHistory: List<String> = listOf(BookingStatus.REQUESTED.name),
    // Work completion OTP gate & final billing / settlement separation
    val customerConfirmedCompletion: Boolean = false,
    val advanceAmountInr: Long = FIXIVO_ADVANCE_FEE_INR.toLong(),
    val confirmedAdvanceInr: Long = 0L,
    val serviceFeeInr: Long = 0L,
    val additionalChargesInr: Long = 0L,
    val materialsChargesInr: Long = 0L,
    val discountInr: Long = 0L,
    val finalBillTotalInr: Long = 0L,
    val billingNotes: String? = null,
    val billSubmitted: Boolean = false,
    val paymentMethod: String? = null,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val invoiceDate: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val displayWorkCode: String
        get() = workCode?.takeIf { it.isNotBlank() } ?: "FIX-WK-${id.take(6).uppercase()}"
    val parsedCategory: DeviceCategory get() = DeviceCategory.fromRaw(deviceCategory)
    val parsedUrgency: RepairUrgency get() = RepairUrgency.fromRaw(urgency)
    val parsedStatus: BookingStatus get() = BookingStatus.fromRaw(status)
    val parsedPaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val remainingBalanceInr: Int
        get() = calculateRemainingBalance(
            finalBillTotalInr = if (billSubmitted) finalBillTotalInr.toInt() else estimatedPriceUsd.toInt(),
            confirmedAdvanceInr = confirmedAdvanceInr.toInt()
        )
    val isTerminal: Boolean
        get() = parsedStatus == BookingStatus.COMPLETED || parsedStatus == BookingStatus.CANCELLED
}

data class AiVerificationResult(
    val documentTypeDetected: String,
    val holderName: String,
    val documentNumber: String,
    val issuingAuthority: String,
    val expiryDate: String,
    val documentExpired: Boolean,
    val legible: Boolean,
    val confidenceScore: Int,
    val riskFlags: List<String>,
    val recommendation: AiRecommendation,
    val summary: String
)

data class AiWorkerMatchReport(
    val documentTypeDetected: String,
    val extractedName: String,
    val extractedAddress: String,
    val nameMatchScore: Int,
    val overallMatchScore: Int,
    val matchingFields: List<String>,
    val nonMatchingFields: List<String>,
    val missingFields: List<String>,
    val qualityWarnings: List<String>,
    val legible: Boolean,
    val documentExpired: Boolean,
    val recommendation: AiRecommendation,
    val summary: String
)

@Keep
@IgnoreExtraProperties
data class WorkerReview(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val workCode: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val serviceCategory: String = DeviceCategory.ELECTRICAL.name,
    val rating: Long = 5L,
    val feedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedCategory: DeviceCategory get() = DeviceCategory.fromRaw(serviceCategory)
}

data class WorkerLeaderboardEntry(
    val rank: Int,
    val workerId: String,
    val displayName: String,
    val specialty: String,
    val skillTag: String,
    val experienceYears: Long,
    val online: Boolean,
    val averageRating: Double,
    val reviewCount: Int,
    val fiveStarCount: Int,
    val recentFeedback: List<WorkerReview>
)

fun buildWorkerLeaderboard(
    experts: List<ExpertProfile>,
    reviews: List<WorkerReview>,
    skillFilter: String = "All"
): List<WorkerLeaderboardEntry> {
    val reviewsByWorker = reviews.groupBy { it.workerId }
    val allWorkerIds = (experts.map { it.uid } + reviewsByWorker.keys).distinct()
    val expertsById = experts.associateBy { it.uid }

    val unsorted = allWorkerIds.mapNotNull { workerId ->
        if (workerId.isBlank()) return@mapNotNull null
        val expert = expertsById[workerId]
        val workerReviews = reviewsByWorker[workerId].orEmpty()
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        val latestReview = workerReviews.firstOrNull()
        val displayName = expert?.displayName?.takeIf { it.isNotBlank() }
            ?: latestReview?.workerName?.takeIf { it.isNotBlank() }
            ?: "Fixivo Expert"
        val skillTag = expert?.skillTag?.takeIf { it.isNotBlank() }
            ?: latestReview?.parsedCategory?.label
            ?: "General"
        val specialty = expert?.specialty?.takeIf { it.isNotBlank() }
            ?: "$skillTag Specialist"

        if (!skillFilter.equals("All", ignoreCase = true)) {
            val matchesTag = skillTag.equals(skillFilter, ignoreCase = true)
            val matchesSpecialty = specialty.contains(skillFilter, ignoreCase = true)
            val matchesSkills = expert?.skills?.any { it.contains(skillFilter, ignoreCase = true) } == true
            val matchesReviews = workerReviews.any { it.parsedCategory.label.equals(skillFilter, ignoreCase = true) }
            if (!matchesTag && !matchesSpecialty && !matchesSkills && !matchesReviews) {
                return@mapNotNull null
            }
        }

        val count = workerReviews.size
        val avg = if (count > 0) {
            workerReviews.sumOf { it.rating.coerceIn(1L, 5L) }.toDouble() / count.toDouble()
        } else {
            0.0
        }
        val fiveStars = workerReviews.count { it.rating >= 5L }

        WorkerLeaderboardEntry(
            rank = 0,
            workerId = workerId,
            displayName = displayName,
            specialty = specialty,
            skillTag = skillTag,
            experienceYears = expert?.experienceYears ?: 0L,
            online = expert?.online ?: false,
            averageRating = avg,
            reviewCount = count,
            fiveStarCount = fiveStars,
            recentFeedback = workerReviews.take(3)
        )
    }

    return unsorted
        .sortedWith(
            compareByDescending<WorkerLeaderboardEntry> { it.reviewCount > 0 }
                .thenByDescending { it.averageRating }
                .thenByDescending { it.reviewCount }
                .thenByDescending { it.fiveStarCount }
                .thenByDescending { it.online }
                .thenBy { it.displayName.lowercase() }
        )
        .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
}

