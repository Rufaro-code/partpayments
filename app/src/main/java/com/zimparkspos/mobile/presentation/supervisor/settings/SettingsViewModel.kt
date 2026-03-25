package com.zimparkspos.mobile.presentation.supervisor.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.UpdateUserRequest
import com.zimparkspos.mobile.data.remote.dto.UserResponse
import com.zimparkspos.mobile.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

val ALL_PERMISSIONS = listOf(
    "CLOSE_SHIFT",
    "UPDATE_PRODUCT_PRICING",
    "ADD_PRODUCT",
    "LINK_BANKS",
    "UNLINK_BANKS"
)

data class SettingsUiState(
    val supervisor: UserResponse? = null,
    val selectedPermissions: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: UserRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    init {
        loadSupervisorProfile()
    }

    private fun loadSupervisorProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val stationId = sessionManager.getStationId() ?: ""
            val username = sessionManager.getUsername() ?: ""
            val users = repository.getUsers(stationId, role = "SUPERVISOR")
            val supervisor = users.find { it.username == username }
            _uiState.value = _uiState.value.copy(
                supervisor = supervisor,
                selectedPermissions = supervisor?.permissions ?: emptyList(),
                isLoading = false
            )
        }
    }

    fun onPermissionToggled(permission: String, enabled: Boolean) {
        val current = _uiState.value.selectedPermissions.toMutableList()
        if (enabled) {
            if (!current.contains(permission)) current.add(permission)
        } else {
            current.remove(permission)
        }
        _uiState.value = _uiState.value.copy(selectedPermissions = current)
    }

    // Update permissions call
    fun updatePermissions() {
        val supervisor = _uiState.value.supervisor ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isUpdating = true)
            when (val result = repository.updateUser(
                id = supervisor.id,
                request = UpdateUserRequest(
                    id = supervisor.id,
                    username = supervisor.username,
                    fullName = supervisor.fullName,
                    role = supervisor.role,
                    permissions = _uiState.value.selectedPermissions,
                    station = supervisor.station,
                    active = supervisor.active,
                    cellPhone = supervisor.cellPhone
                )
            )) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        successMessage = "Permissions updated successfully!"
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isUpdating = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            successMessage = null,
            errorMessage = null
        )
    }
}