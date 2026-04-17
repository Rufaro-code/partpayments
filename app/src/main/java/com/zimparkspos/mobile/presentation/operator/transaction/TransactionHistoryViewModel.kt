package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.core.printer.EntryTicketData
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: TransactionResponse? = null,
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
    val isIssuingCreditNote: Boolean  = false,
    val isPrinting: Boolean           = false,
    val printMessage: String?         = null,
    val receiptPrinted: Boolean       = false,
    val entryTicketsPrinted: Boolean  = false
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val creditNoteRepository: CreditNoteRepository,
    private val sessionManager: SessionManager,
    private val printerManager: PrinterManager,
    private val devicePreferences: com.zimparkspos.mobile.core.device.DevicePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState

    init { printerManager.init() }

    fun loadTransaction(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getTransaction(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        transaction = result.data,
                        isLoading = false
                    )
                    // Load entry tickets if transaction has entry
                    if (result.data.hasEntry) {
                        loadEntryTickets(ref)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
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

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }


    fun clearPrintMessage() {
        _uiState.value = _uiState.value.copy(printMessage = null)
    }

    fun reprintReceipt() {
        val txn = _uiState.value.transaction ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPrinting = true, printMessage = null)

            val formattedDate = try {
                java.time.LocalDate.parse(txn.txDate)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
            } catch (_: Exception) { txn.txDate }

            val formattedTime = try {
                java.time.LocalTime.parse(txn.txTime)
                    .format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")).lowercase()
            } catch (_: Exception) { txn.txTime }

            val subTotal = txn.amount - txn.vatAmount
            val qrContent = if (txn.receipt != null)
                "https://fdms.zimra.co.zw/verify/${txn.receipt.receiptNumber}" else ""

            val receipt = TransactionReceiptData(
                ref           = txn.ref,
                date          = formattedDate,
                time          = formattedTime,
                stationName   = txn.station.name,
                operatorName  = txn.operatorName,
                customerName  = txn.customerName,
                items         = txn.itemsList.map { ReceiptItem(it.descr, it.quantity,
                    String.format("%.2f", it.unitPrice), String.format("%.2f", it.totalPrice)) },
                subTotal      = String.format("%.2f", subTotal),
                vatRate       = String.format("%.1f", txn.vatRate),
                vatAmount     = String.format("%.2f", txn.vatAmount),
                shiftId       = txn.shiftId,
                total         = String.format("%.2f", txn.amount),
                qrContent     = qrContent,
                fiscalCode    = com.zimparkspos.mobile.BuildConfig.FISCAL_CODE,
                fiscalDeviceId= txn.virtualDeviceId ?: "",
                fiscalDayNo   = txn.shiftId,
                zimraInvoiceNo= txn.receipt?.receiptNumber
                    ?: com.zimparkspos.mobile.BuildConfig.ZIMRA_INVOICE_NO,
                payments      = txn.breakdown.map { ReceiptPayment(it.type, it.currency,
                    String.format("%.2f", it.amount)) }
            )
            val result = printerManager.printTransactionReceipt(receipt)
            _uiState.value = _uiState.value.copy(
                isPrinting      = false,
                receiptPrinted  = result is PrintResult.Success,
                printMessage    = when (result) {
                    is PrintResult.Success      -> "Receipt printed ✓"
                    is PrintResult.NotAvailable -> "Printer not available"
                    is PrintResult.NoPaper      -> "Out of paper — please reload"
                    is PrintResult.Busy         -> "Printer busy — try again"
                    is PrintResult.Overheat     -> "Printer overheating"
                    is PrintResult.Error        -> "Print error: ${result.message}"
                }
            )
            if (result is PrintResult.Success) devicePreferences.markReceiptPrinted(txn.ref)
        }
    }

    fun reprintEntryTickets() {
        val state = _uiState.value
        val txn   = state.transaction ?: return
        viewModelScope.launch {
            _uiState.value = state.copy(isPrinting = true, printMessage = null)
            var lastResult: PrintResult = PrintResult.NotAvailable
            state.entryTickets.forEachIndexed { idx, et ->
                val ticket = EntryTicketData(
                    ticketNo     = "${txn.ref}-E${idx + 1}",
                    parkName     = txn.station.name,
                    date         = txn.txDate,
                    entryType    = et.productDescr,
                    vehiclePlate = txn.vehicle?.plate
                )
                lastResult = printerManager.printEntryTicket(ticket)
            }
            _uiState.value = _uiState.value.copy(
                isPrinting          = false,
                entryTicketsPrinted = lastResult is PrintResult.Success,
                printMessage        = when (lastResult) {
                    is PrintResult.Success      -> "Entry tickets printed ✓"
                    is PrintResult.NotAvailable -> "Printer not available"
                    is PrintResult.NoPaper      -> "Out of paper — please reload"
                    else                        -> "Print error"
                }
            )
            if (lastResult is PrintResult.Success) devicePreferences.markEntryTicketsPrinted(txn.ref)
        }
    }
}