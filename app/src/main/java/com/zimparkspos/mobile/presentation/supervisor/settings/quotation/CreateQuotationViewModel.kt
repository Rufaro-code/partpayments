package com.zimparkspos.mobile.presentation.supervisor.settings.quotation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateQuotationRequest
import com.zimparkspos.mobile.data.remote.dto.QuotationItemDto
import com.zimparkspos.mobile.data.repository.QuotationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject

data class QuotationItemInput(
    val descr    : String = "",
    val unitPrice: String = "",
    val quantity : String = "",
    val hsCode   : String = ""
)

data class CreateQuotationUiState(
    val ref         : String                  = "",
    val customerName: String                  = "",
    val expiryDate  : String                  = "",
    val notes       : String                  = "",
    val items       : List<QuotationItemInput> = listOf(QuotationItemInput()),
    val total       : String                  = "",
    val isSaving    : Boolean                 = false,
    val success     : Boolean                 = false,
    val error       : String?                 = null
)

@HiltViewModel
class CreateQuotationViewModel @Inject constructor(
    private val repository    : QuotationRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateQuotationUiState())
    val uiState: StateFlow<CreateQuotationUiState> = _uiState

    fun onRefChange(v: String)          { update { copy(ref = v, error = null) } }
    fun onCustomerNameChange(v: String) { update { copy(customerName = v) } }
    fun onExpiryDateChange(v: String)   { update { copy(expiryDate = v) } }
    fun onNotesChange(v: String)        { update { copy(notes = v) } }

    fun onItemDescrChange(index: Int, v: String)     = updateItem(index) { copy(descr = v) }
    fun onItemUnitPriceChange(index: Int, v: String) = updateItem(index) { copy(unitPrice = v) }
    fun onItemQtyChange(index: Int, v: String)       = updateItem(index) { copy(quantity = v) }
    fun onItemHsCodeChange(index: Int, v: String)    = updateItem(index) { copy(hsCode = v) }

    fun addItem() {
        update { copy(items = items + QuotationItemInput()) }
        recalcTotal()
    }

    fun removeItem(index: Int) {
        if (_uiState.value.items.size <= 1) return
        update { copy(items = items.toMutableList().also { it.removeAt(index) }) }
        recalcTotal()
    }

    fun save() {
        val state = _uiState.value

        // ── Validation ────────────────────────────────────────────────────────
        if (state.ref.isBlank()) {
            update { copy(error = "Quotation reference is required.") }
            return
        }
        if (state.items.any { it.descr.isBlank() }) {
            update { copy(error = "Item description is required for all line items.") }
            return
        }
        if (state.items.any {
                it.unitPrice.toBigDecimalOrNull() == null ||
                        (it.unitPrice.toBigDecimalOrNull() ?: BigDecimal.ZERO) <= BigDecimal.ZERO
            }) {
            update { copy(error = "Enter a valid unit price.") }
            return
        }
        if (state.items.any {
                it.quantity.toIntOrNull() == null ||
                        (it.quantity.toIntOrNull() ?: 0) < 1
            }) {
            update { copy(error = "Quantity must be at least 1 for all items.") }
            return
        }

        // ── Submit ────────────────────────────────────────────────────────────
        viewModelScope.launch(Dispatchers.IO) {
            update { copy(isSaving = true, error = null) }

            val stationId = sessionManager.getStationId()
            val today     = LocalDate.now().toString()

            val itemDtos = state.items.map { item ->
                val price = item.unitPrice.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val qty   = item.quantity.toIntOrNull() ?: 1
                QuotationItemDto(
                    descr       = item.descr,
                    productCode = null,
                    hsCode      = item.hsCode.ifBlank { "99001000" },
                    quantity    = qty,
                    unitPrice   = price,
                    totalPrice  = (price * qty.toBigDecimal()).setScale(2, RoundingMode.HALF_UP)
                )
            }

            val request = CreateQuotationRequest(
                ref           = state.ref.trim(),
                customerName  = state.customerName.ifBlank { null },
                customerId    = null,
                currency      = "USD",
                quotationDate = today,
                expiryDate    = state.expiryDate.ifBlank { null },
                notes         = state.notes.ifBlank { null },
                stationId     = stationId,
                items         = itemDtos
            )

            when (val result = repository.create(request)) {
                is ApiResult.Success -> update { copy(isSaving = false, success = true) }
                is ApiResult.Error   -> update {
                    copy(
                        isSaving = false,
                        error    = sanitizeApiError(result.exception.message)
                    )
                }
                else -> update { copy(isSaving = false) }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun sanitizeApiError(raw: String?): String {
        if (raw == null) return "Failed to save quotation. Please try again."
        val technical = listOf("SQL", "constraint", "violates", "could not",
            "null value", "execute statement", "JDBC", "hibernate")
        return if (technical.any { raw.contains(it, ignoreCase = true) })
            "Failed to save quotation. Please check your inputs and try again."
        else
            raw
    }

    private fun updateItem(index: Int, block: QuotationItemInput.() -> QuotationItemInput) {
        val items = _uiState.value.items.toMutableList()
        if (index < items.size) {
            items[index] = items[index].block()
            update { copy(items = items) }
            recalcTotal()
        }
    }

    private fun recalcTotal() {
        val total = _uiState.value.items.sumOf { item ->
            val price = item.unitPrice.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val qty   = item.quantity.toIntOrNull() ?: 1
            price * qty.toBigDecimal()
        }.setScale(2, RoundingMode.HALF_UP)
        update { copy(total = total.toPlainString()) }
    }

    private fun update(block: CreateQuotationUiState.() -> CreateQuotationUiState) {
        _uiState.value = _uiState.value.block()
    }
}