package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapFlowErrorMessage
import com.example.core.userFriendlyErrorMessage
import com.example.data.AdminReviewStatus
import com.example.data.FixivoRepository
import com.example.data.RepairBooking
import com.example.data.StaffMember
import com.example.data.StaffRole
import com.example.data.UserProfile
import com.example.data.VerificationRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: FixivoRepository
) : ViewModel() {

    val verificationsState: StateFlow<UiState<List<VerificationRequest>>> = repository
        .observeAllVerifications()
        .map<List<VerificationRequest>, UiState<List<VerificationRequest>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load verification queue.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val usersState: StateFlow<UiState<List<UserProfile>>> = repository
        .observeAllUsers()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load users.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val bookingsState: StateFlow<UiState<List<RepairBooking>>> = repository
        .observeAllBookings()
        .map<List<RepairBooking>, UiState<List<RepairBooking>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load bookings.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val staffState: StateFlow<UiState<List<StaffMember>>> = repository
        .observeAllStaff()
        .map<List<StaffMember>, UiState<List<StaffMember>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load staff team.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun submitReview(
        request: VerificationRequest,
        decision: AdminReviewStatus,
        notes: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.reviewVerification(
                requestId = request.id,
                applicantUid = request.userId,
                decision = decision,
                notes = notes
            )
            _isProcessing.value = false
            result.onSuccess {
                _message.value = "${request.applicantName} marked as ${decision.label}."
                onComplete()
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Failed to submit admin review.")
            }
        }
    }

    fun addStaff(email: String, displayName: String, role: StaffRole, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.addOrUpdateStaffMember(email, displayName, role)
            _isProcessing.value = false
            result.onSuccess {
                _message.value = "Added $email as ${role.label}."
                onComplete()
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not add staff member.")
            }
        }
    }

    fun updateStaffAccess(member: StaffMember, newRole: StaffRole, active: Boolean) {
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.updateStaffMemberAccess(member, newRole, active)
            _isProcessing.value = false
            result.onSuccess {
                val statusLabel = if (active) newRole.label else "Disabled"
                _message.value = "${member.displayName}: $statusLabel"
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not update staff access.")
            }
        }
    }

    fun removeStaff(member: StaffMember) {
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.removeStaffMember(member)
            _isProcessing.value = false
            result.onSuccess {
                _message.value = "Removed ${member.displayName} from staff team."
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not remove staff member.")
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

