package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: TransactionResponse? = null,
    val isFetchingFiscal: Boolean = false,
    val isReceiptPrinted: Boolean = false,
    val isTicketsPrinted: Boolean = false,
    val entryTickets: List<EntryTransactionResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isVoiding: Boolean = false,
    val showVoidDialog: Boolean = false,
    val voidReason: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showCreditNoteSheet: Boolean = false,
    val creditNoteReason: String = "",
    val creditNoteNoticeDate: String = "",
    val isIssuingCreditNote: Boolean = false
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val creditNoteRepository: CreditNoteRepository,
    private val sessionManager: SessionManager,
    private val devicePreferences: DevicePreferences,
    private val printerManager: PrinterManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState

    fun loadTransaction(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getTransaction(ref)) {
                is ApiResult.Success -> {
                    val txn = result.data
                    val needsFiscal = devicePreferences.isFiscalizationEnabled() && !hasFiscalData(txn)
                    // Show transaction immediately — do not block UI on fiscal polling
                    _uiState.value = _uiState.value.copy(
                        transaction      = txn,
                        isLoading        = false,
                        isFetchingFiscal = needsFiscal,
                        isReceiptPrinted = devicePreferences.isReceiptPrinted(ref),
                        isTicketsPrinted = devicePreferences.isEntryTicketsPrinted(ref)
                    )
                    if (txn.hasEntry == true) loadEntryTickets(ref)
                    // Background fiscal poll — updates screen silently when data arrives
                    if (needsFiscal) {
                        viewModelScope.launch {
                            val withFiscal = retryFiscalDataFetch(ref, txn)
                            _uiState.value = _uiState.value.copy(
                                isFetchingFiscal = false,
                                transaction      = withFiscal
                            )
                        }
                    }
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading    = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    private fun loadEntryTickets(ref: String) {
        viewModelScope.launch {
            when (val result = repository.getEntryTickets(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(entryTickets = result.data)
                }
                else -> {}
            }
        }
    }

    fun showVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = true)
    }

    fun dismissVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = false, voidReason = "")
    }

    /** Retry fetching transaction if fiscal fields are null (backend race condition workaround).
     *  Uses exponential backoff: 200ms, 400ms, 800ms, 1600ms, 3200ms (max 10 retries).
     *  Total max wait: ~12+ seconds.  */
    private suspend fun retryFiscalDataFetch(txRef: String, initial: TransactionResponse): TransactionResponse {
        if (!devicePreferences.isFiscalizationEnabled()) return initial
        if (hasFiscalData(initial)) return initial

        var attempt = 0
        var current = initial
        val maxRetries = 5
        var delayMs = 500L

        while (attempt < maxRetries && !hasFiscalData(current)) {
            delay(delayMs)
            when (val refetch = repository.getTransaction(txRef)) {
                is ApiResult.Success -> current = refetch.data
                else -> {}
            }
            delayMs = minOf(delayMs * 2, 3000L)
            attempt++
        }

        return current
    }

    private fun hasFiscalData(tx: TransactionResponse): Boolean {
        val receipt = tx.receipt ?: return false
        // Terminal states: backend already made its decision — stop polling
        if (receipt.fiscalStatus == "SUCCESS" || receipt.fiscalStatus == "FAILED") return true
        return !receipt.fiscalDay.isNullOrBlank() ||
                !receipt.fiscalVerificationCode.isNullOrBlank() ||
                receipt.fiscalReceiptId != null ||
                !receipt.fiscalOperationId.isNullOrBlank()
    }

    fun onVoidReasonChange(reason: String) {
        _uiState.value = _uiState.value.copy(voidReason = reason)
    }

    fun voidTransaction() {
        val ref = _uiState.value.transaction?.ref ?: return
        val reason = _uiState.value.voidReason
        if (reason.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a reason for voiding.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isVoiding = true, showVoidDialog = false)
            val username = sessionManager.getUsername() ?: ""
            when (val result = repository.voidTransaction(ref, reason, username)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isVoiding = false,
                        transaction = result.data,
                        successMessage = "Transaction voided successfully."
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isVoiding = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun showCreditNoteSheet() {
        _uiState.value = _uiState.value.copy(showCreditNoteSheet = true)
    }

    fun dismissCreditNoteSheet() {
        _uiState.value = _uiState.value.copy(
            showCreditNoteSheet = false,
            creditNoteReason = "",
            creditNoteNoticeDate = ""
        )
    }

    fun onCreditNoteReasonChange(reason: String) {
        _uiState.value = _uiState.value.copy(creditNoteReason = reason)
    }

    fun onCreditNoteNoticeDateChange(date: String) {
        _uiState.value = _uiState.value.copy(creditNoteNoticeDate = date)
    }

    fun issueCreditNote() {
        val tx = _uiState.value.transaction ?: return
        val reason = _uiState.value.creditNoteReason
        val noticeDate = _uiState.value.creditNoteNoticeDate

        if (reason.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select a reason.")
            return
        }
        if (reason == "Personal Illness" && noticeDate.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Notice date is required for Personal Illness.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isIssuingCreditNote = true)
            val username = sessionManager.getUsername() ?: ""
            val shiftId = sessionManager.getShiftId() ?: ""

            when (val result = creditNoteRepository.createCreditNote(
                CreateCreditNoteRequest(
                    txRef = tx.ref,
                    client = tx.customerName ?: "Walk-in",
                    reason = reason,
                    noticeDate = noticeDate.ifBlank { "" },
                    raisedBy = username,
                    shiftId = shiftId
                )
            )) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isIssuingCreditNote = false,
                        showCreditNoteSheet = false,
                        creditNoteReason = "",
                        creditNoteNoticeDate = "",
                        successMessage = "Credit note issued successfully!"
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isIssuingCreditNote = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun reprintEntryTickets() {
        val txn     = _uiState.value.transaction ?: return
        val tickets = _uiState.value.entryTickets
        if (tickets.isEmpty()) {
            _uiState.value = _uiState.value.copy(errorMessage = "No entry tickets found.")
            return
        }
        if (_uiState.value.isLoading) return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            printerManager.init()

            val formattedDate = try {
                java.time.LocalDate.parse(txn.txDate)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
            } catch (_: Exception) { txn.txDate }

            val qrContent = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                ?: if (txn.receipt != null)
                    "https://fdms.zimra.co.zw/verify/${txn.receipt.receiptNumber}" else ""

            var allSuccess = true
            tickets.forEach { ticket ->
                val ticketData = com.zimparkspos.mobile.core.printer.EntryTicketData(
                    ticketNo  = ticket.id.toString(),
                    parkName  = txn.station.name,
                    date      = formattedDate,
                    entryType = ticket.productDescr,
                    txRef     = txn.ref,
                    receiptNo = txn.receipt?.receiptNumber ?: "",
                    qrContent = qrContent
                )
                val result = printerManager.printEntryTicket(ticketData)
                if (result !is com.zimparkspos.mobile.core.printer.PrintResult.Success) allSuccess = false
            }

            if (allSuccess) {
                devicePreferences.markEntryTicketsPrinted(txn.ref)
                _uiState.value = _uiState.value.copy(isLoading = false, isTicketsPrinted = true)
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false,
                    errorMessage = "Some tickets failed to print — try again")
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }

    fun reprintReceipt() {
        val txn = _uiState.value.transaction ?: return
        if (_uiState.value.isReceiptPrinted) return  // once-off
        viewModelScope.launch(Dispatchers.IO) {
            printerManager.init()
            val formattedDate = try {
                java.time.LocalDate.parse(txn.txDate)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
            } catch (_: Exception) { txn.txDate }
            val formattedTime = try {
                java.time.LocalTime.parse(txn.txTime)
                    .format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")).lowercase()
            } catch (_: Exception) { txn.txTime }
            val subTotal  = txn.amount - txn.vatAmount
            val qrContent = "" // built inline below from fiscalQrUrl
            val receiptData = TransactionReceiptData(
                ref           = txn.ref,
                date          = formattedDate,
                time          = formattedTime,
                stationName   = txn.station.name,
                operatorName  = txn.operatorName,
                customerName  = txn.customerName,
                items         = txn.itemsList.map { item ->
                    ReceiptItem(
                        description = item.descr,
                        qty         = item.quantity,
                        unitPrice   = String.format("%.2f", item.unitPrice),
                        total       = String.format("%.2f", item.totalPrice)
                    )
                },
                subTotal      = String.format("%.2f", subTotal),
                vatRate       = String.format("%.1f", txn.vatRate),
                vatAmount     = String.format("%.2f", txn.vatAmount),
                shiftId       = txn.shiftId,
                total         = String.format("%.2f", txn.amount),
                qrContent              = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                    ?: if (txn.receipt != null) "https://fdms.zimra.co.zw/verify/${txn.receipt.receiptNumber}" else "",
                fiscalVerificationCode = txn.receipt?.fiscalVerificationCode ?: "",
                fiscalDeviceId         = txn.virtualDeviceId ?: "",
                fiscalDayNo            = txn.receipt?.fiscalDay?.takeIf { it.isNotBlank() } ?: "",
                fiscalOperationId      = txn.receipt?.fiscalOperationId ?: "",
                zimraInvoiceNo         = txn.receipt?.fiscalReceiptId?.toString() ?: "",
                isFiscalized           = txn.receipt?.fiscalStatus == "SUCCESS",
                payments      = txn.breakdown.map { b ->
                    ReceiptPayment(
                        type = b.type, currency = b.currency,
                        amount = String.format("%.2f", b.amount)
                    )
                }
            )
            val result = printerManager.printTransactionReceipt(receiptData)
            if (result is PrintResult.Success) {
                devicePreferences.markReceiptPrinted(txn.ref)
                _uiState.value = _uiState.value.copy(isReceiptPrinted = true)
            }
        }
    }
}