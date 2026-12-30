package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.GeoPointData
import com.example.core.ImageUtils
import com.example.core.LocationHelper
import com.example.core.UiState
import com.example.core.unwrapFlowErrorMessage
import com.example.core.userFriendlyErrorMessage
import com.example.data.AiDocumentVerifier
import com.example.data.AiVerificationResult
import com.example.data.BookingStatus
import com.example.data.DocumentType
import com.example.data.FixivoRepository
import com.example.data.RepairBooking
import com.example.data.UserRole
import com.example.data.VerificationRequest
import com.example.data.VerificationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TechnicianViewModel(
    private val repository: FixivoRepository,
    private val verifier: AiDocumentVerifier,
    private val technicianId: String
) : ViewModel() {

    val verificationsState: StateFlow<UiState<List<VerificationRequest>>> = repository
        .observeMyVerifications(technicianId)
        .map<List<VerificationRequest>, UiState<List<VerificationRequest>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load verification history.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val openJobsState: StateFlow<UiState<List<RepairBooking>>> = repository
        .observeOpenBookings()
        .map<List<RepairBooking>, UiState<List<RepairBooking>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load open jobs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val myJobsState: StateFlow<UiState<List<RepairBooking>>> = repository
        .observeTechnicianBookings(technicianId)
        .map<List<RepairBooking>, UiState<List<RepairBooking>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load assigned jobs.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    private val _aiScanState = MutableStateFlow<UiState<AiVerificationResult>>(UiState.Idle)
    val aiScanState: StateFlow<UiState<AiVerificationResult>> = _aiScanState.asStateFlow()

    private val _activeBroadcastBookingId = MutableStateFlow<String?>(null)
    val activeBroadcastBookingId: StateFlow<String?> = _activeBroadcastBookingId.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var broadcastJob: Job? = null
    private var aiScanJob: Job? = null

    fun submitDocumentForAiVerification(
        context: Context,
        imageUri: Uri,
        documentType: DocumentType,
        applicantName: String,
        applicantEmail: String,
        specialty: String?
    ) {
        if (aiScanJob?.isActive == true) {
            _message.value = "A verification scan is already in progress."
            return
        }
        aiScanJob = viewModelScope.launch {
            _aiScanState.value = UiState.Streaming("Preparing document image...")
            val prepared = ImageUtils.loadAndPrepareDocument(context, imageUri)
                .getOrElse { err ->
                    _aiScanState.value = UiState.Error(
                        userFriendlyErrorMessage(err, "Could not load selected image.")
                    )
                    return@launch
                }

            // Explicitly upgrade CUSTOMER -> TECHNICIAN only when submitting credentials
            repository.createOrEnsureUserProfile(UserRole.TECHNICIAN, specialty)
                .getOrElse { err ->
                    prepared.analysisBitmap.recycle()
                    _aiScanState.value = UiState.Error(
                        userFriendlyErrorMessage(err, "Could not prepare expert profile.")
                    )
                    return@launch
                }

            val createdRequestId = repository.createVerificationRequest(
                applicantName = applicantName,
                applicantEmail = applicantEmail,
                documentType = documentType,
                thumbnailBase64 = prepared.thumbnailBase64
            ).getOrElse { err ->
                prepared.analysisBitmap.recycle()
                _aiScanState.value = UiState.Error(
                    userFriendlyErrorMessage(err, "Could not create verification request.")
                )
                return@launch
            }

            repository.updateUserVerificationStatus(
                targetUid = technicianId,
                status = VerificationStatus.PENDING_AI,
                specialty = specialty
            ).onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not update status to AI scanning.")
            }

            val aiResult = verifier.verifyDocument(
                bitmap = prepared.analysisBitmap,
                expectedDocumentType = documentType,
                applicantName = applicantName,
                onStatusUpdate = { status ->
                    _aiScanState.value = UiState.Streaming(status)
                }
            )
            prepared.analysisBitmap.recycle()

            aiResult.onSuccess { report ->
                val saveResult = repository.saveAiVerificationResult(createdRequestId, report)
                if (saveResult.isFailure) {
                    val saveErr = saveResult.exceptionOrNull()!!
                    _aiScanState.value = UiState.Error(
                        userFriendlyErrorMessage(saveErr, "AI finished, but saving the report failed. Please retry.")
                    )
                    return@onSuccess
                }
                repository.updateUserVerificationStatus(technicianId, VerificationStatus.PENDING_ADMIN)
                    .onFailure { err ->
                        _message.value = userFriendlyErrorMessage(err, "Report saved, but status sync failed.")
                    }
                _aiScanState.value = UiState.Success(report)
                _message.value = "AI verification complete! Sent to admin for final approval."
            }.onFailure { err ->
                val errorText = userFriendlyErrorMessage(err, "AI document scan failed. Please retry.")
                repository.markAiVerificationFailed(createdRequestId, errorText)
                repository.updateUserVerificationStatus(technicianId, VerificationStatus.PENDING_ADMIN)
                _aiScanState.value = UiState.Error(errorText)
            }
        }
    }

    fun resetAiScanState() {
        _aiScanState.value = UiState.Idle
    }

    fun toggleOnline(online: Boolean, location: GeoPointData? = null) {
        viewModelScope.launch {
            val result = repository.updateTechnicianOnline(
                online = online,
                lat = location?.latitude,
                lng = location?.longitude
            )
            result.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Failed to update availability.")
            }
        }
    }

    fun acceptJob(
        booking: RepairBooking,
        technicianName: String,
        currentLocation: GeoPointData?
    ) {
        viewModelScope.launch {
            val eta = currentLocation?.let {
                LocationHelper.estimateEtaMinutes(
                    it.latitude,
                    it.longitude,
                    booking.customerLat,
                    booking.customerLng
                )
            }
            val result = repository.acceptBooking(
                booking = booking,
                technicianName = technicianName,
                techLat = currentLocation?.latitude,
                techLng = currentLocation?.longitude,
                etaMinutes = eta
            )
            result.onSuccess {
                _message.value = "Job accepted! Head over to start tracking."
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(
                    err,
                    "Could not accept job. Ensure your account is verified."
                )
            }
        }
    }

    fun advanceStage(
        booking: RepairBooking,
        nextStatus: BookingStatus,
        currentLocation: GeoPointData? = null
    ) {
        viewModelScope.launch {
            val note = when (nextStatus) {
                BookingStatus.EN_ROUTE -> "Technician is en route to your location"
                BookingStatus.DIAGNOSING -> "Arrived and running hardware diagnostics"
                BookingStatus.REPAIRING -> "Repair in progress"
                BookingStatus.COMPLETED -> "Repair completed and quality checked"
                else -> "Status updated to ${nextStatus.label}"
            }
            val eta = if (nextStatus == BookingStatus.COMPLETED) {
                0
            } else {
                currentLocation?.let {
                    LocationHelper.estimateEtaMinutes(
                        it.latitude,
                        it.longitude,
                        booking.customerLat,
                        booking.customerLng
                    )
                }
            }
            val result = repository.advanceBookingStatus(
                booking = booking,
                newStatus = nextStatus,
                note = note,
                techLat = currentLocation?.latitude,
                techLng = currentLocation?.longitude,
                etaMinutes = eta
            )
            result.onSuccess {
                if (nextStatus == BookingStatus.COMPLETED) {
                    stopLocationBroadcast()
                }
                _message.value = "Updated to ${nextStatus.label}"
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Failed to update job status.")
            }
        }
    }

    fun startLocationBroadcast(context: Context, booking: RepairBooking) {
        stopLocationBroadcast()
        _activeBroadcastBookingId.value = booking.id
        broadcastJob = viewModelScope.launch {
            try {
                var tickCount = 0
                LocationHelper.observeLocationUpdates(context.applicationContext, intervalMs = 5_000L)
                    .collect { point ->
                        val eta = LocationHelper.estimateEtaMinutes(
                            point.latitude,
                            point.longitude,
                            booking.customerLat,
                            booking.customerLng
                        )
                        repository.updateLiveTechLocation(
                            bookingId = booking.id,
                            techLat = point.latitude,
                            techLng = point.longitude,
                            etaMinutes = eta
                        )
                        // Throttle redundant /users + /experts profile writes to every 3rd GPS tick
                        if (tickCount % 3 == 0) {
                            repository.updateTechnicianOnline(true, point.latitude, point.longitude)
                        }
                        tickCount++
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _message.value = "Live GPS stopped: ${userFriendlyErrorMessage(e, "Location permission required.")}"
                _activeBroadcastBookingId.value = null
            }
        }
        _message.value = "Sharing live GPS location on map."
    }

    fun stopLocationBroadcast() {
        broadcastJob?.cancel()
        broadcastJob = null
        _activeBroadcastBookingId.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    override fun onCleared() {
        stopLocationBroadcast()
        super.onCleared()
    }
}

