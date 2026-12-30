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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FixivoWorkflowRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun nowStamp(): String =
        SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date())

    private fun handleStreamError(error: Throwable, op: OperationType, path: String) {
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        handleFirestoreError(fe ?: error, op, path)
        throw error
    }

    // --- WORKER APPLICATIONS & PRIVATE BANK DETAILS ---

    fun observeMyWorkerApplication(uid: String): Flow<WorkerApplication?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "workerApplications/$uid"
        emitAll(
            db.collection("workerApplications").document(uid)
                .snapshots()
                .map { it.toObject(WorkerApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.GET, path) }
        )
    }

    fun observeAllWorkerApplications(): Flow<List<WorkerApplication>> = flow {
        requireUserId()
        emitAll(
            db.collection("workerApplications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkerApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, "workerApplications") }
        )
    }

    fun observeWorkerBankAccount(uid: String): Flow<WorkerBankAccount?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "workerBankAccounts/$uid"
        emitAll(
            db.collection("workerBankAccounts").document(uid)
                .snapshots()
                .map { it.toObject(WorkerBankAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    suspend fun submitWorkerApplication(
        fullName: String,
        contactNumber: String,
        email: String,
        address: String,
        yearsExperience: Int,
        category: DeviceCategory,
        skills: List<String>,
        profilePhotoBase64: String?,
        idProofBase64: String?,
        addressProofBase64: String?,
        certProofBase64: String?,
        bankHolderName: String,
        bankAccountNumber: String,
        bankIfscCode: String,
        bankName: String,
        existing: WorkerApplication?
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val appPath = "workerApplications/$uid"
        return try {
            val cleanName = fullName.trim().take(80)
            val cleanPhone = contactNumber.replace(Regex("[\\s\\-()]"), "").take(16)
            val cleanEmail = email.trim().lowercase().take(120)
            val cleanAddress = address.trim().take(240)
            val cleanBankHolder = bankHolderName.trim().take(80)
            val cleanBankNum = bankAccountNumber.replace(Regex("\\s"), "")
            val cleanIfsc = bankIfscCode.trim().uppercase()
            val cleanBankName = bankName.trim().take(80)

            require(cleanName.length >= 2) { "Enter your full name." }
            require(isValidPhoneNumber(cleanPhone)) { "Enter a valid 10-digit contact number." }
            require(isValidEmailAddress(cleanEmail)) { "Enter a valid email address." }
            require(cleanAddress.length >= 4) { "Enter your full residential/work address." }
            require(yearsExperience in 0..60) { "Enter valid years of experience (0-60)." }
            require(skills.isNotEmpty()) { "Add at least one skill (comma-separated)." }
            require(!idProofBase64.isNullOrBlank()) { "Upload your Identity Proof document." }
            require(cleanBankHolder.length >= 2) { "Enter bank account holder name." }
            require(isValidBankAccountNumber(cleanBankNum)) { "Enter a valid bank account number (9-18 digits)." }
            require(isValidIfscCode(cleanIfsc)) { "Enter a valid IFSC code (e.g., SBIN0001234)." }
            require(cleanBankName.length >= 2) { "Enter your bank name." }

            val batch = db.batch()
            val appRef = db.collection("workerApplications").document(uid)
            val bankRef = db.collection("workerBankAccounts").document(uid)

            val appId = existing?.applicationId?.takeIf { it.isNotBlank() }
                ?: generateSecureWorkCode("FIX-APP")
            val isResubmission = existing != null && existing.parsedStatus == WorkerApplicationStatus.CORRECTION_REQUIRED
            val nextHistory = ((existing?.history.orEmpty()) +
                "${nowStamp()}: ${if (isResubmission) "Correction resubmitted" else "Initial application submitted"}")
                .takeLast(40)

            val appPayload = mutableMapOf<String, Any>(
                "uid" to uid,
                "applicationId" to appId,
                "fullName" to cleanName,
                "contactNumber" to cleanPhone,
                "email" to cleanEmail,
                "address" to cleanAddress,
                "yearsExperience" to yearsExperience.toLong(),
                "serviceCategory" to category.name,
                "skills" to skills.take(16),
                "bankAccountPresent" to true,
                "bankLast4" to cleanBankNum.takeLast(4),
                "status" to WorkerApplicationStatus.AI_PROCESSING.name,
                "submissionCount" to (if (isResubmission) (existing?.submissionCount ?: 1L) + 1L else 1L),
                "history" to nextHistory,
                "aiStatus" to AiAnalysisStatus.ANALYZING.name,
                "aiMatchingFields" to emptyList<String>(),
                "aiNonMatchingFields" to emptyList<String>(),
                "aiMissingFields" to emptyList<String>(),
                "aiQualityWarnings" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profilePhotoBase64?.takeIf { it.isNotBlank() }?.let { appPayload["profilePhotoBase64"] = it.take(180_000) }
            idProofBase64?.takeIf { it.isNotBlank() }?.let { appPayload["idProofBase64"] = it.take(220_000) }
            addressProofBase64?.takeIf { it.isNotBlank() }?.let { appPayload["addressProofBase64"] = it.take(220_000) }
            certProofBase64?.takeIf { it.isNotBlank() }?.let { appPayload["certProofBase64"] = it.take(220_000) }

            if (isResubmission) {
                batch.update(appRef, appPayload)
            } else {
                appPayload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(appRef, appPayload)
            }

            batch.set(
                bankRef,
                mapOf(
                    "uid" to uid,
                    "accountHolderName" to cleanBankHolder,
                    "accountNumber" to cleanBankNum,
                    "ifscCode" to cleanIfsc,
                    "bankName" to cleanBankName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(appId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, appPath)
            Result.failure(e)
        }
    }

    suspend fun saveWorkerAiReport(
        uid: String,
        report: AiWorkerMatchReport,
        currentHistory: List<String>
    ): Result<Unit> {
        val path = "workerApplications/$uid"
        return try {
            requireUserId()
            val nextHistory = (currentHistory +
                "${nowStamp()}: AI check completed (${report.overallMatchScore}% match, ${report.recommendation.label})")
                .takeLast(40)
            db.collection("workerApplications").document(uid).update(
                mapOf(
                    "status" to WorkerApplicationStatus.PENDING_ADMIN.name,
                    "aiStatus" to AiAnalysisStatus.COMPLETED.name,
                    "aiDocumentTypeDetected" to report.documentTypeDetected.take(80),
                    "aiExtractedName" to report.extractedName.take(100),
                    "aiExtractedAddress" to report.extractedAddress.take(240),
                    "aiNameMatchScore" to report.nameMatchScore.toLong().coerceIn(0L, 100L),
                    "aiOverallMatchScore" to report.overallMatchScore.toLong().coerceIn(0L, 100L),
                    "aiMatchingFields" to report.matchingFields.take(16),
                    "aiNonMatchingFields" to report.nonMatchingFields.take(16),
                    "aiMissingFields" to report.missingFields.take(16),
                    "aiQualityWarnings" to report.qualityWarnings.take(16),
                    "aiLegible" to report.legible,
                    "aiDocumentExpired" to report.documentExpired,
                    "aiRecommendation" to report.recommendation.name,
                    "aiSummary" to report.summary.take(1500),
                    "history" to nextHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markWorkerAiFailed(
        uid: String,
        reason: String,
        currentHistory: List<String>
    ): Result<Unit> {
        val path = "workerApplications/$uid"
        return try {
            requireUserId()
            val nextHistory = (currentHistory + "${nowStamp()}: AI check unavailable — queued for manual admin review").takeLast(40)
            db.collection("workerApplications").document(uid).update(
                mapOf(
                    "status" to WorkerApplicationStatus.PENDING_ADMIN.name,
                    "aiStatus" to AiAnalysisStatus.FAILED.name,
                    "aiQualityWarnings" to listOf("AI analysis failed — manual review required"),
                    "aiSummary" to reason.take(1500),
                    "aiRecommendation" to AiRecommendation.MANUAL_REVIEW.name,
                    "history" to nextHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewWorkerApplication(
        app: WorkerApplication,
        decision: WorkerApplicationStatus,
        notes: String
    ): Result<Unit> {
        val path = "workerApplications/${app.uid}"
        return try {
            val admin = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            if (decision == WorkerApplicationStatus.REJECTED || decision == WorkerApplicationStatus.CORRECTION_REQUIRED) {
                require(notes.trim().length >= 4) { "Please provide a clear reason or correction note." }
            }

            val userStatus = when (decision) {
                WorkerApplicationStatus.APPROVED -> VerificationStatus.APPROVED
                WorkerApplicationStatus.CORRECTION_REQUIRED -> VerificationStatus.RESUBMIT_REQUIRED
                WorkerApplicationStatus.REJECTED -> VerificationStatus.REJECTED
                WorkerApplicationStatus.SUSPENDED -> VerificationStatus.SUSPENDED
                else -> VerificationStatus.PENDING_ADMIN
            }

            val batch = db.batch()
            val nextHistory = (app.history +
                "${nowStamp()}: Admin set ${decision.label}${if (notes.isNotBlank()) " — ${notes.trim().take(80)}" else ""}")
                .takeLast(40)

            val appUpdates = mutableMapOf<String, Any>(
                "status" to decision.name,
                "reviewedByUid" to admin.uid,
                "history" to nextHistory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.isNotBlank()) {
                appUpdates["adminNotes"] = notes.trim().take(600)
                if (decision == WorkerApplicationStatus.CORRECTION_REQUIRED) {
                    appUpdates["requestedCorrections"] = notes.trim().take(600)
                }
                if (decision == WorkerApplicationStatus.REJECTED) {
                    appUpdates["rejectionReason"] = notes.trim().take(600)
                }
            }
            batch.update(db.collection("workerApplications").document(app.uid), appUpdates)

            batch.update(
                db.collection("users").document(app.uid),
                mapOf(
                    "role" to UserRole.TECHNICIAN.name,
                    "verificationStatus" to userStatus.name,
                    "specialty" to app.skills.joinToString(", ").take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val expertRef = db.collection("experts").document(app.uid)
            if (decision == WorkerApplicationStatus.APPROVED) {
                batch.set(
                    expertRef,
                    mapOf(
                        "uid" to app.uid,
                        "displayName" to app.fullName.take(80),
                        "specialty" to app.skills.joinToString(", ").ifBlank { app.parsedCategory.label }.take(120),
                        "skillTag" to app.parsedCategory.label.take(40),
                        "skills" to app.skills.take(16),
                        "experienceYears" to app.yearsExperience.coerceIn(0L, 60L),
                        "rating" to 4.9,
                        "online" to true,
                        "verified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (decision in listOf(
                    WorkerApplicationStatus.REJECTED,
                    WorkerApplicationStatus.SUSPENDED,
                    WorkerApplicationStatus.CORRECTION_REQUIRED
                )
            ) {
                batch.delete(expertRef)
            }

            appendAuditLog(
                batch = batch,
                actorUid = admin.uid,
                actorEmail = admin.email.orEmpty(),
                action = "WORKER_${decision.name}",
                targetType = "workerApplication",
                targetId = app.applicationId,
                summary = "${app.fullName} marked ${decision.label}. ${notes.trim().take(180)}"
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COMPLETION OTP SECRET (Customer & Admin only) ---

    fun observeBookingSecret(bookingId: String): Flow<BookingSecret?> = flow {
        if (bookingId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "bookingSecrets/$bookingId"
        emitAll(
            db.collection("bookingSecrets").document(bookingId)
                .snapshots()
                .map { it.toObject(BookingSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    suspend fun confirmCompletionWithOtp(
        booking: RepairBooking,
        enteredOtp: String,
        expectedOtp: String
    ): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            require(enteredOtp.trim() == expectedOtp.trim() && expectedOtp.isNotBlank()) {
                "Completion OTP doesn't match. Please double-check the 6-digit code."
            }
            val newHistory = if (booking.statusHistory.lastOrNull() == BookingStatus.COMPLETED.name) {
                booking.statusHistory
            } else {
                (booking.statusHistory + BookingStatus.COMPLETED.name).takeLast(20)
            }
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "customerConfirmedCompletion" to true,
                    "status" to BookingStatus.COMPLETED.name,
                    "statusNote" to "Work completed & confirmed by customer OTP",
                    "statusHistory" to newHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestCustomerCompletionConfirmation(booking: RepairBooking): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "statusNote" to "Expert finished work — please confirm completion using your 6-digit OTP.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FINAL BILLING & PAYMENTS ---

    suspend fun submitFinalBill(
        booking: RepairBooking,
        serviceFeeInr: Int,
        additionalChargesInr: Int,
        materialsChargesInr: Int,
        discountInr: Int,
        billingNotes: String,
        method: PaymentMethod
    ): Result<Int> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            val total = calculateFinalBillTotal(serviceFeeInr, additionalChargesInr, materialsChargesInr, discountInr)
            require(total > 0) { "Final bill total must be greater than ₹0." }
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "serviceFeeInr" to serviceFeeInr.coerceAtLeast(0).toLong(),
                    "additionalChargesInr" to additionalChargesInr.coerceAtLeast(0).toLong(),
                    "materialsChargesInr" to materialsChargesInr.coerceAtLeast(0).toLong(),
                    "discountInr" to discountInr.coerceAtLeast(0).toLong(),
                    "finalBillTotalInr" to total.toLong(),
                    "billingNotes" to billingNotes.trim().take(600),
                    "billSubmitted" to true,
                    "paymentMethod" to method.name,
                    "paymentStatus" to PaymentStatus.AWAITING_VERIFICATION.name,
                    "invoiceDate" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(total)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPaymentClaim(
        booking: RepairBooking,
        type: PaymentType,
        method: PaymentMethod,
        amountInr: Int,
        transactionRef: String?,
        proofBase64: String?,
        notes: String?,
        customerConfirmed: Boolean
    ): Result<String> {
        var docPath = "payments"
        return try {
            requireUserId()
            require(amountInr >= 1) { "Amount must be at least ₹1." }
            val ref = db.collection("payments").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "bookingId" to booking.id,
                "workCode" to booking.displayWorkCode,
                "customerId" to booking.customerId,
                "customerName" to booking.customerName.take(80),
                "paymentType" to type.name,
                "method" to method.name,
                "amountInr" to amountInr.toLong(),
                "status" to if (type == PaymentType.ADVANCE_RAZORPAY) PaymentStatus.PENDING.name else PaymentStatus.AWAITING_VERIFICATION.name,
                "customerConfirmed" to customerConfirmed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            booking.technicianId?.let { payload["workerId"] = it }
            booking.technicianName?.let { payload["workerName"] = it.take(80) }
            transactionRef?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["transactionRef"] = it.take(120) }
            proofBase64?.takeIf { it.isNotBlank() }?.let { payload["proofBase64"] = it.take(220_000) }
            notes?.trim()?.takeIf { it.isNotEmpty() }?.let { payload["notes"] = it.take(600) }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmCustomerPaymentEvidence(
        payment: PaymentRecord,
        customerConfirmed: Boolean,
        transactionRef: String?,
        proofBase64: String?
    ): Result<Unit> {
        val path = "payments/${payment.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "customerConfirmed" to customerConfirmed,
                "status" to PaymentStatus.AWAITING_VERIFICATION.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            transactionRef?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["transactionRef"] = it.take(120) }
            proofBase64?.takeIf { it.isNotBlank() }?.let { updates["proofBase64"] = it.take(220_000) }
            db.collection("payments").document(payment.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyPayment(
        payment: PaymentRecord,
        newStatus: PaymentStatus,
        notes: String
    ): Result<Unit> {
        val path = "payments/${payment.id}"
        return try {
            val admin = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            val batch = db.batch()
            val payUpdates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "adminVerifiedByUid" to admin.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.isNotBlank()) payUpdates["notes"] = notes.trim().take(600)
            batch.update(db.collection("payments").document(payment.id), payUpdates)

            val bookingRef = db.collection("bookings").document(payment.bookingId)
            val bookingUpdates = mutableMapOf<String, Any>(
                "paymentStatus" to newStatus.name,
                "paymentMethod" to payment.method,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (payment.parsedType == PaymentType.ADVANCE_RAZORPAY && newStatus == PaymentStatus.SUCCESS) {
                bookingUpdates["confirmedAdvanceInr"] = payment.amountInr
            }
            batch.update(bookingRef, bookingUpdates)

            appendAuditLog(
                batch = batch,
                actorUid = admin.uid,
                actorEmail = admin.email.orEmpty(),
                action = "PAYMENT_${newStatus.name}",
                targetType = "payment",
                targetId = payment.id,
                summary = "${payment.workCode} ₹${payment.amountInr} (${payment.parsedMethod.label}) marked ${newStatus.label}."
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCustomerPayments(uid: String): Flow<List<PaymentRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("payments")
                .whereEqualTo("customerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, "payments") }
        )
    }

    fun observeWorkerPayments(uid: String): Flow<List<PaymentRecord>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("payments")
                .whereEqualTo("workerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, "payments") }
        )
    }

    fun observeAllPayments(): Flow<List<PaymentRecord>> = flow {
        requireUserId()
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, "payments") }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        requireUserId()
        emitAll(
            db.collection("auditLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .catch { handleStreamError(it, OperationType.LIST, "auditLogs") }
        )
    }

    private fun appendAuditLog(
        batch: com.google.firebase.firestore.WriteBatch,
        actorUid: String,
        actorEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        summary: String
    ) {
        val logRef = db.collection("auditLogs").document()
        batch.set(
            logRef,
            mapOf(
                "actorUid" to actorUid,
                "actorEmail" to actorEmail.take(120),
                "action" to action.take(80),
                "targetType" to targetType.take(40),
                "targetId" to targetId.take(128),
                "summary" to summary.take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }

    // --- VERIFIED CUSTOMER REVIEWS & STAR-BASED LEADERBOARD ---

    fun observeAllReviews(): Flow<List<WorkerReview>> = flow {
        requireUserId()
        emitAll(
            db.collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkerReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, "reviews") }
        )
    }

    fun observeVerifiedExperts(): Flow<List<ExpertProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("experts")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExpertProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { handleStreamError(it, OperationType.LIST, "experts") }
        )
    }

    suspend fun submitReview(
        booking: RepairBooking,
        rating: Int,
        feedback: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val workerId = booking.technicianId
        if (workerId.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("No assigned technician to review for this booking."))
        }
        if (booking.parsedStatus != BookingStatus.COMPLETED) {
            return Result.failure(IllegalArgumentException("Reviews can only be submitted after service completion."))
        }
        val cleanRating = rating.coerceIn(1, 5)
        val cleanFeedback = feedback.trim().take(600)
        val path = "reviews/${booking.id}"
        return try {
            val payload = mapOf(
                "bookingId" to booking.id,
                "workCode" to booking.displayWorkCode.take(40),
                "customerId" to uid,
                "customerName" to booking.customerName.trim().ifBlank { "Customer" }.take(80),
                "workerId" to workerId,
                "workerName" to (booking.technicianName ?: "Fixivo Expert").trim().take(80),
                "serviceCategory" to booking.deviceCategory,
                "rating" to cleanRating.toLong(),
                "feedback" to cleanFeedback,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("reviews").document(booking.id).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

