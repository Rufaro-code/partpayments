package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: TransactionResponse? = null,
    val isReceiptPrinted: Boolean = false,
    val isTicketsPrinted: Boolean = false,
    val entryTickets: List<EntryTransactionResponse> = emptyList(),
    val isLoading: Boolean = false,
    /* VOID_HIDDEN_START — void state field
    val isVoiding: Boolean = false,
    // VOID_HIDDEN_END */
    /* VOID_HIDDEN_START — void state field
    val showVoidDialog: Boolean = false,
    // VOID_HIDDEN_END */
    /* VOID_HIDDEN_START — void state field
    val voidReason: String = "",
    // VOID_HIDDEN_END */
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showCreditNoteSheet: Boolean = false,
    val creditNoteReason: String = "",
    val creditNoteNoticeDate: String = "",
    val isIssuingCreditNote: Boolean = false,
    val orgTin    : String = "",
    val orgVatReg : String = ""
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val creditNoteRepository: CreditNoteRepository,
    private val sessionManager: SessionManager,
    private val devicePreferences: com.zimparkspos.mobile.core.device.DevicePreferences,
    private val printerManager: com.zimparkspos.mobile.core.printer.PrinterManager,
    private val localRepo: com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository,
    private val appSettingsRepository: com.zimparkspos.mobile.data.repository.AppSettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState

    init {
        viewModelScope.launch {
            appSettingsRepository.syncSettings()         // fresh value from backend
            val phoneSerial = devicePreferences.getPhoneSerial()
            val device = localRepo.getByPhoneSerial(phoneSerial)
            _uiState.value = _uiState.value.copy(
                orgTin    = device?.tin?.takeIf { it.isNotBlank() }
                    ?: BuildConfig.ORG_TIN,
                orgVatReg = device?.vatNumber?.takeIf { it.isNotBlank() }
                    ?: BuildConfig.ORG_VAT_REG
            )
        }
        // Observe for backend toggle while screen is open
        viewModelScope.launch {
            sessionManager.doubleReceiptPrintFlow.collect { }   // keeps DataStore warm
        }
    }

    fun loadTransaction(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getTransaction(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        transaction      = result.data,
                        isLoading        = false,
                        isReceiptPrinted = devicePreferences.isReceiptPrinted(ref),
                        isTicketsPrinted = devicePreferences.isEntryTicketsPrinted(ref)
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

    /* VOID_HIDDEN_START — void function
    fun showVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = true)
    }
    // VOID_HIDDEN_END */

    /* VOID_HIDDEN_START — void function
    fun dismissVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = false, voidReason = "")
    }
    // VOID_HIDDEN_END */

    /* VOID_HIDDEN_START — void function
    fun onVoidReasonChange(reason: String) {
        _uiState.value = _uiState.value.copy(voidReason = reason)
    }
    // VOID_HIDDEN_END */

    /* VOID_HIDDEN_START — void function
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
    // VOID_HIDDEN_END */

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
        if (noticeDate.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select a notice date.")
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
                    noticeDate = noticeDate,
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

    fun reprintReceipt() {
        val txn = _uiState.value.transaction ?: return
        if (_uiState.value.isReceiptPrinted) return  // once-off
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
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
            val qrContent = if (txn.receipt != null)
                "https://fdms.zimra.co.zw/verify/${txn.receipt.receiptNumber}" else ""
            val receiptData = com.zimparkspos.mobile.core.printer.TransactionReceiptData(
                ref           = txn.ref,
                date          = formattedDate,
                time          = formattedTime,
                stationName   = txn.station.name,
                operatorName  = txn.operatorName ?: (sessionManager.getFullName() ?: txn.operatorUsername ?: ""),
                customerName  = txn.customerName,
                items         = txn.itemsList.map { item ->
                    com.zimparkspos.mobile.core.printer.ReceiptItem(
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
                qrContent     = qrContent,
                fiscalVerificationCode = txn.receipt?.receiptNumber ?: "",
                fiscalDeviceId= txn.virtualDeviceId ?: "",
                fiscalDayNo   = txn.shiftId,
                fiscalOperationId = txn.receipt?.fiscalOperationId ?: "",
                zimraInvoiceNo= txn.receipt?.fiscalReceiptId?.toString() ?: "",
                payments      = txn.breakdown.map { b ->
                    com.zimparkspos.mobile.core.printer.ReceiptPayment(
                        type = b.type, currency = b.originalCurrency,
                        amount = String.format("%.2f", b.originalAmount)
                    )
                },
                tin      = _uiState.value.orgTin.ifBlank { BuildConfig.ORG_TIN },
                vatReg   = _uiState.value.orgVatReg.ifBlank { BuildConfig.ORG_VAT_REG }
            )
            // Fetch latest setting from backend; falls back to cached value if offline
            appSettingsRepository.syncSettings()
            val result = if (appSettingsRepository.isDoubleReceiptPrint()) {
                val r1 = printerManager.printTransactionReceipt(receiptData, copyLabel = "** Customer Copy **")
                if (r1 is PrintResult.Success) {
                    printerManager.printTransactionReceipt(receiptData, copyLabel = "** Marshal Copy **")
                } else r1
            } else {
                printerManager.printTransactionReceipt(receiptData)
            }
            if (result is com.zimparkspos.mobile.core.printer.PrintResult.Success) {
                devicePreferences.markReceiptPrinted(txn.ref)
                _uiState.value = _uiState.value.copy(isReceiptPrinted = true)
            }
        }
    }

    fun reprintEntryTickets() {
        val txn = _uiState.value.transaction ?: return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            printerManager.init()
            val entryTickets = _uiState.value.entryTickets
            var lastResult: com.zimparkspos.mobile.core.printer.PrintResult =
                com.zimparkspos.mobile.core.printer.PrintResult.NotAvailable

            // Unique 4-digit ref per ticket in this print run — no duplicates
            val usedRefs = mutableSetOf<Int>()
            fun uniqueFourDigitRef(): String {
                var n: Int
                do { n = (1000..9999).random() } while (!usedRefs.add(n))
                return n.toString()
<<<<<<< HEAD
            }

            entryTickets.forEachIndexed { index, entry ->
                // Format the ISO createdAt timestamp into a readable date/time
                val formattedDate = try {
                    val dt = java.time.LocalDateTime.parse(
                        entry.createdAt.take(19),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                    )
                    dt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy hh:mm a"))
                } catch (_: Exception) { entry.createdAt }

                val ticketData = com.zimparkspos.mobile.core.printer.EntryTicketData(
                    ticketNo     = txn.ref,               // same as main transaction ref
                    parkName     = "Zimbabwe National Parks",
                    date         = formattedDate,          // nicely formatted
                    entryType    = entry.productDescr,
                    vehiclePlate = null,
                    txRef        = uniqueFourDigitRef(),   // unique 4-digit per ticket
                    receiptNo    = txn.receipt?.receiptNumber ?: "",
                    qrContent    = txn.receipt?.receiptNumber
                        ?.let { "https://fdms.zimra.co.zw/verify/$it" } ?: ""
                )
                lastResult = printerManager.printEntryTicket(ticketData)
                if (index < entryTickets.size - 1) kotlinx.coroutines.delay(200)
            }

=======
            }

            entryTickets.forEachIndexed { index, entry ->
                // Format the ISO createdAt timestamp into a readable date/time
                val formattedDate = try {
                    val dt = java.time.LocalDateTime.parse(
                        entry.createdAt.take(19),
                        java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                    )
                    dt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy hh:mm a"))
                } catch (_: Exception) { entry.createdAt }

                val ticketData = com.zimparkspos.mobile.core.printer.EntryTicketData(
                    ticketNo     = txn.ref,               // same as main transaction ref
                    parkName     = "Zimbabwe National Parks",
                    date         = formattedDate,          // nicely formatted
                    entryType    = entry.productDescr,
                    vehiclePlate = null,
                    txRef        = uniqueFourDigitRef(),   // unique 4-digit per ticket
                    receiptNo    = txn.receipt?.receiptNumber ?: "",
                    qrContent    = txn.receipt?.receiptNumber
                        ?.let { "https://fdms.zimra.co.zw/verify/$it" } ?: ""
                )
                lastResult = printerManager.printEntryTicket(ticketData)
                if (index < entryTickets.size - 1) kotlinx.coroutines.delay(200)
            }

>>>>>>> 53e2d3d (Print ticket)
            val printedOk = lastResult is com.zimparkspos.mobile.core.printer.PrintResult.Success
            if (printedOk) devicePreferences.markEntryTicketsPrinted(txn.ref)

            _uiState.value = _uiState.value.copy(
                isTicketsPrinted = printedOk,
                successMessage = when {
                    printedOk -> "Entry tickets printed ✓"
                    lastResult is com.zimparkspos.mobile.core.printer.PrintResult.NotAvailable ->
                        "Printer offline — connect printer and try again"
                    lastResult is com.zimparkspos.mobile.core.printer.PrintResult.NoPaper ->
                        "Out of paper — reload and try again"
                    else -> "Print failed — try again"
                }
            )
        }
    }

    /** Deliberately reprint even though tickets were already printed once. */
    fun forceReprintEntryTickets() {
        _uiState.value = _uiState.value.copy(isTicketsPrinted = false)
        reprintEntryTickets()
    }
}