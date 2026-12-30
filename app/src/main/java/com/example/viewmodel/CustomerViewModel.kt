package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapFlowErrorMessage
import com.example.core.userFriendlyErrorMessage
import com.example.data.DeviceCategory
import com.example.data.ExpertProfile
import com.example.data.FixivoRepository
import com.example.data.RepairBooking
import com.example.data.RepairUrgency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomerViewModel(
    private val repository: FixivoRepository,
    private val customerId: String
) : ViewModel() {

    val bookingsState: StateFlow<UiState<List<RepairBooking>>> = repository
        .observeCustomerBookings(customerId)
        .map<List<RepairBooking>, UiState<List<RepairBooking>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load repair bookings.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val expertsState: StateFlow<UiState<List<ExpertProfile>>> = repository
        .observeVerifiedExperts()
        .map<List<ExpertProfile>, UiState<List<ExpertProfile>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Failed to load verified experts.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    private val _selectedCategory = MutableStateFlow(DeviceCategory.ELECTRICAL)
    val selectedCategory: StateFlow<DeviceCategory> = _selectedCategory.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun selectCategory(category: DeviceCategory) {
        _selectedCategory.value = category
    }

    fun submitBooking(
        customerName: String,
        category: DeviceCategory,
        deviceModel: String,
        issueDescription: String,
        urgency: RepairUrgency,
        addressLabel: String,
        lat: Double,
        lng: Double,
        onCreated: (String) -> Unit
    ) {
        if (deviceModel.isBlank()) {
            _message.value = "Enter your device model to continue."
            return
        }
        if (issueDescription.trim().length < 3) {
            _message.value = "Describe the repair issue briefly."
            return
        }
        if (addressLabel.trim().length < 2) {
            _message.value = "Enter a valid service address."
            return
        }

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createBooking(
                customerName = customerName,
                category = category,
                deviceModel = deviceModel,
                issueDescription = issueDescription,
                urgency = urgency,
                addressLabel = addressLabel,
                customerLat = lat,
                customerLng = lng
            )
            _isSubmitting.value = false
            result.onSuccess { id ->
                _message.value = "Repair booked! Live tracking is now active."
                onCreated(id)
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not create booking.")
            }
        }
    }

    fun cancelBooking(booking: RepairBooking) {
        viewModelScope.launch {
            val result = repository.cancelBooking(booking)
            result.onSuccess {
                _message.value = "Repair request cancelled."
            }.onFailure { err ->
                _message.value = userFriendlyErrorMessage(err, "Could not cancel booking.")
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

