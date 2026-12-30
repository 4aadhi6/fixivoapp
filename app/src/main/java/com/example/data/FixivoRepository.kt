package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FixivoRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun isCurrentUserAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
    }

    private fun handleStreamError(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val target = firestoreError ?: (error as? Exception)
        if (target != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(target, op, path)
        }
        throw error
    }

    // --- USER PROFILES ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, uid, OperationType.GET, path) }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun createOrEnsureUserProfile(
        desiredRole: UserRole,
        specialty: String? = null
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            val uid = user.uid
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentRole = UserRole.fromRaw(existing.getString("role"))
                if (currentRole == UserRole.CUSTOMER && desiredRole == UserRole.TECHNICIAN) {
                    val updates = mutableMapOf<String, Any>(
                        "role" to UserRole.TECHNICIAN.name,
                        "verificationStatus" to VerificationStatus.UNVERIFIED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!specialty.isNullOrBlank()) {
                        updates["specialty"] = specialty.trim().take(120)
                    }
                    docRef.update(updates).await()
                }
                return Result.success(Unit)
            }

            val roleToAssign = if (isCurrentUserAdminEmail()) UserRole.ADMIN else desiredRole
            val verificationToAssign = if (roleToAssign == UserRole.ADMIN) {
                VerificationStatus.APPROVED
            } else {
                VerificationStatus.UNVERIFIED
            }

            val payload = mutableMapOf<String, Any>(
                "uid" to uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Fixivo User").take(80),
                "email" to (user.email ?: "user@fixivo.app").take(120),
                "role" to roleToAssign.name,
                "verificationStatus" to verificationToAssign.name,
                "online" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let {
                payload["photoUrl"] = it.take(500)
            }
            specialty?.trim()?.takeIf { it.isNotBlank() }?.let {
                payload["specialty"] = it.take(120)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTechnicianOnline(online: Boolean, lat: Double? = null, lng: Double? = null): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "online" to online,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lat != null && lng != null) {
                updates["lastLat"] = lat
                updates["lastLng"] = lng
            }
            db.collection("users").document(uid).update(updates).await()
            // Best-effort sync to public non-PII experts directory if approved
            try {
                db.collection("experts").document(uid).update(
                    mapOf(
                        "online" to online,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: FirebaseFirestoreException) {
                // Expert directory entry may not exist yet for newly promoted technicians.
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeVerifiedExperts(): Flow<List<ExpertProfile>> = flow {
        val uid = requireUserId()
        val path = "experts"
        emitAll(
            db.collection("experts")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ExpertProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<ExpertProfile> { it.online }.thenByDescending { it.rating })
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    private fun deriveSkillTag(specialty: String?): String {
        val lower = specialty.orEmpty().lowercase()
        return when {
            "phone" in lower || "laptop" in lower || "tablet" in lower || "electronic" in lower -> "Electronics"
            "plumb" in lower || "pipe" in lower || "water" in lower -> "Plumbing"
            "cctv" in lower || "camera" in lower || "security" in lower -> "CCTV"
            "ac" in lower || "hvac" in lower || "cool" in lower -> "AC Repair"
            "carpent" in lower || "wood" in lower || "door" in lower || "furn" in lower -> "Carpentry"
            else -> "Electrical"
        }
    }

    // --- STAFF & CO-ADMINS (Master Admin controlled) ---

    fun observeMyStaffMembership(email: String?): Flow<StaffMember?> = flow {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        val uid = auth.currentUser?.uid.orEmpty()
        if (cleanEmail.isBlank() || uid.isBlank() || auth.currentUser?.isEmailVerified != true) {
            emit(null)
            return@flow
        }
        val path = "staff/$cleanEmail"
        emitAll(
            db.collection("staff").document(cleanEmail)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    fun observeAllStaff(): Flow<List<StaffMember>> = flow {
        val uid = requireUserId()
        val path = "staff"
        emitAll(
            db.collection("staff")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<StaffMember> { it.active }.thenBy { it.displayName.lowercase() })
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun addOrUpdateStaffMember(
        email: String,
        displayName: String,
        role: StaffRole
    ): Result<Unit> {
        val normalizedEmail = email.trim().lowercase()
        val docPath = "staff/$normalizedEmail"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            require(isValidEmailAddress(normalizedEmail)) {
                "Enter a valid Google email address."
            }
            require(normalizedEmail != ADMIN_BOOTSTRAP_EMAIL.lowercase()) {
                "This email is already the Master Admin."
            }
            val cleanName = displayName.trim().ifBlank { normalizedEmail.substringBefore("@") }.take(80)
            val docRef = db.collection("staff").document(normalizedEmail)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "role" to role.name,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "email" to normalizedEmail,
                        "displayName" to cleanName,
                        "role" to role.name,
                        "active" to true,
                        "addedByEmail" to (user.email ?: ADMIN_BOOTSTRAP_EMAIL).lowercase(),
                        "addedByUid" to user.uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStaffMemberAccess(
        member: StaffMember,
        newRole: StaffRole,
        active: Boolean
    ): Result<Unit> {
        val docId = member.id.ifBlank { member.email.trim().lowercase() }
        val docPath = "staff/$docId"
        return try {
            requireUserId()
            db.collection("staff").document(docId).update(
                mapOf(
                    "role" to newRole.name,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeStaffMember(member: StaffMember): Result<Unit> {
        val docId = member.id.ifBlank { member.email.trim().lowercase() }
        val docPath = "staff/$docId"
        return try {
            requireUserId()
            db.collection("staff").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserVerificationStatus(
        targetUid: String,
        status: VerificationStatus,
        specialty: String? = null
    ): Result<Unit> {
        val docPath = "users/$targetUid"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "verificationStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!specialty.isNullOrBlank()) {
                updates["specialty"] = specialty.trim().take(120)
            }
            db.collection("users").document(targetUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- VERIFICATIONS ---

    fun observeMyVerifications(uid: String): Flow<List<VerificationRequest>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "verifications"
        emitAll(
            db.collection("verifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeAllVerifications(): Flow<List<VerificationRequest>> = flow {
        val uid = requireUserId()
        val path = "verifications"
        emitAll(
            db.collection("verifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VerificationRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun createVerificationRequest(
        applicantName: String,
        applicantEmail: String,
        documentType: DocumentType,
        thumbnailBase64: String?
    ): Result<String> {
        var docPath = "verifications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("verifications").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "applicantName" to applicantName.trim().ifBlank { "Fixivo Applicant" }.take(80),
                "applicantEmail" to applicantEmail.trim().ifBlank { "applicant@fixivo.app" }.take(120),
                "documentType" to documentType.name,
                "aiStatus" to AiAnalysisStatus.ANALYZING.name,
                "aiRiskFlags" to emptyList<String>(),
                "adminStatus" to AdminReviewStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!thumbnailBase64.isNullOrBlank()) {
                payload["thumbnailBase64"] = thumbnailBase64.take(220_000)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAiVerificationResult(
        requestId: String,
        result: AiVerificationResult
    ): Result<Unit> {
        val docPath = "verifications/$requestId"
        return try {
            requireUserId()
            val updates = mapOf<String, Any>(
                "aiStatus" to AiAnalysisStatus.COMPLETED.name,
                "aiDocTypeDetected" to result.documentTypeDetected.take(80),
                "aiHolderName" to result.holderName.take(100),
                "aiDocumentNumber" to result.documentNumber.take(80),
                "aiIssuingAuthority" to result.issuingAuthority.take(120),
                "aiExpiryDate" to result.expiryDate.take(40),
                "aiDocumentExpired" to result.documentExpired,
                "aiLegible" to result.legible,
                "aiConfidenceScore" to result.confidenceScore.toDouble().coerceIn(0.0, 100.0),
                "aiRiskFlags" to result.riskFlags.take(12).map { it.take(140) },
                "aiRecommendation" to result.recommendation.name,
                "aiSummary" to result.summary.take(1200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("verifications").document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAiVerificationFailed(requestId: String, errorSummary: String): Result<Unit> {
        val docPath = "verifications/$requestId"
        return try {
            requireUserId()
            val updates = mapOf<String, Any>(
                "aiStatus" to AiAnalysisStatus.FAILED.name,
                "aiSummary" to errorSummary.take(1200),
                "aiRiskFlags" to listOf("AI scan failed — please retry"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("verifications").document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewVerification(
        requestId: String,
        applicantUid: String,
        decision: AdminReviewStatus,
        notes: String
    ): Result<Unit> {
        val verPath = "verifications/$requestId"
        return try {
            val adminUid = requireUserId()
            val userStatus = when (decision) {
                AdminReviewStatus.APPROVED -> VerificationStatus.APPROVED
                AdminReviewStatus.RESUBMIT_REQUIRED -> VerificationStatus.RESUBMIT_REQUIRED
                AdminReviewStatus.REJECTED -> VerificationStatus.REJECTED
                AdminReviewStatus.PENDING -> VerificationStatus.PENDING_ADMIN
            }
            val batch = db.batch()
            val verRef = db.collection("verifications").document(requestId)
            val verUpdates = mutableMapOf<String, Any>(
                "adminStatus" to decision.name,
                "reviewedByUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.isNotBlank()) {
                verUpdates["adminNotes"] = notes.trim().take(600)
            }
            batch.update(verRef, verUpdates)

            val userRef = db.collection("users").document(applicantUid)
            val applicantSnapshot = if (decision == AdminReviewStatus.APPROVED) {
                userRef.get().await()
            } else {
                null
            }

            batch.update(
                userRef,
                mapOf(
                    "verificationStatus" to userStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val expertRef = db.collection("experts").document(applicantUid)
            if (decision == AdminReviewStatus.APPROVED) {
                val displayName = applicantSnapshot?.getString("displayName")
                    ?.takeIf { it.isNotBlank() } ?: "Fixivo Expert"
                val specialty = applicantSnapshot?.getString("specialty")
                    ?.takeIf { it.isNotBlank() } ?: "Home Services & Repair"
                val isOnline = applicantSnapshot?.getBoolean("online") ?: true
                batch.set(
                    expertRef,
                    mapOf(
                        "uid" to applicantUid,
                        "displayName" to displayName.take(80),
                        "specialty" to specialty.take(120),
                        "skillTag" to deriveSkillTag(specialty),
                        "experienceYears" to 3L,
                        "rating" to 4.9,
                        "online" to isOnline,
                        "verified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (decision == AdminReviewStatus.REJECTED || decision == AdminReviewStatus.RESUBMIT_REQUIRED) {
                batch.delete(expertRef)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, verPath)
            Result.failure(e)
        }
    }

    // --- BOOKINGS ---

    fun observeCustomerBookings(customerId: String): Flow<List<RepairBooking>> = flow {
        if (customerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("customerId", customerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RepairBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, customerId, OperationType.LIST, path) }
        )
    }

    fun observeOpenBookings(): Flow<List<RepairBooking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("status", BookingStatus.REQUESTED.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RepairBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    fun observeTechnicianBookings(technicianId: String): Flow<List<RepairBooking>> = flow {
        if (technicianId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("technicianId", technicianId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RepairBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, technicianId, OperationType.LIST, path) }
        )
    }

    fun observeAllBookings(): Flow<List<RepairBooking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RepairBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun createBooking(
        customerName: String,
        category: DeviceCategory,
        deviceModel: String,
        issueDescription: String,
        urgency: RepairUrgency,
        addressLabel: String,
        customerLat: Double,
        customerLng: Double
    ): Result<String> {
        var docPath = "bookings"
        return try {
            val uid = requireUserId()
            val cleanModel = deviceModel.trim().take(100)
            val cleanIssue = issueDescription.trim().take(600)
            val cleanAddress = addressLabel.trim().take(200)
            require(cleanModel.isNotEmpty()) { "Please enter your service or device details." }
            require(cleanIssue.length >= 3) { "Please describe the issue briefly." }
            require(cleanAddress.length >= 2) { "Please enter a service address." }

            val estimate = (category.baseEstimateInr + urgency.surchargeInr).toDouble()
            val workCode = generateSecureWorkCode("FIX-WK")
            val completionOtp = generateSecureOtp(6)
            val docRef = db.collection("bookings").document()
            val secretRef = db.collection("bookingSecrets").document(docRef.id)
            docPath = docRef.path
            val payload = mapOf<String, Any>(
                "workCode" to workCode,
                "customerId" to uid,
                "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                "deviceCategory" to category.name,
                "deviceModel" to cleanModel,
                "issueDescription" to cleanIssue,
                "urgency" to urgency.name,
                "estimatedPriceUsd" to estimate,
                "status" to BookingStatus.REQUESTED.name,
                "addressLabel" to cleanAddress,
                "customerLat" to customerLat.coerceIn(-90.0, 90.0),
                "customerLng" to customerLng.coerceIn(-180.0, 180.0),
                "statusNote" to "Awaiting verified Fixivo expert assignment",
                "statusHistory" to listOf(BookingStatus.REQUESTED.name),
                "customerConfirmedCompletion" to false,
                "advanceAmountInr" to FIXIVO_ADVANCE_FEE_INR.toLong(),
                "confirmedAdvanceInr" to 0L,
                "billSubmitted" to false,
                "paymentStatus" to PaymentStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(docRef, payload)
            batch.set(
                secretRef,
                mapOf(
                    "bookingId" to docRef.id,
                    "customerId" to uid,
                    "completionOtp" to completionOtp,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptBooking(
        booking: RepairBooking,
        technicianName: String,
        techLat: Double?,
        techLng: Double?,
        etaMinutes: Int?
    ): Result<Unit> {
        val docPath = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            val cleanTechName = technicianName.trim().ifBlank { "Technician" }.take(80)
            val docRef = db.collection("bookings").document(booking.id)
            db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("This booking no longer exists.")
                }
                val currentStatus = BookingStatus.fromRaw(snapshot.getString("status"))
                val existingTechId = snapshot.getString("technicianId")
                if (currentStatus != BookingStatus.REQUESTED || !existingTechId.isNullOrBlank()) {
                    throw IllegalStateException("This job has already been claimed by another expert.")
                }
                val existingHistory = (snapshot.get("statusHistory") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                    .ifEmpty { listOf(BookingStatus.REQUESTED.name) }
                val newHistory = (existingHistory + BookingStatus.ASSIGNED.name).takeLast(20)
                val updates = mutableMapOf<String, Any>(
                    "technicianId" to uid,
                    "technicianName" to cleanTechName,
                    "status" to BookingStatus.ASSIGNED.name,
                    "statusNote" to "Assigned to $cleanTechName",
                    "statusHistory" to newHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (techLat != null && techLng != null) {
                    updates["techLat"] = techLat.coerceIn(-90.0, 90.0)
                    updates["techLng"] = techLng.coerceIn(-180.0, 180.0)
                }
                if (etaMinutes != null) {
                    updates["etaMinutes"] = etaMinutes.coerceIn(0, 600).toLong()
                }
                tx.update(docRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceBookingStatus(
        booking: RepairBooking,
        newStatus: BookingStatus,
        note: String,
        techLat: Double? = null,
        techLng: Double? = null,
        etaMinutes: Int? = null
    ): Result<Unit> {
        val docPath = "bookings/${booking.id}"
        return try {
            requireUserId()
            val newHistory = if (booking.statusHistory.lastOrNull() == newStatus.name) {
                booking.statusHistory
            } else {
                (booking.statusHistory + newStatus.name).takeLast(20)
            }
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "statusNote" to note.trim().take(240),
                "statusHistory" to newHistory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (techLat != null && techLng != null) {
                updates["techLat"] = techLat.coerceIn(-90.0, 90.0)
                updates["techLng"] = techLng.coerceIn(-180.0, 180.0)
            }
            if (etaMinutes != null) {
                updates["etaMinutes"] = etaMinutes.coerceIn(0, 600).toLong()
            }
            db.collection("bookings").document(booking.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLiveTechLocation(
        bookingId: String,
        techLat: Double,
        techLng: Double,
        etaMinutes: Int
    ): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "techLat" to techLat.coerceIn(-90.0, 90.0),
                    "techLng" to techLng.coerceIn(-180.0, 180.0),
                    "etaMinutes" to etaMinutes.coerceIn(0, 600).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(booking: RepairBooking): Result<Unit> {
        val docPath = "bookings/${booking.id}"
        return try {
            requireUserId()
            val docRef = db.collection("bookings").document(booking.id)
            db.runTransaction { tx ->
                val snapshot = tx.get(docRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("This booking no longer exists.")
                }
                val currentStatus = BookingStatus.fromRaw(snapshot.getString("status"))
                if (currentStatus !in listOf(BookingStatus.REQUESTED, BookingStatus.ASSIGNED, BookingStatus.EN_ROUTE)) {
                    throw IllegalStateException("Cannot cancel once service is already ${currentStatus.label.lowercase()}.")
                }
                val existingHistory = (snapshot.get("statusHistory") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                    .ifEmpty { listOf(currentStatus.name) }
                val newHistory = (existingHistory + BookingStatus.CANCELLED.name).takeLast(20)
                tx.update(
                    docRef,
                    mapOf(
                        "status" to BookingStatus.CANCELLED.name,
                        "statusNote" to "Cancelled by customer",
                        "statusHistory" to newHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
