package com.zimparkspos.mobile.presentation.operator.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCustomerRequest
import com.zimparkspos.mobile.data.repository.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddCustomerUiState(
    val name: String = "",
    val type: String = "INDIVIDUAL",
    val nationality: String = "",
    val phone: String = "",
    val email: String = "",
    val idNumber: String = "",
    val tin: String = "",
    val vatNumber: String = "",
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class AddCustomerViewModel @Inject constructor(
    private val repository: CustomerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCustomerUiState())
    val uiState: StateFlow<AddCustomerUiState> = _uiState

    fun onNameChange(v: String)       { _uiState.value = _uiState.value.copy(name = v) }
    fun onTypeChange(v: String)       { _uiState.value = _uiState.value.copy(type = v) }
    fun onNationalityChange(v: String){ _uiState.value = _uiState.value.copy(nationality = v) }
    fun onPhoneChange(v: String)      { _uiState.value = _uiState.value.copy(phone = v) }
    fun onEmailChange(v: String)      { _uiState.value = _uiState.value.copy(email = v) }
    fun onIdNumberChange(v: String)   { _uiState.value = _uiState.value.copy(idNumber = v) }
    fun onTinChange(v: String)        { _uiState.value = _uiState.value.copy(tin = v) }
    fun onVatNumberChange(v: String)  { _uiState.value = _uiState.value.copy(vatNumber = v) }

    fun save() {
        val s = _uiState.value
        // Required field validation
        if (s.name.isBlank())        { _uiState.value = s.copy(errorMessage = "Full name is required.");    return }
        if (s.nationality.isBlank()) { _uiState.value = s.copy(errorMessage = "Nationality is required.");  return }
        if (s.phone.isBlank())       { _uiState.value = s.copy(errorMessage = "Phone number is required."); return }

        // Phone format — only + and numeric values allowed
        if (!s.phone.trim().matches(Regex("^\\+?[0-9]+"))) {
            _uiState.value = s.copy(errorMessage = "Phone number can only contain + and numeric values.")
            return
        }

        // Email format — must contain @ and a domain if provided
        if (s.email.isNotBlank() && !s.email.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) {
            _uiState.value = s.copy(errorMessage = "Please enter a valid email address.")
            return
        }

        viewModelScope.launch {
            _uiState.value = s.copy(isLoading = true, errorMessage = null)

            val request = CreateCustomerRequest(
                name        = s.name.trim(),
                type        = s.type,
                nationality = s.nationality.trim(),
                phone       = s.phone.trim(),
                email       = s.email.trim(),
                idNumber    = s.idNumber.trim(),
                tin         = s.tin.trim(),
                vatNumber  = s.vatNumber.trim()
            )

            when (val result = repository.createCustomer(request)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoading      = false,
                    isSaved        = true,
                    successMessage = "Customer '${result.data.name}' created successfully."
                )
                is ApiResult.Error  -> _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = result.exception.message ?: "Failed to create customer."
                )
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }
}