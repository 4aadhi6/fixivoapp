package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapFlowErrorMessage
import com.example.core.userFriendlyErrorMessage
import com.example.data.FixivoRepository
import com.example.data.UserProfile
import com.example.data.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: FixivoRepository,
    private val userId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(userId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFlowErrorMessage(error, "Unable to load profile.")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _isSavingRole = MutableStateFlow(false)
    val isSavingRole: StateFlow<Boolean> = _isSavingRole.asStateFlow()

    fun completeOnboarding(role: UserRole, specialty: String?) {
        viewModelScope.launch {
            _isSavingRole.value = true
            _actionError.value = null
            val result = repository.createOrEnsureUserProfile(role, specialty)
            _isSavingRole.value = false
            result.onFailure { err ->
                _actionError.value = userFriendlyErrorMessage(err, "Failed to save profile.")
            }
        }
    }

    fun clearError() {
        _actionError.value = null
    }
}

