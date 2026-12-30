package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ImageUtils
import com.example.core.UiState
import com.example.core.unwrapFlowErrorMessage
import com.example.core.userFriendlyErrorMessage
import com.example.data.AiDocumentVerifier
import com.example.data.DeviceCategory
import com.example.data.FIXIVO_ADVANCE_FEE_INR
import com.example.data.FixivoRepository
import com.example.data.FixivoWorkflowRepository
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.PaymentType
import com.example.data.RepairBooking
import com.example.data.UserRole
import com.example.data.WorkerApplication
import com.example.data.WorkerApplicationStatus
import com.example.data.WorkerBankAccount
import com.example.data.AuditLogEntry
import com.example.data.ExpertProfile
import com.example.data.WorkerReview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WorkerWorkflowViewModel(
    private val coreRepository: FixivoRepository,
    private val workflowRepository: FixivoWorkflowRepository,
    private val aiVerifier: AiDocumentVerifier,
    private val workerUid: String
) : ViewModel() {

    val applicationState: StateFlow<UiState<WorkerApplication?>> = workflowRepository
        .observeMyWorkerApplication(workerUid)
        .map<WorkerApplication?, UiState<WorkerApplication?>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load worker application."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val bankState: StateFlow<WorkerBankAccount?> = workflowRepository
        .observeWorkerBankAccount(workerUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> = workflowRepository
        .observeWorkerPayments(workerUid)
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load payment records."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val reviewsState: StateFlow<UiState<List<WorkerReview>>> = workflowRepository
        .observeAllReviews()
        .map<List<WorkerReview>, UiState<List<WorkerReview>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load reviews."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val expertsState: StateFlow<UiState<List<ExpertProfile>>> = workflowRepository
        .observeVerifiedExperts()
        .map<List<ExpertProfile>, UiState<List<ExpertProfile>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load experts."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    private val _submitStatus = MutableStateFlow<UiState<String>>(UiState.Idle)
    val submitStatus: StateFlow<UiState<String>> = _submitStatus.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var submitJob: Job? = null

    fun submitApplication(
        context: Context,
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
        bankHolderName: String,
        bankAccountNumber: String,
        bankIfscCode: String,
        bankName: String,
        existing: WorkerApplication?
    ) {
        if (submitJob?.isActive == true) {
            _actionMessage.value = "Submission is already processing."
            return
        }
        submitJob = viewModelScope.launch {
            _submitStatus.value = UiState.Streaming("Preparing & validating documents...")

            val profileImg = profilePhotoUri?.let { ImageUtils.loadAndPrepareDocument(context, it).getOrNull() }
            val idImg = idProofUri?.let {
                ImageUtils.loadAndPrepareDocument(context, it).getOrElse { err ->
                    profileImg?.analysisBitmap?.recycle()
                    _submitStatus.value = UiState.Error(userFriendlyErrorMessage(err, "Could not load Identity Proof image."))
                    return@launch
                }
            }
            val addressImg = addressProofUri?.let { ImageUtils.loadAndPrepareDocument(context, it).getOrNull() }
            val certImg = certProofUri?.let { ImageUtils.loadAndPrepareDocument(context, it).getOrNull() }

            val idBase64 = idImg?.thumbnailBase64 ?: existing?.idProofBase64
            if (idBase64.isNullOrBlank()) {
                profileImg?.analysisBitmap?.recycle()
                addressImg?.analysisBitmap?.recycle()
                certImg?.analysisBitmap?.recycle()
                _submitStatus.value = UiState.Error("Please upload your Identity Proof document.")
                return@launch
            }

            try {
                // Upgrade CUSTOMER -> TECHNICIAN explicitly only on application submission
                coreRepository.createOrEnsureUserProfile(UserRole.TECHNICIAN, skills.joinToString(", "))
                    .getOrElse { err ->
                        _submitStatus.value = UiState.Error(userFriendlyErrorMessage(err, "Could not prepare worker profile."))
                        return@launch
                    }

                _submitStatus.value = UiState.Streaming("Saving registration & bank details securely...")
                val appId = workflowRepository.submitWorkerApplication(
                    fullName = fullName,
                    contactNumber = contactNumber,
                    email = email,
                    address = address,
                    yearsExperience = yearsExperience,
                    category = category,
                    skills = skills,
                    profilePhotoBase64 = profileImg?.thumbnailBase64 ?: existing?.profilePhotoBase64,
                    idProofBase64 = idBase64,
                    addressProofBase64 = addressImg?.thumbnailBase64 ?: existing?.addressProofBase64,
                    certProofBase64 = certImg?.thumbnailBase64 ?: existing?.certProofBase64,
                    bankHolderName = bankHolderName,
                    bankAccountNumber = bankAccountNumber,
                    bankIfscCode = bankIfscCode,
                    bankName = bankName,
                    existing = existing
                ).getOrElse { err ->
                    _submitStatus.value = UiState.Error(userFriendlyErrorMessage(err, "Could not submit application."))
                    return@launch
                }

                // Run advisory AI matching on uploaded document bitmaps if available
                val analysisIdBitmap = idImg?.analysisBitmap
                if (analysisIdBitmap != null) {
                    _submitStatus.value = UiState.Streaming("Running AI document matching analysis...")
                    val aiResult = aiVerifier.verifyWorkerApplication(
                        idProofBitmap = analysisIdBitmap,
                        addressProofBitmap = addressImg?.analysisBitmap,
                        certificateBitmap = certImg?.analysisBitmap,
                        fullName = fullName,
                        address = address,
                        serviceCategory = category,
                        skills = skills,
                        yearsExperience = yearsExperience,
                        onStatusUpdate = { _submitStatus.value = UiState.Streaming(it) }
                    )
                    aiResult.onSuccess { report ->
                        workflowRepository.saveWorkerAiReport(workerUid, report, existing?.history.orEmpty())
                    }.onFailure { err ->
                        workflowRepository.markWorkerAiFailed(
                            workerUid,
                            userFriendlyErrorMessage(err, "AI analysis unavailable — queued for manual admin review."),
                            existing?.history.orEmpty()
                        )
                    }
                } else {
                    workflowRepository.markWorkerAiFailed(
                        workerUid,
                        "Updated without new ID image — routed for manual admin verification.",
                        existing?.history.orEmpty()
                    )
                }

                _submitStatus.value = UiState.Success(appId)
                _actionMessage.value = "Application $appId submitted! Awaiting manual admin approval."
            } finally {
                profileImg?.analysisBitmap?.recycle()
                idImg?.analysisBitmap?.recycle()
                addressImg?.analysisBitmap?.recycle()
                certImg?.analysisBitmap?.recycle()
            }
        }
    }

    fun requestCustomerCompletion(booking: RepairBooking) {
        viewModelScope.launch {
            workflowRepository.requestCustomerCompletionConfirmation(booking)
                .onSuccess { _actionMessage.value = "Requested customer to confirm completion using their 6-digit OTP." }
                .onFailure { _actionMessage.value = userFriendlyErrorMessage(it, "Could not send completion request.") }
        }
    }

    fun submitFinalBill(
        booking: RepairBooking,
        serviceFee: Int,
        additional: Int,
        materials: Int,
        discount: Int,
        notes: String,
        method: PaymentMethod
    ) {
        viewModelScope.launch {
            workflowRepository.submitFinalBill(booking, serviceFee, additional, materials, discount, notes, method)
                .onSuccess { total ->
                    _actionMessage.value = "Digital invoice generated (₹$total). Ready for payment verification."
                }
                .onFailure { _actionMessage.value = userFriendlyErrorMessage(it, "Could not submit final bill.") }
        }
    }

    fun recordCollection(
        context: Context,
        booking: RepairBooking,
        method: PaymentMethod,
        amountInr: Int,
        transactionRef: String?,
        proofUri: Uri?,
        notes: String?
    ) {
        viewModelScope.launch {
            val proofBase64 = proofUri?.let {
                val processed = ImageUtils.loadAndPrepareDocument(context, it).getOrNull()
                val encoded = processed?.thumbnailBase64
                processed?.analysisBitmap?.recycle()
                encoded
            }
            val type = if (method == PaymentMethod.CASH) PaymentType.FINAL_CASH else PaymentType.FINAL_UPI
            workflowRepository.recordPaymentClaim(
                booking = booking,
                type = type,
                method = method,
                amountInr = amountInr,
                transactionRef = transactionRef,
                proofBase64 = proofBase64,
                notes = notes,
                customerConfirmed = false
            ).onSuccess {
                _actionMessage.value = if (method == PaymentMethod.CASH) {
                    "Cash collection recorded (₹$amountInr). Awaiting customer & admin confirmation."
                } else {
                    "UPI record submitted (₹$amountInr). Awaiting admin verification."
                }
            }.onFailure { _actionMessage.value = userFriendlyErrorMessage(it, "Could not record payment.") }
        }
    }

    fun resetSubmitStatus() {
        _submitStatus.value = UiState.Idle
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}

class CustomerWorkflowViewModel(
    private val workflowRepository: FixivoWorkflowRepository,
    private val customerId: String
) : ViewModel() {

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> = workflowRepository
        .observeCustomerPayments(customerId)
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load payment history."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val reviewsState: StateFlow<UiState<List<WorkerReview>>> = workflowRepository
        .observeAllReviews()
        .map<List<WorkerReview>, UiState<List<WorkerReview>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load reviews."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val expertsState: StateFlow<UiState<List<ExpertProfile>>> = workflowRepository
        .observeVerifiedExperts()
        .map<List<ExpertProfile>, UiState<List<ExpertProfile>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Could not load experts."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun observeBookingOtp(bookingId: String) = workflowRepository.observeBookingSecret(bookingId)

    fun confirmCompletionOtp(booking: RepairBooking, enteredOtp: String, expectedOtp: String) {
        viewModelScope.launch {
            workflowRepository.confirmCompletionWithOtp(booking, enteredOtp, expectedOtp)
                .onSuccess { _message.value = "Service completion confirmed! Final invoice is now unlocked." }
                .onFailure { _message.value = userFriendlyErrorMessage(it, "Invalid completion OTP.") }
        }
    }

    fun recordAdvanceRazorpayIntent(booking: RepairBooking) {
        viewModelScope.launch {
            workflowRepository.recordPaymentClaim(
                booking = booking,
                type = PaymentType.ADVANCE_RAZORPAY,
                method = PaymentMethod.RAZORPAY,
                amountInr = FIXIVO_ADVANCE_FEE_INR,
                transactionRef = null,
                proofBase64 = null,
                notes = "Razorpay advance order intent created — awaiting live backend signature verification",
                customerConfirmed = false
            ).onSuccess {
                _message.value = "Advance payment request (₹$FIXIVO_ADVANCE_FEE_INR) logged. Connect backend Razorpay keys to complete live checkout."
            }.onFailure { _message.value = userFriendlyErrorMessage(it, "Could not log advance payment.") }
        }
    }

    fun confirmCashPaid(payment: PaymentRecord) {
        viewModelScope.launch {
            workflowRepository.confirmCustomerPaymentEvidence(
                payment = payment,
                customerConfirmed = true,
                transactionRef = payment.transactionRef,
                proofBase64 = null
            ).onSuccess { _message.value = "Cash payment confirmed! Awaiting final admin review." }
                .onFailure { _message.value = userFriendlyErrorMessage(it, "Could not confirm cash payment.") }
        }
    }

    fun submitUpiProof(
        context: Context,
        booking: RepairBooking,
        existingPayment: PaymentRecord?,
        amountInr: Int,
        utrReference: String,
        proofUri: Uri?
    ) {
        viewModelScope.launch {
            val proofBase64 = proofUri?.let {
                val processed = ImageUtils.loadAndPrepareDocument(context, it).getOrNull()
                val encoded = processed?.thumbnailBase64
                processed?.analysisBitmap?.recycle()
                encoded
            }
            val result = if (existingPayment != null) {
                workflowRepository.confirmCustomerPaymentEvidence(
                    payment = existingPayment,
                    customerConfirmed = true,
                    transactionRef = utrReference,
                    proofBase64 = proofBase64
                )
            } else {
                workflowRepository.recordPaymentClaim(
                    booking = booking,
                    type = PaymentType.FINAL_UPI,
                    method = PaymentMethod.UPI,
                    amountInr = amountInr,
                    transactionRef = utrReference,
                    proofBase64 = proofBase64,
                    notes = "Customer uploaded UPI proof for admin verification",
                    customerConfirmed = true
                ).map { }
            }
            result.onSuccess {
                _message.value = "UPI payment proof submitted! Admin will verify before marking Paid."
            }.onFailure { _message.value = userFriendlyErrorMessage(it, "Could not upload UPI proof.") }
        }
    }

    fun submitReview(booking: RepairBooking, rating: Int, feedback: String) {
        viewModelScope.launch {
            workflowRepository.submitReview(booking, rating, feedback)
                .onSuccess { _message.value = "Thank you for rating ${booking.technicianName ?: "your expert"} ($rating★)!" }
                .onFailure { _message.value = userFriendlyErrorMessage(it, "Could not submit your review.") }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

class AdminWorkflowViewModel(
    private val workflowRepository: FixivoWorkflowRepository
) : ViewModel() {

    val applicationsState: StateFlow<UiState<List<WorkerApplication>>> = workflowRepository
        .observeAllWorkerApplications()
        .map<List<WorkerApplication>, UiState<List<WorkerApplication>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Failed to load worker applications."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> = workflowRepository
        .observeAllPayments()
        .map<List<PaymentRecord>, UiState<List<PaymentRecord>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Failed to load payments."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> = workflowRepository
        .observeAuditLogs()
        .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Failed to load audit log."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val reviewsState: StateFlow<UiState<List<WorkerReview>>> = workflowRepository
        .observeAllReviews()
        .map<List<WorkerReview>, UiState<List<WorkerReview>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Failed to load reviews."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val expertsState: StateFlow<UiState<List<ExpertProfile>>> = workflowRepository
        .observeVerifiedExperts()
        .map<List<ExpertProfile>, UiState<List<ExpertProfile>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFlowErrorMessage(it, "Failed to load experts."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun observeBankAccount(uid: String) = workflowRepository.observeWorkerBankAccount(uid)

    fun reviewWorker(
        app: WorkerApplication,
        decision: WorkerApplicationStatus,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            workflowRepository.reviewWorkerApplication(app, decision, notes)
                .onSuccess {
                    _message.value = "${app.fullName} updated to ${decision.label}."
                    onComplete()
                }
                .onFailure { _message.value = userFriendlyErrorMessage(it, "Could not update worker application.") }
            _isProcessing.value = false
        }
    }

    fun verifyPayment(payment: PaymentRecord, status: PaymentStatus, notes: String) {
        viewModelScope.launch {
            _isProcessing.value = true
            workflowRepository.adminVerifyPayment(payment, status, notes)
                .onSuccess { _message.value = "Payment ₹${payment.amountInr} marked ${status.label}." }
                .onFailure { _message.value = userFriendlyErrorMessage(it, "Could not update payment status.") }
            _isProcessing.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
